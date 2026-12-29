package com.novachat.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.CallMediaType
import com.novachat.model.ChatCategory
import com.novachat.model.ChatMessage
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.theme.NovaMotion
import com.novachat.ui.theme.NovaTheme

@Composable
fun ChatDetailScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenMedia: () -> Unit,
    onStartCall: (CallMediaType) -> Unit,
    onComposerChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onToggleMessageActions: (String) -> Unit,
    onReactMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onStartReply: (ChatMessage) -> Unit,
    onCancelReply: () -> Unit
) {
    val colors = NovaTheme.colors
    val reduced = NovaTheme.reducedMotion
    val chat = uiState.activeChat

    if (chat == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Carregando conversa...", style = MaterialTheme.typography.titleMedium, color = colors.text1)
        }
        return
    }

    val isGroup = chat.category == ChatCategory.GROUP
    val hasText = uiState.composerText.isNotBlank()
    val listState = rememberLazyListState()

    LaunchedEffect(chat.messages.size) {
        if (chat.messages.isNotEmpty()) {
            listState.animateScrollToItem(chat.messages.size)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Surface(color = colors.glass) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = colors.text1)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { if (isGroup) onOpenGroup(chat.id) else onOpenMedia() }
                            .padding(vertical = 2.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AvatarBadge(
                            avatar = chat.avatar,
                            size = 38.dp,
                            cornerRadius = 12.dp,
                            showOnlineDot = chat.online,
                            onlineDotBorderColor = colors.surface1
                        )
                        Column {
                            Text(chat.name, style = MaterialTheme.typography.titleMedium, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = when {
                                    chat.membersLabel != null -> chat.membersLabel
                                    chat.online -> "online agora"
                                    else -> "tempo real"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (chat.online) colors.online else colors.text3
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(
                        modifier = Modifier.size(38.dp).clip(CircleShape).clickable { onStartCall(CallMediaType.VOICE) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Chamada de voz", tint = colors.text2, modifier = Modifier.size(20.dp))
                    }
                    Box(
                        modifier = Modifier.size(38.dp).clip(CircleShape).clickable { onStartCall(CallMediaType.VIDEO) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = "Chamada de vídeo", tint = colors.text2, modifier = Modifier.size(21.dp))
                    }
                    Box(
                        modifier = Modifier.size(38.dp).clip(CircleShape).clickable { onOpenMedia() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Mídia", tint = colors.text2, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }
        HorizontalDivider(color = colors.border)

        // Messages Canvas
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 18.dp.toPx()
                var x = step / 2f
                while (x < size.width) {
                    var y = step / 2f
                    while (y < size.height) {
                        drawCircle(color = colors.dotGrid, radius = 1.2.dp.toPx(), center = Offset(x, y))
                        y += step
                    }
                    x += step
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (chat.messages.isEmpty()) {
                    item(key = "empty_msgs") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.surface1,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text(
                                    text = "Envie a primeira mensagem segura para ${chat.name}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.text2,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                } else {
                    item(key = "e2e_badge") {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surface1,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text(
                                    text = "Sincronizado via Firestore com controle de acesso",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.text3,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    itemsIndexed(chat.messages, key = { _, m -> m.id }) { idx, msg ->
                        val prev = chat.messages.getOrNull(idx - 1)
                        val samePrev = prev != null && prev.fromMe == msg.fromMe && prev.senderName == msg.senderName
                        val shape = if (msg.fromMe) {
                            RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = if (samePrev) 6.dp else 20.dp,
                                bottomEnd = 6.dp,
                                bottomStart = 20.dp
                            )
                        } else {
                            RoundedCornerShape(
                                topStart = if (samePrev) 6.dp else 20.dp,
                                topEnd = 20.dp,
                                bottomEnd = 20.dp,
                                bottomStart = 6.dp
                            )
                        }

                        val showActions = uiState.activeReactionMessageId == msg.id

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (samePrev) 1.dp else 7.dp),
                            horizontalAlignment = if (msg.fromMe) Alignment.End else Alignment.Start
                        ) {
                            if (showActions) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surface1,
                                    border = BorderStroke(1.dp, colors.borderStrong),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        listOf("❤️", "🔥", "😂", "👍").forEach { emoji ->
                                            Text(
                                                text = emoji,
                                                fontSize = 16.sp,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { onReactMessage(msg.id, emoji) }
                                                    .padding(4.dp)
                                            )
                                        }
                                        Box(Modifier.width(1.dp).height(16.dp).background(colors.borderStrong))
                                        Text(
                                            text = "Responder",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accentText,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { onStartReply(msg) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                        if (msg.fromMe) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Apagar mensagem",
                                                tint = colors.coral,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onDeleteMessage(msg.id) }
                                                    .padding(2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Box {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 290.dp)
                                        .clip(shape)
                                        .then(
                                            if (msg.fromMe) {
                                                Modifier.background(
                                                    Brush.linearGradient(listOf(colors.sentBubbleStart, colors.sentBubbleEnd))
                                                )
                                            } else {
                                                Modifier
                                                    .background(colors.recvBubble)
                                                    .border(1.dp, colors.border, shape)
                                            }
                                        )
                                        .clickable { onToggleMessageActions(msg.id) }
                                ) {
                                    Column {
                                        if (msg.senderName != null && !samePrev) {
                                            Text(
                                                text = msg.senderName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.accentText,
                                                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp)
                                            )
                                        }

                                        msg.replyTo?.let { ref ->
                                            Row(
                                                modifier = Modifier
                                                    .padding(start = 10.dp, end = 10.dp, top = 8.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color.Black.copy(alpha = 0.18f))
                                                    .padding(8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    Modifier
                                                        .width(3.dp)
                                                        .height(28.dp)
                                                        .clip(CircleShape)
                                                        .background(if (msg.fromMe) Color.White else colors.accent)
                                                )
                                                Column {
                                                    Text(ref.senderName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = if (msg.fromMe) Color.White else colors.text1)
                                                    Text(ref.preview, style = MaterialTheme.typography.labelSmall, color = if (msg.fromMe) Color.White.copy(alpha = 0.8f) else colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }

                                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = if (msg.fromMe) Color.White else colors.text1
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Row(
                                                modifier = Modifier.align(Alignment.End),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = msg.time,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (msg.fromMe) Color.White.copy(alpha = 0.8f) else colors.text3
                                                )
                                                if (msg.fromMe) {
                                                    Icon(
                                                        Icons.Rounded.DoneAll,
                                                        contentDescription = "Enviada",
                                                        tint = colors.online,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (msg.reaction != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surface1,
                                        border = BorderStroke(1.dp, colors.borderStrong),
                                        modifier = Modifier
                                            .align(if (msg.fromMe) Alignment.BottomStart else Alignment.BottomEnd)
                                            .padding(top = 4.dp)
                                    ) {
                                        Text(msg.reaction, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reply Banner
        uiState.replyingTo?.let { ref ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = colors.surface1,
                border = BorderStroke(1.dp, colors.borderStrong)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.width(3.dp).height(30.dp).clip(CircleShape).background(colors.accent))
                        Column {
                            Text("Respondendo a ${ref.senderName}", style = MaterialTheme.typography.labelSmall, color = colors.accentText, fontWeight = FontWeight.SemiBold)
                            Text(ref.preview, style = MaterialTheme.typography.bodyMedium, color = colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Cancelar resposta",
                        tint = colors.text3,
                        modifier = Modifier.size(20.dp).clickable { onCancelReply() }
                    )
                }
            }
        }

        // Floating Pill Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = CircleShape,
                color = colors.surface1,
                border = BorderStroke(1.dp, colors.borderStrong)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (uiState.composerText.isEmpty()) {
                        Text("Mensagem...", style = MaterialTheme.typography.bodyLarge, color = colors.text3)
                    }
                    BasicTextField(
                        value = uiState.composerText,
                        onValueChange = onComposerChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.text1),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onSendMessage() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .clickable(enabled = hasText && !uiState.sendingMessage) { onSendMessage() },
                color = if (hasText) colors.accent else colors.surface2
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = uiState.sendingMessage,
                        transitionSpec = {
                            (fadeIn(NovaMotion.fastTween(reduced)) + scaleIn(NovaMotion.fastTween(reduced), initialScale = 0.85f))
                                .togetherWith(fadeOut(NovaMotion.fastTween(reduced)) + scaleOut(NovaMotion.fastTween(reduced), targetScale = 0.85f))
                        },
                        label = "sendState"
                    ) { loading ->
                        if (loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Enviar mensagem",
                                tint = if (hasText) Color.White else colors.text3,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
