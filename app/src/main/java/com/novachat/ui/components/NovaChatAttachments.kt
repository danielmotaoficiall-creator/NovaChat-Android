package com.novachat.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.novachat.media.NovaMediaHelper
import com.novachat.media.VoicePlaybackState
import com.novachat.model.ChatMessage
import com.novachat.model.ContactPerson
import com.novachat.model.MessageType
import com.novachat.security.AuthValidator
import com.novachat.ui.theme.NovaTheme

@Composable
fun rememberDecodedBitmap(cacheKey: String, bytes: ByteArray?): ImageBitmap? {
    return remember(cacheKey, bytes?.size) {
        if (bytes == null || bytes.isEmpty()) null
        else runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
    }
}

@Composable
fun AttachmentPickerDialog(
    onDismiss: () -> Unit,
    onCameraPhoto: () -> Unit,
    onGalleryImage: () -> Unit,
    onVideoPick: () -> Unit,
    onCameraVideo: () -> Unit,
    onDocumentPick: () -> Unit,
    onVoiceRecord: () -> Unit,
    onContactPick: () -> Unit,
    onCreatePoll: () -> Unit = {}
) {
    val colors = NovaTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Enviar no chat",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.text1
                    )
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() },
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AttachmentTile(
                        icon = Icons.Rounded.PhotoCamera,
                        label = "Câmera",
                        tint = Color(0xFFEC4899),
                        onClick = { onDismiss(); onCameraPhoto() }
                    )
                    AttachmentTile(
                        icon = Icons.Rounded.PhotoLibrary,
                        label = "Imagem",
                        tint = Color(0xFF8B5CF6),
                        onClick = { onDismiss(); onGalleryImage() }
                    )
                    AttachmentTile(
                        icon = Icons.Rounded.Videocam,
                        label = "Vídeo",
                        tint = Color(0xFFEF4444),
                        onClick = { onDismiss(); onVideoPick() }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AttachmentTile(
                        icon = Icons.Rounded.Description,
                        label = "Documento",
                        tint = Color(0xFF3B82F6),
                        onClick = { onDismiss(); onDocumentPick() }
                    )
                    AttachmentTile(
                        icon = Icons.Rounded.Mic,
                        label = "Áudio",
                        tint = Color(0xFFF59E0B),
                        onClick = { onDismiss(); onVoiceRecord() }
                    )
                    AttachmentTile(
                        icon = Icons.Rounded.Contacts,
                        label = "Contato",
                        tint = Color(0xFF10B981),
                        onClick = { onDismiss(); onContactPick() }
                    )
                }

                HorizontalDivider(color = colors.border)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onDismiss(); onCreatePoll() },
                        color = colors.accentSoft,
                        border = BorderStroke(1.dp, colors.accent)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Poll, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                            Text("Criar enquete interativa", style = MaterialTheme.typography.labelLarge, color = colors.text1)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onDismiss(); onCameraVideo() },
                        color = colors.surface2,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                            Text("Gravar vídeo com a câmera agora", style = MaterialTheme.typography.labelLarge, color = colors.text1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = NovaTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp)
    ) {
        Surface(
            modifier = Modifier.size(54.dp),
            shape = CircleShape,
            color = tint.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.text1, maxLines = 1)
    }
}

@Composable
fun ContactShareDialog(
    contacts: List<ContactPerson>,
    onDismiss: () -> Unit,
    onPickFromPhone: () -> Unit,
    onSelectNovaContact: (ContactPerson) -> Unit
) {
    val colors = NovaTheme.colors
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
                    Text("Enviar contato", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() },
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onDismiss(); onPickFromPhone() },
                    color = colors.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = CircleShape, color = colors.accent, modifier = Modifier.size(38.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Contacts, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Agenda do celular", style = MaterialTheme.typography.labelLarge, color = colors.text1)
                            Text("Escolher um número salvo no aparelho", style = MaterialTheme.typography.labelSmall, color = colors.text2)
                        }
                    }
                }

                if (contacts.isNotEmpty()) {
                    Text(
                        text = "CONTATOS DO NOVACHAT",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.text3,
                        letterSpacing = 0.9.sp
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(contacts, key = { it.id }) { person ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onDismiss()
                                        onSelectNovaContact(person)
                                    },
                                color = colors.surface2,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AvatarBadge(avatar = person.avatar, size = 38.dp, cornerRadius = 12.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(person.name, style = MaterialTheme.typography.labelLarge, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(person.role, style = MaterialTheme.typography.labelSmall, color = colors.text3, maxLines = 1)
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
fun VoiceRecordingBar(
    elapsedMs: Long,
    amplitudes: List<Float>,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
    val colors = NovaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable { onCancel() },
            color = colors.coral.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, colors.coral.copy(alpha = 0.4f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Cancelar áudio", tint = colors.coral, modifier = Modifier.size(22.dp))
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            shape = CircleShape,
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.coral.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.coral)
                )
                Text(
                    text = NovaMediaHelper.formatDuration(elapsedMs),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.text1,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bars = amplitudes.takeLast(18)
                    bars.forEach { level ->
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height((6f + level * 20f).dp)
                                .clip(CircleShape)
                                .background(colors.accentText)
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .clickable { onSend() },
            color = colors.accent
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar áudio", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun RichMessageContent(
    msg: ChatMessage,
    isLoadingMedia: Boolean,
    voicePlayback: VoicePlaybackState,
    onOpenImage: (ChatMessage) -> Unit,
    onOpenVideo: (ChatMessage) -> Unit,
    onToggleAudio: (ChatMessage) -> Unit,
    onCycleAudioSpeed: () -> Unit = {},
    onSeekAudio: (ChatMessage, Float) -> Unit = { _, _ -> },
    onOpenDocument: (ChatMessage) -> Unit,
    onContactAction: (ChatMessage) -> Unit,
    onVotePoll: (messageId: String, optionIndex: Int, allowMultiple: Boolean) -> Unit = { _, _, _ -> },
    onDoubleTapLike: () -> Unit = {},
    onLongPressActions: () -> Unit = {}
) {
    val colors = NovaTheme.colors
    val primaryTextColor = if (msg.fromMe) Color.White else colors.text1
    val secondaryTextColor = if (msg.fromMe) Color.White.copy(alpha = 0.78f) else colors.text2

    when (msg.type) {
        MessageType.IMAGE -> {
            val bitmap = rememberDecodedBitmap("img_${msg.id}", msg.mediaBytes)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 250.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .combinedClickable(
                            onClick = { onOpenImage(msg) },
                            onDoubleClick = onDoubleTapLike,
                            onLongClick = onLongPressActions
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = msg.mediaFileName ?: "Imagem enviada",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 250.dp)
                        )
                    } else {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = secondaryTextColor, modifier = Modifier.size(34.dp))
                    }
                }
                val caption = msg.text.takeIf { it.isNotBlank() && it != "📷 Foto" && !it.startsWith("📷 ") }
                if (caption != null) {
                    Text(caption, style = MaterialTheme.typography.bodyLarge, color = primaryTextColor)
                }
            }
        }

        MessageType.VIDEO -> {
            val thumb = rememberDecodedBitmap("vid_${msg.id}", msg.mediaThumbBytes)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0E1118))
                        .combinedClickable(
                            enabled = !isLoadingMedia,
                            onClick = { onOpenVideo(msg) },
                            onDoubleClick = onDoubleTapLike,
                            onLongClick = onLongPressActions
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumb != null) {
                        Image(
                            bitmap = thumb,
                            contentDescription = "Miniatura de vídeo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLoadingMedia) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
                            } else {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Reproduzir vídeo", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                            Text(
                                text = "🎬 ${NovaMediaHelper.formatDuration(msg.mediaDurationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (msg.mediaSizeBytes > 0L) {
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                                Text(
                                    text = NovaMediaHelper.formatFileSize(msg.mediaSizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
                val caption = msg.text.takeIf { it.isNotBlank() && !it.startsWith("🎬") }
                if (caption != null) {
                    Text(caption, style = MaterialTheme.typography.bodyLarge, color = primaryTextColor)
                }
            }
        }

        MessageType.AUDIO -> {
            val isThis = voicePlayback.playingMessageId == msg.id
            val isPlaying = isThis && voicePlayback.isPlaying
            val progress = if (isThis) voicePlayback.progress else 0f
            val timeLabel = if (isThis && voicePlayback.positionMs > 0L) {
                NovaMediaHelper.formatDuration(voicePlayback.positionMs)
            } else {
                NovaMediaHelper.formatDuration(msg.mediaDurationMs)
            }
            val speedLabel = when {
                voicePlayback.playbackSpeed >= 1.9f -> "2x"
                voicePlayback.playbackSpeed >= 1.4f -> "1.5x"
                else -> "1x"
            }
            val waveHeights = remember(msg.id) {
                val seed = msg.id.hashCode()
                List(22) { idx ->
                    val v = ((seed * 31 + idx * 17) and 0x7FFFFFFF) % 100
                    8f + (v / 100f) * 18f
                }
            }
            Row(
                modifier = Modifier
                    .width(248.dp)
                    .combinedClickable(
                        onClick = { onToggleAudio(msg) },
                        onDoubleClick = onDoubleTapLike,
                        onLongClick = onLongPressActions
                    )
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isLoadingMedia) { onToggleAudio(msg) },
                    color = if (msg.fromMe) Color.White.copy(alpha = 0.22f) else colors.accent.copy(alpha = 0.18f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLoadingMedia) {
                            CircularProgressIndicator(
                                color = if (msg.fromMe) Color.White else colors.accentText,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar áudio" else "Tocar áudio",
                                tint = if (msg.fromMe) Color.White else colors.accentText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(26.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        waveHeights.forEachIndexed { idx, h ->
                            val frac = (idx + 1).toFloat() / waveHeights.size.toFloat()
                            val active = frac <= progress
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                                    .then(
                                        if (isThis) {
                                            Modifier.clickable { onSeekAudio(msg, frac) }
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(h.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                active && msg.fromMe -> Color.White
                                                active -> colors.accentText
                                                msg.fromMe -> Color.White.copy(alpha = 0.4f)
                                                else -> colors.text3.copy(alpha = 0.45f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎤 $timeLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryTextColor
                        )
                        if (isThis) {
                            Surface(
                                shape = CircleShape,
                                color = if (msg.fromMe) Color.White.copy(alpha = 0.24f) else colors.accent.copy(alpha = 0.20f),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onCycleAudioSpeed() }
                            ) {
                                Text(
                                    text = speedLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (msg.fromMe) Color.White else colors.accentText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        MessageType.DOCUMENT -> {
            val fileName = msg.mediaFileName ?: "Documento"
            val ext = fileName.substringAfterLast('.', "ARQ").uppercase().take(4)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .combinedClickable(
                        enabled = !isLoadingMedia,
                        onClick = { onOpenDocument(msg) },
                        onDoubleClick = onDoubleTapLike,
                        onLongClick = onLongPressActions
                    ),
                color = if (msg.fromMe) Color.Black.copy(alpha = 0.18f) else colors.surface2
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (msg.fromMe) Color.White.copy(alpha = 0.18f) else colors.accent.copy(alpha = 0.16f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLoadingMedia) {
                                CircularProgressIndicator(
                                    color = if (msg.fromMe) Color.White else colors.accentText,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = ext,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (msg.fromMe) Color.White else colors.accentText
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.labelLarge,
                            color = primaryTextColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${NovaMediaHelper.formatFileSize(msg.mediaSizeBytes)} · Toque para abrir",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryTextColor
                        )
                    }
                    Icon(
                        Icons.Rounded.Download,
                        contentDescription = "Abrir documento",
                        tint = secondaryTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        MessageType.CONTACT -> {
            val name = msg.contactName ?: "Contato"
            val detail = when {
                !msg.contactHandle.isNullOrBlank() -> "@${msg.contactHandle.removePrefix("@")}"
                !msg.contactPhone.isNullOrBlank() -> msg.contactPhone
                else -> "Contato compartilhado"
            }
            val avatar = remember(name, msg.contactUid) {
                AuthValidator.avatarFor(name, msg.contactUid ?: name)
            }
            Surface(
                modifier = Modifier
                    .width(236.dp)
                    .combinedClickable(
                        onClick = { onContactAction(msg) },
                        onDoubleClick = onDoubleTapLike,
                        onLongClick = onLongPressActions
                    ),
                shape = RoundedCornerShape(14.dp),
                color = if (msg.fromMe) Color.Black.copy(alpha = 0.18f) else colors.surface2
            ) {
                Column {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AvatarBadge(avatar = avatar, size = 40.dp, cornerRadius = 12.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.labelLarge, color = primaryTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(detail, style = MaterialTheme.typography.labelSmall, color = secondaryTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    HorizontalDivider(color = if (msg.fromMe) Color.White.copy(alpha = 0.14f) else colors.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onContactAction(msg) }
                            .padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isNova = !msg.contactUid.isNullOrBlank()
                        Icon(
                            imageVector = if (isNova) Icons.Rounded.ChatBubbleOutline else if (!msg.contactPhone.isNullOrBlank()) Icons.Rounded.Call else Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (msg.fromMe) Color.White else colors.accentText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isNova) "Conversar no NovaChat" else if (!msg.contactPhone.isNullOrBlank()) "Ligar / Salvar" else "Ver contato",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (msg.fromMe) Color.White else colors.accentText
                        )
                    }
                }
            }
        }

        MessageType.POLL -> {
            PollMessageContent(
                msg = msg,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onVote = { optIdx -> onVotePoll(msg.id, optIdx, msg.pollAllowMultiple) }
            )
        }

        MessageType.TEXT -> {
            Text(
                text = msg.text,
                style = MaterialTheme.typography.bodyLarge,
                color = primaryTextColor
            )
        }
    }
}
