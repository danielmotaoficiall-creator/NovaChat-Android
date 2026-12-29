package com.novachat.media

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Hardware-accelerated on-device video compressor (WhatsApp-style 720p H.264 + AAC)
 * so any 1-minute smartphone video (1080p/4K) fits comfortably within upload limits
 * while preserving crisp quality and synchronized audio.
 */
object NovaVideoCompressor {

    @OptIn(UnstableApi::class)
    suspend fun compressForUpload(
        context: Context,
        sourceUri: Uri,
        targetBitrateBps: Int = 2_000_000,
        targetHeightPx: Int = 720
    ): Result<File> = withContext(Dispatchers.Main) {
        val outDir = File(context.cacheDir, "compressed_media").apply { mkdirs() }
        // Clean up stale temp files older than 30 minutes
        val cutoff = System.currentTimeMillis() - 30L * 60L * 1000L
        outDir.listFiles()?.forEach { f ->
            if (f.lastModified() < cutoff) runCatching { f.delete() }
        }
        val outFile = File(outDir, "opt_${System.currentTimeMillis()}.mp4")

        suspendCancellableCoroutine { cont ->
            val encoderFactory = DefaultEncoderFactory.Builder(context.applicationContext)
                .setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder()
                        .setBitrate(targetBitrateBps)
                        .build()
                )
                .build()

            val transformer = Transformer.Builder(context.applicationContext)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setEncoderFactory(encoderFactory)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) {
                            if (outFile.exists() && outFile.length() > 0L) {
                                cont.resume(Result.success(outFile))
                            } else {
                                runCatching { outFile.delete() }
                                cont.resume(Result.failure(IllegalStateException("Falha ao otimizar o vídeo.")))
                            }
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        runCatching { outFile.delete() }
                        if (cont.isActive) {
                            cont.resume(Result.failure(exportException))
                        }
                    }
                })
                .build()

            val effects = Effects(
                emptyList(),
                listOf(Presentation.createForHeight(targetHeightPx))
            )
            val editedItem = EditedMediaItem.Builder(MediaItem.fromUri(sourceUri))
                .setEffects(effects)
                .build()

            cont.invokeOnCancellation {
                runCatching { transformer.cancel() }
                runCatching { outFile.delete() }
            }

            try {
                transformer.start(editedItem, outFile.absolutePath)
            } catch (t: Throwable) {
                runCatching { outFile.delete() }
                if (cont.isActive) {
                    cont.resume(Result.failure(t))
                }
            }
        }
    }
}
