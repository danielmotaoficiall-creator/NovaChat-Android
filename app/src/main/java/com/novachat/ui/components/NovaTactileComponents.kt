package com.novachat.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.novachat.ui.theme.NovaMotion
import com.novachat.ui.theme.NovaTheme

/**
 * Floating circular top-bar button (e.g. Back, Overflow) with subtle elevation and tactile spring press.
 * Strictly uses existing NovaTheme color tokens without altering the app palette.
 */
@Composable
fun NovaFloatingCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    tint: Color = NovaTheme.colors.text1,
    containerColor: Color = NovaTheme.colors.surface1
) {
    val reduced = NovaTheme.reducedMotion
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) NovaMotion.CirclePressScale else 1f,
        animationSpec = NovaMotion.tactileSpring(reduced),
        label = "circleBtnScale"
    )

    Surface(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(bounded = true)
            ) {
                if (!reduced) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = CircleShape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = if (NovaTheme.colors.isDark) 4.dp else 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

/**
 * Clean rounded action tile (Mensagem / Silenciar / Ligar / Vídeo) with filled icon stacked over
 * a concise Medium label and crisp tactile spring press feedback.
 */
@Composable
fun NovaTactileActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val colors = NovaTheme.colors
    val reduced = NovaTheme.reducedMotion
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) NovaMotion.TilePressScale else 1f,
        animationSpec = NovaMotion.tactileSpring(reduced),
        label = "tileScale"
    )

    Surface(
        modifier = modifier
            .height(64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(bounded = true)
            ) {
                if (!reduced) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) colors.accentSoft else colors.surface1,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) colors.accentText else colors.text1,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) colors.accentText else colors.text1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class NovaAnchoredMenuEntry(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val accentColor: Color? = null,
    val onClick: () -> Unit
)

/**
 * Floating contextual popup menu anchored directly to its trigger button, matching the clean
 * elevated menu geometry, outlined left icons, spacious 50dp rows, and subtle coral destructive emphasis.
 */
@Composable
fun NovaAnchoredMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    entries: List<NovaAnchoredMenuEntry>,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 6.dp)
) {
    val colors = NovaTheme.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        offset = offset,
        shape = RoundedCornerShape(16.dp),
        containerColor = colors.surface2,
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 14.dp else 10.dp,
        modifier = modifier.widthIn(min = 216.dp, max = 264.dp)
    ) {
        entries.forEach { entry ->
            val itemTint = when {
                entry.accentColor != null -> entry.accentColor
                entry.destructive -> colors.coral
                else -> colors.text1
            }
            DropdownMenuItem(
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            tint = itemTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (entry.destructive) FontWeight.Medium else FontWeight.Normal,
                            color = itemTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                onClick = {
                    onDismiss()
                    entry.onClick()
                },
                modifier = Modifier.height(50.dp)
            )
        }
    }
}

/**
 * Standard mute contextual menu entries (Desativar som / Silenciar por... / Personalizar / Silenciar Para Sempre).
 */
fun buildMuteMenuEntries(
    isMuted: Boolean,
    onSelectMuteOption: (muted: Boolean, summary: String) -> Unit
): List<NovaAnchoredMenuEntry> {
    return if (isMuted) {
        listOf(
            NovaAnchoredMenuEntry(
                label = "Reativar som",
                icon = Icons.Outlined.NotificationsActive,
                onClick = { onSelectMuteOption(false, "Notificações reativadas") }
            ),
            NovaAnchoredMenuEntry(
                label = "Silenciar por 8 horas",
                icon = Icons.Outlined.Snooze,
                onClick = { onSelectMuteOption(true, "Silenciado por 8 horas") }
            ),
            NovaAnchoredMenuEntry(
                label = "Personalizar",
                icon = Icons.Outlined.Tune,
                onClick = { onSelectMuteOption(true, "Silenciado com alertas discretos") }
            ),
            NovaAnchoredMenuEntry(
                label = "Silenciar Para Sempre",
                icon = Icons.Outlined.NotificationsOff,
                destructive = true,
                onClick = { onSelectMuteOption(true, "Conversa silenciada permanentemente") }
            )
        )
    } else {
        listOf(
            NovaAnchoredMenuEntry(
                label = "Desativar som",
                icon = Icons.Outlined.MusicOff,
                onClick = { onSelectMuteOption(true, "Som desativado para esta conversa") }
            ),
            NovaAnchoredMenuEntry(
                label = "Silenciar por...",
                icon = Icons.Outlined.Snooze,
                onClick = { onSelectMuteOption(true, "Silenciado por 8 horas") }
            ),
            NovaAnchoredMenuEntry(
                label = "Personalizar",
                icon = Icons.Outlined.Tune,
                onClick = { onSelectMuteOption(true, "Alertas personalizados ativados") }
            ),
            NovaAnchoredMenuEntry(
                label = "Silenciar Para Sempre",
                icon = Icons.Outlined.NotificationsOff,
                destructive = true,
                onClick = { onSelectMuteOption(true, "Conversa silenciada permanentemente") }
            )
        )
    }
}

/**
 * Minimalist borderless info card matching the clean surface-elevation hierarchy of the reference layout.
 */
@Composable
fun NovaInfoRowCard(
    primaryText: String,
    secondaryLabel: String,
    modifier: Modifier = Modifier,
    primaryColor: Color = NovaTheme.colors.text1,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = NovaTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface1,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = primaryText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = primaryColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = secondaryLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.text3
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(10.dp))
                trailing()
            }
        }
    }
}
