package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.model.AmbienceType
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.LocalListeningSnapshot
import com.example.model.ScenicBackground
import com.example.model.StoryEpisodeProgress
import com.example.model.UserPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val dataStoreCache = ConcurrentHashMap<String, DataStore<Preferences>>()

private val Context.dataStore: DataStore<Preferences>
  get() {
    val appCtx = applicationContext ?: this
    val targetFile = appCtx.preferencesDataStoreFile("noor_quran_prefs")
    val key = runCatching { targetFile.canonicalPath }.getOrDefault(targetFile.absolutePath)
    return dataStoreCache[key]
      ?: synchronized(dataStoreCache) {
        dataStoreCache.getOrPut(key) {
          PreferenceDataStoreFactory.create(
            produceFile = {
              targetFile.parentFile?.mkdirs()
              targetFile
            }
          )
        }
      }
  }

data class CachedSessionSummary(
  val uid: String,
  val email: String,
  val displayName: String,
  val photoUrl: String,
  val isEmailVerified: Boolean,
  val isAdmin: Boolean,
  val userStatus: String,
)

class PreferencesManager(private val context: Context) {

  private object Keys {
    val LANGUAGE = stringPreferencesKey("language")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ARABIC_FONT_SIZE = floatPreferencesKey("arabic_font_size")
    val TRANSLATION_FONT_SIZE = floatPreferencesKey("translation_font_size")
    val AMBIENCE_ENABLED = booleanPreferencesKey("ambience_enabled")
    val AMBIENCE_TYPE = stringPreferencesKey("ambience_type")
    val AMBIENCE_VOLUME = floatPreferencesKey("ambience_volume")
    val QURAN_VOLUME = floatPreferencesKey("quran_volume")
    val ALLOW_AMBIENCE_WITH_QURAN = booleanPreferencesKey("allow_ambience_with_quran_v2")
    val DEFAULT_QARI_ID = stringPreferencesKey("default_qari_id")
    val PRAYER_NOTIFICATIONS = booleanPreferencesKey("prayer_notifications")
    val BROADCAST_NOTIFICATIONS = booleanPreferencesKey("broadcast_notifications")
    val AUDIO_QUALITY_HIGH = booleanPreferencesKey("audio_quality_high")
    val DAILY_GOAL_AYAHS = intPreferencesKey("daily_goal_ayahs")
    val TODAY_READ_AYAHS = intPreferencesKey("today_read_ayahs")
    val TODAY_READ_DATE = stringPreferencesKey("today_read_date")
    val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
    val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
    val TASBIH_COUNT_TODAY = intPreferencesKey("tasbih_count_today")
    val TASBIH_DATE = stringPreferencesKey("tasbih_date")
    val SELECTED_CITY_ID = stringPreferencesKey("selected_city_id")
    val CUSTOM_LAT = doublePreferencesKey("custom_lat")
    val CUSTOM_LON = doublePreferencesKey("custom_lon")
    val RAMADAN_JUZ_SET = stringPreferencesKey("ramadan_juz_set")
    val SELECTED_SCENIC_ID = stringPreferencesKey("selected_scenic_id")
    val SCENIC_VIDEO_ENABLED = booleanPreferencesKey("scenic_video_enabled")
    val SHOW_TAFSIR = booleanPreferencesKey("show_tafsir")
    val VERSE_SYNC_ENABLED = booleanPreferencesKey("verse_sync_enabled")
    val FAVORITE_QARI_IDS = stringPreferencesKey("favorite_qari_ids")
    val FAVORITE_AMBIENCE_IDS = stringPreferencesKey("favorite_ambience_ids")
    val FAVORITE_SURAH_NUMBERS = stringPreferencesKey("favorite_surah_numbers")
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val OFFLINE_MODE_ENTERED = booleanPreferencesKey("offline_mode_entered")
    val SLEEP_TIMER_MINUTES = intPreferencesKey("sleep_timer_minutes")
    val SEEN_STORY_IDS = stringPreferencesKey("seen_story_ids")
    val NOTIFIED_STORY_IDS = stringPreferencesKey("notified_story_ids")
    val DELETED_RECITER_IDS = stringPreferencesKey("deleted_reciter_ids")
    val DAILY_LISTENING_GOAL_MINUTES = intPreferencesKey("daily_listening_goal_minutes")
    val DAILY_LISTENING_SECONDS_JSON = stringPreferencesKey("daily_listening_seconds_json")
    val LONGEST_LISTENING_SESSION_SEC = longPreferencesKey("longest_listening_session_sec")
    val LAST_AUDIO_QARI_ID = stringPreferencesKey("last_audio_qari_id")
    val LAST_AUDIO_SURAH = intPreferencesKey("last_audio_surah")
    val LAST_AUDIO_POSITION_MS = longPreferencesKey("last_audio_position_ms")
    val CACHED_UID = stringPreferencesKey("cached_auth_uid")
    val CACHED_EMAIL = stringPreferencesKey("cached_auth_email")
    val CACHED_DISPLAY_NAME = stringPreferencesKey("cached_auth_display_name")
    val CACHED_PHOTO_URL = stringPreferencesKey("cached_auth_photo_url")
    val CACHED_VERIFIED = booleanPreferencesKey("cached_auth_verified")
    val CACHED_IS_ADMIN = booleanPreferencesKey("cached_auth_is_admin")
    val CACHED_STATUS = stringPreferencesKey("cached_auth_status")
    val CUSTOM_DISPLAY_NAME = stringPreferencesKey("custom_display_name")
    val SCENIC_VIDEO_SOUND_ENABLED = booleanPreferencesKey("scenic_video_sound_enabled")
    val SCENIC_VIDEO_VOLUME = floatPreferencesKey("scenic_video_volume")
    val STORY_PLAYBACK_SPEED = floatPreferencesKey("story_playback_speed")
    val EPISODE_NOTIFICATIONS = booleanPreferencesKey("episode_notifications")
    val LAST_STORY_SERIES_ID = stringPreferencesKey("last_story_series_id")
    val LAST_STORY_EPISODE_ID = stringPreferencesKey("last_story_episode_id")
    val LAST_STORY_POSITION_MS = longPreferencesKey("last_story_position_ms")
    val STORY_PROGRESS_JSON = stringPreferencesKey("story_progress_json")
    val DOWNLOADED_EPISODES_JSON = stringPreferencesKey("downloaded_episodes_json")
    val NOTIFIED_SERIES_IDS = stringPreferencesKey("notified_series_ids")
    val NOTIFIED_EPISODE_IDS = stringPreferencesKey("notified_episode_ids")
  }

  private fun todayString(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  val userPreferences: Flow<UserPreferences> =
    context.dataStore.data.map { prefs ->
      val today = todayString()
      val savedDate = prefs[Keys.TODAY_READ_DATE] ?: ""
      val todayAyahs = if (savedDate == today) prefs[Keys.TODAY_READ_AYAHS] ?: 0 else 0
      val tasbihDate = prefs[Keys.TASBIH_DATE] ?: ""
      val tasbihToday = if (tasbihDate == today) prefs[Keys.TASBIH_COUNT_TODAY] ?: 0 else 0
      val juzCsv = prefs[Keys.RAMADAN_JUZ_SET] ?: ""
      val juzSet = juzCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
      val favQaris =
        (prefs[Keys.FAVORITE_QARI_IDS] ?: "")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotBlank() }
          .toSet()
      val favAmbiences =
        (prefs[Keys.FAVORITE_AMBIENCE_IDS] ?: "nature,gentle_rain")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotBlank() }
          .toSet()
      val favSurahs =
        (prefs[Keys.FAVORITE_SURAH_NUMBERS] ?: "1,36,55,67")
          .split(",")
          .mapNotNull { it.trim().toIntOrNull() }
          .filter { it in 1..114 }
          .toSet()

      UserPreferences(
        language =
          AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.BENGALI,
        themeMode =
          AppThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
            ?: AppThemeMode.AMOLED_BLACK,
        arabicFontSize = prefs[Keys.ARABIC_FONT_SIZE] ?: 28f,
        translationFontSize = prefs[Keys.TRANSLATION_FONT_SIZE] ?: 16f,
        ambienceEnabled = prefs[Keys.AMBIENCE_ENABLED] ?: false,
        ambienceType =
          AmbienceType.entries.firstOrNull { it.id == prefs[Keys.AMBIENCE_TYPE] }
            ?: AmbienceType.SERENE_DAWN,
        ambienceVolume = prefs[Keys.AMBIENCE_VOLUME] ?: 0.35f,
        quranVolume = prefs[Keys.QURAN_VOLUME] ?: 1.0f,
        allowAmbienceWithQuran = prefs[Keys.ALLOW_AMBIENCE_WITH_QURAN] ?: true,
        defaultQariId = prefs[Keys.DEFAULT_QARI_ID] ?: "minshawi",
        prayerNotificationsEnabled = prefs[Keys.PRAYER_NOTIFICATIONS] ?: true,
        broadcastNotificationsEnabled = prefs[Keys.BROADCAST_NOTIFICATIONS] ?: true,
        episodeNotificationsEnabled = prefs[Keys.EPISODE_NOTIFICATIONS] ?: true,
        audioQualityHigh = prefs[Keys.AUDIO_QUALITY_HIGH] ?: true,
        dailyGoalAyahs = prefs[Keys.DAILY_GOAL_AYAHS] ?: 20,
        dailyListeningGoalMinutes = prefs[Keys.DAILY_LISTENING_GOAL_MINUTES] ?: 15,
        todayReadAyahs = todayAyahs,
        todayReadDate = today,
        lastReadSurah = prefs[Keys.LAST_READ_SURAH] ?: 1,
        lastReadAyah = prefs[Keys.LAST_READ_AYAH] ?: 1,
        tasbihCountToday = tasbihToday,
        tasbihDate = today,
        selectedCityId = prefs[Keys.SELECTED_CITY_ID] ?: "dhaka",
        customLatitude = prefs[Keys.CUSTOM_LAT],
        customLongitude = prefs[Keys.CUSTOM_LON],
        ramadanCompletedJuz = juzSet,
        selectedScenicId = prefs[Keys.SELECTED_SCENIC_ID] ?: ScenicBackground.NATURE.id,
        scenicVideoEnabled = prefs[Keys.SCENIC_VIDEO_ENABLED] ?: true,
        scenicVideoSoundEnabled = prefs[Keys.SCENIC_VIDEO_SOUND_ENABLED] ?: false,
        scenicVideoVolume = prefs[Keys.SCENIC_VIDEO_VOLUME] ?: 0.6f,
        storyPlaybackSpeed = prefs[Keys.STORY_PLAYBACK_SPEED] ?: 1.0f,
        showTafsir = prefs[Keys.SHOW_TAFSIR] ?: true,
        verseSyncEnabled = prefs[Keys.VERSE_SYNC_ENABLED] ?: true,
        favoriteQariIds = favQaris,
        favoriteAmbienceIds = favAmbiences,
        favoriteSurahNumbers = favSurahs,
        onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        offlineModeEntered = prefs[Keys.OFFLINE_MODE_ENTERED] ?: false,
        sleepTimerMinutes = prefs[Keys.SLEEP_TIMER_MINUTES] ?: 0,
      )
    }

  val storyProgressMap: Flow<Map<String, StoryEpisodeProgress>> =
    context.dataStore.data.map { prefs ->
      parseStoryProgressMap(prefs[Keys.STORY_PROGRESS_JSON])
    }

  val downloadedEpisodePaths: Flow<Map<String, String>> =
    context.dataStore.data.map { prefs ->
      parseStringMap(prefs[Keys.DOWNLOADED_EPISODES_JSON])
    }

  val lastStorySession: Flow<Triple<String, String, Long>> =
    context.dataStore.data.map { prefs ->
      Triple(
        prefs[Keys.LAST_STORY_SERIES_ID].orEmpty(),
        prefs[Keys.LAST_STORY_EPISODE_ID].orEmpty(),
        prefs[Keys.LAST_STORY_POSITION_MS] ?: 0L,
      )
    }

  val notifiedSeriesIds: Flow<Set<String>> =
    context.dataStore.data.map { prefs ->
      (prefs[Keys.NOTIFIED_SERIES_IDS] ?: "")
        .split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .toSet()
    }

  val notifiedEpisodeIds: Flow<Set<String>> =
    context.dataStore.data.map { prefs ->
      (prefs[Keys.NOTIFIED_EPISODE_IDS] ?: "")
        .split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .toSet()
    }

  val localListeningSnapshot: Flow<LocalListeningSnapshot> =
    context.dataStore.data.map { prefs ->
      LocalListeningSnapshot(
        dailySeconds = parseDailySecondsMap(prefs[Keys.DAILY_LISTENING_SECONDS_JSON]),
        longestSessionSeconds = prefs[Keys.LONGEST_LISTENING_SESSION_SEC] ?: 0L,
        lastAudioQariId = prefs[Keys.LAST_AUDIO_QARI_ID] ?: "",
        lastAudioSurahNumber = prefs[Keys.LAST_AUDIO_SURAH] ?: 0,
        lastAudioPositionMs = prefs[Keys.LAST_AUDIO_POSITION_MS] ?: 0L,
      )
    }

  val seenStoryIds: Flow<Set<String>> =
    context.dataStore.data.map { prefs ->
      (prefs[Keys.SEEN_STORY_IDS] ?: "")
        .split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .toSet()
    }

  val notifiedStoryIds: Flow<Set<String>> =
    context.dataStore.data.map { prefs ->
      (prefs[Keys.NOTIFIED_STORY_IDS] ?: "")
        .split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .toSet()
    }

  val locallyDeletedReciterIds: Flow<Set<String>> =
    context.dataStore.data.map { prefs ->
      (prefs[Keys.DELETED_RECITER_IDS] ?: "")
        .split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .toSet()
    }

  suspend fun getLocallyDeletedReciterIds(): Set<String> = locallyDeletedReciterIds.first()

  suspend fun markReciterDeletedLocally(reciterId: String, deleted: Boolean) {
    context.dataStore.edit { prefs ->
      val set =
        (prefs[Keys.DELETED_RECITER_IDS] ?: "")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotBlank() }
          .toMutableSet()
      if (deleted) set.add(reciterId) else set.remove(reciterId)
      prefs[Keys.DELETED_RECITER_IDS] = set.joinToString(",")
    }
  }

  suspend fun markStorySeen(storyId: String) {
    if (storyId.isBlank()) return
    context.dataStore.edit { prefs ->
      val set =
        (prefs[Keys.SEEN_STORY_IDS] ?: "")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotBlank() }
          .toMutableSet()
      set.add(storyId)
      prefs[Keys.SEEN_STORY_IDS] = set.toList().takeLast(120).joinToString(",")
    }
  }

  suspend fun markStoriesNotified(storyIds: Collection<String>) {
    val cleanIds = storyIds.map { it.trim() }.filter { it.isNotBlank() }
    if (cleanIds.isEmpty()) return
    context.dataStore.edit { prefs ->
      val set =
        (prefs[Keys.NOTIFIED_STORY_IDS] ?: "")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotBlank() }
          .toMutableSet()
      set.addAll(cleanIds)
      prefs[Keys.NOTIFIED_STORY_IDS] = set.toList().takeLast(150).joinToString(",")
    }
  }

  suspend fun saveCachedAuthSession(summary: CachedSessionSummary) {
    context.dataStore.edit { prefs ->
      prefs[Keys.CACHED_UID] = summary.uid
      prefs[Keys.CACHED_EMAIL] = summary.email
      prefs[Keys.CACHED_DISPLAY_NAME] = summary.displayName
      prefs[Keys.CACHED_PHOTO_URL] = summary.photoUrl
      prefs[Keys.CACHED_VERIFIED] = summary.isEmailVerified
      prefs[Keys.CACHED_IS_ADMIN] = summary.isAdmin
      prefs[Keys.CACHED_STATUS] = summary.userStatus
    }
  }

  suspend fun getCachedAuthSession(expectedUid: String? = null): CachedSessionSummary? {
    val prefs = context.dataStore.data.first()
    val uid = prefs[Keys.CACHED_UID].orEmpty()
    if (uid.isBlank()) return null
    if (expectedUid != null && uid != expectedUid) return null
    return CachedSessionSummary(
      uid = uid,
      email = prefs[Keys.CACHED_EMAIL].orEmpty(),
      displayName = prefs[Keys.CUSTOM_DISPLAY_NAME]?.ifBlank { null } ?: prefs[Keys.CACHED_DISPLAY_NAME].orEmpty(),
      photoUrl = prefs[Keys.CACHED_PHOTO_URL].orEmpty(),
      isEmailVerified = prefs[Keys.CACHED_VERIFIED] ?: false,
      isAdmin = prefs[Keys.CACHED_IS_ADMIN] ?: false,
      userStatus = prefs[Keys.CACHED_STATUS] ?: "active",
    )
  }

  suspend fun clearCachedAuthSession() {
    context.dataStore.edit { prefs ->
      prefs.remove(Keys.CACHED_UID)
      prefs.remove(Keys.CACHED_EMAIL)
      prefs.remove(Keys.CACHED_DISPLAY_NAME)
      prefs.remove(Keys.CACHED_PHOTO_URL)
      prefs.remove(Keys.CACHED_VERIFIED)
      prefs.remove(Keys.CACHED_IS_ADMIN)
      prefs.remove(Keys.CACHED_STATUS)
    }
  }

  suspend fun setCustomDisplayName(name: String) {
    context.dataStore.edit { prefs ->
      prefs[Keys.CUSTOM_DISPLAY_NAME] = name.trim()
      if (prefs[Keys.CACHED_UID]?.isNotBlank() == true) {
        prefs[Keys.CACHED_DISPLAY_NAME] = name.trim()
      }
    }
  }

  suspend fun getCustomDisplayName(): String =
    context.dataStore.data.first()[Keys.CUSTOM_DISPLAY_NAME].orEmpty()

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setArabicFontSize(size: Float) {
    context.dataStore.edit { it[Keys.ARABIC_FONT_SIZE] = size.coerceIn(18f, 44f) }
  }

  suspend fun setTranslationFontSize(size: Float) {
    context.dataStore.edit { it[Keys.TRANSLATION_FONT_SIZE] = size.coerceIn(12f, 26f) }
  }

  suspend fun setAmbienceEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AMBIENCE_ENABLED] = enabled }
  }

  suspend fun setAmbienceType(type: AmbienceType) {
    context.dataStore.edit { it[Keys.AMBIENCE_TYPE] = type.id }
  }

  suspend fun setAmbienceVolume(volume: Float) {
    context.dataStore.edit { it[Keys.AMBIENCE_VOLUME] = volume.coerceIn(0f, 1f) }
  }

  suspend fun setQuranVolume(volume: Float) {
    context.dataStore.edit { it[Keys.QURAN_VOLUME] = volume.coerceIn(0f, 1f) }
  }

  suspend fun setAllowAmbienceWithQuran(allow: Boolean) {
    context.dataStore.edit { it[Keys.ALLOW_AMBIENCE_WITH_QURAN] = allow }
  }

  suspend fun setDefaultQari(qariId: String) {
    context.dataStore.edit { it[Keys.DEFAULT_QARI_ID] = qariId }
  }

  suspend fun setPrayerNotifications(enabled: Boolean) {
    context.dataStore.edit { it[Keys.PRAYER_NOTIFICATIONS] = enabled }
  }

  suspend fun setBroadcastNotifications(enabled: Boolean) {
    context.dataStore.edit { it[Keys.BROADCAST_NOTIFICATIONS] = enabled }
  }

  suspend fun setAudioQualityHigh(high: Boolean) {
    context.dataStore.edit { it[Keys.AUDIO_QUALITY_HIGH] = high }
  }

  suspend fun setDailyGoalAyahs(goal: Int) {
    context.dataStore.edit { it[Keys.DAILY_GOAL_AYAHS] = goal.coerceIn(5, 200) }
  }

  suspend fun setSelectedScenicId(scenicId: String) {
    context.dataStore.edit { it[Keys.SELECTED_SCENIC_ID] = scenicId }
  }

  suspend fun setScenicVideoEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SCENIC_VIDEO_ENABLED] = enabled }
  }

  suspend fun setScenicVideoSoundEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SCENIC_VIDEO_SOUND_ENABLED] = enabled }
  }

  suspend fun setScenicVideoVolume(volume: Float) {
    context.dataStore.edit { it[Keys.SCENIC_VIDEO_VOLUME] = volume.coerceIn(0f, 1f) }
  }

  suspend fun setStoryPlaybackSpeed(speed: Float) {
    context.dataStore.edit { it[Keys.STORY_PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.5f) }
  }

  suspend fun setEpisodeNotifications(enabled: Boolean) {
    context.dataStore.edit { it[Keys.EPISODE_NOTIFICATIONS] = enabled }
  }

  suspend fun markSeriesNotified(seriesIds: Collection<String>) {
    val cleanIds = seriesIds.map { it.trim() }.filter { it.isNotBlank() }
    if (cleanIds.isEmpty()) return
    context.dataStore.edit { prefs ->
      val set =
        (prefs[Keys.NOTIFIED_SERIES_IDS] ?: "")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotBlank() }
          .toMutableSet()
      set.addAll(cleanIds)
      prefs[Keys.NOTIFIED_SERIES_IDS] = set.toList().takeLast(200).joinToString(",")
    }
  }

  suspend fun markEpisodesNotified(episodeIds: Collection<String>) {
    val cleanIds = episodeIds.map { it.trim() }.filter { it.isNotBlank() }
    if (cleanIds.isEmpty()) return
    context.dataStore.edit { prefs ->
      val set =
        (prefs[Keys.NOTIFIED_EPISODE_IDS] ?: "")
          .split(",")
          .map { it.trim() }
          .filter { it.isNotBlank() }
          .toMutableSet()
      set.addAll(cleanIds)
      prefs[Keys.NOTIFIED_EPISODE_IDS] = set.toList().takeLast(300).joinToString(",")
    }
  }

  suspend fun saveStoryEpisodeProgress(
    seriesId: String,
    episodeId: String,
    positionMs: Long,
    durationMs: Long,
    completed: Boolean,
  ) {
    if (episodeId.isBlank()) return
    val nowMs = System.currentTimeMillis()
    context.dataStore.edit { prefs ->
      val map = parseStoryProgressMap(prefs[Keys.STORY_PROGRESS_JSON]).toMutableMap()
      map[episodeId] =
        StoryEpisodeProgress(
          episodeId = episodeId,
          seriesId = seriesId,
          positionMs = positionMs.coerceAtLeast(0L),
          durationMs = durationMs.coerceAtLeast(0L),
          completed = completed,
          updatedAtMs = nowMs,
        )
      prefs[Keys.STORY_PROGRESS_JSON] = encodeStoryProgressMap(map)
      if (seriesId.isNotBlank()) {
        prefs[Keys.LAST_STORY_SERIES_ID] = seriesId
      }
      prefs[Keys.LAST_STORY_EPISODE_ID] = episodeId
      prefs[Keys.LAST_STORY_POSITION_MS] = positionMs.coerceAtLeast(0L)
    }
  }

  suspend fun mergeCloudStoryProgress(cloudProgress: List<StoryEpisodeProgress>) {
    if (cloudProgress.isEmpty()) return
    context.dataStore.edit { prefs ->
      val map = parseStoryProgressMap(prefs[Keys.STORY_PROGRESS_JSON]).toMutableMap()
      cloudProgress.forEach { remote ->
        if (remote.episodeId.isNotBlank()) {
          val local = map[remote.episodeId]
          if (local == null || remote.updatedAtMs > local.updatedAtMs) {
            map[remote.episodeId] = remote
          }
        }
      }
      prefs[Keys.STORY_PROGRESS_JSON] = encodeStoryProgressMap(map)
    }
  }

  suspend fun setDownloadedEpisodePath(episodeId: String, localPath: String) {
    if (episodeId.isBlank()) return
    context.dataStore.edit { prefs ->
      val map = parseStringMap(prefs[Keys.DOWNLOADED_EPISODES_JSON]).toMutableMap()
      if (localPath.isBlank()) map.remove(episodeId) else map[episodeId] = localPath
      prefs[Keys.DOWNLOADED_EPISODES_JSON] = encodeStringMap(map)
    }
  }

  suspend fun setShowTafsir(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SHOW_TAFSIR] = enabled }
  }

  suspend fun setVerseSyncEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.VERSE_SYNC_ENABLED] = enabled }
  }

  suspend fun setFavoriteQariIds(ids: Set<String>) {
    context.dataStore.edit { it[Keys.FAVORITE_QARI_IDS] = ids.joinToString(",") }
  }

  suspend fun setFavoriteAmbienceIds(ids: Set<String>) {
    context.dataStore.edit { it[Keys.FAVORITE_AMBIENCE_IDS] = ids.joinToString(",") }
  }

  suspend fun toggleFavoriteSurah(surahNumber: Int) {
    context.dataStore.edit { prefs ->
      val current =
        (prefs[Keys.FAVORITE_SURAH_NUMBERS] ?: "1,36,55,67")
          .split(",")
          .mapNotNull { it.trim().toIntOrNull() }
          .toMutableSet()
      if (!current.add(surahNumber)) {
        current.remove(surahNumber)
      }
      prefs[Keys.FAVORITE_SURAH_NUMBERS] = current.sorted().joinToString(",")
    }
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
  }

  suspend fun setOfflineModeEntered(entered: Boolean) {
    context.dataStore.edit { it[Keys.OFFLINE_MODE_ENTERED] = entered }
  }

  suspend fun setSleepTimerMinutes(minutes: Int) {
    context.dataStore.edit { it[Keys.SLEEP_TIMER_MINUTES] = minutes.coerceAtLeast(0) }
  }

  suspend fun updateLastRead(surahNumber: Int, ayahNumber: Int, incrementGoalBy: Int = 1) {
    val today = todayString()
    context.dataStore.edit { prefs ->
      prefs[Keys.LAST_READ_SURAH] = surahNumber
      prefs[Keys.LAST_READ_AYAH] = ayahNumber
      val prevDate = prefs[Keys.TODAY_READ_DATE] ?: ""
      val current = if (prevDate == today) prefs[Keys.TODAY_READ_AYAHS] ?: 0 else 0
      prefs[Keys.TODAY_READ_DATE] = today
      prefs[Keys.TODAY_READ_AYAHS] = current + incrementGoalBy
    }
  }

  suspend fun incrementTasbih() {
    val today = todayString()
    context.dataStore.edit { prefs ->
      val prevDate = prefs[Keys.TASBIH_DATE] ?: ""
      val current = if (prevDate == today) prefs[Keys.TASBIH_COUNT_TODAY] ?: 0 else 0
      prefs[Keys.TASBIH_DATE] = today
      prefs[Keys.TASBIH_COUNT_TODAY] = current + 1
    }
  }

  suspend fun setSelectedCity(cityId: String) {
    context.dataStore.edit { prefs ->
      prefs[Keys.SELECTED_CITY_ID] = cityId
      prefs.remove(Keys.CUSTOM_LAT)
      prefs.remove(Keys.CUSTOM_LON)
    }
  }

  suspend fun setCustomLocation(lat: Double, lon: Double) {
    context.dataStore.edit { prefs ->
      prefs[Keys.CUSTOM_LAT] = lat
      prefs[Keys.CUSTOM_LON] = lon
    }
  }

  suspend fun setDailyListeningGoalMinutes(minutes: Int) {
    context.dataStore.edit { it[Keys.DAILY_LISTENING_GOAL_MINUTES] = minutes.coerceIn(5, 240) }
  }

  suspend fun recordListeningSeconds(
    deltaSeconds: Long,
    sessionSeconds: Long = 0L,
    dateKey: String = todayString(),
  ): LocalListeningSnapshot {
    if (deltaSeconds <= 0L && sessionSeconds <= 0L) {
      return localListeningSnapshot.first()
    }
    var updated = LocalListeningSnapshot()
    context.dataStore.edit { prefs ->
      val map = parseDailySecondsMap(prefs[Keys.DAILY_LISTENING_SECONDS_JSON]).toMutableMap()
      if (deltaSeconds > 0L) {
        val current = map[dateKey] ?: 0L
        map[dateKey] = (current + deltaSeconds).coerceAtLeast(0L)
      }
      val trimmedMap = pruneOldDays(map)
      prefs[Keys.DAILY_LISTENING_SECONDS_JSON] = encodeDailySecondsMap(trimmedMap)
      val prevLongest = prefs[Keys.LONGEST_LISTENING_SESSION_SEC] ?: 0L
      val newLongest = maxOf(prevLongest, sessionSeconds)
      prefs[Keys.LONGEST_LISTENING_SESSION_SEC] = newLongest
      updated =
        LocalListeningSnapshot(
          dailySeconds = trimmedMap,
          longestSessionSeconds = newLongest,
          lastAudioQariId = prefs[Keys.LAST_AUDIO_QARI_ID] ?: "",
          lastAudioSurahNumber = prefs[Keys.LAST_AUDIO_SURAH] ?: 0,
          lastAudioPositionMs = prefs[Keys.LAST_AUDIO_POSITION_MS] ?: 0L,
        )
    }
    return updated
  }

  suspend fun saveLastAudioPlayback(qariId: String, surahNumber: Int, positionMs: Long) {
    if (qariId.isBlank() || surahNumber !in 1..114) return
    context.dataStore.edit { prefs ->
      prefs[Keys.LAST_AUDIO_QARI_ID] = qariId
      prefs[Keys.LAST_AUDIO_SURAH] = surahNumber
      prefs[Keys.LAST_AUDIO_POSITION_MS] = positionMs.coerceAtLeast(0L)
    }
  }

  suspend fun mergeCloudListeningStats(
    cloudDailySeconds: Map<String, Long>,
    cloudLongestSessionSec: Long,
    cloudLastQariId: String,
    cloudLastSurah: Int,
    cloudLastPositionMs: Long,
  ) {
    context.dataStore.edit { prefs ->
      val localMap = parseDailySecondsMap(prefs[Keys.DAILY_LISTENING_SECONDS_JSON]).toMutableMap()
      cloudDailySeconds.forEach { (dateKey, sec) ->
        if (sec > 0L) {
          localMap[dateKey] = maxOf(localMap[dateKey] ?: 0L, sec)
        }
      }
      val pruned = pruneOldDays(localMap)
      prefs[Keys.DAILY_LISTENING_SECONDS_JSON] = encodeDailySecondsMap(pruned)
      val localLongest = prefs[Keys.LONGEST_LISTENING_SESSION_SEC] ?: 0L
      prefs[Keys.LONGEST_LISTENING_SESSION_SEC] = maxOf(localLongest, cloudLongestSessionSec)
      if ((prefs[Keys.LAST_AUDIO_SURAH] ?: 0) !in 1..114 && cloudLastSurah in 1..114 && cloudLastQariId.isNotBlank()) {
        prefs[Keys.LAST_AUDIO_QARI_ID] = cloudLastQariId
        prefs[Keys.LAST_AUDIO_SURAH] = cloudLastSurah
        prefs[Keys.LAST_AUDIO_POSITION_MS] = cloudLastPositionMs.coerceAtLeast(0L)
      }
    }
  }

  private fun parseDailySecondsMap(rawJson: String?): Map<String, Long> {
    if (rawJson.isNullOrBlank()) return emptyMap()
    return try {
      val obj = JSONObject(rawJson)
      val out = linkedMapOf<String, Long>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val key = keys.next()
        val v = obj.optLong(key, 0L)
        if (v > 0L) out[key] = v
      }
      out
    } catch (_: Exception) {
      emptyMap()
    }
  }

  private fun encodeDailySecondsMap(map: Map<String, Long>): String {
    val obj = JSONObject()
    map.entries.sortedBy { it.key }.forEach { (k, v) ->
      if (v > 0L) obj.put(k, v)
    }
    return obj.toString()
  }

  private fun pruneOldDays(map: Map<String, Long>, keepLastDays: Int = 180): Map<String, Long> {
    if (map.size <= keepLastDays) return map
    return map.entries.sortedBy { it.key }.takeLast(keepLastDays).associate { it.key to it.value }
  }

  suspend fun toggleRamadanJuz(juzNumber: Int) {
    context.dataStore.edit { prefs ->
      val current =
        (prefs[Keys.RAMADAN_JUZ_SET] ?: "")
          .split(",")
          .mapNotNull { it.trim().toIntOrNull() }
          .toMutableSet()
      if (!current.add(juzNumber)) {
        current.remove(juzNumber)
      }
      prefs[Keys.RAMADAN_JUZ_SET] = current.sorted().joinToString(",")
    }
  }

  private fun parseStringMap(rawJson: String?): Map<String, String> {
    if (rawJson.isNullOrBlank()) return emptyMap()
    return try {
      val obj = JSONObject(rawJson)
      val out = linkedMapOf<String, String>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val v = obj.optString(k, "")
        if (k.isNotBlank() && v.isNotBlank()) out[k] = v
      }
      out
    } catch (_: Exception) {
      emptyMap()
    }
  }

  private fun encodeStringMap(map: Map<String, String>): String {
    val obj = JSONObject()
    map.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) obj.put(k, v) }
    return obj.toString()
  }

  private fun parseStoryProgressMap(rawJson: String?): Map<String, StoryEpisodeProgress> {
    if (rawJson.isNullOrBlank()) return emptyMap()
    return try {
      val obj = JSONObject(rawJson)
      val out = linkedMapOf<String, StoryEpisodeProgress>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val epId = keys.next()
        val item = obj.optJSONObject(epId) ?: continue
        out[epId] =
          StoryEpisodeProgress(
            episodeId = epId,
            seriesId = item.optString("seriesId", ""),
            positionMs = item.optLong("positionMs", 0L).coerceAtLeast(0L),
            durationMs = item.optLong("durationMs", 0L).coerceAtLeast(0L),
            completed = item.optBoolean("completed", false),
            updatedAtMs = item.optLong("updatedAtMs", 0L),
          )
      }
      out
    } catch (_: Exception) {
      emptyMap()
    }
  }

  private fun encodeStoryProgressMap(map: Map<String, StoryEpisodeProgress>): String {
    val obj = JSONObject()
    map.entries
      .sortedByDescending { it.value.updatedAtMs }
      .take(400)
      .forEach { (epId, prog) ->
        val item =
          JSONObject().apply {
            put("seriesId", prog.seriesId)
            put("positionMs", prog.positionMs)
            put("durationMs", prog.durationMs)
            put("completed", prog.completed)
            put("updatedAtMs", prog.updatedAtMs)
          }
        obj.put(epId, item)
      }
    return obj.toString()
  }
}
