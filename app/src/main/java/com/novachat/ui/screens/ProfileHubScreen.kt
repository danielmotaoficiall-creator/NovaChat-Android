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
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.AppLockTimeout
import com.novachat.model.AvatarVisibility
import com.novachat.model.NovaThemeMode
import com.novachat.model.UserPresence
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AppLockSettingsDialog
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.components.BackupDialogMode
import com.novachat.ui.components.BackupRestoreDialog
import com.novachat.ui.components.BlockedContactsDialog
import com.novachat.ui.components.DeleteAccountDialog
import com.novachat.ui.components.EditProfileDialog
import com.novachat.ui.components.NovaAnchoredMenu
import com.novachat.ui.components.NovaAnchoredMenuEntry
import com.novachat.ui.components.NovaFloatingCircleButton
import com.novachat.ui.components.NovaTactileActionTile
import com.novachat.ui.components.presenceDotColor
import com.novachat.ui.theme.NovaTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ProfileHubScreen(
    uiState: NovaUiState,
    onOpenDrawer: () -> Unit = {},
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
    onEnableAppLock: (pin: String, confirmPin: String, biometric: Boolean, timeout: AppLockTimeout, onDone: () -> Unit) -> Unit,
    onDisableAppLock: (currentPin: String, onDone: () -> Unit) -> Unit,
    onUpdateAppLockSettings: (biometric: Boolean?, timeout: AppLockTimeout?) -> Unit,
    onLockAppNow: () -> Unit,
    onClearAppLockError: () -> Unit,
    onSetSendReadReceipts: (Boolean) -> Unit,
    onSetShowTypingIndicator: (Boolean) -> Unit,
    onSetShowOnlineStatus: (Boolean) -> Unit,
    onSetAvatarVisibility: (AvatarVisibility) -> Unit,
    onSetBlockScreenshots: (Boolean) -> Unit,
    onToggleBlockUser: (targetUid: String, displayName: String) -> Unit,
    onOpenStarredMessages: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: (password: String) -> Unit
) {
    val colors = NovaTheme.colors
    val presenceColor = presenceDotColor(uiState.userPresence)

    var showEditProfile by rememberSaveable { mutableStateOf(false) }
    var showPresenceMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var backupDialogMode by remember { mutableStateOf<BackupDialogMode?>(null) }
    var pendingBackupPassword by remember { mutableStateOf<String?>(null) }
    var showDeleteAccount by remember { mutableStateOf(false) }
    var showAppLockDialog by remember { mutableStateOf(false) }
    var showBlockedContactsDialog by remember { mutableStateOf(false) }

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

    if (showAppLockDialog) {
        AppLockSettingsDialog(
            enabled = uiState.appLockEnabled,
            biometricEnabled = uiState.appLockBiometricEnabled,
            timeout = uiState.appLockTimeout,
            errorMessage = uiState.appLockError,
            onClearError = onClearAppLockError,
            onDismiss = { showAppLockDialog = false },
            onEnableLock = onEnableAppLock,
            onDisableLock = onDisableAppLock,
            onUpdateSettings = onUpdateAppLockSettings,
            onLockNow = onLockAppNow
        )
    }

    if (showBlockedContactsDialog) {
        BlockedContactsDialog(
            blockedContacts = uiState.blockedContacts,
            onUnblock = onToggleBlockUser,
            onDismiss = { showBlockedContactsDialog = false }
        )
    }

    val presenceEntries = UserPresence.entries.map { option ->
        NovaAnchoredMenuEntry(
            label = option.label,
            icon = Icons.Rounded.Circle,
            accentColor = presenceDotColor(option),
            onClick = { onSelectPresence(option) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // Telegram Settings Top Bar with Drawer Menu (☰)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface1)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable { onOpenDrawer() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Abrir menu",
                            tint = colors.text1,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Text(
                        text = "Configurações",
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.text1
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable { onOpenQr() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "Meu QR",
                            tint = colors.text1,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable { showOverflowMenu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Mais opções da conta",
                                tint = colors.text1,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        NovaAnchoredMenu(
                            expanded = showOverflowMenu,
                            onDismiss = { showOverflowMenu = false },
                            entries = listOf(
                                NovaAnchoredMenuEntry(
                                    label = "Editar perfil",
                                    icon = Icons.Outlined.Edit,
                                    onClick = { showEditProfile = true }
                                ),
                                NovaAnchoredMenuEntry(
                                    label = "Fazer backup",
                                    icon = Icons.Outlined.Backup,
                                    onClick = { backupDialogMode = BackupDialogMode.EXPORT }
                                ),
                                NovaAnchoredMenuEntry(
                                    label = "Restaurar backup",
                                    icon = Icons.Outlined.Restore,
                                    onClick = { backupDialogMode = BackupDialogMode.IMPORT }
                                ),
                                NovaAnchoredMenuEntry(
                                    label = "Meu código QR",
                                    icon = Icons.Outlined.QrCode2,
                                    onClick = onOpenQr
                                ),
                                NovaAnchoredMenuEntry(
                                    label = "Excluir conta",
                                    icon = Icons.Outlined.DeleteForever,
                                    destructive = true,
                                    onClick = { showDeleteAccount = true }
                                )
                            )
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Centered Circular Hero Identity (matching reference layout)
            item(key = "profile_hero") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clickable { showEditProfile = true }
                    ) {
                        AvatarBadge(
                            avatar = uiState.userAvatar,
                            size = 96.dp,
                            cornerRadius = 48.dp,
                            presence = uiState.userPresence,
                            onlineDotBorderColor = colors.canvas
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(28.dp),
                            shape = CircleShape,
                            color = colors.accent,
                            border = BorderStroke(2.dp, colors.canvas)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.PhotoCamera,
                                    contentDescription = "Alterar foto do avatar",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = uiState.userName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.text1,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.isEmailVerified) {
                            Icon(
                                Icons.Rounded.Verified,
                                contentDescription = "E-mail verificado",
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = uiState.userBio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text3,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(10.dp))

                    // Presence Pill with Anchored Floating Popover Menu
                    Box {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showPresenceMenu = true },
                            color = colors.surface1
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(presenceColor))
                                Text(
                                    text = uiState.userPresence.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.text1
                                )
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Alterar status",
                                    tint = colors.text3,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        NovaAnchoredMenu(
                            expanded = showPresenceMenu,
                            onDismiss = { showPresenceMenu = false },
                            entries = presenceEntries
                        )
                    }
                }
            }

            // 4 Equal-Width Tactile Quick-Action Tiles (matching reference geometry)
            item(key = "profile_quick_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NovaTactileActionTile(
                        icon = Icons.Rounded.Edit,
                        label = "Editar",
                        onClick = { showEditProfile = true },
                        modifier = Modifier.weight(1f)
                    )
                    NovaTactileActionTile(
                        icon = Icons.Rounded.Backup,
                        label = "Backup",
                        onClick = { if (!uiState.backupBusy) backupDialogMode = BackupDialogMode.EXPORT },
                        modifier = Modifier.weight(1f)
                    )
                    NovaTactileActionTile(
                        icon = Icons.Rounded.Restore,
                        label = "Restaurar",
                        onClick = { if (!uiState.backupBusy) backupDialogMode = BackupDialogMode.IMPORT },
                        modifier = Modifier.weight(1f)
                    )
                    NovaTactileActionTile(
                        icon = Icons.Rounded.QrCode2,
                        label = "Meu QR",
                        onClick = onOpenQr,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Clean Borderless Identity Info Card (@usuario + email)
            item(key = "identity_info_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface1
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopyHandle() }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "@${uiState.userHandle}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontFamily = FontFamily.Monospace,
                                    color = colors.accentText
                                )
                                Text(
                                    text = "Nome de usuário exclusivo · Toque para copiar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.text3
                                )
                            }
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "Copiar @usuario",
                                tint = colors.text3,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (uiState.userEmail.isNotBlank()) {
                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(uiState.userEmail, style = MaterialTheme.typography.bodyLarge, color = colors.text1)
                                Text("E-mail privado (oculto para outros usuários)", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                            }
                        }
                    }
                }
            }

            // Email Verification Banner if not verified yet
            if (!uiState.isEmailVerified) {
                item(key = "verify_email_card") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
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
                                    color = colors.surface1
                                ) {
                                    Text("Reenviar e-mail", color = colors.text1, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Encrypted Backup status card
            item(key = "backup_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("BACKUP CRIPTOGRAFADO", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 0.8.sp, modifier = Modifier.padding(start = 6.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface1
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = CircleShape, color = colors.surface2, modifier = Modifier.size(40.dp)) {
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
                                    color = colors.surface2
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
                    Text("EXPERIÊNCIA & APARÊNCIA", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 0.8.sp, modifier = Modifier.padding(start = 6.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface1
                    ) {
                        Column {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Surface(shape = CircleShape, color = colors.surface2, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Tema do Aplicativo", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text(uiState.themeMode.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.text3)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.canvas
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
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (selected) Color.White else colors.text2
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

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
                                    Surface(shape = CircleShape, color = colors.surface2, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.SlowMotionVideo, contentDescription = null, tint = colors.text2, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Reduzir Movimento", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text("Respeita acessibilidade de movimento", style = MaterialTheme.typography.bodySmall, color = colors.text3)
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

            // Security & Privacy Controls (Pack 3)
            item(key = "security_privacy_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "SEGURANÇA & PRIVACIDADE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.text3,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface1
                    ) {
                        Column {
                            // 1. App Lock (Biometric / PIN)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showAppLockDialog = true }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(shape = CircleShape, color = if (uiState.appLockEnabled) colors.accentSoft else colors.surface2, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                androidx.compose.material.icons.Icons.Outlined.Lock,
                                                contentDescription = null,
                                                tint = if (uiState.appLockEnabled) colors.accentText else colors.text2,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text("Bloqueio por Biometria / PIN", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text(
                                            text = if (uiState.appLockEnabled) {
                                                "Ativado · ${uiState.appLockTimeout.label}"
                                            } else {
                                                "Desativado · Proteja suas conversas com PIN ou digital"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (uiState.appLockEnabled) colors.accentText else colors.text3
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (uiState.appLockEnabled) colors.accentSoft else colors.surface2
                                ) {
                                    Text(
                                        text = if (uiState.appLockEnabled) "Gerenciar" else "Ativar",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (uiState.appLockEnabled) colors.accentText else colors.text1,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                            // 2. Read Receipts
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSetSendReadReceipts(!uiState.sendReadReceipts) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(shape = CircleShape, color = colors.surface2, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(androidx.compose.material.icons.Icons.Outlined.DoneAll, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Recibos de leitura", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text("Confirmar quando você lê mensagens 1:1", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                                    }
                                }
                                Switch(
                                    checked = uiState.sendReadReceipts,
                                    onCheckedChange = onSetSendReadReceipts,
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accent)
                                )
                            }

                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                            // 3. Typing indicator
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSetShowTypingIndicator(!uiState.showTypingIndicator) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(shape = CircleShape, color = colors.surface2, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Edit, contentDescription = null, tint = colors.text2, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Indicador \"digitando...\"", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text("Mostrar quando você está escrevendo", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                                    }
                                }
                                Switch(
                                    checked = uiState.showTypingIndicator,
                                    onCheckedChange = onSetShowTypingIndicator,
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accent)
                                )
                            }

                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                            // 4. Online status & Last seen
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSetShowOnlineStatus(!uiState.showOnlineStatus) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(shape = CircleShape, color = colors.surface2, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(androidx.compose.material.icons.Icons.Outlined.Visibility, contentDescription = null, tint = colors.online, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Online e visto por último", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text("Exibir quando você está online agora", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                                    }
                                }
                                Switch(
                                    checked = uiState.showOnlineStatus,
                                    onCheckedChange = onSetShowOnlineStatus,
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accent)
                                )
                            }

                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                            // 5. Profile Photo Visibility
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Surface(shape = CircleShape, color = colors.surface2, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(androidx.compose.material.icons.Icons.Outlined.AccountCircle, contentDescription = null, tint = colors.text2, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Foto de Perfil", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text(uiState.avatarVisibility.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.text3)
                                    }
                                }
                                Surface(shape = RoundedCornerShape(14.dp), color = colors.canvas) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        AvatarVisibility.entries.forEach { vis ->
                                            val selected = uiState.avatarVisibility == vis
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (selected) colors.accent else Color.Transparent)
                                                    .clickable { onSetAvatarVisibility(vis) }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = vis.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (selected) Color.White else colors.text2,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                            // 6. Screenshot protection (FLAG_SECURE)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSetBlockScreenshots(!uiState.blockScreenshots) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(shape = CircleShape, color = colors.surface2, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Proteger capturas de tela", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text("Bloqueia prints e prévia em apps recentes", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                                    }
                                }
                                Switch(
                                    checked = uiState.blockScreenshots,
                                    onCheckedChange = onSetBlockScreenshots,
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accent)
                                )
                            }

                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                            // 7. Blocked contacts management
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showBlockedContactsDialog = true }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(shape = CircleShape, color = colors.coralSoft, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(androidx.compose.material.icons.Icons.Outlined.Block, contentDescription = null, tint = colors.coral, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Contatos bloqueados", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text(
                                            text = when (uiState.blockedContacts.size) {
                                                0 -> "Nenhum contato bloqueado"
                                                1 -> "1 contato bloqueado · Toque para gerenciar"
                                                else -> "${uiState.blockedContacts.size} contatos bloqueados · Toque para gerenciar"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.text3
                                        )
                                    }
                                }
                                Text(
                                    text = uiState.blockedContacts.size.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (uiState.blockedContacts.isNotEmpty()) colors.coral else colors.text3,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }

                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))

                            // 8. Starred / Saved Messages
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenStarredMessages() }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(shape = CircleShape, color = colors.surface2, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Mensagens favoritas", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text(
                                            text = when (uiState.starredMessages.size) {
                                                0 -> "Nenhuma mensagem salva ainda"
                                                1 -> "1 mensagem salva · Toque para abrir"
                                                else -> "${uiState.starredMessages.size} mensagens salvas · Toque para abrir"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.text3
                                        )
                                    }
                                }
                                Text(
                                    text = uiState.starredMessages.size.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (uiState.starredMessages.isNotEmpty()) Color(0xFFF59E0B) else colors.text3,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Security Info, Sign Out & Account Deletion
            item(key = "security_and_logout") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CONTA", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 0.8.sp, modifier = Modifier.padding(start = 6.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface1
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(shape = CircleShape, color = colors.surface2, modifier = Modifier.size(40.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = colors.online, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("Isolamento de Dados", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                    Text("Seus dados e backups são exclusivos da sua conta", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                                }
                            }
                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(shape = CircleShape, color = colors.surface2, modifier = Modifier.size(40.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Language, contentDescription = null, tint = colors.text2, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("Idioma", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                    Text("Português (Brasil) · NovaChat v2.13", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                                }
                            }
                        }
                    }

                    // Sign Out Button
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSignOut() },
                        color = colors.surface1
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
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !uiState.deleteAccountBusy) { showDeleteAccount = true },
                        color = colors.coralSoft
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
