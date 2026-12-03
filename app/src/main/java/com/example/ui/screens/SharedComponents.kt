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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.unit.dp
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.TransactionType
import com.example.data.parser.MvolaSmsParser
import com.example.ui.model.Formatters
import com.example.ui.theme.DepotEmerald
import com.example.ui.theme.DepotEmeraldTint
import com.example.ui.theme.FahanaBlue
import com.example.ui.theme.FahanaBlueTint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RetraitAmber
import com.example.ui.theme.RetraitAmberTint

@Composable
fun TypeBadge(
    type: TransactionType,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (type) {
        TransactionType.DEPOT -> DepotEmeraldTint to DepotEmerald
        TransactionType.RETRAIT -> RetraitAmberTint to RetraitAmber
        TransactionType.FAHANA -> FahanaBlueTint to FahanaBlue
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
                text = "Coller SMS MVola",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Apetaho eto ny SMS MVola iray na maromaro (Dépôt, Retrait, na Fahana). Ho vakiana sy kajina ho azy ny antsipiriany.",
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
                    label = { Text("Soratra SMS MVola") },
                    placeholder = {
                        Text("Ohatra: Vous avez credite JEAN HONORE (0340328503) de 31 300 Ar...")
                    }
                )

                if (smsText.isNotBlank()) {
                    val statusColor = if (previewCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                    val statusText = if (previewCount > 0) {
                        "SMS MVola voafantatra: $previewCount"
                    } else {
                        "Tsy mbola ahitana endrika SMS MVola azo vakiana"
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
fun ExportCsvDialog(
    transactionCount: Int,
    onSaveToDevice: () -> Unit,
    onShareCsv: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Export CSV (Excel)",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Fifanakalozana miisa $transactionCount no ho avoaka amin'ny endrika CSV (UTF-8) azo sokafana mivantana amin'ny Excel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        onDismiss()
                        onSaveToFileSafe(onSaveToDevice)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_save_csv_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tahirizo ao amin'ny Finday")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onShareCsv()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_share_csv_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Zarao / Sokafy amin'ny Excel")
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

private inline fun onSaveToFileSafe(action: () -> Unit) = action()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    transaction: MvolaTransactionEntity,
    onDismiss: () -> Unit,
    onDelete: (Long) -> Unit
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TypeBadge(type = transaction.type)
                    Text(
                        text = "Ref: ${transaction.refId}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    )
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
                text = "${transaction.phoneNumber} • ${transaction.dateText} tamin'ny ${transaction.timeText}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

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
                    DetailRow("Vidiny mandefa / Frais (J)", Formatters.formatAr(transaction.fraisJ))
                    DetailRow("Mandefa sy maka (K)", Formatters.formatAr(transaction.mandefaSyMakaK))
                    DetailRow("Vidiny maka (L)", Formatters.formatAr(transaction.vidinyMakaL))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val formulaText = when (transaction.type) {
                        TransactionType.DEPOT ->
                            "K (${Formatters.formatNumber(transaction.mandefaSyMakaK)}) - L (${Formatters.formatNumber(transaction.vidinyMakaL)}) - J (${Formatters.formatNumber(transaction.fraisJ)}) + I (${Formatters.formatNumber(transaction.bonusI)})"
                        TransactionType.RETRAIT ->
                            "Bonus (I) = ${Formatters.formatNumber(transaction.bonusI)}"
                        TransactionType.FAHANA ->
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

            OutlinedButton(
                onClick = {
                    onDelete(transaction.id)
                    onDismiss()
                },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delete_transaction_button")
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Fafao ity fifanakalozana ity")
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
