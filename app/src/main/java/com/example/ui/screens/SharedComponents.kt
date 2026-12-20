package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.OperatorType
import com.example.data.local.TransactionType
import com.example.data.parser.MvolaSmsParser
import com.example.ui.model.Formatters
import com.example.ui.theme.AirtelBrand
import com.example.ui.theme.AirtelBrandTint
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

@Composable
fun OperatorBadge(
    operator: OperatorType,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (operator) {
        OperatorType.MVOLA -> MvolaGreenTint to MvolaGreen
        OperatorType.ORANGE_MONEY -> OrangeBrandTint to OrangeBrand
        OperatorType.AIRTEL_MONEY -> AirtelBrandTint to AirtelBrand
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = operator.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
fun TypeBadge(
    type: TransactionType,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (type) {
        TransactionType.DEPOT -> DepotEmeraldTint to DepotEmerald
        TransactionType.RETRAIT -> RetraitAmberTint to RetraitAmber
        TransactionType.FAHANA -> FahanaBlueTint to FahanaBlue
        TransactionType.FACTURE -> FacturePurpleTint to FacturePurple
        TransactionType.TRANSFERT_MIDITRA -> TransferInTealTint to TransferInTeal
        TransactionType.TRANSFERT_MIVOAKA -> TransferOutRoseTint to TransferOutRose
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = type.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
fun MonoAmountText(
    amount: Long,
    modifier: Modifier = Modifier,
    showCurrency: Boolean = true,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    fontWeight: FontWeight = FontWeight.SemiBold
) {
    val formatted = if (showCurrency) Formatters.formatAr(amount) else Formatters.formatNumber(amount)
    Text(
        text = formatted,
        modifier = modifier,
        color = color,
        style = style.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = fontWeight
        ),
        maxLines = 1
    )
}

@Composable
fun PasteSmsDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var smsText by remember { mutableStateOf("") }
    val previewCount = remember(smsText) {
        if (smsText.isBlank()) 0 else MvolaSmsParser.parseBatch(smsText).size
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Coller SMS",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Apetaho eto ny SMS MVola, Orange Money, na Airtel Money iray na maromaro.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = {
                        val clip = clipboard.getText()?.text
                        if (!clip.isNullOrBlank()) {
                            smsText = clip
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_from_clipboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Halaina avy amin'ny Presse-papier")
                }

                OutlinedTextField(
                    value = smsText,
                    onValueChange = { smsText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .testTag("paste_sms_input"),
                    label = { Text("Soratra SMS (MVola / Orange / Airtel)") },
                    placeholder = {
                        Text("Apetaho eto ny SMS iray na maromaro...")
                    }
                )

                if (smsText.isNotBlank()) {
                    val statusColor = if (previewCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                    val statusText = if (previewCount > 0) {
                        "SMS voafantatra: $previewCount"
                    } else {
                        "Tsy mbola ahitana endrika SMS azo vakiana"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(smsText) },
                enabled = smsText.isNotBlank(),
                modifier = Modifier.testTag("confirm_paste_sms_button")
            ) {
                Text("Tahirizo sy Kajy")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_paste_sms_button")
            ) {
                Text("Aoka ihany")
            }
        }
    )
}

@Composable
fun ValidateDepotDialog(
    transaction: MvolaTransactionEntity,
    onPreview: (MvolaTransactionEntity, Long) -> MvolaTransactionEntity,
    onConfirm: (MvolaTransactionEntity, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var hasFrais by remember(transaction.id) { mutableStateOf(transaction.fraisJ > 0L) }
    var fraisText by remember(transaction.id) {
        mutableStateOf(if (transaction.fraisJ > 0L) transaction.fraisJ.toString() else "")
    }
    val parsedFrais = if (hasFrais) (fraisText.toLongOrNull() ?: 0L) else 0L
    val previewTx = remember(transaction, parsedFrais) {
        onPreview(transaction, parsedFrais)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                val kindLabel = if (transaction.type == TransactionType.TRANSFERT_MIVOAKA) {
                    "Afindra"
                } else {
                    "Dépôt"
                }
                Text("Hamarino $kindLabel ${transaction.operator.shortLabel}")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${transaction.name} • ${transaction.phoneNumber}\nVola (H): ${Formatters.formatAr(transaction.amountH)} • Bonus (I): ${Formatters.formatAr(transaction.bonusI)}",
                    style = MaterialTheme.typography.bodyMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !hasFrais,
                        onClick = { hasFrais = false },
                        label = { Text("Tsisy (J=0)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("validate_no_frais_chip")
                    )
                    FilterChip(
                        selected = hasFrais,
                        onClick = { hasFrais = true },
                        label = { Text("Vola miala (J)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("validate_with_frais_chip")
                    )
                }

                if (hasFrais) {
                    OutlinedTextField(
                        value = fraisText,
                        onValueChange = { fraisText = it.filter(Char::isDigit) },
                        label = { Text("Vola miala / Alain'ny operatera J (Ar)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("validate_frais_input")
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (parsedFrais > 0L) {
                            DetailRow("Mandefa/maka (K)", Formatters.formatAr(previewTx.mandefaSyMakaK))
                            DetailRow("Vidiny maka (L)", Formatters.formatAr(previewTx.vidinyMakaL))
                            DetailRow("Vola miala (J)", Formatters.formatAr(previewTx.fraisJ))
                            DetailRow("Bonus (I)", Formatters.formatAr(previewTx.bonusI))
                        } else {
                            Text(
                                text = "Tsisy J (0 Ar) → Tsy miasa ny tabilao, ny Bonus (I) no azo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailRow("Tombony (M)", Formatters.formatAr(previewTx.tombonyM), highlight = true)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(transaction, parsedFrais) },
                enabled = !hasFrais || (fraisText.toLongOrNull() ?: 0L) > 0L,
                modifier = Modifier.testTag("confirm_validate_depot_button")
            ) {
                Text("Hamarino")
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
fun EditFactureTransactionDialog(
    transaction: MvolaTransactionEntity,
    onConfirm: (MvolaTransactionEntity, Long, Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var saranyKText by remember(transaction.id) {
        mutableStateOf(transaction.mandefaSyMakaK.toString())
    }
    var bonusText by remember(transaction.id) {
        mutableStateOf(transaction.bonusI.toString())
    }
    var fraisText by remember(transaction.id) {
        mutableStateOf(transaction.fraisJ.toString())
    }
    val parsedK = saranyKText.toLongOrNull() ?: 0L
    val parsedBonus = bonusText.toLongOrNull() ?: 0L
    val parsedFrais = fraisText.toLongOrNull() ?: 0L
    val previewProfit = parsedK - parsedFrais + parsedBonus

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Hanova Faktiora ${transaction.operator.shortLabel}")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${transaction.name} • ${transaction.phoneNumber}\nVola (H): ${Formatters.formatAr(transaction.amountH)}",
                    style = MaterialTheme.typography.bodyMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = parsedK == 600L,
                        onClick = { saranyKText = "600" },
                        label = { Text("K = 600 Ar") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("facture_k_600_chip")
                    )
                    FilterChip(
                        selected = parsedK == 0L,
                        onClick = { saranyKText = "0" },
                        label = { Text("Tsisy (K = 0)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("facture_k_zero_chip")
                    )
                }

                OutlinedTextField(
                    value = saranyKText,
                    onValueChange = { saranyKText = it.filter(Char::isDigit) },
                    label = { Text("Sarany / Mandefa K (Ar)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_facture_k_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = parsedFrais == 0L,
                        onClick = { fraisText = "0" },
                        label = { Text("Tsisy (J = 0)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("facture_j_zero_chip")
                    )
                    FilterChip(
                        selected = parsedFrais == 500L,
                        onClick = { fraisText = "500" },
                        label = { Text("J = 500 Ar") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("facture_j_500_chip")
                    )
                }

                OutlinedTextField(
                    value = fraisText,
                    onValueChange = { fraisText = it.filter(Char::isDigit) },
                    label = { Text("Vola miala J (Ar)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_facture_frais_input")
                )

                OutlinedTextField(
                    value = bonusText,
                    onValueChange = { bonusText = it.filter(Char::isDigit) },
                    label = { Text("Bonus / Tombony ao amin'ny SMS (I)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_facture_bonus_input")
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DetailRow("Sarany / Mandefa (K)", Formatters.formatAr(parsedK))
                        DetailRow("Vola miala (J)", Formatters.formatAr(parsedFrais))
                        DetailRow("Bonus / SMS (I)", Formatters.formatAr(parsedBonus))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailRow("Tombony (M = K - J + I)", Formatters.formatAr(previewProfit), highlight = true)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(transaction, parsedBonus, parsedFrais, parsedK) },
                enabled = saranyKText.isNotEmpty() && bonusText.isNotEmpty() && fraisText.isNotEmpty(),
                modifier = Modifier.testTag("confirm_edit_facture_button")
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
fun ExportCsvDialog(
    transactionCount: Int,
    onSaveXlsx: () -> Unit,
    onShareXlsx: () -> Unit,
    onSaveToDevice: () -> Unit,
    onShareCsv: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.TableChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Hamoaka Excel (.xlsx) & CSV",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Fifanakalozana miisa $transactionCount no ho avoaka. Ny rakitra Excel (.xlsx) dia misy takelaka 2 (Fifanakalozana + Famintinana) sy raikipohy SUM.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        onDismiss()
                        onSaveXlsx()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_save_xlsx_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tahirizo Excel (.xlsx)")
                }

                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onShareXlsx()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_share_xlsx_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Zarao / Sokafy amin'ny Excel (.xlsx)")
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Text(
                    text = "Endrika CSV (UTF-8)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onSaveToDevice()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_save_csv_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tahirizo CSV", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onShareCsv()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_share_csv_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Zarao CSV", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hidio")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    transaction: MvolaTransactionEntity,
    onDismiss: () -> Unit,
    onRequestValidate: (MvolaTransactionEntity) -> Unit,
    onRequestEditFacture: (MvolaTransactionEntity) -> Unit = {}
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    OperatorBadge(operator = transaction.operator)
                    TypeBadge(type = transaction.type)
                }
                MonoAmountText(
                    amount = transaction.tombonyM,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (transaction.tombonyM >= 0) DepotEmerald else MaterialTheme.colorScheme.error
                )
            }

            Text(
                text = transaction.name,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "${transaction.phoneNumber} • ${transaction.dateText} ${transaction.timeText} • Ref ${transaction.refId}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (transaction.type == TransactionType.DEPOT ||
                transaction.type == TransactionType.TRANSFERT_MIVOAKA
            ) {
                val typeWord = if (transaction.type == TransactionType.TRANSFERT_MIVOAKA) "Afindra" else "Dépôt"
                Button(
                    onClick = {
                        onDismiss()
                        onRequestValidate(transaction)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_validate_depot_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (transaction.needsValidation) {
                            "Hamarino ity $typeWord ity (Vola miala J)"
                        } else {
                            "Hanova ny Vola miala (J) sy kajy"
                        }
                    )
                }
            } else if (transaction.type == TransactionType.FACTURE) {
                Button(
                    onClick = {
                        onDismiss()
                        onRequestEditFacture(transaction)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_edit_facture_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Hanova K, J, sy Bonus (I)")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailRow("Vola (H)", Formatters.formatAr(transaction.amountH))
                    DetailRow("Bonus / Tambajotra (I)", Formatters.formatAr(transaction.bonusI))
                    DetailRow("Vola miala (J)", Formatters.formatAr(transaction.fraisJ))
                    DetailRow("Mandefa sy maka (K)", Formatters.formatAr(transaction.mandefaSyMakaK))
                    DetailRow("Vidiny maka (L)", Formatters.formatAr(transaction.vidinyMakaL))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val formulaText = when (transaction.type) {
                        TransactionType.DEPOT,
                        TransactionType.TRANSFERT_MIVOAKA -> if (transaction.fraisJ > 0L) {
                            "K (${Formatters.formatNumber(transaction.mandefaSyMakaK)}) - L (${Formatters.formatNumber(transaction.vidinyMakaL)}) - J (${Formatters.formatNumber(transaction.fraisJ)}) + I (${Formatters.formatNumber(transaction.bonusI)})"
                        } else {
                            "Tsisy J (0) → Bonus (I) = ${Formatters.formatNumber(transaction.bonusI)}"
                        }
                        TransactionType.RETRAIT ->
                            "Bonus (I) = ${Formatters.formatNumber(transaction.bonusI)}"
                        TransactionType.FACTURE ->
                            "K (${Formatters.formatNumber(transaction.mandefaSyMakaK)}) - J (${Formatters.formatNumber(transaction.fraisJ)}) + I (${Formatters.formatNumber(transaction.bonusI)})"
                        TransactionType.FAHANA,
                        TransactionType.TRANSFERT_MIDITRA ->
                            "I (${Formatters.formatNumber(transaction.bonusI)}) - J (${Formatters.formatNumber(transaction.fraisJ)})"
                    }
                    DetailRow("Kajy Tombony (M)", "$formulaText = ${Formatters.formatAr(transaction.tombonyM)}", highlight = true)
                    DetailRow("Ambimbola (Solde)", Formatters.formatAr(transaction.solde))
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "SMS niandohany",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = transaction.rawSms,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Tahiry voaaro: tsy azo fafana ny fifanakalozana voatahiry.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
