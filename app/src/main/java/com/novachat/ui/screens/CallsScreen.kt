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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.CallDirection
import com.novachat.model.CallMediaType
import com.novachat.model.CallRecord
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.theme.NovaTheme

@Composable
fun CallsScreen(
    uiState: NovaUiState,
    onSelectFilter: (String) -> Unit,
    onCreateLink: () -> Unit,
    onStartCall: (CallRecord) -> Unit
) {
    val colors = NovaTheme.colors
    val calls = if (uiState.callFilter == "Perdidas") {
        uiState.calls.filter { it.direction == CallDirection.MISSED }
    } else {
        uiState.calls
    }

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
            Text("Chamadas", style = MaterialTheme.typography.titleLarge, color = colors.text1)
            Surface(
                shape = CircleShape,
                color = colors.surface1,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    listOf("Todas", "Perdidas").forEach { f ->
                        val selected = uiState.callFilter == f
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) colors.accent else Color.Transparent)
                                .clickable { onSelectFilter(f) }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(f, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else colors.text2)
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "call_link") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onCreateLink() },
                    color = colors.surface1,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(14.dp), color = colors.accentSoft, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accentText)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Copiar link da sua conta", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                            Text("Convide amigos pelo @${uiState.userHandle}", style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.text3)
                    }
                }
            }

            if (calls.isEmpty()) {
                item(key = "empty_calls") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Nenhuma chamada registrada", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Inicie uma chamada de voz ou vídeo pela aba Contatos ou dentro de qualquer conversa.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text3,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                item(key = "recent_label") {
                    Spacer(Modifier.height(4.dp))
                    Text("RECENTES", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp, modifier = Modifier.padding(start = 4.dp))
                }

                items(calls, key = { it.id }) { call ->
                    val isMissed = call.direction == CallDirection.MISSED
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
                            AvatarBadge(avatar = call.avatar, size = 44.dp, cornerRadius = 15.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = call.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isMissed) colors.coral else colors.text1,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (call.direction == CallDirection.OUTGOING) Icons.AutoMirrored.Rounded.CallMade else Icons.AutoMirrored.Rounded.CallReceived,
                                        contentDescription = null,
                                        tint = when (call.direction) {
                                            CallDirection.MISSED -> colors.coral
                                            CallDirection.INCOMING -> colors.online
                                            CallDirection.OUTGOING -> colors.text3
                                        },
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text("${call.timeLabel} · ${call.durationLabel}", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onStartCall(call) },
                                color = colors.surface2
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (call.mediaType == CallMediaType.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                        contentDescription = "Ligar novamente",
                                        tint = colors.accentText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
