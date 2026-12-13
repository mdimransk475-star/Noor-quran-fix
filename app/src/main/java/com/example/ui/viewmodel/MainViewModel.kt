package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.location.Geocoder
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NoorQuranApp
import com.example.audio.AudioPlaybackState
import com.example.audio.StoryPlaybackState
import com.example.audio.VoiceRecorderState
import com.example.data.firebase.AuthSessionState
import com.example.data.local.BookmarkEntity
import com.example.data.local.CachedSessionSummary
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.IslamicData
import com.example.data.local.QuranCatalog
import com.example.data.local.ReadingHistoryEntity
import com.example.data.local.RecentlyPlayedEntity
import com.example.data.repository.StorageStats
import com.example.data.repository.VerseSearchResult
import com.example.model.AdminEntryDoc
import com.example.model.AmbienceType
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.Ayah
import com.example.model.BackgroundAudioTrack
import com.example.model.BackgroundImageAsset
import com.example.model.BackgroundVideoAsset
import com.example.model.BroadcastStoryDoc
import com.example.model.GlobalAppSettings
import com.example.model.HadithItem
import com.example.model.HijriDateInfo
import com.example.model.ListeningInsightsSummary
import com.example.model.ListeningStatsCalculator
import com.example.model.PrayerTimesData
import com.example.model.PublicInfoItem
import com.example.model.Qari
import com.example.model.QuranAudioTrack
import com.example.model.QuranPlaylist
import com.example.model.StoryEpisodeDoc
import com.example.model.StoryEpisodeProgress
import com.example.model.StorySeriesDoc
import com.example.model.SurahInfo
import com.example.model.UserPreferences
import com.example.model.UserProfileDoc
import com.example.utils.PrayerTimeCalculator
import com.google.firebase.auth.FirebaseUser
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AdminOpFeedback(
  val message: String,
  val isError: Boolean,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as NoorQuranApp
  private val repository = app.quranRepository
  private val authRepository = app.authRepository
  val cloudRepository = app.cloudRepository
  private val prefsManager = app.preferencesManager
  val audioController = app.audioController
  val storyAudioController = app.storyAudioController
  val voiceRecorderEngine = app.voiceRecorderEngine
  private val connectivityObserver = app.connectivityObserver

  val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline

  val preferences: StateFlow<UserPreferences> =
    prefsManager.userPreferences.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = UserPreferences(),
    )

  private val _authState = MutableStateFlow<AuthSessionState>(AuthSessionState.Loading)
  val authState: StateFlow<AuthSessionState> = _authState.asStateFlow()

  private val _authBusy = MutableStateFlow(false)
  val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

  private val _authError = MutableStateFlow<String?>(null)
  val authError: StateFlow<String?> = _authError.asStateFlow()

  val surahs: StateFlow<List<SurahInfo>> = cloudRepository.surahs
  val reciters: StateFlow<List<Qari>> = cloudRepository.reciters
  val quranAudioTracks: StateFlow<List<QuranAudioTrack>> = cloudRepository.quranAudioTracks
  val backgroundAudioTracks: StateFlow<List<BackgroundAudioTrack>> =
    cloudRepository.backgroundAudioTracks
  val backgroundImages: StateFlow<List<BackgroundImageAsset>> = cloudRepository.backgroundImages
  val backgroundVideos: StateFlow<List<BackgroundVideoAsset>> = cloudRepository.backgroundVideos
  val publicInfoItems: StateFlow<List<PublicInfoItem>> = cloudRepository.publicInfoItems
  val broadcastStories: StateFlow<List<BroadcastStoryDoc>> = cloudRepository.broadcastStories
  val storySeries: StateFlow<List<StorySeriesDoc>> = cloudRepository.storySeries
  val storyEpisodes: StateFlow<List<StoryEpisodeDoc>> = cloudRepository.storyEpisodes
  val globalAppSettings: StateFlow<GlobalAppSettings> = cloudRepository.appSettings
  val registeredUsers: StateFlow<List<UserProfileDoc>> = cloudRepository.registeredUsers
  val adminEntries: StateFlow<List<AdminEntryDoc>> = cloudRepository.adminEntries

  val storyProgressMap: StateFlow<Map<String, StoryEpisodeProgress>> =
    prefsManager.storyProgressMap.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyMap(),
    )

  val downloadedEpisodePaths: StateFlow<Map<String, String>> =
    prefsManager.downloadedEpisodePaths.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyMap(),
    )

  val seenStoryIds: StateFlow<Set<String>> =
    prefsManager.seenStoryIds.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptySet(),
    )

  val notifiedStoryIds: StateFlow<Set<String>> =
    prefsManager.notifiedStoryIds.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptySet(),
    )

  val notifiedSeriesIds: StateFlow<Set<String>> =
    prefsManager.notifiedSeriesIds.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptySet(),
    )

  val notifiedEpisodeIds: StateFlow<Set<String>> =
    prefsManager.notifiedEpisodeIds.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptySet(),
    )

  val activeBroadcastStories: StateFlow<List<BroadcastStoryDoc>> =
    cloudRepository.broadcastStories
      .combine(seenStoryIds) { stories, _ ->
        val now = System.currentTimeMillis()
        stories.filter { s -> s.isVisibleToUsers(now) }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val listeningInsights: StateFlow<ListeningInsightsSummary> =
    prefsManager.localListeningSnapshot
      .combine(preferences) { snapshot, prefs ->
        ListeningStatsCalculator.computeSummary(
          snapshot = snapshot,
          dailyGoalMinutes = prefs.dailyListeningGoalMinutes,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ListeningInsightsSummary())

  val audioState: StateFlow<AudioPlaybackState> = audioController.state
  val storyPlaybackState: StateFlow<StoryPlaybackState> = storyAudioController.state
  val recorderState: StateFlow<VoiceRecorderState> = voiceRecorderEngine.state

  private val _activeMiniPlayerMode = MutableStateFlow("QURAN")
  val activeMiniPlayerMode: StateFlow<String> = _activeMiniPlayerMode.asStateFlow()

  private val _episodeDownloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
  val episodeDownloadProgress: StateFlow<Map<String, Float>> = _episodeDownloadProgress.asStateFlow()

  val bookmarks: StateFlow<List<BookmarkEntity>> =
    repository.bookmarks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val readingHistory: StateFlow<List<ReadingHistoryEntity>> =
    repository.readingHistory.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val downloadedAudio: StateFlow<List<DownloadedAudioEntity>> =
    repository.downloadedAudio.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val recentlyPlayed: StateFlow<List<RecentlyPlayedEntity>> =
    repository.recentlyPlayed.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  private val _storageStats = MutableStateFlow(StorageStats())
  val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

  private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
  val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

  private val _uploadProgress = MutableStateFlow<Float?>(null)
  val uploadProgress: StateFlow<Float?> = _uploadProgress.asStateFlow()

  private val _adminFeedback = MutableStateFlow<AdminOpFeedback?>(null)
  val adminFeedback: StateFlow<AdminOpFeedback?> = _adminFeedback.asStateFlow()

  private val _verseSearchResults = MutableStateFlow<List<VerseSearchResult>>(emptyList())
  val verseSearchResults: StateFlow<List<VerseSearchResult>> = _verseSearchResults.asStateFlow()

  private val _isSearchingVerses = MutableStateFlow(false)
  val isSearchingVerses: StateFlow<Boolean> = _isSearchingVerses.asStateFlow()

  private val _gpsCityLabel = MutableStateFlow<String?>(null)

  val hijriDate: HijriDateInfo = PrayerTimeCalculator.getCurrentHijriDate()

  val dailyAyah: Ayah
    get() {
      val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
      val pool = QuranCatalog.dailyAyahPool
      return pool[dayOfYear % pool.size]
    }

  val dailyHadith: HadithItem
    get() {
      val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
      val pool = IslamicData.hadiths
      return pool[dayOfYear % pool.size]
    }

  private var wasOnline = true

  init {
    wasOnline = isOnline.value
    viewModelScope.launch {
      authRepository.observeAuthUser().collect { user ->
        if (user == null) {
          cloudRepository.stopListeners()
          val prefs = prefsManager.userPreferences.first()
          if (prefs.offlineModeEntered) {
            val customName = prefsManager.getCustomDisplayName().ifBlank { "Offline Reader" }
            _authState.value = AuthSessionState.OfflineGuest(displayName = customName)
          } else {
            _authState.value = AuthSessionState.SignedOut
          }
        } else {
          hydrateSignedInSession(user)
        }
      }
    }

    // Auto-sync cloud catalog when connectivity transitions from offline -> online
    viewModelScope.launch {
      isOnline.collect { online ->
        if (online && !wasOnline) {
          val user = authRepository.currentUser()
          if (user != null) {
            hydrateSignedInSession(user)
          }
        }
        wasOnline = online
      }
    }

    viewModelScope.launch {
      audioState.collect { st ->
        if (st.isPlaying) _activeMiniPlayerMode.value = "QURAN"
      }
    }
    viewModelScope.launch {
      storyPlaybackState.collect { st ->
        if (st.isPlaying) _activeMiniPlayerMode.value = "STORY"
      }
    }

    refreshStorageStats()
  }

  fun attemptAutoSignInOnStart() {
    viewModelScope.launch {
      if (authRepository.currentUser() != null) return@launch
      val prefs = prefsManager.userPreferences.first()
      if (!isOnline.value) {
        val customName = prefsManager.getCustomDisplayName().ifBlank { "Offline Reader" }
        if (prefs.offlineModeEntered) {
          _authState.value = AuthSessionState.OfflineGuest(displayName = customName)
        } else {
          _authState.value = AuthSessionState.SignedOut
        }
        return@launch
      }
      _authState.value = AuthSessionState.Loading
      val result = authRepository.attemptAutoSignIn()
      val user = result.getOrNull()
      if (user == null) {
        if (prefs.offlineModeEntered) {
          val customName = prefsManager.getCustomDisplayName().ifBlank { "Offline Reader" }
          _authState.value = AuthSessionState.OfflineGuest(displayName = customName)
        } else {
          _authState.value = AuthSessionState.SignedOut
        }
      }
    }
  }

  fun continueOffline() {
    viewModelScope.launch {
      prefsManager.setOfflineModeEntered(true)
      val customName = prefsManager.getCustomDisplayName().ifBlank { "Offline Reader" }
      _authError.value = null
      _authState.value = AuthSessionState.OfflineGuest(displayName = customName)
    }
  }

  fun signInWithGoogle(activityContext: Context) {
    if (_authBusy.value) return
    viewModelScope.launch {
      _authBusy.value = true
      _authError.value = null
      prefsManager.setOfflineModeEntered(false)
      val res = authRepository.signInWithGoogle(activityContext)
      res.onFailure { err ->
        _authError.value = err.message ?: "Google Sign-In failed"
      }
      _authBusy.value = false
    }
  }

  fun signOut() {
    viewModelScope.launch {
      cloudRepository.stopListeners()
      prefsManager.setOfflineModeEntered(false)
      prefsManager.clearCachedAuthSession()
      authRepository.signOut()
      _authError.value = null
      _authState.value = AuthSessionState.SignedOut
    }
  }

  fun updateUserDisplayName(newName: String) {
    viewModelScope.launch {
      val res = authRepository.updateDisplayName(newName)
      res.onSuccess { cleanName ->
        prefsManager.setCustomDisplayName(cleanName)
        val cur = _authState.value
        if (cur is AuthSessionState.SignedIn) {
          _authState.value = cur.copy(displayName = cleanName)
        } else if (cur is AuthSessionState.OfflineGuest) {
          _authState.value = cur.copy(displayName = cleanName)
        }
      }
    }
  }

  fun clearAuthError() {
    _authError.value = null
  }

  fun clearAdminFeedback() {
    _adminFeedback.value = null
  }

  private suspend fun hydrateSignedInSession(user: FirebaseUser) {
    val cached = prefsManager.getCachedAuthSession(expectedUid = user.uid)
    val customName = prefsManager.getCustomDisplayName()
    val online = isOnline.value
    val lang = preferences.value.language.code

    val profile = if (online) authRepository.ensureUserProfileSynced(user, lang) else null
    val isAdmin =
      if (online) authRepository.checkAdminPrivilege(user, cached?.isAdmin ?: false)
      else cached?.isAdmin ?: false
    val status = profile?.status ?: cached?.userStatus ?: "active"
    val resolvedName =
      customName.ifBlank { null }
        ?: user.displayName?.ifBlank { null }
        ?: profile?.displayName?.ifBlank { null }
        ?: cached?.displayName?.ifBlank { null }
        ?: "Noor Reader"

    val summary =
      CachedSessionSummary(
        uid = user.uid,
        email = user.email ?: cached?.email ?: "",
        displayName = resolvedName,
        photoUrl = user.photoUrl?.toString() ?: profile?.photoUrl ?: cached?.photoUrl ?: "",
        isEmailVerified = user.isEmailVerified,
        isAdmin = isAdmin,
        userStatus = status,
      )
    prefsManager.saveCachedAuthSession(summary)

    _authState.value =
      AuthSessionState.SignedIn(
        uid = summary.uid,
        email = summary.email,
        displayName = summary.displayName,
        photoUrl = summary.photoUrl,
        isEmailVerified = summary.isEmailVerified,
        isAdmin = summary.isAdmin,
        userStatus = summary.userStatus,
      )
    if (online) {
      cloudRepository.startCatalogListeners(isAdmin = isAdmin)
      viewModelScope.launch { cloudRepository.pullListeningStatsFromCloud() }
      viewModelScope.launch { cloudRepository.pullStoryProgressFromCloud() }
    }
  }

  // --- Admin Operations ---

  fun saveSurahMetadata(surah: SurahInfo) {
    viewModelScope.launch {
      val res = cloudRepository.saveSurahMetadata(surah)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Surah #${surah.number} updated in cloud.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Failed saving Surah", true)
    }
  }

  fun uploadAndAssignSurahImage(surah: SurahInfo, imageUri: Uri) {
    viewModelScope.launch {
      try {
        _uploadProgress.value = 0.02f
        val ext = cloudRepository.resolveFileExtension(imageUri, "jpg")
        val path = "surah_images/surah_${surah.number}_${System.currentTimeMillis()}.$ext"
        val uploadRes =
          cloudRepository.uploadMediaFile(imageUri, path, expectedMimePrefix = "image/") { prog ->
            _uploadProgress.value = prog
          }
        val imageUrl =
          uploadRes.getOrElse { err ->
            _adminFeedback.value = AdminOpFeedback(err.message ?: "Image upload failed", true)
            return@launch
          }
        val saveRes = cloudRepository.saveSurahMetadata(surah.copy(backgroundImageUrl = imageUrl))
        _adminFeedback.value =
          if (saveRes.isSuccess)
            AdminOpFeedback("Surah #${surah.number} artwork uploaded & saved.", false)
          else AdminOpFeedback(saveRes.exceptionOrNull()?.message ?: "Failed saving Surah", true)
      } finally {
        _uploadProgress.value = null
      }
    }
  }

  fun saveReciter(qari: Qari, photoUri: Uri? = null, sortOrder: Int = 50) {
    viewModelScope.launch {
      try {
        val docId = qari.id.ifBlank { "qari_${java.util.UUID.randomUUID().toString().take(8)}" }
        var resolvedImageUrl = qari.imageUrl
        if (photoUri != null) {
          _uploadProgress.value = 0.02f
          val ext = cloudRepository.resolveFileExtension(photoUri, "jpg")
          val path = "reciter_photos/${docId}_${System.currentTimeMillis()}.$ext"
          val uploadRes =
            cloudRepository.uploadMediaFile(photoUri, path, expectedMimePrefix = "image/") { prog ->
              _uploadProgress.value = prog
            }
          resolvedImageUrl =
            uploadRes.getOrElse { err ->
              _adminFeedback.value =
                AdminOpFeedback(err.message ?: "Reciter photo upload failed", true)
              return@launch
            }
        }
        val res =
          cloudRepository.saveReciter(
            qari = qari.copy(id = docId, imageUrl = resolvedImageUrl),
            isFeatured = true,
            sortOrder = sortOrder,
          )
        _adminFeedback.value =
          if (res.isSuccess) AdminOpFeedback("Reciter profile saved.", false)
          else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Failed saving reciter", true)
      } finally {
        _uploadProgress.value = null
      }
    }
  }

  fun deleteReciter(reciterId: String) {
    viewModelScope.launch {
      val res = cloudRepository.deleteReciter(reciterId)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Reciter removed.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Delete failed", true)
    }
  }

  fun uploadAndSaveQuranAudio(
    existingId: String,
    title: String,
    surahNumber: Int,
    surahName: String,
    reciterId: String,
    reciterName: String,
    audioType: String,
    audioUri: Uri?,
    manualAudioUrl: String,
  ) {
    viewModelScope.launch {
      try {
        val safeSurah = surahNumber.coerceIn(1, 114)
        var resolvedUrl = manualAudioUrl.trim()
        if (audioUri != null) {
          _uploadProgress.value = 0.02f
          val ext = cloudRepository.resolveFileExtension(audioUri, "mp3")
          val safeReciter = reciterId.ifBlank { "custom" }
          val path = "quran_audio/${safeReciter}_${safeSurah}_${System.currentTimeMillis()}.$ext"
          val uploadRes =
            cloudRepository.uploadMediaFile(audioUri, path, expectedMimePrefix = "audio/") { prog ->
              _uploadProgress.value = prog
            }
          resolvedUrl =
            uploadRes.getOrElse { err ->
              _adminFeedback.value =
                AdminOpFeedback(err.message ?: "Quran audio file upload failed", true)
              return@launch
            }
        }
        val res =
          cloudRepository.saveQuranAudio(
            QuranAudioTrack(
              id = existingId,
              title = title.trim(),
              surahNumber = safeSurah,
              surahName = surahName.trim(),
              reciterId = reciterId.ifBlank { "custom" },
              reciterName = reciterName.trim(),
              audioType = audioType,
              audioUrl = resolvedUrl,
            )
          )
        _adminFeedback.value =
          if (res.isSuccess)
            AdminOpFeedback(
              if (audioUri != null) "Audio uploaded to Cloud Storage & linked to Surah #$safeSurah."
              else "Quran audio URL & metadata saved to Firestore.",
              false,
            )
          else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Failed saving audio track", true)
      } finally {
        _uploadProgress.value = null
      }
    }
  }

  fun deleteQuranAudio(audioId: String) {
    viewModelScope.launch {
      val res = cloudRepository.deleteQuranAudio(audioId)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Quran audio deleted.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Delete failed", true)
    }
  }

  fun uploadAndSaveBackgroundAudio(
    existingId: String,
    title: String,
    titleBn: String,
    category: String,
    audioUri: Uri?,
    manualAudioUrl: String,
    isActive: Boolean,
  ) {
    viewModelScope.launch {
      try {
        var resolvedUrl = manualAudioUrl.trim()
        if (audioUri != null) {
          _uploadProgress.value = 0.02f
          val ext = cloudRepository.resolveFileExtension(audioUri, "mp3")
          val path = "background_audio/bg_${System.currentTimeMillis()}.$ext"
          val uploadRes =
            cloudRepository.uploadMediaFile(audioUri, path, expectedMimePrefix = "audio/") { prog ->
              _uploadProgress.value = prog
            }
          resolvedUrl =
            uploadRes.getOrElse { err ->
              _adminFeedback.value =
                AdminOpFeedback(err.message ?: "Background audio upload failed", true)
              return@launch
            }
        }
        val res =
          cloudRepository.saveBackgroundAudio(
            BackgroundAudioTrack(
              id = existingId,
              title = title.trim(),
              titleBn = titleBn.trim().ifBlank { title.trim() },
              category = category,
              audioUrl = resolvedUrl,
              isActive = isActive,
            )
          )
        _adminFeedback.value =
          if (res.isSuccess) AdminOpFeedback("Background audio track saved.", false)
          else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Failed saving background audio", true)
      } finally {
        _uploadProgress.value = null
      }
    }
  }

  fun deleteBackgroundAudio(trackId: String) {
    viewModelScope.launch {
      val res = cloudRepository.deleteBackgroundAudio(trackId)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Background audio track deleted.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Delete failed", true)
    }
  }

  fun uploadAndSaveBackgroundImage(
    existingId: String,
    title: String,
    assignedSurahNumber: Int,
    imageUri: Uri?,
    manualImageUrl: String,
  ) {
    viewModelScope.launch {
      try {
        var resolvedUrl = manualImageUrl.trim()
        if (imageUri != null) {
          _uploadProgress.value = 0.02f
          val ext = cloudRepository.resolveFileExtension(imageUri, "jpg")
          val path = "background_images/img_${System.currentTimeMillis()}.$ext"
          val uploadRes =
            cloudRepository.uploadMediaFile(imageUri, path, expectedMimePrefix = "image/") { prog ->
              _uploadProgress.value = prog
            }
          resolvedUrl =
            uploadRes.getOrElse { err ->
              _adminFeedback.value =
                AdminOpFeedback(err.message ?: "Background image upload failed", true)
              return@launch
            }
        }
        val res =
          cloudRepository.saveBackgroundImage(
            BackgroundImageAsset(
              id = existingId,
              title = title.trim(),
              imageUrl = resolvedUrl,
              assignedSurahNumber = assignedSurahNumber,
            )
          )
        _adminFeedback.value =
          if (res.isSuccess) AdminOpFeedback("Background image saved & assigned.", false)
          else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Failed saving image", true)
      } finally {
        _uploadProgress.value = null
      }
    }
  }

  fun deleteBackgroundImage(imageId: String) {
    viewModelScope.launch {
      val res = cloudRepository.deleteBackgroundImage(imageId)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Background image deleted.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Delete failed", true)
    }
  }

  fun uploadAndSaveBackgroundVideo(
    existingId: String,
    title: String,
    titleBn: String,
    description: String,
    category: String,
    suggestedAmbienceId: String,
    videoUri: Uri?,
    manualVideoUrl: String,
    thumbUri: Uri?,
    manualThumbUrl: String,
    isActive: Boolean,
    sortOrder: Int = 50,
    hasAudio: Boolean = false,
    defaultMuted: Boolean = true,
    defaultVolume: Float = 0.6f,
  ) {
    viewModelScope.launch {
      try {
        var resolvedVideoUrl = manualVideoUrl.trim()
        if (videoUri != null) {
          _uploadProgress.value = 0.02f
          val ext = cloudRepository.resolveFileExtension(videoUri, "mp4")
          val path = "background_videos/vid_${System.currentTimeMillis()}.$ext"
          val uploadRes =
            cloudRepository.uploadMediaFile(videoUri, path, expectedMimePrefix = "video/") { prog ->
              _uploadProgress.value = prog
            }
          resolvedVideoUrl =
            uploadRes.getOrElse { err ->
              _adminFeedback.value =
                AdminOpFeedback(err.message ?: "Background video upload failed", true)
              return@launch
            }
        }
        var resolvedThumbUrl = manualThumbUrl.trim()
        if (thumbUri != null) {
          _uploadProgress.value = 0.02f
          val ext = cloudRepository.resolveFileExtension(thumbUri, "jpg")
          val path = "background_videos/thumb_${System.currentTimeMillis()}.$ext"
          val uploadRes =
            cloudRepository.uploadMediaFile(thumbUri, path, expectedMimePrefix = "image/") { prog ->
              _uploadProgress.value = prog
            }
          resolvedThumbUrl =
            uploadRes.getOrElse { err ->
              _adminFeedback.value =
                AdminOpFeedback(err.message ?: "Video thumbnail upload failed", true)
              return@launch
            }
        }
        val res =
          cloudRepository.saveBackgroundVideo(
            BackgroundVideoAsset(
              id = existingId,
              title = title.trim(),
              titleBn = titleBn.trim().ifBlank { title.trim() },
              description = description.trim(),
              category = category.trim().ifBlank { "Nature" },
              videoUrl = resolvedVideoUrl,
              thumbnailUrl = resolvedThumbUrl,
              suggestedAmbienceId = suggestedAmbienceId.ifBlank { "nature" },
              hasAudio = hasAudio,
              defaultMuted = if (hasAudio) defaultMuted else true,
              defaultVolume = defaultVolume.coerceIn(0f, 1f),
              isActive = isActive,
              sortOrder = sortOrder,
            )
          )
        _adminFeedback.value =
          if (res.isSuccess) AdminOpFeedback("Background video saved.", false)
          else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Failed saving background video", true)
      } finally {
        _uploadProgress.value = null
      }
    }
  }

  fun deleteBackgroundVideo(videoId: String) {
    viewModelScope.launch {
      val res = cloudRepository.deleteBackgroundVideo(videoId)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Background video deleted.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Delete failed", true)
    }
  }

  fun savePublicInfoItem(item: PublicInfoItem) {
    viewModelScope.launch {
      val res = cloudRepository.savePublicInfoItem(item)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Public profile item saved.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Failed saving public info", true)
    }
  }

  fun deletePublicInfoItem(itemId: String) {
    viewModelScope.launch {
      val res = cloudRepository.deletePublicInfoItem(itemId)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Public profile item removed.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Delete failed", true)
    }
  }

  fun movePublicInfoItem(itemId: String, moveUp: Boolean) {
    viewModelScope.launch {
      val res = cloudRepository.movePublicInfoItem(itemId, moveUp)
      if (res.isFailure) {
        _adminFeedback.value =
          AdminOpFeedback(res.exceptionOrNull()?.message ?: "Reorder failed", true)
      }
    }
  }

  fun uploadAndSaveBroadcastStory(
    existingId: String,
    title: String,
    caption: String,
    contentKind: String,
    articleBody: String,
    mediaType: String,
    mediaUri: Uri?,
    manualMediaUrl: String,
    accentHex: String,
    category: String,
    status: String,
    isPermanent: Boolean,
    durationHours: Int,
    isActive: Boolean,
  ) {
    viewModelScope.launch {
      try {
        val type = mediaType.uppercase().ifBlank { "TEXT" }
        var resolvedMediaUrl = manualMediaUrl.trim()
        if (mediaUri != null && (type == "IMAGE" || type == "VIDEO" || type == "AUDIO")) {
          _uploadProgress.value = 0.02f
          val fallbackExt =
            when (type) {
              "VIDEO" -> "mp4"
              "AUDIO" -> "mp3"
              else -> "jpg"
            }
          val prefix =
            when (type) {
              "VIDEO" -> "video/"
              "AUDIO" -> "audio/"
              else -> "image/"
            }
          val ext = cloudRepository.resolveFileExtension(mediaUri, fallbackExt)
          val path = "broadcast_stories/story_${System.currentTimeMillis()}.$ext"
          val uploadRes =
            cloudRepository.uploadMediaFile(mediaUri, path, expectedMimePrefix = prefix) { prog ->
              _uploadProgress.value = prog
            }
          resolvedMediaUrl =
            uploadRes.getOrElse { err ->
              _adminFeedback.value =
                AdminOpFeedback(err.message ?: "Story media upload failed", true)
              return@launch
            }
        }
        val now = System.currentTimeMillis()
        val expiresAt =
          if (isPermanent) 0L
          else now + durationHours.coerceIn(1, 720).toLong() * 3600L * 1000L
        val res =
          cloudRepository.saveBroadcastStory(
            BroadcastStoryDoc(
              id = existingId,
              title = title.trim(),
              caption = caption.trim(),
              contentKind = contentKind.ifBlank { BroadcastStoryDoc.KIND_STORY },
              articleBody = articleBody.trim(),
              mediaType = type,
              mediaUrl = resolvedMediaUrl,
              accentHex = accentHex.ifBlank { "#1E6F5C" },
              category = category.trim().ifBlank { "Reminder" },
              status = status.ifBlank { BroadcastStoryDoc.STATUS_PUBLISHED },
              createdAtMs = if (existingId.isBlank()) now else 0L,
              expiresAtMs = expiresAt,
              isActive = isActive,
            )
          )
        _adminFeedback.value =
          if (res.isSuccess) AdminOpFeedback("Story / content saved!", false)
          else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Failed saving story", true)
      } finally {
        _uploadProgress.value = null
      }
    }
  }

  fun setStoryStatus(storyId: String, status: String) {
    viewModelScope.launch {
      val res = cloudRepository.setStoryStatus(storyId, status)
      _adminFeedback.value =
        if (res.isSuccess)
          AdminOpFeedback(
            if (status == BroadcastStoryDoc.STATUS_ARCHIVED) "Story archived." else "Story published.",
            false,
          )
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Status update failed", true)
    }
  }

  fun deleteBroadcastStory(storyId: String) {
    viewModelScope.launch {
      val res = cloudRepository.deleteBroadcastStory(storyId)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Story deleted.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Delete failed", true)
    }
  }

  fun markStorySeen(storyId: String) {
    viewModelScope.launch { prefsManager.markStorySeen(storyId) }
  }

  fun markStoriesNotified(storyIds: Collection<String>) {
    viewModelScope.launch { prefsManager.markStoriesNotified(storyIds) }
  }

  fun markSeriesNotified(seriesIds: Collection<String>) {
    viewModelScope.launch { prefsManager.markSeriesNotified(seriesIds) }
  }

  fun markEpisodesNotified(episodeIds: Collection<String>) {
    viewModelScope.launch { prefsManager.markEpisodesNotified(episodeIds) }
  }

  // --- Admin Podcast Studio & Voice Recorder Operations ---

  fun saveStorySeries(series: StorySeriesDoc, coverImageUri: Uri?) {
    viewModelScope.launch {
      try {
        var resolvedCoverUrl = series.coverImageUrl
        if (coverImageUri != null) {
          _uploadProgress.value = 0.02f
          val ext = cloudRepository.resolveFileExtension(coverImageUri, "jpg")
          val path = "story_podcasts/series/series_${System.currentTimeMillis()}.$ext"
          val uploadRes =
            cloudRepository.uploadMediaFile(coverImageUri, path, expectedMimePrefix = "image/") { prog ->
              _uploadProgress.value = prog
            }
          resolvedCoverUrl =
            uploadRes.getOrElse { err ->
              _adminFeedback.value =
                AdminOpFeedback(err.message ?: "Series cover upload failed", true)
              return@launch
            }
        }
        val res = cloudRepository.saveStorySeries(series.copy(coverImageUrl = resolvedCoverUrl))
        _adminFeedback.value =
          if (res.isSuccess) AdminOpFeedback("Podcast series saved!", false)
          else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Failed saving series", true)
      } finally {
        _uploadProgress.value = null
      }
    }
  }

  fun deleteStorySeries(seriesId: String) {
    viewModelScope.launch {
      val res = cloudRepository.deleteStorySeries(seriesId)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Podcast series deleted.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Delete series failed", true)
    }
  }

  fun saveStoryEpisode(episode: StoryEpisodeDoc, audioUri: Uri?, coverImageUri: Uri?) {
    viewModelScope.launch {
      try {
        var resolvedAudioUrl = episode.audioUrl
        if (audioUri != null) {
          _uploadProgress.value = 0.02f
          val ext = cloudRepository.resolveFileExtension(audioUri, "m4a")
          val path = "story_podcasts/episodes/ep_${System.currentTimeMillis()}.$ext"
          val uploadRes =
            cloudRepository.uploadMediaFile(audioUri, path, expectedMimePrefix = "audio/") { prog ->
              _uploadProgress.value = prog
            }
          resolvedAudioUrl =
            uploadRes.getOrElse { err ->
              _adminFeedback.value =
                AdminOpFeedback(err.message ?: "Episode audio upload failed", true)
              return@launch
            }
        }
        var resolvedCoverUrl = episode.coverImageUrl
        if (coverImageUri != null) {
          _uploadProgress.value = 0.02f
          val ext = cloudRepository.resolveFileExtension(coverImageUri, "jpg")
          val path = "story_podcasts/episodes/cover_${System.currentTimeMillis()}.$ext"
          val uploadRes =
            cloudRepository.uploadMediaFile(coverImageUri, path, expectedMimePrefix = "image/") { prog ->
              _uploadProgress.value = prog
            }
          resolvedCoverUrl =
            uploadRes.getOrElse { err ->
              _adminFeedback.value =
                AdminOpFeedback(err.message ?: "Episode cover upload failed", true)
              return@launch
            }
        }
        val res =
          cloudRepository.saveStoryEpisode(
            episode.copy(audioUrl = resolvedAudioUrl, coverImageUrl = resolvedCoverUrl)
          )
        _adminFeedback.value =
          if (res.isSuccess) AdminOpFeedback("Episode saved to Podcast Studio!", false)
          else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Failed saving episode", true)
      } finally {
        _uploadProgress.value = null
      }
    }
  }

  fun setStoryEpisodeStatus(episodeId: String, status: String) {
    viewModelScope.launch {
      val res = cloudRepository.setStoryEpisodeStatus(episodeId, status)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Episode status updated to $status.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Update failed", true)
    }
  }

  fun deleteStoryEpisode(episodeId: String) {
    viewModelScope.launch {
      val res = cloudRepository.deleteStoryEpisode(episodeId)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Episode deleted.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Delete failed", true)
    }
  }

  fun reorderStoryEpisode(seriesId: String, episodeId: String, moveUp: Boolean) {
    viewModelScope.launch {
      val res = cloudRepository.reorderStoryEpisode(seriesId, episodeId, moveUp)
      if (res.isFailure) {
        _adminFeedback.value =
          AdminOpFeedback(res.exceptionOrNull()?.message ?: "Reorder failed", true)
      }
    }
  }

  // --- Consumer Story Podcast Playback & Offline Downloads ---

  fun playStoryEpisode(episode: StoryEpisodeDoc, resumePositionMs: Long? = null) {
    _activeMiniPlayerMode.value = "STORY"
    val series = storySeries.value.firstOrNull { it.resolvedId() == episode.seriesId }
    storyAudioController.playEpisode(episode = episode, series = series, resumePositionMs = resumePositionMs)
  }

  fun downloadStoryEpisode(episode: StoryEpisodeDoc) {
    val eid = episode.resolvedId()
    if (eid.isBlank() || _episodeDownloadProgress.value.containsKey(eid)) return
    viewModelScope.launch {
      _episodeDownloadProgress.update { it + (eid to 0.25f) }
      cloudRepository.downloadStoryEpisodeAudio(episode)
      _episodeDownloadProgress.update { it - eid }
    }
  }

  fun deleteDownloadedStoryEpisode(episodeId: String) {
    viewModelScope.launch { cloudRepository.deleteDownloadedStoryEpisode(episodeId) }
  }

  fun updateUserAccess(user: UserProfileDoc, newRole: String, newStatus: String) {
    viewModelScope.launch {
      val res = cloudRepository.updateUserAccess(user, newRole, newStatus)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Updated access for ${user.email}.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Update failed", true)
    }
  }

  fun saveGlobalAppSettings(settings: GlobalAppSettings) {
    viewModelScope.launch {
      val res = cloudRepository.saveAppSettings(settings)
      _adminFeedback.value =
        if (res.isSuccess) AdminOpFeedback("Application settings updated.", false)
        else AdminOpFeedback(res.exceptionOrNull()?.message ?: "Failed saving settings", true)
    }
  }

  // --- Prayer, Storage & Preferences ---

  fun refreshStorageStats() {
    viewModelScope.launch { _storageStats.value = repository.getStorageStats() }
  }

  fun clearTempCache() {
    viewModelScope.launch {
      repository.clearCacheFiles()
      refreshStorageStats()
    }
  }

  fun computePrayerTimes(prefs: UserPreferences): PrayerTimesData {
    val customLat = prefs.customLatitude
    val customLon = prefs.customLongitude
    return if (customLat != null && customLon != null) {
      val label = _gpsCityLabel.value ?: String.format(Locale.US, "%.2f°, %.2f°", customLat, customLon)
      PrayerTimeCalculator.calculatePrayerTimes(
        latitude = customLat,
        longitude = customLon,
        timeZoneHours = PrayerTimeCalculator.localTimeZoneHours(),
        cityLabelBn = label,
        cityLabelEn = label,
      )
    } else {
      val city =
        IslamicData.cityPresets.firstOrNull { it.id == prefs.selectedCityId }
          ?: IslamicData.cityPresets.first()
      PrayerTimeCalculator.calculatePrayerTimes(
        latitude = city.latitude,
        longitude = city.longitude,
        timeZoneHours = city.timeZoneOffsetHours,
        cityLabelBn = city.nameBn,
        cityLabelEn = city.nameEn,
      )
    }
  }

  fun updateLocationFromCoordinates(lat: Double, lon: Double) {
    viewModelScope.launch {
      prefsManager.setCustomLocation(lat, lon)
      val resolved =
        withContext(Dispatchers.IO) {
          try {
            @Suppress("DEPRECATION")
            val addresses = Geocoder(app, Locale.getDefault()).getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull()
            listOfNotNull(addr?.locality ?: addr?.subAdminArea, addr?.countryName)
              .joinToString(", ")
              .ifBlank { null }
          } catch (_: Exception) {
            null
          }
        }
      _gpsCityLabel.value = resolved
    }
  }

  fun selectCity(cityId: String) {
    viewModelScope.launch {
      _gpsCityLabel.value = null
      prefsManager.setSelectedCity(cityId)
    }
  }

  fun setLanguage(lang: AppLanguage) {
    viewModelScope.launch { prefsManager.setLanguage(lang) }
  }

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { prefsManager.setThemeMode(mode) }
  }

  fun setArabicFontSize(size: Float) {
    viewModelScope.launch { prefsManager.setArabicFontSize(size) }
  }

  fun setTranslationFontSize(size: Float) {
    viewModelScope.launch { prefsManager.setTranslationFontSize(size) }
  }

  fun setDefaultQari(qariId: String) {
    viewModelScope.launch { prefsManager.setDefaultQari(qariId) }
  }

  fun setDailyGoal(ayahs: Int) {
    viewModelScope.launch { prefsManager.setDailyGoalAyahs(ayahs) }
  }

  fun setDailyListeningGoalMinutes(minutes: Int) {
    viewModelScope.launch { prefsManager.setDailyListeningGoalMinutes(minutes) }
  }

  fun setPrayerNotifications(enabled: Boolean) {
    viewModelScope.launch { prefsManager.setPrayerNotifications(enabled) }
  }

  fun setBroadcastNotifications(enabled: Boolean) {
    viewModelScope.launch { prefsManager.setBroadcastNotifications(enabled) }
  }

  fun setAudioQualityHigh(high: Boolean) {
    viewModelScope.launch { prefsManager.setAudioQualityHigh(high) }
  }

  fun setAllowAmbienceWithQuran(allow: Boolean) {
    viewModelScope.launch { prefsManager.setAllowAmbienceWithQuran(allow) }
  }

  fun toggleAmbience(enabled: Boolean) {
    audioController.toggleAmbience(enabled)
  }

  fun setAmbienceType(type: AmbienceType) {
    audioController.setAmbienceType(type)
  }

  fun setAmbienceVolume(volume: Float) {
    audioController.setAmbienceVolume(volume)
  }

  fun setQuranVolume(volume: Float) {
    audioController.setVolume(volume)
  }

  fun setSleepTimer(minutes: Int) {
    audioController.setSleepTimer(minutes)
  }

  fun setSelectedScenicId(scenicId: String) {
    viewModelScope.launch { prefsManager.setSelectedScenicId(scenicId) }
  }

  fun setScenicVideoEnabled(enabled: Boolean) {
    viewModelScope.launch { prefsManager.setScenicVideoEnabled(enabled) }
  }

  fun setScenicVideoSoundEnabled(enabled: Boolean) {
    viewModelScope.launch { prefsManager.setScenicVideoSoundEnabled(enabled) }
  }

  fun setScenicVideoVolume(volume: Float) {
    viewModelScope.launch { prefsManager.setScenicVideoVolume(volume) }
  }

  fun setEpisodeNotifications(enabled: Boolean) {
    viewModelScope.launch { prefsManager.setEpisodeNotifications(enabled) }
  }

  fun setShowTafsir(enabled: Boolean) {
    viewModelScope.launch { prefsManager.setShowTafsir(enabled) }
  }

  fun setVerseSyncEnabled(enabled: Boolean) {
    viewModelScope.launch { prefsManager.setVerseSyncEnabled(enabled) }
  }

  fun toggleFavoriteQari(qariId: String) {
    viewModelScope.launch {
      val current = preferences.value.favoriteQariIds.toMutableSet()
      if (!current.add(qariId)) current.remove(qariId)
      prefsManager.setFavoriteQariIds(current)
    }
  }

  fun toggleFavoriteAmbience(ambienceId: String) {
    viewModelScope.launch {
      val current = preferences.value.favoriteAmbienceIds.toMutableSet()
      if (!current.add(ambienceId)) current.remove(ambienceId)
      prefsManager.setFavoriteAmbienceIds(current)
    }
  }

  fun toggleFavoriteSurah(surahNumber: Int) {
    viewModelScope.launch { prefsManager.toggleFavoriteSurah(surahNumber) }
  }

  fun completeOnboarding() {
    viewModelScope.launch { prefsManager.setOnboardingCompleted(true) }
  }

  fun reopenOnboarding() {
    viewModelScope.launch { prefsManager.setOnboardingCompleted(false) }
  }

  fun playPlaylist(playlist: QuranPlaylist) {
    val firstSurah = playlist.surahNumbers.firstOrNull() ?: 1
    val availableQaris = reciters.value
    val preferredQariId =
      availableQaris.firstOrNull { it.id == playlist.defaultQariId }?.id
        ?: availableQaris.firstOrNull()?.id
        ?: playlist.defaultQariId
    audioController.setAmbienceType(playlist.recommendedAmbience)
    if (!preferences.value.ambienceEnabled && preferences.value.allowAmbienceWithQuran) {
      audioController.toggleAmbience(true)
    }
    if (playlist.isSleepPreset) {
      audioController.setSleepTimer(20)
    }
    audioController.playSurah(preferredQariId, firstSurah)
  }

  fun incrementTasbih() {
    viewModelScope.launch { prefsManager.incrementTasbih() }
  }

  fun toggleRamadanJuz(juzNumber: Int) {
    viewModelScope.launch { prefsManager.toggleRamadanJuz(juzNumber) }
  }

  fun playSurah(qariId: String, surahNumber: Int, startPositionMs: Long = 0L) {
    _activeMiniPlayerMode.value = "QURAN"
    audioController.playSurah(qariId, surahNumber, startPositionMs)
  }

  fun switchReciterInPlayer(qariId: String) {
    audioController.switchReciter(qariId)
  }

  fun resumeLastAudioSession() {
    val insights = listeningInsights.value
    val qariId =
      insights.lastAudioQariId.ifBlank {
        reciters.value.firstOrNull { it.id == preferences.value.defaultQariId }?.id
          ?: reciters.value.firstOrNull()?.id
          ?: preferences.value.defaultQariId
      }
    val surahNumber =
      if (insights.lastAudioSurahNumber in 1..114) insights.lastAudioSurahNumber
      else preferences.value.lastReadSurah.coerceIn(1, 114)
    val startPos = if (insights.lastAudioSurahNumber in 1..114) insights.lastAudioPositionMs else 0L
    _activeMiniPlayerMode.value = "QURAN"
    audioController.playSurah(qariId, surahNumber, startPos)
  }

  fun pauseQuranForStoryPlayback() {
    audioController.pauseQuranIfPlaying()
  }

  fun playUploadedTrack(track: QuranAudioTrack) {
    _activeMiniPlayerMode.value = "QURAN"
    audioController.playUploadedTrack(track)
  }

  fun playBackgroundTrack(track: BackgroundAudioTrack) {
    audioController.playCloudBackgroundTrack(track)
  }

  fun stopBackgroundAudio() {
    audioController.stopAllBackgroundAudio()
  }

  fun downloadSurahAudio(qari: Qari, surahNumber: Int) {
    val key = "${qari.id}_$surahNumber"
    if (_downloadProgress.value.containsKey(key)) return
    viewModelScope.launch {
      _downloadProgress.update { it + (key to 0.01f) }
      repository.downloadSurahAudio(qari, surahNumber) { progress ->
        _downloadProgress.update { it + (key to progress) }
      }
      _downloadProgress.update { it - key }
      refreshStorageStats()
    }
  }

  fun deleteDownloadedAudio(qariId: String, surahNumber: Int) {
    viewModelScope.launch {
      repository.deleteDownloadedAudio(qariId, surahNumber)
      refreshStorageStats()
    }
  }

  fun removeBookmark(surahNumber: Int, ayahNumber: Int) {
    viewModelScope.launch { repository.removeBookmark(surahNumber, ayahNumber) }
  }

  fun searchVerses(query: String, preferBengali: Boolean) {
    if (query.trim().length < 2) {
      _verseSearchResults.value = emptyList()
      return
    }
    viewModelScope.launch {
      _isSearchingVerses.value = true
      _verseSearchResults.value = repository.searchVerses(query, preferBengali)
      _isSearchingVerses.value = false
    }
  }
}
