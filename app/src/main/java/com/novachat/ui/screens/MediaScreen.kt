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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.ArtKind
import com.novachat.state.NovaUiState
import com.novachat.ui.components.EditorialArtCanvas
import com.novachat.ui.theme.NovaTheme

@Composable
fun MediaScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onSelectTab: (String) -> Unit,
    onOpenLightbox: (String, String, ArtKind) -> Unit,
    onDownloadDoc: (String) -> Unit
) {
    val colors = NovaTheme.colors
    val tabs = listOf("Fotos", "Vídeos", "Documentos")
    val totalItems = uiState.photos.size + uiState.videos.size + uiState.docs.size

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
                Text("Mídia compartilhada", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                Text("${uiState.activeChat.name} · $totalItems itens", style = MaterialTheme.typography.labelSmall, color = colors.text3)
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
                            Text(tab, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else colors.text2)
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (uiState.mediaTab) {
                "Fotos" -> {
                    val grouped = uiState.photos.groupBy { it.periodGroup }
                    grouped.forEach { (period, photos) ->
                        item(key = "period_$period") {
                            Text(period.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp)
                        }
                        items(photos.chunked(3)) { rowPhotos ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                rowPhotos.forEach { photo ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable { onOpenLightbox(photo.title, "${photo.dateLabel} · Mídia", photo.art) }
                                    ) {
                                        EditorialArtCanvas(kind = photo.art, modifier = Modifier.fillMaxSize())
                                    }
                                }
                                repeat(3 - rowPhotos.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                "Vídeos" -> {
                    items(uiState.videos, key = { it.id }) { vid ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenLightbox(vid.title, "${vid.dateLabel} · ${vid.durationLabel}", vid.art) },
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
                                        .width(84.dp)
                                        .height(58.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                ) {
                                    EditorialArtCanvas(kind = vid.art, modifier = Modifier.fillMaxSize())
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.78f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(vid.durationLabel, style = MaterialTheme.typography.labelSmall, color = Color.White, fontSize = 10.sp)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(vid.title, style = MaterialTheme.typography.titleMedium, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${vid.dateLabel} · 1080p 60fps", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                }
                                Surface(shape = CircleShape, color = colors.accentSoft, modifier = Modifier.size(36.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Reproduzir", tint = colors.accentText, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                "Documentos" -> {
                    items(uiState.docs, key = { it.id }) { doc ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onDownloadDoc(doc.name) },
                            color = colors.surface1,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(12.dp), color = colors.accentSoft, modifier = Modifier.size(42.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(doc.extension, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.accentText)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.name, style = MaterialTheme.typography.labelLarge, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${doc.sizeLabel} · ${doc.dateLabel}", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                }
                                Icon(Icons.Rounded.Download, contentDescription = "Baixar", tint = colors.text2, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
