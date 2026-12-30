package com.novachat.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.theme.NovaTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalSearchScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectScope: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenDocs: () -> Unit,
    onOpenLink: (String) -> Unit
) {
    val colors = NovaTheme.colors
    val scopes = listOf("Tudo", "Pessoas", "Mensagens", "Arquivos", "Links")
    val q = uiState.globalQuery.trim()
    val qLower = q.lowercase()

    val people = if (q.isEmpty()) emptyList() else uiState.contacts.filter {
        it.name.lowercase().contains(qLower) || it.role.lowercase().contains(qLower)
    }
    val messages = if (q.isEmpty()) emptyList() else uiState.chats.flatMap { chat ->
        chat.messages.filter { it.text.lowercase().contains(qLower) }.map { msg -> Triple(chat, msg.text, msg.time) }
    }
    val docs = if (q.isEmpty()) emptyList() else uiState.docs.filter {
        it.name.lowercase().contains(qLower) || it.extension.lowercase().contains(qLower)
    }
    val links = if (q.isEmpty()) emptyList() else uiState.links.filter {
        it.title.lowercase().contains(qLower) || it.domain.lowercase().contains(qLower) || it.chatName.lowercase().contains(qLower)
    }
    val showSec = { sec: String -> uiState.globalScope == "Tudo" || uiState.globalScope == sec }
    val totalFound = people.size + messages.size + docs.size + links.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Telegram-style Top Search Bar + Underline Scope Tabs
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface1)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = colors.text1, modifier = Modifier.size(22.dp))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (uiState.globalQuery.isEmpty()) {
                        Text("Buscar no NovaChat", style = MaterialTheme.typography.bodyLarge, color = colors.text3)
                    }
                    BasicTextField(
                        value = uiState.globalQuery,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.text1),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (uiState.globalQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onQueryChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Limpar busca",
                            tint = colors.text2,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(scopes) { sc ->
                    val act = uiState.globalScope == sc
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .clickable { onSelectScope(sc) }
                            .padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = sc,
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 13.5.sp,
                            fontWeight = if (act) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (act) colors.accentText else colors.text3,
                            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(if (act) 32.dp else 0.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(if (act) colors.accent else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            if (q.isEmpty()) {
                if (uiState.contacts.isNotEmpty()) {
                    item(key = "frequent_people") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Pessoas frequentes",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accentText,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(uiState.contacts.take(8), key = { it.id }) { ct ->
                                    Column(
                                        modifier = Modifier
                                            .width(60.dp)
                                            .clickable { onOpenChat(ct.id) },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AvatarBadge(
                                            avatar = ct.avatar,
                                            size = 52.dp,
                                            cornerRadius = 26.dp,
                                            presence = ct.presence,
                                            onlineDotBorderColor = colors.canvas
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = ct.name.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.text2,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    }
                }

                if (uiState.recentSearches.isNotEmpty()) {
                    item(key = "recent_searches") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Buscas recentes",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accentText
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.recentSearches.forEach { term ->
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surface1,
                                        border = BorderStroke(0.5.dp, colors.border)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(term, style = MaterialTheme.typography.labelMedium, color = colors.text1, modifier = Modifier.clickable { onQueryChange(term) })
                                            Icon(Icons.Rounded.Close, contentDescription = "Remover", tint = colors.text3, modifier = Modifier.size(14.dp).clickable { onRemoveRecent(term) })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (totalFound == 0) {
                item(key = "empty_search") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Nenhum resultado para \"$q\"", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                        Spacer(Modifier.height(4.dp))
                        Text("Tente buscar por outro nome, @usuario ou trecho de mensagem.", style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                    }
                }
            } else {
                if (showSec("Pessoas") && people.isNotEmpty()) {
                    item(key = "h_people") {
                        Text(
                            text = "Pessoas (${people.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentText,
                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                    items(people, key = { "sp_${it.id}" }) { ct ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenChat(ct.id) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarBadge(avatar = ct.avatar, size = 46.dp, cornerRadius = 23.dp, presence = ct.presence, onlineDotBorderColor = colors.canvas)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(highlightedMatch(ct.name, q, colors.accentSoft, colors.accentText), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.text1)
                                    Text("${ct.role} · ${ct.statusText}", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(start = 72.dp), thickness = 0.5.dp, color = colors.border)
                        }
                    }
                }

                if (showSec("Mensagens") && messages.isNotEmpty()) {
                    item(key = "h_msgs") {
                        Text(
                            text = "Mensagens (${messages.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentText,
                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                    items(messages) { (chat, text, time) ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenChat(chat.id) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarBadge(avatar = chat.avatar, size = 46.dp, cornerRadius = 23.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(chat.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.text1)
                                        Text(time, style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(highlightedMatch(text, q, colors.accentSoft, colors.accentText), style = MaterialTheme.typography.bodyMedium, color = colors.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(start = 72.dp), thickness = 0.5.dp, color = colors.border)
                        }
                    }
                }

                if (showSec("Arquivos") && docs.isNotEmpty()) {
                    item(key = "h_docs") {
                        Text(
                            text = "Arquivos (${docs.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentText,
                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                    items(docs, key = { "sd_${it.id}" }) { doc ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenDocs() }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(colors.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(doc.extension, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.accentText)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(highlightedMatch(doc.name, q, colors.accentSoft, colors.accentText), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, color = colors.text1)
                                    Text("${doc.sizeLabel} · ${doc.dateLabel}", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(start = 70.dp), thickness = 0.5.dp, color = colors.border)
                        }
                    }
                }

                if (showSec("Links") && links.isNotEmpty()) {
                    item(key = "h_links") {
                        Text(
                            text = "Links (${links.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentText,
                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                    items(links, key = { "sl_${it.id}" }) { lk ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenLink(lk.domain) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(colors.surface2),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(highlightedMatch(lk.title, q, colors.accentSoft, colors.accentText), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(lk.domain, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = colors.accentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${lk.chatName} · ${lk.dateLabel}", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(start = 70.dp), thickness = 0.5.dp, color = colors.border)
                        }
                    }
                }
            }
        }
    }
}

private fun highlightedMatch(
    source: String,
    query: String,
    highlightBg: Color,
    highlightFg: Color
) = buildAnnotatedString {
    if (query.isBlank()) {
        append(source)
        return@buildAnnotatedString
    }
    val lowerSrc = source.lowercase()
    val lowerQ = query.lowercase()
    var cursor = 0
    while (cursor < source.length) {
        val found = lowerSrc.indexOf(lowerQ, cursor)
        if (found == -1) {
            append(source.substring(cursor))
            break
        }
        if (found > cursor) append(source.substring(cursor, found))
        withStyle(SpanStyle(background = highlightBg, color = highlightFg, fontWeight = FontWeight.SemiBold)) {
            append(source.substring(found, found + query.length))
        }
        cursor = found + query.length
    }
}
