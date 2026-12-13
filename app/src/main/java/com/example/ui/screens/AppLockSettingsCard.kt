package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.security.AppLockManager
import com.example.ui.theme.DepotEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RetraitAmber

private enum class PendingVerifiedAction {
    CHANGE_PIN,
    REGENERATE_RECOVERY,
    DISABLE_LOCK
}

@Composable
fun AppLockSettingsCard(
    isLockEnabled: Boolean,
    autoLockOnBackground: Boolean,
    isDeviceSecure: Boolean,
    onToggleAutoLock: (Boolean) -> Unit,
    onEnableLock: (String) -> String,
    onVerifyCurrentPin: (String) -> Boolean,
    onChangePin: (String) -> Unit,
    onRegenerateRecoveryCode: () -> String,
    onDisableLock: () -> Unit,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSetupPinDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var pendingVerifyAction by remember { mutableStateOf<PendingVerifiedAction?>(null) }
    var shownRecoveryCode by remember { mutableStateOf<String?>(null) }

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
                    imageVector = if (isLockEnabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    contentDescription = null,
                    tint = if (isLockEnabled) DepotEmerald else RetraitAmber
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hidiny & Fiarovana (Offline)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (isLockEnabled) {
                            "Mandeha: voaaro amin'ny kaody 4 isa ny app."
                        } else {
                            "Tsy misy hidiny: afaka misokatra avy hatrany."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isDeviceSecure) {
                        "Raha adino ny kaody (Offline): azo vahana amin'ny fanalahidin'ny finday (rantsan-tanana / schéma / PIN) na amin'ny Kaody famonjena."
                    } else {
                        "Raha adino ny kaody (Offline): azo vahana amin'ny Kaody famonjena voasoratrao (asivo hidiny koa ny finday mba ho azo antoka kokoa)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }

            if (!isLockEnabled) {
                Button(
                    onClick = { showSetupPinDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_enable_lock_button")
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Asio kaody hidiny (4 isa)")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hidiana ho azy rehefa miala",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Manontany kaody isaky ny miverina ao amin'ny app",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoLockOnBackground,
                        onCheckedChange = onToggleAutoLock,
                        modifier = Modifier.testTag("settings_autolock_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { pendingVerifyAction = PendingVerifiedAction.CHANGE_PIN },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_change_pin_button")
                    ) {
                        Icon(Icons.Filled.Password, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hanova kaody", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { pendingVerifyAction = PendingVerifiedAction.REGENERATE_RECOVERY },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_recovery_code_button")
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kaody famonjena", maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onLockNow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_lock_now_button")
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hidiana izao", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { pendingVerifyAction = PendingVerifiedAction.DISABLE_LOCK },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_disable_lock_button")
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Esory hidiny", maxLines = 1)
                    }
                }
            }
        }
    }

    if (showSetupPinDialog) {
        PinSetupDialog(
            title = "Hamorona kaody hidiny (4 isa)",
            onDismiss = { showSetupPinDialog = false },
            onConfirmPin = { newPin ->
                showSetupPinDialog = false
                val code = onEnableLock(newPin)
                shownRecoveryCode = code
            }
        )
    }

    if (showChangePinDialog) {
        PinSetupDialog(
            title = "Kaody hidiny vaovao (4 isa)",
            onDismiss = { showChangePinDialog = false },
            onConfirmPin = { newPin ->
                showChangePinDialog = false
                onChangePin(newPin)
            }
        )
    }

    pendingVerifyAction?.let { action ->
        VerifyPinDialog(
            title = when (action) {
                PendingVerifiedAction.CHANGE_PIN -> "Hamafiso ny kaody taloha"
                PendingVerifiedAction.REGENERATE_RECOVERY -> "Hamafiso ny kaody hidiny"
                PendingVerifiedAction.DISABLE_LOCK -> "Hamafiso alohan'ny hanesorana hidiny"
            },
            onVerifyPin = onVerifyCurrentPin,
            onDismiss = { pendingVerifyAction = null },
            onVerified = {
                pendingVerifyAction = null
                when (action) {
                    PendingVerifiedAction.CHANGE_PIN -> showChangePinDialog = true
                    PendingVerifiedAction.REGENERATE_RECOVERY -> {
                        shownRecoveryCode = onRegenerateRecoveryCode()
                    }
                    PendingVerifiedAction.DISABLE_LOCK -> onDisableLock()
                }
            }
        )
    }

    shownRecoveryCode?.let { code ->
        RecoveryCodeDisplayDialog(
            recoveryCode = code,
            isDeviceSecure = isDeviceSecure,
            onDismiss = { shownRecoveryCode = null }
        )
    }
}

@Composable
fun PinSetupDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Unit
) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin1,
                    onValueChange = {
                        pin1 = it.filter(Char::isDigit).take(AppLockManager.PIN_LENGTH)
                        errorMsg = null
                    },
                    label = { Text("Kaody 4 isa") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_setup_input_1")
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = {
                        pin2 = it.filter(Char::isDigit).take(AppLockManager.PIN_LENGTH)
                        errorMsg = null
                    },
                    label = { Text("Avereno ny kaody 4 isa") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_setup_input_2")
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
            Button(
                onClick = {
                    when {
                        !AppLockManager.isValidPin(pin1) ->
                            errorMsg = "Kaody 4 isa (0–9) no tsy maintsy ampidirina."
                        pin1 != pin2 ->
                            errorMsg = "Tsy mitovy ireo kaody roa nampidirinao."
                        else -> onConfirmPin(pin1)
                    }
                },
                modifier = Modifier.testTag("pin_setup_confirm_button")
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
private fun VerifyPinDialog(
    title: String,
    onVerifyPin: (String) -> Boolean,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter(Char::isDigit).take(AppLockManager.PIN_LENGTH)
                        errorMsg = null
                    },
                    label = { Text("Kaody ankehitriny (4 isa)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verify_current_pin_input")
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
            Button(
                onClick = {
                    if (onVerifyPin(pin)) {
                        onVerified()
                    } else {
                        errorMsg = "Kaody tsy marina."
                    }
                },
                modifier = Modifier.testTag("verify_current_pin_button")
            ) {
                Text("Hamafiso")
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
private fun RecoveryCodeDisplayDialog(
    recoveryCode: String,
    isDeviceSecure: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Soraty tsara ny Kaody famonjena") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Raha sendra adino ny kaody 4 isa (satria Offline ny app), ity kaody ity no hanokafanao azy indray:",
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = recoveryCode,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 12.dp)
                            .testTag("recovery_code_value")
                    )
                }
                Text(
                    text = if (isDeviceSecure) {
                        "Azonao vahana ihany koa amin'ny fanalahidin'ny finday (rantsan-tanana / schéma / PIN)."
                    } else {
                        "Tehirizo amin'ny kahie na toerana azo antoka ity kaody ity."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("recovery_code_done_button")
            ) {
                Text("Voasoratro, vita")
            }
        }
    )
}
