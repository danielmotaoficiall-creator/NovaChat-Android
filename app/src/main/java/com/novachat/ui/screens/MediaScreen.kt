package com.novachat.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novachat.media.NovaMediaHelper
import com.novachat.state.NovaUiState
import com.novachat.ui.components.rememberDecodedBitmap
import com.novachat.ui.theme.NovaTheme

@Composable
fun MediaScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onSelectTab: (String) -> Unit,
    onOpenPhoto: (title: String, subtitle: String, bytes: ByteArray) -> Unit,
    onDownloadMedia: (messageId: String, chunkCount: Int, onResult: (ByteArray) -> Unit) -> Unit,
    onOpenLink: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val colors = NovaTheme.colors
    val context = LocalContext.current
    val tabs = listOf("Fotos", "Vídeos", "Documentos", "Links")
    val chatName = uiState.activeChat?.name ?: "Conversa"
    val totalCount = uiState.photos.size + uiState.videos.size + uiState.docs.size + uiState.links.size

    fun openMediaBytes(id: String, name: String, mime: String?, bytes: ByteArray?, chunkCount: Int) {
        val cached = NovaMediaHelper.getCachedFile(context, id, name, mime)
        if (cached != null) {
            NovaMediaHelper.openFileExternally(context, cached, mime).onFailure {
                onShowMessage(it.message ?: "Não foi possível abrir o arquivo.")
            }
            return
        }
        if (bytes != null && bytes.isNotEmpty()) {
            val file = NovaMediaHelper.cacheFile(context, id, name, mime, bytes)
            NovaMediaHelper.openFileExternally(context, file, mime).onFailure {
                onShowMessage(it.message ?: "Não foi possível abrir o arquivo.")
            }
            return
        }
        onDownloadMedia(id, chunkCount) { downloaded ->
            val file = NovaMediaHelper.cacheFile(context, id, name, mime, downloaded)
            NovaMediaHelper.openFileExternally(context, file, mime).onFailure {
                onShowMessage(it.message ?: "Não foi possível abrir o arquivo.")
            }
        }
    }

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = colors.text1)
            }
            Column {
                Text("Mídia, Docs e Links", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                Text("$chatName · $totalCount itens compartilhados", style = MaterialTheme.typography.labelSmall, color = colors.text3)
            }
        }
        HorizontalDivider(color = colors.border)

        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface1,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                    tabs.forEach { tab ->
                        val selected = uiState.mediaTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.accent else Color.Transparent)
                                .clickable { onSelectTab(tab) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(tab, style = MaterialTheme.typography.labelSmall, color = if (selected) Color.White else colors.text2, maxLines = 1)
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (uiState.mediaTab) {
                "Fotos" -> {
                    if (uiState.photos.isEmpty()) {
                        item(key = "empty_photos") { EmptyMediaCard("Fotos", "As fotos enviadas nesta conversa aparecem aqui.", onBack) }
                    } else {
                        val rows = uiState.photos.chunked(3)
                        items(rows.size, key = { "photo_row_$it" }) { rowIndex ->
                            val rowItems = rows[rowIndex]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { photo ->
                                    val bmp = rememberDecodedBitmap("grid_${photo.id}", photo.imageBytes)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(colors.surface2)
                                            .clickable {
                                                photo.imageBytes?.let { onOpenPhoto(photo.title, photo.dateLabel, it) }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = photo.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                "Vídeos" -> {
                    if (uiState.videos.isEmpty()) {
                        item(key = "empty_videos") { EmptyMediaCard("Vídeos", "Os vídeos compartilhados nesta conversa aparecem aqui.", onBack) }
                    } else {
                        items(uiState.videos, key = { it.id }) { vid ->
                            val thumb = rememberDecodedBitmap("mvid_${vid.id}", vid.thumbBytes)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { openMediaBytes(vid.id, vid.title, vid.mime, vid.mediaBytes, vid.chunkCount) },
                                color = colors.surface1,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.surface2),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (thumb != null) {
                                            Image(bitmap = thumb, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        }
                                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.6f), modifier = Modifier.size(28.dp)) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(vid.title, style = MaterialTheme.typography.labelLarge, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${vid.durationLabel} · ${vid.dateLabel}", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                    }
                                }
                            }
                        }
                    }
                }

                "Documentos" -> {
                    if (uiState.docs.isEmpty()) {
                        item(key = "empty_docs") { EmptyMediaCard("Documentos", "PDFs e arquivos enviados nesta conversa aparecem aqui.", onBack) }
                    } else {
                        items(uiState.docs, key = { it.id }) { doc ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { openMediaBytes(doc.id, doc.name, doc.mime, doc.mediaBytes, doc.chunkCount) },
                                color = colors.surface1,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = colors.accent.copy(alpha = 0.16f), modifier = Modifier.size(44.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(doc.extension, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.accentText)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.name, style = MaterialTheme.typography.labelLarge, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${doc.sizeLabel} · ${doc.dateLabel}", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (uiState.links.isEmpty()) {
                        item(key = "empty_links") { EmptyMediaCard("Links", "Links enviados nas mensagens desta conversa aparecem aqui.", onBack) }
                    } else {
                        items(uiState.links, key = { it.id }) { lk ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onOpenLink(lk.domain) },
                                color = colors.surface1,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface2, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lk.title, style = MaterialTheme.typography.labelLarge, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(lk.domain, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = colors.accentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(lk.dateLabel, style = MaterialTheme.typography.labelSmall, color = colors.text3)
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

@Composable
private fun EmptyMediaCard(tab: String, subtitle: String, onBackToChat: () -> Unit) {
    val colors = NovaTheme.colors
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
            Text("Nenhum item em $tab", style = MaterialTheme.typography.titleMedium, color = colors.text1)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.text3, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onBackToChat() },
                color = colors.accent
            ) {
                Text(
                    text = "Voltar ao chat para enviar",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }
    }
}
