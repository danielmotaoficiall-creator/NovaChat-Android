package com.novachat.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.novachat.media.NovaMediaHelper
import com.novachat.model.AvatarStyle
import com.novachat.model.ContactPerson
import com.novachat.ui.theme.NovaTheme
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun EditGroupDialog(
    initialTitle: String,
    initialDescription: String,
    initialAvatar: AvatarStyle,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSave: (title: String, description: String, avatarBytes: ByteArray?, removeAvatar: Boolean) -> Unit
) {
    val colors = NovaTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    var pickedPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var removePhoto by rememberSaveable { mutableStateOf(false) }
    var processingPhoto by remember { mutableStateOf(false) }
    var cameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }

    val previewAvatar = remember(initialAvatar, pickedPhotoBytes, removePhoto) {
        when {
            removePhoto -> initialAvatar.copy(photoBytes = null)
            pickedPhotoBytes != null -> initialAvatar.copy(photoBytes = pickedPhotoBytes)
            else -> initialAvatar
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                processingPhoto = true
                NovaMediaHelper.prepareAvatarPhoto(context, uri).fold(
                    onSuccess = { bytes ->
                        pickedPhotoBytes = bytes
                        removePhoto = false
                    },
                    onFailure = { onShowMessage(it.message ?: "Não foi possível carregar a foto.") }
                )
                processingPhoto = false
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = cameraFilePath
        cameraFilePath = null
        if (success && !path.isNullOrBlank()) {
            scope.launch {
                processingPhoto = true
                NovaMediaHelper.prepareAvatarPhotoFromFile(File(path)).fold(
                    onSuccess = { bytes ->
                        pickedPhotoBytes = bytes
                        removePhoto = false
                    },
                    onFailure = { onShowMessage(it.message ?: "Não foi possível usar a foto da câmera.") }
                )
                processingPhoto = false
            }
        }
    }

    fun launchCameraNow() {
        runCatching {
            val (uri, file) = NovaMediaHelper.createTempCameraImageUri(context)
            cameraFilePath = file.absolutePath
            cameraLauncher.launch(uri)
        }.onFailure {
            onShowMessage("Não foi possível abrir a câmera.")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraNow() else onShowMessage("Permita acesso à câmera para fotografar.")
    }

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Editar grupo", style = MaterialTheme.typography.titleLarge, color = colors.text1)
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isBusy) { onDismiss() },
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AvatarBadge(avatar = previewAvatar, size = 84.dp, cornerRadius = 42.dp)
                        if (processingPhoto) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(enabled = !isBusy && !processingPhoto) {
                                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            color = colors.surface2,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(15.dp))
                                Text("Galeria", style = MaterialTheme.typography.labelMedium, color = colors.text1)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(enabled = !isBusy && !processingPhoto) {
                                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                    if (ok) launchCameraNow() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                            color = colors.surface2,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(15.dp))
                                Text("Câmera", style = MaterialTheme.typography.labelMedium, color = colors.text1)
                            }
                        }
                        if (previewAvatar.photoBytes != null) {
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !isBusy && !processingPhoto) {
                                        pickedPhotoBytes = null
                                        removePhoto = true
                                    },
                                color = colors.coralSoft
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover foto", tint = colors.coral, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(40) },
                    label = { Text("Nome do grupo") },
                    singleLine = true,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderStrong,
                        focusedTextColor = colors.text1,
                        unfocusedTextColor = colors.text1
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(220) },
                    label = { Text("Descrição") },
                    maxLines = 3,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderStrong,
                        focusedTextColor = colors.text1,
                        unfocusedTextColor = colors.text1
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onSave(title, description, pickedPhotoBytes, removePhoto) },
                    enabled = !isBusy && !processingPhoto && title.trim().length >= 2,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text("Salvar alterações", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddGroupMembersDialog(
    availableContacts: List<ContactPerson>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (selectedUids: Set<String>, extraHandle: String) -> Unit
) {
    val colors = NovaTheme.colors
    var selected by remember { mutableStateOf(setOf<String>()) }
    var handleInput by rememberSaveable { mutableStateOf("") }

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
                    Text("Adicionar participantes", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isBusy) { onDismiss() },
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                OutlinedTextField(
                    value = handleInput,
                    onValueChange = { handleInput = it.take(30) },
                    label = { Text("Adicionar por @usuario (opcional)") },
                    placeholder = { Text("@usuario") },
                    singleLine = true,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderStrong,
                        focusedTextColor = colors.text1,
                        unfocusedTextColor = colors.text1
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (availableContacts.isNotEmpty()) {
                    Text("SEUS CONTATOS", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(availableContacts, key = { it.id }) { person ->
                            val picked = person.id in selected
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (picked) colors.accentSoft else colors.surface2,
                                border = BorderStroke(1.dp, if (picked) colors.accent else colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isBusy) {
                                        selected = if (picked) selected - person.id else selected + person.id
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AvatarBadge(avatar = person.avatar, size = 36.dp, cornerRadius = 18.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(person.name, style = MaterialTheme.typography.titleSmall, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(person.role, style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (picked) colors.accent else Color.Transparent)
                                            .border(1.5.dp, if (picked) colors.accent else colors.text3, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (picked) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { onSubmit(selected, handleInput) },
                    enabled = !isBusy && (selected.isNotEmpty() || handleInput.trim().length >= 3),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Adicionar ao grupo", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun JoinGroupByLinkDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    val colors = NovaTheme.colors
    var code by rememberSaveable { mutableStateOf("") }

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                        Text("Entrar em grupo", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    }
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isBusy) { onDismiss() },
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Text(
                    text = "Cole o link de convite (ex.: novachat.app/g/grp_...) enviado por um membro do grupo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text3
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(120) },
                    label = { Text("Link ou código do grupo") },
                    singleLine = true,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderStrong,
                        focusedTextColor = colors.text1,
                        unfocusedTextColor = colors.text1
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.borderStrong),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar", color = colors.text2)
                    }
                    Button(
                        onClick = { onJoin(code) },
                        enabled = !isBusy && code.trim().length >= 10,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Text("Entrar", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
