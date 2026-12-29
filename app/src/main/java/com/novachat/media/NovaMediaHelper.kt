package com.novachat.media

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.ContactsContract
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.novachat.data.AttachmentPayload
import com.novachat.model.MessageType
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object NovaMediaHelper {
    const val MAX_INLINE_BYTES = 600_000
    const val CHUNK_SIZE_BYTES = 580_000
    const val MAX_IMAGE_INPUT_BYTES = 50L * 1024L * 1024L // 50 MB source image
    const val MAX_VIDEO_UPLOAD_BYTES = 25L * 1024L * 1024L // 25 MB current storage cap
    const val MAX_DOC_UPLOAD_BYTES = 20L * 1024L * 1024L // 20 MB documents
    const val MAX_MEDIA_UPLOAD_BYTES = MAX_VIDEO_UPLOAD_BYTES
    const val MAX_STATUS_PHOTOS = 15
    const val MAX_STATUS_BATCH_ITEMS = 15
    const val MAX_STATUS_VIDEO_DURATION_SEC = 60
    const val MAX_STATUS_VIDEO_DURATION_MS = 60_999L // Accepts full 1:00 videos including camera GOP rounding
    const val MAX_STATUS_BATCH_TOTAL_BYTES = 45L * 1024L * 1024L // Safe RAM budget per batch
    private const val VIDEO_COMPRESS_TRIGGER_BYTES = 18L * 1024L * 1024L

    private const val MAX_IMAGE_DIMENSION = 1600
    private const val MAX_IMAGE_TARGET_BYTES = 560_000
    private const val MAX_THUMB_DIMENSION = 480

    fun authority(context: Context): String = "${context.packageName}.fileprovider"

    fun createTempCameraImageUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera_media").apply { mkdirs() }
        val file = File(dir, "img_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, authority(context), file)
        return uri to file
    }

    fun createTempCameraVideoUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera_media").apply { mkdirs() }
        val file = File(dir, "vid_${System.currentTimeMillis()}.mp4")
        val uri = FileProvider.getUriForFile(context, authority(context), file)
        return uri to file
    }

    suspend fun prepareImageFromFile(
        context: Context,
        file: File,
        caption: String = ""
    ): Result<AttachmentPayload> = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists() || file.length() <= 0L) {
                error("Não foi possível ler a foto capturada.")
            }
            if (file.length() > MAX_IMAGE_INPUT_BYTES) {
                error("A imagem excede o limite máximo de 50 MB.")
            }
            val uri = FileProvider.getUriForFile(context, authority(context), file)
            prepareImage(context, uri, caption).getOrThrow()
        }
    }

    suspend fun prepareImage(
        context: Context,
        uri: Uri,
        caption: String = ""
    ): Result<AttachmentPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val reportedSize = queryFileSize(context, uri)
            if (reportedSize != null && reportedSize > MAX_IMAGE_INPUT_BYTES) {
                error("A imagem excede o limite máximo de 50 MB.")
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val boundsStream = resolver.openInputStream(uri)
                ?: error("Não foi possível abrir a imagem selecionada.")
            boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                error("Imagem inválida ou formato não suportado.")
            }

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > MAX_IMAGE_DIMENSION * 2 ||
                bounds.outHeight / sampleSize > MAX_IMAGE_DIMENSION * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decodeStream = resolver.openInputStream(uri)
                ?: error("Não foi possível abrir a imagem selecionada.")
            val rawBitmap = decodeStream.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                ?: error("Não foi possível decodificar a imagem selecionada.")

            val rotated = rotateByExif(context, uri, rawBitmap)
            val scaled = scaleDownIfNeeded(rotated, MAX_IMAGE_DIMENSION)
            if (rotated !== rawBitmap) rawBitmap.recycle()
            if (scaled !== rotated) rotated.recycle()

            val compressed = compressJpegToTarget(scaled, MAX_IMAGE_TARGET_BYTES)
            scaled.recycle()
            if (compressed.isEmpty()) {
                error("Falha ao processar a imagem selecionada.")
            }

            val fileName = sanitizeFileName(queryDisplayName(context, uri) ?: "foto_${System.currentTimeMillis()}.jpg")
            AttachmentPayload(
                messageType = MessageType.IMAGE,
                caption = caption.trim(),
                mediaBytes = compressed,
                mediaMime = "image/jpeg",
                mediaFileName = fileName,
                mediaSizeBytes = compressed.size.toLong()
            )
        }
    }

    suspend fun prepareVideoFromFile(
        context: Context,
        file: File,
        caption: String = ""
    ): Result<AttachmentPayload> = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists() || file.length() <= 0L) {
                error("Não foi possível ler o vídeo gravado.")
            }
            val uri = FileProvider.getUriForFile(context, authority(context), file)
            prepareVideo(context, uri, caption).getOrThrow()
        }
    }

    suspend fun prepareVideo(
        context: Context,
        uri: Uri,
        caption: String = ""
    ): Result<AttachmentPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val reportedSize = queryFileSize(context, uri)
            var tempCompressedFile: File? = null
            var effectiveUri = uri

            // Automatically compress heavy 1080p/4K videos so 1-minute smartphone videos fit smoothly
            if (reportedSize == null || reportedSize > VIDEO_COMPRESS_TRIGGER_BYTES) {
                val compressed = NovaVideoCompressor.compressForUpload(context, uri).getOrNull()
                if (compressed != null && compressed.exists() && compressed.length() > 0L) {
                    val useCompressed = reportedSize == null || compressed.length() < reportedSize
                    if (useCompressed) {
                        tempCompressedFile = compressed
                        effectiveUri = Uri.fromFile(compressed)
                    } else {
                        runCatching { compressed.delete() }
                    }
                }
            }

            try {
                val bytes = if (tempCompressedFile != null) {
                    if (tempCompressedFile.length() > MAX_VIDEO_UPLOAD_BYTES) {
                        error("O vídeo ainda excede o limite máximo de 25 MB. Escolha um vídeo mais curto.")
                    }
                    tempCompressedFile.readBytes()
                } else {
                    readUriBytesWithLimit(
                        context = context,
                        uri = effectiveUri,
                        maxBytes = MAX_VIDEO_UPLOAD_BYTES,
                        overLimitMessage = "O vídeo excede o limite máximo de 25 MB. Escolha um vídeo mais curto."
                    )
                }
                if (bytes.isEmpty()) error("Vídeo vazio ou ilegível.")

                var durationMs = 0L
                var thumbBytes: ByteArray? = null
                val retriever = MediaMetadataRetriever()
                try {
                    if (tempCompressedFile != null) {
                        retriever.setDataSource(tempCompressedFile.absolutePath)
                    } else {
                        retriever.setDataSource(context, effectiveUri)
                    }
                    durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.frameAtTime
                    if (frame != null) {
                        val thumb = scaleDownIfNeeded(frame, MAX_THUMB_DIMENSION)
                        if (thumb !== frame) frame.recycle()
                        thumbBytes = compressJpegToTarget(thumb, 42_000)
                        thumb.recycle()
                    }
                } catch (_: Exception) {
                    // Keep video sendable even if OEM codec fails thumbnail extraction
                } finally {
                    runCatching { retriever.release() }
                }

                val mime = if (tempCompressedFile != null) {
                    "video/mp4"
                } else {
                    resolver.getType(uri)?.takeIf { it.startsWith("video/") } ?: "video/mp4"
                }
                val fileName = sanitizeFileName(queryDisplayName(context, uri) ?: "video_${System.currentTimeMillis()}.mp4")
                AttachmentPayload(
                    messageType = MessageType.VIDEO,
                    caption = caption.trim(),
                    mediaBytes = bytes,
                    mediaThumbBytes = thumbBytes,
                    mediaMime = mime,
                    mediaFileName = fileName,
                    mediaSizeBytes = bytes.size.toLong(),
                    mediaDurationMs = durationMs
                )
            } finally {
                tempCompressedFile?.let { runCatching { it.delete() } }
            }
        }
    }

    fun isVideoUri(context: Context, uri: Uri): Boolean {
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        if (mime.startsWith("video/", ignoreCase = true)) return true
        if (mime.startsWith("image/", ignoreCase = true)) return false
        val name = queryDisplayName(context, uri).orEmpty().lowercase(Locale.US)
        return name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".mov") ||
            name.endsWith(".webm") || name.endsWith(".3gp") || name.endsWith(".m4v")
    }

    suspend fun prepareStatusVideoFromFile(
        context: Context,
        file: File,
        caption: String = ""
    ): Result<AttachmentPayload> = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists() || file.length() <= 0L) {
                error("Não foi possível ler o vídeo gravado.")
            }
            val uri = FileProvider.getUriForFile(context, authority(context), file)
            prepareStatusVideo(context, uri, caption).getOrThrow()
        }
    }

    suspend fun prepareStatusVideo(
        context: Context,
        uri: Uri,
        caption: String = ""
    ): Result<AttachmentPayload> = withContext(Dispatchers.IO) {
        runCatching {
            // Validate 1-minute duration BEFORE compressing or loading bytes into RAM
            val preDurationMs = probeVideoDurationMs(context, uri)
            if (preDurationMs > MAX_STATUS_VIDEO_DURATION_MS) {
                error("Vídeo muito longo (${formatDuration(preDurationMs)}). No Status, o limite é de no máximo 1 minuto (1:00).")
            }
            val payload = prepareVideo(context, uri, caption).getOrThrow()
            if (payload.mediaDurationMs > MAX_STATUS_VIDEO_DURATION_MS) {
                error("Vídeo muito longo (${formatDuration(payload.mediaDurationMs)}). No Status, o limite é de no máximo 1 minuto (1:00).")
            }
            payload
        }
    }

    private fun probeVideoDurationMs(context: Context, uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun prepareDocument(
        context: Context,
        uri: Uri,
        caption: String = ""
    ): Result<AttachmentPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bytes = readUriBytesWithLimit(
                context = context,
                uri = uri,
                maxBytes = MAX_DOC_UPLOAD_BYTES,
                overLimitMessage = "O documento excede o limite atual de 20 MB."
            )
            if (bytes.isEmpty()) error("O documento selecionado está vazio.")

            val rawName = queryDisplayName(context, uri) ?: "documento_${System.currentTimeMillis()}"
            val fileName = sanitizeFileName(rawName)
            val mime = resolver.getType(uri)
                ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(fileName.substringAfterLast('.', "").lowercase())
                ?: "application/octet-stream"

            AttachmentPayload(
                messageType = MessageType.DOCUMENT,
                caption = caption.trim(),
                mediaBytes = bytes,
                mediaMime = mime,
                mediaFileName = fileName,
                mediaSizeBytes = bytes.size.toLong()
            )
        }
    }

    fun readPickedPhoneContact(context: Context, uri: Uri): Result<Pair<String, String>> = runCatching {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) error("Não foi possível ler o contato selecionado.")
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null)?.trim().orEmpty().ifBlank { "Contato" }
            val number = (if (numIdx >= 0) cursor.getString(numIdx) else null)?.trim().orEmpty()
            name.take(40) to number.take(32)
        } ?: error("Não foi possível acessar o contato selecionado.")
    }

    fun getCachedFile(context: Context, messageId: String, fileName: String?, mime: String?): File? {
        val file = targetCacheFile(context, messageId, fileName, mime)
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    fun cacheFile(context: Context, messageId: String, fileName: String?, mime: String?, bytes: ByteArray): File {
        val file = targetCacheFile(context, messageId, fileName, mime)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
        return file
    }

    fun openFileExternally(context: Context, file: File, mime: String?): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(context, authority(context), file)
        val resolvedMime = mime?.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase())
            ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, resolvedMime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            error("Nenhum aplicativo instalado para abrir este tipo de arquivo.")
        }
    }

    suspend fun prepareAvatarPhoto(
        context: Context,
        uri: Uri
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val reportedSize = queryFileSize(context, uri)
            if (reportedSize != null && reportedSize > MAX_IMAGE_INPUT_BYTES) {
                error("A foto de perfil excede o limite de 50 MB.")
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val boundsStream = resolver.openInputStream(uri)
                ?: error("Não foi possível abrir a foto selecionada.")
            boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                error("Imagem inválida.")
            }
            var sample = 1
            while (bounds.outWidth / sample > 768 || bounds.outHeight / sample > 768) {
                sample *= 2
            }
            val decodeStream = resolver.openInputStream(uri)
                ?: error("Não foi possível abrir a foto selecionada.")
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = decodeStream.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: error("Não foi possível decodificar a foto.")
            val rotated = rotateByExif(context, uri, raw)
            if (rotated !== raw) raw.recycle()
            cropAndCompressAvatar(rotated)
        }
    }

    suspend fun prepareAvatarPhotoFromFile(
        file: File
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists() || file.length() <= 0L) {
                error("Não foi possível abrir a foto capturada.")
            }
            if (file.length() > MAX_IMAGE_INPUT_BYTES) {
                error("A foto de perfil excede o limite de 50 MB.")
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                error("Foto capturada inválida.")
            }
            var sample = 1
            while (bounds.outWidth / sample > 768 || bounds.outHeight / sample > 768) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                ?: error("Não foi possível decodificar a foto capturada.")
            val orientation = runCatching {
                ExifInterface(file.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            val rotated = if (degrees == 0f) raw else {
                val m = Matrix().apply { postRotate(degrees) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                    if (it !== raw) raw.recycle()
                }
            }
            cropAndCompressAvatar(rotated)
        }
    }

    private fun cropAndCompressAvatar(bitmap: Bitmap): ByteArray {
        val side = min(bitmap.width, bitmap.height).coerceAtLeast(1)
        val startX = ((bitmap.width - side) / 2).coerceAtLeast(0)
        val startY = ((bitmap.height - side) / 2).coerceAtLeast(0)
        val square = Bitmap.createBitmap(bitmap, startX, startY, side, side)
        if (square !== bitmap) bitmap.recycle()
        val scaled = scaleDownIfNeeded(square, 384)
        if (scaled !== square) square.recycle()
        val bytes = compressJpegToTarget(scaled, 85_000)
        scaled.recycle()
        if (bytes.isEmpty()) error("Falha ao processar a foto de perfil.")
        return bytes
    }

    fun shareTextExternally(context: Context, text: String): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "Compartilhar mensagem").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareFileExternally(context: Context, file: File, mime: String?, caption: String? = null): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(context, authority(context), file)
        val resolvedMime = mime?.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase())
            ?: "*/*"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = resolvedMime
            putExtra(Intent.EXTRA_STREAM, uri)
            if (!caption.isNullOrBlank()) putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Compartilhar mídia").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun openDialer(context: Context, phone: String): Result<Unit> = runCatching {
        val clean = phone.filter { it.isDigit() || it == '+' }
        if (clean.isEmpty()) error("Número de telefone inválido.")
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024L
        val mb = kb * 1024L
        val gb = mb * 1024L
        return when {
            bytes < kb -> "$bytes B"
            bytes < mb -> "${(bytes / kb.toDouble()).roundToInt()} KB"
            bytes < gb -> String.format(Locale("pt", "BR"), "%.1f MB", bytes / mb.toDouble())
            else -> String.format(Locale("pt", "BR"), "%.1f GB", bytes / gb.toDouble())
        }
    }

    fun formatDuration(durationMs: Long): String {
        val totalSec = max(0L, durationMs / 1000L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }

    fun sanitizeFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace("..", "")
            .replace(Regex("[^A-Za-z0-9._\\- ]"), "_")
            .trim()
        return base.ifBlank { "arquivo" }.take(80)
    }

    private fun targetCacheFile(context: Context, messageId: String, fileName: String?, mime: String?): File {
        val dir = File(context.cacheDir, "media_cache")
        val safeId = messageId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "media" }
        val extFromName = fileName?.substringAfterLast('.', "")?.filter { it.isLetterOrDigit() }?.lowercase().orEmpty()
        val extFromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }.orEmpty()
        val ext = extFromName.ifBlank { extFromMime }.ifBlank { "bin" }.take(8)
        return File(dir, "${safeId}.$ext")
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun queryFileSize(context: Context, uri: Uri): Long? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
            }
        }.getOrNull()
    }

    private fun readUriBytesWithLimit(
        context: Context,
        uri: Uri,
        maxBytes: Long,
        overLimitMessage: String
    ): ByteArray {
        val reportedSize = queryFileSize(context, uri)
        if (reportedSize != null && reportedSize > maxBytes) {
            error(overLimitMessage)
        }
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Não foi possível abrir o arquivo selecionado.")
        return input.use { stream ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(32 * 1024)
            var total = 0L
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    error(overLimitMessage)
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        }
    }

    private fun rotateByExif(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val w = max(1, (bitmap.width * ratio).roundToInt())
        val h = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun compressJpegToTarget(bitmap: Bitmap, maxBytes: Int): ByteArray {
        val qualities = intArrayOf(84, 74, 64, 54, 42)
        var last = ByteArray(0)
        for (q in qualities) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, q, out)
            last = out.toByteArray()
            if (last.size <= maxBytes) return last
        }
        return last
    }

    fun normalizeAmplitude(maxAmp: Int): Float = min(1f, max(0.08f, maxAmp / 18000f))
}
