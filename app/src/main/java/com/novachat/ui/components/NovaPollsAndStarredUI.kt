package com.novachat.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.novachat.model.ChatMessage
import com.novachat.model.StarredMessageItem
import com.novachat.ui.theme.NovaTheme
import kotlin.math.roundToInt

@Composable
fun CreatePollDialog(
    isSending: Boolean,
    onDismiss: () -> Unit,
    onCreatePoll: (question: String, options: List<String>, allowMultiple: Boolean) -> Unit
) {
    val colors = NovaTheme.colors
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
    var allowMultiple by remember { mutableStateOf(false) }

    val validOptions = options.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    val canSubmit = !isSending && question.trim().length >= 2 && validOptions.size >= 2

    Dialog(onDismissRequest = { if (!isSending) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Poll, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(22.dp))
                        Text("Nova Enquete", style = MaterialTheme.typography.titleLarge, color = colors.text1)
                    }
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isSending, onClick = onDismiss),
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it.take(280) },
                    label = { Text("Pergunta") },
                    placeholder = { Text("Ex: Qual horário funciona melhor?") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.text1,
                        unfocusedTextColor = colors.text1,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderStrong
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("OPÇÕES (${options.size}/6)", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 0.7.sp)

                options.forEachIndexed { idx, value ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { options[idx] = it.take(120) },
                            label = { Text("Opção ${idx + 1}") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.text1,
                                unfocusedTextColor = colors.text1,
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.borderStrong
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (options.size > 2) {
                            Surface(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { options.removeAt(idx) },
                                color = colors.surface2
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover opção", tint = colors.coral, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }

                if (options.size < 6) {
                    OutlinedButton(
                        onClick = { options.add("") },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.borderStrong),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Adicionar opção", color = colors.accentText)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Permitir várias respostas", style = MaterialTheme.typography.titleSmall, color = colors.text1)
                        Text("Participantes podem votar em mais de uma opção", style = MaterialTheme.typography.bodySmall, color = colors.text3)
                    }
                    Switch(
                        checked = allowMultiple,
                        onCheckedChange = { allowMultiple = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accent)
                    )
                }

                Button(
                    onClick = { onCreatePoll(question.trim(), validOptions, allowMultiple) },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isSending) "Enviando..." else "Enviar enquete", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun PollMessageContent(
    msg: ChatMessage,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    onVote: (optionIndex: Int) -> Unit
) {
    val colors = NovaTheme.colors
    val barBg = if (msg.fromMe) Color.White.copy(alpha = 0.16f) else colors.surface2
    val barFill = if (msg.fromMe) Color.White.copy(alpha = 0.34f) else colors.accent.copy(alpha = 0.28f)
    val selectedBorder = if (msg.fromMe) Color.White else colors.accent

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.Poll, contentDescription = null, tint = if (msg.fromMe) Color.White else colors.accentText, modifier = Modifier.size(16.dp))
            Text(
                text = if (msg.pollAllowMultiple) "ENQUETE · MÚLTIPLA ESCOLHA" else "ENQUETE · VOTO ÚNICO",
                style = MaterialTheme.typography.labelSmall,
                color = secondaryTextColor,
                letterSpacing = 0.6.sp
            )
        }

        Text(
            text = msg.text,
            style = MaterialTheme.typography.titleMedium,
            color = primaryTextColor,
            fontWeight = FontWeight.SemiBold
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            msg.pollOptions.forEach { opt ->
                val pct = (opt.fraction * 100f).roundToInt()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = barBg,
                    border = BorderStroke(
                        width = if (opt.votedByMe) 1.5.dp else 1.dp,
                        color = if (opt.votedByMe) selectedBorder else Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onVote(opt.index) }
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (opt.fraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(opt.fraction.coerceIn(0.04f, 1f))
                                    .matchParentSize()
                                    .background(barFill)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (opt.votedByMe) {
                                        if (msg.fromMe) Color.White else colors.accent
                                    } else {
                                        Color.Transparent
                                    },
                                    border = BorderStroke(1.5.dp, if (msg.fromMe) Color.White.copy(alpha = 0.8f) else colors.text3),
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    if (opt.votedByMe) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = "Selecionado",
                                                tint = if (msg.fromMe) colors.accent else Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = opt.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = primaryTextColor,
                                    fontWeight = if (opt.votedByMe) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (msg.pollTotalVotes > 0) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$pct% (${opt.voteCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = secondaryTextColor,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        val votesLabel = when (msg.pollTotalVotes) {
            0 -> "Toque em uma opção para votar"
            1 -> "1 pessoa votou"
            else -> "${msg.pollTotalVotes} pessoas votaram"
        }
        Text(text = votesLabel, style = MaterialTheme.typography.labelSmall, color = secondaryTextColor)
    }
}

@Composable
fun StarredMessagesDialog(
    items: List<StarredMessageItem>,
    onOpenChat: (conversationId: String) -> Unit,
    onCopyText: (String) -> Unit,
    onUnstar: (messageId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NovaTheme.colors
    var query by remember { mutableStateOf("") }
    val filtered = remember(items, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) items else items.filter {
            it.text.lowercase().contains(q) ||
                it.chatName.lowercase().contains(q) ||
                it.senderName.lowercase().contains(q)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(22.dp))
                        Text("Mensagens Favoritas (${items.size})", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    }
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (items.isNotEmpty()) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Buscar nas favoritas...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.text3, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.text1,
                            unfocusedTextColor = colors.text1,
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = if (items.isEmpty()) {
                            "Toque em qualquer mensagem no chat e clique na estrela ⭐ para salvá-la aqui."
                        } else {
                            "Nenhuma mensagem favorita encontrada para \"$query\"."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text3,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.messageId }) { item ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.surface2,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onDismiss()
                                        onOpenChat(item.conversationId)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${item.chatName} · ${item.senderName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accentText,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(item.timeLabel, style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                    }
                                    Text(
                                        text = item.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.text1,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.surface1,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onCopyText(item.text) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = colors.text2, modifier = Modifier.size(13.dp))
                                                Text("Copiar", style = MaterialTheme.typography.labelSmall, color = colors.text2)
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.coralSoft,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onUnstar(item.messageId) }
                                        ) {
                                            Text(
                                                text = "Remover",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.coral,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
    }
}
