package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.firebase.CloudContentRepository
import com.example.data.local.IslamicData
import com.example.data.local.PreferencesManager
import com.example.data.local.QuranCatalog
import com.example.data.repository.QuranRepository
import com.example.model.AmbienceType
import com.example.model.BackgroundAudioTrack
import com.example.model.Qari
import com.example.model.QuranAudioTrack
import com.example.utils.AudioUrlValidator
import com.example.utils.UrlValidationResult
import com.google.common.util.concurrent.ListenableFuture
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

enum class RepeatModeState {
  OFF,
  REPEAT_ONE,
  REPEAT_ALL,
}

data class AudioPlaybackState(
  val hasActiveTrack: Boolean = false,
  val qariId: String = "minshawi", // active audio qari playing now
  val primaryQariId: String = "minshawi", // user's selected primary reciter
  val isUsingFallbackReciter: Boolean = false,
  val fallbackReasonText: String? = null,
  val surahNumber: Int = 1,
  val customTrackTitle: String? = null,
  val customReciterName: String? = null,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val estimatedActiveAyah: Int = 1,
  val repeatMode: RepeatModeState = RepeatModeState.OFF,
  val isShuffleEnabled: Boolean = false,
  val playbackSpeed: Float = 1.0f,
  val volume: Float = 1.0f,
  val ambienceVolume: Float = 0.35f,
  val activeBackgroundTrackId: String? = null,
  val sleepTimerRemainingMs: Long = 0L,
  val errorMessage: String? = null,
)

class QuranAudioController(
  private val context: Context,
  private val repository: QuranRepository,
  private val cloudRepository: CloudContentRepository,
  private val preferencesManager: PreferencesManager,
  val ambientEngine: AmbientAudioEngine,
) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val connectMutex = Mutex()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var mediaController: MediaController? = null
  private var pendingConnectDeferred: CompletableDeferred<MediaController?>? = null
  private var playerListener: Player.Listener? = null
  private var progressJob: Job? = null
  private var playJob: Job? = null
  private var sleepTimerJob: Job? = null

  private val _state = MutableStateFlow(AudioPlaybackState())
  val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

  private var ambienceEnabledPref = false
  private var ambienceTypePref = AmbienceType.SERENE_DAWN
  private var ambienceVolumePref = 0.35f
  private var quranVolumePref = 1.0f
  private var allowSimultaneousMixingPref = true
  private var attemptedRuntimeFallbackForCurrentTrack = false
  private var pendingSeekPositionMs: Long = 0L

  var onQuranPlaybackStarting: () -> Unit = {}

  // Genuine active-listening telemetry tracking
  private var activeTickElapsedMs: Long = 0L
  private var unpersistedMilliRemainder: Long = 0L
  private var unpersistedListeningSec: Long = 0L
  private var currentSessionListeningSec: Long = 0L
  private var lastSyncedStatsElapsedMs: Long = 0L

  init {
    scope.launch {
      preferencesManager.userPreferences.collect { prefs ->
        ambienceEnabledPref = prefs.ambienceEnabled
        ambienceTypePref = prefs.ambienceType
        ambienceVolumePref = prefs.ambienceVolume
        quranVolumePref = prefs.quranVolume
        allowSimultaneousMixingPref = prefs.allowAmbienceWithQuran

        ambientEngine.setVolume(prefs.ambienceVolume)
        runCatching { mediaController?.volume = prefs.quranVolume }
        _state.update { it.copy(volume = prefs.quranVolume, ambienceVolume = prefs.ambienceVolume) }

        if (!prefs.ambienceEnabled) {
          if (ambientEngine.activeUrlTrackId.value == null) {
            ambientEngine.stop()
            _state.update { it.copy(activeBackgroundTrackId = null) }
          }
        } else {
          val quranActive = _state.value.isPlaying || _state.value.isBuffering
          if (!quranActive || prefs.allowAmbienceWithQuran) {
            if (!ambientEngine.isPlaying() && ambientEngine.activeUrlTrackId.value == null) {
              ambientEngine.start(prefs.ambienceType, prefs.ambienceVolume)
            }
          } else {
            // Simultaneous mixing explicitly disabled in preferences
            ambientEngine.stop()
            preferencesManager.setAmbienceEnabled(false)
            _state.update { it.copy(activeBackgroundTrackId = null) }
          }
        }
      }
    }
    scope.launch {
      ambientEngine.errorMessage.collect { err ->
        if (!err.isNullOrBlank() && _state.value.activeBackgroundTrackId != null) {
          _state.update { it.copy(activeBackgroundTrackId = null, errorMessage = err) }
        }
      }
    }
  }

  private suspend fun getOrConnectController(): MediaController? {
    if (android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
      return null
    }
    val existing = mediaController
    if (existing != null && existing.isConnected) {
      return existing
    }

    val deferred =
      connectMutex.withLock {
        val current = mediaController
        if (current != null && current.isConnected) {
          return current
        }
        val inFlight = pendingConnectDeferred
        if (inFlight != null && !inFlight.isCompleted) {
          inFlight
        } else {
          val newDeferred = CompletableDeferred<MediaController?>()
          pendingConnectDeferred = newDeferred
          try {
            controllerFuture?.let { MediaController.releaseFuture(it) }
            val sessionToken =
              SessionToken(context, ComponentName(context, QuranPlaybackService::class.java))
            val future = MediaController.Builder(context, sessionToken).buildAsync()
            controllerFuture = future
            val mainExecutor = ContextCompat.getMainExecutor(context)
            future.addListener(
              {
                try {
                  val controller = future.get()
                  if (controller != null) {
                    mediaController = controller
                    attachSingleListener(controller)
                    controller.volume = _state.value.volume
                    newDeferred.complete(controller)
                  } else {
                    newDeferred.complete(null)
                  }
                } catch (_: Exception) {
                  mediaController = null
                  newDeferred.complete(null)
                }
              },
              mainExecutor,
            )
          } catch (_: Exception) {
            mediaController = null
            newDeferred.complete(null)
          }
          newDeferred
        }
      }

    return withTimeoutOrNull(5000L) { deferred.await() }
  }

  private fun attachSingleListener(controller: MediaController) {
    playerListener?.let { old -> runCatching { controller.removeListener(old) } }
    val listener =
      object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
          _state.update {
            it.copy(
              isPlaying = isPlaying,
              isBuffering = if (isPlaying) false else it.isBuffering,
              errorMessage = if (isPlaying) null else it.errorMessage,
            )
          }
          if (isPlaying) {
            activeTickElapsedMs = SystemClock.elapsedRealtime()
            handleBackgroundAudioOnQuranStart()
            startProgressPolling()
          } else {
            recordTickDeltaAndMaybeFlush(flushImmediately = true, saveResume = true)
            stopProgressPolling()
          }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
          val buffering = playbackState == Player.STATE_BUFFERING
          val duration = runCatching { controller.duration.coerceAtLeast(0L) }.getOrDefault(0L)
          if (playbackState == Player.STATE_READY && pendingSeekPositionMs > 0L) {
            val targetPos =
              if (duration > 0L) pendingSeekPositionMs.coerceIn(0L, (duration - 500L).coerceAtLeast(0L))
              else pendingSeekPositionMs
            pendingSeekPositionMs = 0L
            runCatching { controller.seekTo(targetPos) }
            val estAyah = computeEstimatedAyah(_state.value.surahNumber, targetPos, duration)
            _state.update { it.copy(positionMs = targetPos, estimatedActiveAyah = estAyah) }
          }
          _state.update {
            it.copy(
              isBuffering = buffering,
              durationMs = if (duration > 0L) duration else it.durationMs,
            )
          }
          if (playbackState == Player.STATE_ENDED) {
            recordTickDeltaAndMaybeFlush(flushImmediately = true, saveResume = false)
            currentSessionListeningSec = 0L
            stopProgressPolling()
            when (_state.value.repeatMode) {
              RepeatModeState.REPEAT_ONE -> {
                runCatching {
                  controller.seekTo(0)
                  controller.play()
                }
              }
              RepeatModeState.REPEAT_ALL -> playNextSurah()
              RepeatModeState.OFF -> {
                if (_state.value.isShuffleEnabled) {
                  playNextSurah()
                } else {
                  _state.update {
                    it.copy(
                      isPlaying = false,
                      isBuffering = false,
                      positionMs = 0L,
                      estimatedActiveAyah = 1,
                    )
                  }
                }
              }
            }
          }
        }

        override fun onPlayerError(error: PlaybackException) {
          stopProgressPolling()
          val current = _state.value
          val shouldAttemptRuntimeFallback =
            !current.isUsingFallbackReciter &&
              !attemptedRuntimeFallbackForCurrentTrack &&
              (error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
                error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED)
          if (shouldAttemptRuntimeFallback) {
            val primary = findQariById(current.primaryQariId)
            val fallbackQari = resolveFallbackQari(primary, current.surahNumber)
            if (fallbackQari != null && fallbackQari.id != current.qariId) {
              attemptedRuntimeFallbackForCurrentTrack = true
              playSurahWithFallback(
                primaryQariId = current.primaryQariId,
                playbackQari = fallbackQari,
                surahNumber = current.surahNumber,
                isFallback = true,
                fallbackReason = "Fallback to ${fallbackQari.nameEn}",
              )
              return
            }
          }
          _state.update {
            it.copy(
              isPlaying = false,
              isBuffering = false,
              errorMessage = mapPlaybackError(error),
            )
          }
        }
      }
    playerListener = listener
    controller.addListener(listener)
  }

  private fun mapPlaybackError(error: PlaybackException): String =
    when (error.errorCode) {
      PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
      PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
        "Network connection lost. Please check your internet or listen to an offline downloaded Surah."
      PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
      PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
        "Audio file not found (HTTP error). Please verify the direct HTTPS audio URL."
      PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
      PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ->
        "Unsupported audio format or invalid link. Please use a direct MP3, M4A, or AAC URL."
      PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED ->
        "Insecure http:// URL is blocked on Android. Use an https:// audio link."
      else -> error.localizedMessage ?: "Audio playback error occurred."
    }

  private fun handleBackgroundAudioOnQuranStart() {
    onQuranPlaybackStarting()
    if (!allowSimultaneousMixingPref) {
      ambientEngine.stop()
      _state.update { it.copy(activeBackgroundTrackId = null) }
      if (ambienceEnabledPref) {
        ambienceEnabledPref = false
        scope.launch { preferencesManager.setAmbienceEnabled(false) }
      }
    } else if (ambienceEnabledPref && !ambientEngine.isPlaying() && ambientEngine.activeUrlTrackId.value == null) {
      ambientEngine.start(ambienceTypePref, ambienceVolumePref)
    }
  }

  private fun availableReciterPool(): List<Qari> {
    val active = cloudRepository.reciters.value
    return if (active.isNotEmpty()) active else IslamicData.qaris
  }

  private fun findQariById(id: String): Qari? {
    val pool = availableReciterPool()
    return pool.firstOrNull { it.id == id }
      ?: IslamicData.qaris.firstOrNull { it.id == id }
  }

  private fun resolveFallbackQari(primaryQari: Qari?, surahNumber: Int): Qari? {
    val pool = availableReciterPool()
    val preferredFallbackId = primaryQari?.fallbackQariId?.ifBlank { "minshawi" } ?: "minshawi"
    val explicitFallback =
      pool.firstOrNull { it.id == preferredFallbackId && it.supportsSurah(surahNumber) }
        ?: IslamicData.qaris.firstOrNull { it.id == preferredFallbackId && it.supportsSurah(surahNumber) }
    if (explicitFallback != null) return explicitFallback

    return pool.firstOrNull { it.id == "minshawi" && it.supportsSurah(surahNumber) }
      ?: pool.firstOrNull { it.id != primaryQari?.id && it.supportsSurah(surahNumber) }
      ?: IslamicData.qaris.firstOrNull { it.id == "minshawi" }
  }

  fun playSurah(qariId: String, surahNumber: Int, startPositionMs: Long = 0L) {
    val safeSurah = surahNumber.coerceIn(1, 114)
    val safeStartPos = startPositionMs.coerceAtLeast(0L)
    if (_state.value.isPlaying) {
      recordTickDeltaAndMaybeFlush(flushImmediately = true, saveResume = true)
    }
    currentSessionListeningSec = 0L
    attemptedRuntimeFallbackForCurrentTrack = false
    playJob?.cancel()
    playJob =
      scope.launch {
        handleBackgroundAudioOnQuranStart()

        val requestedQari =
          cloudRepository.reciters.value.firstOrNull { it.id == qariId }
            ?: IslamicData.qaris.firstOrNull { it.id == qariId }

        val customAdminTrack =
          cloudRepository.quranAudioTracks.value.firstOrNull {
            (it.reciterId == qariId ||
              (requestedQari != null &&
                it.reciterName.isNotBlank() &&
                it.reciterName.equals(requestedQari.nameEn, ignoreCase = true))) &&
              it.surahNumber == safeSurah
          }

        val localPrimaryUri = repository.getDownloadedLocalUriOrNull(qariId, safeSurah)

        // Determine if automatic fallback is needed because primary reciter lacks this Surah
        val needsFallback =
          requestedQari != null &&
            localPrimaryUri == null &&
            customAdminTrack == null &&
            !requestedQari.supportsSurah(safeSurah)

        val fallbackQari =
          if (needsFallback) resolveFallbackQari(requestedQari, safeSurah) else null

        val effectiveQari =
          fallbackQari
            ?: requestedQari
            ?: if (customAdminTrack != null) null
            else availableReciterPool().firstOrNull()

        val fallbackNotice =
          if (fallbackQari != null && requestedQari != null) {
            "${requestedQari.nameEn} lacks Surah #$safeSurah • Playing ${fallbackQari.nameEn}"
          } else {
            null
          }

        executeSurahPlayback(
          primaryQariId = requestedQari?.id ?: qariId,
          playbackQari = effectiveQari,
          adminTrack = customAdminTrack,
          surahNumber = safeSurah,
          isFallback = fallbackQari != null,
          fallbackReason = fallbackNotice,
          startPositionMs = safeStartPos,
        )
      }
  }

  fun switchReciter(qariId: String) {
    val current = _state.value
    if (qariId.isBlank()) return
    if (current.primaryQariId == qariId && current.hasActiveTrack && current.errorMessage == null) {
      return
    }
    val preservedPos =
      runCatching { mediaController?.currentPosition?.coerceAtLeast(0L) }
        .getOrNull()
        ?.takeIf { it > 0L }
        ?: current.positionMs.coerceAtLeast(0L)
    playSurah(qariId = qariId, surahNumber = current.surahNumber, startPositionMs = preservedPos)
  }

  fun pauseQuranIfPlaying() {
    val controller = mediaController ?: return
    if (runCatching { controller.isPlaying }.getOrDefault(false)) {
      recordTickDeltaAndMaybeFlush(flushImmediately = true, saveResume = true)
      runCatching { controller.pause() }
    }
  }

  private fun playSurahWithFallback(
    primaryQariId: String,
    playbackQari: Qari,
    surahNumber: Int,
    isFallback: Boolean,
    fallbackReason: String?,
  ) {
    playJob?.cancel()
    playJob =
      scope.launch {
        executeSurahPlayback(
          primaryQariId = primaryQariId,
          playbackQari = playbackQari,
          adminTrack = null,
          surahNumber = surahNumber,
          isFallback = isFallback,
          fallbackReason = fallbackReason,
          startPositionMs = 0L,
        )
      }
  }

  private suspend fun executeSurahPlayback(
    primaryQariId: String,
    playbackQari: Qari?,
    adminTrack: QuranAudioTrack?,
    surahNumber: Int,
    isFallback: Boolean,
    fallbackReason: String?,
    startPositionMs: Long = 0L,
  ) {
    val safeSurah = surahNumber.coerceIn(1, 114)
    if (playbackQari == null && adminTrack == null) {
      _state.update {
        it.copy(
          hasActiveTrack = true,
          isPlaying = false,
          isBuffering = false,
          errorMessage = "No reciter profile or audio URL available.",
        )
      }
      return
    }

    val surah =
      cloudRepository.surahs.value.firstOrNull { it.number == safeSurah }
        ?: QuranCatalog.getSurah(safeSurah)

    val resolvedQariId = playbackQari?.id ?: primaryQariId
    val rawPlayableUri =
      adminTrack?.audioUrl?.takeIf { it.isNotBlank() }
        ?: when {
          playbackQari != null && playbackQari.streamBaseUrl.isNotBlank() ->
            repository.getPlayableUri(playbackQari, safeSurah)
          else ->
            repository.getDownloadedLocalUriOrNull(resolvedQariId, safeSurah).orEmpty()
        }

    pendingSeekPositionMs = startPositionMs.coerceAtLeast(0L)

    _state.update {
      it.copy(
        hasActiveTrack = true,
        qariId = resolvedQariId,
        primaryQariId = primaryQariId,
        isUsingFallbackReciter = isFallback,
        fallbackReasonText = fallbackReason,
        surahNumber = safeSurah,
        customTrackTitle = adminTrack?.title,
        customReciterName =
          if (isFallback) playbackQari?.nameEn
          else adminTrack?.reciterName?.takeIf { rn -> rn.isNotBlank() },
        isBuffering = true,
        isPlaying = false,
        errorMessage = null,
        positionMs = startPositionMs.coerceAtLeast(0L),
        durationMs = 0L,
        estimatedActiveAyah = 1,
      )
    }

    if (!validateBeforePlayback(rawPlayableUri)) {
      pendingSeekPositionMs = 0L
      return
    }

    playbackQari?.let { qari ->
      scope.launch { runCatching { repository.recordRecentlyPlayed(qari.id, safeSurah) } }
    }
    scope.launch {
      preferencesManager.saveLastAudioPlayback(primaryQariId, safeSurah, startPositionMs.coerceAtLeast(0L))
    }

    currentCoroutineContext().ensureActive()
    startPlaybackUri(
      uri = rawPlayableUri.trim(),
      mediaId = "${resolvedQariId}_$safeSurah",
      title = adminTrack?.title?.ifBlank { null } ?: "${surah.bengaliName} (${surah.englishName})",
      artist =
        if (isFallback) playbackQari?.nameEn ?: "Fallback Reciter"
        else adminTrack?.reciterName?.takeIf { it.isNotBlank() }
          ?: playbackQari?.nameEn
          ?: "Quran Reciter",
      artworkUrl = playbackQari?.imageUrl.orEmpty(),
    )
  }

  fun playUploadedTrack(track: QuranAudioTrack) {
    val safeSurah = track.surahNumber.coerceIn(1, 114)
    attemptedRuntimeFallbackForCurrentTrack = false
    playJob?.cancel()
    playJob =
      scope.launch {
        handleBackgroundAudioOnQuranStart()

        val exactQari: Qari? =
          cloudRepository.reciters.value.firstOrNull { it.id == track.reciterId }
            ?: IslamicData.qaris.firstOrNull { it.id == track.reciterId }

        val effectiveQariId = exactQari?.id ?: track.reciterId.ifBlank { "custom" }
        val displayReciterName =
          track.reciterName.takeIf { it.isNotBlank() } ?: exactQari?.nameEn ?: "Quran Reciter"

        _state.update {
          it.copy(
            hasActiveTrack = true,
            qariId = effectiveQariId,
            primaryQariId = effectiveQariId,
            isUsingFallbackReciter = false,
            fallbackReasonText = null,
            surahNumber = safeSurah,
            customTrackTitle = track.title.ifBlank { track.surahName },
            customReciterName = displayReciterName,
            isBuffering = true,
            isPlaying = false,
            errorMessage = null,
            positionMs = 0L,
            durationMs = 0L,
            estimatedActiveAyah = 1,
          )
        }

        if (!validateBeforePlayback(track.audioUrl)) return@launch

        exactQari?.let { qari ->
          scope.launch { runCatching { repository.recordRecentlyPlayed(qari.id, safeSurah) } }
        }

        currentCoroutineContext().ensureActive()
        startPlaybackUri(
          uri = track.audioUrl.trim(),
          mediaId = track.id.ifBlank { "${effectiveQariId}_$safeSurah" },
          title = track.title.ifBlank { "Surah #$safeSurah" },
          artist = displayReciterName,
          artworkUrl = exactQari?.imageUrl.orEmpty(),
        )
      }
  }

  private fun validateBeforePlayback(uri: String): Boolean {
    when (val validation = AudioUrlValidator.validatePlayableUri(uri)) {
      is UrlValidationResult.Invalid -> {
        stopProgressPolling()
        _state.update {
          it.copy(
            isPlaying = false,
            isBuffering = false,
            errorMessage = validation.reason,
          )
        }
        return false
      }
      is UrlValidationResult.Valid -> {
        if (validation.normalizedUrl.startsWith("file://")) {
          val localFile = File(validation.normalizedUrl.removePrefix("file://"))
          if (!localFile.exists() || localFile.length() == 0L) {
            stopProgressPolling()
            _state.update {
              it.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = "Offline audio file is missing or incomplete. Please re-download.",
              )
            }
            return false
          }
        }
        return true
      }
    }
  }

  private suspend fun startPlaybackUri(
    uri: String,
    mediaId: String,
    title: String,
    artist: String,
    artworkUrl: String,
  ) {
    currentCoroutineContext().ensureActive()
    val player = getOrConnectController()
    currentCoroutineContext().ensureActive()
    if (player == null) {
      _state.update {
        it.copy(
          isPlaying = false,
          isBuffering = false,
          errorMessage = "Unable to start audio playback service. Please try again.",
        )
      }
      return
    }

    try {
      val metadataBuilder = MediaMetadata.Builder().setTitle(title).setArtist(artist)
      if (artworkUrl.startsWith("https://", ignoreCase = true)) {
        runCatching { metadataBuilder.setArtworkUri(Uri.parse(artworkUrl)) }
      }
      val item =
        MediaItem.Builder()
          .setUri(Uri.parse(uri))
          .setMediaId(mediaId)
          .setMediaMetadata(metadataBuilder.build())
          .build()

      player.setMediaItem(item)
      player.setPlaybackSpeed(_state.value.playbackSpeed)
      player.volume = _state.value.volume
      player.prepare()
      player.play()
    } catch (e: Exception) {
      stopProgressPolling()
      _state.update {
        it.copy(
          isPlaying = false,
          isBuffering = false,
          errorMessage = e.localizedMessage ?: "Failed to prepare audio stream.",
        )
      }
    }
  }

  fun togglePlayPause() {
    val current = _state.value
    val controller = mediaController
    if (!current.hasActiveTrack || controller == null || !controller.isConnected) {
      playSurah(current.primaryQariId, current.surahNumber)
      return
    }
    runCatching {
      if (controller.isPlaying) {
        controller.pause()
      } else {
        if (controller.playbackState == Player.STATE_IDLE) {
          playSurah(current.primaryQariId, current.surahNumber)
        } else {
          handleBackgroundAudioOnQuranStart()
          controller.play()
        }
      }
    }.onFailure { err ->
      _state.update {
        it.copy(
          isPlaying = false,
          isBuffering = false,
          errorMessage = err.localizedMessage ?: "Unable to toggle playback.",
        )
      }
    }
  }

  fun playNextSurah() {
    val current = _state.value
    val next =
      if (current.isShuffleEnabled) {
        var pick = Random.nextInt(1, 115)
        if (pick == current.surahNumber) pick = if (pick >= 114) 1 else pick + 1
        pick
      } else {
        if (current.surahNumber >= 114) 1 else current.surahNumber + 1
      }
    // Always preserve user's primary selected reciter when advancing Surahs
    playSurah(current.primaryQariId, next)
  }

  fun playPreviousSurah() {
    val current = _state.value
    val prev = if (current.surahNumber <= 1) 114 else current.surahNumber - 1
    // Always preserve user's primary selected reciter when stepping back
    playSurah(current.primaryQariId, prev)
  }

  fun seekTo(positionMs: Long) {
    val maxDur = _state.value.durationMs
    val clamped = if (maxDur > 0L) positionMs.coerceIn(0L, maxDur) else positionMs.coerceAtLeast(0L)
    runCatching { mediaController?.seekTo(clamped) }
    val estimatedAyah =
      computeEstimatedAyah(_state.value.surahNumber, clamped, _state.value.durationMs)
    _state.update { it.copy(positionMs = clamped, estimatedActiveAyah = estimatedAyah) }
  }

  fun toggleRepeatMode() {
    val next =
      when (_state.value.repeatMode) {
        RepeatModeState.OFF -> RepeatModeState.REPEAT_ONE
        RepeatModeState.REPEAT_ONE -> RepeatModeState.REPEAT_ALL
        RepeatModeState.REPEAT_ALL -> RepeatModeState.OFF
      }
    _state.update { it.copy(repeatMode = next) }
  }

  fun toggleShuffle() {
    _state.update { it.copy(isShuffleEnabled = !it.isShuffleEnabled) }
  }

  fun setVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    runCatching { mediaController?.volume = clamped }
    _state.update { it.copy(volume = clamped) }
    scope.launch { preferencesManager.setQuranVolume(clamped) }
  }

  fun cyclePlaybackSpeed() {
    val next =
      when (_state.value.playbackSpeed) {
        0.75f -> 1.0f
        1.0f -> 1.25f
        1.25f -> 1.5f
        else -> 0.75f
      }
    runCatching { mediaController?.setPlaybackSpeed(next) }
    _state.update { it.copy(playbackSpeed = next) }
  }

  fun clearError() {
    _state.update { it.copy(errorMessage = null) }
  }

  fun toggleAmbience(enabled: Boolean) {
    scope.launch {
      if (enabled && !allowSimultaneousMixingPref && (_state.value.isPlaying || _state.value.isBuffering)) {
        runCatching { mediaController?.pause() }
        _state.update { it.copy(isPlaying = false, isBuffering = false) }
      }
      preferencesManager.setAmbienceEnabled(enabled)
      if (enabled) {
        _state.update { it.copy(activeBackgroundTrackId = null) }
        ambientEngine.start(ambienceTypePref, ambienceVolumePref)
      } else {
        _state.update { it.copy(activeBackgroundTrackId = null) }
        ambientEngine.stop()
      }
    }
  }

  fun playCloudBackgroundTrack(track: BackgroundAudioTrack) {
    scope.launch {
      if (_state.value.activeBackgroundTrackId == track.id && ambientEngine.isPlaying()) {
        ambientEngine.stop()
        _state.update { it.copy(activeBackgroundTrackId = null) }
        preferencesManager.setAmbienceEnabled(false)
      } else {
        if (!allowSimultaneousMixingPref && (_state.value.isPlaying || _state.value.isBuffering)) {
          runCatching { mediaController?.pause() }
          _state.update { it.copy(isPlaying = false, isBuffering = false) }
        }
        preferencesManager.setAmbienceEnabled(true)
        _state.update { it.copy(activeBackgroundTrackId = track.id, errorMessage = null) }
        ambientEngine.startRemoteTrack(track.id, track.audioUrl, ambienceVolumePref)
      }
    }
  }

  fun stopAllBackgroundAudio() {
    scope.launch {
      ambientEngine.stop()
      _state.update { it.copy(activeBackgroundTrackId = null) }
      preferencesManager.setAmbienceEnabled(false)
    }
  }

  fun setAmbienceType(type: AmbienceType) {
    scope.launch {
      preferencesManager.setAmbienceType(type)
      if (ambienceEnabledPref) {
        _state.update { it.copy(activeBackgroundTrackId = null) }
        ambientEngine.start(type, ambienceVolumePref)
      }
    }
  }

  fun setAmbienceVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    _state.update { it.copy(ambienceVolume = clamped) }
    ambientEngine.setVolume(clamped)
    scope.launch { preferencesManager.setAmbienceVolume(clamped) }
  }

  fun setSleepTimer(minutes: Int) {
    sleepTimerJob?.cancel()
    if (minutes <= 0) {
      _state.update { it.copy(sleepTimerRemainingMs = 0L) }
      scope.launch { preferencesManager.setSleepTimerMinutes(0) }
      return
    }
    val totalMs = minutes * 60_000L
    _state.update { it.copy(sleepTimerRemainingMs = totalMs) }
    scope.launch { preferencesManager.setSleepTimerMinutes(minutes) }
    sleepTimerJob =
      scope.launch {
        var remaining = totalMs
        while (remaining > 0L) {
          delay(1000L)
          remaining = (remaining - 1000L).coerceAtLeast(0L)
          _state.update { it.copy(sleepTimerRemainingMs = remaining) }
        }
        // Sleep timer expired: gently pause Quran and stop ambient track
        runCatching { mediaController?.pause() }
        ambientEngine.stop()
        preferencesManager.setAmbienceEnabled(false)
        preferencesManager.setSleepTimerMinutes(0)
        _state.update {
          it.copy(
            isPlaying = false,
            isBuffering = false,
            activeBackgroundTrackId = null,
            sleepTimerRemainingMs = 0L,
          )
        }
      }
  }

  private fun computeEstimatedAyah(surahNumber: Int, positionMs: Long, durationMs: Long): Int {
    val totalAyahs = QuranCatalog.getSurah(surahNumber).ayahCount.coerceAtLeast(1)
    if (durationMs <= 0L || positionMs <= 0L) return 1
    val ratio = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 0.9999f)
    return (ratio * totalAyahs).toInt().coerceIn(0, totalAyahs - 1) + 1
  }

  private fun startProgressPolling() {
    progressJob?.cancel()
    activeTickElapsedMs = SystemClock.elapsedRealtime()
    progressJob =
      scope.launch {
        while (true) {
          mediaController?.let { player ->
            runCatching {
              val pos = player.currentPosition.coerceAtLeast(0L)
              val dur = player.duration.coerceAtLeast(0L)
              val estimated = computeEstimatedAyah(_state.value.surahNumber, pos, dur)
              _state.update {
                it.copy(
                  positionMs = pos,
                  durationMs = dur,
                  estimatedActiveAyah = estimated,
                )
              }
              if (player.isPlaying && player.playbackState == Player.STATE_READY) {
                recordTickDeltaAndMaybeFlush(flushImmediately = false, saveResume = false, overridePosMs = pos)
              } else {
                activeTickElapsedMs = SystemClock.elapsedRealtime()
              }
            }
          }
          delay(500L)
        }
      }
  }

  private fun recordTickDeltaAndMaybeFlush(
    flushImmediately: Boolean,
    saveResume: Boolean,
    overridePosMs: Long? = null,
  ) {
    val nowClock = SystemClock.elapsedRealtime()
    if (activeTickElapsedMs > 0L) {
      val deltaMs = (nowClock - activeTickElapsedMs).coerceIn(0L, 2500L)
      unpersistedMilliRemainder += deltaMs
      if (unpersistedMilliRemainder >= 1000L) {
        val secs = unpersistedMilliRemainder / 1000L
        unpersistedMilliRemainder %= 1000L
        unpersistedListeningSec += secs
        currentSessionListeningSec += secs
      }
    }
    activeTickElapsedMs = nowClock

    val secToFlush = unpersistedListeningSec
    val sessionPeakSec = currentSessionListeningSec
    val posMs = overridePosMs ?: _state.value.positionMs
    val qariId = _state.value.primaryQariId
    val surahNum = _state.value.surahNumber
    val shouldFlushStats = (flushImmediately && secToFlush > 0L) || secToFlush >= 5L

    if (shouldFlushStats || saveResume) {
      if (shouldFlushStats) {
        unpersistedListeningSec = 0L
      }
      scope.launch {
        if (shouldFlushStats && secToFlush > 0L) {
          val updatedSnapshot = preferencesManager.recordListeningSeconds(secToFlush, sessionPeakSec)
          if (nowClock - lastSyncedStatsElapsedMs >= 20_000L || flushImmediately) {
            lastSyncedStatsElapsedMs = nowClock
            cloudRepository.syncListeningStatsToCloud(updatedSnapshot)
          }
        }
        if ((saveResume || shouldFlushStats) && qariId.isNotBlank() && surahNum in 1..114) {
          preferencesManager.saveLastAudioPlayback(qariId, surahNum, posMs)
        }
      }
    }
  }

  private fun stopProgressPolling() {
    progressJob?.cancel()
    progressJob = null
  }

  fun release() {
    recordTickDeltaAndMaybeFlush(flushImmediately = true, saveResume = true)
    playJob?.cancel()
    sleepTimerJob?.cancel()
    stopProgressPolling()
    ambientEngine.release()
    mediaController?.let { controller ->
      playerListener?.let { listener -> runCatching { controller.removeListener(listener) } }
    }
    controllerFuture?.let { MediaController.releaseFuture(it) }
    controllerFuture = null
    mediaController = null
    scope.cancel()
  }
}
