package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.i18n.StrKey
import com.example.i18n.str
import kotlinx.coroutines.launch

@Composable
fun PinLockOverlay(
    businessName: String,
    userName: String,
    onVerifyPin: suspend (String) -> Boolean,
    onSignOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val wrongPinMsg = str(StrKey.wrongPin)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(14.dp).size(30.dp)
                        )
                    }
                    Text(
                        text = businessName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = str(StrKey.enterPinTitle),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = pin,
                        onValueChange = { next ->
                            pin = next.filter { it.isDigit() }.take(6)
                            errorMsg = null
                        },
                        label = { Text(str(StrKey.securityPin)) },
                        singleLine = true,
                        shape = FirozaFieldShape,
                        colors = firozaFieldColors(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().testTag("pin_unlock_input")
                    )

                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                val ok = onVerifyPin(pin)
                                if (!ok) {
                                    errorMsg = wrongPinMsg
                                    pin = ""
                                }
                            }
                        },
                        enabled = pin.length in 4..6,
                        shape = FirozaButtonShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pin_unlock_btn")
                    ) {
                        Text(str(StrKey.unlockApp))
                    }

                    TextButton(onClick = onSignOut) {
                        Text(str(StrKey.signOut))
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerPinSetupDialog(
    initialLockOnLaunch: Boolean,
    hasExistingPin: Boolean,
    onDismiss: () -> Unit,
    onSavePin: (pin: String, lockOnLaunch: Boolean) -> Unit,
    onClearPin: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var lockOnLaunch by remember { mutableStateOf(initialLockOnLaunch || !hasExistingPin) }
    var err by remember { mutableStateOf<String?>(null) }
    val pinHint = str(StrKey.pinLengthHint)

    FirozaFormDialog(
        title = str(StrKey.setOwnerPin),
        onDismissRequest = onDismiss,
        actions = {
            if (hasExistingPin) {
                TextButton(
                    onClick = {
                        onClearPin()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("clear_owner_pin_btn")
                ) {
                    Text(str(StrKey.clearPin), color = MaterialTheme.colorScheme.error)
                }
            }
            TextButton(onClick = onDismiss) { Text(str(StrKey.cancel)) }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = {
                    if (pin.length !in 4..6 || pin.any { !it.isDigit() }) {
                        err = pinHint
                        return@Button
                    }
                    onSavePin(pin, lockOnLaunch)
                    onDismiss()
                },
                enabled = pin.length in 4..6,
                shape = FirozaButtonShape,
                modifier = Modifier.testTag("save_owner_pin_btn")
            ) {
                Text(str(StrKey.save))
            }
        }
    ) {
        OutlinedTextField(
            value = pin,
            onValueChange = { next ->
                pin = next.filter { it.isDigit() }.take(6)
                err = null
            },
            label = { Text(str(StrKey.securityPin)) },
            supportingText = { Text(pinHint) },
            singleLine = true,
            shape = FirozaFieldShape,
            colors = firozaFieldColors(),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth().testTag("setup_pin_input")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(str(StrKey.lockOnLaunch), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = lockOnLaunch, onCheckedChange = { lockOnLaunch = it })
        }
        if (err != null) {
            Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
