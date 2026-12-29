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
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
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
import com.novachat.ui.components.NovaFloatingCircleButton
import com.novachat.ui.components.NovaTactileActionTile
import com.novachat.ui.components.buildMuteMenuEntries
import com.novachat.ui.theme.NovaTheme

@Composable
fun GroupDetailScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onSetMuteOption: (groupId: String, muted: Boolean, summary: String) -> Unit,
    onSearchInGroup: (String) -> Unit,
    onCallGroup: (CallMediaType) -> Unit,
    onOpenMedia: () -> Unit,
    onCopyInvite: (String) -> Unit,
    onOpenMemberChat: (String) -> Unit
) {
    val colors = NovaTheme.colors
    val group = uiState.activeGroup

    if (group == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Grupo não encontrado.", style = MaterialTheme.typography.titleMedium, color = colors.text1)
        }
        return
    }

    val isMuted = uiState.mutedChatIds.contains(group.id)
    var showMuteMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Floating circular top chrome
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
                    contentDescription = "Mais opções do grupo",
                    onClick = { showOverflowMenu = true }
                )
                NovaAnchoredMenu(
                    expanded = showOverflowMenu,
                    onDismiss = { showOverflowMenu = false },
                    entries = listOf(
                        NovaAnchoredMenuEntry(
                            label = "Copiar identificador",
                            icon = Icons.Outlined.ContentCopy,
                            onClick = { onCopyInvite(group.inviteLink) }
                        ),
                        NovaAnchoredMenuEntry(
                            label = "Buscar no grupo",
                            icon = Icons.Outlined.Search,
                            onClick = { onSearchInGroup(group.name) }
                        ),
                        NovaAnchoredMenuEntry(
                            label = "Mídia compartilhada",
                            icon = Icons.Outlined.PhotoLibrary,
                            onClick = onOpenMedia
                        )
                    )
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "group_hero") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AvatarBadge(avatar = group.avatar, size = 98.dp, cornerRadius = 49.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.text1,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isMuted) "${group.members.size} membros · Silenciado" else "${group.members.size} membros · Grupo privado",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text3
                    )
                }
            }

            item(key = "quick_actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NovaTactileActionTile(
                        icon = Icons.Rounded.Search,
                        label = "Buscar",
                        onClick = { onSearchInGroup(group.name) },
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
                                onSetMuteOption(group.id, muted, summary)
                            }
                        )
                    }
                    NovaTactileActionTile(
                        icon = Icons.Rounded.Call,
                        label = "Ligar",
                        onClick = { onCallGroup(CallMediaType.VOICE) },
                        modifier = Modifier.weight(1f)
                    )
                    NovaTactileActionTile(
                        icon = Icons.Rounded.PhotoLibrary,
                        label = "Mídia",
                        onClick = onOpenMedia,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "desc_invite") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface1
                ) {
                    Column {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(group.description, style = MaterialTheme.typography.bodyLarge, color = colors.text1)
                            Text("Descrição", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                        }
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopyInvite(group.inviteLink) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = group.inviteLink,
                                style = MaterialTheme.typography.bodyLarge,
                                fontFamily = FontFamily.Monospace,
                                color = colors.accentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Identificador do grupo · Toque para copiar",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.text3
                            )
                        }
                    }
                }
            }

            item(key = "members_card") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MEMBROS (${group.members.size})",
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
                            group.members.forEachIndexed { idx, mb ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = mb.id != uiState.userUid) { onOpenMemberChat(mb.id) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        AvatarBadge(
                                            avatar = mb.avatar,
                                            size = 40.dp,
                                            cornerRadius = 20.dp,
                                            showOnlineDot = mb.online,
                                            onlineDotBorderColor = colors.surface1
                                        )
                                        Text(mb.name, style = MaterialTheme.typography.titleMedium, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (mb.isAdmin) {
                                        Surface(shape = CircleShape, color = colors.accentSoft) {
                                            Text("Admin", style = MaterialTheme.typography.labelSmall, color = colors.accentText, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
                                        }
                                    } else {
                                        Text("Membro", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                    }
                                }
                                if (idx < group.members.lastIndex) {
                                    HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
