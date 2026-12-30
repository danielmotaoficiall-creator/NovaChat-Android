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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Videocam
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
    onOpenDrawer: () -> Unit = {},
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
    ) {
        // Telegram-style Top Bar with Menu + Filter Tabs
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
                            .clickable { onOpenDrawer() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Abrir menu",
                            tint = colors.text1,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Text(
                        text = "Chamadas",
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.text1
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(end = 6.dp)) {
                    listOf("Todas", "Perdidas").forEach { f ->
                        val selected = uiState.callFilter == f
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectFilter(f) }
                                .padding(horizontal = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = f,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) colors.accentText else colors.text3,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 28.dp else 0.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) colors.accent else Color.Transparent)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // Edge-to-edge Invite Link Row
            item(key = "call_link") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCreateLink() }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Copiar link da sua conta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.text1)
                            Text("Convide amigos pelo @${uiState.userHandle}", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                }
            }

            if (calls.isEmpty()) {
                item(key = "empty_calls") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface1,
                        border = BorderStroke(0.5.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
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
                    Text(
                        text = "Recentes",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accentText,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                    )
                }

                items(calls, key = { it.id }) { call ->
                    val isMissed = call.direction == CallDirection.MISSED
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onStartCall(call) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarBadge(avatar = call.avatar, size = 48.dp, cornerRadius = 24.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = call.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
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
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { onStartCall(call) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (call.mediaType == CallMediaType.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                    contentDescription = "Ligar novamente",
                                    tint = colors.accentText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 74.dp),
                            thickness = 0.5.dp,
                            color = colors.border
                        )
                    }
                }
            }
        }
    }
}
