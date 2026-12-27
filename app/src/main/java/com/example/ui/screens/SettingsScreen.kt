package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FactureBracketEntity
import com.example.data.local.FeeBracketEntity
import com.example.data.local.ShopProfileStore
import com.example.license.LicensePlan
import com.example.license.LicenseStatus
import com.example.ui.model.Formatters
import com.example.ui.theme.DepotEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RetraitAmber
import com.example.ui.viewmodel.CashPointUiState

@Composable
fun SettingsScreen(
    uiState: CashPointUiState,
    hasSmsPermissions: Boolean,
    onRequestSmsPermissions: () -> Unit,
    onImportInboxSms: () -> Unit,
    onOpenSmsDiagnostic: () -> Unit = {},
    onSaveBackup: () -> Unit,
    onShareBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onSaveFeeBracket: (FeeBracketEntity) -> Unit,
    onDeleteFeeBracket: (Long) -> Unit,
    onResetFeeBrackets: () -> Unit,
    onSaveFactureBracket: (FactureBracketEntity) -> Unit,
    onDeleteFactureBracket: (Long) -> Unit,
    onResetFactureBrackets: () -> Unit,
    onRecalculateDepotProfits: () -> Unit,
    onRecalculateFactureProfits: () -> Unit = {},
    onSetAllFactureFraisJ: (Long) -> Unit = {},
    onSetAllFactureSaranyK: (Long) -> Unit = {},
    isLockEnabled: Boolean = false,
    autoLockOnBackground: Boolean = true,
    isDeviceSecure: Boolean = false,
    onToggleAutoLock: (Boolean) -> Unit = {},
    onEnableLock: (String) -> String = { "" },
    onVerifyCurrentPin: (String) -> Boolean = { false },
    onChangePin: (String) -> Unit = {},
    onRegenerateRecoveryCode: () -> String = { "" },
    onDisableLock: () -> Unit = {},
    onLockNow: () -> Unit = {},
    shopName: String = ShopProfileStore.DEFAULT_SHOP_NAME,
    shopPhone: String = "",
    onSaveShopProfile: (String, String) -> Unit = { _, _ -> },
    onOpenSupportWhatsApp: () -> Unit = {},
    onDialSupportPhone: () -> Unit = {},
    licenseStatus: LicenseStatus? = null,
    onOpenLicenseDialog: () -> Unit = {},
    onOpenWhatsAppOrder: (LicensePlan) -> Unit = {},
    onCopyDeviceId: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var editingBracket by remember { mutableStateOf<FeeBracketEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    var editingFactureBracket by remember { mutableStateOf<FactureBracketEntity?>(null) }
    var showAddFactureDialog by remember { mutableStateOf(false) }
    var showResetFactureConfirm by remember { mutableStateOf(false) }

    var showFeeBracketsTable by remember { mutableStateOf(false) }
    var showFactureBracketsTable by remember { mutableStateOf(false) }

    var shopNameInput by remember(shopName) { mutableStateOf(shopName) }
    var shopPhoneInput by remember(shopPhone) { mutableStateOf(shopPhone) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Paramètres & Tahiry",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            item { SettingsSectionLabel("TSENA & FAMANTARANA") }

            // Customizable CashpointF name & phone card
            item {
                ElevatedCard(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mombamomba ny Cashpoint",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Ovay eto ny anarana miseho sy ny laharana finday",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedTextField(
                            value = shopNameInput,
                            onValueChange = { shopNameInput = it },
                            label = { Text("Anarana (ohatra: CashpointF)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_shop_name_input")
                        )

                        OutlinedTextField(
                            value = shopPhoneInput,
                            onValueChange = { shopPhoneInput = it },
                            label = { Text("Laharana finday") },
                            placeholder = { Text("034 / 032 / 033 ...") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_shop_phone_input")
                        )

                        Button(
                            onClick = { onSaveShopProfile(shopNameInput, shopPhoneInput) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_save_profile_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tahirizo ny anarana & laharana")
                        }
                    }
                }
            }

            item { SettingsSectionLabel("SMS & TAHIRY (.JSON)") }

            // Auto SMS permission & import card
            item {
                ElevatedCard(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (hasSmsPermissions) Icons.Filled.MarkEmailRead else Icons.Filled.Sms,
                                contentDescription = null,
                                tint = if (hasSmsPermissions) DepotEmerald else RetraitAmber
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Famakiana SMS ho azy (MVola / Orange / Airtel)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (hasSmsPermissions) {
                                        "Efa nahazo alalana: mamaky SMS vao tonga sy afaka maka SMS taloha."
                                    } else {
                                        "Mbola mila alalana RECEIVE_SMS & READ_SMS mba hamakiana ho azy."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!hasSmsPermissions) {
                                Button(
                                    onClick = onRequestSmsPermissions,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_grant_sms_button")
                                ) {
                                    Text("Omeo alalana SMS")
                                }
                            }
                            FilledTonalButton(
                                onClick = onImportInboxSms,
                                enabled = !uiState.isImporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_import_sms_button")
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Haka SMS", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenSmsDiagnostic,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_diagnose_sms_button")
                            ) {
                                Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Hijery SMS", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Backup & Restore card for switching phones
            item {
                ElevatedCard(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Backup,
                                contentDescription = stringResource(R.string.desc_backup_save),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tahiry & Famindrana Finday",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Tahirizo ho rakitra ny angona rehetra (${uiState.allTransactionsCount} fifanakalozana + tabilao sarany) raha hiova finday na hametraka APK vaovao.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSaveBackup,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("backup_save_button")
                            ) {
                                Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tahirizo", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onShareBackup,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("backup_share_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Zarao", maxLines = 1)
                            }
                        }

                        FilledTonalButton(
                            onClick = onRestoreBackup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_restore_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = stringResource(R.string.desc_backup_restore),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Hampiditra Tahiry efa misy (.json)")
                        }
                    }
                }
            }

            item { SettingsSectionLabel("FIAROVANA & LISANSA") }

            // App Lock & Offline Recovery card
            item {
                AppLockSettingsCard(
                    isLockEnabled = isLockEnabled,
                    autoLockOnBackground = autoLockOnBackground,
                    isDeviceSecure = isDeviceSecure,
                    onToggleAutoLock = onToggleAutoLock,
                    onEnableLock = onEnableLock,
                    onVerifyCurrentPin = onVerifyCurrentPin,
                    onChangePin = onChangePin,
                    onRegenerateRecoveryCode = onRegenerateRecoveryCode,
                    onDisableLock = onDisableLock,
                    onLockNow = onLockNow
                )
            }

            // Offline License card
            if (licenseStatus != null) {
                item {
                    LicenseSettingsCard(
                        status = licenseStatus,
                        onOpenActivateDialog = onOpenLicenseDialog,
                        onOpenWhatsAppOrder = onOpenWhatsAppOrder,
                        onCopyDeviceId = onCopyDeviceId
                    )
                }
            }

            item { SettingsSectionLabel("TABILAO SARANY & FAKTIOARA") }

            // Fee Brackets Toggle Card + Collapsible Table
            item {
                ElevatedCard(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TableChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tabilao sarany (Dépôt & Afindra)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Sokajy sarany miisa ${uiState.feeBrackets.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { showFeeBracketsTable = !showFeeBracketsTable },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_fee_brackets_button")
                        ) {
                            Icon(
                                imageVector = if (showFeeBracketsTable) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (showFeeBracketsTable) "Hidio ny tabilao" else "Sokafy ny tabilao")
                        }
                    }
                }
            }

            if (showFeeBracketsTable) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showAddDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_fee_bracket_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.desc_add_bracket),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Hanampy", maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = onRecalculateDepotProfits,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("recalculate_profits_button")
                            ) {
                                Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Hamerina kajy", maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_fee_brackets_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = stringResource(R.string.desc_reset_brackets),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Avereno ny tabilao fototra", maxLines = 1)
                        }
                    }
                }

                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Vola (Ar)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1.6f)
                            )
                            Text(
                                text = "Mandefa",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(0.8f)
                            )
                            Text(
                                text = "Maka",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(0.8f)
                            )
                            Spacer(Modifier.width(96.dp))
                        }
                    }
                }

                items(
                    items = uiState.feeBrackets,
                    key = { it.id }
                ) { bracket ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.small,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fee_bracket_row_${bracket.id}")
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${Formatters.formatNumber(bracket.minAmount)} – ${Formatters.formatNumber(bracket.maxAmount)}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    modifier = Modifier.weight(1.6f)
                                )
                                Text(
                                    text = Formatters.formatNumber(bracket.mandefaSyMakaK),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(0.8f)
                                )
                                Text(
                                    text = Formatters.formatNumber(bracket.vidinyMakaL),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(0.8f)
                                )
                                IconButton(
                                    onClick = { editingBracket = bracket },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("edit_bracket_${bracket.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = stringResource(R.string.desc_edit),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteFeeBracket(bracket.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_bracket_${bracket.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.desc_delete),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }

            // MVola & Orange Facture Fee Brackets Toggle Card + Collapsible Table
            item {
                ElevatedCard(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TableChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tabilao Faktiora (MVola & Orange)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Sokajy Faktiora miisa ${uiState.factureBrackets.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { showFactureBracketsTable = !showFactureBracketsTable },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_facture_brackets_button")
                        ) {
                            Icon(
                                imageVector = if (showFactureBracketsTable) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (showFactureBracketsTable) "Hidio ny tabilao" else "Sokafy ny tabilao")
                        }
                    }
                }
            }

            if (showFactureBracketsTable) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showAddFactureDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_facture_bracket_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.desc_add_bracket),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Hanampy", maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = onRecalculateFactureProfits,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("recalculate_facture_profits_button")
                            ) {
                                Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Hamerina kajy", maxLines = 1)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSetAllFactureFraisJ(0L) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("set_facture_j_zero_button")
                            ) {
                                Text("Miala: 0 Ar", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onSetAllFactureFraisJ(500L) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("set_facture_j_500_button")
                            ) {
                                Text("Miala: 500 Ar", maxLines = 1)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSetAllFactureSaranyK(600L) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("set_facture_k_600_button")
                            ) {
                                Text("Sarany: 600 Ar", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onSetAllFactureSaranyK(0L) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("set_facture_k_zero_button")
                            ) {
                                Text("Sarany: 0 Ar", maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = { showResetFactureConfirm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_facture_brackets_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = stringResource(R.string.desc_reset_brackets),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Avereno ny tabilao fototra", maxLines = 1)
                        }
                    }
                }

                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Vola (Ar)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1.4f)
                            )
                            Text(
                                text = "Bonus",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(0.55f)
                            )
                            Text(
                                text = "Miala",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(0.55f)
                            )
                            Text(
                                text = "Sarany",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(0.55f)
                            )
                            Spacer(Modifier.width(96.dp))
                        }
                    }
                }

                items(
                    items = uiState.factureBrackets,
                    key = { "facture_${it.id}" }
                ) { bracket ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.small,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("facture_bracket_row_${bracket.id}")
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${Formatters.formatNumber(bracket.minAmount)} – ${Formatters.formatNumber(bracket.maxAmount)}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    modifier = Modifier.weight(1.4f)
                                )
                                Text(
                                    text = Formatters.formatNumber(bracket.bonusI),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(0.55f)
                                )
                                Text(
                                    text = Formatters.formatNumber(bracket.vidinyMandefaJ),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(0.55f)
                                )
                                Text(
                                    text = Formatters.formatNumber(bracket.saranyK),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = DepotEmerald,
                                    modifier = Modifier.weight(0.55f)
                                )
                                IconButton(
                                    onClick = { editingFactureBracket = bracket },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("edit_facture_bracket_${bracket.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = stringResource(R.string.desc_edit),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteFactureBracket(bracket.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_facture_bracket_${bracket.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.desc_delete),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }

            item { SettingsSectionLabel("FANAMPIANA & FIFANDRAISANA") }

            // Bottom Support / Contact Card
            item {
                Spacer(Modifier.height(4.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_support_contact_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Laharana ahazoana ahy",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "WhatsApp: ${ShopProfileStore.SUPPORT_WHATSAPP_NUMBER}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenSupportWhatsApp,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("settings_whatsapp_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("WhatsApp", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onDialSupportPhone,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_call_support_button")
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Antsoy", maxLines = 1)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddDialog) {
        EditFeeBracketDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { bracket ->
                showAddDialog = false
                onSaveFeeBracket(bracket)
            }
        )
    }

    editingBracket?.let { bracket ->
        EditFeeBracketDialog(
            initial = bracket,
            onDismiss = { editingBracket = null },
            onSave = { updated ->
                editingBracket = null
                onSaveFeeBracket(updated)
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Hamerina ny tabilao fototra?") },
            text = {
                Text("Ho averina amin'ny sokajy 13 fototra ny sarany rehetra ary ho kajina indray ny Dépôt sy Afindra.")
            },
            confirmButton = {
                Button(onClick = {
                    showResetConfirm = false
                    onResetFeeBrackets()
                }) {
                    Text("Eny, avereno")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Tsia")
                }
            }
        )
    }

    if (showAddFactureDialog) {
        EditFactureBracketDialog(
            initial = null,
            onDismiss = { showAddFactureDialog = false },
            onSave = { bracket ->
                showAddFactureDialog = false
                onSaveFactureBracket(bracket)
            }
        )
    }

    editingFactureBracket?.let { bracket ->
        EditFactureBracketDialog(
            initial = bracket,
            onDismiss = { editingFactureBracket = null },
            onSave = { updated ->
                editingFactureBracket = null
                onSaveFactureBracket(updated)
            }
        )
    }

    if (showResetFactureConfirm) {
        AlertDialog(
            onDismissRequest = { showResetFactureConfirm = false },
            title = { Text("Hamerina ny tabilao Faktiora?") },
            text = {
                Text("Ho averina amin'ny sokajy 11 fototra ny tabilao Faktiora (Sarany 600 Ar, Vola miala 500 Ar).")
            },
            confirmButton = {
                Button(onClick = {
                    showResetFactureConfirm = false
                    onResetFactureBrackets()
                }) {
                    Text("Eny, avereno")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetFactureConfirm = false }) {
                    Text("Tsia")
                }
            }
        )
    }
}

@Composable
private fun EditFactureBracketDialog(
    initial: FactureBracketEntity?,
    onDismiss: () -> Unit,
    onSave: (FactureBracketEntity) -> Unit
) {
    var minText by remember { mutableStateOf(initial?.minAmount?.toString() ?: "") }
    var maxText by remember { mutableStateOf(initial?.maxAmount?.toString() ?: "") }
    var iText by remember { mutableStateOf(initial?.bonusI?.toString() ?: "") }
    var jText by remember { mutableStateOf(initial?.vidinyMandefaJ?.toString() ?: "500") }
    var kText by remember { mutableStateOf(initial?.saranyK?.toString() ?: "600") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial == null) "Hanampy sokajy Faktiora" else "Hanova sokajy Faktiora")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { minText = it.filter(Char::isDigit); errorMsg = null },
                        label = { Text("Ambany (Ar)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxText,
                        onValueChange = { maxText = it.filter(Char::isDigit); errorMsg = null },
                        label = { Text("Ambony (Ar)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = iText,
                        onValueChange = { iText = it.filter(Char::isDigit); errorMsg = null },
                        label = { Text("Bonus") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = jText,
                        onValueChange = { jText = it.filter(Char::isDigit); errorMsg = null },
                        label = { Text("Vola miala") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = kText,
                    onValueChange = { kText = it.filter(Char::isDigit); errorMsg = null },
                    label = { Text("Sarany alaina") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("facture_bracket_k_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val min = minText.toLongOrNull()
                val max = maxText.toLongOrNull()
                val bonus = iText.toLongOrNull()
                val frais = jText.toLongOrNull()
                val saranyK = kText.toLongOrNull()
                when {
                    min == null || max == null || bonus == null || frais == null || saranyK == null ->
                        errorMsg = "Fenoy daholo ny isa rehetra."
                    min > max ->
                        errorMsg = "Tsy tokony hihoatra ny Ambony ny Ambany."
                    else -> onSave(
                        FactureBracketEntity(
                            id = initial?.id ?: 0L,
                            minAmount = min,
                            maxAmount = max,
                            bonusI = bonus,
                            vidinyMandefaJ = frais,
                            saranyK = saranyK
                        )
                    )
                }
            }) {
                Text("Tahirizo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Aoka ihany")
            }
        }
    )
}

@Composable
private fun EditFeeBracketDialog(
    initial: FeeBracketEntity?,
    onDismiss: () -> Unit,
    onSave: (FeeBracketEntity) -> Unit
) {
    var minText by remember { mutableStateOf(initial?.minAmount?.toString() ?: "") }
    var maxText by remember { mutableStateOf(initial?.maxAmount?.toString() ?: "") }
    var kText by remember { mutableStateOf(initial?.mandefaSyMakaK?.toString() ?: "") }
    var lText by remember { mutableStateOf(initial?.vidinyMakaL?.toString() ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial == null) "Hanampy sokajy sarany" else "Hanova sokajy sarany")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { minText = it.filter(Char::isDigit); errorMsg = null },
                        label = { Text("Min (Ar)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bracket_min_input")
                    )
                    OutlinedTextField(
                        value = maxText,
                        onValueChange = { maxText = it.filter(Char::isDigit); errorMsg = null },
                        label = { Text("Max (Ar)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bracket_max_input")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kText,
                        onValueChange = { kText = it.filter(Char::isDigit); errorMsg = null },
                        label = { Text("Mandefa/maka") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bracket_k_input")
                    )
                    OutlinedTextField(
                        value = lText,
                        onValueChange = { lText = it.filter(Char::isDigit); errorMsg = null },
                        label = { Text("Vidiny maka") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bracket_l_input")
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val min = minText.toLongOrNull()
                    val max = maxText.toLongOrNull()
                    val k = kText.toLongOrNull()
                    val l = lText.toLongOrNull()
                    when {
                        min == null || max == null || k == null || l == null ->
                            errorMsg = "Fenoy daholo ny isa rehetra."
                        min > max ->
                            errorMsg = "Tsy tokony hihoatra ny Max ny Min."
                        else -> onSave(
                            FeeBracketEntity(
                                id = initial?.id ?: 0L,
                                minAmount = min,
                                maxAmount = max,
                                mandefaSyMakaK = k,
                                vidinyMakaL = l
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_bracket_button")
            ) {
                Text("Tahirizo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Aoka ihany")
            }
        }
    )
}

@Composable
private fun SettingsSectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
    )
}

