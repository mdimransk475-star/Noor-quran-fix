package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.firebase.CloudContentRepository
import com.example.data.local.PreferencesManager
import com.example.model.StoryEpisodeDoc
import com.example.model.StoryEpisodeProgress
import com.example.model.StorySeriesDoc
import com.example.utils.AudioUrlValidator
import com.example.utils.UrlValidationResult
import com.google.common.util.concurrent.ListenableFuture
import java.io.File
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

data class StoryPlaybackState(
  val hasActiveEpisode: Boolean = false,
  val seriesId: String = "",
  val seriesTitle: String = "",
  val creatorName: String = "",
  val episodeId: String = "",
  val episodeTitle: String = "",
  val episodeNumber: Int = 1,
  val coverImageUrl: String = "",
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val playbackSpeed: Float = 1.0f,
  val isLocalOffline: Boolean = false,
  val errorMessage: String? = null,
) {
  fun progressFraction(): Float =
    if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

class StoryAudioController(
  private val context: Context,
  private val cloudRepository: CloudContentRepository,
  private val preferencesManager: PreferencesManager,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val connectMutex = Mutex()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var mediaController: MediaController? = null
  private var pendingConnectDeferred: CompletableDeferred<MediaController?>? = null
  private var playerListener: Player.Listener? = null
  private var progressJob: Job? = null
  private var playJob: Job? = null

  private var pendingSeekPositionMs: Long = 0L
  private var lastFlushClockMs: Long = 0L
  private var lastCloudSyncClockMs: Long = 0L

  var onStoryPlaybackStarting: () -> Unit = {}

  private val _state = MutableStateFlow(StoryPlaybackState())
  val state: StateFlow<StoryPlaybackState> = _state.asStateFlow()

  init {
    scope.launch {
      val speed = runCatching { preferencesManager.userPreferences.first().storyPlaybackSpeed }.getOrDefault(1.0f)
      _state.update { it.copy(playbackSpeed = speed) }
    }
  }

  private suspend fun getOrConnectController(): MediaController? {
    if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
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
              SessionToken(context, ComponentName(context, StoryPlaybackService::class.java))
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
            onStoryPlaybackStarting()
            startProgressPolling()
          } else {
            flushProgress(forceCloud = true, completed = false)
            stopProgressPolling()
          }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
          val buffering = playbackState == Player.STATE_BUFFERING
          val dur = runCatching { controller.duration.coerceAtLeast(0L) }.getOrDefault(0L)
          if (playbackState == Player.STATE_READY && pendingSeekPositionMs > 0L) {
            val targetPos =
              if (dur > 0L) pendingSeekPositionMs.coerceIn(0L, (dur - 1000L).coerceAtLeast(0L))
              else pendingSeekPositionMs
            pendingSeekPositionMs = 0L
            runCatching { controller.seekTo(targetPos) }
            _state.update { it.copy(positionMs = targetPos) }
          }
          _state.update {
            it.copy(
              isBuffering = buffering,
              durationMs = if (dur > 0L) dur else it.durationMs,
            )
          }
          if (playbackState == Player.STATE_ENDED) {
            stopProgressPolling()
            flushProgress(forceCloud = true, completed = true)
            val hadNext = tryPlayNextEpisodeInternal()
            if (!hadNext) {
              _state.update { it.copy(isPlaying = false, isBuffering = false, positionMs = 0L) }
            }
          }
        }

        override fun onPlayerError(error: PlaybackException) {
          stopProgressPolling()
          _state.update {
            it.copy(
              isPlaying = false,
              isBuffering = false,
              errorMessage = mapError(error),
            )
          }
        }
      }
    playerListener = listener
    controller.addListener(listener)
  }

  private fun mapError(error: PlaybackException): String =
    when (error.errorCode) {
      PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
      PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
        "Network connection lost while streaming episode."
      PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
      PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
        "Episode audio file was not found. Please verify the audio link."
      PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
      PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ->
        "Unsupported audio format. Please use MP3, M4A, or AAC audio."
      PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED ->
        "Insecure http:// audio URLs are blocked. Use https://."
      else -> error.localizedMessage ?: "Unable to play this episode."
    }

  fun playEpisode(
    episode: StoryEpisodeDoc,
    series: StorySeriesDoc? = null,
    resumePositionMs: Long? = null,
  ) {
    val epId = episode.resolvedId()
    val seriesId = episode.seriesId
    if (epId.isBlank()) return

    onStoryPlaybackStarting()
    playJob?.cancel()
    playJob =
      scope.launch {
        val resolvedSeries =
          series ?: cloudRepository.storySeries.value.firstOrNull { it.resolvedId() == seriesId }
        val cover =
          episode.coverImageUrl.ifBlank { resolvedSeries?.coverImageUrl.orEmpty() }

        val downloadedMap = runCatching { preferencesManager.downloadedEpisodePaths.first() }.getOrDefault(emptyMap())
        currentCoroutineContext().ensureActive()
        val localPath = downloadedMap[epId]
        val localFile = localPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        val playableUri =
          if (localFile != null) Uri.fromFile(localFile).toString()
          else episode.audioUrl.trim()

        val savedProgress =
          runCatching { preferencesManager.storyProgressMap.first()[epId] }.getOrNull()
        currentCoroutineContext().ensureActive()
        val initialPos =
          resumePositionMs?.coerceAtLeast(0L)
            ?: if (savedProgress != null && !savedProgress.completed && savedProgress.positionMs > 1500L) {
              savedProgress.positionMs
            } else {
              0L
            }
        val expectedDuration = (episode.durationSec.coerceAtLeast(0) * 1000L)
        pendingSeekPositionMs = initialPos

        _state.update {
          it.copy(
            hasActiveEpisode = true,
            seriesId = seriesId,
            seriesTitle = resolvedSeries?.title.orEmpty(),
            creatorName = resolvedSeries?.creatorName.orEmpty(),
            episodeId = epId,
            episodeTitle = episode.title,
            episodeNumber = episode.episodeNumber,
            coverImageUrl = cover,
            isPlaying = false,
            isBuffering = true,
            positionMs = initialPos,
            durationMs = expectedDuration,
            isLocalOffline = localFile != null,
            errorMessage = null,
          )
        }

        when (val validation = AudioUrlValidator.validatePlayableUri(playableUri)) {
          is UrlValidationResult.Invalid -> {
            pendingSeekPositionMs = 0L
            _state.update {
              it.copy(isPlaying = false, isBuffering = false, errorMessage = validation.reason)
            }
            return@launch
          }
          is UrlValidationResult.Valid -> {
            val player = getOrConnectController()
            if (player == null) {
              _state.update {
                it.copy(
                  isPlaying = false,
                  isBuffering = false,
                  errorMessage = "Audio playback service unavailable.",
                )
              }
              return@launch
            }
            try {
              val metadata =
                MediaMetadata.Builder()
                  .setTitle(episode.title)
                  .setArtist(resolvedSeries?.title ?: "Audio Story")
                  .apply {
                    if (cover.startsWith("https://", ignoreCase = true)) {
                      runCatching { setArtworkUri(Uri.parse(cover)) }
                    }
                  }
                  .build()
              val item =
                MediaItem.Builder()
                  .setUri(Uri.parse(validation.normalizedUrl))
                  .setMediaId(epId)
                  .setMediaMetadata(metadata)
                  .build()

              player.setMediaItem(item)
              player.setPlaybackSpeed(_state.value.playbackSpeed)
              player.prepare()
              player.play()
            } catch (e: Exception) {
              stopProgressPolling()
              _state.update {
                it.copy(
                  isPlaying = false,
                  isBuffering = false,
                  errorMessage = e.localizedMessage ?: "Failed to start episode playback.",
                )
              }
            }
          }
        }
      }
  }

  fun togglePlayPause() {
    val current = _state.value
    val controller = mediaController
    if (!current.hasActiveEpisode || controller == null || !controller.isConnected) {
      val ep = cloudRepository.storyEpisodes.value.firstOrNull { it.resolvedId() == current.episodeId }
      if (ep != null) {
        playEpisode(ep, resumePositionMs = current.positionMs)
      }
      return
    }
    runCatching {
      if (controller.isPlaying) {
        controller.pause()
      } else {
        onStoryPlaybackStarting()
        if (controller.playbackState == Player.STATE_IDLE) {
          val ep = cloudRepository.storyEpisodes.value.firstOrNull { it.resolvedId() == current.episodeId }
          if (ep != null) playEpisode(ep, resumePositionMs = current.positionMs)
        } else {
          controller.play()
        }
      }
    }
  }

  fun pauseStoryIfPlaying() {
    val controller = mediaController ?: return
    if (runCatching { controller.isPlaying }.getOrDefault(false)) {
      flushProgress(forceCloud = true, completed = false)
      runCatching { controller.pause() }
    }
  }

  fun seekTo(positionMs: Long) {
    val maxDur = _state.value.durationMs
    val clamped = if (maxDur > 0L) positionMs.coerceIn(0L, maxDur) else positionMs.coerceAtLeast(0L)
    runCatching { mediaController?.seekTo(clamped) }
    _state.update { it.copy(positionMs = clamped) }
    flushProgress(forceCloud = false, completed = false)
  }

  fun skipBackward15() {
    val target = (_state.value.positionMs - 15_000L).coerceAtLeast(0L)
    seekTo(target)
  }

  fun skipForward30() {
    val dur = _state.value.durationMs
    val raw = _state.value.positionMs + 30_000L
    val target = if (dur > 0L) raw.coerceAtMost(dur) else raw
    seekTo(target)
  }

  fun playNextEpisode() {
    tryPlayNextEpisodeInternal()
  }

  private fun tryPlayNextEpisodeInternal(): Boolean {
    val current = _state.value
    val nowMs = System.currentTimeMillis()
    val seriesEpisodes =
      cloudRepository.storyEpisodes.value
        .filter { it.seriesId == current.seriesId && it.isVisibleToUsers(nowMs) }
        .sortedBy { it.episodeNumber }
    val idx = seriesEpisodes.indexOfFirst { it.resolvedId() == current.episodeId }
    val next = if (idx >= 0 && idx + 1 < seriesEpisodes.size) seriesEpisodes[idx + 1] else null
    return if (next != null) {
      playEpisode(next, resumePositionMs = 0L)
      true
    } else {
      false
    }
  }

  fun playPreviousEpisode() {
    val current = _state.value
    if (current.positionMs > 8_000L) {
      seekTo(0L)
      return
    }
    val nowMs = System.currentTimeMillis()
    val seriesEpisodes =
      cloudRepository.storyEpisodes.value
        .filter { it.seriesId == current.seriesId && it.isVisibleToUsers(nowMs) }
        .sortedBy { it.episodeNumber }
    val idx = seriesEpisodes.indexOfFirst { it.resolvedId() == current.episodeId }
    val prev = if (idx > 0) seriesEpisodes[idx - 1] else null
    if (prev != null) {
      playEpisode(prev, resumePositionMs = 0L)
    } else {
      seekTo(0L)
    }
  }

  fun cyclePlaybackSpeed() {
    val next =
      when (_state.value.playbackSpeed) {
        0.75f -> 1.0f
        1.0f -> 1.25f
        1.25f -> 1.5f
        1.5f -> 2.0f
        else -> 0.75f
      }
    runCatching { mediaController?.setPlaybackSpeed(next) }
    _state.update { it.copy(playbackSpeed = next) }
    scope.launch { preferencesManager.setStoryPlaybackSpeed(next) }
  }

  fun clearError() {
    _state.update { it.copy(errorMessage = null) }
  }

  private fun startProgressPolling() {
    progressJob?.cancel()
    progressJob =
      scope.launch {
        while (true) {
          mediaController?.let { player ->
            runCatching {
              val pos = player.currentPosition.coerceAtLeast(0L)
              val dur = player.duration.coerceAtLeast(_state.value.durationMs)
              _state.update { it.copy(positionMs = pos, durationMs = dur) }
              val nowClock = SystemClock.elapsedRealtime()
              if (nowClock - lastFlushClockMs >= 3000L) {
                lastFlushClockMs = nowClock
                flushProgress(forceCloud = (nowClock - lastCloudSyncClockMs >= 15_000L), completed = false)
              }
            }
          }
          delay(500L)
        }
      }
  }

  private fun flushProgress(forceCloud: Boolean, completed: Boolean) {
    val snap = _state.value
    if (snap.episodeId.isBlank()) return
    val isDone = completed || (snap.durationMs > 5_000L && snap.positionMs >= snap.durationMs - 2_000L)
    val nowClock = SystemClock.elapsedRealtime()
    scope.launch {
      preferencesManager.saveStoryEpisodeProgress(
        seriesId = snap.seriesId,
        episodeId = snap.episodeId,
        positionMs = if (completed) snap.durationMs else snap.positionMs,
        durationMs = snap.durationMs,
        completed = isDone,
      )
      if (forceCloud || isDone) {
        lastCloudSyncClockMs = nowClock
        cloudRepository.syncStoryProgressToCloud(
          StoryEpisodeProgress(
            episodeId = snap.episodeId,
            seriesId = snap.seriesId,
            positionMs = if (completed) snap.durationMs else snap.positionMs,
            durationMs = snap.durationMs,
            completed = isDone,
            updatedAtMs = System.currentTimeMillis(),
          )
        )
      }
    }
  }

  private fun stopProgressPolling() {
    progressJob?.cancel()
    progressJob = null
  }

  fun release() {
    flushProgress(forceCloud = true, completed = false)
    playJob?.cancel()
    stopProgressPolling()
    mediaController?.let { controller ->
      playerListener?.let { listener -> runCatching { controller.removeListener(listener) } }
    }
    controllerFuture?.let { MediaController.releaseFuture(it) }
    controllerFuture = null
    mediaController = null
    scope.cancel()
  }
}
