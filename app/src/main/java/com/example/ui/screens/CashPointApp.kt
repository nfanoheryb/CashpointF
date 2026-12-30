package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.ShopProfileStore
import com.example.license.ActivationResult
import com.example.license.LicenseManager
import com.example.license.LicensePlan
import com.example.security.AppLockManager
import com.example.sms.SmsInboxImporter
import com.example.ui.viewmodel.CashPointViewModel
import com.example.ui.viewmodel.TypeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD(R.string.tab_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    ANALYTICS(R.string.tab_analytics, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    LEDGER(R.string.tab_ledger, Icons.Filled.TableChart, Icons.Outlined.TableChart),
    SETTINGS(R.string.tab_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun CashPointApp(
    viewModel: CashPointViewModel,
    deepLinkCode: String? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val licenseManager = remember(context) { LicenseManager(context) }
    var licenseStatus by remember { mutableStateOf(licenseManager.refreshAndGetStatus()) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var pendingLockScreenCode by remember { mutableStateOf("") }

    var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }
    var showAddTransactionSheet by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var showSmsDiagnosticDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<MvolaTransactionEntity?>(null) }
    var validatingTransaction by remember { mutableStateOf<MvolaTransactionEntity?>(null) }
    var editingFactureTransaction by remember { mutableStateOf<MvolaTransactionEntity?>(null) }

    val shopProfileStore = remember(context) { ShopProfileStore(context) }
    var shopName by remember { mutableStateOf(shopProfileStore.getShopName()) }
    var shopPhone by remember { mutableStateOf(shopProfileStore.getShopPhone()) }

    val appLockManager = remember(context) { AppLockManager(context) }
    val keyguardManager = remember(context) {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }
    val isDeviceSecure = keyguardManager?.isDeviceSecure == true

    var isLockEnabled by remember { mutableStateOf(appLockManager.isLockEnabled()) }
    var autoLockOnBackground by remember { mutableStateOf(appLockManager.isAutoLockOnBackground()) }
    var isAppLocked by remember { mutableStateOf(appLockManager.isLockEnabled()) }
    var showResetPinAfterRecovery by remember { mutableStateOf(false) }
    var suppressNextBackgroundLock by remember { mutableStateOf(false) }

    val deviceCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        suppressNextBackgroundLock = false
        if (result.resultCode == Activity.RESULT_OK) {
            isAppLocked = false
            showResetPinAfterRecovery = true
            viewModel.postStatusMessage("Voavaha tamin'ny fanalahidin'ny finday!")
        } else {
            viewModel.postStatusMessage("Najanona ny fanamarinana tamin'ny finday.")
        }
    }

    val launchDeviceCredentialUnlock: () -> Unit = {
        @Suppress("DEPRECATION")
        val intent = keyguardManager?.createConfirmDeviceCredentialIntent(
            "Cash Point F",
            "Hamafiso ny fanalahidin'ny finday hamahana ny app"
        )
        if (intent != null) {
            suppressNextBackgroundLock = true
            deviceCredentialLauncher.launch(intent)
        } else {
            viewModel.postStatusMessage("Tsy misy fanalahidy voafaritra ao amin'ny finday.")
        }
    }

    var hasSmsPermissions by remember {
        mutableStateOf(checkSmsPermissions(context))
    }

    var pendingImportAfterPermission by remember { mutableStateOf(false) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val readGranted = results[Manifest.permission.READ_SMS] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        val receiveGranted = results[Manifest.permission.RECEIVE_SMS] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        hasSmsPermissions = readGranted && receiveGranted

        if (readGranted && pendingImportAfterPermission) {
            pendingImportAfterPermission = false
            scope.launch {
                val messages = SmsInboxImporter.readInboxMessages(context)
                viewModel.importInboxMessages(messages)
            }
        } else {
            pendingImportAfterPermission = false
            if (hasSmsPermissions) {
                viewModel.postStatusMessage("Nahazo alalana ny famakiana SMS ho azy!")
            } else {
                viewModel.postStatusMessage("Tsy nahazo alalana SMS. Afaka mampiasa \"Coller SMS\" ihany ianao.")
            }
        }
    }

    val createXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val xlsxBytes = withContext(Dispatchers.Default) {
                    viewModel.buildXlsxBytes(shopName = shopName, shopPhone = shopPhone)
                }
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(xlsxBytes)
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                if (ok) {
                    viewModel.postStatusMessage("Voatahiry soa aman-tsara ny rakitra Excel (.xlsx)!")
                } else {
                    viewModel.postStatusMessage("Tsy nahatahiry ny rakitra Excel (.xlsx).")
                }
            }
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csvText = viewModel.buildCsvContent()
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csvText.toByteArray(Charsets.UTF_8))
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                if (ok) {
                    viewModel.postStatusMessage("Voatahiry soa aman-tsara ny rakitra CSV!")
                } else {
                    viewModel.postStatusMessage("Tsy nahatahiry ny rakitra CSV.")
                }
            }
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonText = viewModel.buildBackupJson()
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(jsonText.toByteArray(Charsets.UTF_8))
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                if (ok) {
                    viewModel.postStatusMessage("Voatahiry soa aman-tsara ny tahiry (.json)!")
                } else {
                    viewModel.postStatusMessage("Tsy nahatahiry ny tahiry.")
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonText = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (jsonText != null) {
                    viewModel.restoreBackupJson(jsonText)
                } else {
                    viewModel.postStatusMessage("Tsy afaka namaky ilay rakitra tahiry.")
                }
            }
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(deepLinkCode) {
        val incoming = deepLinkCode?.trim()
        if (!incoming.isNullOrBlank()) {
            when (val res = licenseManager.activateCode(incoming)) {
                is ActivationResult.Success -> {
                    licenseStatus = res.status
                    showLicenseDialog = false
                    pendingLockScreenCode = ""
                    viewModel.postStatusMessage(
                        "Voasokatra tamin'ny lien: ${res.plan.label} (${res.usedCount}/${res.maxUses})!"
                    )
                }
                is ActivationResult.Error -> {
                    pendingLockScreenCode = incoming
                    viewModel.postStatusMessage(res.message)
                }
            }
            onConsumeDeepLink()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val hasReadSmsPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_SMS
    ) == PackageManager.PERMISSION_GRANTED

    // Auto-sync recent inbox SMS on resume & whenever device SMS inbox changes so consecutive SMS are never missed
    DisposableEffect(lifecycleOwner, hasReadSmsPermission) {
        if (!hasReadSmsPermission) {
            onDispose { }
        } else {
            var debounceJob: Job? = null
            val triggerSilentSync = { waitMs: Long ->
                debounceJob?.cancel()
                debounceJob = scope.launch {
                    if (waitMs > 0L) delay(waitMs)
                    val recent = SmsInboxImporter.readInboxMessages(context, limit = 80)
                    viewModel.syncRecentInboxSilently(recent)
                }
            }

            val lifecycleObserver = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    hasSmsPermissions = checkSmsPermissions(context)
                    triggerSilentSync(0L)
                }
            }
            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

            val smsContentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    super.onChange(selfChange)
                    triggerSilentSync(450L)
                }
            }
            context.contentResolver.registerContentObserver(
                Telephony.Sms.CONTENT_URI,
                true,
                smsContentObserver
            )

            triggerSilentSync(0L)

            onDispose {
                debounceJob?.cancel()
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                context.contentResolver.unregisterContentObserver(smsContentObserver)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val lockObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (!suppressNextBackgroundLock && isLockEnabled && autoLockOnBackground) {
                        isAppLocked = true
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    suppressNextBackgroundLock = false
                    licenseStatus = licenseManager.refreshAndGetStatus()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lockObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lockObserver)
        }
    }

    if (!isAppLocked && currentTab != AppTab.DASHBOARD) {
        BackHandler { currentTab = AppTab.DASHBOARD }
    }

    val triggerRequestSmsPermissions = {
        suppressNextBackgroundLock = true
        smsPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.RECEIVE_SMS,
                Manifest.permission.READ_SMS
            )
        )
    }

    val triggerImportInboxSms: () -> Unit = {
        val readGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (readGranted) {
            scope.launch {
                val messages = SmsInboxImporter.readInboxMessages(context)
                viewModel.importInboxMessages(messages)
            }
        } else {
            pendingImportAfterPermission = true
            triggerRequestSmsPermissions()
        }
    }

    val triggerSaveXlsx = {
        suppressNextBackgroundLock = true
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
        createXlsxLauncher.launch("cash_point_f_$stamp.xlsx")
    }

    val triggerShareXlsx = {
        scope.launch {
            val xlsxBytes = withContext(Dispatchers.Default) {
                viewModel.buildXlsxBytes(shopName = shopName, shopPhone = shopPhone)
            }
            val file = withContext(Dispatchers.IO) {
                val exportDir = File(context.cacheDir, "excel_exports").apply { mkdirs() }
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
                File(exportDir, "cash_point_f_$stamp.xlsx").apply {
                    writeBytes(xlsxBytes)
                }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "$shopName — Tatitra Excel")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            suppressNextBackgroundLock = true
            context.startActivity(Intent.createChooser(shareIntent, "Sokafy na zarao Excel (.xlsx)"))
        }
    }

    val triggerSaveCsv = {
        suppressNextBackgroundLock = true
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
        createCsvLauncher.launch("cash_point_f_$stamp.csv")
    }

    val triggerShareCsv = {
        scope.launch {
            val csvText = viewModel.buildCsvContent()
            val file = withContext(Dispatchers.IO) {
                val exportDir = File(context.cacheDir, "csv_exports").apply { mkdirs() }
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
                File(exportDir, "cash_point_f_$stamp.csv").apply {
                    writeText(csvText, Charsets.UTF_8)
                }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "$shopName — Tabilao")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            suppressNextBackgroundLock = true
            context.startActivity(Intent.createChooser(shareIntent, "Sokafy na zarao CSV"))
        }
    }

    val triggerSaveBackup = {
        suppressNextBackgroundLock = true
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
        createBackupLauncher.launch("cash_point_f_backup_$stamp.json")
    }

    val triggerShareBackup = {
        scope.launch {
            val jsonText = viewModel.buildBackupJson()
            val file = withContext(Dispatchers.IO) {
                val exportDir = File(context.cacheDir, "backup_exports").apply { mkdirs() }
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
                File(exportDir, "cash_point_f_backup_$stamp.json").apply {
                    writeText(jsonText, Charsets.UTF_8)
                }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Cash Point F — Tahiry")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            suppressNextBackgroundLock = true
            context.startActivity(Intent.createChooser(shareIntent, "Zarao ny tahiry"))
        }
    }

    val triggerRestoreBackup = {
        suppressNextBackgroundLock = true
        restoreBackupLauncher.launch(arrayOf("application/json", "*/*"))
    }

    val openWhatsAppOrder: (LicensePlan) -> Unit = { plan ->
        suppressNextBackgroundLock = true
        val waIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(licenseManager.buildWhatsAppOrderUrl(plan))
        )
        try {
            context.startActivity(waIntent)
        } catch (_: Exception) {
            suppressNextBackgroundLock = false
            viewModel.postStatusMessage("WhatsApp: ${ShopProfileStore.SUPPORT_WHATSAPP_NUMBER}")
        }
    }

    val handleCopyDeviceId: () -> Unit = {
        viewModel.postStatusMessage("Nadika ny ID Fitaovana: ${licenseStatus.deviceId}")
    }

    val handleActivateCode: (String) -> ActivationResult = { rawCode ->
        val result = licenseManager.activateCode(rawCode)
        if (result is ActivationResult.Success) {
            licenseStatus = result.status
            pendingLockScreenCode = ""
            viewModel.postStatusMessage(
                "Voasokatra ny lisansa: ${result.plan.label} (${result.usedCount}/${result.maxUses})!"
            )
        }
        result
    }

    val pendingCount = uiState.pendingValidationTransactions.size

    if (!licenseStatus.isAccessAllowed) {
        Box(modifier = Modifier.fillMaxSize()) {
            LicenseLockScreen(
                status = licenseStatus,
                initialCode = pendingLockScreenCode,
                onActivateCode = handleActivateCode,
                onOpenWhatsAppOrder = openWhatsAppOrder,
                onCopyDeviceId = handleCopyDeviceId
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
        return
    }

    if (isAppLocked) {
        AppLockScreen(
            isDeviceSecure = isDeviceSecure,
            hasRecoveryCode = appLockManager.hasRecoveryCode(),
            onVerifyPin = { pin -> appLockManager.verifyPin(pin) },
            onVerifyRecoveryCode = { code ->
                val valid = appLockManager.verifyRecoveryCode(code)
                if (valid) {
                    isAppLocked = false
                    showResetPinAfterRecovery = true
                    viewModel.postStatusMessage("Voavaha tamin'ny Kaody famonjena!")
                }
                valid
            },
            onLaunchDeviceCredentialUnlock = launchDeviceCredentialUnlock,
            onUnlocked = { isAppLocked = false }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentTab == AppTab.DASHBOARD || currentTab == AppTab.LEDGER) {
                    ExtendedFloatingActionButton(
                        onClick = { showAddTransactionSheet = true },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null
                            )
                        },
                        text = { Text("Hanampy Afindra") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_transaction_fab")
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithOptionalBadge(
                                        tab = tab,
                                        selected = selected,
                                        pendingCount = if (tab == AppTab.LEDGER) pendingCount else 0
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithOptionalBadge(
                                        tab = tab,
                                        selected = selected,
                                        pendingCount = if (tab == AppTab.LEDGER) pendingCount else 0
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (currentTab) {
                    AppTab.DASHBOARD -> DashboardScreen(
                        uiState = uiState,
                        shopName = shopName,
                        shopPhone = shopPhone,
                        hasSmsPermissions = hasSmsPermissions,
                        onRequestSmsPermissions = triggerRequestSmsPermissions,
                        onSelectOperatorFilter = viewModel::setDashboardOperatorFilter,
                        onSelectPeriodMode = viewModel::setPeriodMode,
                        onStepPeriod = viewModel::stepPeriod,
                        onResetPeriod = viewModel::resetPeriodToCurrent,
                        onOpenPasteDialog = { showPasteDialog = true },
                        onImportInboxSms = triggerImportInboxSms,
                        onOpenSmsDiagnostic = { showSmsDiagnosticDialog = true },
                        onOpenExportDialog = { showExportDialog = true },
                        onOpenLedger = { currentTab = AppTab.LEDGER },
                        onOpenAnalytics = { currentTab = AppTab.ANALYTICS },
                        onOpenPendingValidationQueue = {
                            viewModel.setTypeFilter(TypeFilter.PENDING_VALIDATION)
                            currentTab = AppTab.LEDGER
                        },
                        onValidateFirstPending = { tx -> validatingTransaction = tx },
                        onSelectTransaction = { selectedTransaction = it },
                        licenseStatus = licenseStatus,
                        onOpenLicenseDialog = { showLicenseDialog = true }
                    )

                    AppTab.ANALYTICS -> AnalyticsScreen(
                        uiState = uiState,
                        onSelectOperatorFilter = viewModel::setDashboardOperatorFilter,
                        onSelectPeriodMode = viewModel::setPeriodMode,
                        onStepPeriod = viewModel::stepPeriod,
                        onResetPeriod = viewModel::resetPeriodToCurrent,
                        onOpenExportDialog = { showExportDialog = true },
                        onOpenLedgerWithType = { txType ->
                            val filter = when (txType) {
                                com.example.data.local.TransactionType.DEPOT -> TypeFilter.DEPOT
                                com.example.data.local.TransactionType.RETRAIT -> TypeFilter.RETRAIT
                                com.example.data.local.TransactionType.FAHANA -> TypeFilter.FAHANA
                                com.example.data.local.TransactionType.FACTURE -> TypeFilter.FACTURE
                                com.example.data.local.TransactionType.TRANSFERT_MIDITRA -> TypeFilter.TRANSFERT_MIDITRA
                                com.example.data.local.TransactionType.TRANSFERT_MIVOAKA -> TypeFilter.TRANSFERT_MIVOAKA
                            }
                            viewModel.setTypeFilter(filter)
                            currentTab = AppTab.LEDGER
                        }
                    )

                    AppTab.LEDGER -> LedgerScreen(
                        uiState = uiState,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        onSelectDateStartMillis = viewModel::setSelectedDateStartMillis,
                        onSelectOperatorFilter = viewModel::setLedgerOperatorFilter,
                        onSelectTypeFilter = viewModel::setTypeFilter,
                        onSelectViewMode = viewModel::setLedgerViewMode,
                        onOpenPasteDialog = { showPasteDialog = true },
                        onOpenExportDialog = { showExportDialog = true },
                        onRequestValidate = { tx -> validatingTransaction = tx },
                        onSelectTransaction = { selectedTransaction = it }
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        uiState = uiState,
                        hasSmsPermissions = hasSmsPermissions,
                        onRequestSmsPermissions = triggerRequestSmsPermissions,
                        onImportInboxSms = triggerImportInboxSms,
                        onOpenSmsDiagnostic = { showSmsDiagnosticDialog = true },
                        onSaveBackup = triggerSaveBackup,
                        onShareBackup = { triggerShareBackup() },
                        onRestoreBackup = triggerRestoreBackup,
                        onSaveFeeBracket = viewModel::saveFeeBracket,
                        onDeleteFeeBracket = viewModel::deleteFeeBracket,
                        onResetFeeBrackets = viewModel::resetFeeBrackets,
                        onSaveFactureBracket = viewModel::saveFactureBracket,
                        onDeleteFactureBracket = viewModel::deleteFactureBracket,
                        onResetFactureBrackets = viewModel::resetFactureBrackets,
                        onRecalculateDepotProfits = viewModel::recalculateDepotProfits,
                        onRecalculateFactureProfits = viewModel::recalculateFactureProfits,
                        onSetAllFactureFraisJ = viewModel::setAllFactureBracketsFraisJ,
                        onSetAllFactureSaranyK = viewModel::setAllFactureBracketsSaranyK,
                        isLockEnabled = isLockEnabled,
                        autoLockOnBackground = autoLockOnBackground,
                        isDeviceSecure = isDeviceSecure,
                        onToggleAutoLock = { enabled ->
                            autoLockOnBackground = enabled
                            appLockManager.setAutoLockOnBackground(enabled)
                        },
                        onEnableLock = { pin ->
                            val code = appLockManager.enableLockWithPin(pin)
                            isLockEnabled = true
                            viewModel.postStatusMessage("Voaaro ny app! Soraty tsara ny Kaody famonjena.")
                            code
                        },
                        onVerifyCurrentPin = { pin -> appLockManager.verifyPin(pin) },
                        onChangePin = { newPin ->
                            appLockManager.changePin(newPin)
                            viewModel.postStatusMessage("Voavaovao ny kaody hidiny!")
                        },
                        onRegenerateRecoveryCode = {
                            val newCode = appLockManager.regenerateRecoveryCode()
                            viewModel.postStatusMessage("Nohavaozina ny Kaody famonjena.")
                            newCode
                        },
                        onDisableLock = {
                            appLockManager.disableLock()
                            isLockEnabled = false
                            isAppLocked = false
                            viewModel.postStatusMessage("Nesorina ny hidin'ny app.")
                        },
                        onLockNow = {
                            if (isLockEnabled) {
                                isAppLocked = true
                            }
                        },
                        shopName = shopName,
                        shopPhone = shopPhone,
                        onSaveShopProfile = { newName, newPhone ->
                            val (savedName, savedPhone) = shopProfileStore.saveProfile(newName, newPhone)
                            shopName = savedName
                            shopPhone = savedPhone
                            viewModel.postStatusMessage("Voatahiry ny anarana sy laharana!")
                        },
                        onOpenSupportWhatsApp = {
                            suppressNextBackgroundLock = true
                            val waIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://wa.me/261331602733")
                            )
                            try {
                                context.startActivity(waIntent)
                            } catch (_: Exception) {
                                suppressNextBackgroundLock = false
                                viewModel.postStatusMessage("WhatsApp: ${ShopProfileStore.SUPPORT_WHATSAPP_NUMBER}")
                            }
                        },
                        onDialSupportPhone = {
                            suppressNextBackgroundLock = true
                            val dialIntent = Intent(
                                Intent.ACTION_DIAL,
                                Uri.parse("tel:${ShopProfileStore.SUPPORT_WHATSAPP_NUMBER}")
                            )
                            try {
                                context.startActivity(dialIntent)
                            } catch (_: Exception) {
                                suppressNextBackgroundLock = false
                            }
                        },
                        licenseStatus = licenseStatus,
                        onOpenLicenseDialog = { showLicenseDialog = true },
                        onOpenWhatsAppOrder = openWhatsAppOrder,
                        onCopyDeviceId = handleCopyDeviceId
                    )
                }
            }
        }
    }

    if (showAddTransactionSheet) {
        AddTransactionSheet(
            onPreviewProfit = viewModel::previewManualProfit,
            onSave = { draft ->
                showAddTransactionSheet = false
                viewModel.addManualTransaction(
                    operator = draft.operator,
                    type = draft.type,
                    senderPhone = draft.senderPhone,
                    customerInput = draft.customerInput,
                    amountH = draft.amountH,
                    bonusI = draft.bonusI,
                    fraisJ = draft.fraisJ,
                    refId = draft.refId,
                    timestampMillis = draft.timestampMillis,
                    note = draft.note
                )
                viewModel.focusLedgerOnType(draft.type)
                currentTab = AppTab.LEDGER
            },
            onDismiss = { showAddTransactionSheet = false }
        )
    }

    if (showPasteDialog) {
        PasteSmsDialog(
            onDismiss = { showPasteDialog = false },
            onSubmit = { rawText ->
                showPasteDialog = false
                viewModel.ingestPastedSms(rawText)
            }
        )
    }

    if (showSmsDiagnosticDialog) {
        SmsDiagnosticDialog(
            hasReadSmsPermission = hasReadSmsPermission,
            allStoredCount = uiState.allTransactionsCount,
            latestStoredDateText = uiState.latestTransactionDateText,
            onRequestPermissions = triggerRequestSmsPermissions,
            onImportAllSms = triggerImportInboxSms,
            onCopiedMessage = viewModel::postStatusMessage,
            onDismiss = { showSmsDiagnosticDialog = false }
        )
    }

    if (showExportDialog) {
        ExportCsvDialog(
            transactionCount = uiState.filteredTransactions.size,
            onSaveXlsx = triggerSaveXlsx,
            onShareXlsx = { triggerShareXlsx() },
            onSaveToDevice = triggerSaveCsv,
            onShareCsv = { triggerShareCsv() },
            onDismiss = { showExportDialog = false }
        )
    }

    selectedTransaction?.let { tx ->
        TransactionDetailSheet(
            transaction = tx,
            onDismiss = { selectedTransaction = null },
            onRequestValidate = { toValidate -> validatingTransaction = toValidate },
            onRequestEditFacture = { toEdit -> editingFactureTransaction = toEdit }
        )
    }

    validatingTransaction?.let { tx ->
        ValidateDepotDialog(
            transaction = tx,
            onPreview = viewModel::previewDepotValidation,
            onConfirm = { validatedTx, fraisJ ->
                validatingTransaction = null
                viewModel.validateDepotTransaction(validatedTx, fraisJ)
            },
            onDismiss = { validatingTransaction = null }
        )
    }

    editingFactureTransaction?.let { tx ->
        EditFactureTransactionDialog(
            transaction = tx,
            onConfirm = { updatedTx, bonusI, fraisJ, saranyK ->
                editingFactureTransaction = null
                viewModel.updateFactureTransaction(updatedTx, bonusI, fraisJ, saranyK)
            },
            onDismiss = { editingFactureTransaction = null }
        )
    }

    if (showLicenseDialog) {
        LicenseActivationDialog(
            status = licenseStatus,
            onActivateCode = handleActivateCode,
            onOpenWhatsAppOrder = openWhatsAppOrder,
            onCopyDeviceId = handleCopyDeviceId,
            onDismiss = { showLicenseDialog = false }
        )
    }

    if (showResetPinAfterRecovery) {
        PinSetupDialog(
            title = "Hanova kaody vaovao (4 isa)",
            onDismiss = { showResetPinAfterRecovery = false },
            onConfirmPin = { newPin ->
                appLockManager.changePin(newPin)
                isLockEnabled = true
                showResetPinAfterRecovery = false
                viewModel.postStatusMessage("Voatahiry ny kaody hidiny vaovao!")
            }
        )
    }
}

@Composable
private fun TabIconWithOptionalBadge(
    tab: AppTab,
    selected: Boolean,
    pendingCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (pendingCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(pendingCount.toString()) }
            }
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(tab.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(tab.labelRes))
    }
}

private fun checkSmsPermissions(context: Context): Boolean {
    val receive = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECEIVE_SMS
    ) == PackageManager.PERMISSION_GRANTED
    val read = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_SMS
    ) == PackageManager.PERMISSION_GRANTED
    return receive && read
}
