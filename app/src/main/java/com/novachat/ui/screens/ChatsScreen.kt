package com.novachat.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.ChatCategory
import com.novachat.model.ChatThread
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.components.NovaBrandMark
import com.novachat.ui.theme.NovaTheme

@Composable
fun ChatsScreen(
    uiState: NovaUiState,
    onOpenChat: (String) -> Unit,
    onOpenStatus: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenContacts: () -> Unit,
    onCycleTheme: () -> Unit,
    onSelectFilter: (String) -> Unit
) {
    val colors = NovaTheme.colors
    val filters = listOf("Todas", "Não lidas", "Grupos", "Canais")
    val pinned = uiState.chats.filter { uiState.pinnedChatIds.contains(it.id) }
    val filteredChats = uiState.chats.filter { chat ->
        when (uiState.chatFilter) {
            "Não lidas" -> chat.unreadCount > 0
            "Grupos" -> chat.category == ChatCategory.GROUP
            "Canais" -> chat.category == ChatCategory.CHANNEL
            else -> true
        }
    }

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
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NovaBrandMark(size = 30.dp)
                    Text("NovaChat", style = MaterialTheme.typography.titleLarge, color = colors.text1)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            modifier = Modifier.padding(horizontal = 12.dp),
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

                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onOpenSearch() },
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Search, contentDescription = "Busca Global", tint = colors.text2, modifier = Modifier.size(20.dp))
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onCycleTheme() },
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (colors.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = "Alternar tema",
                                tint = colors.text2,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Main scrollable body with generous bottom clearance for FAB + Floating Pill Nav
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 128.dp)
            ) {
                // Pinned Rail
                item(key = "pinned_rail") {
                    Column(modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("FIXADOS", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp)
                            Text("${pinned.size} ativos", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(pinned, key = { "pin_${it.id}" }) { chat ->
                                Column(
                                    modifier = Modifier
                                        .width(58.dp)
                                        .clickable { onOpenChat(chat.id) },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .border(
                                                width = 2.dp,
                                                color = if (chat.online) colors.online else colors.borderStrong,
                                                shape = CircleShape
                                            )
                                            .padding(3.dp)
                                    ) {
                                        AvatarBadge(avatar = chat.avatar, size = 48.dp, cornerRadius = 24.dp)
                                        if (chat.unreadCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(chat.unreadCount.toString(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = chat.name.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.text2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Filter Chips
                item(key = "filter_chips") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filters) { filter ->
                            val selected = uiState.chatFilter == filter
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onSelectFilter(filter) },
                                color = if (selected) colors.accent else colors.surface1,
                                border = if (selected) null else BorderStroke(1.dp, colors.border)
                            ) {
                                Text(
                                    text = filter,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else colors.text2,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                if (filteredChats.isEmpty()) {
                    item(key = "empty_chats") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Nenhuma conversa neste filtro", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                            Spacer(Modifier.height(4.dp))
                            Text("Toque em \"Todas\" para ver seu histórico completo.", style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                        }
                    }
                } else {
                    items(filteredChats, key = { it.id }) { chat ->
                        ChatRowItem(
                            chat = chat,
                            isMuted = uiState.mutedChatIds.contains(chat.id),
                            isPinned = uiState.pinnedChatIds.contains(chat.id),
                            onClick = { onOpenChat(chat.id) }
                        )
                    }
                }
            }
        }

        // Contextual Compose FAB anchored safely ABOVE FloatingPillBottomBar (zero collision)
        FloatingActionButton(
            onClick = onOpenContacts,
            containerColor = colors.accent,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 92.dp)
                .size(54.dp)
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = "Nova conversa")
        }
    }
}

@Composable
private fun ChatRowItem(
    chat: ChatThread,
    isMuted: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit
) {
    val colors = NovaTheme.colors
    val rowBg = if (chat.unreadCount > 0) colors.surface1 else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(rowBg)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AvatarBadge(
            avatar = chat.avatar,
            size = 50.dp,
            cornerRadius = 17.dp,
            showOnlineDot = chat.online,
            onlineDotBorderColor = if (chat.unreadCount > 0) colors.surface1 else colors.canvas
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
                        fontWeight = if (chat.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                        color = colors.text1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isMuted) {
                        Icon(Icons.Rounded.NotificationsOff, contentDescription = "Silenciado", tint = colors.text3, modifier = Modifier.size(14.dp))
                    }
                }
                Text(
                    text = chat.time,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (chat.unreadCount > 0) colors.accentText else colors.text3,
                    fontWeight = if (chat.unreadCount > 0) FontWeight.SemiBold else FontWeight.Medium
                )
            }

            Spacer(Modifier.height(3.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!chat.typing && chat.lastFromMeRead) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = "Lido", tint = colors.online, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        text = if (chat.typing) "digitando..." else chat.preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = when {
                            chat.typing -> colors.accentText
                            chat.unreadCount > 0 -> colors.text2
                            else -> colors.text3
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                when {
                    chat.unreadCount > 0 -> {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isMuted) colors.surface3 else colors.accent)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chat.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isMuted) colors.text2 else Color.White
                            )
                        }
                    }
                    isPinned -> {
                        Icon(Icons.Rounded.PushPin, contentDescription = "Fixado", tint = colors.text3.copy(alpha = 0.7f), modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}
