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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Link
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novachat.state.NovaUiState
import com.novachat.ui.theme.NovaTheme

@Composable
fun MediaScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onSelectTab: (String) -> Unit,
    onOpenLink: (String) -> Unit
) {
    val colors = NovaTheme.colors
    val tabs = listOf("Links", "Fotos", "Documentos")
    val chatName = uiState.activeChat?.name ?: "Conversa"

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
                Text("Mídia e Links", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                Text("$chatName · ${uiState.links.size} links compartilhados", style = MaterialTheme.typography.labelSmall, color = colors.text3)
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (uiState.mediaTab == "Links" && uiState.links.isNotEmpty()) {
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
            } else {
                item(key = "empty_media") {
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
                            Text("Nenhum item em ${uiState.mediaTab}", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (uiState.mediaTab == "Links") {
                                    "Links enviados nas mensagens desta conversa aparecem aqui automaticamente."
                                } else {
                                    "Envio de arquivos binários requer Firebase Storage habilitado no projeto."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text3,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
