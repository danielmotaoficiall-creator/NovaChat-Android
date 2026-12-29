package com.novachat.ui.screens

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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novachat.model.CallMediaType
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.components.NovaAnchoredMenu
import com.novachat.ui.components.NovaAnchoredMenuEntry
import com.novachat.ui.components.NovaFloatingCircleButton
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
    onOpenAvatarLightbox: (title: String, subtitle: String, bytes: ByteArray) -> Unit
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
    val mediaCount = uiState.photos.size + uiState.videos.size + uiState.docs.size

    var showMuteMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Floating circular top chrome (no heavy opaque top bar or divider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NovaFloatingCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Voltar",
                onClick = onBack
            )

            Box {
                NovaFloatingCircleButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "Mais opções",
                    onClick = { showOverflowMenu = true }
                )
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
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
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
                        presence = chat.presence,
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
                    Text(
                        text = if (isMuted) "${chat.presence.label} · Silenciado" else chat.presence.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (chat.online) presenceDotColor(chat.presence) else colors.text3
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
        }
    }
}
