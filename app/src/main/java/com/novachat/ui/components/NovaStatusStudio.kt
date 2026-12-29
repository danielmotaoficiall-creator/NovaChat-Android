package com.novachat.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.novachat.media.NovaMediaHelper
import com.novachat.model.ArtKind
import com.novachat.model.StatusFontStyle
import com.novachat.model.StatusMediaType
import com.novachat.model.StatusTextAlign
import com.novachat.model.StatusTextHighlight
import com.novachat.model.StatusTextSize
import com.novachat.ui.theme.NovaTheme
import java.io.File
import kotlinx.coroutines.launch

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
 * - Modes: Texto (12 artistic backgrounds + 5 fonts), Foto (camera/gallery), Vídeo (camera/gallery)
 * - Real-time font switcher, alignment, size (P/M/G), and text highlight pill controls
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
        textHighlight: StatusTextHighlight,
        mediaType: StatusMediaType,
        mediaBytes: ByteArray?,
        mediaThumbBytes: ByteArray?,
        mediaMime: String?,
        mediaDurationMs: Long
    ) -> Unit
) {
    val colors = NovaTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mediaMode by rememberSaveable { mutableStateOf(StatusMediaType.TEXT) }
    var caption by rememberSaveable { mutableStateOf("") }
    var selectedArt by rememberSaveable { mutableStateOf(ArtKind.AURORA) }
    var fontStyle by rememberSaveable { mutableStateOf(StatusFontStyle.MODERNA) }
    var textAlign by rememberSaveable { mutableStateOf(StatusTextAlign.CENTER) }
    var textSize by rememberSaveable { mutableStateOf(StatusTextSize.MEDIUM) }
    var textHighlight by rememberSaveable { mutableStateOf(StatusTextHighlight.NONE) }

    var mediaBytes by remember { mutableStateOf<ByteArray?>(null) }
    var mediaThumbBytes by remember { mutableStateOf<ByteArray?>(null) }
    var mediaMime by rememberSaveable { mutableStateOf<String?>(null) }
    var mediaDurationMs by rememberSaveable { mutableLongStateOf(0L) }
    var processingMedia by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var pendingCameraAction by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }

    val activeStyle = buildStatusTextStyle(fontStyle, textAlign, textSize, textHighlight)
    val alignIcon = when (textAlign) {
        StatusTextAlign.LEFT -> Icons.AutoMirrored.Rounded.FormatAlignLeft
        StatusTextAlign.CENTER -> Icons.Rounded.FormatAlignCenter
        StatusTextAlign.RIGHT -> Icons.AutoMirrored.Rounded.FormatAlignRight
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                processingMedia = true
                localError = null
                NovaMediaHelper.prepareImage(context, uri).fold(
                    onSuccess = { payload ->
                        mediaMode = StatusMediaType.IMAGE
                        mediaBytes = payload.mediaBytes
                        mediaThumbBytes = null
                        mediaMime = payload.mediaMime
                        mediaDurationMs = 0L
                    },
                    onFailure = { localError = it.message ?: "Não foi possível carregar a imagem." }
                )
                processingMedia = false
            }
        }
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                processingMedia = true
                localError = null
                NovaMediaHelper.prepareVideo(context, uri).fold(
                    onSuccess = { payload ->
                        mediaMode = StatusMediaType.VIDEO
                        mediaBytes = payload.mediaBytes
                        mediaThumbBytes = payload.mediaThumbBytes
                        mediaMime = payload.mediaMime
                        mediaDurationMs = payload.mediaDurationMs
                    },
                    onFailure = { localError = it.message ?: "Não foi possível carregar o vídeo." }
                )
                processingMedia = false
            }
        }
    }

    val cameraPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val path = pendingCameraFilePath
        pendingCameraFilePath = null
        if (ok && !path.isNullOrBlank()) {
            scope.launch {
                processingMedia = true
                localError = null
                NovaMediaHelper.prepareImageFromFile(context, File(path)).fold(
                    onSuccess = { payload ->
                        mediaMode = StatusMediaType.IMAGE
                        mediaBytes = payload.mediaBytes
                        mediaThumbBytes = null
                        mediaMime = payload.mediaMime
                        mediaDurationMs = 0L
                    },
                    onFailure = { localError = it.message ?: "Não foi possível usar a foto." }
                )
                processingMedia = false
            }
        }
    }

    val cameraVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { ok ->
        val path = pendingCameraFilePath
        pendingCameraFilePath = null
        if (ok && !path.isNullOrBlank()) {
            scope.launch {
                processingMedia = true
                localError = null
                NovaMediaHelper.prepareVideoFromFile(context, File(path)).fold(
                    onSuccess = { payload ->
                        mediaMode = StatusMediaType.VIDEO
                        mediaBytes = payload.mediaBytes
                        mediaThumbBytes = payload.mediaThumbBytes
                        mediaMime = payload.mediaMime
                        mediaDurationMs = payload.mediaDurationMs
                    },
                    onFailure = { localError = it.message ?: "Não foi possível usar o vídeo gravado." }
                )
                processingMedia = false
            }
        }
    }

    fun launchCamera(kind: String) {
        runCatching {
            if (kind == "VIDEO") {
                val (uri, file) = NovaMediaHelper.createTempCameraVideoUri(context)
                pendingCameraFilePath = file.absolutePath
                cameraVideoLauncher.launch(uri)
            } else {
                val (uri, file) = NovaMediaHelper.createTempCameraImageUri(context)
                pendingCameraFilePath = file.absolutePath
                cameraPhotoLauncher.launch(uri)
            }
        }.onFailure {
            localError = "Não foi possível abrir a câmera."
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingCameraAction
        pendingCameraAction = null
        if (granted && action != null) launchCamera(action) else localError = "Permita acesso à câmera para capturar."
    }

    fun requestCamera(kind: String) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCamera(kind)
        } else {
            pendingCameraAction = kind
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val previewBitmap = rememberDecodedBitmap(
        cacheKey = "status_composer_${mediaMode.name}_${mediaBytes?.size}_${mediaThumbBytes?.size}",
        bytes = if (mediaMode == StatusMediaType.IMAGE) mediaBytes else mediaThumbBytes
    )
    val effectiveError = errorMessage ?: localError
    val canPublish = when (mediaMode) {
        StatusMediaType.TEXT -> caption.trim().isNotEmpty()
        StatusMediaType.IMAGE, StatusMediaType.VIDEO -> mediaBytes != null && mediaBytes!!.isNotEmpty()
    } && !isPublishing && !processingMedia

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Live Full-Screen Background: Photo/Video preview OR Differentiated Art Canvas
        if (mediaMode != StatusMediaType.TEXT && previewBitmap != null) {
            Image(
                bitmap = previewBitmap,
                contentDescription = "Prévia do status",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            EditorialArtCanvas(kind = selectedArt, modifier = Modifier.fillMaxSize())
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.50f),
                        0.28f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.78f)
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
            // Top Toolbar + Mode Switcher
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isPublishing) { onDismiss() },
                        color = Color.Black.copy(alpha = 0.45f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar editor", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Mode Switcher: Texto | Foto | Vídeo
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.48f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(
                                Triple(StatusMediaType.TEXT, "Texto", Icons.Rounded.TextFields),
                                Triple(StatusMediaType.IMAGE, "Foto", Icons.Rounded.PhotoCamera),
                                Triple(StatusMediaType.VIDEO, "Vídeo", Icons.Rounded.Videocam)
                            ).forEach { (mode, label, icon) ->
                                val active = mediaMode == mode
                                Surface(
                                    shape = CircleShape,
                                    color = if (active) colors.accent else Color.Transparent,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(enabled = !isPublishing && !processingMedia) {
                                            if (mediaMode != mode) {
                                                mediaMode = mode
                                                localError = null
                                                onClearError()
                                                if (mode == StatusMediaType.TEXT) {
                                                    mediaBytes = null
                                                    mediaThumbBytes = null
                                                    mediaMime = null
                                                    mediaDurationMs = 0L
                                                }
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Font/Align/Size/Highlight Toolbar (always available for text or styled caption)
                if (mediaMode == StatusMediaType.TEXT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = !isPublishing) { fontStyle = fontStyle.next() },
                                color = Color.Black.copy(alpha = 0.48f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text("Aa", fontFamily = activeStyle.fontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                                    Text(fontStyle.label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.88f))
                                }
                            }
                            Surface(
                                modifier = Modifier.size(38.dp).clip(CircleShape).clickable(enabled = !isPublishing) { textSize = textSize.next() },
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(textSize.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                            Surface(
                                modifier = Modifier.size(38.dp).clip(CircleShape).clickable(enabled = !isPublishing) { textAlign = textAlign.next() },
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(alignIcon, contentDescription = "Alinhamento", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                            Surface(
                                modifier = Modifier.size(38.dp).clip(CircleShape).clickable(enabled = !isPublishing) { textHighlight = textHighlight.next() },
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
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.size(38.dp).clip(CircleShape).clickable(enabled = !isPublishing) {
                                    val presets = ArtKind.studioPresets
                                    val nextIdx = (presets.indexOf(selectedArt) + 1) % presets.size
                                    selectedArt = presets[nextIdx]
                                },
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Palette, contentDescription = "Trocar fundo", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Center Canvas: WYSIWYG Text Editor OR Media Picker / Preview
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    processingMedia -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
                            Text("Preparando mídia...", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                    }

                    mediaMode == StatusMediaType.TEXT -> {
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

                    mediaBytes == null -> {
                        // Empty Photo/Video Picker Card
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Black.copy(alpha = 0.52f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(
                                    imageVector = if (mediaMode == StatusMediaType.IMAGE) Icons.Rounded.PhotoCamera else Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    text = if (mediaMode == StatusMediaType.IMAGE) "Publicar foto no Status" else "Publicar vídeo no Status",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.accent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                requestCamera(if (mediaMode == StatusMediaType.IMAGE) "PHOTO" else "VIDEO")
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 12.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (mediaMode == StatusMediaType.IMAGE) Icons.Rounded.PhotoCamera else Icons.Rounded.Videocam,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (mediaMode == StatusMediaType.IMAGE) "Câmera" else "Gravar",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                if (mediaMode == StatusMediaType.IMAGE) {
                                                    pickPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                } else {
                                                    pickVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 12.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Galeria", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    mediaMode == StatusMediaType.VIDEO -> {
                        // Video ready badge over thumbnail
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.62f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                Text(
                                    text = "Vídeo pronto · ${NovaMediaHelper.formatDuration(mediaDurationMs)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Strip: Background Picker (Text mode) OR Caption Input & Replace Media (Photo/Video) + Publish
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!effectiveError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.coralSoft,
                        border = BorderStroke(1.dp, colors.coral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = effectiveError,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (mediaMode == StatusMediaType.TEXT) {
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
                } else if (mediaBytes != null) {
                    // Optional caption input + swap media button for Photo/Video
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (caption.isEmpty()) {
                                Text("Adicionar legenda (opcional)...", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.65f))
                            }
                            BasicTextField(
                                value = caption,
                                onValueChange = { caption = it.take(280) },
                                singleLine = true,
                                enabled = !isPublishing,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                cursorBrush = SolidColor(Color.White),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .height(46.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isPublishing) {
                                    mediaBytes = null
                                    mediaThumbBytes = null
                                    mediaMime = null
                                    mediaDurationMs = 0L
                                }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text("Trocar", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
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
                    val footerInfo = when (mediaMode) {
                        StatusMediaType.TEXT -> "${caption.length}/280 · ${selectedArt.label} · ${fontStyle.label}"
                        StatusMediaType.IMAGE -> if (mediaBytes != null) "Foto pronta · 24h" else "Escolha ou fotografe"
                        StatusMediaType.VIDEO -> if (mediaBytes != null) "Vídeo ${NovaMediaHelper.formatDuration(mediaDurationMs)} · 24h" else "Escolha ou grave"
                    }
                    Text(
                        text = footerInfo,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )

                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canPublish) {
                                onPublish(
                                    caption,
                                    selectedArt,
                                    fontStyle,
                                    textAlign,
                                    textSize,
                                    textHighlight,
                                    mediaMode,
                                    mediaBytes,
                                    mediaThumbBytes,
                                    mediaMime,
                                    mediaDurationMs
                                )
                            },
                        color = if (canPublish) colors.accent else Color.White.copy(alpha = 0.22f)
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
