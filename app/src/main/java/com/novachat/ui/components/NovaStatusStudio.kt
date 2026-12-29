package com.novachat.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.model.ArtKind
import com.novachat.model.StatusFontStyle
import com.novachat.model.StatusTextAlign
import com.novachat.model.StatusTextHighlight
import com.novachat.model.StatusTextSize
import com.novachat.ui.theme.NovaTheme

fun buildStatusTextStyle(
    fontStyle: StatusFontStyle,
    textAlign: StatusTextAlign,
    textSize: StatusTextSize,
    textHighlight: StatusTextHighlight,
    scaleFactor: Float = 1f
): TextStyle {
    val sp = (textSize.spValue * scaleFactor).sp
    val lh = (textSize.spValue * 1.28f * scaleFactor).sp
    val align = when (textAlign) {
        StatusTextAlign.LEFT -> TextAlign.Start
        StatusTextAlign.CENTER -> TextAlign.Center
        StatusTextAlign.RIGHT -> TextAlign.End
    }
    val textColor = when (textHighlight) {
        StatusTextHighlight.LIGHT_PILL -> Color(0xFF111318)
        else -> Color.White
    }
    val shadow = if (textHighlight == StatusTextHighlight.NONE) {
        Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 3f), blurRadius = 10f)
    } else null

    return when (fontStyle) {
        StatusFontStyle.MODERNA -> TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = sp,
            lineHeight = lh,
            letterSpacing = (-0.2).sp,
            textAlign = align,
            color = textColor,
            shadow = shadow
        )
        StatusFontStyle.ELEGANTE -> TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Medium,
            fontSize = sp,
            lineHeight = lh,
            letterSpacing = 0.2.sp,
            textAlign = align,
            color = textColor,
            shadow = shadow
        )
        StatusFontStyle.MAQUINA -> TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            fontSize = (textSize.spValue * 0.88f * scaleFactor).sp,
            lineHeight = lh,
            letterSpacing = 0.4.sp,
            textAlign = align,
            color = textColor,
            shadow = shadow
        )
        StatusFontStyle.IMPACTO -> TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = (textSize.spValue * 1.04f * scaleFactor).sp,
            lineHeight = lh,
            letterSpacing = 1.2.sp,
            textAlign = align,
            color = textColor,
            shadow = shadow
        )
        StatusFontStyle.MANUSCRITA -> TextStyle(
            fontFamily = FontFamily.Cursive,
            fontWeight = FontWeight.SemiBold,
            fontStyle = FontStyle.Italic,
            fontSize = (textSize.spValue * 1.14f * scaleFactor).sp,
            lineHeight = lh,
            letterSpacing = 0.3.sp,
            textAlign = align,
            color = textColor,
            shadow = shadow
        )
    }
}

@Composable
fun StatusStyledTextBox(
    text: String,
    fontStyle: StatusFontStyle,
    textAlign: StatusTextAlign,
    textSize: StatusTextSize,
    textHighlight: StatusTextHighlight,
    scaleFactor: Float = 1f,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier
) {
    val renderedText = if (fontStyle == StatusFontStyle.IMPACTO) text.uppercase() else text
    val style = buildStatusTextStyle(fontStyle, textAlign, textSize, textHighlight, scaleFactor)
    val pillBg = when (textHighlight) {
        StatusTextHighlight.NONE -> Color.Transparent
        StatusTextHighlight.DARK_PILL -> Color.Black.copy(alpha = 0.62f)
        StatusTextHighlight.LIGHT_PILL -> Color.White.copy(alpha = 0.92f)
    }
    val boxAlignment = when (textAlign) {
        StatusTextAlign.LEFT -> Alignment.CenterStart
        StatusTextAlign.CENTER -> Alignment.Center
        StatusTextAlign.RIGHT -> Alignment.CenterEnd
    }

    Box(modifier = modifier.fillMaxWidth(), contentAlignment = boxAlignment) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(if (scaleFactor < 0.7f) 10.dp else 16.dp))
                .background(pillBg)
                .padding(
                    horizontal = if (textHighlight == StatusTextHighlight.NONE) 4.dp else (14 * scaleFactor).dp.coerceAtLeast(8.dp),
                    vertical = if (textHighlight == StatusTextHighlight.NONE) 2.dp else (8 * scaleFactor).dp.coerceAtLeast(4.dp)
                )
        ) {
            Text(
                text = renderedText,
                style = style,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Full-screen WhatsApp & Telegram style Status Studio:
 * - Type directly over 12 differentiated artistic backgrounds
 * - Real-time font switcher (Moderna, Elegante, Máquina, Impacto, Manuscrita)
 * - Alignment, font size (P/M/G), and text highlight pill controls
 * - Inline loading spinner and visible error feedback
 */
@Composable
fun StatusComposerOverlay(
    isPublishing: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onPublish: (
        caption: String,
        art: ArtKind,
        fontStyle: StatusFontStyle,
        textAlign: StatusTextAlign,
        textSize: StatusTextSize,
        textHighlight: StatusTextHighlight
    ) -> Unit
) {
    val colors = NovaTheme.colors
    var caption by rememberSaveable { mutableStateOf("") }
    var selectedArt by rememberSaveable { mutableStateOf(ArtKind.AURORA) }
    var fontStyle by rememberSaveable { mutableStateOf(StatusFontStyle.MODERNA) }
    var textAlign by rememberSaveable { mutableStateOf(StatusTextAlign.CENTER) }
    var textSize by rememberSaveable { mutableStateOf(StatusTextSize.MEDIUM) }
    var textHighlight by rememberSaveable { mutableStateOf(StatusTextHighlight.NONE) }

    val activeStyle = buildStatusTextStyle(fontStyle, textAlign, textSize, textHighlight)
    val alignIcon = when (textAlign) {
        StatusTextAlign.LEFT -> Icons.AutoMirrored.Rounded.FormatAlignLeft
        StatusTextAlign.CENTER -> Icons.Rounded.FormatAlignCenter
        StatusTextAlign.RIGHT -> Icons.AutoMirrored.Rounded.FormatAlignRight
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Live Full-Screen Differentiated Background
        EditorialArtCanvas(kind = selectedArt, modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.42f),
                        0.25f to Color.Transparent,
                        0.75f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.68f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top WhatsApp / Telegram Style Editor Toolbar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Close
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isPublishing) { onDismiss() },
                        color = Color.Black.copy(alpha = 0.42f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar editor", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Font, Align, Size, Highlight, Quick-Background Toolbar
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Font Style Picker (Aa)
                        Surface(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isPublishing) { fontStyle = fontStyle.next() },
                            color = Color.Black.copy(alpha = 0.48f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "Aa",
                                    fontFamily = activeStyle.fontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = fontStyle.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }

                        // Text Size (P / M / G)
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isPublishing) { textSize = textSize.next() },
                            color = Color.Black.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(textSize.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        // Alignment
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isPublishing) { textAlign = textAlign.next() },
                            color = Color.Black.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(alignIcon, contentDescription = "Alinhamento", tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                        }

                        // Text Highlight Pill Toggle
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isPublishing) { textHighlight = textHighlight.next() },
                            color = when (textHighlight) {
                                StatusTextHighlight.LIGHT_PILL -> Color.White
                                StatusTextHighlight.DARK_PILL -> Color.Black.copy(alpha = 0.8f)
                                StatusTextHighlight.NONE -> Color.Black.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.FormatColorFill,
                                    contentDescription = "Destaque de texto",
                                    tint = if (textHighlight == StatusTextHighlight.LIGHT_PILL) Color.Black else Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // Quick Cycle Background
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isPublishing) {
                                    val presets = ArtKind.studioPresets
                                    val nextIdx = (presets.indexOf(selectedArt) + 1) % presets.size
                                    selectedArt = presets[nextIdx]
                                },
                            color = Color.Black.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Palette, contentDescription = "Trocar fundo", tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }

            // Center Live WYSIWYG Text Editor Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                val pillBg = when (textHighlight) {
                    StatusTextHighlight.NONE -> Color.Transparent
                    StatusTextHighlight.DARK_PILL -> Color.Black.copy(alpha = 0.62f)
                    StatusTextHighlight.LIGHT_PILL -> Color.White.copy(alpha = 0.92f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (caption.isNotEmpty()) pillBg else Color.Transparent)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (caption.isEmpty()) {
                        Text(
                            text = "Digite seu status...",
                            style = activeStyle.copy(color = Color.White.copy(alpha = 0.58f)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    BasicTextField(
                        value = caption,
                        onValueChange = {
                            caption = it.take(280)
                            if (errorMessage != null) onClearError()
                        },
                        enabled = !isPublishing,
                        textStyle = activeStyle,
                        cursorBrush = SolidColor(if (textHighlight == StatusTextHighlight.LIGHT_PILL) Color.Black else Color.White),
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Bottom Background Strip + Error Banner + Publish Action
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.coralSoft,
                        border = BorderStroke(1.dp, colors.coral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // 12 Differentiated Backgrounds Picker
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ArtKind.studioPresets) { art ->
                        val picked = selectedArt == art
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable(enabled = !isPublishing) { selectedArt = art }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (picked) 2.5.dp else 1.dp,
                                        color = if (picked) Color.White else Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    )
                            ) {
                                EditorialArtCanvas(kind = art, modifier = Modifier.matchParentSize())
                                if (picked) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(Color.Black.copy(alpha = 0.28f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                            Text(
                                text = art.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (picked) Color.White else Color.White.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${caption.length}/280 · ${selectedArt.label} · ${fontStyle.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )

                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = caption.trim().isNotEmpty() && !isPublishing) {
                                onPublish(caption, selectedArt, fontStyle, textAlign, textSize, textHighlight)
                            },
                        color = if (caption.trim().isNotEmpty()) colors.accent else Color.White.copy(alpha = 0.22f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isPublishing) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Text("Publicando...", color = Color.White, style = MaterialTheme.typography.labelLarge)
                            } else {
                                Text("Publicar", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Publicar status", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
