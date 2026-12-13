package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.model.AmbienceType
import com.example.utils.AudioUrlValidator
import com.example.utils.UrlValidationResult
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AmbientAudioEngine(private val context: Context) {

  private var mediaPlayer: MediaPlayer? = null
  private var currentType: AmbienceType = AmbienceType.SERENE_DAWN
  private var currentVolume: Float = 0.35f
  @Volatile private var isPlayingState: Boolean = false

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var loadJob: Job? = null
  private val playGeneration = AtomicLong(0L)

  private val _activeUrlTrackId = MutableStateFlow<String?>(null)
  val activeUrlTrackId: StateFlow<String?> = _activeUrlTrackId.asStateFlow()

  private val _errorMessage = MutableStateFlow<String?>(null)
  val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

  fun start(type: AmbienceType, volume: Float) {
    val clampedVol = volume.coerceIn(0f, 1f)
    if (
      _activeUrlTrackId.value == null &&
        currentType == type &&
        (isPlayingState || loadJob?.isActive == true)
    ) {
      currentVolume = clampedVol
      runCatching { mediaPlayer?.setVolume(clampedVol, clampedVol) }
      return
    }
    currentType = type
    currentVolume = clampedVol
    _activeUrlTrackId.value = null
    _errorMessage.value = null

    val gen = playGeneration.incrementAndGet()
    loadJob?.cancel()
    loadJob =
      scope.launch {
        try {
          val file = ensureWavFile(type)
          withContext(Dispatchers.Main) {
            if (playGeneration.get() != gen) return@withContext
            stopInternal()
            val mp =
              MediaPlayer().apply {
                setAudioAttributes(
                  AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                )
                setDataSource(file.absolutePath)
                isLooping = true
                setVolume(currentVolume, currentVolume)
                setOnErrorListener { _, _, _ ->
                  isPlayingState = false
                  _errorMessage.value = "Ambient playback stopped unexpectedly"
                  stopInternal()
                  true
                }
                prepare()
                start()
              }
            mediaPlayer = mp
            isPlayingState = true
          }
        } catch (e: Exception) {
          isPlayingState = false
          _errorMessage.value = e.localizedMessage
        }
      }
  }

  fun startRemoteTrack(trackId: String, audioUrl: String, volume: Float) {
    currentVolume = volume.coerceIn(0f, 1f)
    _errorMessage.value = null

    when (val validation = AudioUrlValidator.validateHttpsAudioUrl(audioUrl)) {
      is UrlValidationResult.Invalid -> {
        isPlayingState = false
        _activeUrlTrackId.value = null
        _errorMessage.value = validation.reason
        return
      }
      is UrlValidationResult.Valid -> {
        val gen = playGeneration.incrementAndGet()
        loadJob?.cancel()
        _activeUrlTrackId.value = trackId
        try {
          stopInternal()
          val mp =
            MediaPlayer().apply {
              setAudioAttributes(
                AudioAttributes.Builder()
                  .setUsage(AudioAttributes.USAGE_MEDIA)
                  .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                  .build()
              )
              setDataSource(validation.normalizedUrl)
              isLooping = true
              setVolume(currentVolume, currentVolume)
              setOnPreparedListener { player ->
                if (playGeneration.get() != gen) {
                  runCatching { player.release() }
                  return@setOnPreparedListener
                }
                runCatching {
                  player.start()
                  isPlayingState = true
                }.onFailure {
                  isPlayingState = false
                  _activeUrlTrackId.value = null
                  _errorMessage.value = "Failed to start background audio track"
                }
              }
              setOnErrorListener { _, _, _ ->
                if (playGeneration.get() == gen) {
                  isPlayingState = false
                  _activeUrlTrackId.value = null
                  _errorMessage.value = "Unable to stream background audio URL"
                }
                stopInternal()
                true
              }
              prepareAsync()
            }
          mediaPlayer = mp
          isPlayingState = true
        } catch (e: Exception) {
          isPlayingState = false
          _activeUrlTrackId.value = null
          _errorMessage.value = e.localizedMessage ?: "Audio error"
          stopInternal()
        }
      }
    }
  }

  fun setVolume(volume: Float) {
    currentVolume = volume.coerceIn(0f, 1f)
    runCatching { mediaPlayer?.setVolume(currentVolume, currentVolume) }
  }

  fun stop() {
    playGeneration.incrementAndGet()
    loadJob?.cancel()
    loadJob = null
    _activeUrlTrackId.value = null
    stopInternal()
  }

  fun release() {
    stop()
    scope.cancel()
  }

  fun isPlaying(): Boolean = isPlayingState

  private fun stopInternal() {
    val mp = mediaPlayer
    mediaPlayer = null
    isPlayingState = false
    if (mp != null) {
      runCatching { mp.setOnPreparedListener(null) }
      runCatching { mp.setOnErrorListener(null) }
      runCatching {
        if (mp.isPlaying) {
          mp.stop()
        }
      }
      runCatching { mp.reset() }
      runCatching { mp.release() }
    }
  }

  private fun ensureWavFile(type: AmbienceType): File {
    val file = File(context.cacheDir, "ambience_v2_${type.id}.wav")
    if (file.exists() && file.length() > 44) return file

    val sampleRate = 22050
    val durationSec = 8
    val numSamples = sampleRate * durationSec
    val pcmData = ShortArray(numSamples)
    val rng = Random(type.ordinal + 42)
    var b0 = 0.0
    var b1 = 0.0
    var b2 = 0.0

    for (i in 0 until numSamples) {
      val t = i.toDouble() / sampleRate
      val loopAngle = 2.0 * PI * i / numSamples
      val white = rng.nextDouble(-1.0, 1.0)
      val sample: Double =
        when (type) {
          AmbienceType.SERENE_DAWN -> {
            val lfo = 0.85 + 0.15 * sin(loopAngle * 2.0)
            val f1 = sin(2.0 * PI * 146.83 * t) * 0.42
            val f2 = sin(2.0 * PI * 220.0 * t) * 0.28
            val f3 = sin(2.0 * PI * 293.66 * t) * 0.16
            (f1 + f2 + f3) * lfo * 0.28
          }
          AmbienceType.NATURE -> {
            b0 = 0.985 * b0 + white * 0.09
            b1 = 0.94 * b1 + b0 * 0.22
            val streamMod = 0.65 + 0.35 * sin(loopAngle * 2.0)
            val pad = sin(2.0 * PI * 196.0 * t) * 0.06
            (b1 * streamMod * 0.42) + pad
          }
          AmbienceType.FOREST -> {
            b0 = 0.992 * b0 + white * 0.06
            b1 = 0.96 * b1 + b0 * 0.2
            val canopy = 0.55 + 0.45 * sin(loopAngle * 3.0)
            val rustle = (white * 0.04) * (0.5 + 0.5 * sin(loopAngle * 7.0))
            (b1 * canopy * 0.38) + rustle
          }
          AmbienceType.BIRDS -> {
            b0 = 0.993 * b0 + white * 0.05
            // Gentle forest bed + periodic soft dawn bird chirps
            val cyclePos = (t % 2.0)
            val chirpEnv =
              if (cyclePos in 0.2..0.42) sin(PI * (cyclePos - 0.2) / 0.22)
              else if (cyclePos in 1.1..1.28) sin(PI * (cyclePos - 1.1) / 0.18)
              else 0.0
            val chirpFreq = 1850.0 + 420.0 * sin(2.0 * PI * 6.0 * t)
            val chirp = sin(2.0 * PI * chirpFreq * t) * chirpEnv * 0.14
            (b0 * 0.32) + chirp
          }
          AmbienceType.GENTLE_RAIN -> {
            b0 = 0.992 * b0 + white * 0.08
            b1 = 0.96 * b1 + b0 * 0.25
            val swell = 0.8 + 0.2 * sin(loopAngle * 3.0)
            b1 * swell * 0.46
          }
          AmbienceType.FIRE_CRACKLING -> {
            b0 = 0.996 * b0 + white * 0.06
            val crackleGate = if (rng.nextDouble() > 0.994) rng.nextDouble(0.25, 0.55) else 0.0
            val ember = sin(2.0 * PI * 92.0 * t) * 0.07
            (b0 * 0.48) + ember + (white * crackleGate)
          }
          AmbienceType.WAVES -> {
            b0 = 0.989 * b0 + white * 0.08
            b1 = 0.95 * b1 + b0 * 0.28
            val tideEnv = 0.25 + 0.75 * (0.5 + 0.5 * sin(loopAngle * 2.0 - PI / 2.0))
            b1 * tideEnv * 0.55
          }
          AmbienceType.WIND -> {
            b0 = 0.994 * b0 + white * 0.065
            val gust = 0.35 + 0.65 * (0.5 + 0.5 * sin(loopAngle * 3.0))
            val whistle = sin(2.0 * PI * (240.0 + 35.0 * sin(loopAngle * 2.0)) * t) * 0.045 * gust
            (b0 * 0.55 * gust) + whistle
          }
          AmbienceType.NIGHT_BREEZE -> {
            b2 = 0.996 * b2 + white * 0.05
            val breezeEnv = 0.45 + 0.55 * (0.5 + 0.5 * sin(loopAngle * 2.0))
            val tone = sin(2.0 * PI * 110.0 * t) * 0.12
            (b2 * 0.65 * breezeEnv) + tone
          }
        }
      pcmData[i] = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
    }

    writeWav(file, sampleRate, pcmData)
    return file
  }

  private fun writeWav(file: File, sampleRate: Int, samples: ShortArray) {
    val byteData = ByteArray(samples.size * 2)
    ByteBuffer.wrap(byteData).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples)

    val totalDataLen = byteData.size + 36
    val byteRate = sampleRate * 2

    val header =
      ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray())
        putInt(totalDataLen)
        put("WAVE".toByteArray())
        put("fmt ".toByteArray())
        putInt(16)
        putShort(1)
        putShort(1)
        putInt(sampleRate)
        putInt(byteRate)
        putShort(2)
        putShort(16)
        put("data".toByteArray())
        putInt(byteData.size)
      }

    FileOutputStream(file).use { out ->
      out.write(header.array())
      out.write(byteData)
    }
  }
}
