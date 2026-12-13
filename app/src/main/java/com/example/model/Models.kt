package com.example.model

enum class AppLanguage(val code: String, val nativeName: String) {
  BENGALI("bn", "বাংলা"),
  ENGLISH("en", "English"),
  ARABIC("ar", "العربية"),
}

enum class AppThemeMode(
  val titleEn: String,
  val titleBn: String,
  val isDarkBase: Boolean,
) {
  SYSTEM("System Default", "সিস্টেম ডিফল্ট", false),
  LIGHT("Light Cream", "লাইট ক্রিম", false),
  DARK("Premium Dark", "প্রিমিয়াম ডার্ক", true),
  AMOLED_BLACK("Pure Black (AMOLED)", "পিওর ব্ল্যাক (AMOLED)", true),
  DARK_GREEN("Dark Green", "ডার্ক গ্রিন", true),
  ISLAMIC_EMERALD("Islamic Emerald", "ইসলামিক এমারেল্ড", false),
  GOLD_BLACK("Gold & Black", "গোল্ড ও ব্ল্যাক", true),
  COLORFUL_GRADIENT("Sunrise Oasis", "কালারফুল গ্রেডিয়েন্ট", false),
  BLUE_SAPPHIRE("Sapphire Blue", "নীল থিম", false),
  PURPLE_ROYAL("Royal Amethyst", "বেগুনি থিম", true),
}

enum class AmbienceType(
  val id: String,
  val titleEn: String,
  val titleBn: String,
  val categoryEn: String,
) {
  SERENE_DAWN("serene_dawn", "Serene Dawn", "ফজরের স্নিগ্ধতা", "Dawn"),
  NATURE("nature", "Nature Sanctuary", "প্রকৃতির সুর", "Nature"),
  FOREST("forest", "Mystic Forest", "গভীর অরণ্য", "Forest"),
  BIRDS("birds", "Morning Birds", "পাখির কলকাকলি", "Birds"),
  GENTLE_RAIN("gentle_rain", "Gentle Rain", "মৃদু বৃষ্টিধারা", "Rain"),
  FIRE_CRACKLING("fire_crackling", "Fire Crackling", "আগুনের স্ফুলিঙ্গ", "Fireplace"),
  WAVES("waves", "Ocean Waves", "সমুদ্রের ঢেউ", "Waves"),
  WIND("wind", "Calm Wind", "শান্ত বাতাস", "Wind"),
  NIGHT_BREEZE("night_breeze", "Night Breeze", "রাতের মৃদু হাওয়া", "Night"),
}

enum class ScenicBackground(
  val id: String,
  val titleEn: String,
  val titleBn: String,
  val suggestedAmbience: AmbienceType,
  val videoUrl: String,
) {
  NONE("none", "Minimal Sanctuary", "সাধারণ পটভূমি", AmbienceType.SERENE_DAWN, ""),
  NATURE(
    "nature",
    "Forest Stream",
    "প্রকৃতি ও ঝরনা",
    AmbienceType.NATURE,
    "https://assets.mixkit.co/videos/preview/mixkit-forest-stream-in-the-sunlight-529-large.mp4",
  ),
  FOREST(
    "forest",
    "Emerald Forest",
    "সবুজ অরণ্য",
    AmbienceType.FOREST,
    "https://assets.mixkit.co/videos/preview/mixkit-trees-in-the-wind-1164-large.mp4",
  ),
  MOUNTAINS(
    "mountains",
    "Misty Mountains",
    "কুয়াশাচ্ছন্ন পাহাড়",
    AmbienceType.WIND,
    "https://assets.mixkit.co/videos/preview/mixkit-aerial-view-of-misty-mountains-3328-large.mp4",
  ),
  WATERFALLS(
    "waterfalls",
    "Mountain Waterfall",
    "পাহাড়ি জলপ্রপাত",
    AmbienceType.WAVES,
    "https://assets.mixkit.co/videos/preview/mixkit-waterfall-in-a-forest-2213-large.mp4",
  ),
  RIVERS(
    "rivers",
    "Calm River",
    "শান্ত নদী",
    AmbienceType.NATURE,
    "https://assets.mixkit.co/videos/preview/mixkit-calm-river-in-the-mountains-2437-large.mp4",
  ),
  RAINY(
    "rainy",
    "Rainy Window",
    "বৃষ্টিভেজা সন্ধ্যা",
    AmbienceType.GENTLE_RAIN,
    "https://assets.mixkit.co/videos/preview/mixkit-rain-falling-on-the-water-1906-large.mp4",
  ),
  FIREPLACE(
    "fireplace",
    "Warm Fireplace",
    "উষ্ণ ফায়ারপ্লেস",
    AmbienceType.FIRE_CRACKLING,
    "https://assets.mixkit.co/videos/preview/mixkit-close-up-of-a-fireplace-1869-large.mp4",
  ),
  WAVES(
    "waves",
    "Night Waves",
    "সমুদ্রের তীরে রাত",
    AmbienceType.WAVES,
    "https://assets.mixkit.co/videos/preview/mixkit-waves-coming-to-the-shore-5016-large.mp4",
  ),
}

enum class RevelationType {
  MAKKAH,
  MADINAH,
}

data class SurahInfo(
  val number: Int,
  val arabicName: String,
  val bengaliName: String,
  val englishName: String,
  val englishMeaning: String,
  val bengaliMeaning: String,
  val ayahCount: Int,
  val revelationType: RevelationType,
  val juzStart: Int,
  val backgroundImageUrl: String = "",
)

data class JuzInfo(
  val number: Int,
  val arabicName: String,
  val bengaliName: String,
  val englishName: String,
  val startSurah: Int,
  val startAyah: Int,
  val endSurah: Int,
  val endAyah: Int,
)

data class Ayah(
  val surahNumber: Int,
  val ayahNumber: Int,
  val globalNumber: Int,
  val arabicText: String,
  val bengaliText: String,
  val englishText: String,
  val juz: Int = 1,
  val page: Int = 1,
  val tafsirBn: String = "",
  val tafsirEn: String = "",
)

data class Qari(
  val id: String,
  val nameEn: String,
  val nameBn: String,
  val nameAr: String,
  val countryEn: String,
  val countryBn: String,
  val bioEn: String,
  val bioBn: String,
  val styleEn: String,
  val styleBn: String,
  val imageUrl: String,
  val streamBaseUrl: String,
  val availableSurahs: Set<Int> = emptySet(), // empty = full 114 surahs assumed
  val fallbackQariId: String = "minshawi",
  val sortOrder: Int = 50,
) {
  fun supportsSurah(surahNumber: Int): Boolean =
    availableSurahs.isEmpty() || surahNumber in availableSurahs

  fun surahAudioUrl(surahNumber: Int): String {
    val padded = surahNumber.toString().padStart(3, '0')
    return "${streamBaseUrl.trimEnd('/')}/$padded.mp3"
  }
}

data class AllahName(
  val number: Int,
  val arabic: String,
  val transliterationEn: String,
  val transliterationBn: String,
  val meaningEn: String,
  val meaningBn: String,
)

data class DuaItem(
  val id: String,
  val category: DuaCategory,
  val titleBn: String,
  val titleEn: String,
  val arabic: String,
  val pronunciationBn: String,
  val meaningBn: String,
  val meaningEn: String,
  val reference: String,
)

enum class DuaCategory {
  MORNING_EVENING,
  DAILY_LIFE,
  FORGIVENESS,
  PARENTS_FAMILY,
  RAMADAN,
}

data class HadithItem(
  val id: Int,
  val arabic: String,
  val textBn: String,
  val textEn: String,
  val narratorBn: String,
  val narratorEn: String,
  val sourceBn: String,
  val sourceEn: String,
)

data class CityPreset(
  val id: String,
  val nameBn: String,
  val nameEn: String,
  val latitude: Double,
  val longitude: Double,
  val timeZoneOffsetHours: Double,
)

data class PrayerTimesData(
  val cityLabelBn: String,
  val cityLabelEn: String,
  val latitude: Double,
  val longitude: Double,
  val fajr: String,
  val sunrise: String,
  val dhuhr: String,
  val asr: String,
  val maghrib: String,
  val isha: String,
  val nextPrayerKey: String,
  val countdownTextBn: String,
  val countdownTextEn: String,
  val suhoorEnd: String,
  val iftarTime: String,
)

data class HijriDateInfo(
  val day: Int,
  val monthIndex: Int, // 0..11
  val year: Int,
  val monthNameBn: String,
  val monthNameEn: String,
  val monthNameAr: String,
  val gregorianLabelBn: String,
  val gregorianLabelEn: String,
  val isRamadan: Boolean,
)

data class IslamicEvent(
  val hijriMonth: Int, // 1..12
  val hijriDay: Int,
  val titleBn: String,
  val titleEn: String,
  val titleAr: String,
  val descBn: String,
  val descEn: String,
)

data class QuranPlaylist(
  val id: String,
  val titleBn: String,
  val titleEn: String,
  val subtitleBn: String,
  val subtitleEn: String,
  val defaultQariId: String,
  val surahNumbers: List<Int>,
  val recommendedAmbience: AmbienceType = AmbienceType.SERENE_DAWN,
  val isSleepPreset: Boolean = false,
)

data class UserPreferences(
  val language: AppLanguage = AppLanguage.BENGALI,
  val themeMode: AppThemeMode = AppThemeMode.AMOLED_BLACK,
  val arabicFontSize: Float = 28f,
  val translationFontSize: Float = 16f,
  val ambienceEnabled: Boolean = false,
  val ambienceType: AmbienceType = AmbienceType.SERENE_DAWN,
  val ambienceVolume: Float = 0.35f,
  val quranVolume: Float = 1.0f,
  val allowAmbienceWithQuran: Boolean = true, // Simultaneous mixing enabled by default
  val defaultQariId: String = "minshawi",
  val prayerNotificationsEnabled: Boolean = true,
  val broadcastNotificationsEnabled: Boolean = true,
  val episodeNotificationsEnabled: Boolean = true,
  val audioQualityHigh: Boolean = true,
  val dailyGoalAyahs: Int = 20,
  val dailyListeningGoalMinutes: Int = 15,
  val todayReadAyahs: Int = 0,
  val todayReadDate: String = "",
  val lastReadSurah: Int = 1,
  val lastReadAyah: Int = 1,
  val tasbihCountToday: Int = 0,
  val tasbihDate: String = "",
  val selectedCityId: String = "dhaka",
  val customLatitude: Double? = null,
  val customLongitude: Double? = null,
  val ramadanCompletedJuz: Set<Int> = emptySet(),
  val selectedScenicId: String = ScenicBackground.NATURE.id,
  val scenicVideoEnabled: Boolean = true,
  val scenicVideoSoundEnabled: Boolean = false,
  val scenicVideoVolume: Float = 0.6f,
  val storyPlaybackSpeed: Float = 1.0f,
  val showTafsir: Boolean = true,
  val verseSyncEnabled: Boolean = true,
  val favoriteQariIds: Set<String> = emptySet(),
  val favoriteAmbienceIds: Set<String> = setOf("nature", "gentle_rain"),
  val favoriteSurahNumbers: Set<Int> = setOf(1, 36, 55, 67),
  val onboardingCompleted: Boolean = false,
  val offlineModeEntered: Boolean = false,
  val sleepTimerMinutes: Int = 0,
)

data class DayListeningStat(
  val dateKey: String,
  val shortLabelEn: String,
  val shortLabelBn: String,
  val seconds: Long,
  val isToday: Boolean = false,
)

data class LocalListeningSnapshot(
  val dailySeconds: Map<String, Long> = emptyMap(),
  val longestSessionSeconds: Long = 0L,
  val lastAudioQariId: String = "",
  val lastAudioSurahNumber: Int = 0,
  val lastAudioPositionMs: Long = 0L,
)

data class ListeningInsightsSummary(
  val todaySeconds: Long = 0L,
  val thisWeekSeconds: Long = 0L,
  val totalSeconds: Long = 0L,
  val streakDays: Int = 0,
  val bestDaySeconds: Long = 0L,
  val longestSessionSeconds: Long = 0L,
  val dailyGoalMinutes: Int = 15,
  val weeklyDays: List<DayListeningStat> = emptyList(),
  val lastAudioQariId: String = "",
  val lastAudioSurahNumber: Int = 0,
  val lastAudioPositionMs: Long = 0L,
) {
  val dailyGoalSeconds: Long
    get() = (dailyGoalMinutes.coerceAtLeast(1) * 60L)

  val todayProgressFraction: Float
    get() = (todaySeconds.toFloat() / dailyGoalSeconds.toFloat()).coerceIn(0f, 1f)

  val hasSavedResumeSession: Boolean
    get() = lastAudioSurahNumber in 1..114 && lastAudioQariId.isNotBlank()
}

object ListeningStatsCalculator {
  fun dateKeyForOffsetDays(offsetDays: Int, baseTimeMs: Long = System.currentTimeMillis()): String {
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = baseTimeMs
    cal.add(java.util.Calendar.DAY_OF_YEAR, offsetDays)
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    return sdf.format(cal.time)
  }

  private fun shortWeekday(dayOfWeek: Int): Pair<String, String> =
    when (dayOfWeek) {
      java.util.Calendar.SATURDAY -> "Sat" to "শনি"
      java.util.Calendar.SUNDAY -> "Sun" to "রবি"
      java.util.Calendar.MONDAY -> "Mon" to "সোম"
      java.util.Calendar.TUESDAY -> "Tue" to "মঙ্গল"
      java.util.Calendar.WEDNESDAY -> "Wed" to "বুধ"
      java.util.Calendar.THURSDAY -> "Thu" to "বৃহঃ"
      else -> "Fri" to "শুক্র"
    }

  fun computeSummary(
    snapshot: LocalListeningSnapshot,
    dailyGoalMinutes: Int,
    nowMs: Long = System.currentTimeMillis(),
  ): ListeningInsightsSummary {
    val dailyMap = snapshot.dailySeconds
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    val todayCal = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
    val todayKey = sdf.format(todayCal.time)
    val todaySeconds = (dailyMap[todayKey] ?: 0L).coerceAtLeast(0L)

    val weeklyDays =
      (-6..0).map { offset ->
        val c = java.util.Calendar.getInstance().apply {
          timeInMillis = nowMs
          add(java.util.Calendar.DAY_OF_YEAR, offset)
        }
        val key = sdf.format(c.time)
        val (enLabel, bnLabel) = shortWeekday(c.get(java.util.Calendar.DAY_OF_WEEK))
        DayListeningStat(
          dateKey = key,
          shortLabelEn = enLabel,
          shortLabelBn = bnLabel,
          seconds = (dailyMap[key] ?: 0L).coerceAtLeast(0L),
          isToday = offset == 0,
        )
      }

    val thisWeekSeconds = weeklyDays.sumOf { it.seconds }
    val totalSeconds = dailyMap.values.sumOf { it.coerceAtLeast(0L) }
    val bestDaySeconds = dailyMap.values.maxOfOrNull { it.coerceAtLeast(0L) } ?: 0L

    // Streak: consecutive days with > 0s ending today (or yesterday if today hasn't started yet)
    var streak = 0
    val yesterdayKey = dateKeyForOffsetDays(-1, nowMs)
    val startOffset =
      when {
        todaySeconds > 0L -> 0
        (dailyMap[yesterdayKey] ?: 0L) > 0L -> -1
        else -> Int.MIN_VALUE
      }
    if (startOffset != Int.MIN_VALUE) {
      var cursor = startOffset
      while (true) {
        val key = dateKeyForOffsetDays(cursor, nowMs)
        val sec = dailyMap[key] ?: 0L
        if (sec > 0L) {
          streak += 1
          cursor -= 1
        } else {
          break
        }
        if (streak >= 365) break
      }
    }

    return ListeningInsightsSummary(
      todaySeconds = todaySeconds,
      thisWeekSeconds = thisWeekSeconds,
      totalSeconds = totalSeconds,
      streakDays = streak,
      bestDaySeconds = bestDaySeconds,
      longestSessionSeconds = maxOf(snapshot.longestSessionSeconds, bestDaySeconds.coerceAtMost(snapshot.longestSessionSeconds.coerceAtLeast(bestDaySeconds))).let {
        snapshot.longestSessionSeconds.coerceAtLeast(0L)
      },
      dailyGoalMinutes = dailyGoalMinutes.coerceIn(5, 240),
      weeklyDays = weeklyDays,
      lastAudioQariId = snapshot.lastAudioQariId,
      lastAudioSurahNumber = snapshot.lastAudioSurahNumber,
      lastAudioPositionMs = snapshot.lastAudioPositionMs.coerceAtLeast(0L),
    )
  }

  fun formatDurationCompact(seconds: Long, isBengali: Boolean): String {
    val safe = seconds.coerceAtLeast(0L)
    val hrs = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return if (isBengali) {
      when {
        hrs > 0L -> "${hrs}ঘ ${mins}মি"
        mins > 0L -> "${mins} মি ${secs} সে"
        else -> "${secs} সে"
      }
    } else {
      when {
        hrs > 0L -> "${hrs}h ${mins}m"
        mins > 0L -> "${mins}m ${secs}s"
        else -> "${secs}s"
      }
    }
  }
}
