package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.OperatorType
import com.example.data.local.TransactionType
import com.example.ui.model.Formatters
import com.example.ui.model.PeriodMode
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.DepotEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnAmberContainer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class ManualCategory(val label: String) {
    DEPOT("Dépôt"),
    RETRAIT("Retrait"),
    AFINDRA("Afindra"),
    FAHANA("Fahana"),
    FACTURE("Faktiora")
}

data class ManualTransactionDraft(
    val operator: OperatorType,
    val type: TransactionType,
    val senderPhone: String,
    val customerInput: String,
    val amountH: Long,
    val bonusI: Long,
    val fraisJ: Long,
    val refId: String,
    val timestampMillis: Long,
    val note: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionSheet(
    onPreviewProfit: (OperatorType, TransactionType, Long, Long, Long) -> Long,
    onSave: (ManualTransactionDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nowMillis = remember { System.currentTimeMillis() }

    var selectedOperator by remember { mutableStateOf(OperatorType.MVOLA) }
    var selectedCategory by remember { mutableStateOf(ManualCategory.AFINDRA) }
    var isTransferOut by remember { mutableStateOf(true) }

    var senderPhone by remember { mutableStateOf("") }
    var customerInput by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var bonusText by remember { mutableStateOf("") }
    var fraisText by remember { mutableStateOf("0") }
    var refIdText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var selectedDayStartMillis by remember {
        mutableStateOf(Formatters.periodBounds(PeriodMode.DAILY, 0, nowMillis).first)
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedType = when (selectedCategory) {
        ManualCategory.DEPOT -> TransactionType.DEPOT
        ManualCategory.RETRAIT -> TransactionType.RETRAIT
        ManualCategory.AFINDRA -> if (isTransferOut) {
            TransactionType.TRANSFERT_MIVOAKA
        } else {
            TransactionType.TRANSFERT_MIDITRA
        }
        ManualCategory.FAHANA -> TransactionType.FAHANA
        ManualCategory.FACTURE -> TransactionType.FACTURE
    }

    val amountH = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val bonusI = bonusText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val fraisJ = fraisText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val needsFraisWarning = (
        selectedType == TransactionType.TRANSFERT_MIVOAKA ||
            selectedType == TransactionType.DEPOT
        ) && fraisJ == 0L

    val previewProfit = remember(selectedOperator, selectedType, amountH, bonusI, fraisJ) {
        if (amountH > 0L) {
            onPreviewProfit(selectedOperator, selectedType, amountH, bonusI, fraisJ)
        } else {
            0L
        }
    }

    val isoDateText = remember(selectedDayStartMillis) {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(selectedDayStartMillis))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Hanampy fifanakalozana",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("add_tx_sheet_title")
            )

            // Operator selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Mpandraharaha",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OperatorType.entries.forEach { op ->
                        SelectableOptionPill(
                            label = op.shortLabel,
                            selected = selectedOperator == op,
                            onClick = { selectedOperator = op },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_tx_op_${op.name.lowercase()}")
                        )
                    }
                }
            }

            // Transaction category selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Karazana",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ManualCategory.entries.forEach { cat ->
                        SelectableOptionPill(
                            label = cat.label,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            modifier = Modifier.testTag("add_tx_cat_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            // Transfer direction card ("Safidy Afindra")
            if (selectedCategory == ManualCategory.AFINDRA) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_tx_transfer_options_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Safidy Afindra",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectableOptionPill(
                                label = "Afindra Miditra (azo)",
                                selected = !isTransferOut,
                                onClick = { isTransferOut = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_tx_transfer_in")
                            )
                            SelectableOptionPill(
                                label = "Afindra Mivoaka",
                                selected = isTransferOut,
                                onClick = { isTransferOut = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_tx_transfer_out")
                            )
                        }
                        OutlinedTextField(
                            value = senderPhone,
                            onValueChange = { senderPhone = it },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Phone,
                                    contentDescription = null
                                )
                            },
                            label = { Text("Laharana mandefa (tsy voatery)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_tx_sender_phone")
                        )
                    }
                }
            }

            // Customer phone / name
            val customerLabel = if (selectedCategory == ManualCategory.AFINDRA) {
                "Laharana mandray / anaran'ny mpanjifa"
            } else {
                "Laharana / anaran'ny mpanjifa"
            }
            OutlinedTextField(
                value = customerInput,
                onValueChange = { customerInput = it },
                singleLine = true,
                label = { Text(customerLabel) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_tx_customer_input")
            )

            // Amount / Commission / Fee row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input -> amountText = input.filter { it.isDigit() } },
                    singleLine = true,
                    label = { Text("Vola (Ar)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("add_tx_amount_input")
                )
                OutlinedTextField(
                    value = bonusText,
                    onValueChange = { input -> bonusText = input.filter { it.isDigit() } },
                    singleLine = true,
                    label = { Text("Vaomiera", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_tx_bonus_input")
                )
                OutlinedTextField(
                    value = fraisText,
                    onValueChange = { input -> fraisText = input.filter { it.isDigit() } },
                    singleLine = true,
                    isError = needsFraisWarning,
                    label = { Text("Sarany", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_tx_frais_input")
                )
            }

            if (needsFraisWarning) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AmberContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_tx_frais_warning")
                ) {
                    Text(
                        text = "Hamarino na ampidiro ny Sarany (Frais) alohan'ny hitahirizana ity fifanakalozana ity.",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = OnAmberContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            // Quick amount preset buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "5k" to 5_000L,
                    "10k" to 10_000L,
                    "20k" to 20_000L,
                    "50k" to 50_000L
                ).forEach { (label, presetValue) ->
                    SelectableOptionPill(
                        label = label,
                        selected = amountH == presetValue,
                        onClick = { amountText = presetValue.toString() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_tx_preset_$label")
                    )
                }
            }

            if (amountH > 0L) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tombony kajy:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatAr(previewProfit),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (previewProfit >= 0L) DepotEmerald else MaterialTheme.colorScheme.error
                    )
                }
            }

            // Ref SMS and Date row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = refIdText,
                    onValueChange = { refIdText = it },
                    singleLine = true,
                    label = { Text("Ref SMS (tsy voatery)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("add_tx_ref_input")
                )

                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = isoDateText,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        singleLine = true,
                        label = { Text("Daty") },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showDatePicker = true }
                            .testTag("add_tx_date_picker_button")
                    )
                }
            }

            // Optional note
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                singleLine = false,
                maxLines = 2,
                label = { Text("Fanamarihana (tsy voatery)") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_tx_note_input")
            )

            // Primary Save button
            Button(
                onClick = {
                    val txTimestamp = combineDateWithCurrentTime(selectedDayStartMillis, System.currentTimeMillis())
                    onSave(
                        ManualTransactionDraft(
                            operator = selectedOperator,
                            type = selectedType,
                            senderPhone = senderPhone.trim(),
                            customerInput = customerInput.trim(),
                            amountH = amountH,
                            bonusI = bonusI,
                            fraisJ = fraisJ,
                            refId = refIdText.trim(),
                            timestampMillis = txTimestamp,
                            note = noteText.trim()
                        )
                    )
                },
                enabled = amountH > 0L,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("add_tx_save_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Tehirizo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(4.dp))
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = Formatters.localDayStartToUtcPickerMillis(selectedDayStartMillis)
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedUtc ->
                            selectedDayStartMillis = Formatters.utcPickerMillisToLocalDayStart(pickedUtc)
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("add_tx_date_confirm")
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
private fun SelectableOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    val border = if (selected) {
        null
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = border,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 42.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal fun combineDateWithCurrentTime(dayStartMillis: Long, nowMillis: Long): Long {
    val dayCal = Calendar.getInstance().apply { timeInMillis = dayStartMillis }
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    return Calendar.getInstance().apply {
        set(
            dayCal.get(Calendar.YEAR),
            dayCal.get(Calendar.MONTH),
            dayCal.get(Calendar.DAY_OF_MONTH),
            nowCal.get(Calendar.HOUR_OF_DAY),
            nowCal.get(Calendar.MINUTE),
            nowCal.get(Calendar.SECOND)
        )
        set(Calendar.MILLISECOND, nowCal.get(Calendar.MILLISECOND))
    }.timeInMillis
}
