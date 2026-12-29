package com.novachat.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class VoicePlaybackState(
    val playingMessageId: String? = null,
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f
)

class NovaVoiceRecorder {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    fun start(context: Context): Result<Unit> = runCatching {
        cancel()
        val dir = File(context.cacheDir, "camera_media").apply { mkdirs() }
        val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        rec.setAudioSource(MediaRecorder.AudioSource.MIC)
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        rec.setAudioEncodingBitRate(24_000)
        rec.setAudioSamplingRate(22_050)
        rec.setAudioChannels(1)
        rec.setMaxDuration(180_000) // 3 min max (~540 KB)
        rec.setOutputFile(file.absolutePath)
        rec.prepare()
        rec.start()
        recorder = rec
        outputFile = file
        startedAtMs = System.currentTimeMillis()
    }.onFailure {
        cancel()
    }

    fun elapsedMs(): Long = if (startedAtMs > 0L) (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L) else 0L

    fun currentAmplitude(): Float {
        val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        return NovaMediaHelper.normalizeAmplitude(amp)
    }

    fun stopAndRead(): Result<Pair<ByteArray, Long>> = runCatching {
        val rec = recorder ?: error("Nenhuma gravação ativa.")
        val file = outputFile ?: error("Arquivo de áudio indisponível.")
        val duration = elapsedMs()
        try {
            rec.stop()
        } finally {
            runCatching { rec.reset() }
            runCatching { rec.release() }
            recorder = null
            startedAtMs = 0L
        }
        if (duration < 450L || !file.exists() || file.length() < 256L) {
            runCatching { file.delete() }
            outputFile = null
            error("Áudio muito curto. Segure ou grave por pelo menos 1 segundo.")
        }
        val bytes = file.readBytes()
        runCatching { file.delete() }
        outputFile = null
        bytes to duration
    }.onFailure {
        cancel()
    }

    fun cancel() {
        recorder?.let { rec ->
            runCatching { rec.stop() }
            runCatching { rec.reset() }
            runCatching { rec.release() }
        }
        recorder = null
        startedAtMs = 0L
        outputFile?.let { runCatching { it.delete() } }
        outputFile = null
    }
}

class NovaVoicePlayer {
    private var player: MediaPlayer? = null
    private var tickerJob: Job? = null
    private var desiredSpeed: Float = 1.0f

    private val _state = MutableStateFlow(VoicePlaybackState())
    val state: StateFlow<VoicePlaybackState> = _state.asStateFlow()

    fun cyclePlaybackSpeed(): Float {
        val next = when {
            desiredSpeed < 1.25f -> 1.5f
            desiredSpeed < 1.75f -> 2.0f
            else -> 1.0f
        }
        desiredSpeed = next
        player?.let { mp ->
            runCatching {
                val wasPlaying = mp.isPlaying
                mp.playbackParams = mp.playbackParams.setSpeed(next)
                if (!wasPlaying && mp.isPlaying) {
                    mp.pause()
                }
            }
        }
        _state.value = _state.value.copy(playbackSpeed = next)
        return next
    }

    fun seekToFraction(messageId: String, fraction: Float) {
        val current = _state.value
        val mp = player ?: return
        if (current.playingMessageId != messageId) return
        val clamped = fraction.coerceIn(0f, 1f)
        val dur = runCatching { mp.duration.toLong() }.getOrDefault(current.durationMs).coerceAtLeast(1L)
        val targetMs = (dur * clamped).toLong().coerceIn(0L, dur)
        runCatching {
            mp.seekTo(targetMs.toInt())
            _state.value = current.copy(
                progress = clamped,
                positionMs = targetMs,
                durationMs = dur
            )
        }
    }

    fun togglePlay(
        context: Context,
        messageId: String,
        bytes: ByteArray,
        scope: CoroutineScope,
        onError: (String) -> Unit = {}
    ) {
        val current = _state.value
        val activePlayer = player
        if (current.playingMessageId == messageId && activePlayer != null) {
            if (current.isPlaying) {
                runCatching { activePlayer.pause() }
                tickerJob?.cancel()
                _state.value = current.copy(isPlaying = false, playbackSpeed = desiredSpeed)
            } else {
                runCatching {
                    activePlayer.playbackParams = activePlayer.playbackParams.setSpeed(desiredSpeed)
                    if (!activePlayer.isPlaying) activePlayer.start()
                }
                _state.value = current.copy(isPlaying = true, playbackSpeed = desiredSpeed)
                startTicker(scope, messageId)
            }
            return
        }

        stopAndRelease(preserveSpeed = true)
        runCatching {
            val file = NovaMediaHelper.cacheFile(context, messageId, "voice_$messageId.m4a", "audio/mp4", bytes)
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                runCatching {
                    if (desiredSpeed != 1.0f) {
                        playbackParams = playbackParams.setSpeed(desiredSpeed)
                    }
                }
                setOnCompletionListener {
                    tickerJob?.cancel()
                    _state.value = VoicePlaybackState(playbackSpeed = desiredSpeed)
                    runCatching { it.release() }
                    if (player === it) player = null
                }
                if (!isPlaying) start()
            }
            player = mp
            val dur = mp.duration.toLong().coerceAtLeast(1L)
            _state.value = VoicePlaybackState(
                playingMessageId = messageId,
                isPlaying = true,
                progress = 0f,
                positionMs = 0L,
                durationMs = dur,
                playbackSpeed = desiredSpeed
            )
            startTicker(scope, messageId)
        }.onFailure {
            stopAndRelease(preserveSpeed = true)
            onError("Não foi possível reproduzir este áudio.")
        }
    }

    private fun startTicker(scope: CoroutineScope, messageId: String) {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = player ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (!playing) break
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                val dur = runCatching { mp.duration.toLong() }.getOrDefault(1L).coerceAtLeast(1L)
                _state.value = VoicePlaybackState(
                    playingMessageId = messageId,
                    isPlaying = true,
                    progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                    positionMs = pos,
                    durationMs = dur,
                    playbackSpeed = desiredSpeed
                )
                delay(80L)
            }
        }
    }

    fun stopAndRelease(preserveSpeed: Boolean = false) {
        tickerJob?.cancel()
        tickerJob = null
        player?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        player = null
        if (!preserveSpeed) desiredSpeed = 1.0f
        _state.value = VoicePlaybackState(playbackSpeed = desiredSpeed)
    }
}
