package com.novachat.ui.components

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.novachat.calls.WebRtcUiState
import com.novachat.media.NovaMediaHelper
import com.novachat.model.ActiveCallOverlay
import com.novachat.model.AvatarStyle
import com.novachat.model.CallMediaType
import com.novachat.model.CallPhase
import com.novachat.ui.theme.NovaMotion
import com.novachat.ui.theme.NovaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.webrtc.EglBase
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoTrack

@Composable
fun RealCallOverlayView(
    call: ActiveCallOverlay,
    webRtcState: WebRtcUiState,
    onAcceptCall: () -> Unit,
    onDeclineCall: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleCamera: () -> Unit,
    onSwitchCamera: () -> Unit,
    onEndCall: () -> Unit
) {
    val context = LocalContext.current
    val reduced = NovaTheme.reducedMotion
    val isVideo = call.mediaType == CallMediaType.VIDEO
    val isIncomingRinging = call.phase == CallPhase.INCOMING_RINGING

    // Play native ringtone + vibration while incoming call is ringing
    DisposableEffect(isIncomingRinging, call.callId) {
        var ringtone: Ringtone? = null
        var vibrator: Vibrator? = null
        if (isIncomingRinging) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ringtone = RingtoneManager.getRingtone(context, uri)?.apply { play() }
            }
            runCatching {
                vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 500), 0))
            }
        }
        onDispose {
            runCatching { ringtone?.stop() }
            runCatching { vibrator?.cancel() }
        }
    }

    // Live connected duration timer
    var elapsedMs by remember(call.callId, call.connectedAtMs) { mutableLongStateOf(0L) }
    LaunchedEffect(call.phase, call.connectedAtMs) {
        if (call.phase == CallPhase.CONNECTED && call.connectedAtMs > 0L) {
            while (isActive) {
                elapsedMs = (System.currentTimeMillis() - call.connectedAtMs).coerceAtLeast(0L)
                delay(1000L)
            }
        }
    }

    val statusText = when (call.phase) {
        CallPhase.INCOMING_RINGING -> if (isVideo) "Chamada de vídeo recebida..." else "Chamada de voz recebida..."
        CallPhase.OUTGOING_RINGING -> "Chamando..."
        CallPhase.CONNECTING -> "Conectando..."
        CallPhase.CONNECTED -> "Conectado · ${NovaMediaHelper.formatDuration(elapsedMs)}"
    }

    val pulseTransition = rememberInfiniteTransition(label = "callPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (reduced) 1f else 1.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = NovaMotion.EmphasizedDecelerate),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = NovaMotion.EmphasizedDecelerate),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04060A))
    ) {
        // Fullscreen Remote Video Track when available
        if (isVideo && webRtcState.eglContext != null && webRtcState.remoteVideoTrack != null) {
            WebRtcVideoSurface(
                eglContext = webRtcState.eglContext,
                videoTrack = webRtcState.remoteVideoTrack,
                mirror = false,
                zOrderMediaOverlay = false,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle top/bottom gradient scrim for legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.65f),
                            0.3f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.80f)
                        )
                    )
            )
        }

        // Floating Local Self-Camera PiP Preview for Video Calls
        if (isVideo && !isIncomingRinging && call.cameraEnabled &&
            webRtcState.eglContext != null && webRtcState.localVideoTrack != null
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 64.dp, end = 16.dp)
                    .size(width = 108.dp, height = 152.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            ) {
                WebRtcVideoSurface(
                    eglContext = webRtcState.eglContext,
                    videoTrack = webRtcState.localVideoTrack,
                    mirror = webRtcState.isFrontCamera,
                    zOrderMediaOverlay = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 36.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "CHAMADA DE ${call.mediaType.label.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF8A95FF),
                    letterSpacing = 1.4.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = call.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (call.phase == CallPhase.CONNECTED) Color(0xFF34D399) else Color(0xFF9CA3AF)
                )
            }

            if (!isVideo || webRtcState.remoteVideoTrack == null) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(168.dp)) {
                    if (!reduced && call.phase != CallPhase.CONNECTED) {
                        Box(
                            modifier = Modifier
                                .size((118 * pulseScale).dp)
                                .clip(CircleShape)
                                .border(1.5.dp, Color(0xFF4F5BFF).copy(alpha = pulseAlpha), CircleShape)
                        )
                    }
                    AvatarBadge(avatar = call.avatar, size = 108.dp, cornerRadius = 32.dp)
                }
            } else {
                Spacer(Modifier.height(1.dp))
            }

            if (isIncomingRinging) {
                // Incoming Call: Decline & Accept
                Row(
                    horizontalArrangement = Arrangement.spacedBy(52.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable { onDeclineCall() },
                            color = Color(0xFFE11D48)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CallEnd, contentDescription = "Recusar chamada", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                        Text("Recusar", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable { onAcceptCall() },
                            color = Color(0xFF10B981)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                    contentDescription = "Atender chamada",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Text("Atender", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            } else {
                // Active / Outgoing Call Controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isVideo) {
                        CallControlCircle(
                            icon = Icons.Rounded.Cameraswitch,
                            contentDescription = "Virar câmera",
                            active = false,
                            onClick = onSwitchCamera
                        )
                        CallControlCircle(
                            icon = if (call.cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            contentDescription = if (call.cameraEnabled) "Desligar câmera" else "Ligar câmera",
                            active = !call.cameraEnabled,
                            onClick = onToggleCamera
                        )
                    }
                    CallControlCircle(
                        icon = if (call.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (call.muted) "Ativar microfone" else "Silenciar microfone",
                        active = call.muted,
                        onClick = onToggleMute
                    )
                    Surface(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .clickable { onEndCall() },
                        color = Color(0xFFE11D48)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CallEnd, contentDescription = "Encerrar chamada", tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                    }
                    CallControlCircle(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Viva-voz",
                        active = call.speakerOn,
                        onClick = onToggleSpeaker
                    )
                }
            }
        }
    }
}

@Composable
private fun CallControlCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        color = if (active) Color.White else Color.White.copy(alpha = 0.16f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) Color.Black else Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun WebRtcVideoSurface(
    eglContext: EglBase.Context,
    videoTrack: VideoTrack,
    mirror: Boolean,
    zOrderMediaOverlay: Boolean,
    modifier: Modifier = Modifier
) {
    var rendererRef by remember { mutableStateOf<SurfaceViewRenderer?>(null) }

    DisposableEffect(videoTrack) {
        onDispose {
            rendererRef?.let { r ->
                runCatching { videoTrack.removeSink(r) }
                runCatching { r.release() }
            }
            rendererRef = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            SurfaceViewRenderer(ctx).apply {
                init(eglContext, null)
                setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                setMirror(mirror)
                setEnableHardwareScaler(true)
                if (zOrderMediaOverlay) setZOrderMediaOverlay(true)
                videoTrack.addSink(this)
                rendererRef = this
            }
        },
        update = { view ->
            view.setMirror(mirror)
        }
    )
}

@Composable
fun IncomingMessageBanner(
    senderName: String?,
    preview: String?,
    avatar: AvatarStyle?,
    onOpenChat: () -> Unit,
    onMarkRead: () -> Unit,
    onQuickReply: (String) -> Unit,
    onPauseAutoDismiss: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NovaTheme.colors
    var replyOpen by remember(senderName, preview) { mutableStateOf(false) }
    var replyText by remember(senderName, preview) { mutableStateOf("") }

    AnimatedVisibility(
        visible = senderName != null && preview != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .clickable { onOpenChat() },
            shape = RoundedCornerShape(22.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong),
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "NovaChat · agora",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.text3
                        )
                        Text(
                            text = senderName.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text1,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = preview.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.text2,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    avatar?.let { AvatarBadge(avatar = it, size = 48.dp, cornerRadius = 24.dp) }
                }

                if (replyOpen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it.take(500) },
                            placeholder = { Text("Digite sua resposta...", style = MaterialTheme.typography.bodyMedium) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable(enabled = replyText.isNotBlank()) {
                                    val msg = replyText.trim()
                                    if (msg.isNotEmpty()) {
                                        replyText = ""
                                        replyOpen = false
                                        onQuickReply(msg)
                                    }
                                },
                            color = colors.accent
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Enviar resposta",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = "Responder",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accentText,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onPauseAutoDismiss()
                                        replyOpen = true
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                            Text(
                                text = "Marcar lido",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accentText,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onMarkRead() }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                            Text(
                                text = "Abrir",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.text2,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenChat() }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Fechar notificação",
                            tint = colors.text3,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable { onDismiss() }
                        )
                    }
                }
            }
        }
    }
}
