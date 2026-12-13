package com.example.data.firebase

import android.content.Context
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import com.example.data.local.IslamicData
import com.example.data.local.PreferencesManager
import com.example.data.local.QuranCatalog
import com.example.model.AdminEntryDoc
import com.example.model.BackgroundAudioTrack
import com.example.model.BackgroundImageAsset
import com.example.model.BackgroundVideoAsset
import com.example.model.BroadcastStoryDoc
import com.example.model.GlobalAppSettings
import com.example.model.ListeningStatsDoc
import com.example.model.LocalListeningSnapshot
import com.example.model.PublicInfoItem
import com.example.model.Qari
import com.example.model.QuranAudioTrack
import com.example.model.ReciterCloudDoc
import com.example.model.RevelationType
import com.example.model.StoryEpisodeDoc
import com.example.model.StoryEpisodeProgress
import com.example.model.StorySeriesDoc
import com.example.model.SurahCloudDoc
import com.example.model.SurahInfo
import com.example.model.UserProfileDoc
import com.example.utils.AudioUrlValidator
import com.example.utils.UrlValidationResult
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.StorageMetadata
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

class CloudContentRepository(
  private val context: Context,
  private val preferencesManager: PreferencesManager = PreferencesManager(context),
) {

  companion object {
    private const val TAG = "CloudContentRepo"
    private const val RECITERS_CACHE_FILE = "cached_reciters_v2.json"
    private const val STORIES_CACHE_FILE = "cached_stories_v1.json"
    private const val BG_VIDEOS_CACHE_FILE = "cached_bg_videos_v1.json"
    private const val PUBLIC_INFO_CACHE_FILE = "cached_public_info_v1.json"
    private const val STORY_SERIES_CACHE_FILE = "cached_story_series_v1.json"
    private const val STORY_EPISODES_CACHE_FILE = "cached_story_episodes_v1.json"
  }

  private val db = FirebaseClient.firestore(context)
  private val auth = FirebaseClient.auth()
  private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val activeListeners = mutableListOf<ListenerRegistration>()

  private val _surahs = MutableStateFlow(QuranCatalog.allSurahs)
  val surahs: StateFlow<List<SurahInfo>> = _surahs.asStateFlow()

  private val _reciters =
    MutableStateFlow(
      IslamicData.qaris.sortedWith(compareBy<Qari> { it.sortOrder }.thenBy { it.nameEn.lowercase() })
    )
  val reciters: StateFlow<List<Qari>> = _reciters.asStateFlow()

  private val _quranAudioTracks = MutableStateFlow<List<QuranAudioTrack>>(emptyList())
  val quranAudioTracks: StateFlow<List<QuranAudioTrack>> = _quranAudioTracks.asStateFlow()

  private val _backgroundAudioTracks = MutableStateFlow<List<BackgroundAudioTrack>>(emptyList())
  val backgroundAudioTracks: StateFlow<List<BackgroundAudioTrack>> =
    _backgroundAudioTracks.asStateFlow()

  private val _backgroundImages = MutableStateFlow<List<BackgroundImageAsset>>(emptyList())
  val backgroundImages: StateFlow<List<BackgroundImageAsset>> = _backgroundImages.asStateFlow()

  private val _backgroundVideos = MutableStateFlow<List<BackgroundVideoAsset>>(emptyList())
  val backgroundVideos: StateFlow<List<BackgroundVideoAsset>> = _backgroundVideos.asStateFlow()

  private val _publicInfoItems = MutableStateFlow<List<PublicInfoItem>>(emptyList())
  val publicInfoItems: StateFlow<List<PublicInfoItem>> = _publicInfoItems.asStateFlow()

  private val _broadcastStories = MutableStateFlow<List<BroadcastStoryDoc>>(emptyList())
  val broadcastStories: StateFlow<List<BroadcastStoryDoc>> = _broadcastStories.asStateFlow()

  private val _storySeries = MutableStateFlow<List<StorySeriesDoc>>(emptyList())
  val storySeries: StateFlow<List<StorySeriesDoc>> = _storySeries.asStateFlow()

  private val _storyEpisodes = MutableStateFlow<List<StoryEpisodeDoc>>(emptyList())
  val storyEpisodes: StateFlow<List<StoryEpisodeDoc>> = _storyEpisodes.asStateFlow()

  private val _appSettings = MutableStateFlow(GlobalAppSettings())
  val appSettings: StateFlow<GlobalAppSettings> = _appSettings.asStateFlow()

  private val _registeredUsers = MutableStateFlow<List<UserProfileDoc>>(emptyList())
  val registeredUsers: StateFlow<List<UserProfileDoc>> = _registeredUsers.asStateFlow()

  private val _adminEntries = MutableStateFlow<List<AdminEntryDoc>>(emptyList())
  val adminEntries: StateFlow<List<AdminEntryDoc>> = _adminEntries.asStateFlow()

  private val _cloudError = MutableStateFlow<String?>(null)
  val cloudError: StateFlow<String?> = _cloudError.asStateFlow()

  init {
    repoScope.launch {
      hydrateOfflineCaches()
    }
  }

  private suspend fun hydrateOfflineCaches() {
    val deletedIds = runCatching { preferencesManager.getLocallyDeletedReciterIds() }.getOrDefault(emptySet())
    val cachedReciters = readRecitersCache()
    val resolvedReciters =
      if (cachedReciters.isNotEmpty()) {
        cachedReciters.filterNot { it.id in deletedIds }
      } else {
        IslamicData.qaris.filterNot { it.id in deletedIds }
      }
    _reciters.value =
      resolvedReciters.sortedWith(compareBy<Qari> { it.sortOrder }.thenBy { it.nameEn.lowercase() })

    val cachedStories = readStoriesCache()
    if (cachedStories.isNotEmpty()) {
      _broadcastStories.value = cachedStories
    }
    val cachedVideos = readBackgroundVideosCache()
    if (cachedVideos.isNotEmpty()) {
      _backgroundVideos.value = cachedVideos
    }
    val cachedInfo = readPublicInfoCache()
    if (cachedInfo.isNotEmpty()) {
      _publicInfoItems.value = cachedInfo
    }
    val cachedSeries = readStorySeriesCache()
    if (cachedSeries.isNotEmpty()) {
      _storySeries.value = cachedSeries
    }
    val cachedEpisodes = readStoryEpisodesCache()
    if (cachedEpisodes.isNotEmpty()) {
      _storyEpisodes.value = cachedEpisodes
    }
  }

  fun clearError() {
    _cloudError.value = null
  }

  fun startCatalogListeners(isAdmin: Boolean) {
    stopListeners()
    if (auth.currentUser == null) return

    // 1. Surahs metadata & Surah background images
    activeListeners +=
      db.collection("surahs")
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
          if (err != null) {
            Log.w(TAG, "Surahs listener error: ${err.message}")
            return@addSnapshotListener
          }
          val cloudDocs = snap?.documents?.mapNotNull { it.toObject(SurahCloudDoc::class.java) }.orEmpty()
          val cloudByNum = cloudDocs.associateBy { it.number }
          val merged =
            QuranCatalog.allSurahs.map { base ->
              val ov = cloudByNum[base.number]
              if (ov == null) base
              else {
                base.copy(
                  arabicName = ov.arabicName.ifBlank { base.arabicName },
                  bengaliName = ov.bengaliName.ifBlank { base.bengaliName },
                  englishName = ov.englishName.ifBlank { base.englishName },
                  bengaliMeaning = ov.bengaliMeaning.ifBlank { base.bengaliMeaning },
                  englishMeaning = ov.englishMeaning.ifBlank { base.englishMeaning },
                  ayahCount = if (ov.ayahCount > 0) ov.ayahCount else base.ayahCount,
                  revelationType =
                    if (ov.revelationType == "MADINAH") RevelationType.MADINAH
                    else RevelationType.MAKKAH,
                  juzStart = if (ov.juzStart in 1..30) ov.juzStart else base.juzStart,
                  backgroundImageUrl = ov.backgroundImageUrl,
                )
              }
            }
          _surahs.value = merged
        }

    // 2. Reciters catalog (respecting local & cloud deletions, never locking any reciter in slot 0)
    activeListeners +=
      db.collection("reciters")
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
          if (err != null) {
            Log.w(TAG, "Reciters listener error: ${err.message}")
            return@addSnapshotListener
          }
          val cloudDocs =
            snap?.documents?.mapNotNull { it.toObject(ReciterCloudDoc::class.java) }.orEmpty()
          repoScope.launch {
            val localDeleted = runCatching { preferencesManager.getLocallyDeletedReciterIds() }.getOrDefault(emptySet())
            val cloudMap = cloudDocs.associateBy { it.id.ifBlank { it.docId } }

            val mergedBuiltIns =
              IslamicData.qaris.mapNotNull { base ->
                val ov = cloudMap[base.id]
                when {
                  base.id in localDeleted && (ov == null || ov.isDeleted) -> null
                  ov == null -> base
                  ov.isDeleted -> {
                    preferencesManager.markReciterDeletedLocally(base.id, true)
                    null
                  }
                  else -> ov.toQari()
                }
              }
            val builtInIds = IslamicData.qaris.map { it.id }.toSet()
            val customReciters =
              cloudDocs
                .filter { doc ->
                  val rid = doc.id.ifBlank { doc.docId }
                  rid !in builtInIds && !doc.isDeleted && rid !in localDeleted
                }
                .map { it.toQari() }

            val combined =
              (mergedBuiltIns + customReciters)
                .sortedWith(compareBy<Qari> { it.sortOrder }.thenBy { it.nameEn.lowercase() })
            _reciters.value = combined
            writeRecitersCache(combined)
          }
        }

    // 3. Quran audio files uploaded by Admin (strictly filtered away from background ambience tracks)
    activeListeners +=
      db.collection("quran_audio")
        .orderBy("surahNumber", Query.Direction.ASCENDING)
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
          if (err != null) {
            Log.w(TAG, "Quran audio listener error: ${err.message}")
            return@addSnapshotListener
          }
          _quranAudioTracks.value =
            snap?.documents
              ?.mapNotNull { it.toObject(QuranAudioTrack::class.java) }
              ?.filter { it.audioCategory != BackgroundAudioTrack.AUDIO_CATEGORY_BACKGROUND }
              .orEmpty()
        }

    // 4. Background audio library (strictly separated from Quran recitations)
    activeListeners +=
      db.collection("background_audio")
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
          if (err != null) {
            Log.w(TAG, "Background audio listener error: ${err.message}")
            return@addSnapshotListener
          }
          _backgroundAudioTracks.value =
            snap?.documents
              ?.mapNotNull { it.toObject(BackgroundAudioTrack::class.java) }
              ?.filter { it.audioCategory != QuranAudioTrack.AUDIO_CATEGORY_QURAN }
              .orEmpty()
        }

    // 5. Background images
    activeListeners +=
      db.collection("background_images")
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
          if (err != null) {
            Log.w(TAG, "Background images listener error: ${err.message}")
            return@addSnapshotListener
          }
          val images =
            snap?.documents?.mapNotNull { it.toObject(BackgroundImageAsset::class.java) }.orEmpty()
          _backgroundImages.value = images
        }

    // 5b. Background Videos (Admin-managed muted scenic loops)
    activeListeners +=
      db.collection("background_videos")
        .orderBy("sortOrder", Query.Direction.ASCENDING)
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
          if (err != null) {
            Log.w(TAG, "Background videos listener error: ${err.message}")
            return@addSnapshotListener
          }
          val videos =
            snap?.documents
              ?.mapNotNull { it.toObject(BackgroundVideoAsset::class.java) }
              ?.sortedWith(compareBy<BackgroundVideoAsset> { it.sortOrder }.thenBy { it.title.lowercase() })
              .orEmpty()
          _backgroundVideos.value = videos
          repoScope.launch { writeBackgroundVideosCache(videos) }
        }

    // 5c. Public Profile Information Items (Admin-managed profile links & announcements)
    activeListeners +=
      db.collection("public_info_items")
        .orderBy("sortOrder", Query.Direction.ASCENDING)
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
          if (err != null) {
            Log.w(TAG, "Public info items listener error: ${err.message}")
            return@addSnapshotListener
          }
          val items =
            snap?.documents
              ?.mapNotNull { it.toObject(PublicInfoItem::class.java) }
              ?.sortedWith(compareBy<PublicInfoItem> { it.sortOrder }.thenBy { it.title.lowercase() })
              .orEmpty()
          _publicInfoItems.value = items
          repoScope.launch { writePublicInfoCache(items) }
        }

    // 6. Broadcast Stories (Admin announcements, discussions, articles, video/audio reflections)
    activeListeners +=
      db.collection("broadcast_stories")
        .orderBy("createdAtMs", Query.Direction.DESCENDING)
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
          if (err != null) {
            Log.w(TAG, "Broadcast stories listener error: ${err.message}")
            return@addSnapshotListener
          }
          val stories =
            snap?.documents?.mapNotNull { it.toObject(BroadcastStoryDoc::class.java) }.orEmpty()
          _broadcastStories.value = stories
          repoScope.launch { writeStoriesCache(stories) }
        }

    // 6b. Audio Story & Podcast Series
    activeListeners +=
      db.collection("story_series")
        .orderBy("sortOrder", Query.Direction.ASCENDING)
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
          if (err != null) {
            Log.w(TAG, "Story series listener error: ${err.message}")
            return@addSnapshotListener
          }
          val seriesList =
            snap?.documents
              ?.mapNotNull { it.toObject(StorySeriesDoc::class.java) }
              ?.sortedWith(compareBy<StorySeriesDoc> { it.sortOrder }.thenByDescending { it.createdAtMs })
              .orEmpty()
          _storySeries.value = seriesList
          repoScope.launch { writeStorySeriesCache(seriesList) }
        }

    // 6c. Audio Story & Podcast Episodes
    activeListeners +=
      db.collection("story_episodes")
        .orderBy("episodeNumber", Query.Direction.ASCENDING)
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
          if (err != null) {
            Log.w(TAG, "Story episodes listener error: ${err.message}")
            return@addSnapshotListener
          }
          val episodes =
            snap?.documents
              ?.mapNotNull { it.toObject(StoryEpisodeDoc::class.java) }
              ?.sortedWith(compareBy<StoryEpisodeDoc> { it.episodeNumber }.thenBy { it.createdAtMs })
              .orEmpty()
          _storyEpisodes.value = episodes
          repoScope.launch { writeStoryEpisodesCache(episodes) }
        }

    // 7. Global App Settings
    activeListeners +=
      db.collection("app_settings")
        .document("global")
        .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
          if (err != null) {
            Log.w(TAG, "Settings listener error: ${err.message}")
            return@addSnapshotListener
          }
          snap?.toObject(GlobalAppSettings::class.java)?.let { _appSettings.value = it }
        }

    // 8. Admin-only collections
    if (isAdmin) {
      activeListeners +=
        db.collection("users")
          .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
            if (err != null) {
              Log.w(TAG, "Users list listener error: ${err.message}")
              return@addSnapshotListener
            }
            _registeredUsers.value =
              snap?.documents?.mapNotNull { it.toObject(UserProfileDoc::class.java) }.orEmpty()
          }

      activeListeners +=
        db.collection("admins")
          .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
            if (err != null) {
              Log.w(TAG, "Admins list listener error: ${err.message}")
              return@addSnapshotListener
            }
            _adminEntries.value =
              snap?.documents?.mapNotNull { it.toObject(AdminEntryDoc::class.java) }.orEmpty()
          }
    } else {
      _registeredUsers.value = emptyList()
      _adminEntries.value = emptyList()
    }
  }

  fun stopListeners() {
    activeListeners.forEach { runCatching { it.remove() } }
    activeListeners.clear()
  }

  fun resolveFileExtension(uri: Uri, fallbackExt: String): String {
    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
    if (!fromMime.isNullOrBlank()) return fromMime.lowercase()
    val segment = uri.lastPathSegment.orEmpty()
    val dotExt = segment.substringAfterLast('.', "")
    return if (dotExt.length in 2..5 && dotExt.all { it.isLetterOrDigit() }) dotExt.lowercase()
    else fallbackExt
  }

  suspend fun uploadMediaFile(
    uri: Uri,
    storagePath: String,
    expectedMimePrefix: String? = null,
    onProgress: (Float) -> Unit = {},
  ): Result<String> =
    withContext(Dispatchers.IO) {
      try {
        if (auth.currentUser == null) {
          return@withContext Result.failure(
            Exception("Please sign in with Google before uploading files.")
          )
        }
        val contentResolver = context.contentResolver
        val detectedMime = contentResolver.getType(uri)?.lowercase()?.trim().orEmpty()
        contentResolver.openInputStream(uri)?.use { stream ->
          if (stream.read() == -1) {
            return@withContext Result.failure(Exception("Selected file is empty (0 bytes)."))
          }
        }
          ?: return@withContext Result.failure(
            Exception("Cannot read selected file from device. Please select the file again.")
          )

        val resolvedMime =
          when {
            detectedMime.isNotBlank() -> detectedMime
            expectedMimePrefix == "image/" -> "image/jpeg"
            expectedMimePrefix == "audio/" -> "audio/mpeg"
            expectedMimePrefix == "video/" -> "video/mp4"
            else -> "application/octet-stream"
          }

        val metadata = StorageMetadata.Builder().setContentType(resolvedMime).build()
        val ref = FirebaseClient.storage(context).reference.child(storagePath)
        val task = ref.putFile(uri, metadata)
        task.addOnProgressListener { snap ->
          val total = snap.totalByteCount
          if (total > 0L) {
            onProgress((snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0f, 1f))
          }
        }
        task.awaitResult()
        val downloadUrl = ref.downloadUrl.awaitResult().toString()
        Result.success(downloadUrl)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Upload Media")))
      }
    }

  // --- Admin CRUD: Surah Management ---

  suspend fun saveSurahMetadata(surah: SurahInfo): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        when (val imgCheck = AudioUrlValidator.validateOptionalHttpsUrl(surah.backgroundImageUrl)) {
          is UrlValidationResult.Invalid -> return@withContext Result.failure(Exception(imgCheck.reason))
          is UrlValidationResult.Valid -> {
            val data =
              mapOf(
                "number" to surah.number,
                "arabicName" to surah.arabicName,
                "bengaliName" to surah.bengaliName,
                "englishName" to surah.englishName,
                "bengaliMeaning" to surah.bengaliMeaning,
                "englishMeaning" to surah.englishMeaning,
                "ayahCount" to surah.ayahCount,
                "revelationType" to surah.revelationType.name,
                "juzStart" to surah.juzStart,
                "backgroundImageUrl" to imgCheck.normalizedUrl,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            db.collection("surahs")
              .document(surah.number.toString())
              .set(data, SetOptions.merge())
              .awaitResult()
            Result.success(Unit)
          }
        }
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Save Surah")))
      }
    }

  suspend fun resetSurahOverride(surahNumber: Int): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        db.collection("surahs").document(surahNumber.toString()).delete().awaitResult()
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Reset Surah")))
      }
    }

  // --- Admin CRUD: Reciter Management ---

  suspend fun saveReciter(qari: Qari, isFeatured: Boolean = true, sortOrder: Int = 50): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val photoCheck = AudioUrlValidator.validateOptionalHttpsUrl(qari.imageUrl)
        if (photoCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(photoCheck.reason))
        }
        val streamCheck = AudioUrlValidator.validateOptionalHttpsUrl(qari.streamBaseUrl)
        if (streamCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception("Base stream URL must start with https://."))
        }
        val docId = qari.id.ifBlank { "qari_${UUID.randomUUID().toString().take(8)}" }
        val normalizedQari =
          qari.copy(
            id = docId,
            imageUrl = (photoCheck as UrlValidationResult.Valid).normalizedUrl,
            streamBaseUrl = (streamCheck as UrlValidationResult.Valid).normalizedUrl,
            sortOrder = sortOrder,
          )

        // Optimistically un-delete & update local reciter list + cache immediately
        preferencesManager.markReciterDeletedLocally(docId, false)
        val currentList = _reciters.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == docId }
        if (idx >= 0) currentList[idx] = normalizedQari else currentList.add(normalizedQari)
        val sortedList =
          currentList.sortedWith(compareBy<Qari> { it.sortOrder }.thenBy { it.nameEn.lowercase() })
        _reciters.value = sortedList
        writeRecitersCache(sortedList)

        val surahsCsv =
          if (normalizedQari.availableSurahs.isEmpty()) ""
          else normalizedQari.availableSurahs.sorted().joinToString(",")

        val data =
          mapOf(
            "id" to docId,
            "nameEn" to normalizedQari.nameEn,
            "nameBn" to normalizedQari.nameBn,
            "nameAr" to normalizedQari.nameAr,
            "countryEn" to normalizedQari.countryEn,
            "countryBn" to normalizedQari.countryBn,
            "bioEn" to normalizedQari.bioEn,
            "bioBn" to normalizedQari.bioBn,
            "styleEn" to normalizedQari.styleEn,
            "styleBn" to normalizedQari.styleBn,
            "photoUrl" to normalizedQari.imageUrl,
            "streamBaseUrl" to normalizedQari.streamBaseUrl,
            "availableSurahsCsv" to surahsCsv,
            "fallbackQariId" to normalizedQari.fallbackQariId.ifBlank { "minshawi" },
            "sortOrder" to sortOrder,
            "isFeatured" to isFeatured,
            "isDeleted" to false,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("reciters").document(docId).set(data, SetOptions.merge()).awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Save Reciter")))
      }
    }

  suspend fun deleteReciter(reciterId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        if (reciterId.isBlank()) {
          return@withContext Result.failure(Exception("Invalid reciter ID."))
        }

        // Persist tombstone locally first so deleted reciters (including built-ins like alafasy) never return offline
        preferencesManager.markReciterDeletedLocally(reciterId, true)
        val filtered = _reciters.value.filterNot { it.id == reciterId }
        _reciters.value = filtered
        writeRecitersCache(filtered)

        // Update user's default Qari if it was pointing to the deleted reciter
        val prefs = runCatching { preferencesManager.userPreferences.first() }.getOrNull()
        if (prefs?.defaultQariId == reciterId) {
          val nextDefault = filtered.firstOrNull()?.id ?: "minshawi"
          preferencesManager.setDefaultQari(nextDefault)
        }

        if (auth.currentUser != null) {
          val isBuiltIn = IslamicData.qaris.any { it.id == reciterId }
          val writeTask =
            if (isBuiltIn) {
              val base = IslamicData.qaris.first { it.id == reciterId }
              db.collection("reciters")
                .document(reciterId)
                .set(
                  mapOf(
                    "id" to base.id,
                    "nameEn" to base.nameEn,
                    "nameBn" to base.nameBn,
                    "photoUrl" to base.imageUrl,
                    "streamBaseUrl" to base.streamBaseUrl,
                    "isDeleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                  ),
                  SetOptions.merge(),
                )
            } else {
              db.collection("reciters").document(reciterId).delete()
            }

          try {
            withTimeoutOrNull(4500L) {
              writeTask.awaitResult()
            }
          } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
              return@withContext Result.failure(
                Exception(FirebaseClient.mapExceptionMessage(e, "Delete Reciter"))
              )
            }
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Delete Reciter")))
      }
    }

  // --- Admin CRUD: Broadcast Stories ---

  suspend fun saveBroadcastStory(story: BroadcastStoryDoc): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val type = story.mediaType.uppercase().ifBlank { "TEXT" }
        val mediaUrlTrimmed = story.mediaUrl.trim()
        when (type) {
          "IMAGE" -> {
            if (mediaUrlTrimmed.isBlank()) {
              return@withContext Result.failure(Exception("Image URL or file upload is required."))
            }
            val check = AudioUrlValidator.validateOptionalHttpsUrl(mediaUrlTrimmed)
            if (check is UrlValidationResult.Invalid) {
              return@withContext Result.failure(Exception(check.reason))
            }
          }
          "VIDEO" -> {
            if (mediaUrlTrimmed.isBlank()) {
              return@withContext Result.failure(Exception("Video URL or file upload is required."))
            }
            val check = AudioUrlValidator.validateHttpsVideoUrl(mediaUrlTrimmed)
            if (check is UrlValidationResult.Invalid) {
              return@withContext Result.failure(Exception(check.reason))
            }
          }
          "AUDIO" -> {
            if (mediaUrlTrimmed.isBlank()) {
              return@withContext Result.failure(Exception("Audio URL or MP3/M4A file upload is required."))
            }
            val check = AudioUrlValidator.validateHttpsAudioUrl(mediaUrlTrimmed)
            if (check is UrlValidationResult.Invalid) {
              return@withContext Result.failure(Exception(check.reason))
            }
          }
          else -> {
            if (story.caption.isBlank() && story.title.isBlank()) {
              return@withContext Result.failure(Exception("Story text or title cannot be empty."))
            }
            if (mediaUrlTrimmed.isNotBlank()) {
              val check = AudioUrlValidator.validateOptionalHttpsUrl(mediaUrlTrimmed)
              if (check is UrlValidationResult.Invalid) {
                return@withContext Result.failure(Exception(check.reason))
              }
            }
          }
        }

        val now = System.currentTimeMillis()
        val docId = story.id.ifBlank { "story_${UUID.randomUUID().toString().take(8)}" }
        val existingCreatedAt =
          _broadcastStories.value.firstOrNull { it.resolvedId() == docId }?.createdAtMs ?: 0L
        val createdAt =
          when {
            story.createdAtMs > 0L -> story.createdAtMs
            existingCreatedAt > 0L -> existingCreatedAt
            else -> now
          }
        val normalizedStatus =
          if (story.status.equals(BroadcastStoryDoc.STATUS_ARCHIVED, ignoreCase = true)) {
            BroadcastStoryDoc.STATUS_ARCHIVED
          } else {
            BroadcastStoryDoc.STATUS_PUBLISHED
          }

        val normalizedContentKind =
          story.contentKind.trim().uppercase().ifBlank { BroadcastStoryDoc.KIND_STORY }
        val normalizedStory =
          story.copy(
            docId = docId,
            id = docId,
            contentKind = normalizedContentKind,
            articleBody = story.articleBody.trim(),
            mediaType = type,
            mediaUrl = mediaUrlTrimmed,
            category = story.category.trim().ifBlank { "Reminder" },
            status = normalizedStatus,
            createdAtMs = createdAt,
            expiresAtMs = story.expiresAtMs.coerceAtLeast(0L),
            createdByEmail = story.createdByEmail.ifBlank { auth.currentUser?.email ?: "admin" },
          )

        val nextList =
          (_broadcastStories.value.filterNot { it.resolvedId() == docId } + normalizedStory)
            .sortedByDescending { it.createdAtMs }
        _broadcastStories.value = nextList
        writeStoriesCache(nextList)

        val data =
          mapOf(
            "id" to docId,
            "title" to normalizedStory.title.trim(),
            "caption" to normalizedStory.caption.trim(),
            "contentKind" to normalizedStory.contentKind,
            "articleBody" to normalizedStory.articleBody,
            "mediaType" to normalizedStory.mediaType,
            "mediaUrl" to normalizedStory.mediaUrl,
            "accentHex" to normalizedStory.accentHex.ifBlank { "#1E6F5C" },
            "category" to normalizedStory.category,
            "status" to normalizedStory.status,
            "createdAtMs" to normalizedStory.createdAtMs,
            "expiresAtMs" to normalizedStory.expiresAtMs,
            "isActive" to normalizedStory.isActive,
            "createdByEmail" to normalizedStory.createdByEmail,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("broadcast_stories").document(docId).set(data, SetOptions.merge()).awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Save Story")))
      }
    }

  suspend fun setStoryStatus(storyId: String, status: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val target = _broadcastStories.value.firstOrNull { it.resolvedId() == storyId }
          ?: return@withContext Result.failure(Exception("Story not found."))
        val normalizedStatus =
          if (status.equals(BroadcastStoryDoc.STATUS_ARCHIVED, ignoreCase = true)) {
            BroadcastStoryDoc.STATUS_ARCHIVED
          } else {
            BroadcastStoryDoc.STATUS_PUBLISHED
          }
        val nextList =
          _broadcastStories.value.map {
            if (it.resolvedId() == storyId) it.copy(status = normalizedStatus) else it
          }
        _broadcastStories.value = nextList
        writeStoriesCache(nextList)
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("broadcast_stories")
              .document(target.resolvedId())
              .set(
                mapOf(
                  "status" to normalizedStatus,
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
                SetOptions.merge(),
              )
              .awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Update Story Status")))
      }
    }

  suspend fun deleteBroadcastStory(storyId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val nextList = _broadcastStories.value.filterNot { it.resolvedId() == storyId }
        _broadcastStories.value = nextList
        writeStoriesCache(nextList)
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("broadcast_stories").document(storyId).delete().awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Delete Story")))
      }
    }

  // --- Admin CRUD: Quran Audio Management (Direct HTTPS Audio URL + Metadata in Firestore) ---

  suspend fun saveQuranAudio(track: QuranAudioTrack): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val urlCheck = AudioUrlValidator.validateHttpsAudioUrl(track.audioUrl)
        if (urlCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(urlCheck.reason))
        }
        val validUrl = (urlCheck as UrlValidationResult.Valid).normalizedUrl
        val safeSurahNum = track.surahNumber.coerceIn(1, 114)
        val surahInfo = QuranCatalog.getSurah(safeSurahNum)
        val resolvedSurahName =
          track.surahName.trim().ifBlank { "${surahInfo.englishName} (${surahInfo.bengaliName})" }
        val matchedReciter = _reciters.value.firstOrNull { it.id == track.reciterId }
        val resolvedReciterName =
          track.reciterName.trim().ifBlank { matchedReciter?.nameEn ?: track.reciterId }

        val docId = track.id.ifBlank { "aud_${UUID.randomUUID().toString().take(8)}" }
        val data =
          buildMap<String, Any> {
            put("id", docId)
            put("title", track.title.trim().ifBlank { "Surah #$safeSurahNum - ${surahInfo.englishName}" })
            put("surahNumber", safeSurahNum)
            put("surahName", resolvedSurahName)
            put("reciterId", track.reciterId.ifBlank { "custom" })
            put("reciterName", resolvedReciterName)
            put("audioType", track.audioType.ifBlank { "Complete Surah" })
            put("audioCategory", QuranAudioTrack.AUDIO_CATEGORY_QURAN)
            put("audioUrl", validUrl)
            put("durationSec", track.durationSec)
            put("uploadedBy", auth.currentUser?.email ?: "admin")
            if (track.id.isBlank()) {
              put("createdAt", FieldValue.serverTimestamp())
            }
            put("updatedAt", FieldValue.serverTimestamp())
          }
        db.collection("quran_audio").document(docId).set(data, SetOptions.merge()).awaitResult()
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Save Quran Audio")))
      }
    }

  suspend fun deleteQuranAudio(audioId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        db.collection("quran_audio").document(audioId).delete().awaitResult()
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Delete Quran Audio")))
      }
    }

  // --- Admin CRUD: Background Audio Management (Storage URL or Direct HTTPS URL) ---

  suspend fun saveBackgroundAudio(track: BackgroundAudioTrack): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val urlCheck = AudioUrlValidator.validateHttpsAudioUrl(track.audioUrl)
        if (urlCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(urlCheck.reason))
        }
        val docId = track.id.ifBlank { "bg_aud_${UUID.randomUUID().toString().take(8)}" }
        val data =
          buildMap<String, Any> {
            put("id", docId)
            put("title", track.title.trim())
            put("titleBn", track.titleBn.trim().ifBlank { track.title.trim() })
            put("category", track.category.trim().ifBlank { "Serene Ambience" })
            put("audioCategory", BackgroundAudioTrack.AUDIO_CATEGORY_BACKGROUND)
            put("audioUrl", (urlCheck as UrlValidationResult.Valid).normalizedUrl)
            put("isActive", track.isActive)
            if (track.id.isBlank()) {
              put("createdAt", FieldValue.serverTimestamp())
            }
            put("updatedAt", FieldValue.serverTimestamp())
          }
        db.collection("background_audio").document(docId).set(data, SetOptions.merge()).awaitResult()
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Save Background Audio")))
      }
    }

  suspend fun deleteBackgroundAudio(trackId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        db.collection("background_audio").document(trackId).delete().awaitResult()
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Delete Background Audio")))
      }
    }

  // --- Admin CRUD: Background Image Management (Storage URL or Direct HTTPS URL) ---

  suspend fun saveBackgroundImage(asset: BackgroundImageAsset): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        if (asset.imageUrl.isBlank()) {
          return@withContext Result.failure(Exception("Image URL cannot be empty."))
        }
        val imgCheck = AudioUrlValidator.validateOptionalHttpsUrl(asset.imageUrl)
        if (imgCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(imgCheck.reason))
        }
        val validImg = (imgCheck as UrlValidationResult.Valid).normalizedUrl
        val docId = asset.id.ifBlank { "bg_img_${UUID.randomUUID().toString().take(8)}" }
        val data =
          buildMap<String, Any> {
            put("id", docId)
            put("title", asset.title.trim())
            put("imageUrl", validImg)
            put("assignedSurahNumber", asset.assignedSurahNumber.coerceIn(0, 114))
            if (asset.id.isBlank()) {
              put("createdAt", FieldValue.serverTimestamp())
            }
            put("updatedAt", FieldValue.serverTimestamp())
          }
        db.collection("background_images").document(docId).set(data, SetOptions.merge()).awaitResult()
        if (asset.assignedSurahNumber in 1..114) {
          val baseSurah = QuranCatalog.getSurah(asset.assignedSurahNumber)
          saveSurahMetadata(baseSurah.copy(backgroundImageUrl = validImg))
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Save Background Image")))
      }
    }

  suspend fun deleteBackgroundImage(imageId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        db.collection("background_images").document(imageId).delete().awaitResult()
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Delete Background Image")))
      }
    }

  // --- Admin CRUD: User & Role Management ---

  suspend fun updateUserAccess(user: UserProfileDoc, newRole: String, newStatus: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        db.collection("users")
          .document(user.uid)
          .update(mapOf("role" to newRole, "status" to newStatus))
          .awaitResult()

        if (newRole == "admin") {
          db.collection("admins")
            .document(user.uid)
            .set(
              mapOf(
                "uid" to user.uid,
                "email" to user.email,
                "displayName" to user.displayName,
                "grantedBy" to (auth.currentUser?.email ?: "admin"),
                "createdAt" to FieldValue.serverTimestamp(),
              ),
              SetOptions.merge(),
            )
            .awaitResult()
        } else if (!user.email.equals(FirebaseClient.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
          db.collection("admins").document(user.uid).delete().awaitResult()
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Update User Access")))
      }
    }

  // --- Admin CRUD: Background Video Management ---

  suspend fun saveBackgroundVideo(asset: BackgroundVideoAsset): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val videoCheck = AudioUrlValidator.validateHttpsVideoUrl(asset.videoUrl)
        if (videoCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(videoCheck.reason))
        }
        val thumbCheck = AudioUrlValidator.validateOptionalHttpsUrl(asset.thumbnailUrl)
        if (thumbCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(thumbCheck.reason))
        }
        val validVideoUrl = (videoCheck as UrlValidationResult.Valid).normalizedUrl
        val validThumbUrl = (thumbCheck as UrlValidationResult.Valid).normalizedUrl
        val docId = asset.resolvedId().ifBlank { "bg_vid_${UUID.randomUUID().toString().take(8)}" }
        val normalized =
          asset.copy(
            docId = docId,
            id = docId,
            title = asset.title.trim(),
            titleBn = asset.titleBn.trim().ifBlank { asset.title.trim() },
            description = asset.description.trim(),
            category = asset.category.trim().ifBlank { "Nature" },
            videoUrl = validVideoUrl,
            thumbnailUrl = validThumbUrl,
            suggestedAmbienceId = asset.suggestedAmbienceId.ifBlank { "nature" },
            defaultVolume = asset.defaultVolume.coerceIn(0f, 1f),
          )

        val nextList =
          (_backgroundVideos.value.filterNot { it.resolvedId() == docId } + normalized)
            .sortedWith(compareBy<BackgroundVideoAsset> { it.sortOrder }.thenBy { it.title.lowercase() })
        _backgroundVideos.value = nextList
        writeBackgroundVideosCache(nextList)

        val data =
          buildMap<String, Any> {
            put("id", docId)
            put("title", normalized.title)
            put("titleBn", normalized.titleBn)
            put("description", normalized.description)
            put("category", normalized.category)
            put("videoUrl", normalized.videoUrl)
            put("thumbnailUrl", normalized.thumbnailUrl)
            put("suggestedAmbienceId", normalized.suggestedAmbienceId)
            put("hasAudio", normalized.hasAudio)
            put("defaultMuted", normalized.defaultMuted)
            put("defaultVolume", normalized.defaultVolume.toDouble())
            put("isActive", normalized.isActive)
            put("sortOrder", normalized.sortOrder)
            if (asset.resolvedId().isBlank()) {
              put("createdAt", FieldValue.serverTimestamp())
            }
            put("updatedAt", FieldValue.serverTimestamp())
          }
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("background_videos").document(docId).set(data, SetOptions.merge()).awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Save Background Video")))
      }
    }

  suspend fun deleteBackgroundVideo(videoId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val nextList = _backgroundVideos.value.filterNot { it.resolvedId() == videoId }
        _backgroundVideos.value = nextList
        writeBackgroundVideosCache(nextList)
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("background_videos").document(videoId).delete().awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Delete Background Video")))
      }
    }

  // --- Admin CRUD: Public Profile Information Items ---

  suspend fun savePublicInfoItem(item: PublicInfoItem): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        if (item.title.isBlank()) {
          return@withContext Result.failure(Exception("Title is required for public info item."))
        }
        val urlCheck = AudioUrlValidator.validateOptionalHttpsUrl(item.actionUrl)
        if (urlCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(urlCheck.reason))
        }
        val docId = item.resolvedId().ifBlank { "info_${UUID.randomUUID().toString().take(8)}" }
        val normalized =
          item.copy(
            docId = docId,
            id = docId,
            title = item.title.trim(),
            titleBn = item.titleBn.trim().ifBlank { item.title.trim() },
            description = item.description.trim(),
            itemType = item.itemType.trim().uppercase().ifBlank { "LINK" },
            actionUrl = (urlCheck as UrlValidationResult.Valid).normalizedUrl,
            contactValue = item.contactValue.trim(),
          )

        val nextList =
          (_publicInfoItems.value.filterNot { it.resolvedId() == docId } + normalized)
            .sortedWith(compareBy<PublicInfoItem> { it.sortOrder }.thenBy { it.title.lowercase() })
        _publicInfoItems.value = nextList
        writePublicInfoCache(nextList)

        val data =
          mapOf(
            "id" to docId,
            "title" to normalized.title,
            "titleBn" to normalized.titleBn,
            "description" to normalized.description,
            "itemType" to normalized.itemType,
            "actionUrl" to normalized.actionUrl,
            "contactValue" to normalized.contactValue,
            "sortOrder" to normalized.sortOrder,
            "isActive" to normalized.isActive,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("public_info_items").document(docId).set(data, SetOptions.merge()).awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Save Public Info")))
      }
    }

  suspend fun deletePublicInfoItem(itemId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val nextList = _publicInfoItems.value.filterNot { it.resolvedId() == itemId }
        _publicInfoItems.value = nextList
        writePublicInfoCache(nextList)
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("public_info_items").document(itemId).delete().awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Delete Public Info")))
      }
    }

  suspend fun movePublicInfoItem(itemId: String, moveUp: Boolean): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val current =
          _publicInfoItems.value
            .sortedWith(compareBy<PublicInfoItem> { it.sortOrder }.thenBy { it.title.lowercase() })
            .toMutableList()
        val idx = current.indexOfFirst { it.resolvedId() == itemId }
        if (idx < 0) return@withContext Result.success(Unit)
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in current.indices) return@withContext Result.success(Unit)

        val temp = current[idx]
        current[idx] = current[swapIdx]
        current[swapIdx] = temp

        val reindexed = current.mapIndexed { i, it -> it.copy(sortOrder = (i + 1) * 10) }
        _publicInfoItems.value = reindexed
        writePublicInfoCache(reindexed)

        if (auth.currentUser != null) {
          val a = reindexed[idx]
          val b = reindexed[swapIdx]
          withTimeoutOrNull(4500L) {
            db.collection("public_info_items")
              .document(a.resolvedId())
              .set(mapOf("sortOrder" to a.sortOrder, "updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge())
              .awaitResult()
            db.collection("public_info_items")
              .document(b.resolvedId())
              .set(mapOf("sortOrder" to b.sortOrder, "updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge())
              .awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Reorder Public Info")))
      }
    }

  // --- User Listening Stats Sync ---

  suspend fun syncListeningStatsToCloud(snapshot: LocalListeningSnapshot) {
    val uid = auth.currentUser?.uid ?: return
    withContext(Dispatchers.IO) {
      runCatching {
        val data =
          mapOf(
            "dailySeconds" to snapshot.dailySeconds,
            "longestSessionSeconds" to snapshot.longestSessionSeconds,
            "lastAudioQariId" to snapshot.lastAudioQariId,
            "lastAudioSurahNumber" to snapshot.lastAudioSurahNumber,
            "lastAudioPositionMs" to snapshot.lastAudioPositionMs,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        withTimeoutOrNull(4000L) {
          db.collection("users")
            .document(uid)
            .collection("listening_stats")
            .document("summary")
            .set(data, SetOptions.merge())
            .awaitResult()
        }
      }
    }
  }

  suspend fun pullListeningStatsFromCloud() {
    val uid = auth.currentUser?.uid ?: return
    withContext(Dispatchers.IO) {
      runCatching {
        val doc =
          withTimeoutOrNull(4500L) {
            db.collection("users")
              .document(uid)
              .collection("listening_stats")
              .document("summary")
              .get()
              .awaitResult()
          }
            ?: return@runCatching
        val stats = doc.toObject(ListeningStatsDoc::class.java) ?: return@runCatching
        preferencesManager.mergeCloudListeningStats(
          cloudDailySeconds = stats.dailySeconds,
          cloudLongestSessionSec = stats.longestSessionSeconds,
          cloudLastQariId = stats.lastAudioQariId,
          cloudLastSurah = stats.lastAudioSurahNumber,
          cloudLastPositionMs = stats.lastAudioPositionMs,
        )
      }
    }
  }

  // --- Admin CRUD: Audio Story & Podcast Studio (Zero Fake/Sample Seed Data) ---

  suspend fun saveStorySeries(series: StorySeriesDoc): Result<String> =
    withContext(Dispatchers.IO) {
      try {
        if (series.title.isBlank()) {
          return@withContext Result.failure(Exception("Series title is required."))
        }
        val coverCheck = AudioUrlValidator.validateOptionalHttpsUrl(series.coverImageUrl)
        if (coverCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(coverCheck.reason))
        }
        val validCover = (coverCheck as UrlValidationResult.Valid).normalizedUrl
        val now = System.currentTimeMillis()
        val docId = series.resolvedId().ifBlank { "ser_${UUID.randomUUID().toString().take(8)}" }
        val existingCreated =
          _storySeries.value.firstOrNull { it.resolvedId() == docId }?.createdAtMs ?: 0L
        val normalizedStatus =
          when (series.status.lowercase()) {
            StorySeriesDoc.STATUS_DRAFT -> StorySeriesDoc.STATUS_DRAFT
            StorySeriesDoc.STATUS_ARCHIVED -> StorySeriesDoc.STATUS_ARCHIVED
            else -> StorySeriesDoc.STATUS_PUBLISHED
          }
        val normalized =
          series.copy(
            docId = docId,
            id = docId,
            title = series.title.trim(),
            titleBn = series.titleBn.trim().ifBlank { series.title.trim() },
            description = series.description.trim(),
            category = series.category.trim().ifBlank { "Islamic Story" },
            coverImageUrl = validCover,
            creatorName = series.creatorName.trim().ifBlank { "Noor Studio" },
            language = series.language.trim().ifBlank { "English" },
            status = normalizedStatus,
            createdAtMs = series.createdAtMs.takeIf { it > 0L } ?: existingCreated.takeIf { it > 0L } ?: now,
            updatedAtMs = now,
          )

        val nextList =
          (_storySeries.value.filterNot { it.resolvedId() == docId } + normalized)
            .sortedWith(compareBy<StorySeriesDoc> { it.sortOrder }.thenByDescending { it.createdAtMs })
        _storySeries.value = nextList
        writeStorySeriesCache(nextList)

        val data =
          mapOf(
            "id" to docId,
            "title" to normalized.title,
            "titleBn" to normalized.titleBn,
            "description" to normalized.description,
            "category" to normalized.category,
            "coverImageUrl" to normalized.coverImageUrl,
            "creatorName" to normalized.creatorName,
            "language" to normalized.language,
            "status" to normalized.status,
            "sortOrder" to normalized.sortOrder,
            "isFeatured" to normalized.isFeatured,
            "isActive" to normalized.isActive,
            "createdAtMs" to normalized.createdAtMs,
            "updatedAtMs" to normalized.updatedAtMs,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("story_series").document(docId).set(data, SetOptions.merge()).awaitResult()
          }
        }
        Result.success(docId)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Save Story Series")))
      }
    }

  suspend fun deleteStorySeries(seriesId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val nextSeries = _storySeries.value.filterNot { it.resolvedId() == seriesId }
        val orphanEpisodeIds = _storyEpisodes.value.filter { it.seriesId == seriesId }.map { it.resolvedId() }
        val nextEpisodes = _storyEpisodes.value.filterNot { it.seriesId == seriesId }
        _storySeries.value = nextSeries
        _storyEpisodes.value = nextEpisodes
        writeStorySeriesCache(nextSeries)
        writeStoryEpisodesCache(nextEpisodes)

        if (auth.currentUser != null) {
          withTimeoutOrNull(5000L) {
            db.collection("story_series").document(seriesId).delete().awaitResult()
            orphanEpisodeIds.forEach { epId ->
              db.collection("story_episodes").document(epId).delete().awaitResult()
            }
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Delete Story Series")))
      }
    }

  suspend fun saveStoryEpisode(episode: StoryEpisodeDoc): Result<String> =
    withContext(Dispatchers.IO) {
      try {
        if (episode.seriesId.isBlank()) {
          return@withContext Result.failure(Exception("Parent story series is required."))
        }
        if (episode.title.isBlank()) {
          return@withContext Result.failure(Exception("Episode title is required."))
        }
        val audioCheck = AudioUrlValidator.validateHttpsAudioUrl(episode.audioUrl)
        if (audioCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(audioCheck.reason))
        }
        val coverCheck = AudioUrlValidator.validateOptionalHttpsUrl(episode.coverImageUrl)
        if (coverCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(coverCheck.reason))
        }
        val validAudio = (audioCheck as UrlValidationResult.Valid).normalizedUrl
        val validCover = (coverCheck as UrlValidationResult.Valid).normalizedUrl
        val now = System.currentTimeMillis()
        val docId = episode.resolvedId().ifBlank { "ep_${UUID.randomUUID().toString().take(8)}" }
        val existingCreated =
          _storyEpisodes.value.firstOrNull { it.resolvedId() == docId }?.createdAtMs ?: 0L
        val normalizedStatus =
          when (episode.status.lowercase()) {
            StoryEpisodeDoc.STATUS_DRAFT -> StoryEpisodeDoc.STATUS_DRAFT
            StoryEpisodeDoc.STATUS_SCHEDULED -> StoryEpisodeDoc.STATUS_SCHEDULED
            StoryEpisodeDoc.STATUS_ARCHIVED -> StoryEpisodeDoc.STATUS_ARCHIVED
            else -> StoryEpisodeDoc.STATUS_PUBLISHED
          }
        val normalized =
          episode.copy(
            docId = docId,
            id = docId,
            title = episode.title.trim(),
            description = episode.description.trim(),
            audioUrl = validAudio,
            coverImageUrl = validCover,
            episodeNumber = episode.episodeNumber.coerceAtLeast(1),
            durationSec = episode.durationSec.coerceAtLeast(0),
            publishAtMs = episode.publishAtMs.coerceAtLeast(0L),
            status = normalizedStatus,
            createdAtMs = episode.createdAtMs.takeIf { it > 0L } ?: existingCreated.takeIf { it > 0L } ?: now,
            updatedAtMs = now,
          )

        val nextList =
          (_storyEpisodes.value.filterNot { it.resolvedId() == docId } + normalized)
            .sortedWith(compareBy<StoryEpisodeDoc> { it.episodeNumber }.thenBy { it.createdAtMs })
        _storyEpisodes.value = nextList
        writeStoryEpisodesCache(nextList)

        val data =
          mapOf(
            "id" to docId,
            "seriesId" to normalized.seriesId,
            "title" to normalized.title,
            "description" to normalized.description,
            "audioUrl" to normalized.audioUrl,
            "coverImageUrl" to normalized.coverImageUrl,
            "episodeNumber" to normalized.episodeNumber,
            "durationSec" to normalized.durationSec,
            "publishAtMs" to normalized.publishAtMs,
            "status" to normalized.status,
            "isActive" to normalized.isActive,
            "createdAtMs" to normalized.createdAtMs,
            "updatedAtMs" to normalized.updatedAtMs,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("story_episodes").document(docId).set(data, SetOptions.merge()).awaitResult()
          }
        }
        Result.success(docId)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Save Story Episode")))
      }
    }

  suspend fun setStoryEpisodeStatus(episodeId: String, status: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val target = _storyEpisodes.value.firstOrNull { it.resolvedId() == episodeId }
          ?: return@withContext Result.failure(Exception("Episode not found."))
        val normalizedStatus =
          when (status.lowercase()) {
            StoryEpisodeDoc.STATUS_DRAFT -> StoryEpisodeDoc.STATUS_DRAFT
            StoryEpisodeDoc.STATUS_SCHEDULED -> StoryEpisodeDoc.STATUS_SCHEDULED
            StoryEpisodeDoc.STATUS_ARCHIVED -> StoryEpisodeDoc.STATUS_ARCHIVED
            else -> StoryEpisodeDoc.STATUS_PUBLISHED
          }
        val updated = target.copy(status = normalizedStatus, updatedAtMs = System.currentTimeMillis())
        val nextList = _storyEpisodes.value.map { if (it.resolvedId() == episodeId) updated else it }
        _storyEpisodes.value = nextList
        writeStoryEpisodesCache(nextList)
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("story_episodes")
              .document(episodeId)
              .set(
                mapOf(
                  "status" to normalizedStatus,
                  "updatedAtMs" to updated.updatedAtMs,
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
                SetOptions.merge(),
              )
              .awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Update Episode Status")))
      }
    }

  suspend fun deleteStoryEpisode(episodeId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val nextList = _storyEpisodes.value.filterNot { it.resolvedId() == episodeId }
        _storyEpisodes.value = nextList
        writeStoryEpisodesCache(nextList)
        if (auth.currentUser != null) {
          withTimeoutOrNull(4500L) {
            db.collection("story_episodes").document(episodeId).delete().awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Delete Story Episode")))
      }
    }

  suspend fun reorderStoryEpisode(seriesId: String, episodeId: String, moveUp: Boolean): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val seriesEpisodes =
          _storyEpisodes.value
            .filter { it.seriesId == seriesId }
            .sortedWith(compareBy<StoryEpisodeDoc> { it.episodeNumber }.thenBy { it.createdAtMs })
            .toMutableList()
        val idx = seriesEpisodes.indexOfFirst { it.resolvedId() == episodeId }
        if (idx < 0) return@withContext Result.success(Unit)
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in seriesEpisodes.indices) return@withContext Result.success(Unit)

        val temp = seriesEpisodes[idx]
        seriesEpisodes[idx] = seriesEpisodes[swapIdx]
        seriesEpisodes[swapIdx] = temp

        val renumbered =
          seriesEpisodes.mapIndexed { i, ep ->
            ep.copy(episodeNumber = i + 1, updatedAtMs = System.currentTimeMillis())
          }
        val byId = renumbered.associateBy { it.resolvedId() }
        val nextAll =
          _storyEpisodes.value
            .map { byId[it.resolvedId()] ?: it }
            .sortedWith(compareBy<StoryEpisodeDoc> { it.episodeNumber }.thenBy { it.createdAtMs })
        _storyEpisodes.value = nextAll
        writeStoryEpisodesCache(nextAll)

        if (auth.currentUser != null) {
          val a = renumbered[idx]
          val b = renumbered[swapIdx]
          withTimeoutOrNull(4500L) {
            db.collection("story_episodes")
              .document(a.resolvedId())
              .set(mapOf("episodeNumber" to a.episodeNumber, "updatedAtMs" to a.updatedAtMs), SetOptions.merge())
              .awaitResult()
            db.collection("story_episodes")
              .document(b.resolvedId())
              .set(mapOf("episodeNumber" to b.episodeNumber, "updatedAtMs" to b.updatedAtMs), SetOptions.merge())
              .awaitResult()
          }
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Reorder Episodes")))
      }
    }

  suspend fun syncStoryProgressToCloud(progress: StoryEpisodeProgress) {
    val uid = auth.currentUser?.uid ?: return
    if (progress.episodeId.isBlank()) return
    withContext(Dispatchers.IO) {
      runCatching {
        val data =
          mapOf(
            "episodeId" to progress.episodeId,
            "seriesId" to progress.seriesId,
            "positionMs" to progress.positionMs,
            "durationMs" to progress.durationMs,
            "completed" to progress.completed,
            "updatedAtMs" to progress.updatedAtMs,
          )
        withTimeoutOrNull(4000L) {
          db.collection("users")
            .document(uid)
            .collection("story_progress")
            .document(progress.episodeId)
            .set(data, SetOptions.merge())
            .awaitResult()
        }
      }
    }
  }

  suspend fun pullStoryProgressFromCloud() {
    val uid = auth.currentUser?.uid ?: return
    withContext(Dispatchers.IO) {
      runCatching {
        val snap =
          withTimeoutOrNull(4500L) {
            db.collection("users")
              .document(uid)
              .collection("story_progress")
              .get()
              .awaitResult()
          }
            ?: return@runCatching
        val list = snap.documents.mapNotNull { it.toObject(StoryEpisodeProgress::class.java) }
        preferencesManager.mergeCloudStoryProgress(list)
      }
    }
  }

  suspend fun downloadStoryEpisodeAudio(episode: StoryEpisodeDoc): Result<String> =
    withContext(Dispatchers.IO) {
      try {
        val urlCheck = AudioUrlValidator.validateHttpsAudioUrl(episode.audioUrl)
        if (urlCheck is UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(urlCheck.reason))
        }
        val cleanUrl = (urlCheck as UrlValidationResult.Valid).normalizedUrl
        val dir = File(context.filesDir, "story_episodes").apply { mkdirs() }
        val ext = if (cleanUrl.contains(".m4a", ignoreCase = true)) "m4a" else "mp3"
        val destFile = File(dir, "${episode.resolvedId()}.$ext")
        val tmpFile = File(dir, "${episode.resolvedId()}.$ext.tmp")

        val conn =
          (java.net.URL(cleanUrl).openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
          }
        if (conn.responseCode !in 200..299) {
          return@withContext Result.failure(Exception("Download failed (HTTP ${conn.responseCode})."))
        }
        conn.inputStream.use { input ->
          tmpFile.outputStream().use { output -> input.copyTo(output) }
        }
        if (!tmpFile.exists() || tmpFile.length() == 0L) {
          tmpFile.delete()
          return@withContext Result.failure(Exception("Downloaded file is empty."))
        }
        if (destFile.exists()) destFile.delete()
        if (!tmpFile.renameTo(destFile)) {
          tmpFile.copyTo(destFile, overwrite = true)
          tmpFile.delete()
        }
        preferencesManager.setDownloadedEpisodePath(episode.resolvedId(), destFile.absolutePath)
        Result.success(destFile.absolutePath)
      } catch (e: Exception) {
        Result.failure(Exception(e.localizedMessage ?: "Failed to download episode."))
      }
    }

  suspend fun deleteDownloadedStoryEpisode(episodeId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val map = preferencesManager.downloadedEpisodePaths.first()
        map[episodeId]?.let { path ->
          runCatching { File(path).delete() }
        }
        preferencesManager.setDownloadedEpisodePath(episodeId, "")
      }
    }

  // --- Admin CRUD: Global App Settings ---

  suspend fun saveAppSettings(settings: GlobalAppSettings): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val data =
          mapOf(
            "appTitle" to settings.appTitle,
            "appTitleBn" to settings.appTitleBn,
            "welcomeBannerTitle" to settings.welcomeBannerTitle,
            "welcomeBannerSubtitle" to settings.welcomeBannerSubtitle,
            "announcementText" to settings.announcementText,
            "defaultReciterId" to settings.defaultReciterId,
            "featuredSurahNumber" to settings.featuredSurahNumber,
            "enableBackgroundAudio" to settings.enableBackgroundAudio,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        db.collection("app_settings").document("global").set(data, SetOptions.merge()).awaitResult()
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(Exception(FirebaseClient.mapExceptionMessage(e, "Save App Settings")))
      }
    }

  // --- Local JSON Offline Caches ---

  private fun writeRecitersCache(list: List<Qari>) {
    runCatching {
      val arr = JSONArray()
      list.forEach { q ->
        arr.put(
          JSONObject().apply {
            put("id", q.id)
            put("nameEn", q.nameEn)
            put("nameBn", q.nameBn)
            put("nameAr", q.nameAr)
            put("countryEn", q.countryEn)
            put("countryBn", q.countryBn)
            put("bioEn", q.bioEn)
            put("bioBn", q.bioBn)
            put("styleEn", q.styleEn)
            put("styleBn", q.styleBn)
            put("imageUrl", q.imageUrl)
            put("streamBaseUrl", q.streamBaseUrl)
            put("availableSurahsCsv", q.availableSurahs.sorted().joinToString(","))
            put("fallbackQariId", q.fallbackQariId)
            put("sortOrder", q.sortOrder)
          }
        )
      }
      File(context.filesDir, RECITERS_CACHE_FILE).writeText(arr.toString())
    }
  }

  private fun readRecitersCache(): List<Qari> =
    runCatching {
      val file = File(context.filesDir, RECITERS_CACHE_FILE)
      if (!file.exists()) return emptyList()
      val arr = JSONArray(file.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val id = obj.optString("id")
          val defaultOrder = IslamicData.qaris.firstOrNull { it.id == id }?.sortOrder ?: 50
          val surahSet =
            obj.optString("availableSurahsCsv", "")
              .split(",")
              .mapNotNull { it.trim().toIntOrNull() }
              .filter { it in 1..114 }
              .toSet()
          add(
            Qari(
              id = id,
              nameEn = obj.optString("nameEn"),
              nameBn = obj.optString("nameBn"),
              nameAr = obj.optString("nameAr"),
              countryEn = obj.optString("countryEn"),
              countryBn = obj.optString("countryBn"),
              bioEn = obj.optString("bioEn"),
              bioBn = obj.optString("bioBn"),
              styleEn = obj.optString("styleEn"),
              styleBn = obj.optString("styleBn"),
              imageUrl = obj.optString("imageUrl"),
              streamBaseUrl = obj.optString("streamBaseUrl"),
              availableSurahs = surahSet,
              fallbackQariId = obj.optString("fallbackQariId", "minshawi").ifBlank { "minshawi" },
              sortOrder = obj.optInt("sortOrder", defaultOrder),
            )
          )
        }
      }
    }.getOrDefault(emptyList())

  private fun writeStoriesCache(list: List<BroadcastStoryDoc>) {
    runCatching {
      val arr = JSONArray()
      list.forEach { s ->
        arr.put(
          JSONObject().apply {
            put("id", s.resolvedId())
            put("title", s.title)
            put("caption", s.caption)
            put("contentKind", s.contentKind)
            put("articleBody", s.articleBody)
            put("mediaType", s.mediaType)
            put("mediaUrl", s.mediaUrl)
            put("accentHex", s.accentHex)
            put("category", s.category)
            put("status", s.status)
            put("createdAtMs", s.createdAtMs)
            put("expiresAtMs", s.expiresAtMs)
            put("isActive", s.isActive)
            put("createdByEmail", s.createdByEmail)
          }
        )
      }
      File(context.filesDir, STORIES_CACHE_FILE).writeText(arr.toString())
    }
  }

  private fun readStoriesCache(): List<BroadcastStoryDoc> =
    runCatching {
      val file = File(context.filesDir, STORIES_CACHE_FILE)
      if (!file.exists()) return emptyList()
      val arr = JSONArray(file.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val id = o.optString("id")
          add(
            BroadcastStoryDoc(
              docId = id,
              id = id,
              title = o.optString("title"),
              caption = o.optString("caption"),
              contentKind = o.optString("contentKind", BroadcastStoryDoc.KIND_STORY),
              articleBody = o.optString("articleBody"),
              mediaType = o.optString("mediaType", "TEXT"),
              mediaUrl = o.optString("mediaUrl"),
              accentHex = o.optString("accentHex", "#1E6F5C"),
              category = o.optString("category", "Reminder"),
              status = o.optString("status", BroadcastStoryDoc.STATUS_PUBLISHED),
              createdAtMs = o.optLong("createdAtMs"),
              expiresAtMs = o.optLong("expiresAtMs"),
              isActive = o.optBoolean("isActive", true),
              createdByEmail = o.optString("createdByEmail"),
            )
          )
        }
      }
    }.getOrDefault(emptyList())

  private fun writeBackgroundVideosCache(list: List<BackgroundVideoAsset>) {
    runCatching {
      val arr = JSONArray()
      list.forEach { v ->
        arr.put(
          JSONObject().apply {
            put("id", v.resolvedId())
            put("title", v.title)
            put("titleBn", v.titleBn)
            put("description", v.description)
            put("category", v.category)
            put("videoUrl", v.videoUrl)
            put("thumbnailUrl", v.thumbnailUrl)
            put("suggestedAmbienceId", v.suggestedAmbienceId)
            put("hasAudio", v.hasAudio)
            put("defaultMuted", v.defaultMuted)
            put("defaultVolume", v.defaultVolume.toDouble())
            put("isActive", v.isActive)
            put("sortOrder", v.sortOrder)
          }
        )
      }
      File(context.filesDir, BG_VIDEOS_CACHE_FILE).writeText(arr.toString())
    }
  }

  private fun readBackgroundVideosCache(): List<BackgroundVideoAsset> =
    runCatching {
      val file = File(context.filesDir, BG_VIDEOS_CACHE_FILE)
      if (!file.exists()) return emptyList()
      val arr = JSONArray(file.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val id = o.optString("id")
          add(
            BackgroundVideoAsset(
              docId = id,
              id = id,
              title = o.optString("title"),
              titleBn = o.optString("titleBn"),
              description = o.optString("description"),
              category = o.optString("category", "Nature"),
              videoUrl = o.optString("videoUrl"),
              thumbnailUrl = o.optString("thumbnailUrl"),
              suggestedAmbienceId = o.optString("suggestedAmbienceId", "nature"),
              hasAudio = o.optBoolean("hasAudio", false),
              defaultMuted = o.optBoolean("defaultMuted", true),
              defaultVolume = o.optDouble("defaultVolume", 0.6).toFloat().coerceIn(0f, 1f),
              isActive = o.optBoolean("isActive", true),
              sortOrder = o.optInt("sortOrder", 50),
            )
          )
        }
      }
    }.getOrDefault(emptyList())

  private fun writeStorySeriesCache(list: List<StorySeriesDoc>) {
    runCatching {
      val arr = JSONArray()
      list.forEach { s ->
        arr.put(
          JSONObject().apply {
            put("id", s.resolvedId())
            put("title", s.title)
            put("titleBn", s.titleBn)
            put("description", s.description)
            put("category", s.category)
            put("coverImageUrl", s.coverImageUrl)
            put("creatorName", s.creatorName)
            put("language", s.language)
            put("status", s.status)
            put("sortOrder", s.sortOrder)
            put("isFeatured", s.isFeatured)
            put("isActive", s.isActive)
            put("createdAtMs", s.createdAtMs)
            put("updatedAtMs", s.updatedAtMs)
          }
        )
      }
      File(context.filesDir, STORY_SERIES_CACHE_FILE).writeText(arr.toString())
    }
  }

  private fun readStorySeriesCache(): List<StorySeriesDoc> =
    runCatching {
      val file = File(context.filesDir, STORY_SERIES_CACHE_FILE)
      if (!file.exists()) return emptyList()
      val arr = JSONArray(file.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val id = o.optString("id")
          add(
            StorySeriesDoc(
              docId = id,
              id = id,
              title = o.optString("title"),
              titleBn = o.optString("titleBn"),
              description = o.optString("description"),
              category = o.optString("category", "Islamic Story"),
              coverImageUrl = o.optString("coverImageUrl"),
              creatorName = o.optString("creatorName"),
              language = o.optString("language", "English"),
              status = o.optString("status", StorySeriesDoc.STATUS_PUBLISHED),
              sortOrder = o.optInt("sortOrder", 50),
              isFeatured = o.optBoolean("isFeatured", false),
              isActive = o.optBoolean("isActive", true),
              createdAtMs = o.optLong("createdAtMs"),
              updatedAtMs = o.optLong("updatedAtMs"),
            )
          )
        }
      }
    }.getOrDefault(emptyList())

  private fun writeStoryEpisodesCache(list: List<StoryEpisodeDoc>) {
    runCatching {
      val arr = JSONArray()
      list.forEach { e ->
        arr.put(
          JSONObject().apply {
            put("id", e.resolvedId())
            put("seriesId", e.seriesId)
            put("title", e.title)
            put("description", e.description)
            put("audioUrl", e.audioUrl)
            put("coverImageUrl", e.coverImageUrl)
            put("episodeNumber", e.episodeNumber)
            put("durationSec", e.durationSec)
            put("publishAtMs", e.publishAtMs)
            put("status", e.status)
            put("isActive", e.isActive)
            put("createdAtMs", e.createdAtMs)
            put("updatedAtMs", e.updatedAtMs)
          }
        )
      }
      File(context.filesDir, STORY_EPISODES_CACHE_FILE).writeText(arr.toString())
    }
  }

  private fun readStoryEpisodesCache(): List<StoryEpisodeDoc> =
    runCatching {
      val file = File(context.filesDir, STORY_EPISODES_CACHE_FILE)
      if (!file.exists()) return emptyList()
      val arr = JSONArray(file.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val id = o.optString("id")
          add(
            StoryEpisodeDoc(
              docId = id,
              id = id,
              seriesId = o.optString("seriesId"),
              title = o.optString("title"),
              description = o.optString("description"),
              audioUrl = o.optString("audioUrl"),
              coverImageUrl = o.optString("coverImageUrl"),
              episodeNumber = o.optInt("episodeNumber", 1),
              durationSec = o.optInt("durationSec", 0),
              publishAtMs = o.optLong("publishAtMs", 0L),
              status = o.optString("status", StoryEpisodeDoc.STATUS_PUBLISHED),
              isActive = o.optBoolean("isActive", true),
              createdAtMs = o.optLong("createdAtMs"),
              updatedAtMs = o.optLong("updatedAtMs"),
            )
          )
        }
      }
    }.getOrDefault(emptyList())

  private fun writePublicInfoCache(list: List<PublicInfoItem>) {
    runCatching {
      val arr = JSONArray()
      list.forEach { item ->
        arr.put(
          JSONObject().apply {
            put("id", item.resolvedId())
            put("title", item.title)
            put("titleBn", item.titleBn)
            put("description", item.description)
            put("itemType", item.itemType)
            put("actionUrl", item.actionUrl)
            put("contactValue", item.contactValue)
            put("sortOrder", item.sortOrder)
            put("isActive", item.isActive)
          }
        )
      }
      File(context.filesDir, PUBLIC_INFO_CACHE_FILE).writeText(arr.toString())
    }
  }

  private fun readPublicInfoCache(): List<PublicInfoItem> =
    runCatching {
      val file = File(context.filesDir, PUBLIC_INFO_CACHE_FILE)
      if (!file.exists()) return emptyList()
      val arr = JSONArray(file.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val id = o.optString("id")
          add(
            PublicInfoItem(
              docId = id,
              id = id,
              title = o.optString("title"),
              titleBn = o.optString("titleBn"),
              description = o.optString("description"),
              itemType = o.optString("itemType", "LINK"),
              actionUrl = o.optString("actionUrl"),
              contactValue = o.optString("contactValue"),
              sortOrder = o.optInt("sortOrder", 10),
              isActive = o.optBoolean("isActive", true),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
}
