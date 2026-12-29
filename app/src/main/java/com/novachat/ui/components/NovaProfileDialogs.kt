package com.novachat.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.novachat.media.NovaMediaHelper
import com.novachat.model.AvatarStyle
import com.novachat.model.ChatMessage
import com.novachat.model.ChatThread
import com.novachat.model.MessageType
import com.novachat.model.UserPresence
import com.novachat.security.AuthValidator
import com.novachat.ui.theme.NovaTheme
import java.io.File
import kotlinx.coroutines.launch

enum class BackupDialogMode { EXPORT, IMPORT }

@Composable
fun EditProfileDialog(
    initialName: String,
    initialBio: String,
    initialAvatar: AvatarStyle,
    isSaving: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSave: (displayName: String, bio: String, newPhotoBytes: ByteArray?, removePhoto: Boolean) -> Unit
) {
    val colors = NovaTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var displayName by rememberSaveable { mutableStateOf(initialName) }
    var bio by rememberSaveable { mutableStateOf(initialBio) }
    var stagedPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var removePhoto by rememberSaveable { mutableStateOf(false) }
    var processingPhoto by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }

    val previewPhotoBytes = when {
        removePhoto -> null
        stagedPhotoBytes != null -> stagedPhotoBytes
        else -> initialAvatar.photoBytes
    }
    val previewAvatar = remember(displayName, previewPhotoBytes, initialAvatar) {
        initialAvatar.copy(
            initials = AuthValidator.initialsFrom(displayName.ifBlank { initialName }),
            photoBytes = previewPhotoBytes
        )
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            localError = null
            onClearError()
            scope.launch {
                processingPhoto = true
                NovaMediaHelper.prepareAvatarPhoto(context, uri).fold(
                    onSuccess = { bytes ->
                        stagedPhotoBytes = bytes
                        removePhoto = false
                    },
                    onFailure = {
                        val msg = it.message ?: "Não foi possível usar esta foto."
                        localError = msg
                        onShowMessage(msg)
                    }
                )
                processingPhoto = false
            }
        }
    }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraPath
        pendingCameraPath = null
        val file = path?.let { File(it) }
        if (success && file != null && file.exists() && file.length() > 0L) {
            localError = null
            onClearError()
            scope.launch {
                processingPhoto = true
                NovaMediaHelper.prepareAvatarPhotoFromFile(file).fold(
                    onSuccess = { bytes ->
                        stagedPhotoBytes = bytes
                        removePhoto = false
                    },
                    onFailure = {
                        val msg = it.message ?: "Não foi possível usar a foto capturada."
                        localError = msg
                        onShowMessage(msg)
                    }
                )
                runCatching { file.delete() }
                processingPhoto = false
            }
        } else {
            runCatching { file?.delete() }
            if (success) {
                localError = "Não foi possível recuperar a foto capturada. Tente novamente."
            }
        }
    }

    fun openCameraForAvatar() {
        runCatching {
            val (uri, file) = NovaMediaHelper.createTempCameraImageUri(context)
            pendingCameraPath = file.absolutePath
            takePhotoLauncher.launch(uri)
        }.onFailure {
            localError = "Não foi possível abrir a câmera."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) openCameraForAvatar()
        else localError = "Permissão de câmera negada."
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.borderStrong,
        focusedTextColor = colors.text1,
        unfocusedTextColor = colors.text1,
        focusedLabelColor = colors.accentText,
        unfocusedLabelColor = colors.text3,
        cursorColor = colors.accent
    )

    val visibleError = localError ?: errorMessage
    val busy = processingPhoto || isSaving

    Dialog(onDismissRequest = { if (!isSaving) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Editar perfil", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    if (!isSaving) {
                        Surface(
                            modifier = Modifier.size(32.dp).clip(CircleShape).clickable { onDismiss() },
                            color = colors.surface2
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Box(contentAlignment = Alignment.Center) {
                    AvatarBadge(
                        avatar = previewAvatar,
                        size = 88.dp,
                        cornerRadius = 28.dp
                    )
                    if (processingPhoto) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color.Black.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !busy) {
                                pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        color = colors.surface2,
                        border = BorderStroke(1.dp, colors.borderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(17.dp))
                            Text("Galeria", style = MaterialTheme.typography.labelMedium, color = colors.text1)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !busy) {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                if (granted) openCameraForAvatar()
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                        color = colors.surface2,
                        border = BorderStroke(1.dp, colors.borderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(17.dp))
                            Text("Câmera", style = MaterialTheme.typography.labelMedium, color = colors.text1)
                        }
                    }
                }

                if (previewPhotoBytes != null && !isSaving) {
                    TextButton(onClick = {
                        stagedPhotoBytes = null
                        removePhoto = true
                        localError = null
                        onClearError()
                    }) {
                        Text("Remover foto do avatar", color = colors.coral, style = MaterialTheme.typography.labelMedium)
                    }
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        displayName = it.take(40)
                        localError = null
                        onClearError()
                    },
                    label = { Text("Nome de exibição") },
                    singleLine = true,
                    enabled = !isSaving,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = {
                        bio = it.take(120)
                        localError = null
                        onClearError()
                    },
                    label = { Text("Recado / Bio") },
                    maxLines = 3,
                    enabled = !isSaving,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!visibleError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.coralSoft,
                        border = BorderStroke(1.dp, colors.coral.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = visibleError,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.coral,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        localError = null
                        onClearError()
                        onSave(displayName, bio, stagedPhotoBytes, removePhoto)
                    },
                    enabled = displayName.trim().length >= 2 && !busy,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Salvando...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("Salvar perfil", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun PresencePickerDialog(
    currentPresence: UserPresence,
    onDismiss: () -> Unit,
    onSelectPresence: (UserPresence) -> Unit
) {
    val colors = NovaTheme.colors
    val descriptions = mapOf(
        UserPresence.ONLINE to "Visível e disponível para conversar",
        UserPresence.BUSY to "Sinaliza que você está ocupado no momento",
        UserPresence.UNAVAILABLE to "Indisponível temporariamente",
        UserPresence.OFFLINE to "Aparece offline para os seus contatos"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Status de disponibilidade", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    Surface(
                        modifier = Modifier.size(32.dp).clip(CircleShape).clickable { onDismiss() },
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                UserPresence.entries.forEach { option ->
                    val selected = option == currentPresence
                    val dotColor = presenceDotColor(option)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSelectPresence(option)
                                onDismiss()
                            },
                        color = if (selected) colors.accentSoft else colors.surface2,
                        border = BorderStroke(1.dp, if (selected) colors.accent else colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(option.label, style = MaterialTheme.typography.titleSmall, color = colors.text1, fontWeight = FontWeight.SemiBold)
                                Text(descriptions[option].orEmpty(), style = MaterialTheme.typography.labelSmall, color = colors.text2)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selecionado", tint = colors.accentText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BackupRestoreDialog(
    mode: BackupDialogMode,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (password: String) -> Unit
) {
    val colors = NovaTheme.colors
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }

    val isExport = mode == BackupDialogMode.EXPORT
    val canSubmit = !isBusy && password.length >= 6 && (!isExport || password == confirmPassword)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.borderStrong,
        focusedTextColor = colors.text1,
        unfocusedTextColor = colors.text1,
        focusedLabelColor = colors.accentText,
        unfocusedLabelColor = colors.text3,
        cursorColor = colors.accent
    )

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(26.dp),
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
                        Icon(
                            imageVector = if (isExport) Icons.Rounded.Backup else Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = colors.accentText,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (isExport) "Backup criptografado" else "Restaurar backup",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.text1
                        )
                    }
                    if (!isBusy) {
                        Surface(
                            modifier = Modifier.size(32.dp).clip(CircleShape).clickable { onDismiss() },
                            color = colors.surface2
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Text(
                    text = if (isExport) {
                        "Suas mensagens, fotos, vídeos, áudios e documentos serão protegidos com criptografia AES-256 e vinculados exclusivamente à sua conta."
                    } else {
                        "Escolha seu arquivo .novabak e informe a senha usada ao criar o backup. Backups de outras contas são bloqueados automaticamente."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text2
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(64) },
                    label = { Text("Senha do backup (mín. 6 caracteres)") },
                    singleLine = true,
                    enabled = !isBusy,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Mostrar senha",
                                tint = colors.text3
                            )
                        }
                    },
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isExport) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it.take(64) },
                        label = { Text("Confirme a senha do backup") },
                        singleLine = true,
                        enabled = !isBusy,
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        isError = confirmPassword.isNotEmpty() && confirmPassword != password,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = { onSubmit(password) },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isExport) "Criptografando..." else "Restaurando...")
                    } else {
                        Text(
                            text = if (isExport) "Escolher local e salvar" else "Selecionar arquivo .novabak",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeleteAccountDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: (password: String) -> Unit
) {
    val colors = NovaTheme.colors
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }

    val canDelete = !isBusy && password.isNotBlank() && confirmation.trim().equals("EXCLUIR", ignoreCase = true)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.coral,
        unfocusedBorderColor = colors.borderStrong,
        focusedTextColor = colors.text1,
        unfocusedTextColor = colors.text1,
        focusedLabelColor = colors.coral,
        unfocusedLabelColor = colors.text3,
        cursorColor = colors.coral
    )

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.coral.copy(alpha = 0.55f)),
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
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.coral, modifier = Modifier.size(22.dp))
                        Text("Excluir conta", style = MaterialTheme.typography.titleMedium, color = colors.coral)
                    }
                    if (!isBusy) {
                        Surface(
                            modifier = Modifier.size(32.dp).clip(CircleShape).clickable { onDismiss() },
                            color = colors.surface2
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Text(
                    text = "Esta ação é irreversível. Seu perfil, seu @usuario e seu acesso ao NovaChat serão removidos permanentemente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text2
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(128) },
                    label = { Text("Sua senha atual") },
                    singleLine = true,
                    enabled = !isBusy,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Mostrar senha",
                                tint = colors.text3
                            )
                        }
                    },
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it.take(16) },
                    label = { Text("Digite EXCLUIR para confirmar") },
                    singleLine = true,
                    enabled = !isBusy,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onConfirmDelete(password) },
                    enabled = canDelete,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.coral, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Excluindo...")
                    } else {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Excluir minha conta", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun ShareMessageDialog(
    message: ChatMessage,
    chats: List<ChatThread>,
    onDismiss: () -> Unit,
    onForwardToChat: (conversationId: String) -> Unit,
    onShareExternal: () -> Unit
) {
    val colors = NovaTheme.colors
    val previewLabel = when (message.type) {
        MessageType.IMAGE -> "📷 Foto${message.text.takeIf { it.isNotBlank() && !it.startsWith("📷") }?.let { " · $it" }.orEmpty()}"
        MessageType.VIDEO -> "🎬 Vídeo${message.mediaFileName?.let { " · $it" }.orEmpty()}"
        MessageType.AUDIO -> "🎤 Áudio (${NovaMediaHelper.formatDuration(message.mediaDurationMs)})"
        MessageType.DOCUMENT -> "📄 ${message.mediaFileName ?: "Documento"}"
        MessageType.CONTACT -> "👤 Contato: ${message.contactName ?: "Contato"}"
        MessageType.POLL -> "📊 Enquete: ${message.text}"
        MessageType.TEXT -> message.text
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Compartilhar mensagem", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    Surface(
                        modifier = Modifier.size(32.dp).clip(CircleShape).clickable { onDismiss() },
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surface2,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = previewLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onDismiss()
                            onShareExternal()
                        },
                    color = colors.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = CircleShape, color = colors.accent, modifier = Modifier.size(38.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Compartilhar em outro app", style = MaterialTheme.typography.labelLarge, color = colors.text1)
                            Text("Enviar para outros aplicativos do celular", style = MaterialTheme.typography.labelSmall, color = colors.text2)
                        }
                    }
                }

                if (chats.isNotEmpty()) {
                    HorizontalDivider(color = colors.border)
                    Text(
                        text = "ENCAMINHAR NO NOVACHAT",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.text3,
                        letterSpacing = 0.9.sp
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(chats, key = { it.id }) { thread ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onDismiss()
                                        onForwardToChat(thread.id)
                                    },
                                color = colors.surface2,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AvatarBadge(avatar = thread.avatar, size = 38.dp, cornerRadius = 12.dp, presence = thread.presence)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(thread.name, style = MaterialTheme.typography.labelLarge, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(thread.presence.label, style = MaterialTheme.typography.labelSmall, color = colors.text3, maxLines = 1)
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
