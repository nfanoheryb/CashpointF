package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MvolaTransactionEntity
import com.example.license.LicenseState
import com.example.license.LicenseStatus
import com.example.ui.model.Formatters
import com.example.ui.model.PeriodMode
import com.example.ui.theme.DepotEmerald
import com.example.ui.theme.DepotEmeraldTint
import com.example.ui.theme.FacturePurple
import com.example.ui.theme.FacturePurpleTint
import com.example.ui.theme.FahanaBlue
import com.example.ui.theme.FahanaBlueTint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RetraitAmber
import com.example.ui.theme.RetraitAmberTint
import com.example.ui.theme.TransferInTeal
import com.example.ui.theme.TransferInTealTint
import com.example.ui.theme.TransferOutRose
import com.example.ui.theme.TransferOutRoseTint
import com.example.ui.viewmodel.CashPointUiState
import com.example.ui.viewmodel.DashboardMetrics
import com.example.ui.viewmodel.OperatorFilter

@Composable
fun DashboardScreen(
    uiState: CashPointUiState,
    shopName: String,
    shopPhone: String,
    hasSmsPermissions: Boolean,
    onRequestSmsPermissions: () -> Unit,
    onSelectOperatorFilter: (OperatorFilter) -> Unit,
    onSelectPeriodMode: (PeriodMode) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onResetPeriod: () -> Unit,
    onOpenPasteDialog: () -> Unit,
    onImportInboxSms: () -> Unit,
    onOpenExportDialog: () -> Unit,
    onOpenLedger: () -> Unit,
    onOpenPendingValidationQueue: () -> Unit,
    onValidateFirstPending: (MvolaTransactionEntity) -> Unit,
    onSelectTransaction: (MvolaTransactionEntity) -> Unit,
    licenseStatus: LicenseStatus? = null,
    onOpenLicenseDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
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
                BrandTopHeader(
                    shopName = shopName,
                    shopPhone = shopPhone,
                    hasSmsPermissions = hasSmsPermissions,
                    onRequestSmsPermissions = onRequestSmsPermissions
                )
            }

            if (licenseStatus?.state == LicenseState.TRIAL_ACTIVE) {
                item {
                    TrialStatusBanner(
                        remainingMillis = licenseStatus.remainingMillis,
                        deviceId = licenseStatus.deviceId,
                        onOpenLicenseDialog = onOpenLicenseDialog
                    )
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(OperatorFilter.entries) { filter ->
                        FilterChip(
                            selected = uiState.dashboardOperatorFilter == filter,
                            onClick = { onSelectOperatorFilter(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("dashboard_operator_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                PeriodSelectorBar(
                    periodMode = uiState.periodMode,
                    periodOffset = uiState.periodOffset,
                    periodLabel = uiState.metrics.periodLabel,
                    onSelectPeriodMode = onSelectPeriodMode,
                    onStepPeriod = onStepPeriod,
                    onResetPeriod = onResetPeriod
                )
            }

            if (uiState.pendingValidationTransactions.isNotEmpty()) {
                item {
                    PendingValidationBanner(
                        pendingCount = uiState.pendingValidationTransactions.size,
                        onValidateNext = {
                            onValidateFirstPending(uiState.pendingValidationTransactions.first())
                        },
                        onViewPendingInLedger = onOpenPendingValidationQueue
                    )
                }
            }

            item {
                HeroProfitCard(metrics = uiState.metrics)
            }

            item {
                CombinedSoldeComparisonCard(metrics = uiState.metrics)
            }

            item {
                DepotVsRetraitComparisonCard(metrics = uiState.metrics)
            }

            item {
                MoneyFlowCard(metrics = uiState.metrics)
            }

            item {
                CategoryBreakdownGrid(metrics = uiState.metrics)
            }

            item {
                QuickActionButtonsRow(
                    isImporting = uiState.isImporting,
                    canExport = uiState.allTransactionsCount > 0,
                    onOpenPasteDialog = onOpenPasteDialog,
                    onImportInboxSms = onImportInboxSms,
                    onOpenExportDialog = onOpenExportDialog
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Fifanakalozana farany (${uiState.periodTransactions.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(
                        onClick = onOpenLedger,
                        modifier = Modifier.testTag("dashboard_view_all_ledger_button")
                    ) {
                        Text("Tabilao rehetra")
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (uiState.periodTransactions.isEmpty()) {
                item {
                    EmptyPeriodCard(
                        onOpenPasteDialog = onOpenPasteDialog,
                        onImportInboxSms = onImportInboxSms
                    )
                }
            } else {
                items(
                    items = uiState.periodTransactions.take(6),
                    key = { it.id }
                ) { tx ->
                    CompactTransactionRowCard(
                        tx = tx,
                        onClick = { onSelectTransaction(tx) }
                    )
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun BrandTopHeader(
    shopName: String,
    shopPhone: String,
    hasSmsPermissions: Boolean,
    onRequestSmsPermissions: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = shopName,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("dashboard_shop_name")
            )
            Text(
                text = "MVola • Orange Money • Airtel Money",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (shopPhone.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = shopPhone,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("dashboard_shop_phone")
                    )
                }
            }
        }

        Surface(
            color = if (hasSmsPermissions) DepotEmeraldTint else RetraitAmberTint,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { if (!hasSmsPermissions) onRequestSmsPermissions() }
                .testTag("sms_permission_status_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (hasSmsPermissions) Icons.Filled.MarkEmailRead else Icons.Filled.Sms,
                    contentDescription = stringResource(R.string.desc_sms_status),
                    tint = if (hasSmsPermissions) DepotEmerald else RetraitAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (hasSmsPermissions) "SMS mandeha ho azy" else "Alefaso ny SMS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (hasSmsPermissions) DepotEmerald else RetraitAmber
                )
            }
        }
    }
}

@Composable
private fun TrialStatusBanner(
    remainingMillis: Long,
    deviceId: String,
    onOpenLicenseDialog: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_trial_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Andrana 2 andro • Sisa ${formatLicenseRemaining(remainingMillis)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "ID: $deviceId",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }
            FilledTonalButton(
                onClick = onOpenLicenseDialog,
                modifier = Modifier.testTag("dashboard_trial_license_button")
            ) {
                Text("Lakile")
            }
        }
    }
}

@Composable
private fun PendingValidationBanner(
    pendingCount: Int,
    onValidateNext: () -> Unit,
    onViewPendingInLedger: () -> Unit
) {
    Surface(
        color = RetraitAmberTint,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = RetraitAmber
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fifanakalozana miandry fanamarinana ($pendingCount)",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFF4A2500)
                    )
                    Text(
                        text = "Hamarino tsirairay raha nisy vola miala (J) na tsia alohan'ny firavana.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF6A3800)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onValidateNext,
                    modifier = Modifier.testTag("banner_validate_next_button")
                ) {
                    Text("Hamarino izao")
                }
                TextButton(
                    onClick = onViewPendingInLedger,
                    modifier = Modifier.testTag("banner_view_pending_button")
                ) {
                    Text("Hijery rehetra")
                }
            }
        }
    }
}

@Composable
private fun PeriodSelectorBar(
    periodMode: PeriodMode,
    periodOffset: Int,
    periodLabel: String,
    onSelectPeriodMode: (PeriodMode) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onResetPeriod: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(PeriodMode.entries) { mode ->
                FilterChip(
                    selected = periodMode == mode,
                    onClick = { onSelectPeriodMode(mode) },
                    label = {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("period_chip_${mode.name.lowercase()}")
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onStepPeriod(-1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("period_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.desc_prev_period)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = periodOffset != 0) { onResetPeriod() }
                ) {
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (periodOffset != 0) {
                        Text(
                            text = "Tsindrio raha hiverina ankehitriny",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                IconButton(
                    onClick = { onStepPeriod(1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("period_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.desc_next_period)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroProfitCard(metrics: DashboardMetrics) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0A4F32),
            Color(0xFF0F744B)
        )
    )
    Card(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Tombony Totaly (M) • ${metrics.transactionCount} isa",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatAr(metrics.totalProfit),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color(0xFFFFD166),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(Color.Black.copy(alpha = 0.18f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HeroSubMetric(
                        label = "Ambimbola farany",
                        value = metrics.latestSolde?.let { Formatters.formatAr(it) } ?: "—"
                    )
                    HeroSubMetric(
                        label = "Bonus (I)",
                        value = Formatters.formatAr(metrics.totalBonus)
                    )
                    HeroSubMetric(
                        label = "Vola miala (J)",
                        value = Formatters.formatAr(metrics.totalFrais)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSubMetric(
    label: String,
    value: String
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White
        )
    }
}

@Composable
private fun CombinedSoldeComparisonCard(metrics: DashboardMetrics) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("combined_solde_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fitambaran'ny vola sisa (izy 3)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (metrics.hasAnyCombinedSolde) {
                            Formatters.formatAr(metrics.combinedSoldeToday)
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("combined_solde_total_text")
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Omaly vs Anio",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    val pct = metrics.soldePercentVsYesterday
                    val diff = metrics.soldeDiffVsYesterday
                    val (badgeBg, badgeFg, icon, statusText) = when {
                        pct == null || diff == null -> Quadruple(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.onSurfaceVariant,
                            Icons.AutoMirrored.Filled.TrendingFlat,
                            "Tsy misy omaly"
                        )
                        diff > 0L -> Quadruple(
                            DepotEmeraldTint,
                            DepotEmerald,
                            Icons.AutoMirrored.Filled.TrendingUp,
                            "${Formatters.formatSignedPercent(pct)} niakatra"
                        )
                        diff < 0L -> Quadruple(
                            TransferOutRoseTint,
                            TransferOutRose,
                            Icons.AutoMirrored.Filled.TrendingDown,
                            "${Formatters.formatSignedPercent(pct)} nidina"
                        )
                        else -> Quadruple(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.onSurfaceVariant,
                            Icons.AutoMirrored.Filled.TrendingFlat,
                            "0% mitovy"
                        )
                    }
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("solde_vs_yesterday_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = badgeFg
                            )
                        }
                    }
                    if (metrics.combinedSoldeYesterday != null) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Omaly: ${Formatters.formatAr(metrics.combinedSoldeYesterday)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OperatorSoldePill(
                    label = "MVola",
                    solde = metrics.mvolaLatestSolde,
                    modifier = Modifier.weight(1f)
                )
                OperatorSoldePill(
                    label = "Orange",
                    solde = metrics.orangeLatestSolde,
                    modifier = Modifier.weight(1f)
                )
                OperatorSoldePill(
                    label = "Airtel",
                    solde = metrics.airtelLatestSolde,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun OperatorSoldePill(
    label: String,
    solde: Long?,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = solde?.let { Formatters.formatAr(it) } ?: "—",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DepotVsRetraitComparisonCard(metrics: DashboardMetrics) {
    val totalVolume = metrics.totalDepot + metrics.totalRetrait
    val targetDepotFraction = if (totalVolume > 0L) {
        (metrics.totalDepot.toFloat() / totalVolume.toFloat()).coerceIn(0f, 1f)
    } else {
        0.5f
    }
    val animatedDepotFraction by animateFloatAsState(
        targetValue = targetDepotFraction,
        animationSpec = tween(durationMillis = 450),
        label = "depot_ratio_anim"
    )

    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Fampitahana Dépôt vs Retrait",
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    color = if (metrics.depotPercent >= metrics.retraitPercent) DepotEmeraldTint else RetraitAmberTint,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (totalVolume > 0L) {
                            "Dépôt ${metrics.depotPercent}% • Retrait ${metrics.retraitPercent}%"
                        } else {
                            "0% vs 0%"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (metrics.depotPercent >= metrics.retraitPercent) DepotEmerald else RetraitAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                if (totalVolume > 0L) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (animatedDepotFraction > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .weight(animatedDepotFraction)
                                    .height(18.dp)
                                    .background(DepotEmerald)
                            )
                        }
                        val retraitFraction = (1f - animatedDepotFraction)
                        if (retraitFraction > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .weight(retraitFraction)
                                    .height(18.dp)
                                    .background(RetraitAmber)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(DepotEmerald)
                        )
                        Text(
                            text = "Dépôt (${metrics.depotPercent}%)",
                            style = MaterialTheme.typography.labelLarge,
                            color = DepotEmerald
                        )
                    }
                    MonoAmountText(
                        amount = metrics.totalDepot,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${metrics.depotCount} isa",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = DepotEmerald
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Retrait (${metrics.retraitPercent}%)",
                            style = MaterialTheme.typography.labelLarge,
                            color = RetraitAmber
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(RetraitAmber)
                        )
                    }
                    MonoAmountText(
                        amount = metrics.totalRetrait,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${metrics.retraitCount} isa",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = RetraitAmber
                    )
                }
            }

            Text(
                text = if (totalVolume > 0L) {
                    "${metrics.comparisonSummary} • Fitambarany: ${Formatters.formatAr(totalVolume)} (${metrics.depotCount + metrics.retraitCount} isa)"
                } else {
                    metrics.comparisonSummary
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MoneyFlowCard(metrics: DashboardMetrics) {
    val netFlow = metrics.volaMiditraTotal - metrics.volaMivoakaTotal
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Vola Miditra sy Mivoaka",
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    color = if (netFlow >= 0L) TransferInTealTint else TransferOutRoseTint,
                    shape = RoundedCornerShape(50)
                ) {
                    val sign = if (netFlow > 0L) "+" else ""
                    Text(
                        text = "Elanelana: $sign${Formatters.formatAr(netFlow)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (netFlow >= 0L) TransferInTeal else TransferOutRose,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = TransferInTealTint.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Vola Miditra (${metrics.volaMiditraCount} isa)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TransferInTeal
                        )
                        MonoAmountText(
                            amount = metrics.volaMiditraTotal,
                            style = MaterialTheme.typography.titleSmall,
                            color = TransferInTeal
                        )
                        Text(
                            text = "Retrait + Afindra Miditra",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = TransferOutRoseTint.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Vola Mivoaka (${metrics.volaMivoakaCount} isa)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TransferOutRose
                        )
                        MonoAmountText(
                            amount = metrics.volaMivoakaTotal,
                            style = MaterialTheme.typography.titleSmall,
                            color = TransferOutRose
                        )
                        Text(
                            text = "Dépôt, Fahana, Faktiora, Afindra",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownGrid(metrics: DashboardMetrics) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryMiniCard(
                title = "Dépôt",
                amount = metrics.totalDepot,
                count = metrics.depotCount,
                icon = Icons.Filled.ArrowUpward,
                accentColor = DepotEmerald,
                tintColor = DepotEmeraldTint,
                modifier = Modifier.weight(1f)
            )
            CategoryMiniCard(
                title = "Retrait",
                amount = metrics.totalRetrait,
                count = metrics.retraitCount,
                icon = Icons.Filled.ArrowDownward,
                accentColor = RetraitAmber,
                tintColor = RetraitAmberTint,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryMiniCard(
                title = "Fahana",
                amount = metrics.totalFahana,
                count = metrics.fahanaCount,
                icon = Icons.Filled.Bolt,
                accentColor = FahanaBlue,
                tintColor = FahanaBlueTint,
                modifier = Modifier.weight(1f)
            )
            CategoryMiniCard(
                title = "Faktiora",
                amount = metrics.totalFacture,
                count = metrics.factureCount,
                icon = Icons.Filled.Receipt,
                accentColor = FacturePurple,
                tintColor = FacturePurpleTint,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryMiniCard(
                title = "Afindra Miditra",
                amount = metrics.totalTransfertMiditra,
                count = metrics.transfertMiditraCount,
                icon = Icons.Filled.SouthWest,
                accentColor = TransferInTeal,
                tintColor = TransferInTealTint,
                modifier = Modifier.weight(1f)
            )
            CategoryMiniCard(
                title = "Afindra Mivoaka",
                amount = metrics.totalTransfertMivoaka,
                count = metrics.transfertMivoakaCount,
                icon = Icons.Filled.NorthEast,
                accentColor = TransferOutRose,
                tintColor = TransferOutRoseTint,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CategoryMiniCard(
    title: String,
    amount: Long,
    count: Int,
    icon: ImageVector,
    accentColor: Color,
    tintColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(tintColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor
                )
            }
            Text(
                text = Formatters.formatAr(amount),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$count isa",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickActionButtonsRow(
    isImporting: Boolean,
    canExport: Boolean,
    onOpenPasteDialog: () -> Unit,
    onImportInboxSms: () -> Unit,
    onOpenExportDialog: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onOpenPasteDialog,
            modifier = Modifier
                .weight(1f)
                .testTag("dashboard_paste_sms_button"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Coller SMS", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        FilledTonalButton(
            onClick = onImportInboxSms,
            enabled = !isImporting,
            modifier = Modifier
                .weight(1f)
                .testTag("dashboard_import_inbox_button"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isImporting) "Mamaky..." else "SMS taloha",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        OutlinedButton(
            onClick = onOpenExportDialog,
            enabled = canExport,
            modifier = Modifier
                .weight(0.85f)
                .testTag("dashboard_export_csv_button"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("CSV", maxLines = 1)
        }
    }
}

@Composable
private fun EmptyPeriodCard(
    onOpenPasteDialog: () -> Unit,
    onImportInboxSms: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = "Tsy mbola misy SMS voatahiry amin'ity vanim-potoana ity",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = "Rehefa tonga ny SMS MVola, Orange Money, na Airtel Money dia voavakiny ho azy, na ampidiro amin'ny \"Coller SMS\".",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onImportInboxSms) {
                    Text("Haka SMS taloha")
                }
                OutlinedButton(onClick = onOpenPasteDialog) {
                    Text("Coller SMS")
                }
            }
        }
    }
}

@Composable
private fun CompactTransactionRowCard(
    tx: MvolaTransactionEntity,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_tx_card_${tx.refId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OperatorBadge(operator = tx.operator)
                    TypeBadge(type = tx.type)
                    if (tx.needsValidation) {
                        Surface(
                            color = RetraitAmberTint,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Hamarino",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = RetraitAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = tx.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tx.phoneNumber} • ${tx.dateText} ${tx.timeText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                MonoAmountText(
                    amount = tx.amountH,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Tombony: ${Formatters.formatAr(tx.tombonyM)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (tx.tombonyM >= 0) DepotEmerald else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
