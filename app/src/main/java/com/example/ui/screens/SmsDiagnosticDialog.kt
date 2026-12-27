package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.parser.MvolaSmsParser
import com.example.sms.RawInboxSms
import com.example.sms.SmsInboxImporter
import com.example.ui.model.Formatters
import com.example.ui.theme.DepotEmerald
import com.example.ui.theme.DepotEmeraldTint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RetraitAmber
import com.example.ui.theme.RetraitAmberTint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class DiagnosticSmsRow(
    val raw: RawInboxSms,
    val parsedCount: Int,
    val parsedSummary: String?
)

@Composable
fun SmsDiagnosticDialog(
    hasReadSmsPermission: Boolean,
    allStoredCount: Int,
    latestStoredDateText: String?,
    onRequestPermissions: () -> Unit,
    onImportAllSms: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(hasReadSmsPermission) }
    var inboxTotalCount by remember { mutableIntStateOf(0) }
    var diagnosticRows by remember { mutableStateOf<List<DiagnosticSmsRow>>(emptyList()) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(hasReadSmsPermission, refreshTrigger) {
        if (!hasReadSmsPermission) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        val (total, recent) = SmsInboxImporter.readRecentInboxDetails(context, limit = 15)
        val analyzed = withContext(Dispatchers.Default) {
            recent.map { sms ->
                val parsed = MvolaSmsParser.parseBatch(sms.body, sms.timestampMillis)
                val summary = parsed.firstOrNull()?.let { p ->
                    "${p.operator.shortLabel} • ${p.type.label} • ${Formatters.formatAr(p.amountH)} • ${p.dateText}"
                }
                DiagnosticSmsRow(raw = sms, parsedCount = parsed.size, parsedSummary = summary)
            }
        }
        inboxTotalCount = total
        diagnosticRows = analyzed
        isLoading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Fitsirihana SMS farany") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "SMS ao amin'ny finday: $inboxTotalCount",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        )
                        Text(
                            text = "Voatahiry anaty app: $allStoredCount" +
                                (latestStoredDateText?.let { " (farany: $it)" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when {
                    !hasReadSmsPermission -> {
                        Text(
                            text = "Omeo alalana READ_SMS aloha raha hijery ny SMS farany ao amin'ny finday.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        FilledTonalButton(
                            onClick = onRequestPermissions,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Omeo alalana SMS")
                        }
                    }

                    isLoading -> {
                        Text(
                            text = "Eo am-pamakiana ireo SMS 15 farany...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    diagnosticRows.isEmpty() -> {
                        Text(
                            text = "Tsy misy SMS hita ao amin'ny boaty fandraisana.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(diagnosticRows) { row ->
                                val isParsed = row.parsedCount > 0
                                val badgeBg = if (isParsed) DepotEmeraldTint else RetraitAmberTint
                                val badgeFg = if (isParsed) DepotEmerald else RetraitAmber
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = row.raw.sender.ifBlank { "SMS" } +
                                                    " • ${Formatters.formatCompactDate(row.raw.timestampMillis)} ${MvolaSmsParser.formatTime(row.raw.timestampMillis)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                color = badgeBg,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isParsed) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                                        contentDescription = null,
                                                        tint = badgeFg,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = if (isParsed) "Voavaky" else "Tsy hita",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = badgeFg
                                                    )
                                                }
                                            }
                                        }
                                        row.parsedSummary?.let { summary ->
                                            Text(
                                                text = summary,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = DepotEmerald
                                            )
                                        }
                                        Text(
                                            text = row.raw.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    clipboard?.setPrimaryClip(ClipData.newPlainText("SMS", row.raw.body))
                                                    onCopiedMessage("Nadika ny SMS!")
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("Kopia")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (hasReadSmsPermission) {
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onImportAllSms()
                    },
                    modifier = Modifier.testTag("sms_diag_import_button")
                ) {
                    Text("Haka SMS")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasReadSmsPermission) {
                    TextButton(onClick = { refreshTrigger++ }) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Havaozina")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Akatona")
                }
            }
        }
    )
}
