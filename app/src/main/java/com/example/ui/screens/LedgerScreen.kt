package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.model.Formatters
import com.example.ui.model.PeriodMode
import com.example.ui.theme.DepotEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RetraitAmber
import com.example.ui.viewmodel.CashPointUiState
import com.example.ui.viewmodel.LedgerViewMode
import com.example.ui.viewmodel.OperatorFilter
import com.example.ui.viewmodel.TypeFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    uiState: CashPointUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectDateStartMillis: (Long?) -> Unit,
    onSelectOperatorFilter: (OperatorFilter) -> Unit,
    onSelectTypeFilter: (TypeFilter) -> Unit,
    onSelectViewMode: (LedgerViewMode) -> Unit,
    onOpenPasteDialog: () -> Unit,
    onOpenExportDialog: () -> Unit,
    onRequestValidate: (MvolaTransactionEntity) -> Unit,
    onSelectTransaction: (MvolaTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showDateMenu by remember { mutableStateOf(false) }
    val todayStart = remember { Formatters.periodBounds(PeriodMode.DAILY, 0).first }
    val yesterdayStart = remember { Formatters.periodBounds(PeriodMode.DAILY, -1).first }
    val descFilterDate = stringResource(R.string.desc_filter_date)
    val descExportCsv = stringResource(R.string.desc_export_csv)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tabilao",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "${uiState.filteredTransactions.size} amin'ny ${uiState.allTransactionsCount} voatahiry",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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

                FilledTonalButton(
                    onClick = onOpenExportDialog,
                    enabled = uiState.filteredTransactions.isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics { contentDescription = descExportCsv }
                        .testTag("ledger_export_csv_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Excel", maxLines = 1)
                }
            }
        }

        // Single-row compact search field + inline Daty dropdown trigger
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .weight(1f)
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
                placeholder = {
                    Text(
                        text = "Hitady anarana, ref...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )

            Box {
                val selectedDate = uiState.selectedDateStartMillis
                val isDateSelected = selectedDate != null
                val dateButtonLabel = when (selectedDate) {
                    null -> "Daty"
                    todayStart -> "Anio"
                    yesterdayStart -> "Omaly"
                    else -> Formatters.formatCompactDate(selectedDate)
                }
                Surface(
                    onClick = { showDateMenu = true },
                    shape = MaterialTheme.shapes.small,
                    color = if (isDateSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isDateSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .minimumInteractiveComponentSize()
                        .semantics { contentDescription = descFilterDate }
                        .testTag("ledger_date_picker_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (isDateSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = dateButtonLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isDateSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1
                        )
                    }
                }

                DropdownMenu(
                    expanded = showDateMenu,
                    onDismissRequest = { showDateMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Anio") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Today,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = if (selectedDate == todayStart) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            showDateMenu = false
                            onSelectDateStartMillis(if (selectedDate == todayStart) null else todayStart)
                        },
                        modifier = Modifier.testTag("ledger_date_today_chip")
                    )
                    DropdownMenuItem(
                        text = { Text("Omaly") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = if (selectedDate == yesterdayStart) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            showDateMenu = false
                            onSelectDateStartMillis(if (selectedDate == yesterdayStart) null else yesterdayStart)
                        },
                        modifier = Modifier.testTag("ledger_date_yesterday_chip")
                    )
                    DropdownMenuItem(
                        text = {
                            val isCustom = selectedDate != null &&
                                selectedDate != todayStart &&
                                selectedDate != yesterdayStart
                            Text(
                                if (isCustom) {
                                    "Kalandrie (${Formatters.formatShortDate(selectedDate)})"
                                } else {
                                    "Hisafidy amin'ny kalandrie"
                                }
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showDateMenu = false
                            showDatePicker = true
                        },
                        modifier = Modifier.testTag("ledger_date_calendar_item")
                    )
                    if (selectedDate != null) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Daty rehetra (Esory)") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showDateMenu = false
                                onSelectDateStartMillis(null)
                            },
                            modifier = Modifier.testTag("ledger_clear_date_chip")
                        )
                    }
                }
            }
        }

        // Operator filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(OperatorFilter.entries) { opFilter ->
                FilterChip(
                    selected = uiState.ledgerOperatorFilter == opFilter,
                    onClick = { onSelectOperatorFilter(opFilter) },
                    label = { Text(opFilter.label, maxLines = 1) },
                    modifier = Modifier.testTag("ledger_operator_${opFilter.name.lowercase()}")
                )
            }
        }

        // Type filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(TypeFilter.entries) { filter ->
                val label = if (filter == TypeFilter.PENDING_VALIDATION && uiState.pendingValidationTransactions.isNotEmpty()) {
                    "${filter.label} (${uiState.pendingValidationTransactions.size})"
                } else {
                    filter.label
                }
                FilterChip(
                    selected = uiState.typeFilter == filter,
                    onClick = { onSelectTypeFilter(filter) },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                )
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

        if (uiState.filteredTransactions.isNotEmpty()) {
            val filteredAmountH = remember(uiState.filteredTransactions) {
                uiState.filteredTransactions.sumOf { it.amountH }
            }
            val filteredBonusI = remember(uiState.filteredTransactions) {
                uiState.filteredTransactions.sumOf { it.bonusI }
            }
            val filteredFraisJ = remember(uiState.filteredTransactions) {
                uiState.filteredTransactions.sumOf { it.fraisJ }
            }
            val filteredProfitM = remember(uiState.filteredTransactions) {
                uiState.filteredTransactions.sumOf { it.tombonyM }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("ledger_filtered_summary_ribbon")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.1f)) {
                        Text(
                            text = "Vola",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatAr(filteredAmountH),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(0.95f)
                    ) {
                        Text(
                            text = "Bonus / Miala",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${Formatters.formatNumber(filteredBonusI)} / ${Formatters.formatNumber(filteredFraisJ)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Tombony",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatAr(filteredProfitM),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (filteredProfitM >= 0L) DepotEmerald else MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
                            "Tsy mbola misy SMS voatahiry"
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
                        if (uiState.searchQuery.isNotEmpty() ||
                            uiState.selectedDateStartMillis != null ||
                            uiState.typeFilter != TypeFilter.ALL ||
                            uiState.ledgerOperatorFilter != OperatorFilter.ALL
                        ) {
                            OutlinedButton(onClick = {
                                onSearchQueryChange("")
                                onSelectDateStartMillis(null)
                                onSelectOperatorFilter(OperatorFilter.ALL)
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
                    onRequestValidate = onRequestValidate,
                    onSelectTransaction = onSelectTransaction,
                    modifier = Modifier.weight(1f)
                )

                LedgerViewMode.CARDS -> LedgerCardsList(
                    transactions = uiState.filteredTransactions,
                    onRequestValidate = onRequestValidate,
                    onSelectTransaction = onSelectTransaction,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = uiState.selectedDateStartMillis?.let {
            Formatters.localDayStartToUtcPickerMillis(it)
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedUtc = datePickerState.selectedDateMillis
                        onSelectDateStartMillis(
                            pickedUtc?.let { Formatters.utcPickerMillisToLocalDayStart(it) }
                        )
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("ledger_date_picker_confirm")
                ) {
                    Text("Ekena")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Aoka ihany")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun ExcelLedgerTable(
    transactions: List<MvolaTransactionEntity>,
    onRequestValidate: (MvolaTransactionEntity) -> Unit,
    onSelectTransaction: (MvolaTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val horizontalScroll = rememberScrollState()
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    val tableWidth = 1630.dp
    val totalH = remember(transactions) { transactions.sumOf { it.amountH } }
    val totalI = remember(transactions) { transactions.sumOf { it.bonusI } }
    val totalJ = remember(transactions) { transactions.sumOf { it.fraisJ } }
    val totalK = remember(transactions) { transactions.sumOf { it.mandefaSyMakaK } }
    val totalL = remember(transactions) { transactions.sumOf { it.vidinyMakaL } }
    val totalM = remember(transactions) { transactions.sumOf { it.tombonyM } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp)
            .border(1.dp, borderColor, MaterialTheme.shapes.small)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(horizontalScroll)
        ) {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExcelHeaderCell("Mpandraharaha", 96.dp)
                ExcelHeaderCell("Karazana", 86.dp)
                ExcelHeaderCell("ID (Ref)", 148.dp)
                ExcelHeaderCell("Ambimbola", 112.dp, TextAlign.End)
                ExcelHeaderCell("Anarana", 156.dp)
                ExcelHeaderCell("Laharana", 110.dp)
                ExcelHeaderCell("Daty", 84.dp)
                ExcelHeaderCell("Ora", 64.dp)
                ExcelHeaderCell("Vola", 106.dp, TextAlign.End)
                ExcelHeaderCell("Bonus", 94.dp, TextAlign.End)
                ExcelHeaderCell("Vola miala", 110.dp, TextAlign.End)
                ExcelHeaderCell("Sarany", 112.dp, TextAlign.End)
                ExcelHeaderCell("Vidiny maka", 120.dp, TextAlign.End)
                ExcelHeaderCell("Tombony", 114.dp, TextAlign.End)
                ExcelHeaderCell("Fanamarinana", 118.dp)
            }
            HorizontalDivider(modifier = Modifier.width(tableWidth), color = borderColor)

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
                                .width(96.dp)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            OperatorBadge(operator = tx.operator)
                        }
                        Box(
                            modifier = Modifier
                                .width(86.dp)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            TypeBadge(type = tx.type)
                        }
                        ExcelMonoCell(tx.refId, 148.dp, TextAlign.Start)
                        ExcelMonoCell(Formatters.formatNumber(tx.solde), 112.dp, TextAlign.End)
                        ExcelTextCell(tx.name, 156.dp)
                        ExcelMonoCell(tx.phoneNumber, 110.dp, TextAlign.Start)
                        ExcelMonoCell(tx.dateText, 84.dp, TextAlign.Start)
                        ExcelMonoCell(tx.timeText, 64.dp, TextAlign.Start)
                        ExcelMonoCell(Formatters.formatNumber(tx.amountH), 106.dp, TextAlign.End, bold = true)
                        ExcelMonoCell(Formatters.formatNumber(tx.bonusI), 94.dp, TextAlign.End)
                        ExcelMonoCell(Formatters.formatNumber(tx.fraisJ), 110.dp, TextAlign.End)
                        ExcelMonoCell(Formatters.formatNumber(tx.mandefaSyMakaK), 112.dp, TextAlign.End)
                        ExcelMonoCell(Formatters.formatNumber(tx.vidinyMakaL), 120.dp, TextAlign.End)
                        ExcelMonoCell(
                            text = Formatters.formatNumber(tx.tombonyM),
                            width = 114.dp,
                            align = TextAlign.End,
                            bold = true,
                            color = if (tx.tombonyM >= 0) DepotEmerald else MaterialTheme.colorScheme.error
                        )
                        if (tx.needsValidation) {
                            Text(
                                text = "Hamarino",
                                modifier = Modifier
                                    .width(118.dp)
                                    .clickable { onRequestValidate(tx) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("table_validate_${tx.refId}"),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = RetraitAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            ExcelTextCell(
                                text = "Voamarina",
                                width = 118.dp,
                                bold = false,
                                color = DepotEmerald
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.width(tableWidth), color = borderColor.copy(alpha = 0.5f))
                }
            }

            HorizontalDivider(modifier = Modifier.width(tableWidth), color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExcelTextCell("TOTALY (${transactions.size})", 96.dp + 86.dp + 148.dp + 112.dp + 156.dp + 110.dp + 84.dp + 64.dp, bold = true)
                ExcelMonoCell(Formatters.formatNumber(totalH), 106.dp, TextAlign.End, bold = true)
                ExcelMonoCell(Formatters.formatNumber(totalI), 94.dp, TextAlign.End, bold = true)
                ExcelMonoCell(Formatters.formatNumber(totalJ), 110.dp, TextAlign.End, bold = true)
                ExcelMonoCell(Formatters.formatNumber(totalK), 112.dp, TextAlign.End, bold = true)
                ExcelMonoCell(Formatters.formatNumber(totalL), 120.dp, TextAlign.End, bold = true)
                ExcelMonoCell(
                    text = Formatters.formatNumber(totalM),
                    width = 114.dp,
                    align = TextAlign.End,
                    bold = true,
                    color = if (totalM >= 0) DepotEmerald else MaterialTheme.colorScheme.error
                )
                ExcelTextCell("", 118.dp)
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
    bold: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Text(
        text = text,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = color,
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
    onRequestValidate: (MvolaTransactionEntity) -> Unit,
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OperatorBadge(operator = tx.operator)
                            TypeBadge(type = tx.type)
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
                                text = "${tx.phoneNumber} • Ref ${tx.refId}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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

                    if (tx.needsValidation) {
                        val validateLabel = if (tx.type == TransactionType.TRANSFERT_MIVOAKA) {
                            "Hamarino ity Afindra ity"
                        } else {
                            "Hamarino ity Dépôt ity"
                        }
                        FilledTonalButton(
                            onClick = { onRequestValidate(tx) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_validate_button_${tx.refId}")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(validateLabel)
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CardMiniChip("Bonus: ${Formatters.formatNumber(tx.bonusI)}")
                                CardMiniChip("Miala: ${Formatters.formatNumber(tx.fraisJ)}")
                                CardMiniChip("Solde: ${Formatters.formatNumber(tx.solde)}")
                            }
                            if (tx.mandefaSyMakaK != 0L || tx.vidinyMakaL != 0L) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    CardMiniChip("Sarany: ${Formatters.formatNumber(tx.mandefaSyMakaK)}")
                                    CardMiniChip("Vidiny maka: ${Formatters.formatNumber(tx.vidinyMakaL)}")
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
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
