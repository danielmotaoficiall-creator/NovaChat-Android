package com.novachat.ui.screens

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
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.novachat.security.AuthValidator
import com.novachat.security.PasswordStrength
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.theme.NovaTheme

@Composable
fun SignupOtpScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onHandleChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSubmitSignup: () -> Unit
) {
    val colors = NovaTheme.colors
    var showPwd by remember { mutableStateOf(false) }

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

    val previewAvatar = AuthValidator.avatarFor(
        name = uiState.signupName.ifBlank { "NovaChat" },
        seed = uiState.signupHandle.ifBlank { "novachat" }
    )
    val strength = uiState.signupPasswordStrength
    val strengthColor = when (strength) {
        PasswordStrength.WEAK -> colors.coral
        PasswordStrength.MEDIUM -> colors.amber
        PasswordStrength.STRONG -> colors.online
    }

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
            Text("Criar Conta Segura", style = MaterialTheme.typography.titleMedium, color = colors.text1)
            Spacer(Modifier.size(40.dp))
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Identity Preview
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
                    AvatarBadge(avatar = previewAvatar, size = 52.dp, cornerRadius = 18.dp)
                    Column {
                        Text(
                            text = uiState.signupName.ifBlank { "Seu nome" },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.text1
                        )
                        Text(
                            text = "@${uiState.signupHandle.ifBlank { "seu_usuario" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            color = colors.accentText
                        )
                    }
                }
            }

            OutlinedTextField(
                value = uiState.signupName,
                onValueChange = onNameChange,
                label = { Text("Nome completo") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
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
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.signupHandle.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (uiState.isSignupHandleValid) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.online, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = if (uiState.isSignupHandleValid) "formato válido (unicidade verificada no servidor)" else "mín. 3 chars (a-z, 0-9, _ ou .)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.isSignupHandleValid) colors.online else colors.coral
                        )
                    }
                }
            }

            OutlinedTextField(
                value = uiState.signupEmail,
                onValueChange = onEmailChange,
                label = { Text("E-mail") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Column {
                OutlinedTextField(
                    value = uiState.signupPassword,
                    onValueChange = onPasswordChange,
                    label = { Text("Senha forte (mín. 8, letras e números)") },
                    singleLine = true,
                    visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPwd = !showPwd }) {
                            Icon(
                                imageVector = if (showPwd) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Alternar visibilidade da senha",
                                tint = colors.text2
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.signupPassword.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { strength.score },
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(CircleShape),
                            color = strengthColor,
                            trackColor = colors.surface2
                        )
                        Text("Força: ${strength.label}", style = MaterialTheme.typography.labelSmall, color = strengthColor)
                    }
                }
            }

            OutlinedTextField(
                value = uiState.signupConfirmPassword,
                onValueChange = onConfirmPasswordChange,
                label = { Text("Confirmar senha") },
                singleLine = true,
                visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.signupError != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.coralSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.signupError,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.coral,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onSubmitSignup,
            enabled = !uiState.signupLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                disabledContainerColor = colors.accent.copy(alpha = 0.85f)
            )
        ) {
            if (uiState.signupLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(10.dp))
                Text("Criando conta...", color = Color.White, fontWeight = FontWeight.SemiBold)
            } else {
                Text("Criar conta e verificar e-mail", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
