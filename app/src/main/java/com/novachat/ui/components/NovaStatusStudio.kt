package com.novachat.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.novachat.model.StatusDraftItem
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

private class CaptureStatusVideoContract(
    private val maxDurationSeconds: Int = NovaMediaHelper.MAX_STATUS_VIDEO_DURATION_SEC
) : ActivityResultContract<Uri, Boolean>() {
    override fun createIntent(context: Context, input: Uri): Intent =
        Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, input)
            putExtra(MediaStore.EXTRA_DURATION_LIMIT, maxDurationSeconds)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }

    override fun parseResult(resultCode: Int, intent: Intent?): Boolean =
        resultCode == Activity.RESULT_OK
}

private enum class StatusComposerTab { MEDIA, TEXT }

/**
 * Full-screen WhatsApp & Telegram style Status Studio:
 * - Unified Mídia mode: select up to 15 photos and/or videos (max 1 min per video) in a single post,
 *   with a WhatsApp-style bottom filmstrip, per-slide caption, remove/add controls, and batch progress.
 * - Texto mode: 12 artistic backgrounds + 5 fonts + alignment + size (P/M/G) + highlight pill.
 */
@Composable
fun StatusComposerOverlay(
    isPublishing: Boolean,
    publishProgress: String? = null,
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
    ) -> Unit,
    onPublishBatch: (List<StatusDraftItem>) -> Unit = {}
) {
    val colors = NovaTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by rememberSaveable { mutableStateOf(StatusComposerTab.MEDIA) }
    var textCaption by rememberSaveable { mutableStateOf("") }
    var selectedArt by rememberSaveable { mutableStateOf(ArtKind.AURORA) }
    var fontStyle by rememberSaveable { mutableStateOf(StatusFontStyle.MODERNA) }
    var textAlign by rememberSaveable { mutableStateOf(StatusTextAlign.CENTER) }
    var textSize by rememberSaveable { mutableStateOf(StatusTextSize.MEDIUM) }
    var textHighlight by rememberSaveable { mutableStateOf(StatusTextHighlight.NONE) }

    var mediaDrafts by remember { mutableStateOf<List<StatusDraftItem>>(emptyList()) }
    var selectedDraftIndex by rememberSaveable { mutableIntStateOf(0) }
    var processingMedia by remember { mutableStateOf(false) }
    var processingLabel by remember { mutableStateOf("Preparando mídia...") }
    var localError by remember { mutableStateOf<String?>(null) }
    var pendingCameraAction by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }

    val safeSelectedIdx = selectedDraftIndex.coerceIn(0, (mediaDrafts.size - 1).coerceAtLeast(0))
    val activeDraft = mediaDrafts.getOrNull(safeSelectedIdx)

    val activeStyle = buildStatusTextStyle(fontStyle, textAlign, textSize, textHighlight)
    val alignIcon = when (textAlign) {
        StatusTextAlign.LEFT -> Icons.AutoMirrored.Rounded.FormatAlignLeft
        StatusTextAlign.CENTER -> Icons.Rounded.FormatAlignCenter
        StatusTextAlign.RIGHT -> Icons.AutoMirrored.Rounded.FormatAlignRight
    }

    fun currentBatchBytes(): Long = mediaDrafts.sumOf { it.mediaBytes.size.toLong() }

    val pickMultipleMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(NovaMediaHelper.MAX_STATUS_BATCH_ITEMS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                processingMedia = true
                localError = null
                onClearError()
                val remainingSlots = NovaMediaHelper.MAX_STATUS_BATCH_ITEMS - mediaDrafts.size
                if (remainingSlots <= 0) {
                    localError = "Limite máximo de ${NovaMediaHelper.MAX_STATUS_PHOTOS} mídias por postagem atingido."
                    processingMedia = false
                    return@launch
                }

                val cappedUris = uris.take(remainingSlots)
                var skippedByLimit = (uris.size - cappedUris.size).coerceAtLeast(0)
                var skippedTooLong = 0
                var skippedSizeBudget = 0
                var lastFailureReason: String? = null
                val added = mutableListOf<StatusDraftItem>()
                var runningBytes = currentBatchBytes()

                cappedUris.forEachIndexed { idx, uri ->
                    processingLabel = if (cappedUris.size > 1) {
                        "Preparando mídia ${idx + 1}/${cappedUris.size}..."
                    } else {
                        "Preparando mídia..."
                    }
                    val isVideo = NovaMediaHelper.isVideoUri(context, uri)
                    val prepResult = if (isVideo) {
                        NovaMediaHelper.prepareStatusVideo(context, uri)
                    } else {
                        NovaMediaHelper.prepareImage(context, uri)
                    }
                    prepResult.fold(
                        onSuccess = { payload ->
                            val bytes = payload.mediaBytes
                            if (bytes == null || bytes.isEmpty()) {
                                lastFailureReason = "Uma das mídias está vazia ou ilegível."
                            } else if (runningBytes + bytes.size > NovaMediaHelper.MAX_STATUS_BATCH_TOTAL_BYTES) {
                                skippedSizeBudget++
                            } else {
                                runningBytes += bytes.size
                                added += StatusDraftItem(
                                    mediaType = if (isVideo) StatusMediaType.VIDEO else StatusMediaType.IMAGE,
                                    caption = "",
                                    mediaBytes = bytes,
                                    mediaThumbBytes = payload.mediaThumbBytes,
                                    mediaMime = payload.mediaMime,
                                    mediaDurationMs = payload.mediaDurationMs
                                )
                            }
                        },
                        onFailure = { err ->
                            val msg = err.message.orEmpty()
                            if (msg.contains("1 minuto", ignoreCase = true)) {
                                skippedTooLong++
                            } else if (msg.isNotBlank()) {
                                lastFailureReason = msg
                            }
                        }
                    )
                }

                if (added.isNotEmpty()) {
                    val firstNewIndex = mediaDrafts.size
                    mediaDrafts = mediaDrafts + added
                    selectedDraftIndex = firstNewIndex
                    activeTab = StatusComposerTab.MEDIA
                }

                val notes = mutableListOf<String>()
                if (skippedTooLong > 0) {
                    notes += if (skippedTooLong == 1) {
                        "1 vídeo ignorado: o máximo no Status é 1 minuto (1:00)."
                    } else {
                        "$skippedTooLong vídeos ignorados: o máximo no Status é 1 minuto (1:00)."
                    }
                }
                if (skippedByLimit > 0) {
                    notes += "Limite de ${NovaMediaHelper.MAX_STATUS_PHOTOS} mídias por postagem atingido."
                }
                if (skippedSizeBudget > 0) {
                    notes += "Limite de tamanho do lote atingido (45 MB). Publique este lote antes de adicionar mais vídeos."
                }
                if (notes.isEmpty() && added.isEmpty() && !lastFailureReason.isNullOrBlank()) {
                    notes += lastFailureReason!!
                }
                if (notes.isNotEmpty()) {
                    localError = notes.joinToString(" ")
                }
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
                processingLabel = "Processando foto..."
                localError = null
                onClearError()
                if (mediaDrafts.size >= NovaMediaHelper.MAX_STATUS_BATCH_ITEMS) {
                    localError = "Limite máximo de ${NovaMediaHelper.MAX_STATUS_PHOTOS} mídias por postagem atingido."
                    processingMedia = false
                    return@launch
                }
                NovaMediaHelper.prepareImageFromFile(context, File(path)).fold(
                    onSuccess = { payload ->
                        val bytes = payload.mediaBytes
                        if (bytes != null && bytes.isNotEmpty()) {
                            val nextIdx = mediaDrafts.size
                            mediaDrafts = mediaDrafts + StatusDraftItem(
                                mediaType = StatusMediaType.IMAGE,
                                caption = "",
                                mediaBytes = bytes,
                                mediaThumbBytes = null,
                                mediaMime = payload.mediaMime,
                                mediaDurationMs = 0L
                            )
                            selectedDraftIndex = nextIdx
                            activeTab = StatusComposerTab.MEDIA
                        }
                    },
                    onFailure = { localError = it.message ?: "Não foi possível usar a foto." }
                )
                processingMedia = false
            }
        }
    }

    val cameraVideoLauncher = rememberLauncherForActivityResult(
        contract = CaptureStatusVideoContract(NovaMediaHelper.MAX_STATUS_VIDEO_DURATION_SEC)
    ) { ok ->
        val path = pendingCameraFilePath
        pendingCameraFilePath = null
        if (ok && !path.isNullOrBlank()) {
            scope.launch {
                processingMedia = true
                processingLabel = "Processando vídeo..."
                localError = null
                onClearError()
                if (mediaDrafts.size >= NovaMediaHelper.MAX_STATUS_BATCH_ITEMS) {
                    localError = "Limite máximo de ${NovaMediaHelper.MAX_STATUS_PHOTOS} mídias por postagem atingido."
                    processingMedia = false
                    return@launch
                }
                NovaMediaHelper.prepareStatusVideoFromFile(context, File(path)).fold(
                    onSuccess = { payload ->
                        val bytes = payload.mediaBytes
                        if (bytes == null || bytes.isEmpty()) {
                            localError = "Vídeo gravado vazio ou ilegível."
                        } else if (currentBatchBytes() + bytes.size > NovaMediaHelper.MAX_STATUS_BATCH_TOTAL_BYTES) {
                            localError = "Limite de tamanho do lote atingido (45 MB). Publique este lote antes de adicionar mais vídeos."
                        } else {
                            val nextIdx = mediaDrafts.size
                            mediaDrafts = mediaDrafts + StatusDraftItem(
                                mediaType = StatusMediaType.VIDEO,
                                caption = "",
                                mediaBytes = bytes,
                                mediaThumbBytes = payload.mediaThumbBytes,
                                mediaMime = payload.mediaMime,
                                mediaDurationMs = payload.mediaDurationMs
                            )
                            selectedDraftIndex = nextIdx
                            activeTab = StatusComposerTab.MEDIA
                        }
                    },
                    onFailure = { localError = it.message ?: "Não foi possível usar o vídeo gravado." }
                )
                processingMedia = false
            }
        }
    }

    fun launchCamera(kind: String) {
        if (mediaDrafts.size >= NovaMediaHelper.MAX_STATUS_BATCH_ITEMS) {
            localError = "Limite máximo de ${NovaMediaHelper.MAX_STATUS_PHOTOS} mídias por postagem atingido."
            return
        }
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

    fun launchGalleryPicker() {
        if (mediaDrafts.size >= NovaMediaHelper.MAX_STATUS_BATCH_ITEMS) {
            localError = "Limite máximo de ${NovaMediaHelper.MAX_STATUS_PHOTOS} mídias por postagem atingido."
            return
        }
        pickMultipleMediaLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
        )
    }

    val activePreviewBytes = when (activeDraft?.mediaType) {
        StatusMediaType.IMAGE -> activeDraft.mediaBytes
        StatusMediaType.VIDEO -> activeDraft.mediaThumbBytes
        else -> null
    }
    val previewBitmap = rememberDecodedBitmap(
        cacheKey = "status_composer_${activeDraft?.id}_${activePreviewBytes?.size}",
        bytes = activePreviewBytes
    )
    val effectiveError = errorMessage ?: localError
    val canPublish = when (activeTab) {
        StatusComposerTab.TEXT -> textCaption.trim().isNotEmpty()
        StatusComposerTab.MEDIA -> mediaDrafts.isNotEmpty()
    } && !isPublishing && !processingMedia

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Live Full-Screen Background: Active Photo/Video preview OR Differentiated Art Canvas
        if (activeTab == StatusComposerTab.MEDIA && activeDraft != null && previewBitmap != null) {
            Image(
                bitmap = previewBitmap,
                contentDescription = "Prévia do status",
                contentScale = ContentScale.Fit,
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
                        0f to Color.Black.copy(alpha = 0.56f),
                        0.26f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.86f)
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
            // Top Toolbar + Unified Mode Switcher (Mídia | Texto)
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

                    // Unified WhatsApp-style Mode Switcher: Mídia (Fotos & Vídeos) | Texto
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
                                Triple(StatusComposerTab.MEDIA, "Mídia", Icons.Rounded.PhotoLibrary),
                                Triple(StatusComposerTab.TEXT, "Texto", Icons.Rounded.TextFields)
                            ).forEach { (tab, label, icon) ->
                                val active = activeTab == tab
                                Surface(
                                    shape = CircleShape,
                                    color = if (active) colors.accent else Color.Transparent,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(enabled = !isPublishing && !processingMedia) {
                                            if (activeTab != tab) {
                                                activeTab = tab
                                                localError = null
                                                onClearError()
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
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

                    if (activeTab == StatusComposerTab.MEDIA && mediaDrafts.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                        ) {
                            Text(
                                text = "${safeSelectedIdx + 1}/${mediaDrafts.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.size(40.dp))
                    }
                }

                // Font/Align/Size/Highlight Toolbar (Text mode)
                if (activeTab == StatusComposerTab.TEXT) {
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

            // Center Canvas: WYSIWYG Text Editor OR Unified Multi-Media Picker / Preview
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
                            Text(processingLabel, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                    }

                    activeTab == StatusComposerTab.TEXT -> {
                        val pillBg = when (textHighlight) {
                            StatusTextHighlight.NONE -> Color.Transparent
                            StatusTextHighlight.DARK_PILL -> Color.Black.copy(alpha = 0.62f)
                            StatusTextHighlight.LIGHT_PILL -> Color.White.copy(alpha = 0.92f)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (textCaption.isNotEmpty()) pillBg else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (textCaption.isEmpty()) {
                                Text(
                                    text = "Digite seu status...",
                                    style = activeStyle.copy(color = Color.White.copy(alpha = 0.58f)),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            BasicTextField(
                                value = textCaption,
                                onValueChange = {
                                    textCaption = it.take(280)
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

                    mediaDrafts.isEmpty() -> {
                        // Unified Photos + Videos Picker Card (WhatsApp style)
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    text = "Fotos e vídeos no Status",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Selecione até ${NovaMediaHelper.MAX_STATUS_PHOTOS} fotos ou vídeos em uma única postagem · Vídeos de até 1 minuto",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.accent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(enabled = !isPublishing) { launchGalleryPicker() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 13.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Galeria (Fotos e Vídeos)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable(enabled = !isPublishing) { requestCamera("PHOTO") }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 11.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Tirar foto", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable(enabled = !isPublishing) { requestCamera("VIDEO") }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 11.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Gravar (1 min)", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    activeDraft?.mediaType == StatusMediaType.VIDEO -> {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                Text(
                                    text = "Vídeo ${NovaMediaHelper.formatDuration(activeDraft.mediaDurationMs)} · ${NovaMediaHelper.formatFileSize(activeDraft.mediaBytes.size.toLong())}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Strip: Background Picker (Text) OR Filmstrip + Per-Slide Caption (Media) + Publish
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

                if (activeTab == StatusComposerTab.TEXT) {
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
                } else if (activeDraft != null) {
                    // WhatsApp-style Filmstrip Tray (up to 15 photos/videos)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(mediaDrafts, key = { _, item -> item.id }) { idx, item ->
                            val isSelected = idx == safeSelectedIdx
                            val thumbBytes = if (item.mediaType == StatusMediaType.IMAGE) item.mediaBytes else item.mediaThumbBytes
                            val thumbBitmap = rememberDecodedBitmap(
                                cacheKey = "status_strip_${item.id}_${thumbBytes?.size}",
                                bytes = thumbBytes
                            )
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) colors.accent else Color.White.copy(alpha = 0.30f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .clickable(enabled = !isPublishing) { selectedDraftIndex = idx }
                            ) {
                                if (thumbBitmap != null) {
                                    Image(
                                        bitmap = thumbBitmap,
                                        contentDescription = "Mídia ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                                if (item.mediaType == StatusMediaType.VIDEO) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.62f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "▶ ${NovaMediaHelper.formatDuration(item.mediaDurationMs)}",
                                            fontSize = 9.sp,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (isSelected && !isPublishing) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.78f))
                                            .clickable {
                                                val updated = mediaDrafts.toMutableList().apply { removeAt(idx) }
                                                mediaDrafts = updated
                                                selectedDraftIndex = idx.coerceAtMost((updated.size - 1).coerceAtLeast(0))
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remover mídia", tint = Color.White, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }

                        if (mediaDrafts.size < NovaMediaHelper.MAX_STATUS_BATCH_ITEMS && !isPublishing) {
                            item(key = "add_gallery") {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(12.dp))
                                        .clickable { launchGalleryPicker() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Adicionar da galeria", tint = Color.White, modifier = Modifier.size(20.dp))
                                        Text("Galeria", fontSize = 9.sp, color = Color.White.copy(alpha = 0.85f))
                                    }
                                }
                            }
                            item(key = "add_cam_photo") {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(1.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(12.dp))
                                        .clickable { requestCamera("PHOTO") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.PhotoCamera, contentDescription = "Tirar foto", tint = Color.White, modifier = Modifier.size(18.dp))
                                        Text("Foto", fontSize = 9.sp, color = Color.White.copy(alpha = 0.85f))
                                    }
                                }
                            }
                            item(key = "add_cam_video") {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(1.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(12.dp))
                                        .clickable { requestCamera("VIDEO") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.Videocam, contentDescription = "Gravar vídeo", tint = Color.White, modifier = Modifier.size(18.dp))
                                        Text("Vídeo", fontSize = 9.sp, color = Color.White.copy(alpha = 0.85f))
                                    }
                                }
                            }
                        }
                    }

                    // Per-slide optional caption input
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f))
                            .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (activeDraft.caption.isEmpty()) {
                            val hint = if (activeDraft.mediaType == StatusMediaType.VIDEO) {
                                "Legenda deste vídeo (opcional)..."
                            } else {
                                "Legenda desta foto (opcional)..."
                            }
                            Text(hint, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.65f))
                        }
                        BasicTextField(
                            value = activeDraft.caption,
                            onValueChange = { newText ->
                                val trimmed = newText.take(280)
                                mediaDrafts = mediaDrafts.mapIndexed { idx, item ->
                                    if (idx == safeSelectedIdx) item.copy(caption = trimmed) else item
                                }
                            },
                            singleLine = true,
                            enabled = !isPublishing,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Bottom Footer + Publish CTA
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val photoCount = mediaDrafts.count { it.mediaType == StatusMediaType.IMAGE }
                    val videoCount = mediaDrafts.count { it.mediaType == StatusMediaType.VIDEO }
                    val footerInfo = when {
                        activeTab == StatusComposerTab.TEXT ->
                            "${textCaption.length}/280 · ${selectedArt.label} · ${fontStyle.label}"
                        mediaDrafts.isEmpty() ->
                            "Até ${NovaMediaHelper.MAX_STATUS_PHOTOS} fotos · vídeos até 1 min"
                        photoCount > 0 && videoCount > 0 ->
                            "$photoCount foto(s) · $videoCount vídeo(s) · 24h"
                        videoCount > 0 ->
                            "$videoCount vídeo(s) (máx. 1 min) · 24h"
                        else ->
                            "$photoCount/${NovaMediaHelper.MAX_STATUS_PHOTOS} foto(s) · 24h"
                    }
                    Text(
                        text = footerInfo,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    )

                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canPublish) {
                                if (activeTab == StatusComposerTab.TEXT) {
                                    onPublish(
                                        textCaption,
                                        selectedArt,
                                        fontStyle,
                                        textAlign,
                                        textSize,
                                        textHighlight,
                                        StatusMediaType.TEXT,
                                        null,
                                        null,
                                        null,
                                        0L
                                    )
                                } else {
                                    onPublishBatch(mediaDrafts)
                                }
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
                                Text(publishProgress ?: "Publicando...", color = Color.White, style = MaterialTheme.typography.labelLarge)
                            } else {
                                val btnText = if (activeTab == StatusComposerTab.MEDIA && mediaDrafts.size > 1) {
                                    "Publicar (${mediaDrafts.size})"
                                } else {
                                    "Publicar"
                                }
                                Text(btnText, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Publicar status", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
