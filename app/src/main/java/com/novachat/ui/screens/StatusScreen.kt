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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.StoryItem
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.components.EditorialArtCanvas
import com.novachat.ui.theme.NovaTheme

private data class AuthorStoryGroup(
    val authorUid: String,
    val items: List<StoryItem>,
    val cover: StoryItem,
    val entryIndex: Int,
    val allSeen: Boolean
)

@Composable
fun StatusScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onOpenPublishDialog: () -> Unit,
    onOpenStory: (Int) -> Unit
) {
    val colors = NovaTheme.colors
    val authorGroups = uiState.stories
        .groupBy { it.authorUid.ifBlank { it.id } }
        .values
        .map { list ->
            val firstUnseen = list.firstOrNull { !it.seen } ?: list.first()
            AuthorStoryGroup(
                authorUid = list.first().authorUid,
                items = list,
                cover = list.last(), // Latest posted slide as cover preview
                entryIndex = uiState.stories.indexOf(firstUnseen).coerceAtLeast(0),
                allSeen = list.all { it.seen }
            )
        }
    val freshGroups = authorGroups.filter { !it.allSeen }
    val seenGroups = authorGroups.filter { it.allSeen }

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
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = colors.text1)
                }
                Column {
                    Text("Status & Momentos", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    Text("${freshGroups.size} recentes · expiram em 24h", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                }
            }
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onOpenPublishDialog() },
                color = colors.accent
            ) {
                Text("+ Publicar", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
            }
        }
        HorizontalDivider(color = colors.border)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "my_moment") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onOpenPublishDialog() },
                    color = colors.surface1,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box {
                            AvatarBadge(avatar = uiState.userAvatar, size = 48.dp, cornerRadius = 16.dp)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent)
                                    .border(2.dp, colors.surface1, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Compartilhar um momento", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                            Text("Até 15 fotos/vídeos (máx. 1 min) ou texto (24h)", style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.text3)
                    }
                }
            }

            if (authorGroups.isEmpty()) {
                item(key = "empty_stories") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Nenhum momento publicado ainda", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Toque em \"+ Publicar\" para compartilhar fotos, vídeos (até 1 min) ou textos com seus contatos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text3,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (freshGroups.isNotEmpty()) {
                item(key = "fresh_header") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("RECENTES", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp)
                        Text("Toque para ver", style = MaterialTheme.typography.labelSmall, color = colors.accentText)
                    }
                }

                items(freshGroups.chunked(2)) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { group ->
                            EditorialStoryCard(
                                story = group.cover,
                                totalCount = group.items.size,
                                onClick = { onOpenStory(group.entryIndex) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            if (seenGroups.isNotEmpty()) {
                item(key = "seen_header") {
                    Text("VISUALIZADOS", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp)
                }
                items(seenGroups, key = { it.authorUid.ifBlank { it.cover.id } }) { group ->
                    val st = group.cover
                    val countSuffix = if (group.items.size > 1) " · ${group.items.size} mídias" else ""
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenStory(group.entryIndex) },
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarBadge(avatar = st.avatar, size = 42.dp, cornerRadius = 14.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(st.authorName, style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                Text("${st.timeLabel}$countSuffix · ${st.caption}", style = MaterialTheme.typography.bodyMedium, color = colors.text3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialStoryCard(
    story: StoryItem,
    totalCount: Int = 1,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NovaTheme.colors
    val previewBytes = when (story.mediaType) {
        com.novachat.model.StatusMediaType.IMAGE -> story.mediaBytes
        com.novachat.model.StatusMediaType.VIDEO -> story.mediaThumbBytes
        com.novachat.model.StatusMediaType.TEXT -> null
    }
    val previewBitmap = com.novachat.ui.components.rememberDecodedBitmap(
        cacheKey = "st_card_${story.id}_${previewBytes?.size}",
        bytes = previewBytes
    )

    Box(
        modifier = modifier
            .height(220.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.5.dp, colors.accent, RoundedCornerShape(22.dp))
            .clickable { onClick() }
    ) {
        if (previewBitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = previewBitmap,
                contentDescription = story.caption,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            EditorialArtCanvas(kind = story.art, modifier = Modifier.fillMaxSize())
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.42f),
                        0.45f to Color.Black.copy(alpha = 0.14f),
                        1f to Color.Black.copy(alpha = 0.84f)
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .border(2.dp, colors.accent, CircleShape)
                .padding(2.dp)
        ) {
            AvatarBadge(avatar = story.avatar, size = 34.dp, cornerRadius = 17.dp)
        }
        if (story.isMine) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                val badge = if (totalCount > 1) "👁 ${story.viewers.size} · $totalCount" else "👁 ${story.viewers.size}"
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        } else if (totalCount > 1) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = "$totalCount mídias",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        } else if (story.mediaType == com.novachat.model.StatusMediaType.VIDEO) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = "▶ ${com.novachat.media.NovaMediaHelper.formatDuration(story.mediaDurationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        if (story.mediaType == com.novachat.model.StatusMediaType.TEXT) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 34.dp),
                contentAlignment = Alignment.Center
            ) {
                com.novachat.ui.components.StatusStyledTextBox(
                    text = story.caption,
                    fontStyle = story.fontStyle,
                    textAlign = story.textAlign,
                    textSize = story.textSize,
                    textHighlight = story.textHighlight,
                    scaleFactor = 0.48f,
                    maxLines = 4
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(story.authorName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val subtitle = when {
                totalCount > 1 -> "${story.timeLabel} · $totalCount atualizações"
                story.mediaType == com.novachat.model.StatusMediaType.IMAGE -> "${story.timeLabel} · Foto"
                story.mediaType == com.novachat.model.StatusMediaType.VIDEO -> "${story.timeLabel} · Vídeo"
                else -> "${story.timeLabel} · ${story.art.label}"
            }
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
        }
    }
}
