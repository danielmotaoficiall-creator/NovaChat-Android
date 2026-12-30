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
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.CallMediaType
import com.novachat.model.GroupMember
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AddGroupMembersDialog
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.components.EditGroupDialog
import com.novachat.ui.components.NovaAnchoredMenu
import com.novachat.ui.components.NovaAnchoredMenuEntry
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
    onOpenMemberChat: (String) -> Unit,
    onUpdateGroupInfo: (groupId: String, title: String, desc: String, avatarBytes: ByteArray?, removeAvatar: Boolean, onDone: () -> Unit) -> Unit,
    onAddMembers: (groupId: String, selectedUids: Set<String>, extraHandle: String, onDone: () -> Unit) -> Unit,
    onRemoveMember: (groupId: String, targetUid: String, targetName: String) -> Unit,
    onToggleMemberAdmin: (groupId: String, targetUid: String, targetName: String, currentlyAdmin: Boolean) -> Unit,
    onLeaveGroup: (groupId: String) -> Unit,
    onSetDisappearingTimer: (groupId: String, timer: com.novachat.model.DisappearingTimer) -> Unit,
    onShowMessage: (String) -> Unit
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
    var showEditDialog by remember { mutableStateOf(false) }
    var showAddMembersDialog by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showDisappearingDialog by remember { mutableStateOf(false) }
    var memberPendingRemove by remember { mutableStateOf<GroupMember?>(null) }

    val memberIds = remember(group.members) { group.members.map { it.id }.toSet() }
    val addableContacts = remember(uiState.contacts, memberIds) {
        uiState.contacts.filter { it.id !in memberIds }
    }

    if (showEditDialog) {
        EditGroupDialog(
            initialTitle = group.name,
            initialDescription = group.description,
            initialAvatar = group.avatar,
            isBusy = uiState.groupActionBusy,
            onDismiss = { showEditDialog = false },
            onShowMessage = onShowMessage,
            onSave = { title, desc, photoBytes, removePhoto ->
                onUpdateGroupInfo(group.id, title, desc, photoBytes, removePhoto) {
                    showEditDialog = false
                }
            }
        )
    }

    if (showAddMembersDialog) {
        AddGroupMembersDialog(
            availableContacts = addableContacts,
            isBusy = uiState.groupActionBusy,
            onDismiss = { showAddMembersDialog = false },
            onSubmit = { selectedUids, extraHandle ->
                onAddMembers(group.id, selectedUids, extraHandle) {
                    showAddMembersDialog = false
                }
            }
        )
    }

    if (showDisappearingDialog) {
        com.novachat.ui.components.DisappearingTimerDialog(
            currentSeconds = group.disappearingSeconds,
            onSelect = { timer -> onSetDisappearingTimer(group.id, timer) },
            onDismiss = { showDisappearingDialog = false }
        )
    }

    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            containerColor = colors.surface1,
            titleContentColor = colors.text1,
            textContentColor = colors.text2,
            title = { Text("Sair de ${group.name}?") },
            text = { Text("Você deixará de receber novas mensagens deste grupo até ser adicionado novamente ou entrar por convite.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveConfirm = false
                        onLeaveGroup(group.id)
                    }
                ) {
                    Text("Sair do grupo", color = colors.coral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirm = false }) {
                    Text("Cancelar", color = colors.text2)
                }
            }
        )
    }

    memberPendingRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { memberPendingRemove = null },
            containerColor = colors.surface1,
            titleContentColor = colors.text1,
            textContentColor = colors.text2,
            title = { Text("Remover ${target.name}?") },
            text = { Text("${target.name} não terá mais acesso às novas mensagens de ${group.name}.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        memberPendingRemove = null
                        onRemoveMember(group.id, target.id, target.name)
                    }
                ) {
                    Text("Remover", color = colors.coral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { memberPendingRemove = null }) {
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
                        text = "Grupo",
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
                            contentDescription = "Mais opções do grupo",
                            tint = colors.text1,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    NovaAnchoredMenu(
                        expanded = showOverflowMenu,
                        onDismiss = { showOverflowMenu = false },
                        entries = buildList {
                            if (group.isMeAdmin) {
                                add(
                                    NovaAnchoredMenuEntry(
                                        label = "Editar grupo",
                                        icon = Icons.Outlined.Edit,
                                        onClick = { showEditDialog = true }
                                    )
                                )
                                add(
                                    NovaAnchoredMenuEntry(
                                        label = "Adicionar membros",
                                        icon = Icons.Outlined.PersonAdd,
                                        onClick = { showAddMembersDialog = true }
                                    )
                                )
                            }
                            add(
                                NovaAnchoredMenuEntry(
                                    label = "Copiar link de convite",
                                    icon = Icons.Outlined.ContentCopy,
                                    onClick = { onCopyInvite(group.inviteLink) }
                                )
                            )
                            add(
                                NovaAnchoredMenuEntry(
                                    label = "Buscar no grupo",
                                    icon = Icons.Outlined.Search,
                                    onClick = { onSearchInGroup(group.name) }
                                )
                            )
                            add(
                                NovaAnchoredMenuEntry(
                                    label = "Mídia compartilhada",
                                    icon = Icons.Outlined.PhotoLibrary,
                                    onClick = onOpenMedia
                                )
                            )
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
            item(key = "group_hero") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        AvatarBadge(
                            avatar = group.avatar,
                            size = 98.dp,
                            cornerRadius = 49.dp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(enabled = group.isMeAdmin) { showEditDialog = true }
                        )
                        if (group.isMeAdmin) {
                            Surface(
                                shape = CircleShape,
                                color = colors.accent,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable { showEditDialog = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar foto do grupo", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.text1,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    val roleTag = if (group.isMeAdmin) "Você é Admin" else "Grupo privado"
                    Text(
                        text = if (isMuted) "${group.members.size} membros · Silenciado" else "${group.members.size} membros · $roleTag",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text3
                    )
                }
            }

            item(key = "quick_actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (group.isMeAdmin) {
                        NovaTactileActionTile(
                            icon = Icons.Rounded.PersonAdd,
                            label = "Adicionar",
                            onClick = { showAddMembersDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        NovaTactileActionTile(
                            icon = Icons.Rounded.Search,
                            label = "Buscar",
                            onClick = { onSearchInGroup(group.name) },
                            modifier = Modifier.weight(1f)
                        )
                    }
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
                    if (group.isMeAdmin) {
                        NovaTactileActionTile(
                            icon = Icons.Rounded.Edit,
                            label = "Editar",
                            onClick = { showEditDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        NovaTactileActionTile(
                            icon = Icons.Outlined.ContentCopy,
                            label = "Convite",
                            onClick = { onCopyInvite(group.inviteLink) },
                            modifier = Modifier.weight(1f)
                        )
                    }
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
                                .clickable(enabled = group.isMeAdmin) { showEditDialog = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(group.description, style = MaterialTheme.typography.bodyLarge, color = colors.text1)
                            Text(
                                text = if (group.isMeAdmin) "Descrição · Toque para editar" else "Descrição",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.text3
                            )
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
                                text = "Link de convite · Compartilhe para entrar no grupo",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.text3
                            )
                        }
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))
                        val groupTimer = com.novachat.model.DisappearingTimer.fromSeconds(group.disappearingSeconds)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDisappearingDialog = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Mensagens temporárias", style = MaterialTheme.typography.bodyLarge, color = colors.text1)
                                Text(
                                    text = if (groupTimer == com.novachat.model.DisappearingTimer.OFF) {
                                        "Desativado · Toque para definir prazo"
                                    } else {
                                        "Novas mensagens somem após ${groupTimer.label}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (groupTimer == com.novachat.model.DisappearingTimer.OFF) colors.text3 else colors.accentText
                                )
                            }
                            Text(
                                text = groupTimer.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (groupTimer == com.novachat.model.DisappearingTimer.OFF) colors.text3 else colors.accentText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item(key = "members_card") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MEMBROS (${group.members.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.text3,
                            letterSpacing = 0.8.sp
                        )
                        if (group.isMeAdmin) {
                            Text(
                                text = "+ Adicionar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accentText,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showAddMembersDialog = true }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface1
                    ) {
                        Column {
                            group.members.forEachIndexed { idx, mb ->
                                var showMemberMenu by remember(mb.id) { mutableStateOf(false) }
                                val isSelf = mb.id == uiState.userUid
                                Box {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !isSelf) {
                                                if (group.isMeAdmin) showMemberMenu = true else onOpenMemberChat(mb.id)
                                            }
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (mb.isAdmin) {
                                                Surface(shape = CircleShape, color = colors.accentSoft) {
                                                    Text("Admin", style = MaterialTheme.typography.labelSmall, color = colors.accentText, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
                                                }
                                            } else {
                                                Text("Membro", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                            }
                                            if (group.isMeAdmin && !isSelf) {
                                                Icon(
                                                    Icons.Rounded.MoreVert,
                                                    contentDescription = "Gerenciar membro",
                                                    tint = colors.text3,
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .clickable { showMemberMenu = true }
                                                )
                                            }
                                        }
                                    }

                                    if (group.isMeAdmin && !isSelf) {
                                        NovaAnchoredMenu(
                                            expanded = showMemberMenu,
                                            onDismiss = { showMemberMenu = false },
                                            entries = listOf(
                                                NovaAnchoredMenuEntry(
                                                    label = "Enviar mensagem",
                                                    icon = Icons.Outlined.ChatBubbleOutline,
                                                    onClick = { onOpenMemberChat(mb.id) }
                                                ),
                                                NovaAnchoredMenuEntry(
                                                    label = if (mb.isAdmin) "Remover de Admin" else "Promover a Admin",
                                                    icon = Icons.Outlined.AdminPanelSettings,
                                                    onClick = { onToggleMemberAdmin(group.id, mb.id, mb.name, mb.isAdmin) }
                                                ),
                                                NovaAnchoredMenuEntry(
                                                    label = "Remover do grupo",
                                                    icon = Icons.Outlined.PersonRemove,
                                                    destructive = true,
                                                    onClick = { memberPendingRemove = mb }
                                                )
                                            )
                                        )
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

            // Leave Group Action Card
            item(key = "leave_group_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface1,
                    border = BorderStroke(1.dp, colors.coral.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = !uiState.groupActionBusy) { showLeaveConfirm = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = null,
                            tint = colors.coral,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Sair do grupo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.coral
                            )
                            Text(
                                text = "Sair desta conversa em grupo",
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
