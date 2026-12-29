package com.novachat.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.AvatarStyle
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.theme.NovaTheme

@Composable
fun SignupOtpScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onHandleChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onNextStep: () -> Unit,
    onOtpDigitChange: (Int, String) -> Unit,
    onAutofillOtp: () -> Unit,
    onConfirmOtp: () -> Unit
) {
    val colors = NovaTheme.colors
    val initials = uiState.signupName
        .trim()
        .split(Regex("\\s+"))
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .take(2)
        .joinToString("")
        .ifEmpty { "NC" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onBack() },
                color = colors.surface1,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = colors.text1)
                }
            }
            Text(
                text = "Etapa ${uiState.signupStep} de 2",
                style = MaterialTheme.typography.labelMedium,
                color = colors.text2
            )
            Spacer(Modifier.size(40.dp))
        }

        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { if (uiState.signupStep == 1) 0.5f else 1f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = colors.accent,
            trackColor = colors.surface2
        )

        Spacer(Modifier.height(20.dp))

        AnimatedContent(
            targetState = uiState.signupStep,
            modifier = Modifier.weight(1f),
            label = "signupStep"
        ) { step ->
            if (step == 1) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column {
                            Text("Crie sua identidade", style = MaterialTheme.typography.headlineSmall, color = colors.text1)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Seu @usuario permite conversar sem precisar expor seu número de telefone.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text2
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface1,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                AvatarBadge(
                                    avatar = AvatarStyle(initials, 0xFF3B47E0, 0xFF6366F1),
                                    size = 54.dp,
                                    cornerRadius = 18.dp
                                )
                                Column {
                                    Text(
                                        text = uiState.signupName.ifBlank { "Seu Nome" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.text1
                                    )
                                    Text(
                                        text = "@${uiState.signupHandle.ifBlank { "usuario" }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                        color = colors.accentText
                                    )
                                }
                            }
                        }

                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.borderStrong,
                            focusedContainerColor = colors.surface1,
                            unfocusedContainerColor = colors.surface1,
                            focusedTextColor = colors.text1,
                            unfocusedTextColor = colors.text1,
                            focusedLabelColor = colors.accentText,
                            unfocusedLabelColor = colors.text2
                        )

                        OutlinedTextField(
                            value = uiState.signupName,
                            onValueChange = onNameChange,
                            label = { Text("Nome de exibição") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Column {
                            OutlinedTextField(
                                value = uiState.signupHandle,
                                onValueChange = onHandleChange,
                                label = { Text("Usuário exclusivo") },
                                prefix = { Text("@", color = colors.text3) },
                                singleLine = true,
                                isError = !uiState.isSignupHandleValid,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (uiState.isSignupHandleValid) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.online, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    text = if (uiState.isSignupHandleValid) "disponível" else "mínimo de 3 caracteres",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (uiState.isSignupHandleValid) colors.online else colors.coral
                                )
                            }
                        }

                        OutlinedTextField(
                            value = uiState.signupPhone,
                            onValueChange = onPhoneChange,
                            label = { Text("Telefone (SMS)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onNextStep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) {
                        Text("Enviar código por SMS", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Column {
                            Text("Verifique seu número", style = MaterialTheme.typography.headlineSmall, color = colors.text1)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Enviamos um código de 6 dígitos para ${uiState.signupPhone}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text2
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.signupOtp.forEachIndexed { idx, digit ->
                                OutlinedTextField(
                                    value = digit,
                                    onValueChange = { onOtpDigitChange(idx, it) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.titleLarge.copy(
                                        textAlign = TextAlign.Center,
                                        color = colors.text1,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.accent,
                                        unfocusedBorderColor = if (digit.isNotEmpty()) colors.accent else colors.borderStrong,
                                        focusedContainerColor = colors.surface1,
                                        unfocusedContainerColor = colors.surface1
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onAutofillOtp() },
                            color = colors.accentSoft,
                            border = BorderStroke(1.dp, colors.accent)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("SMS detectado automaticamente", style = MaterialTheme.typography.labelMedium, color = colors.accentText)
                                    Text("Toque para preencher código 482 910", style = MaterialTheme.typography.bodyMedium, color = colors.text1)
                                }
                                Surface(shape = RoundedCornerShape(10.dp), color = colors.accent) {
                                    Text("Usar", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                            }
                        }

                        Text(
                            text = "Reenviar código em 0:45",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.text3,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = onConfirmOtp,
                        enabled = !uiState.signupVerifying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isSignupOtpComplete) colors.accent else colors.accent.copy(alpha = 0.55f)
                        )
                    ) {
                        if (uiState.signupVerifying) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(10.dp))
                            Text("Validando conta...", color = Color.White, fontWeight = FontWeight.SemiBold)
                        } else {
                            Text("Confirmar e entrar", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
