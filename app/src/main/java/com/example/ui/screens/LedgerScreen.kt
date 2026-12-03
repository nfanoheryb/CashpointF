package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MvolaTransactionEntity
import com.example.ui.model.Formatters
import com.example.ui.theme.DepotEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.CashPointUiState
import com.example.ui.viewmodel.LedgerViewMode
import com.example.ui.viewmodel.TypeFilter

@Composable
fun LedgerScreen(
    uiState: CashPointUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectTypeFilter: (TypeFilter) -> Unit,
    onSelectViewMode: (LedgerViewMode) -> Unit,
    onOpenPasteDialog: () -> Unit,
    onOpenExportDialog: () -> Unit,
    onSelectTransaction: (MvolaTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header + Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tabilao MVola",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "${uiState.filteredTransactions.size} amin'ny ${uiState.allTransactionsCount} voatahiry",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = onOpenPasteDialog,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ledger_paste_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentPaste,
                        contentDescription = stringResource(R.string.desc_paste_sms)
                    )
                }

                FilledTonalIconButton(
                    onClick = onOpenExportDialog,
                    enabled = uiState.filteredTransactions.isNotEmpty(),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ledger_export_csv_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileDownload,
                        contentDescription = stringResource(R.string.desc_export_csv)
                    )
                }
            }
        }

        // Search input
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("ledger_search_input"),
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null)
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.testTag("ledger_clear_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = stringResource(R.string.desc_clear_search)
                        )
                    }
                }
            },
            placeholder = { Text("Hitady Anarana, Laharana, na Ref...") }
        )

        // Filter chips + View mode switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(TypeFilter.entries) { filter ->
                    FilterChip(
                        selected = uiState.typeFilter == filter,
                        onClick = { onSelectTypeFilter(filter) },
                        label = { Text(filter.label, maxLines = 1) },
                        modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                    )
                }
            }
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            LedgerViewMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = uiState.ledgerViewMode == mode,
                    onClick = { onSelectViewMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = LedgerViewMode.entries.size
                    ),
                    icon = {
                        Icon(
                            imageVector = if (mode == LedgerViewMode.TABLE) {
                                Icons.Filled.TableChart
                            } else {
                                Icons.Filled.ViewAgenda
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("view_mode_${mode.name.lowercase()}")
                ) {
                    Text(mode.label)
                }
            }
        }

        if (uiState.filteredTransactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (uiState.allTransactionsCount == 0) {
                            "Tsy mbola misy SMS MVola voatahiry"
                        } else {
                            "Tsy misy mifanaraka amin'ny fikarohana"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Apetaho ny SMS na ahitsio ny sivana etsy ambony.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(onClick = onOpenPasteDialog) {
                            Text("Coller SMS")
                        }
                        if (uiState.searchQuery.isNotEmpty() || uiState.typeFilter != TypeFilter.ALL) {
                            OutlinedButton(onClick = {
                                onSearchQueryChange("")
                                onSelectTypeFilter(TypeFilter.ALL)
                            }) {
                                Text("Esory ny sivana")
                            }
                        }
                    }
                }
            }
        } else {
            when (uiState.ledgerViewMode) {
                LedgerViewMode.TABLE -> ExcelLedgerTable(
                    transactions = uiState.filteredTransactions,
                    onSelectTransaction = onSelectTransaction,
                    modifier = Modifier.weight(1f)
                )

                LedgerViewMode.CARDS -> LedgerCardsList(
                    transactions = uiState.filteredTransactions,
                    onSelectTransaction = onSelectTransaction,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExcelLedgerTable(
    transactions: List<MvolaTransactionEntity>,
    onSelectTransaction: (MvolaTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val horizontalScroll = rememberScrollState()
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    val totalH = transactions.sumOf { it.amountH }
    val totalI = transactions.sumOf { it.bonusI }
    val totalJ = transactions.sumOf { it.fraisJ }
    val totalK = transactions.sumOf { it.mandefaSyMakaK }
    val totalL = transactions.sumOf { it.vidinyMakaL }
    val totalM = transactions.sumOf { it.tombonyM }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp)
            .border(1.dp, borderColor, MaterialTheme.shapes.small)
    ) {
        // Synchronized horizontal scroll container for header + rows + totals
        Column(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(horizontalScroll)
        ) {
            // Header Row
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExcelHeaderCell("Karazana", 86.dp)
                ExcelHeaderCell("ID (Ref)", 118.dp)
                ExcelHeaderCell("Ambimbola", 114.dp, TextAlign.End)
                ExcelHeaderCell("Anarana", 156.dp)
                ExcelHeaderCell("Laharana", 110.dp)
                ExcelHeaderCell("Daty", 84.dp)
                ExcelHeaderCell("Ora", 64.dp)
                ExcelHeaderCell("Vola (H)", 106.dp, TextAlign.End)
                ExcelHeaderCell("Bonus (I)", 94.dp, TextAlign.End)
                ExcelHeaderCell("Frais (J)", 92.dp, TextAlign.End)
                ExcelHeaderCell("Mandefa/Maka (K)", 126.dp, TextAlign.End)
                ExcelHeaderCell("Vidiny Maka (L)", 120.dp, TextAlign.End)
                ExcelHeaderCell("Tombony (M)", 114.dp, TextAlign.End)
            }
            HorizontalDivider(color = borderColor)

            // Rows
            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(
                    items = transactions,
                    key = { _, tx -> tx.id }
                ) { index, tx ->
                    val rowBg = if (index % 2 == 0) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    Row(
                        modifier = Modifier
                            .background(rowBg)
                            .clickable { onSelectTransaction(tx) }
                            .padding(vertical = 10.dp)
                            .testTag("excel_row_${tx.refId}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(86.dp)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            TypeBadge(type = tx.type)
                        }
                        ExcelMonoCell(tx.refId, 118.dp, TextAlign.Start)
                        ExcelMonoCell(Formatters.formatNumber(tx.solde), 114.dp, TextAlign.End)
                        ExcelTextCell(tx.name, 156.dp)
                        ExcelMonoCell(tx.phoneNumber, 110.dp, TextAlign.Start)
                        ExcelMonoCell(tx.dateText, 84.dp, TextAlign.Start)
                        ExcelMonoCell(tx.timeText, 64.dp, TextAlign.Start)
                        ExcelMonoCell(Formatters.formatNumber(tx.amountH), 106.dp, TextAlign.End, bold = true)
                        ExcelMonoCell(Formatters.formatNumber(tx.bonusI), 94.dp, TextAlign.End)
                        ExcelMonoCell(Formatters.formatNumber(tx.fraisJ), 92.dp, TextAlign.End)
                        ExcelMonoCell(Formatters.formatNumber(tx.mandefaSyMakaK), 126.dp, TextAlign.End)
                        ExcelMonoCell(Formatters.formatNumber(tx.vidinyMakaL), 120.dp, TextAlign.End)
                        ExcelMonoCell(
                            text = Formatters.formatNumber(tx.tombonyM),
                            width = 114.dp,
                            align = TextAlign.End,
                            bold = true,
                            color = if (tx.tombonyM >= 0) DepotEmerald else MaterialTheme.colorScheme.error
                        )
                    }
                    HorizontalDivider(color = borderColor.copy(alpha = 0.5f))
                }
            }

            // Totals Footer Row
            HorizontalDivider(color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExcelTextCell("TOTALY (${transactions.size})", 86.dp + 118.dp + 114.dp + 156.dp + 110.dp + 84.dp + 64.dp, bold = true)
                ExcelMonoCell(Formatters.formatNumber(totalH), 106.dp, TextAlign.End, bold = true)
                ExcelMonoCell(Formatters.formatNumber(totalI), 94.dp, TextAlign.End, bold = true)
                ExcelMonoCell(Formatters.formatNumber(totalJ), 92.dp, TextAlign.End, bold = true)
                ExcelMonoCell(Formatters.formatNumber(totalK), 126.dp, TextAlign.End, bold = true)
                ExcelMonoCell(Formatters.formatNumber(totalL), 120.dp, TextAlign.End, bold = true)
                ExcelMonoCell(
                    text = Formatters.formatNumber(totalM),
                    width = 114.dp,
                    align = TextAlign.End,
                    bold = true,
                    color = if (totalM >= 0) DepotEmerald else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun ExcelHeaderCell(
    text: String,
    width: Dp,
    align: TextAlign = TextAlign.Start
) {
    Text(
        text = text,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun ExcelTextCell(
    text: String,
    width: Dp,
    bold: Boolean = false
) {
    Text(
        text = text,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun ExcelMonoCell(
    text: String,
    width: Dp,
    align: TextAlign,
    bold: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Text(
        text = text,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 8.dp),
        style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        ),
        color = color,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun LedgerCardsList(
    transactions: List<MvolaTransactionEntity>,
    onSelectTransaction: (MvolaTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
            items = transactions,
            key = { it.id }
        ) { tx ->
            ElevatedCard(
                onClick = { onSelectTransaction(tx) },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ledger_card_${tx.refId}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TypeBadge(type = tx.type)
                            Text(
                                text = "Ref: ${tx.refId}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${tx.dateText} • ${tx.timeText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tx.phoneNumber,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            MonoAmountText(
                                amount = tx.amountH,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tombony: ${Formatters.formatAr(tx.tombonyM)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (tx.tombonyM >= 0) DepotEmerald else MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CardMiniChip("I:${Formatters.formatNumber(tx.bonusI)}")
                            CardMiniChip("J:${Formatters.formatNumber(tx.fraisJ)}")
                            CardMiniChip("K:${Formatters.formatNumber(tx.mandefaSyMakaK)}")
                            CardMiniChip("L:${Formatters.formatNumber(tx.vidinyMakaL)}")
                            CardMiniChip("Solde:${Formatters.formatNumber(tx.solde)}")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun CardMiniChip(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFontFamily
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
    )
}
