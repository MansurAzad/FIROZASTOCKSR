package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.FirozaRepository
import com.example.domain.BusinessInfo
import com.example.i18n.AppLang
import com.example.i18n.LocalAppLang
import com.example.i18n.StrKey
import com.example.i18n.str
import com.example.ui.components.FirozaButtonShape
import com.example.ui.components.FirozaCardShape
import com.example.ui.components.FirozaFieldShape
import com.example.ui.components.FirozaResponsivePair
import com.example.ui.components.firozaFieldColors

@Composable
fun AuthScreen(
    businessInfo: BusinessInfo,
    busy: Boolean,
    onToggleLang: (AppLang) -> Unit,
    onSignIn: (email: String, password: String, onError: (String) -> Unit) -> Unit
) {
    val lang = LocalAppLang.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var forgotMode by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val invalidMsg = str(StrKey.invalidCredentials)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = { onToggleLang(if (lang == AppLang.BN) AppLang.EN else AppLang.BN) },
                        shape = FirozaButtonShape,
                        modifier = Modifier.heightIn(min = 44.dp).testTag("auth_lang_toggle")
                    ) {
                        Icon(Icons.Default.Language, contentDescription = str(StrKey.language), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (lang == AppLang.BN) "English" else "বাংলা")
                    }
                }

                Image(
                    painter = painterResource(R.drawable.firoza_logo),
                    contentDescription = businessInfo.name,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(20.dp))
                )

                Text(
                    text = businessInfo.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${businessInfo.address} • ${businessInfo.phone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = str(StrKey.appName),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FirozaCardShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (forgotMode) {
                            Text(
                                text = str(StrKey.resetPassword),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = str(StrKey.passwordResetSent),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { forgotMode = false }) {
                                Text(str(StrKey.signIn))
                            }
                        } else {
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it; errorMsg = null },
                                label = { Text(str(StrKey.email)) },
                                singleLine = true,
                                shape = FirozaFieldShape,
                                colors = firozaFieldColors(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_email_input")
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; errorMsg = null },
                                label = { Text(str(StrKey.password)) },
                                singleLine = true,
                                shape = FirozaFieldShape,
                                colors = firozaFieldColors(),
                                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPass = !showPass }) {
                                        Icon(
                                            imageVector = if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = str(StrKey.password)
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = {
                                    onSignIn(email, password) { errorMsg = invalidMsg }
                                }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_password_input")
                            )

                            if (errorMsg != null) {
                                Text(
                                    text = errorMsg!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Button(
                                onClick = {
                                    onSignIn(email, password) { errorMsg = invalidMsg }
                                },
                                enabled = !busy && email.isNotBlank() && password.isNotBlank(),
                                shape = FirozaButtonShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("auth_signin_btn")
                            ) {
                                Text(str(StrKey.signIn))
                            }

                            FirozaResponsivePair(
                                minTwoColumnWidth = 270.dp,
                                spacing = 8.dp,
                                first = { mod ->
                                    OutlinedButton(
                                        onClick = {
                                            email = FirozaRepository.DEMO_OWNER_EMAIL
                                            password = FirozaRepository.DEMO_OWNER_PASS
                                            errorMsg = null
                                        },
                                        shape = FirozaButtonShape,
                                        modifier = mod
                                            .heightIn(min = 48.dp)
                                            .testTag("auth_fill_owner_btn")
                                    ) {
                                        Text(
                                            text = str(StrKey.quickSignInOwner),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                second = { mod ->
                                    OutlinedButton(
                                        onClick = {
                                            email = FirozaRepository.DEMO_SALESMAN_EMAIL
                                            password = FirozaRepository.DEMO_SALESMAN_PASS
                                            errorMsg = null
                                        },
                                        shape = FirozaButtonShape,
                                        modifier = mod
                                            .heightIn(min = 48.dp)
                                            .testTag("auth_fill_salesman_btn")
                                    ) {
                                        Text(
                                            text = str(StrKey.quickSignInSalesman),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            )

                            TextButton(
                                onClick = { forgotMode = true },
                                shape = FirozaButtonShape,
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(str(StrKey.forgotPassword))
                            }
                        }
                    }
                }
            }
        }
    }
}
