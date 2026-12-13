package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
  @DocumentId val docId: String = "",
  val uid: String = "",
  val email: String = "",
  val displayName: String = "",
  val photoUrl: String = "",
  val role: String = "user",
  val status: String = "active",
  val preferredLanguage: String = "bn",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val lastLoginAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminEntryDoc(
  @DocumentId val docId: String = "",
  val uid: String = "",
  val email: String = "",
  val displayName: String = "",
  val grantedBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SurahCloudDoc(
  @DocumentId val docId: String = "",
  val number: Int = 1,
  val arabicName: String = "",
  val bengaliName: String = "",
  val englishName: String = "",
  val bengaliMeaning: String = "",
  val englishMeaning: String = "",
  val ayahCount: Int = 1,
  val revelationType: String = "MAKKAH",
  val juzStart: Int = 1,
  val backgroundImageUrl: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReciterCloudDoc(
  @DocumentId val docId: String = "",
  val id: String = "",
  val nameEn: String = "",
  val nameBn: String = "",
  val nameAr: String = "",
  val countryEn: String = "",
  val countryBn: String = "",
  val bioEn: String = "",
  val bioBn: String = "",
  val styleEn: String = "",
  val styleBn: String = "",
  val photoUrl: String = "",
  val streamBaseUrl: String = "",
  val availableSurahsCsv: String = "",
  val fallbackQariId: String = "minshawi",
  val sortOrder: Int = 100,
  val isFeatured: Boolean = true,
  val isDeleted: Boolean = false,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toQari(defaultAvailable: Set<Int> = emptySet()): Qari {
    val parsedSurahs =
      if (availableSurahsCsv.isBlank()) defaultAvailable
      else
        availableSurahsCsv
          .split(",")
          .mapNotNull { it.trim().toIntOrNull() }
          .filter { it in 1..114 }
          .toSet()
    return Qari(
      id = id.ifBlank { docId },
      nameEn = nameEn,
      nameBn = nameBn,
      nameAr = nameAr,
      countryEn = countryEn,
      countryBn = countryBn,
      bioEn = bioEn,
      bioBn = bioBn,
      styleEn = styleEn,
      styleBn = styleBn,
      imageUrl = photoUrl,
      streamBaseUrl = streamBaseUrl,
      availableSurahs = parsedSurahs,
      fallbackQariId = fallbackQariId.ifBlank { "minshawi" },
      sortOrder = sortOrder,
    )
  }
}

@Keep
@IgnoreExtraProperties
data class QuranAudioTrack(
  @DocumentId val docId: String = "",
  val id: String = "",
  val title: String = "",
  val surahNumber: Int = 1,
  val surahName: String = "",
  val reciterId: String = "minshawi",
  val reciterName: String = "",
  val audioType: String = "Complete Surah",
  val audioCategory: String = AUDIO_CATEGORY_QURAN,
  val audioUrl: String = "",
  val durationSec: Int = 0,
  val uploadedBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  companion object {
    const val AUDIO_CATEGORY_QURAN = "QURAN_RECITATION"
  }
}

@Keep
@IgnoreExtraProperties
data class BackgroundAudioTrack(
  @DocumentId val docId: String = "",
  val id: String = "",
  val title: String = "",
  val titleBn: String = "",
  val category: String = "Serene Ambience",
  val audioCategory: String = AUDIO_CATEGORY_BACKGROUND,
  val audioUrl: String = "",
  val isActive: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  companion object {
    const val AUDIO_CATEGORY_BACKGROUND = "BACKGROUND_AMBIENCE"
  }
}

@Keep
@IgnoreExtraProperties
data class BackgroundImageAsset(
  @DocumentId val docId: String = "",
  val id: String = "",
  val title: String = "",
  val imageUrl: String = "",
  val assignedSurahNumber: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BackgroundVideoAsset(
  @DocumentId val docId: String = "",
  val id: String = "",
  val title: String = "",
  val titleBn: String = "",
  val description: String = "",
  val category: String = "Nature",
  val videoUrl: String = "",
  val thumbnailUrl: String = "",
  val suggestedAmbienceId: String = "nature",
  val hasAudio: Boolean = false,
  val defaultMuted: Boolean = true,
  val defaultVolume: Float = 0.6f,
  val isActive: Boolean = true,
  val sortOrder: Int = 50,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun resolvedId(): String = id.ifBlank { docId }
}

@Keep
@IgnoreExtraProperties
data class PublicInfoItem(
  @DocumentId val docId: String = "",
  val id: String = "",
  val title: String = "",
  val titleBn: String = "",
  val description: String = "",
  val itemType: String = "LINK", // SUBSCRIPTION, CHALLENGE, INSTAGRAM, WHATSAPP, ANNOUNCEMENT, LINK
  val actionUrl: String = "",
  val contactValue: String = "",
  val sortOrder: Int = 10,
  val isActive: Boolean = true,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun resolvedId(): String = id.ifBlank { docId }
}

@Keep
@IgnoreExtraProperties
data class ListeningStatsDoc(
  @DocumentId val docId: String = "summary",
  val dailySeconds: Map<String, Long> = emptyMap(),
  val longestSessionSeconds: Long = 0L,
  val lastAudioQariId: String = "",
  val lastAudioSurahNumber: Int = 0,
  val lastAudioPositionMs: Long = 0L,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BroadcastStoryDoc(
  @DocumentId val docId: String = "",
  val id: String = "",
  val title: String = "",
  val caption: String = "",
  val contentKind: String = KIND_STORY, // STORY, DISCUSSION, ARTICLE, REMINDER, LESSON, ANNOUNCEMENT
  val articleBody: String = "",
  val mediaType: String = "TEXT", // TEXT, IMAGE, VIDEO, AUDIO
  val mediaUrl: String = "",
  val accentHex: String = "#1E6F5C",
  val category: String = "Reminder",
  val status: String = STATUS_PUBLISHED, // published, archived
  val createdAtMs: Long = 0L,
  val expiresAtMs: Long = 0L, // <= 0L means Permanent Islamic content
  val isActive: Boolean = true,
  val createdByEmail: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun resolvedId(): String = id.ifBlank { docId }

  fun isPermanent(): Boolean = expiresAtMs <= 0L

  fun isArchived(): Boolean = status.equals(STATUS_ARCHIVED, ignoreCase = true)

  fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
    expiresAtMs > 0L && nowMs > expiresAtMs

  fun isVisibleToUsers(nowMs: Long = System.currentTimeMillis()): Boolean =
    isActive && !isArchived() && !isExpired(nowMs)

  fun displayBody(): String = articleBody.ifBlank { caption }

  fun resolvedContentKind(): String = contentKind.ifBlank { KIND_STORY }

  companion object {
    const val STATUS_PUBLISHED = "published"
    const val STATUS_ARCHIVED = "archived"

    const val KIND_STORY = "STORY"
    const val KIND_DISCUSSION = "DISCUSSION"
    const val KIND_ARTICLE = "ARTICLE"
    const val KIND_REMINDER = "REMINDER"
    const val KIND_LESSON = "LESSON"
    const val KIND_ANNOUNCEMENT = "ANNOUNCEMENT"
  }
}

@Keep
@IgnoreExtraProperties
data class StorySeriesDoc(
  @DocumentId val docId: String = "",
  val id: String = "",
  val title: String = "",
  val titleBn: String = "",
  val description: String = "",
  val category: String = "Islamic Story",
  val coverImageUrl: String = "",
  val creatorName: String = "",
  val language: String = "English",
  val status: String = STATUS_PUBLISHED, // draft, published, archived
  val sortOrder: Int = 50,
  @get:PropertyName("isFeatured") @PropertyName("isFeatured") val isFeatured: Boolean = false,
  @get:PropertyName("isActive") @PropertyName("isActive") val isActive: Boolean = true,
  val createdAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun resolvedId(): String = id.ifBlank { docId }

  fun isPublishedToUsers(): Boolean =
    isActive && status.equals(STATUS_PUBLISHED, ignoreCase = true)

  fun isVisibleToUsers(): Boolean = isPublishedToUsers()

  companion object {
    const val STATUS_DRAFT = "draft"
    const val STATUS_PUBLISHED = "published"
    const val STATUS_ARCHIVED = "archived"
  }
}

@Keep
@IgnoreExtraProperties
data class StoryEpisodeDoc(
  @DocumentId val docId: String = "",
  val id: String = "",
  val seriesId: String = "",
  val title: String = "",
  val description: String = "",
  val audioUrl: String = "",
  val coverImageUrl: String = "",
  val episodeNumber: Int = 1,
  val durationSec: Int = 0,
  val publishAtMs: Long = 0L, // 0 = immediate when published; >0 with scheduled status auto-publishes at publishAtMs
  val status: String = STATUS_PUBLISHED, // draft, published, scheduled, archived
  @get:PropertyName("isActive") @PropertyName("isActive") val isActive: Boolean = true,
  val createdAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun resolvedId(): String = id.ifBlank { docId }

  fun isVisibleToUsers(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (!isActive) return false
    if (status.equals(STATUS_PUBLISHED, ignoreCase = true)) return true
    if (status.equals(STATUS_SCHEDULED, ignoreCase = true) && publishAtMs > 0L && nowMs >= publishAtMs) {
      return true
    }
    return false
  }

  fun isScheduledPending(nowMs: Long = System.currentTimeMillis()): Boolean =
    isActive && status.equals(STATUS_SCHEDULED, ignoreCase = true) && publishAtMs > nowMs

  fun isArchived(): Boolean = status.equals(STATUS_ARCHIVED, ignoreCase = true)

  companion object {
    const val STATUS_DRAFT = "draft"
    const val STATUS_PUBLISHED = "published"
    const val STATUS_SCHEDULED = "scheduled"
    const val STATUS_ARCHIVED = "archived"
  }
}

@Keep
@IgnoreExtraProperties
data class StoryEpisodeProgress(
  val episodeId: String = "",
  val seriesId: String = "",
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val completed: Boolean = false,
  val updatedAtMs: Long = 0L,
) {
  fun progressFraction(): Float =
    if (completed) 1f
    else if (durationMs <= 0L) 0f
    else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class GlobalAppSettings(
  @DocumentId val docId: String = "global",
  val appTitle: String = "Noor Quran",
  val appTitleBn: String = "নূর কুরআন",
  val welcomeBannerTitle: String = "আসসালামু আলাইকুম",
  val welcomeBannerSubtitle: String = "আল্লাহর কালামের সাথে আপনার দিনটি বরকতময় হোক",
  val announcementText: String = "",
  val defaultReciterId: String = "minshawi",
  val featuredSurahNumber: Int = 1,
  val enableBackgroundAudio: Boolean = true,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudBookmarkDoc(
  @DocumentId val docId: String = "",
  val surahNumber: Int = 1,
  val ayahNumber: Int = 1,
  val surahNameBn: String = "",
  val surahNameEn: String = "",
  val arabicPreview: String = "",
  val bengaliPreview: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)
