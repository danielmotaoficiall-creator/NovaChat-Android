package com.novachat.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MarkChatRead
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.ChatCategory
import com.novachat.model.ChatThread
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.components.NovaAnchoredMenu
import com.novachat.ui.components.NovaAnchoredMenuEntry
import com.novachat.ui.components.NovaBrandMark
import com.novachat.ui.theme.NovaTheme

@Composable
fun ChatsScreen(
    uiState: NovaUiState,
    onOpenChat: (String) -> Unit,
    onOpenStatus: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAddByHandle: () -> Unit,
    onOpenCreateGroup: () -> Unit,
    onOpenJoinGroup: () -> Unit,
    onOpenStarredMessages: () -> Unit,
    onCycleTheme: () -> Unit,
    onSelectFilter: (String) -> Unit,
    onToggleShowArchived: (Boolean) -> Unit,
    onTogglePinChat: (String) -> Unit,
    onToggleArchiveChat: (String) -> Unit,
    onSetMuteChat: (conversationId: String, muted: Boolean, summary: String) -> Unit,
    onMarkChatRead: (String) -> Unit
) {
    val colors = NovaTheme.colors
    var showGroupMenu by remember { mutableStateOf(false) }
    val filters = listOf("Todas", "Não lidas", "Diretas", "Grupos")
    val baseChats = uiState.chats.filter { it.isArchived == uiState.showArchivedChats }
    val filteredChats = baseChats.filter { chat ->
        when (uiState.chatFilter) {
            "Não lidas" -> chat.unreadCount > 0
            "Diretas" -> chat.category == ChatCategory.DIRECT
            "Grupos" -> chat.category == ChatCategory.GROUP
            else -> true
        }
    }
    val onlineContacts = uiState.contacts.filter { it.online }.take(8)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (uiState.showArchivedChats) {
                        com.novachat.ui.components.NovaFloatingCircleButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Voltar às conversas",
                            onClick = { onToggleShowArchived(false) },
                            size = 36.dp
                        )
                        Text("Arquivadas", style = MaterialTheme.typography.titleLarge, color = colors.text1)
                    } else {
                        NovaBrandMark(size = 30.dp)
                        Text("NovaChat", style = MaterialTheme.typography.titleLarge, color = colors.text1)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(CircleShape)
                            .clickable { onOpenStatus() },
                        color = colors.surface1,
                        border = BorderStroke(
                            1.dp,
                            if (uiState.unseenStoriesCount > 0) colors.accent else colors.border
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                            Text("Status", style = MaterialTheme.typography.labelMedium, color = colors.text1)
                            if (uiState.unseenStoriesCount > 0) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
                            }
                        }
                    }

                    Box {
                        com.novachat.ui.components.NovaFloatingCircleButton(
                            icon = Icons.Rounded.GroupAdd,
                            contentDescription = "Grupos e favoritas",
                            onClick = { showGroupMenu = true },
                            size = 38.dp,
                            tint = colors.text2
                        )
                        NovaAnchoredMenu(
                            expanded = showGroupMenu,
                            onDismiss = { showGroupMenu = false },
                            entries = listOf(
                                NovaAnchoredMenuEntry(
                                    label = "Criar novo grupo",
                                    icon = Icons.Rounded.GroupAdd,
                                    onClick = onOpenCreateGroup
                                ),
                                NovaAnchoredMenuEntry(
                                    label = "Entrar com link do grupo",
                                    icon = Icons.Outlined.PushPin,
                                    onClick = onOpenJoinGroup
                                ),
                                NovaAnchoredMenuEntry(
                                    label = if (uiState.starredMessages.isEmpty()) {
                                        "Mensagens favoritas"
                                    } else {
                                        "Mensagens favoritas (${uiState.starredMessages.size})"
                                    },
                                    icon = Icons.Rounded.Star,
                                    accentColor = Color(0xFFF59E0B),
                                    onClick = onOpenStarredMessages
                                )
                            )
                        )
                    }

                    com.novachat.ui.components.NovaFloatingCircleButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = "Busca Global",
                        onClick = onOpenSearch,
                        size = 38.dp,
                        tint = colors.text2
                    )

                    com.novachat.ui.components.NovaFloatingCircleButton(
                        icon = if (colors.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "Alternar tema",
                        onClick = onCycleTheme,
                        size = 38.dp,
                        tint = colors.text2
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 128.dp)
            ) {
                if (!uiState.showArchivedChats && onlineContacts.isNotEmpty()) {
                    item(key = "online_rail") {
                        Column(modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("ONLINE AGORA", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp)
                                Text("${onlineContacts.size} ativos", style = MaterialTheme.typography.labelSmall, color = colors.online)
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(onlineContacts, key = { "on_${it.id}" }) { ct ->
                                    Column(
                                        modifier = Modifier.width(58.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .border(2.dp, colors.online, CircleShape)
                                                .padding(3.dp)
                                        ) {
                                            AvatarBadge(avatar = ct.avatar, size = 48.dp, cornerRadius = 24.dp)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(ct.name.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                if (!uiState.showArchivedChats) {
                    item(key = "filter_chips") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filters) { filter ->
                                val selected = uiState.chatFilter == filter
                                val label = if (filter == "Não lidas" && uiState.totalUnreadCount > 0) {
                                    "Não lidas (${uiState.totalUnreadCount})"
                                } else {
                                    filter
                                }
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onSelectFilter(filter) },
                                    color = if (selected) colors.accent else colors.surface1,
                                    border = if (selected) null else BorderStroke(1.dp, colors.border)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) Color.White else colors.text2,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    if (uiState.archivedChatsCount > 0) {
                        item(key = "archived_banner") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onToggleShowArchived(true) },
                                color = colors.surface1,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Archive,
                                            contentDescription = null,
                                            tint = colors.accentText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Arquivadas",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.text1
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surface2
                                    ) {
                                        Text(
                                            text = "${uiState.archivedChatsCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.accentText,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredChats.isEmpty()) {
                    item(key = "empty_chats") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = colors.surface1,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val emptyTitle = when {
                                    uiState.showArchivedChats -> "Nenhuma conversa arquivada"
                                    uiState.chatFilter == "Não lidas" -> "Tudo em dia!"
                                    else -> "Nenhuma conversa ainda"
                                }
                                val emptyDesc = when {
                                    uiState.showArchivedChats -> "Segure em uma conversa para arquivá-la e manter sua caixa limpa."
                                    uiState.chatFilter == "Não lidas" -> "Você não tem mensagens pendentes de leitura."
                                    else -> "Conecte-se em tempo real buscando alguém pelo @usuario ou criando um grupo com contatos cadastrados."
                                }
                                Text(emptyTitle, style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                Text(
                                    text = emptyDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.text3,
                                    textAlign = TextAlign.Center
                                )
                                if (!uiState.showArchivedChats && uiState.chatFilter == "Todas") {
                                    Spacer(Modifier.height(4.dp))
                                    Button(
                                        onClick = onOpenAddByHandle,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Iniciar conversa por @usuario", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenCreateGroup,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, colors.borderStrong),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Criar novo grupo", color = colors.text1)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredChats, key = { it.id }) { chat ->
                        ChatRowItem(
                            chat = chat,
                            isMuted = uiState.mutedChatIds.contains(chat.id),
                            onClick = { onOpenChat(chat.id) },
                            onTogglePin = { onTogglePinChat(chat.id) },
                            onToggleArchive = { onToggleArchiveChat(chat.id) },
                            onToggleMute = { muted ->
                                onSetMuteChat(
                                    chat.id,
                                    muted,
                                    if (muted) "Conversa silenciada" else "Notificações reativadas"
                                )
                            },
                            onMarkRead = { onMarkChatRead(chat.id) }
                        )
                    }
                }
            }
        }

        if (!uiState.showArchivedChats) {
            FloatingActionButton(
                onClick = onOpenAddByHandle,
                containerColor = colors.accent,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 18.dp, bottom = 92.dp)
                    .size(54.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Nova conversa por @usuario")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRowItem(
    chat: ChatThread,
    isMuted: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onMarkRead: () -> Unit
) {
    val colors = NovaTheme.colors
    var showRowMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 3.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface1)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showRowMenu = true }
                )
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarBadge(
                avatar = chat.avatar,
                size = 50.dp,
                cornerRadius = 25.dp,
                presence = if (chat.category == ChatCategory.GROUP) null else chat.presence,
                onlineDotBorderColor = colors.surface1
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = chat.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text1,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (chat.isPinned) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Conversa fixada",
                                tint = colors.accentText,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        if (isMuted) {
                            Icon(
                                Icons.Rounded.NotificationsOff,
                                contentDescription = "Silenciado",
                                tint = colors.text3,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = chat.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (chat.unreadCount > 0) colors.accentText else colors.text3,
                        fontWeight = if (chat.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                Spacer(Modifier.height(3.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (chat.typing && !chat.typingLabel.isNullOrBlank()) {
                            Text(
                                text = chat.typingLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Medium,
                                color = colors.online,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (!chat.draftText.isNullOrBlank()) {
                            Text(
                                text = "Rascunho: ",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.coral
                            )
                            Text(
                                text = chat.draftText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            if (chat.lastFromMe) {
                                Icon(
                                    imageVector = if (chat.lastFromMeRead) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                    contentDescription = if (chat.lastFromMeRead) "Lida" else "Enviada",
                                    tint = if (chat.lastFromMeRead) colors.online else colors.text3,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = chat.preview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (chat.unreadCount > 0) colors.text1 else colors.text2,
                                fontWeight = if (chat.unreadCount > 0) FontWeight.Medium else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (chat.unreadCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.accent
                        ) {
                            Text(
                                text = "${chat.unreadCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        NovaAnchoredMenu(
            expanded = showRowMenu,
            onDismiss = { showRowMenu = false },
            entries = buildList {
                if (!chat.isArchived) {
                    add(
                        NovaAnchoredMenuEntry(
                            label = if (chat.isPinned) "Desfixar conversa" else "Fixar no topo",
                            icon = Icons.Outlined.PushPin,
                            onClick = onTogglePin
                        )
                    )
                }
                add(
                    NovaAnchoredMenuEntry(
                        label = if (chat.isArchived) "Desarquivar conversa" else "Arquivar conversa",
                        icon = if (chat.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                        onClick = onToggleArchive
                    )
                )
                add(
                    NovaAnchoredMenuEntry(
                        label = if (isMuted) "Reativar som" else "Silenciar conversa",
                        icon = if (isMuted) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                        onClick = { onToggleMute(!isMuted) }
                    )
                )
                if (chat.unreadCount > 0) {
                    add(
                        NovaAnchoredMenuEntry(
                            label = "Marcar como lida",
                            icon = Icons.Outlined.MarkChatRead,
                            onClick = onMarkRead
                        )
                    )
                }
            }
        )
    }
}
