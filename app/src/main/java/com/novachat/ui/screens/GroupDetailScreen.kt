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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.ArtKind
import com.novachat.model.CallMediaType
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.components.EditorialArtCanvas
import com.novachat.ui.theme.NovaTheme

@Composable
fun GroupDetailScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onToggleMute: (String) -> Unit,
    onSearchInGroup: (String) -> Unit,
    onCallGroup: (CallMediaType) -> Unit,
    onOpenMedia: () -> Unit,
    onCopyInvite: (String) -> Unit,
    onOpenLightbox: (String, String, ArtKind) -> Unit,
    onOpenMemberChat: (String) -> Unit,
    onFeedback: (String) -> Unit
) {
    val colors = NovaTheme.colors
    val group = uiState.activeGroup
    val isMuted = uiState.mutedChatIds.contains(group.id)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = colors.text1)
            }
            Text("Detalhes do grupo", style = MaterialTheme.typography.titleMedium, color = colors.text1)
            Text(
                text = "Editar",
                style = MaterialTheme.typography.labelLarge,
                color = colors.accentText,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onFeedback("Edição disponível para Admins") }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        HorizontalDivider(color = colors.border)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "group_hero") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AvatarBadge(avatar = group.avatar, size = 80.dp, cornerRadius = 26.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(group.name, style = MaterialTheme.typography.headlineSmall, color = colors.text1)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Grupo · ${group.members.size} membros · Criptografado",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text3
                    )
                }
            }

            item(key = "quick_actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GroupActionTile(
                        icon = if (isMuted) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                        label = if (isMuted) "Mudo" else "Silenciar",
                        highlighted = isMuted,
                        onClick = { onToggleMute(group.id) },
                        modifier = Modifier.weight(1f)
                    )
                    GroupActionTile(
                        icon = Icons.Rounded.Search,
                        label = "Buscar",
                        onClick = { onSearchInGroup(group.name) },
                        modifier = Modifier.weight(1f)
                    )
                    GroupActionTile(
                        icon = Icons.Rounded.Call,
                        label = "Ligar",
                        onClick = { onCallGroup(CallMediaType.VOICE) },
                        modifier = Modifier.weight(1f)
                    )
                    GroupActionTile(
                        icon = Icons.Rounded.PhotoLibrary,
                        label = "Mídia",
                        onClick = onOpenMedia,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "desc_invite") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface1,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Text("DESCRIÇÃO", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(group.description, style = MaterialTheme.typography.bodyMedium, color = colors.text2)
                        }
                        HorizontalDivider(color = colors.border)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Link de convite", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                Text(group.inviteLink, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace, color = colors.accentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onCopyInvite(group.inviteLink) },
                                color = colors.surface2
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = colors.text1, modifier = Modifier.size(14.dp))
                                    Text("Copiar", style = MaterialTheme.typography.labelMedium, color = colors.text1)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "recent_media") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("MÍDIA RECENTE", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp)
                        Text("Ver tudo", style = MaterialTheme.typography.labelMedium, color = colors.accentText, modifier = Modifier.clickable { onOpenMedia() })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        uiState.photos.take(4).forEach { photo ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenLightbox(photo.title, "${photo.dateLabel} · ${group.name}", photo.art) }
                            ) {
                                EditorialArtCanvas(kind = photo.art, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }

            item(key = "members_card") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("MEMBROS (${group.members.size})", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp)
                        Text("+ Adicionar", style = MaterialTheme.typography.labelMedium, color = colors.accentText, modifier = Modifier.clickable { onFeedback("Convite enviado para novo membro") })
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column {
                            group.members.forEachIndexed { idx, mb ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = mb.id != "mota") { onOpenMemberChat(mb.id) }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        AvatarBadge(
                                            avatar = mb.avatar,
                                            size = 38.dp,
                                            cornerRadius = 12.dp,
                                            showOnlineDot = mb.online,
                                            onlineDotBorderColor = colors.surface1
                                        )
                                        Text(mb.name, style = MaterialTheme.typography.titleMedium, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (mb.isAdmin) {
                                        Surface(shape = CircleShape, color = colors.accentSoft) {
                                            Text("Admin", style = MaterialTheme.typography.labelSmall, color = colors.accentText, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
                                        }
                                    } else {
                                        Text("Membro", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                    }
                                }
                                if (idx < group.members.lastIndex) {
                                    HorizontalDivider(color = colors.border)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "leave_group") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onFeedback("Confirmação necessária para sair do grupo") },
                    color = colors.coralSoft
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = colors.coral, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Sair do grupo", style = MaterialTheme.typography.labelLarge, color = colors.coral)
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupActionTile(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NovaTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        color = if (highlighted) colors.accentSoft else colors.surface1,
        border = BorderStroke(1.dp, if (highlighted) colors.accent else colors.border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (highlighted) colors.accentText else colors.text1, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (highlighted) colors.accentText else colors.text1)
        }
    }
}
