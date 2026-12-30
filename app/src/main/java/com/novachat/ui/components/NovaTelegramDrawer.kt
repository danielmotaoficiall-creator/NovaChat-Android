package com.novachat.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.state.NovaUiState
import com.novachat.ui.theme.NovaTheme

/**
 * Telegram-inspired Left Navigation Drawer using 100% of NovaChat's locked palette tokens.
 * Features user header with 1-tap theme switcher, QR shortcut, and crisp section menu rows.
 */
@Composable
fun NovaTelegramDrawerSheet(
    uiState: NovaUiState,
    onCloseDrawer: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCreateGroup: () -> Unit,
    onOpenJoinGroup: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenCalls: () -> Unit,
    onOpenStarredMessages: () -> Unit,
    onOpenStatus: () -> Unit,
    onOpenArchivedChats: () -> Unit
) {
    val colors = NovaTheme.colors

    ModalDrawerSheet(
        modifier = Modifier
            .width(304.dp)
            .fillMaxHeight(),
        drawerContainerColor = colors.canvas,
        drawerContentColor = colors.text1
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .navigationBarsPadding()
        ) {
            // Telegram-style User Header with 1-tap Day/Night theme switcher
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface1)
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                onCloseDrawer()
                                onOpenProfile()
                            }
                    ) {
                        AvatarBadge(
                            avatar = uiState.userAvatar,
                            size = 60.dp,
                            cornerRadius = 30.dp,
                            presence = uiState.userPresence,
                            onlineDotBorderColor = colors.surface1
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onCloseDrawer()
                                    onOpenQr()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QrCode2,
                                contentDescription = "Meu QR Code",
                                tint = colors.text2,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { onCycleTheme() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (colors.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = "Alternar tema",
                                tint = colors.accentText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = uiState.userName,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "@${uiState.userHandle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.text3
                    )
                    Text(
                        text = uiState.userPresence.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = presenceDotColor(uiState.userPresence)
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = colors.border)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
            ) {
                TelegramDrawerItem(
                    icon = Icons.Outlined.PersonOutline,
                    label = "Meu Perfil",
                    onClick = {
                        onCloseDrawer()
                        onOpenProfile()
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 6.dp),
                    thickness = 0.5.dp,
                    color = colors.border
                )

                TelegramDrawerItem(
                    icon = Icons.Outlined.GroupAdd,
                    label = "Novo Grupo",
                    onClick = {
                        onCloseDrawer()
                        onOpenCreateGroup()
                    }
                )
                TelegramDrawerItem(
                    icon = Icons.Outlined.Link,
                    label = "Entrar com link do grupo",
                    onClick = {
                        onCloseDrawer()
                        onOpenJoinGroup()
                    }
                )
                TelegramDrawerItem(
                    icon = Icons.Rounded.Groups,
                    label = "Contatos",
                    onClick = {
                        onCloseDrawer()
                        onOpenContacts()
                    }
                )
                TelegramDrawerItem(
                    icon = Icons.Outlined.Call,
                    label = "Chamadas",
                    onClick = {
                        onCloseDrawer()
                        onOpenCalls()
                    }
                )
                TelegramDrawerItem(
                    icon = Icons.Outlined.BookmarkBorder,
                    label = "Mensagens salvas",
                    badgeCount = uiState.starredMessages.size,
                    badgeColor = colors.accent,
                    onClick = {
                        onCloseDrawer()
                        onOpenStarredMessages()
                    }
                )
                TelegramDrawerItem(
                    icon = Icons.Outlined.AutoAwesome,
                    label = "Status & Momentos",
                    badgeCount = uiState.unseenStoriesCount,
                    badgeColor = colors.accent,
                    onClick = {
                        onCloseDrawer()
                        onOpenStatus()
                    }
                )
                if (uiState.archivedChatsCount > 0) {
                    TelegramDrawerItem(
                        icon = Icons.Outlined.Archive,
                        label = "Conversas arquivadas",
                        badgeCount = uiState.archivedChatsCount,
                        badgeColor = colors.surface3,
                        badgeTextColor = colors.text2,
                        onClick = {
                            onCloseDrawer()
                            onOpenArchivedChats()
                        }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 6.dp),
                    thickness = 0.5.dp,
                    color = colors.border
                )

                TelegramDrawerItem(
                    icon = Icons.Outlined.Settings,
                    label = "Configurações e Privacidade",
                    onClick = {
                        onCloseDrawer()
                        onOpenProfile()
                    }
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
            Text(
                text = "NovaChat para Android · v2.13",
                style = MaterialTheme.typography.labelSmall,
                color = colors.text3,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun TelegramDrawerItem(
    icon: ImageVector,
    label: String,
    badgeCount: Int = 0,
    badgeColor: Color = NovaTheme.colors.accent,
    badgeTextColor: Color = Color.White,
    onClick: () -> Unit
) {
    val colors = NovaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.text2,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = colors.text1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (badgeCount > 0) {
            Surface(
                shape = CircleShape,
                color = badgeColor
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeTextColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}
