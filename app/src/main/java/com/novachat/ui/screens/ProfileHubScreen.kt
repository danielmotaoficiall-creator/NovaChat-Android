package com.novachat.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.NovaThemeMode
import com.novachat.model.UserPresence
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.components.BackupDialogMode
import com.novachat.ui.components.BackupRestoreDialog
import com.novachat.ui.components.DeleteAccountDialog
import com.novachat.ui.components.EditProfileDialog
import com.novachat.ui.components.PresencePickerDialog
import com.novachat.ui.components.presenceDotColor
import com.novachat.ui.theme.NovaTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ProfileHubScreen(
    uiState: NovaUiState,
    onOpenQr: () -> Unit,
    onSelectPresence: (UserPresence) -> Unit,
    onUpdateProfile: (displayName: String, bio: String, avatarBytes: ByteArray?, removeAvatar: Boolean, onDone: () -> Unit) -> Unit,
    onClearProfileError: () -> Unit,
    onExportBackup: (outputUri: Uri, password: String, onDone: () -> Unit) -> Unit,
    onRestoreBackup: (inputUri: Uri, password: String, onDone: () -> Unit) -> Unit,
    onCopyHandle: () -> Unit,
    onResendVerification: () -> Unit,
    onRefreshVerification: () -> Unit,
    onSelectTheme: (NovaThemeMode) -> Unit,
    onToggleReducedMotion: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: (password: String) -> Unit
) {
    val colors = NovaTheme.colors
    val presenceColor = presenceDotColor(uiState.userPresence)

    var showEditProfile by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showPresencePicker by remember { mutableStateOf(false) }
    var backupDialogMode by remember { mutableStateOf<BackupDialogMode?>(null) }
    var pendingBackupPassword by remember { mutableStateOf<String?>(null) }
    var showDeleteAccount by remember { mutableStateOf(false) }

    val createBackupFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pass = pendingBackupPassword
        pendingBackupPassword = null
        if (uri != null && !pass.isNullOrBlank()) {
            onExportBackup(uri, pass) { backupDialogMode = null }
        }
    }

    val openBackupFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val pass = pendingBackupPassword
        pendingBackupPassword = null
        if (uri != null && !pass.isNullOrBlank()) {
            onRestoreBackup(uri, pass) { backupDialogMode = null }
        }
    }

    if (showEditProfile) {
        EditProfileDialog(
            initialName = uiState.userName,
            initialBio = uiState.userBio,
            initialAvatar = uiState.userAvatar,
            isSaving = uiState.profileSaving,
            errorMessage = uiState.profileError,
            onClearError = onClearProfileError,
            onDismiss = {
                onClearProfileError()
                showEditProfile = false
            },
            onShowMessage = onShowMessage,
            onSave = { name, bio, photoBytes, removePhoto ->
                onUpdateProfile(name, bio, photoBytes, removePhoto) {
                    showEditProfile = false
                }
            }
        )
    }

    if (showPresencePicker) {
        PresencePickerDialog(
            currentPresence = uiState.userPresence,
            onDismiss = { showPresencePicker = false },
            onSelectPresence = onSelectPresence
        )
    }

    backupDialogMode?.let { mode ->
        BackupRestoreDialog(
            mode = mode,
            isBusy = uiState.backupBusy,
            onDismiss = { backupDialogMode = null },
            onSubmit = { password ->
                pendingBackupPassword = password
                if (mode == BackupDialogMode.EXPORT) {
                    val dateStamp = runCatching {
                        LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                    }.getOrDefault("backup")
                    createBackupFileLauncher.launch("NovaChat-Backup-$dateStamp.novabak")
                } else {
                    openBackupFileLauncher.launch(arrayOf("*/*"))
                }
            }
        )
    }

    if (showDeleteAccount) {
        DeleteAccountDialog(
            isBusy = uiState.deleteAccountBusy,
            onDismiss = { showDeleteAccount = false },
            onConfirmDelete = { password ->
                onDeleteAccount(password)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Você", style = MaterialTheme.typography.titleLarge, color = colors.text1)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.clip(CircleShape).clickable { showEditProfile = true },
                    color = colors.surface1,
                    border = BorderStroke(1.dp, colors.borderStrong)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                        Text("Editar", style = MaterialTheme.typography.labelMedium, color = colors.text1)
                    }
                }
                Surface(
                    modifier = Modifier.clip(CircleShape).clickable { onOpenQr() },
                    color = colors.surface1,
                    border = BorderStroke(1.dp, colors.borderStrong)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = colors.text1, modifier = Modifier.size(18.dp))
                        Text("Meu QR", style = MaterialTheme.typography.labelMedium, color = colors.text1)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Identity Card
            item(key = "identity_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surface1,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clickable { showEditProfile = true }
                            ) {
                                AvatarBadge(
                                    avatar = uiState.userAvatar,
                                    size = 64.dp,
                                    cornerRadius = 20.dp,
                                    presence = uiState.userPresence,
                                    onlineDotBorderColor = colors.surface1
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(22.dp),
                                    shape = CircleShape,
                                    color = colors.accent,
                                    border = BorderStroke(1.5.dp, colors.surface1)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.PhotoCamera,
                                            contentDescription = "Alterar foto do avatar",
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(uiState.userName, style = MaterialTheme.typography.titleLarge, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (uiState.isEmailVerified) {
                                        Icon(Icons.Rounded.Verified, contentDescription = "E-mail verificado", tint = colors.accent, modifier = Modifier.size(17.dp))
                                    }
                                }
                                Text(uiState.userBio, style = MaterialTheme.typography.bodySmall, color = colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    modifier = Modifier.clip(CircleShape).clickable { showPresencePicker = true },
                                    color = colors.surface2,
                                    border = BorderStroke(1.dp, colors.borderStrong)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(presenceColor))
                                        Text(uiState.userPresence.label, style = MaterialTheme.typography.labelSmall, color = colors.text1, fontWeight = FontWeight.Medium)
                                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Alterar status", tint = colors.text3, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = colors.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Seu @usuario (exclusivo)", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                Text("@${uiState.userHandle}", style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Monospace, color = colors.accentText)
                            }
                            Surface(
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onCopyHandle() },
                                color = colors.surface2
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = colors.text2, modifier = Modifier.size(14.dp))
                                    Text("Copiar", style = MaterialTheme.typography.labelMedium, color = colors.text2)
                                }
                            }
                        }
                    }
                }
            }

            // Email Verification Banner if not verified yet
            if (!uiState.isEmailVerified) {
                item(key = "verify_email_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.accentSoft,
                        border = BorderStroke(1.dp, colors.accent)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.MarkEmailRead, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                                Text("Confirme seu e-mail", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                            }
                            Text(
                                "Enviamos um link de confirmação para ${uiState.userEmail}. Confirme para ativar o selo verificado da sua conta.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text2
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onRefreshVerification() },
                                    color = colors.accent
                                ) {
                                    Text("Já verifiquei", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                }
                                Surface(
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onResendVerification() },
                                    color = colors.surface1,
                                    border = BorderStroke(1.dp, colors.borderStrong)
                                ) {
                                    Text("Reenviar e-mail", color = colors.text1, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Encrypted Backup & Restore Card
            item(key = "backup_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("BACKUP CRIPTOGRAFADO", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp, modifier = Modifier.padding(start = 6.dp))
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = RoundedCornerShape(12.dp), color = colors.surface2, modifier = Modifier.size(38.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (uiState.backupBusy) {
                                            CircularProgressIndicator(color = colors.accentText, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                        } else {
                                            Icon(Icons.Rounded.Backup, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Conversas e Mídias", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                    Text(
                                        text = uiState.lastBackupSummary
                                            ?: "Mensagens, fotos, vídeos, áudios e documentos protegidos por senha",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.text3
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !uiState.backupBusy) { backupDialogMode = BackupDialogMode.EXPORT },
                                    color = colors.accent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 11.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Fazer backup", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !uiState.backupBusy) { backupDialogMode = BackupDialogMode.IMPORT },
                                    color = colors.surface2,
                                    border = BorderStroke(1.dp, colors.borderStrong)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 11.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, tint = colors.text1, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Restaurar", style = MaterialTheme.typography.labelLarge, color = colors.text1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Appearance & Accessibility Group
            item(key = "appearance_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("EXPERIÊNCIA & APARÊNCIA", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp, modifier = Modifier.padding(start = 6.dp))
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface2, modifier = Modifier.size(38.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Tema do Aplicativo", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text(uiState.themeMode.subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.canvas,
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        NovaThemeMode.entries.forEach { mode ->
                                            val selected = uiState.themeMode == mode
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (selected) colors.accent else Color.Transparent)
                                                    .clickable { onSelectTheme(mode) }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (selected) Color.White else colors.text2
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.border)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleReducedMotion() }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface2, modifier = Modifier.size(38.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.SlowMotionVideo, contentDescription = null, tint = colors.text2, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Reduzir Movimento", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text("Respeita acessibilidade de movimento", style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                                    }
                                }
                                Switch(
                                    checked = uiState.reducedMotion,
                                    onCheckedChange = { onToggleReducedMotion() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = colors.accent
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Security Info, Sign Out & Account Deletion
            item(key = "security_and_logout") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PRIVACIDADE E CONTA", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp, modifier = Modifier.padding(start = 6.dp))
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(12.dp), color = colors.surface2, modifier = Modifier.size(38.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = colors.online, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("Isolamento de Dados", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                    Text("Seus dados e backups são exclusivos da sua conta", style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                                }
                            }
                            HorizontalDivider(color = colors.border)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(12.dp), color = colors.surface2, modifier = Modifier.size(38.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Language, contentDescription = null, tint = colors.text2, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("Idioma", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                    Text("Português (Brasil) · NovaChat v2.4.1", style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                                }
                            }
                        }
                    }

                    // Sign Out Button
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSignOut() },
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.borderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = colors.text1, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sair da conta", style = MaterialTheme.typography.labelLarge, color = colors.text1)
                        }
                    }

                    // Permanent Account Deletion Button
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = !uiState.deleteAccountBusy) { showDeleteAccount = true },
                        color = colors.coralSoft,
                        border = BorderStroke(1.dp, colors.coral.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = colors.coral, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Excluir conta permanentemente", style = MaterialTheme.typography.labelLarge, color = colors.coral)
                        }
                    }
                }
            }
        }
    }
}
