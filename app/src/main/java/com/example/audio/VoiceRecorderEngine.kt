package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VoiceRecorderStatus {
  IDLE,
  RECORDING,
  PAUSED,
  STOPPED,
  PLAYING_PREVIEW,
  ERROR,
}

data class VoiceRecorderState(
  val status: VoiceRecorderStatus = VoiceRecorderStatus.IDLE,
  val elapsedMs: Long = 0L,
  val previewPositionMs: Long = 0L,
  val previewDurationMs: Long = 0L,
  val recordedFilePath: String? = null,
  val recordedUri: Uri? = null,
  val errorMessage: String? = null,
)

class VoiceRecorderEngine(
  private val context: Context,
  private val onBeforeRecordStart: () -> Unit = {},
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private var mediaRecorder: MediaRecorder? = null
  private var previewPlayer: MediaPlayer? = null
  private var tickerJob: Job? = null
  private var previewTickerJob: Job? = null
  private var outputFile: File? = null

  private var accumulatedElapsedMs: Long = 0L
  private var segmentStartClockMs: Long = 0L

  private val _state = MutableStateFlow(VoiceRecorderState())
  val state: StateFlow<VoiceRecorderState> = _state.asStateFlow()

  fun startRecording() {
    onBeforeRecordStart()
    stopPreviewOnly()
    releaseRecorderOnly()
    runCatching { outputFile?.delete() }

    val dir = File(context.cacheDir, "recordings").apply { mkdirs() }
    val targetFile = File(dir, "noor_voice_${System.currentTimeMillis()}.m4a")
    outputFile = targetFile

    try {
      val recorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          MediaRecorder(context)
        } else {
          @Suppress("DEPRECATION")
          MediaRecorder()
        }
      recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
      recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
      recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
      recorder.setAudioEncodingBitRate(128_000)
      recorder.setAudioSamplingRate(44_100)
      recorder.setOutputFile(targetFile.absolutePath)
      recorder.prepare()
      recorder.start()

      mediaRecorder = recorder
      accumulatedElapsedMs = 0L
      segmentStartClockMs = SystemClock.elapsedRealtime()
      _state.value =
        VoiceRecorderState(
          status = VoiceRecorderStatus.RECORDING,
          elapsedMs = 0L,
          recordedFilePath = targetFile.absolutePath,
          recordedUri = null,
          errorMessage = null,
        )
      startElapsedTicker()
    } catch (e: Exception) {
      releaseRecorderOnly()
      _state.update {
        it.copy(
          status = VoiceRecorderStatus.ERROR,
          errorMessage = e.localizedMessage ?: "Unable to start microphone recording.",
        )
      }
    }
  }

  fun pauseRecording() {
    if (_state.value.status != VoiceRecorderStatus.RECORDING) return
    val recorder = mediaRecorder ?: return
    try {
      recorder.pause()
      accumulatedElapsedMs += (SystemClock.elapsedRealtime() - segmentStartClockMs).coerceAtLeast(0L)
      tickerJob?.cancel()
      _state.update {
        it.copy(
          status = VoiceRecorderStatus.PAUSED,
          elapsedMs = accumulatedElapsedMs,
        )
      }
    } catch (e: Exception) {
      _state.update {
        it.copy(
          status = VoiceRecorderStatus.ERROR,
          errorMessage = e.localizedMessage ?: "Failed to pause recording.",
        )
      }
    }
  }

  fun resumeRecording() {
    if (_state.value.status != VoiceRecorderStatus.PAUSED) return
    val recorder = mediaRecorder ?: return
    try {
      recorder.resume()
      segmentStartClockMs = SystemClock.elapsedRealtime()
      _state.update { it.copy(status = VoiceRecorderStatus.RECORDING, errorMessage = null) }
      startElapsedTicker()
    } catch (e: Exception) {
      _state.update {
        it.copy(
          status = VoiceRecorderStatus.ERROR,
          errorMessage = e.localizedMessage ?: "Failed to resume recording.",
        )
      }
    }
  }

  fun stopRecording(): Uri? {
    val currentStatus = _state.value.status
    if (currentStatus != VoiceRecorderStatus.RECORDING && currentStatus != VoiceRecorderStatus.PAUSED) {
      return _state.value.recordedUri
    }
    tickerJob?.cancel()
    if (currentStatus == VoiceRecorderStatus.RECORDING) {
      accumulatedElapsedMs += (SystemClock.elapsedRealtime() - segmentStartClockMs).coerceAtLeast(0L)
    }
    val file = outputFile
    val stoppedCleanly =
      runCatching {
        mediaRecorder?.stop()
        true
      }.getOrDefault(false)
    releaseRecorderOnly()

    if (!stoppedCleanly || file == null || !file.exists() || file.length() <= 0L) {
      _state.value =
        VoiceRecorderState(
          status = VoiceRecorderStatus.ERROR,
          errorMessage = "Recording was too short or empty. Please try again.",
        )
      return null
    }

    val uri = Uri.fromFile(file)
    _state.value =
      VoiceRecorderState(
        status = VoiceRecorderStatus.STOPPED,
        elapsedMs = accumulatedElapsedMs.coerceAtLeast(1000L),
        previewPositionMs = 0L,
        previewDurationMs = accumulatedElapsedMs.coerceAtLeast(1000L),
        recordedFilePath = file.absolutePath,
        recordedUri = uri,
        errorMessage = null,
      )
    return uri
  }

  fun togglePreviewPlayback() {
    val file = outputFile
    if (file == null || !file.exists() || file.length() <= 0L) {
      _state.update { it.copy(errorMessage = "No recorded audio available to preview.") }
      return
    }
    if (_state.value.status == VoiceRecorderStatus.PLAYING_PREVIEW) {
      stopPreviewOnly()
      _state.update {
        it.copy(status = VoiceRecorderStatus.STOPPED, previewPositionMs = 0L)
      }
      return
    }
    stopPreviewOnly()
    try {
      val player = MediaPlayer().apply {
        setDataSource(file.absolutePath)
        prepare()
        setOnCompletionListener {
          previewTickerJob?.cancel()
          _state.update { st ->
            st.copy(status = VoiceRecorderStatus.STOPPED, previewPositionMs = 0L)
          }
          stopPreviewOnly()
        }
        start()
      }
      previewPlayer = player
      val dur = player.duration.toLong().coerceAtLeast(_state.value.elapsedMs)
      _state.update {
        it.copy(
          status = VoiceRecorderStatus.PLAYING_PREVIEW,
          previewDurationMs = dur,
          previewPositionMs = 0L,
          errorMessage = null,
        )
      }
      previewTickerJob =
        scope.launch {
          while (_state.value.status == VoiceRecorderStatus.PLAYING_PREVIEW) {
            val pos = runCatching { previewPlayer?.currentPosition?.toLong() }.getOrNull() ?: 0L
            _state.update { it.copy(previewPositionMs = pos.coerceAtLeast(0L)) }
            delay(200L)
          }
        }
    } catch (e: Exception) {
      stopPreviewOnly()
      _state.update {
        it.copy(
          status = VoiceRecorderStatus.STOPPED,
          errorMessage = e.localizedMessage ?: "Unable to preview recorded audio.",
        )
      }
    }
  }

  fun discardRecording() {
    tickerJob?.cancel()
    stopPreviewOnly()
    releaseRecorderOnly()
    runCatching { outputFile?.delete() }
    outputFile = null
    accumulatedElapsedMs = 0L
    _state.value = VoiceRecorderState()
  }

  private fun startElapsedTicker() {
    tickerJob?.cancel()
    tickerJob =
      scope.launch {
        while (_state.value.status == VoiceRecorderStatus.RECORDING) {
          val liveTotal =
            accumulatedElapsedMs + (SystemClock.elapsedRealtime() - segmentStartClockMs).coerceAtLeast(0L)
          _state.update { it.copy(elapsedMs = liveTotal) }
          delay(200L)
        }
      }
  }

  private fun stopPreviewOnly() {
    previewTickerJob?.cancel()
    previewTickerJob = null
    runCatching {
      previewPlayer?.stop()
    }
    runCatching {
      previewPlayer?.release()
    }
    previewPlayer = null
  }

  private fun releaseRecorderOnly() {
    runCatching { mediaRecorder?.reset() }
    runCatching { mediaRecorder?.release() }
    mediaRecorder = null
  }

  fun release() {
    tickerJob?.cancel()
    stopPreviewOnly()
    releaseRecorderOnly()
    scope.cancel()
  }
}
