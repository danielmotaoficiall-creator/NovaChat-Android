package com.novachat.ui.components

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.ActiveCallOverlay
import com.novachat.model.ArtKind
import com.novachat.model.AvatarStyle
import com.novachat.model.LightboxMedia
import com.novachat.model.StoryItem
import com.novachat.model.UserPresence
import com.novachat.ui.theme.NovaMotion
import com.novachat.ui.theme.NovaTheme

@Composable
fun presenceDotColor(presence: UserPresence): Color {
    val colors = NovaTheme.colors
    return when (presence) {
        UserPresence.ONLINE -> colors.online
        UserPresence.BUSY -> colors.coral
        UserPresence.UNAVAILABLE -> colors.amber
        UserPresence.OFFLINE -> colors.text3
    }
}

@Composable
fun NovaBrandMark(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val accent = NovaTheme.colors.accent
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.30f))
            .background(accent),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.68f)) {
            val w = this.size.width
            val h = this.size.height
            val bubble = Path().apply {
                moveTo(w * 0.14f, h * 0.50f)
                cubicTo(w * 0.14f, h * 0.22f, w * 0.33f, h * 0.10f, w * 0.53f, h * 0.10f)
                cubicTo(w * 0.77f, h * 0.10f, w * 0.90f, h * 0.25f, w * 0.90f, h * 0.50f)
                cubicTo(w * 0.90f, h * 0.75f, w * 0.74f, h * 0.89f, w * 0.53f, h * 0.89f)
                lineTo(w * 0.22f, h * 0.89f)
                quadraticTo(w * 0.14f, h * 0.89f, w * 0.14f, h * 0.81f)
                close()
            }
            drawPath(
                path = bubble,
                color = Color.White,
                style = Stroke(width = w * 0.11f)
            )
            val spark = Path().apply {
                moveTo(w * 0.53f, h * 0.30f)
                lineTo(w * 0.59f, h * 0.44f)
                lineTo(w * 0.73f, h * 0.50f)
                lineTo(w * 0.59f, h * 0.56f)
                lineTo(w * 0.53f, h * 0.70f)
                lineTo(w * 0.47f, h * 0.56f)
                lineTo(w * 0.33f, h * 0.50f)
                lineTo(w * 0.47f, h * 0.44f)
                close()
            }
            drawPath(path = spark, color = Color.White)
        }
    }
}

@Composable
fun AvatarBadge(
    avatar: AvatarStyle,
    size: Dp = 48.dp,
    cornerRadius: Dp = size / 2,
    showOnlineDot: Boolean = false,
    presence: UserPresence? = null,
    onlineDotBorderColor: Color = NovaTheme.colors.canvas,
    modifier: Modifier = Modifier
) {
    val colors = NovaTheme.colors
    val photoBitmap = rememberDecodedBitmap(
        cacheKey = "av_${avatar.initials}_${avatar.photoBytes?.contentHashCode() ?: 0}",
        bytes = avatar.photoBytes
    )
    val resolvedDotColor: Color? = when {
        presence != null && presence != UserPresence.OFFLINE -> presenceDotColor(presence)
        presence == null && showOnlineDot -> colors.online
        else -> null
    }
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    Brush.linearGradient(
                        listOf(Color(avatar.startColorHex), Color(avatar.endColorHex))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (photoBitmap != null) {
                Image(
                    bitmap = photoBitmap,
                    contentDescription = "Foto de perfil",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = avatar.initials,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (size.value * 0.34f).sp
                )
            }
        }
        if (resolvedDotColor != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(onlineDotBorderColor)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(resolvedDotColor)
            )
        }
    }
}

@Composable
fun EditorialArtCanvas(
    kind: ArtKind,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (kind) {
            ArtKind.AURORA -> {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color(0xFF041C2C), Color(0xFF064E3B), Color(0xFF0F766E), Color(0xFF1E1B4B)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0x8834D399), Color.Transparent)),
                    radius = w * 0.65f,
                    center = Offset(w * 0.22f, h * 0.28f)
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0x8838BDF8), Color.Transparent)),
                    radius = w * 0.7f,
                    center = Offset(w * 0.85f, h * 0.65f)
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0x66A78BFA), Color.Transparent)),
                    radius = w * 0.5f,
                    center = Offset(w * 0.5f, h * 0.85f)
                )
            }
            ArtKind.NEON_PULSE -> {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color(0xFF0B061F), Color(0xFF3B0764), Color(0xFF701A75), Color(0xFF1E1B4B))
                    )
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xAAEC4899), Color.Transparent)),
                    radius = w * 0.62f,
                    center = Offset(w * 0.78f, h * 0.24f)
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xAA6366F1), Color.Transparent)),
                    radius = w * 0.65f,
                    center = Offset(w * 0.18f, h * 0.74f)
                )
                drawCircle(
                    color = Color(0x33FFFFFF),
                    radius = w * 0.34f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = 2.5f)
                )
            }
            ArtKind.OBSIDIAN_GOLD -> {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color(0xFF09090B), Color(0xFF1C1917), Color(0xFF422006), Color(0xFF0C0A09))
                    )
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0x99F59E0B), Color.Transparent)),
                    radius = w * 0.68f,
                    center = Offset(w * 0.82f, h * 0.22f)
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0x55FDE68A), Color.Transparent)),
                    radius = w * 0.45f,
                    center = Offset(w * 0.18f, h * 0.78f)
                )
                drawLine(
                    color = Color(0x44FBBF24),
                    start = Offset(0f, h * 0.3f),
                    end = Offset(w, h * 0.12f),
                    strokeWidth = 2f
                )
                drawLine(
                    color = Color(0x33FBBF24),
                    start = Offset(0f, h * 0.88f),
                    end = Offset(w, h * 0.70f),
                    strokeWidth = 2f
                )
            }
            ArtKind.CRIMSON_VELVET -> {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color(0xFF1F0610), Color(0xFF881337), Color(0xFFBE123C), Color(0xFF2D0A1B))
                    )
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0x99FB7185), Color.Transparent)),
                    radius = w * 0.65f,
                    center = Offset(w * 0.28f, h * 0.32f)
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0x66F97316), Color.Transparent)),
                    radius = w * 0.55f,
                    center = Offset(w * 0.8f, h * 0.78f)
                )
            }
            ArtKind.MIDNIGHT_OCEAN -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF020617), Color(0xFF0C4A6E), Color(0xFF0369A1), Color(0xFF082F49))
                    )
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0x8822D3EE), Color.Transparent)),
                    radius = w * 0.60f,
                    center = Offset(w * 0.5f, h * 0.38f)
                )
                val wave = Path().apply {
                    moveTo(0f, h * 0.72f)
                    cubicTo(w * 0.3f, h * 0.62f, w * 0.7f, h * 0.82f, w, h * 0.70f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(wave, Color(0x550F172A))
            }
            ArtKind.EMERALD_GLASS -> {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color(0xFF022C22), Color(0xFF065F46), Color(0xFF10B981), Color(0xFF064E3B))
                    )
                )
                drawRoundRect(
                    color = Color(0x22FFFFFF),
                    topLeft = Offset(w * 0.12f, h * 0.16f),
                    size = Size(w * 0.76f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.10f)
                )
                drawRoundRect(
                    color = Color(0x38FFFFFF),
                    topLeft = Offset(w * 0.12f, h * 0.16f),
                    size = Size(w * 0.76f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.10f),
                    style = Stroke(width = 2f)
                )
            }
            ArtKind.RETRO_SYNTH -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0F0524), Color(0xFF4C1D95), Color(0xFFDB2777), Color(0xFFF59E0B))
                    )
                )
                drawCircle(
                    Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF97316), Color(0xFFEC4899))),
                    radius = w * 0.24f,
                    center = Offset(w * 0.5f, h * 0.54f)
                )
                drawRect(Color(0xD90F0524), topLeft = Offset(0f, h * 0.62f), size = Size(w, h * 0.38f))
                for (i in 1..5) {
                    val y = h * (0.62f + i * 0.07f)
                    drawLine(Color(0x55EC4899), Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
                }
            }
            ArtKind.PEACH_DREAM -> {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color(0xFF9A3412), Color(0xFFEA580C), Color(0xFFFB7185), Color(0xFFF43F5E))
                    )
                )
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xAAFED7AA), Color.Transparent)),
                    radius = w * 0.62f,
                    center = Offset(w * 0.25f, h * 0.25f)
                )
            }
            ArtKind.SUNSET -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1E1B4B), Color(0xFFC2410C), Color(0xFFF59E0B), Color(0xFF1E293B))
                    )
                )
                drawCircle(Color(0xFFFDE68A), radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.6f))
                drawRect(Color(0xC70F172A), topLeft = Offset(0f, h * 0.66f), size = Size(w, h * 0.34f))
            }
            ArtKind.MOUNTAIN -> {
                drawRect(
                    Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF38BDF8)))
                )
                val p1 = Path().apply {
                    moveTo(0f, h); lineTo(w * 0.38f, h * 0.38f); lineTo(w * 0.78f, h); close()
                }
                val p2 = Path().apply {
                    moveTo(w * 0.30f, h); lineTo(w * 0.68f, h * 0.28f); lineTo(w, h); close()
                }
                drawPath(p1, Color(0xFF1E293B))
                drawPath(p2, Color(0xFF0F172A))
            }
            ArtKind.CITY -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF312E81), Color(0xFF0F172A))))
                drawRoundRect(Color(0xFF1E293B), Offset(w * 0.10f, h * 0.42f), Size(w * 0.16f, h * 0.58f), CornerRadius(6f))
                drawRoundRect(Color(0xFF334155), Offset(w * 0.30f, h * 0.24f), Size(w * 0.20f, h * 0.76f), CornerRadius(6f))
                drawRoundRect(Color(0xFF1E293B), Offset(w * 0.54f, h * 0.36f), Size(w * 0.18f, h * 0.64f), CornerRadius(6f))
                drawRoundRect(Color(0xFF0F172A), Offset(w * 0.76f, h * 0.50f), Size(w * 0.16f, h * 0.50f), CornerRadius(6f))
            }
            ArtKind.LAKE -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF0F172A))))
                drawRect(Color(0xFF134E4A), Offset(0f, h * 0.50f), Size(w, h * 0.15f))
                drawRect(Color(0xBA082F49), Offset(0f, h * 0.63f), Size(w, h * 0.37f))
            }
            ArtKind.STUDIO -> {
                drawRect(Color(0xFF11131A))
                drawCircle(Color(0x383B47E0), radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.5f))
                drawRoundRect(
                    color = Color(0xB38A95FF),
                    topLeft = Offset(w * 0.24f, h * 0.24f),
                    size = Size(w * 0.52f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.12f),
                    style = Stroke(width = 3f)
                )
                drawCircle(Color(0xFF4F5BFF), radius = w * 0.12f, center = Offset(w * 0.5f, h * 0.5f))
            }
            ArtKind.NIGHT -> {
                drawRect(Color(0xFF090A0E))
                drawCircle(Color(0xE6E2E8F0), radius = w * 0.09f, center = Offset(w * 0.74f, h * 0.26f))
                drawRect(Color(0xFF171A24), Offset(0f, h * 0.70f), Size(w, h * 0.30f))
                drawCircle(Color.White, radius = 3f, center = Offset(w * 0.22f, h * 0.22f))
                drawCircle(Color(0xFF8A95FF), radius = 3.5f, center = Offset(w * 0.38f, h * 0.36f))
            }
        }
    }
}

enum class MainNavTab(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val idleIcon: ImageVector
) {
    CHATS("chats", "Conversas", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    CALLS("calls", "Chamadas", Icons.Rounded.Call, Icons.Outlined.Call),
    CONTACTS("contacts", "Contatos", Icons.Rounded.Groups, Icons.Outlined.Groups),
    PROFILE("profile", "Você", Icons.Rounded.Person, Icons.Outlined.PersonOutline)
}

@Composable
fun FloatingPillBottomBar(
    currentRoute: String,
    unreadCount: Int,
    onSelectTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NovaTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = colors.glass,
            border = BorderStroke(1.dp, colors.borderStrong),
            shadowElevation = if (colors.isDark) 12.dp else 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainNavTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) colors.accentSoft else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 7.dp)
                            .semantics { contentDescription = tab.label },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box {
                            Icon(
                                imageVector = if (selected) tab.activeIcon else tab.idleIcon,
                                contentDescription = null,
                                tint = if (selected) colors.accentText else colors.text2,
                                modifier = Modifier.size(21.dp)
                            )
                            if (tab == MainNavTab.CHATS && unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) colors.accentText else colors.text2
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingToastBanner(
    message: String?,
    modifier: Modifier = Modifier
) {
    val colors = NovaTheme.colors
    val reduced = NovaTheme.reducedMotion
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(NovaMotion.fastTween(reduced)) + slideInVertically(NovaMotion.standardTween(reduced)) { -it },
        exit = fadeOut(NovaMotion.fastTween(reduced)) + slideOutVertically(NovaMotion.fastTween(reduced)) { -it },
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 12.dp, start = 16.dp, end = 16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface3,
            border = BorderStroke(1.dp, colors.borderStrong),
            shadowElevation = 10.dp
        ) {
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.text1,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
fun QrCodeOverlay(
    handle: String,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    val colors = NovaTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable { onDismiss() }
            .padding(14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(28.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.borderStrong)
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("QR de Contato", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                        Text("@$handle · Escaneie para conversar", style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                    }
                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() },
                        color = colors.surface2
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = colors.text2, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .size(196.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cell = size.width / 11f
                        val ink = Color(0xFF111318)
                        val accent = Color(0xFF3B47E0)
                        // 3 Finder squares
                        listOf(Offset(0f, 0f), Offset(8 * cell, 0f), Offset(0f, 8 * cell)).forEachIndexed { idx, pos ->
                            drawRoundRect(ink, pos, Size(3 * cell, 3 * cell), CornerRadius(cell * 0.4f), style = Stroke(cell * 0.45f))
                            drawRoundRect(if (idx == 0) accent else ink, Offset(pos.x + cell * 0.85f, pos.y + cell * 0.85f), Size(cell * 1.3f, cell * 1.3f), CornerRadius(cell * 0.25f))
                        }
                        // Deterministic geometric pattern
                        val dots = listOf(
                            4 to 0, 5 to 1, 6 to 0, 4 to 2, 6 to 2,
                            0 to 4, 2 to 4, 4 to 4, 5 to 4, 6 to 4, 8 to 4, 10 to 4,
                            1 to 5, 5 to 5, 9 to 5, 4 to 6, 6 to 6, 8 to 6, 10 to 6,
                            4 to 8, 6 to 8, 8 to 8, 9 to 9, 5 to 10, 7 to 10, 10 to 10
                        )
                        dots.forEach { (cx, cy) ->
                            val isCenter = cx == 5 && cy == 5
                            drawRoundRect(
                                color = if (isCenter) accent else ink,
                                topLeft = Offset(cx * cell, cy * cell),
                                size = Size(cell * 0.85f, cell * 0.85f),
                                cornerRadius = CornerRadius(cell * 0.2f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onShare,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text("Compartilhar QR", fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun CallOverlayView(
    call: ActiveCallOverlay,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onEndCall: () -> Unit
) {
    val reduced = NovaTheme.reducedMotion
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5000000))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 44.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "CHAMADA DE ${call.mediaType.label.uppercase()} · CRIPTOGRAFADA",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF8A95FF),
                letterSpacing = 1.4.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(text = call.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text(text = "Chamando...", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF8B949E))
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(168.dp)) {
            if (!reduced) {
                Box(
                    modifier = Modifier
                        .size((118 * pulseScale).dp)
                        .clip(CircleShape)
                        .border(1.5.dp, Color(0xFF4F5BFF).copy(alpha = pulseAlpha), CircleShape)
                )
            }
            AvatarBadge(avatar = call.avatar, size = 108.dp, cornerRadius = 32.dp)
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .clickable { onToggleMute() },
                color = if (call.muted) Color.White else Color.White.copy(alpha = 0.14f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (call.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = "Silenciar microfone",
                        tint = if (call.muted) Color.Black else Color.White
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .clickable { onEndCall() },
                color = Color(0xFFE11D48)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "Encerrar chamada", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
            Surface(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .clickable { onToggleSpeaker() },
                color = if (call.speakerOn) Color.White else Color.White.copy(alpha = 0.14f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Viva-voz",
                        tint = if (call.speakerOn) Color.Black else Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun StoryViewerOverlay(
    stories: List<StoryItem>,
    activeIndex: Int,
    loadingMediaStatusId: String? = null,
    onStep: (Int) -> Unit,
    onClose: () -> Unit,
    onReply: (String) -> Unit,
    onDelete: (String) -> Unit = {},
    onDownloadStatusMedia: (statusId: String, chunkCount: Int, onResult: (ByteArray) -> Unit) -> Unit = { _, _, _ -> }
) {
    val story = stories.getOrNull(activeIndex) ?: return
    val context = androidx.compose.ui.platform.LocalContext.current
    var replyText by remember(activeIndex) { mutableStateOf("") }
    var showViewersSheet by remember(activeIndex) { mutableStateOf(false) }
    var videoFilePath by remember(story.id) { mutableStateOf<String?>(null) }
    var isVideoMuted by remember { mutableStateOf(false) }

    // Prepare video file for inline playback when viewing a VIDEO story
    androidx.compose.runtime.LaunchedEffect(story.id, story.mediaType) {
        if (story.mediaType == com.novachat.model.StatusMediaType.VIDEO) {
            val cached = com.novachat.media.NovaMediaHelper.getCachedFile(
                context, "st_${story.id}", "status_${story.id}.mp4", story.mediaMime ?: "video/mp4"
            )
            if (cached != null) {
                videoFilePath = cached.absolutePath
            } else {
                val inlineBytes = story.mediaBytes
                if (inlineBytes != null && inlineBytes.isNotEmpty()) {
                    val file = com.novachat.media.NovaMediaHelper.cacheFile(
                        context, "st_${story.id}", "status_${story.id}.mp4", story.mediaMime ?: "video/mp4", inlineBytes
                    )
                    videoFilePath = file.absolutePath
                } else {
                    onDownloadStatusMedia(story.id, story.mediaChunkCount) { downloaded ->
                        val file = com.novachat.media.NovaMediaHelper.cacheFile(
                            context, "st_${story.id}", "status_${story.id}.mp4", story.mediaMime ?: "video/mp4", downloaded
                        )
                        videoFilePath = file.absolutePath
                    }
                }
            }
        } else {
            videoFilePath = null
        }
    }

    val mediaBitmap = rememberDecodedBitmap(
        cacheKey = "story_view_${story.id}_${story.mediaBytes?.size}_${story.mediaThumbBytes?.size}",
        bytes = when (story.mediaType) {
            com.novachat.model.StatusMediaType.IMAGE -> story.mediaBytes
            com.novachat.model.StatusMediaType.VIDEO -> story.mediaThumbBytes
            com.novachat.model.StatusMediaType.TEXT -> null
        }
    )

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        when (story.mediaType) {
            com.novachat.model.StatusMediaType.TEXT -> {
                EditorialArtCanvas(kind = story.art, modifier = Modifier.fillMaxSize())
            }
            com.novachat.model.StatusMediaType.IMAGE -> {
                if (mediaBitmap != null) {
                    androidx.compose.foundation.Image(
                        bitmap = mediaBitmap,
                        contentDescription = story.caption,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    EditorialArtCanvas(kind = story.art, modifier = Modifier.fillMaxSize())
                }
            }
            com.novachat.model.StatusMediaType.VIDEO -> {
                val path = videoFilePath
                if (path != null) {
                    androidx.compose.runtime.key(story.id, path) {
                        StatusVideoPlayer(
                            filePath = path,
                            isMuted = isVideoMuted,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else if (mediaBitmap != null) {
                    androidx.compose.foundation.Image(
                        bitmap = mediaBitmap,
                        contentDescription = story.caption,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    EditorialArtCanvas(kind = story.art, modifier = Modifier.fillMaxSize())
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.60f),
                        0.26f to Color.Black.copy(alpha = 0.06f),
                        0.72f to Color.Black.copy(alpha = 0.14f),
                        1f to Color.Black.copy(alpha = 0.82f)
                    )
                )
        )

        // Tap navigation zones (disabled while viewers sheet is open)
        if (!showViewersSheet) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight().clickable { onStep(-1) })
                Box(modifier = Modifier.weight(2f).fillMaxHeight().clickable { onStep(1) })
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val authorStories = stories.filter { it.authorUid == story.authorUid }
                val authorPos = authorStories.indexOfFirst { it.id == story.id }.coerceAtLeast(0)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                    authorStories.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(if (idx <= authorPos) Color.White else Color.White.copy(alpha = 0.28f))
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AvatarBadge(avatar = story.avatar, size = 38.dp, cornerRadius = 19.dp)
                        Column {
                            Text(story.authorName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            val meta = when (story.mediaType) {
                                com.novachat.model.StatusMediaType.IMAGE -> "${story.timeLabel} · Foto"
                                com.novachat.model.StatusMediaType.VIDEO -> "${story.timeLabel} · Vídeo ${com.novachat.media.NovaMediaHelper.formatDuration(story.mediaDurationMs)}"
                                com.novachat.model.StatusMediaType.TEXT -> "${story.timeLabel} · ${story.fontStyle.label}"
                            }
                            Text(meta, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (story.mediaType == com.novachat.model.StatusMediaType.VIDEO) {
                            Surface(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val nextMuted = !isVideoMuted
                                        isVideoMuted = nextMuted
                                        if (!nextMuted) {
                                            val am = context.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
                                            if (am != null && am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) == 0) {
                                                runCatching {
                                                    am.adjustStreamVolume(
                                                        android.media.AudioManager.STREAM_MUSIC,
                                                        android.media.AudioManager.ADJUST_SAME,
                                                        android.media.AudioManager.FLAG_SHOW_UI
                                                    )
                                                }
                                            }
                                        }
                                    },
                                color = Color.Black.copy(alpha = 0.45f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isVideoMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = if (isVideoMuted) "Ativar som" else "Silenciar vídeo",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (story.isMine) {
                            Surface(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onDelete(story.id) },
                                color = Color.Black.copy(alpha = 0.45f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        androidx.compose.material.icons.Icons.Rounded.DeleteOutline,
                                        contentDescription = "Apagar momento",
                                        tint = Color(0xFFFB7185),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { onClose() },
                            color = Color.Black.copy(alpha = 0.45f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fechar momento", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Center Content: Styled text (TEXT mode) OR Video loading spinner OR bottom media caption
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentAlignment = if (story.mediaType == com.novachat.model.StatusMediaType.TEXT) Alignment.Center else Alignment.BottomCenter
            ) {
                when (story.mediaType) {
                    com.novachat.model.StatusMediaType.TEXT -> {
                        StatusStyledTextBox(
                            text = story.caption,
                            fontStyle = story.fontStyle,
                            textAlign = story.textAlign,
                            textSize = story.textSize,
                            textHighlight = story.textHighlight
                        )
                    }
                    com.novachat.model.StatusMediaType.IMAGE, com.novachat.model.StatusMediaType.VIDEO -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (story.mediaType == com.novachat.model.StatusMediaType.VIDEO && loadingMediaStatusId == story.id) {
                                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.6f)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        androidx.compose.material3.CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text("Carregando vídeo...", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                    }
                                }
                            }
                            val displayCaption = story.caption.takeIf {
                                it.isNotBlank() && it != "📷 Foto" && it != "🎬 Vídeo"
                            }
                            if (displayCaption != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.Black.copy(alpha = 0.56f),
                                    modifier = Modifier.padding(bottom = 12.dp)
                                ) {
                                    Text(
                                        text = displayCaption,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Footer: Viewers pill (for my stories) OR Quick reactions + Reply input (for others)
            if (story.isMine) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.58f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showViewersSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val countLabel = when (story.viewers.size) {
                                0 -> "Nenhuma visualização ainda"
                                1 -> "👁 1 visualização"
                                else -> "👁 ${story.viewers.size} visualizações"
                            }
                            Text(
                                text = countLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf("❤️", "🔥", "😂", "👏", "😮").forEach { emoji ->
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { onReply(emoji) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = emoji, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (replyText.isEmpty()) {
                                Text("Responder a ${story.authorName.substringBefore(" ")}...", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.72f))
                            }
                            BasicTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                cursorBrush = SolidColor(Color.White),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (replyText.isNotBlank()) {
                                        onReply(replyText)
                                        replyText = ""
                                    }
                                },
                            color = Color(0xFF4F5BFF)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar resposta", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }

        // Owner Viewers Sheet Overlay
        if (showViewersSheet && story.isMine) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable { showViewersSheet = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    color = NovaTheme.colors.surface1,
                    border = BorderStroke(1.dp, NovaTheme.colors.borderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Visualizado por (${story.viewers.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = NovaTheme.colors.text1
                            )
                            Surface(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable { showViewersSheet = false },
                                color = NovaTheme.colors.surface2
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = NovaTheme.colors.text2, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        if (story.viewers.isEmpty()) {
                            Text(
                                text = "Assim que seus contatos abrirem este status, eles aparecerão aqui com o horário.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NovaTheme.colors.text3,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            androidx.compose.foundation.lazy.LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(story.viewers.size) { idx ->
                                    val viewer = story.viewers[idx]
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            AvatarBadge(avatar = viewer.avatar, size = 38.dp, cornerRadius = 19.dp)
                                            Text(
                                                text = viewer.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = NovaTheme.colors.text1,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = viewer.timeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NovaTheme.colors.text3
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

@Composable
fun LightboxOverlayView(
    media: LightboxMedia,
    onClose: () -> Unit,
    onAction: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable { onClose() }
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(media.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(media.subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.68f))
            }
            Surface(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable { onClose() },
                color = Color.White.copy(alpha = 0.12f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            val bitmap = rememberDecodedBitmap("lb_${media.title}_${media.subtitle}", media.imageBytes)
            if (bitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = bitmap,
                    contentDescription = media.title,
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                EditorialArtCanvas(kind = media.art, modifier = Modifier.fillMaxSize())
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        ) {
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onClose() },
                color = Color.White.copy(alpha = 0.14f)
            ) {
                Text("Fechar", color = Color.White, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp))
            }
        }
    }
}

@Composable
private fun StatusVideoPlayer(
    filePath: String,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val currentMuted by androidx.compose.runtime.rememberUpdatedState(isMuted)
    val playerHolder = remember(filePath) { arrayOfNulls<android.media.MediaPlayer>(1) }
    val surfaceHolder = remember(filePath) { arrayOfNulls<android.view.Surface>(1) }
    val releasedFlag = remember(filePath) { booleanArrayOf(false) }
    val preparedFlag = remember(filePath) { booleanArrayOf(false) }

    val audioManager = remember(context) {
        context.applicationContext.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
    }
    val audioAttributes = remember {
        android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MOVIE)
            .build()
    }
    val focusRequest = remember(filePath) {
        android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(audioAttributes)
            .setAcceptsDelayedFocusGain(true)
            .setOnAudioFocusChangeListener { change ->
                val mp = playerHolder[0] ?: return@setOnAudioFocusChangeListener
                when (change) {
                    android.media.AudioManager.AUDIOFOCUS_LOSS,
                    android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> runCatching {
                        if (mp.isPlaying) mp.pause()
                    }
                    android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> runCatching {
                        if (!currentMuted) mp.setVolume(0.25f, 0.25f)
                    }
                    android.media.AudioManager.AUDIOFOCUS_GAIN -> runCatching {
                        val vol = if (currentMuted) 0f else 1f
                        mp.setVolume(vol, vol)
                        if (preparedFlag[0] && !mp.isPlaying) mp.start()
                    }
                }
            }
            .build()
    }

    fun releasePlayback() {
        releasedFlag[0] = true
        preparedFlag[0] = false
        playerHolder[0]?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        playerHolder[0] = null
        surfaceHolder[0]?.let { s -> runCatching { s.release() } }
        surfaceHolder[0] = null
        runCatching { audioManager?.abandonAudioFocusRequest(focusRequest) }
    }

    androidx.compose.runtime.LaunchedEffect(isMuted) {
        val mp = playerHolder[0]
        if (mp != null && preparedFlag[0]) {
            val vol = if (isMuted) 0f else 1f
            runCatching { mp.setVolume(vol, vol) }
        }
    }

    androidx.compose.runtime.DisposableEffect(filePath) {
        onDispose { releasePlayback() }
    }

    androidx.compose.ui.viewinterop.AndroidView(
        factory = { ctx ->
            android.view.TextureView(ctx).apply {
                val tv = this
                isOpaque = false
                fun startWithTexture(st: android.graphics.SurfaceTexture) {
                    if (releasedFlag[0] || playerHolder[0] != null) return
                    val surface = android.view.Surface(st)
                    surfaceHolder[0] = surface
                    runCatching {
                        audioManager?.let { am ->
                            if (am.mode == android.media.AudioManager.MODE_IN_COMMUNICATION) {
                                am.mode = android.media.AudioManager.MODE_NORMAL
                            }
                            am.requestAudioFocus(focusRequest)
                        }
                        val mp = android.media.MediaPlayer().apply {
                            setAudioAttributes(audioAttributes)
                            java.io.FileInputStream(filePath).use { fis ->
                                setDataSource(fis.fd)
                            }
                            setSurface(surface)
                            isLooping = true
                            setOnVideoSizeChangedListener { _, vw, vh ->
                                applyVideoFitTransform(tv, vw, vh)
                            }
                            setOnPreparedListener { player ->
                                if (releasedFlag[0]) {
                                    runCatching { player.release() }
                                    return@setOnPreparedListener
                                }
                                preparedFlag[0] = true
                                runCatching {
                                    val selectedAudio = player.getSelectedTrack(
                                        android.media.MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO
                                    )
                                    if (selectedAudio < 0) {
                                        val audioIdx = player.trackInfo.indexOfFirst {
                                            it.trackType == android.media.MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO
                                        }
                                        if (audioIdx >= 0) player.selectTrack(audioIdx)
                                    }
                                }
                                val vol = if (currentMuted) 0f else 1f
                                runCatching { player.setVolume(vol, vol) }
                                applyVideoFitTransform(tv, player.videoWidth, player.videoHeight)
                                runCatching { player.start() }
                            }
                            setOnErrorListener { _, _, _ -> true }
                        }
                        playerHolder[0] = mp
                        mp.prepareAsync()
                    }.onFailure {
                        releasePlayback()
                    }
                }

                surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        st: android.graphics.SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        startWithTexture(st)
                    }

                    override fun onSurfaceTextureSizeChanged(
                        st: android.graphics.SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        playerHolder[0]?.let { mp ->
                            if (preparedFlag[0]) {
                                applyVideoFitTransform(tv, mp.videoWidth, mp.videoHeight)
                            }
                        }
                    }

                    override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean {
                        releasePlayback()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) = Unit
                }

                val existing = surfaceTexture
                if (isAvailable && existing != null) {
                    startWithTexture(existing)
                }
            }
        },
        modifier = modifier
    )
}

private fun applyVideoFitTransform(
    textureView: android.view.TextureView,
    videoWidth: Int,
    videoHeight: Int
) {
    val viewWidth = textureView.width
    val viewHeight = textureView.height
    if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
    val videoAspect = videoWidth.toFloat() / videoHeight.toFloat()
    val viewAspect = viewWidth.toFloat() / viewHeight.toFloat()
    val scaleX: Float
    val scaleY: Float
    if (videoAspect > viewAspect) {
        scaleX = 1f
        scaleY = viewAspect / videoAspect
    } else {
        scaleX = videoAspect / viewAspect
        scaleY = 1f
    }
    val matrix = android.graphics.Matrix().apply {
        setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    }
    textureView.setTransform(matrix)
}

