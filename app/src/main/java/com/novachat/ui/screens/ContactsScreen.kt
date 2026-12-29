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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novachat.model.CallMediaType
import com.novachat.model.ContactPerson
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.theme.NovaTheme

@Composable
fun ContactsScreen(
    uiState: NovaUiState,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (String) -> Unit,
    onOpenAddByHandle: () -> Unit,
    onChatContact: (ContactPerson) -> Unit,
    onCallContact: (ContactPerson, CallMediaType) -> Unit
) {
    val colors = NovaTheme.colors
    val filtered = uiState.contacts.filter { ct ->
        val matchesFilter = when (uiState.contactFilter) {
            "Online" -> ct.online
            else -> true
        }
        val q = uiState.contactSearch.trim().lowercase()
        val matchesQuery = q.isEmpty() || ct.name.lowercase().contains(q) || ct.role.lowercase().contains(q)
        matchesFilter && matchesQuery
    }
    val grouped = filtered.groupBy { it.name.firstOrNull()?.uppercaseChar() ?: '#' }.toSortedMap()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Contatos", style = MaterialTheme.typography.titleLarge, color = colors.text1)
            Surface(
                modifier = Modifier.clip(CircleShape).clickable { onOpenAddByHandle() },
                color = colors.accent
            ) {
                Text("+ @usuario", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp))
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                shape = RoundedCornerShape(14.dp),
                color = colors.surface1,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.text3, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (uiState.contactSearch.isEmpty()) {
                            Text("Filtrar por nome ou @usuario...", style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                        }
                        BasicTextField(
                            value = uiState.contactSearch,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.text1),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Todos", "Online").forEach { f ->
                    val selected = uiState.contactFilter == f
                    Surface(
                        modifier = Modifier.clip(CircleShape).clickable { onSelectFilter(f) },
                        color = if (selected) colors.accent else colors.surface1,
                        border = if (selected) null else BorderStroke(1.dp, colors.border)
                    ) {
                        Text(f, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else colors.text2, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filtered.isEmpty()) {
                item(key = "empty_contacts") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Nenhum outro usuário encontrado", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Assim que outra pessoa criar conta no NovaChat, ela aparecerá aqui automaticamente (ou busque pelo botão + @usuario).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text3,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                grouped.forEach { (letter, list) ->
                    item(key = "header_$letter") {
                        Text(
                            text = letter.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentText,
                            modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(list, key = { it.id }) { ct ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface1,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarBadge(
                                    avatar = ct.avatar,
                                    size = 44.dp,
                                    cornerRadius = 15.dp,
                                    presence = ct.presence,
                                    onlineDotBorderColor = colors.surface1
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ct.name, style = MaterialTheme.typography.titleMedium, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${ct.statusText} · ${ct.role}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = com.novachat.ui.components.presenceDotColor(ct.presence),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .clickable { onChatContact(ct) },
                                        color = colors.accentSoft
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Mensagem", tint = colors.accentText, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .clickable { onCallContact(ct, CallMediaType.VOICE) },
                                        color = colors.surface2
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Ligar", tint = colors.text2, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
