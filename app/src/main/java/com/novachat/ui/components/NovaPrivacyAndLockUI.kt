package com.novachat.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.novachat.model.AppLockTimeout
import com.novachat.model.ContactPerson
import com.novachat.model.DisappearingTimer
import com.novachat.security.NovaAppLockManager
import com.novachat.ui.theme.NovaTheme

@Composable
fun AppLockOverlay(
    userName: String,
    biometricEnabled: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSubmitPin: (String) -> Boolean,
    onBiometricUnlocked: () -> Unit
) {
    val colors = NovaTheme.colors
    val context = LocalContext.current
    val biometricSupported = remember(context) { NovaAppLockManager.isBiometricAvailable(context) }
    val showBiometric = biometricEnabled && biometricSupported
    var enteredPin by remember { mutableStateOf("") }
    var bioFeedback by remember { mutableStateOf<String?>(null) }

    fun triggerBiometric() {
        if (!showBiometric) return
        bioFeedback = null
        NovaAppLockManager.authenticateBiometric(
            context = context,
            onSuccess = onBiometricUnlocked,
            onError = { err -> if (!err.isNullOrBlank()) bioFeedback = err }
        )
    }

    LaunchedEffect(showBiometric) {
        if (showBiometric) {
            triggerBiometric()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Shield & Identity
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.accentSoft,
                    border = BorderStroke(1.dp, colors.accent),
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "NovaChat bloqueado",
                            tint = colors.accentText,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = "NovaChat Bloqueado",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.text1,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Digite seu PIN para continuar, ${userName.substringBefore(" ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text3,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(12.dp))

                // PIN Dot Indicators (6 slots, minimum 4)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (idx in 0 until NovaAppLockManager.MAX_PIN_LENGTH) {
                        val filled = idx < enteredPin.length
                        Surface(
                            shape = CircleShape,
                            color = if (filled) colors.accent else colors.surface2,
                            border = BorderStroke(1.dp, if (filled) colors.accent else colors.borderStrong),
                            modifier = Modifier.size(14.dp)
                        ) {}
                    }
                }

                val feedback = errorMessage ?: bioFeedback
                if (!feedback.isNullOrBlank()) {
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.coral,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // Numeric Keypad
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally)
                    ) {
                        row.forEach { digit ->
                            PinKeyButton(
                                label = digit,
                                onClick = {
                                    onClearError()
                                    bioFeedback = null
                                    if (enteredPin.length < NovaAppLockManager.MAX_PIN_LENGTH) {
                                        enteredPin += digit
                                    }
                                }
                            )
                        }
                    }
                }

                // Bottom row: Biometric (or blank) | 0 | Backspace
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBiometric) {
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable { triggerBiometric() },
                            color = colors.accentSoft,
                            border = BorderStroke(1.dp, colors.accent)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Fingerprint,
                                    contentDescription = "Usar biometria",
                                    tint = colors.accentText,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.size(72.dp))
                    }

                    PinKeyButton(
                        label = "0",
                        onClick = {
                            onClearError()
                            bioFeedback = null
                            if (enteredPin.length < NovaAppLockManager.MAX_PIN_LENGTH) {
                                enteredPin += "0"
                            }
                        }
                    )

                    Surface(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable(enabled = enteredPin.isNotEmpty()) {
                                onClearError()
                                if (enteredPin.isNotEmpty()) {
                                    enteredPin = enteredPin.dropLast(1)
                                }
                            },
                        color = colors.surface1
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Apagar dígito",
                                tint = if (enteredPin.isNotEmpty()) colors.text1 else colors.text3,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Button(
                    onClick = {
                        val ok = onSubmitPin(enteredPin)
                        if (!ok) enteredPin = ""
                    },
                    enabled = enteredPin.length >= NovaAppLockManager.MIN_PIN_LENGTH,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = "Desbloquear",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    onClick: () -> Unit
) {
    val colors = NovaTheme.colors
    Surface(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        color = colors.surface1,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.text1,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun AppLockSettingsDialog(
    enabled: Boolean,
    biometricEnabled: Boolean,
    timeout: AppLockTimeout,
    errorMessage: String?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onEnableLock: (pin: String, confirmPin: String, biometric: Boolean, timeout: AppLockTimeout, onDone: () -> Unit) -> Unit,
    onDisableLock: (currentPin: String, onDone: () -> Unit) -> Unit,
    onUpdateSettings: (biometric: Boolean?, timeout: AppLockTimeout?) -> Unit,
    onLockNow: () -> Unit
) {
    val colors = NovaTheme.colors
    val context = LocalContext.current
    val biometricSupported = remember(context) { NovaAppLockManager.isBiometricAvailable(context) }

    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var disablePin by remember { mutableStateOf("") }
    var showDisableForm by remember { mutableStateOf(false) }
    var draftBiometric by remember(biometricEnabled) { mutableStateOf(biometricEnabled) }
    var draftTimeout by remember(timeout) { mutableStateOf(timeout) }

    Dialog(onDismissRequest = {
        onClearError()
        onDismiss()
    }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (enabled) "Bloqueio do Aplicativo" else "Ativar Bloqueio",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.text1
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable {
                                onClearError()
                                onDismiss()
                            },
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (!enabled) {
                    Text(
                        text = "Crie um PIN de 4 a 6 dígitos para proteger suas conversas ao abrir ou retornar ao app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.text3
                    )

                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            if (it.length <= NovaAppLockManager.MAX_PIN_LENGTH && it.all(Char::isDigit)) {
                                pin = it
                                onClearError()
                            }
                        },
                        label = { Text("Novo PIN (4 a 6 dígitos)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.text1,
                            unfocusedTextColor = colors.text1,
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.borderStrong
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = {
                            if (it.length <= NovaAppLockManager.MAX_PIN_LENGTH && it.all(Char::isDigit)) {
                                confirmPin = it
                                onClearError()
                            }
                        },
                        label = { Text("Confirmar PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.text1,
                            unfocusedTextColor = colors.text1,
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.borderStrong
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (biometricSupported) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Desbloquear com Biometria", style = MaterialTheme.typography.titleSmall, color = colors.text1)
                                Text("Impressão digital ou rosto", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                            }
                            Switch(
                                checked = draftBiometric,
                                onCheckedChange = { draftBiometric = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accent)
                            )
                        }
                    }

                    Text("BLOQUEIO AUTOMÁTICO", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 0.7.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppLockTimeout.entries.forEach { option ->
                            val selected = draftTimeout == option
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) colors.accentSoft else colors.surface2,
                                border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { draftTimeout = option }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(option.label, style = MaterialTheme.typography.bodyMedium, color = colors.text1)
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = colors.coral)
                    }

                    Button(
                        onClick = {
                            onEnableLock(pin, confirmPin, draftBiometric, draftTimeout) {
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ativar bloqueio", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    if (biometricSupported) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Desbloquear com Biometria", style = MaterialTheme.typography.titleSmall, color = colors.text1)
                                Text("Usar digital ou reconhecimento facial", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                            }
                            Switch(
                                checked = biometricEnabled,
                                onCheckedChange = { onUpdateSettings(it, null) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accent)
                            )
                        }
                    }

                    Text("BLOQUEIO AUTOMÁTICO", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 0.7.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppLockTimeout.entries.forEach { option ->
                            val selected = timeout == option
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) colors.accentSoft else colors.surface2,
                                border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onUpdateSettings(null, option) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(option.label, style = MaterialTheme.typography.bodyMedium, color = colors.text1)
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (showDisableForm) {
                        OutlinedTextField(
                            value = disablePin,
                            onValueChange = {
                                if (it.length <= NovaAppLockManager.MAX_PIN_LENGTH && it.all(Char::isDigit)) {
                                    disablePin = it
                                    onClearError()
                                }
                            },
                            label = { Text("Digite seu PIN atual para desativar") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.text1,
                                unfocusedTextColor = colors.text1,
                                focusedBorderColor = colors.coral,
                                unfocusedBorderColor = colors.borderStrong
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!errorMessage.isNullOrBlank()) {
                            Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = colors.coral)
                        }
                        Button(
                            onClick = {
                                onDisableLock(disablePin) {
                                    onDismiss()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.coral),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Confirmar desativação", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onLockNow()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Bloquear agora", color = Color.White, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showDisableForm = true },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.coral),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Desativar", color = colors.coral, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BlockedContactsDialog(
    blockedContacts: List<ContactPerson>,
    onUnblock: (uid: String, name: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NovaTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = colors.coral, modifier = Modifier.size(20.dp))
                        Text("Contatos Bloqueados (${blockedContacts.size})", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    }
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (blockedContacts.isEmpty()) {
                    Text(
                        text = "Nenhum contato bloqueado no momento. Contatos bloqueados não podem enviar mensagens nem iniciar chamadas para você.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text3,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(blockedContacts, key = { it.id }) { person ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surface2,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        AvatarBadge(avatar = person.avatar, size = 38.dp, cornerRadius = 19.dp)
                                        Column {
                                            Text(person.name, style = MaterialTheme.typography.titleSmall, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(person.role, style = MaterialTheme.typography.bodySmall, color = colors.text3, maxLines = 1)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.accentSoft,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onUnblock(person.id, person.name) }
                                    ) {
                                        Text(
                                            text = "Desbloquear",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accentText,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DisappearingTimerDialog(
    currentSeconds: Long,
    onSelect: (DisappearingTimer) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NovaTheme.colors
    val current = DisappearingTimer.fromSeconds(currentSeconds)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Timer, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                        Text("Mensagens Temporárias", style = MaterialTheme.typography.titleLarge, color = colors.text1)
                    }
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Text(
                    text = "Quando ativado, novas mensagens enviadas nesta conversa desaparecem automaticamente após o prazo escolhido.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.text3
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DisappearingTimer.entries.forEach { timer ->
                        val selected = timer == current
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.accentSoft else colors.surface2,
                            border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelect(timer)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(timer.label, style = MaterialTheme.typography.titleSmall, color = colors.text1)
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
