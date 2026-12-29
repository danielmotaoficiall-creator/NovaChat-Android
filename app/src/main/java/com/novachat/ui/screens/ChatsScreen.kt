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
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
    onOpenAddByHandle: () -> Unit,
    onOpenCreateGroup: () -> Unit,
    onCycleTheme: () -> Unit,
    onSelectFilter: (String) -> Unit
) {
    val colors = NovaTheme.colors
    val filters = listOf("Todas", "Diretas", "Grupos")
    val filteredChats = uiState.chats.filter { chat ->
        when (uiState.chatFilter) {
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

                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onOpenCreateGroup() },
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.GroupAdd, contentDescription = "Criar grupo", tint = colors.text2, modifier = Modifier.size(19.dp))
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

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 128.dp)
            ) {
                if (onlineContacts.isNotEmpty()) {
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
                                Text("Nenhuma conversa ainda", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                Text(
                                    text = "Conecte-se em tempo real buscando alguém pelo @usuario ou criando um grupo com contatos cadastrados.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.text3,
                                    textAlign = TextAlign.Center
                                )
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
                } else {
                    items(filteredChats, key = { it.id }) { chat ->
                        ChatRowItem(
                            chat = chat,
                            isMuted = uiState.mutedChatIds.contains(chat.id),
                            onClick = { onOpenChat(chat.id) }
                        )
                    }
                }
            }
        }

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

@Composable
private fun ChatRowItem(
    chat: ChatThread,
    isMuted: Boolean,
    onClick: () -> Unit
) {
    val colors = NovaTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface1)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AvatarBadge(
            avatar = chat.avatar,
            size = 50.dp,
            cornerRadius = 17.dp,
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
                    if (isMuted) {
                        Icon(Icons.Rounded.NotificationsOff, contentDescription = "Silenciado", tint = colors.text3, modifier = Modifier.size(14.dp))
                    }
                }
                Text(
                    text = chat.time,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.text3
                )
            }

            Spacer(Modifier.height(3.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (chat.lastFromMeRead) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = "Enviado", tint = colors.online, modifier = Modifier.size(15.dp))
                }
                Text(
                    text = chat.preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
