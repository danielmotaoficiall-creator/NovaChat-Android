package com.novachat.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MarkChatRead
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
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
import com.novachat.ui.theme.NovaMotion
import com.novachat.ui.theme.NovaTheme

@Composable
fun ChatsScreen(
    uiState: NovaUiState,
    onOpenDrawer: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenStatus: () -> Unit,
    onOpenStory: (Int) -> Unit,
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
    val reduced = NovaTheme.reducedMotion
    var showOverflowMenu by remember { mutableStateOf(false) }

    val filters = listOf("Todas", "Não lidas", "Diretas", "Grupos")
    val baseChats = uiState.chats.filter { it.isArchived == uiState.showArchivedChats }
    val archivedPreviewNames = uiState.chats
        .filter { it.isArchived }
        .take(3)
        .joinToString(", ") { it.name.substringBefore(" ") }
        .ifBlank { "Toque para ver conversas arquivadas" }

    val filteredChats = baseChats.filter { chat ->
        when (uiState.chatFilter) {
            "Não lidas" -> chat.unreadCount > 0
            "Diretas" -> chat.category == ChatCategory.DIRECT
            "Grupos" -> chat.category == ChatCategory.GROUP
            else -> true
        }
    }

    // Group active stories by author for Telegram-style Stories Rail
    val peerStoryGroups = uiState.stories
        .filter { !it.isMine }
        .groupBy { it.authorUid.ifBlank { it.id } }
        .values
        .map { items ->
            val firstUnseen = items.firstOrNull { !it.seen } ?: items.first()
            Triple(
                items.last(),
                uiState.stories.indexOf(firstUnseen).coerceAtLeast(0),
                items.any { !it.seen }
            )
        }
    val myStoriesCount = uiState.stories.count { it.isMine }
    val storyAuthorUids = peerStoryGroups.map { it.first.authorUid }.toSet()
    val onlineContacts = uiState.contacts
        .filter { it.online && it.id !in storyAuthorUids }
        .take(8)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
        ) {
            // Telegram-style Top Header Bar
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
                                .clickable {
                                    if (uiState.showArchivedChats) onToggleShowArchived(false) else onOpenDrawer()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (uiState.showArchivedChats) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Menu,
                                contentDescription = if (uiState.showArchivedChats) "Voltar às conversas" else "Abrir menu",
                                tint = colors.text1,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Text(
                            text = if (uiState.showArchivedChats) "Arquivadas" else "NovaChat",
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text1
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable { onOpenSearch() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Buscar",
                                tint = colors.text1,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        if (!uiState.showArchivedChats) {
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
                                    entries = listOf(
                                        NovaAnchoredMenuEntry(
                                            label = "Novo grupo",
                                            icon = Icons.Rounded.GroupAdd,
                                            onClick = onOpenCreateGroup
                                        ),
                                        NovaAnchoredMenuEntry(
                                            label = "Entrar com link do grupo",
                                            icon = Icons.Outlined.Link,
                                            onClick = onOpenJoinGroup
                                        ),
                                        NovaAnchoredMenuEntry(
                                            label = if (uiState.starredMessages.isEmpty()) {
                                                "Mensagens salvas"
                                            } else {
                                                "Mensagens salvas (${uiState.starredMessages.size})"
                                            },
                                            icon = Icons.Outlined.BookmarkBorder,
                                            accentColor = colors.amber,
                                            onClick = onOpenStarredMessages
                                        ),
                                        NovaAnchoredMenuEntry(
                                            label = if (colors.isDark) "Alternar tema" else "Modo escuro",
                                            icon = if (colors.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                            onClick = onCycleTheme
                                        )
                                    )
                                )
                            }
                        }
                    }
                }

                // Telegram-style Stories Rail directly under header
                if (!uiState.showArchivedChats) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Own Status Circle
                        item(key = "my_story_bubble") {
                            Column(
                                modifier = Modifier
                                    .width(62.dp)
                                    .clickable { onOpenStatus() },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(modifier = Modifier.size(56.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .border(
                                                width = if (myStoriesCount > 0) 2.dp else 1.2.dp,
                                                brush = if (myStoriesCount > 0) {
                                                    Brush.linearGradient(listOf(colors.accent, colors.online))
                                                } else {
                                                    Brush.linearGradient(listOf(colors.borderStrong, colors.borderStrong))
                                                },
                                                shape = CircleShape
                                            )
                                            .padding(3.dp)
                                    ) {
                                        AvatarBadge(
                                            avatar = uiState.userAvatar,
                                            size = 50.dp,
                                            cornerRadius = 25.dp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent)
                                            .border(2.dp, colors.surface1, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Novo Status",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (myStoriesCount > 0) "Meu Status" else "Status",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.sp,
                                    color = colors.text2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Peer Stories with Telegram ring
                        items(peerStoryGroups, key = { "st_${it.first.authorUid}" }) { (story, openIdx, hasUnseen) ->
                            Column(
                                modifier = Modifier
                                    .width(62.dp)
                                    .clickable { onOpenStory(openIdx) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .border(
                                            width = if (hasUnseen) 2.2.dp else 1.2.dp,
                                            brush = if (hasUnseen) {
                                                Brush.linearGradient(listOf(colors.accent, colors.online))
                                            } else {
                                                Brush.linearGradient(listOf(colors.borderStrong, colors.borderStrong))
                                            },
                                            shape = CircleShape
                                        )
                                        .padding(3.dp)
                                ) {
                                    AvatarBadge(
                                        avatar = story.avatar,
                                        size = 50.dp,
                                        cornerRadius = 25.dp
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = story.authorName.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.sp,
                                    fontWeight = if (hasUnseen) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (hasUnseen) colors.text1 else colors.text3,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Online contacts without active stories
                        items(onlineContacts, key = { "on_${it.id}" }) { ct ->
                            val directChat = uiState.chats.firstOrNull {
                                it.category == ChatCategory.DIRECT && it.name.equals(ct.name, ignoreCase = true)
                            }
                            Column(
                                modifier = Modifier
                                    .width(62.dp)
                                    .clickable {
                                        if (directChat != null) onOpenChat(directChat.id) else onOpenAddByHandle()
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AvatarBadge(
                                    avatar = ct.avatar,
                                    size = 54.dp,
                                    cornerRadius = 27.dp,
                                    presence = ct.presence,
                                    onlineDotBorderColor = colors.surface1
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = ct.name.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.sp,
                                    color = colors.text2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Telegram Folder Tabs with bottom accent indicator bar
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filters, key = { "folder_$it" }) { filter ->
                            val selected = uiState.chatFilter == filter
                            val textColor by animateColorAsState(
                                targetValue = if (selected) colors.accentText else colors.text3,
                                animationSpec = NovaMotion.fastTween(reduced),
                                label = "folderTabColor"
                            )
                            val count = when (filter) {
                                "Não lidas" -> uiState.totalUnreadCount
                                "Grupos" -> baseChats.count { it.category == ChatCategory.GROUP && it.unreadCount > 0 }
                                else -> 0
                            }
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                    .clickable { onSelectFilter(filter) }
                                    .padding(horizontal = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = filter,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = textColor
                                    )
                                    if (count > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) colors.accent else colors.surface3
                                        ) {
                                            Text(
                                                text = if (count > 99) "99+" else "$count",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) Color.White else colors.text2,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(if (selected) 36.dp else 0.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(if (selected) colors.accent else Color.Transparent)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = colors.border)
            }

            // Edge-to-Edge Telegram Chat List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp)
            ) {
                if (!uiState.showArchivedChats && uiState.archivedChatsCount > 0) {
                    item(key = "archived_row") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleShowArchived(true) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(colors.surface2),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Archive,
                                        contentDescription = null,
                                        tint = colors.text2,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Conversas arquivadas",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.text1
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = archivedPreviewNames,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.text3,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surface3
                                ) {
                                    Text(
                                        text = "${uiState.archivedChatsCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.text2,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 78.dp),
                                thickness = 0.5.dp,
                                color = colors.border
                            )
                        }
                    }
                }

                if (filteredChats.isEmpty()) {
                    item(key = "empty_chats") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                            shape = RoundedCornerShape(20.dp),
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
                                    uiState.showArchivedChats -> "Segure em uma conversa para arquivá-la e manter sua lista organizada."
                                    uiState.chatFilter == "Não lidas" -> "Você não tem mensagens pendentes de leitura."
                                    else -> "Toque no lápis abaixo para iniciar uma conversa pelo @usuario ou crie um novo grupo."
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
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Iniciar conversa por @usuario", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenCreateGroup,
                                        shape = RoundedCornerShape(12.dp),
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
                        TelegramChatRowItem(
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

        // Classic Circular Telegram Compose FAB (Pencil)
        if (!uiState.showArchivedChats) {
            FloatingActionButton(
                onClick = onOpenAddByHandle,
                containerColor = colors.accent,
                contentColor = Color.White,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 74.dp)
                    .size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Nova conversa por @usuario",
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TelegramChatRowItem(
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
    val rowBg = if (chat.isPinned) colors.surface1.copy(alpha = 0.52f) else Color.Transparent

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = { showRowMenu = true }
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarBadge(
                    avatar = chat.avatar,
                    size = 54.dp,
                    cornerRadius = 27.dp,
                    presence = if (chat.category == ChatCategory.GROUP) null else chat.presence,
                    onlineDotBorderColor = if (chat.isPinned) colors.surface1 else colors.canvas
                )

                Column(modifier = Modifier.weight(1f)) {
                    // Top Row: Name + Mute icon (left) | Read Checkmarks + Time (right — Telegram signature)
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
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.text1,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isMuted) {
                                Icon(
                                    Icons.Rounded.NotificationsOff,
                                    contentDescription = "Silenciado",
                                    tint = colors.text3,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (chat.lastFromMe && chat.draftText.isNullOrBlank() && !chat.typing) {
                                Icon(
                                    imageVector = if (chat.lastFromMeRead) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                    contentDescription = if (chat.lastFromMeRead) "Lida" else "Enviada",
                                    tint = if (chat.lastFromMeRead) colors.online else colors.accentText,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = chat.time,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 12.sp,
                                color = if (chat.unreadCount > 0 && !isMuted) colors.accentText else colors.text3,
                                fontWeight = if (chat.unreadCount > 0) FontWeight.Medium else FontWeight.Normal
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Bottom Row: Preview/Draft/Typing (left) | Unread Badge or Pin (right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (chat.typing && !chat.typingLabel.isNullOrBlank()) {
                                Text(
                                    text = chat.typingLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.accentText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (!chat.draftText.isNullOrBlank()) {
                                Text(
                                    text = "Rascunho: ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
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
                                color = if (isMuted) colors.surface3 else colors.accent
                            ) {
                                Text(
                                    text = if (chat.unreadCount > 99) "99+" else "${chat.unreadCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.5.sp,
                                    color = if (isMuted) colors.text2 else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        } else if (chat.isPinned) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Conversa fixada",
                                tint = colors.text3,
                                modifier = Modifier
                                    .size(16.dp)
                                    .rotate(45f)
                            )
                        }
                    }
                }
            }

            // Telegram Signature Inset Hairline Divider (starts right after the avatar)
            HorizontalDivider(
                modifier = Modifier.padding(start = 78.dp),
                thickness = 0.5.dp,
                color = colors.border
            )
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
