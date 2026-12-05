package com.example.media

import android.content.Context
import android.media.AudioManager
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.min

/**
 * Estado en tiempo real de la grabación o reproducción del audio del sticker.
 */
data class AudioUiState(
    val isRecording: Boolean = false,
    val isPlaying: Boolean = false,
    val playingStickerId: String? = null,
    val elapsedMs: Long = 0L,
    val durationMs: Long = 0L,
    val waveform: List<Float> = emptyList()
)

/**
 * Motor de audio local: graba notas de voz con MediaRecorder, reproduce con MediaPlayer
 * y recorta audios elegidos del teléfono al máximo configurado.
 */
class AudioEngine(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var meterJob: Job? = null
    private var playbackJob: Job? = null
    private var recordingStartTimeMs: Long = 0L
    private var activeRecordingFile: File? = null

    private val _state = MutableStateFlow(AudioUiState())
    val state: StateFlow<AudioUiState> = _state.asStateFlow()

    /**
     * Inicia la grabación de audio .m4a (AAC) y actualiza la onda en vivo.
     */
    fun startRecording(
        scope: CoroutineScope,
        destFile: File,
        maxDurationSec: Int,
        onAutoStopped: (File, Long) -> Unit,
        onError: (String) -> Unit
    ) {
        stopPlayback()
        stopRecorderInternal()
        destFile.parentFile?.mkdirs()

        try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setMaxDuration(maxDurationSec * 1000)
                setOutputFile(destFile.absolutePath)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                        val elapsed = (System.currentTimeMillis() - recordingStartTimeMs)
                            .coerceAtMost(maxDurationSec * 1000L)
                        finishRecordingInternal(elapsed)
                        onAutoStopped(destFile, elapsed)
                    }
                }
                prepare()
                start()
            }

            recorder = mr
            activeRecordingFile = destFile
            recordingStartTimeMs = System.currentTimeMillis()
            _state.value = AudioUiState(isRecording = true, waveform = emptyList())

            meterJob = scope.launch(Dispatchers.Main) {
                val maxMs = maxDurationSec * 1000L
                val bars = mutableListOf<Float>()
                while (isActive && _state.value.isRecording) {
                    val amp = try {
                        recorder?.maxAmplitude ?: 0
                    } catch (_: Exception) {
                        0
                    }
                    val normalized = (amp / 22000f).coerceIn(0.08f, 1f)
                    bars.add(normalized)
                    if (bars.size > 48) bars.removeAt(0)

                    val elapsed = (System.currentTimeMillis() - recordingStartTimeMs).coerceAtMost(maxMs)
                    _state.value = _state.value.copy(
                        elapsedMs = elapsed,
                        durationMs = elapsed,
                        waveform = bars.toList()
                    )
                    if (elapsed >= maxMs) {
                        finishRecordingInternal(maxMs)
                        onAutoStopped(destFile, maxMs)
                        break
                    }
                    delay(65L)
                }
            }
        } catch (e: Exception) {
            stopRecorderInternal()
            onError("No se pudo iniciar el micrófono: ${e.localizedMessage ?: "error"}")
        }
    }

    /**
     * Detiene la grabación manual y devuelve el archivo junto con su duración en ms.
     */
    fun stopRecording(): Pair<File, Long>? {
        val file = activeRecordingFile ?: return null
        val elapsed = (System.currentTimeMillis() - recordingStartTimeMs).coerceAtLeast(300L)
        finishRecordingInternal(elapsed)
        return if (file.exists() && file.length() > 0L) file to elapsed else null
    }

    private fun finishRecordingInternal(durationMs: Long) {
        meterJob?.cancel()
        meterJob = null
        stopRecorderInternal()
        _state.value = _state.value.copy(
            isRecording = false,
            durationMs = durationMs,
            elapsedMs = durationMs
        )
    }

    private fun stopRecorderInternal() {
        try {
            recorder?.apply {
                try {
                    stop()
                } catch (_: Exception) {
                }
                reset()
                release()
            }
        } catch (_: Exception) {
        }
        recorder = null
    }

    /**
     * Reproduce un archivo de audio (para escuchar antes de guardar o desde Inicio/Mi Pack).
     */
    fun playAudio(
        scope: CoroutineScope,
        audioFile: File,
        stickerId: String? = null,
        maxDurationMs: Long = 30_000L,
        onError: (String) -> Unit = {}
    ) {
        if (!audioFile.exists()) {
            onError("No se encontró el archivo de audio.")
            return
        }
        // Si ya estaba reproduciendo el mismo sticker, alternar pausa/detener
        if (_state.value.isPlaying && stickerId != null && _state.value.playingStickerId == stickerId) {
            stopPlayback()
            return
        }

        stopPlayback()
        try {
            val mp = MediaPlayer().apply {
                setDataSource(audioFile.absolutePath)
                prepare()
                start()
            }
            player = mp
            val totalDuration = min(mp.duration.toLong().coerceAtLeast(500L), maxDurationMs)
            _state.value = _state.value.copy(
                isPlaying = true,
                playingStickerId = stickerId,
                elapsedMs = 0L,
                durationMs = totalDuration
            )

            mp.setOnCompletionListener {
                stopPlayback()
            }

            playbackJob = scope.launch(Dispatchers.Main) {
                while (isActive && player != null) {
                    val pos = try {
                        player?.currentPosition?.toLong() ?: 0L
                    } catch (_: Exception) {
                        0L
                    }
                    _state.value = _state.value.copy(elapsedMs = pos)
                    if (pos >= maxDurationMs) {
                        stopPlayback()
                        break
                    }
                    delay(60L)
                }
            }
        } catch (e: Exception) {
            stopPlayback()
            onError("No se pudo reproducir el audio.")
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        try {
            player?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
        } catch (_: Exception) {
        }
        player = null
        _state.value = _state.value.copy(
            isPlaying = false,
            playingStickerId = null,
            elapsedMs = 0L
        )
    }

    /**
     * Reproduce un breve sonido de confirmación al compartir si el usuario activó el ajuste.
     */
    fun playShareCueSound() {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
            toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 130)
        } catch (_: Exception) {
        }
    }

    /**
     * Importa un audio elegido del teléfono (SAF) y lo recorta al máximo permitido si dura más.
     */
    suspend fun importAndTrimAudio(
        sourceUri: Uri,
        destFile: File,
        maxDurationSec: Int
    ): Result<Pair<File, Long>> = withContext(Dispatchers.IO) {
        try {
            destFile.parentFile?.mkdirs()
            val maxDurationUs = maxDurationSec * 1_000_000L
            val tempSource = File(context.cacheDir, "import_audio_tmp_${System.currentTimeMillis()}")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempSource).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("No se pudo leer el audio"))

            val durationMs = readAudioDurationMs(tempSource)
            var muxed = false

            if (durationMs > maxDurationSec * 1000L) {
                muxed = tryTrimWithMuxer(tempSource, destFile, maxDurationUs)
            }

            if (!muxed) {
                tempSource.copyTo(destFile, overwrite = true)
            }
            tempSource.delete()

            val finalDuration = min(
                readAudioDurationMs(destFile).coerceAtLeast(1000L),
                maxDurationSec * 1000L
            )
            Result.success(destFile to finalDuration)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun tryTrimWithMuxer(source: File, dest: File, maxDurationUs: Long): Boolean {
        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        return try {
            extractor = MediaExtractor().apply { setDataSource(source.absolutePath) }
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/mp4") || mime.contains("aac")) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            if (audioTrackIndex == -1 || audioFormat == null) return false

            extractor.selectTrack(audioTrackIndex)
            muxer = MediaMuxer(dest.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val dstTrack = muxer.addTrack(audioFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = android.media.MediaCodec.BufferInfo()

            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val sampleTime = extractor.sampleTime
                if (sampleTime > maxDurationUs) break

                info.offset = 0
                info.size = sampleSize
                info.presentationTimeUs = sampleTime
                info.flags = extractor.sampleFlags
                muxer.writeSampleData(dstTrack, buffer, info)
                extractor.advance()
            }
            muxer.stop()
            dest.exists() && dest.length() > 0L
        } catch (_: Exception) {
            false
        } finally {
            try {
                extractor?.release()
            } catch (_: Exception) {
            }
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun readAudioDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        stopPlayback()
        stopRecorderInternal()
        meterJob?.cancel()
    }
}
