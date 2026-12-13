package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.license.ActivationResult
import com.example.license.LicensePlan
import com.example.license.LicenseState
import com.example.license.LicenseStatus
import com.example.ui.theme.DepotEmerald
import com.example.ui.theme.DepotEmeraldTint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RetraitAmber
import com.example.ui.theme.RetraitAmberTint
import com.example.ui.theme.TransferOutRose
import com.example.ui.theme.TransferOutRoseTint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LicenseLockScreen(
    status: LicenseStatus,
    initialCode: String = "",
    onActivateCode: (String) -> ActivationResult,
    onOpenWhatsAppOrder: (LicensePlan) -> Unit,
    onCopyDeviceId: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var selectedPlan by remember { mutableStateOf(LicensePlan.ONE_MONTH) }
    var codeInput by remember(initialCode) { mutableStateOf(initialCode) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = TransferOutRoseTint,
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = TransferOutRose,
                    modifier = Modifier
                        .padding(16.dp)
                        .size(34.dp)
                )
            }

            Text(
                text = when {
                    status.isTampered -> "Voafehin'ny fiarovana (Offline)"
                    status.state == LicenseState.LICENSE_EXPIRED -> "Tapitra ny fe-potoana lisansa"
                    else -> "Tapitra ny andrana 2 andro"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Mbola voatahiry tsara daholo ny angonao rehetra. Alefaso amin'ny WhatsApp ny ID Fitaovana eto ambany hahazoana lakile fanokafana (1 volana, 3 volana, 1 taona, na mandrakizay).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // Device ID card
            ElevatedCard(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ID Fitaovana (Device ID)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SelectionContainer {
                                Text(
                                    text = status.deviceId,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("license_device_id_text")
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(status.deviceId))
                                    onCopyDeviceId()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("license_copy_id_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Adika ny ID Fitaovana"
                                )
                            }
                        }
                    }

                    Text(
                        text = "1. Safidio ny fe-potoana dia tsindrio ny WhatsApp mivantana:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LicensePlan.entries.forEach { plan ->
                            FilterChip(
                                selected = selectedPlan == plan,
                                onClick = { selectedPlan = plan },
                                label = { Text(planShortLabel(plan)) }
                            )
                        }
                    }

                    Button(
                        onClick = { onOpenWhatsAppOrder(selectedPlan) },
                        colors = ButtonDefaults.buttonColors(containerColor = DepotEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("license_whatsapp_button")
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Haka Lakile WhatsApp (Lien mivantana)")
                    }
                }
            }

            // Activation input card
            ElevatedCard(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "2. Efa manana Lakile na Lien ve ianao?",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedButton(
                        onClick = {
                            val clip = clipboard.getText()?.text
                            if (!clip.isNullOrBlank()) {
                                codeInput = clip.trim()
                                errorMessage = null
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("license_paste_button")
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Apetaho avy amin'ny Presse-papier")
                    }

                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = {
                            codeInput = it
                            errorMessage = null
                        },
                        label = { Text("Lakile (CPF1-...) na Lien mivantana") },
                        placeholder = { Text("Apetaho eto ny kaody na lien...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("license_code_input")
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            when (val result = onActivateCode(codeInput)) {
                                is ActivationResult.Success -> errorMessage = null
                                is ActivationResult.Error -> errorMessage = result.message
                            }
                        },
                        enabled = codeInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("license_activate_button")
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sokafy amin'ny Lakile")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun LicenseSettingsCard(
    status: LicenseStatus,
    onOpenActivateDialog: () -> Unit,
    onOpenWhatsAppOrder: (LicensePlan) -> Unit,
    onCopyDeviceId: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val (badgeBg, badgeFg, statusTitle) = when (status.state) {
        LicenseState.LIFETIME -> Triple(
            DepotEmeraldTint,
            DepotEmerald,
            "Lisansa Mandrakizay — Voaaro ✓"
        )
        LicenseState.LICENSE_ACTIVE -> Triple(
            DepotEmeraldTint,
            DepotEmerald,
            "Lisansa mavitrika: ${status.activePlan?.label ?: ""} (Sisa ${formatRemaining(status.remainingMillis)})"
        )
        LicenseState.TRIAL_ACTIVE -> Triple(
            RetraitAmberTint,
            RetraitAmber,
            "Andrana 2 andro • Sisa ${formatRemaining(status.remainingMillis)}"
        )
        LicenseState.LICENSE_EXPIRED,
        LicenseState.TRIAL_EXPIRED -> Triple(
            TransferOutRoseTint,
            TransferOutRose,
            "Tapitra ny fe-potoana"
        )
    }

    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth()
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
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = badgeFg
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lisansa & Hidiny Offline",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg
                    )
                }
            }

            Surface(
                color = badgeBg.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ID Fitaovana:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SelectionContainer {
                            Text(
                                text = status.deviceId,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        if (status.state == LicenseState.LICENSE_ACTIVE || status.state == LicenseState.TRIAL_ACTIVE) {
                            Text(
                                text = "Tapitra amin'ny: ${formatDateTime(status.expiresAtMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(status.deviceId))
                            onCopyDeviceId()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Adika ny ID")
                    }
                }
            }

            if (status.state != LicenseState.LIFETIME) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenActivateDialog,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_enter_license_button")
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lakile", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { onOpenWhatsAppOrder(LicensePlan.ONE_MONTH) },
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("settings_whatsapp_license_button")
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp", maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LicenseActivationDialog(
    status: LicenseStatus,
    onActivateCode: (String) -> ActivationResult,
    onOpenWhatsAppOrder: (LicensePlan) -> Unit,
    onCopyDeviceId: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedPlan by remember { mutableStateOf(LicensePlan.ONE_MONTH) }
    var codeInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hampiditra Lakile Lisansa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ID Fitaovana", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = status.deviceId,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(status.deviceId))
                                onCopyDeviceId()
                            }
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Adika")
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LicensePlan.entries.forEach { plan ->
                        FilterChip(
                            selected = selectedPlan == plan,
                            onClick = { selectedPlan = plan },
                            label = { Text(planShortLabel(plan)) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = { onOpenWhatsAppOrder(selectedPlan) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hangataka amin'ny WhatsApp (Lien)")
                }

                OutlinedButton(
                    onClick = {
                        val clip = clipboard.getText()?.text
                        if (!clip.isNullOrBlank()) {
                            codeInput = clip.trim()
                            errorMessage = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apetaho avy amin'ny Presse-papier")
                }

                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it
                        errorMessage = null
                    },
                    label = { Text("Lakile (CPF1-...) na Lien") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (val res = onActivateCode(codeInput)) {
                        is ActivationResult.Success -> onDismiss()
                        is ActivationResult.Error -> errorMessage = res.message
                    }
                },
                enabled = codeInput.isNotBlank()
            ) {
                Text("Ampiasaina")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Aoka ihany")
            }
        }
    )
}

fun formatLicenseRemaining(remainingMillis: Long): String = formatRemaining(remainingMillis)

private fun formatRemaining(remainingMillis: Long): String {
    if (remainingMillis == Long.MAX_VALUE) return "Mandrakizay"
    val totalMinutes = (remainingMillis / 60_000L).coerceAtLeast(1L)
    val days = totalMinutes / (60L * 24L)
    val hours = (totalMinutes % (60L * 24L)) / 60L
    val mins = totalMinutes % 60L
    return when {
        days >= 1L -> "$days andro ${hours}h"
        hours >= 1L -> "${hours}h ${mins}m"
        else -> "$mins minitra"
    }
}

private fun formatDateTime(millis: Long): String {
    if (millis <= 0L || millis == Long.MAX_VALUE) return "—"
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date(millis))
}

private fun planShortLabel(plan: LicensePlan): String = when (plan) {
    LicensePlan.ONE_MONTH -> "1 Volana"
    LicensePlan.THREE_MONTHS -> "3 Volana"
    LicensePlan.ONE_YEAR -> "1 Taona"
    LicensePlan.LIFETIME -> "Mandrakizay"
}
