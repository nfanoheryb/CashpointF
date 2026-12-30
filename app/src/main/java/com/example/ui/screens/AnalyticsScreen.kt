package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.OperatorType
import com.example.data.local.TransactionType
import com.example.ui.model.Formatters
import com.example.ui.model.PeriodMode
import com.example.ui.theme.AirtelBrand
import com.example.ui.theme.AirtelBrandTint
import com.example.ui.theme.CashSlate
import com.example.ui.theme.CashSlateTint
import com.example.ui.theme.DepotEmerald
import com.example.ui.theme.DepotEmeraldTint
import com.example.ui.theme.FacturePurple
import com.example.ui.theme.FacturePurpleTint
import com.example.ui.theme.FahanaBlue
import com.example.ui.theme.FahanaBlueTint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MvolaGreen
import com.example.ui.theme.MvolaGreenTint
import com.example.ui.theme.OrangeBrand
import com.example.ui.theme.OrangeBrandTint
import com.example.ui.theme.RetraitAmber
import com.example.ui.theme.RetraitAmberTint
import com.example.ui.theme.TransferInTeal
import com.example.ui.theme.TransferInTealTint
import com.example.ui.theme.TransferOutRose
import com.example.ui.theme.TransferOutRoseTint
import com.example.ui.viewmodel.CashPointUiState
import com.example.ui.viewmodel.DashboardMetrics
import com.example.ui.viewmodel.OperatorFilter
import kotlin.math.abs
import kotlin.math.max

private data class DailyProfitBar(
    val dateLabel: String,
    val profit: Long
)

@Composable
fun AnalyticsScreen(
    uiState: CashPointUiState,
    onSelectOperatorFilter: (OperatorFilter) -> Unit,
    onSelectPeriodMode: (PeriodMode) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onResetPeriod: () -> Unit,
    onOpenExportDialog: () -> Unit,
    onOpenLedgerWithType: (TransactionType) -> Unit,
    modifier: Modifier = Modifier
) {
    val periodTx = uiState.periodTransactions

    val dailyBars = remember(periodTx) {
        periodTx
            .groupBy { it.dateText.ifBlank { Formatters.formatShortDate(it.timestampMillis) } }
            .entries
            .map { (date, list) ->
                DailyProfitBar(
                    dateLabel = date.take(5),
                    profit = list.sumOf { it.tombonyM }
                )
            }
            .reversed()
            .takeLast(7)
    }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tatitra & Kajy",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.testTag("analytics_title")
                        )
                        Text(
                            text = "${uiState.metrics.periodLabel} • ${periodTx.size} fifanakalozana",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalButton(
                        onClick = onOpenExportDialog,
                        enabled = uiState.filteredTransactions.isNotEmpty(),
                        modifier = Modifier.testTag("analytics_export_excel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Excel", maxLines = 1)
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(OperatorFilter.entries) { filter ->
                        FilterChip(
                            selected = uiState.dashboardOperatorFilter == filter,
                            onClick = { onSelectOperatorFilter(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("analytics_operator_${filter.name.lowercase()}")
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

            item {
                ProfitTrendChartCard(
                    bars = dailyBars,
                    totalProfit = uiState.metrics.totalProfit
                )
            }

            item {
                OperatorPerformanceCard(transactions = periodTx)
            }

            item {
                MoneyFlowCard(metrics = uiState.metrics)
            }

            item {
                CategoryAnalyticsGrid(
                    transactions = periodTx,
                    metrics = uiState.metrics,
                    onOpenLedgerWithType = onOpenLedgerWithType
                )
            }

            item {
                ExcelExportHighlightCard(
                    transactionCount = uiState.filteredTransactions.size,
                    onOpenExportDialog = onOpenExportDialog
                )
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ProfitTrendChartCard(
    bars: List<DailyProfitBar>,
    totalProfit: Long
) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_profit_chart_card")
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
                Column {
                    Text(
                        text = "Fivoaran'ny Tombony",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (bars.isEmpty()) "Tsy mbola misy antontan'isa" else "Daty farany ${bars.size} isa",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = Formatters.formatAr(totalProfit),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (totalProfit >= 0L) DepotEmerald else MaterialTheme.colorScheme.error
                )
            }

            if (bars.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ampidiro ny SMS mba hahita ny sary fivoaran'ny tombony isan'andro.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val maxAbs = max(bars.maxOf { abs(it.profit) }, 1L).toFloat()
                val positiveColor = DepotEmerald
                val negativeColor = TransferOutRose
                val gridColor = MaterialTheme.colorScheme.outlineVariant

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .padding(top = 6.dp)
                ) {
                    val chartHeight = size.height
                    val slotWidth = size.width / bars.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.56f).coerceIn(14.dp.toPx(), 42.dp.toPx())

                    // Subtle horizontal guides
                    drawLine(
                        color = gridColor.copy(alpha = 0.5f),
                        start = Offset(0f, chartHeight * 0.25f),
                        end = Offset(size.width, chartHeight * 0.25f),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = gridColor.copy(alpha = 0.5f),
                        start = Offset(0f, chartHeight * 0.6f),
                        end = Offset(size.width, chartHeight * 0.6f),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, chartHeight - 2.dp.toPx()),
                        end = Offset(size.width, chartHeight - 2.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    bars.forEachIndexed { idx, bar ->
                        val ratio = (abs(bar.profit).toFloat() / maxAbs).coerceIn(0.08f, 1f)
                        val barHeight = (chartHeight - 10.dp.toPx()) * ratio
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        val top = chartHeight - 2.dp.toPx() - barHeight
                        drawRoundRect(
                            color = if (bar.profit >= 0L) positiveColor else negativeColor,
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    bars.forEach { bar ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = bar.dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = Formatters.formatNumber(bar.profit),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (bar.profit >= 0L) DepotEmerald else MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OperatorPerformanceCard(transactions: List<MvolaTransactionEntity>) {
    val totalVolume = transactions.sumOf { it.amountH }.coerceAtLeast(1L)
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
            Text(
                text = "Fampitahana ny Mpandraharaha",
                style = MaterialTheme.typography.titleMedium
            )

            OperatorType.entries.forEachIndexed { idx, op ->
                val list = transactions.filter { it.operator == op }
                val vol = list.sumOf { it.amountH }
                val profit = list.sumOf { it.tombonyM }
                val fraction = if (transactions.isEmpty()) 0f else (vol.toFloat() / totalVolume.toFloat()).coerceIn(0f, 1f)
                val (brandColor, brandTint) = when (op) {
                    OperatorType.MVOLA -> MvolaGreen to MvolaGreenTint
                    OperatorType.ORANGE_MONEY -> OrangeBrand to OrangeBrandTint
                    OperatorType.AIRTEL_MONEY -> AirtelBrand to AirtelBrandTint
                    OperatorType.CASH -> CashSlate to CashSlateTint
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(brandColor)
                            )
                            Text(
                                text = "${op.label} (${list.size} isa)",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Formatters.formatAr(vol),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "Tombony: ${Formatters.formatAr(profit)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (profit >= 0L) DepotEmerald else MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(brandTint.copy(alpha = 0.55f))
                    ) {
                        if (fraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction.coerceAtLeast(0.03f))
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(brandColor)
                            )
                        }
                    }
                }

                if (idx < OperatorType.entries.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun CategoryAnalyticsGrid(
    transactions: List<MvolaTransactionEntity>,
    metrics: DashboardMetrics,
    onOpenLedgerWithType: (TransactionType) -> Unit
) {
    val profitByType = remember(transactions) {
        TransactionType.entries.associateWith { type ->
            transactions.filter { it.type == type }.sumOf { it.tombonyM }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Antsipiriany araka ny Karazana",
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsCategoryCard(
                title = "Dépôt",
                amount = metrics.totalDepot,
                profit = profitByType[TransactionType.DEPOT] ?: 0L,
                count = metrics.depotCount,
                icon = Icons.Filled.ArrowUpward,
                accentColor = DepotEmerald,
                tintColor = DepotEmeraldTint,
                onClick = { onOpenLedgerWithType(TransactionType.DEPOT) },
                modifier = Modifier.weight(1f)
            )
            AnalyticsCategoryCard(
                title = "Retrait",
                amount = metrics.totalRetrait,
                profit = profitByType[TransactionType.RETRAIT] ?: 0L,
                count = metrics.retraitCount,
                icon = Icons.Filled.ArrowDownward,
                accentColor = RetraitAmber,
                tintColor = RetraitAmberTint,
                onClick = { onOpenLedgerWithType(TransactionType.RETRAIT) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsCategoryCard(
                title = "Fahana",
                amount = metrics.totalFahana,
                profit = profitByType[TransactionType.FAHANA] ?: 0L,
                count = metrics.fahanaCount,
                icon = Icons.Filled.Bolt,
                accentColor = FahanaBlue,
                tintColor = FahanaBlueTint,
                onClick = { onOpenLedgerWithType(TransactionType.FAHANA) },
                modifier = Modifier.weight(1f)
            )
            AnalyticsCategoryCard(
                title = "Faktiora",
                amount = metrics.totalFacture,
                profit = profitByType[TransactionType.FACTURE] ?: 0L,
                count = metrics.factureCount,
                icon = Icons.Filled.Receipt,
                accentColor = FacturePurple,
                tintColor = FacturePurpleTint,
                onClick = { onOpenLedgerWithType(TransactionType.FACTURE) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsCategoryCard(
                title = "Afindra Miditra",
                amount = metrics.totalTransfertMiditra,
                profit = profitByType[TransactionType.TRANSFERT_MIDITRA] ?: 0L,
                count = metrics.transfertMiditraCount,
                icon = Icons.Filled.SouthWest,
                accentColor = TransferInTeal,
                tintColor = TransferInTealTint,
                onClick = { onOpenLedgerWithType(TransactionType.TRANSFERT_MIDITRA) },
                modifier = Modifier.weight(1f)
            )
            AnalyticsCategoryCard(
                title = "Afindra Mivoaka",
                amount = metrics.totalTransfertMivoaka,
                profit = profitByType[TransactionType.TRANSFERT_MIVOAKA] ?: 0L,
                count = metrics.transfertMivoakaCount,
                icon = Icons.Filled.NorthEast,
                accentColor = TransferOutRose,
                tintColor = TransferOutRoseTint,
                onClick = { onOpenLedgerWithType(TransactionType.TRANSFERT_MIVOAKA) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AnalyticsCategoryCard(
    title: String,
    amount: Long,
    profit: Long,
    count: Int,
    icon: ImageVector,
    accentColor: Color,
    tintColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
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
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${count}x",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                text = "Tombony: ${Formatters.formatAr(profit)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (profit >= 0L) DepotEmerald else MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExcelExportHighlightCard(
    transactionCount: Int,
    onOpenExportDialog: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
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
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tatitra Excel (.xlsx) misy takelaka 2",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Avoaka ho rakitra Excel tena izy misy Fifanakalozana + Famintinana sy raikipohy SUM.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onOpenExportDialog,
                enabled = transactionCount > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analytics_full_export_button")
            ) {
                Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Hamoaka Excel (.xlsx) — $transactionCount isa")
            }
        }
    }
}
