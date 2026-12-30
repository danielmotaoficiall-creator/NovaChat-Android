package com.novachat.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.CallMediaType
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.components.NovaAnchoredMenu
import com.novachat.ui.components.NovaAnchoredMenuEntry
import com.novachat.ui.components.NovaInfoRowCard
import com.novachat.ui.components.NovaTactileActionTile
import com.novachat.ui.components.buildMuteMenuEntries
import com.novachat.ui.components.presenceDotColor
import com.novachat.ui.theme.NovaTheme

@Composable
fun ContactDetailScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onOpenMessage: () -> Unit,
    onSetMuteOption: (conversationId: String, muted: Boolean, summary: String) -> Unit,
    onStartCall: (CallMediaType) -> Unit,
    onOpenMedia: () -> Unit,
    onSearchInChat: (String) -> Unit,
    onCopyHandle: (String) -> Unit,
    onOpenAvatarLightbox: (title: String, subtitle: String, bytes: ByteArray) -> Unit,
    onToggleBlockUser: (targetUid: String, displayName: String) -> Unit
) {
    val colors = NovaTheme.colors
    val chat = uiState.activeChat

    if (chat == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Text("Contato não encontrado.", style = MaterialTheme.typography.titleMedium, color = colors.text1)
        }
        return
    }

    val conv = uiState.conversations.firstOrNull { it.id == chat.id }
    val otherUid = conv?.participantIds?.firstOrNull { it != uiState.userUid }.orEmpty()
    val otherUser = uiState.allUsers.firstOrNull { it.uid == otherUid }
    val handle = otherUser?.handle
        ?: conv?.participantHandles?.get(otherUid)
        ?: ""
    val bio = otherUser?.bio?.takeIf { it.isNotBlank() } ?: "Conversa privada no NovaChat"
    val isMuted = uiState.mutedChatIds.contains(chat.id)
    val isBlocked = otherUid.isNotBlank() && otherUid in uiState.blockedUserIds
    val mediaCount = uiState.photos.size + uiState.videos.size + uiState.docs.size

    var showMuteMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }

    if (showBlockConfirm && otherUid.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { showBlockConfirm = false },
            containerColor = colors.surface1,
            titleContentColor = colors.text1,
            textContentColor = colors.text2,
            title = {
                Text(if (isBlocked) "Desbloquear ${chat.name}?" else "Bloquear ${chat.name}?")
            },
            text = {
                Text(
                    if (isBlocked) {
                        "Você voltará a enviar e receber mensagens, notificações e chamadas de ${chat.name}."
                    } else {
                        "${chat.name} não poderá enviar notificações nem ligar para você, e o envio de mensagens ficará pausado até desbloquear."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBlockConfirm = false
                        onToggleBlockUser(otherUid, chat.name)
                    }
                ) {
                    Text(
                        text = if (isBlocked) "Desbloquear" else "Bloquear",
                        color = if (isBlocked) colors.accentText else colors.coral,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockConfirm = false }) {
                    Text("Cancelar", color = colors.text2)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .navigationBarsPadding()
    ) {
        // Telegram-style surface1 top header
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
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Voltar",
                            tint = colors.text1,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "Perfil",
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.text1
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
                            contentDescription = "Mais opções",
                            tint = colors.text1,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    NovaAnchoredMenu(
                        expanded = showOverflowMenu,
                        onDismiss = { showOverflowMenu = false },
                        entries = buildList {
                            if (handle.isNotBlank()) {
                                add(
                                    NovaAnchoredMenuEntry(
                                        label = "Copiar @$handle",
                                        icon = Icons.Outlined.ContentCopy,
                                        onClick = { onCopyHandle("@$handle") }
                                    )
                                )
                            }
                            add(
                                NovaAnchoredMenuEntry(
                                    label = "Buscar na conversa",
                                    icon = Icons.Outlined.Search,
                                    onClick = { onSearchInChat(chat.name) }
                                )
                            )
                            add(
                                NovaAnchoredMenuEntry(
                                    label = "Mídia e arquivos",
                                    icon = Icons.Outlined.PhotoLibrary,
                                    onClick = onOpenMedia
                                )
                            )
                            if (otherUid.isNotBlank()) {
                                add(
                                    NovaAnchoredMenuEntry(
                                        label = if (isBlocked) "Desbloquear contato" else "Bloquear contato",
                                        icon = if (isBlocked) Icons.Outlined.CheckCircle else Icons.Outlined.Block,
                                        destructive = !isBlocked,
                                        onClick = { showBlockConfirm = true }
                                    )
                                )
                            }
                        }
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Centered circular hero identity
            item(key = "contact_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val photoBytes = chat.avatar.photoBytes
                    AvatarBadge(
                        avatar = chat.avatar,
                        size = 100.dp,
                        cornerRadius = 50.dp,
                        presence = if (isBlocked) null else chat.presence,
                        onlineDotBorderColor = colors.canvas,
                        modifier = Modifier
                            .clip(CircleShape)
                            .then(
                                if (photoBytes != null && photoBytes.isNotEmpty()) {
                                    Modifier.clickable {
                                        onOpenAvatarLightbox(chat.name, chat.presence.label, photoBytes)
                                    }
                                } else Modifier
                            )
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = chat.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.text1,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    val statusSubtitle = when {
                        isBlocked -> "Contato bloqueado"
                        isMuted -> "${chat.presence.label} · Silenciado"
                        else -> chat.presence.label
                    }
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = when {
                            isBlocked -> colors.coral
                            chat.online -> presenceDotColor(chat.presence)
                            else -> colors.text3
                        }
                    )
                }
            }

            // 4 Equal-Width Tactile Action Tiles (Mensagem / Silenciar+Popover / Ligar / Vídeo)
            item(key = "contact_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NovaTactileActionTile(
                        icon = Icons.Rounded.ChatBubble,
                        label = "Mensagem",
                        onClick = onOpenMessage,
                        modifier = Modifier.weight(1f)
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        NovaTactileActionTile(
                            icon = if (isMuted) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                            label = if (isMuted) "Silenciado" else "Silenciar",
                            highlighted = isMuted,
                            onClick = { showMuteMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        NovaAnchoredMenu(
                            expanded = showMuteMenu,
                            onDismiss = { showMuteMenu = false },
                            entries = buildMuteMenuEntries(isMuted) { muted, summary ->
                                onSetMuteOption(chat.id, muted, summary)
                            }
                        )
                    }

                    NovaTactileActionTile(
                        icon = Icons.Rounded.Call,
                        label = "Ligar",
                        onClick = { onStartCall(CallMediaType.VOICE) },
                        modifier = Modifier.weight(1f)
                    )

                    NovaTactileActionTile(
                        icon = Icons.Rounded.Videocam,
                        label = "Vídeo",
                        onClick = { onStartCall(CallMediaType.VIDEO) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Clean borderless info card (@usuario + bio)
            item(key = "contact_info_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface1,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        if (handle.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCopyHandle("@$handle") }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "@$handle",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontFamily = FontFamily.Monospace,
                                    color = colors.text1
                                )
                                Text(
                                    text = "Nome de usuário · Toque para copiar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.text3
                                )
                            }
                            HorizontalDivider(
                                color = colors.border,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = bio,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text1
                            )
                            Text(
                                text = "Recado",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.text3
                            )
                        }
                    }
                }
            }

            // Media & Shared Files quick card
            item(key = "contact_media_card") {
                NovaInfoRowCard(
                    primaryText = "Mídia, vídeos e documentos",
                    secondaryLabel = if (mediaCount > 0) "$mediaCount itens nesta conversa" else "Ver arquivos compartilhados",
                    trailing = {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.text3,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = onOpenMedia
                )
            }

            // Block / Unblock safety action card
            if (otherUid.isNotBlank()) {
                item(key = "contact_block_card") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface1,
                        border = BorderStroke(
                            1.dp,
                            if (isBlocked) colors.accent.copy(alpha = 0.45f) else colors.coral.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showBlockConfirm = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isBlocked) Icons.Rounded.CheckCircleOutline else Icons.Rounded.Block,
                                contentDescription = null,
                                tint = if (isBlocked) colors.accentText else colors.coral,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBlocked) "Desbloquear ${chat.name}" else "Bloquear ${chat.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isBlocked) colors.accentText else colors.coral
                                )
                                Text(
                                    text = if (isBlocked) {
                                        "Voltar a trocar mensagens e chamadas"
                                    } else {
                                        "Impede novas notificações, chamadas e envio"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.text3
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
