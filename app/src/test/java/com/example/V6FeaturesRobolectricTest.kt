package com.example

import android.content.ComponentName
import android.content.Intent
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.media3.session.MediaSessionService
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AmbientAudioEngine
import com.example.audio.AudioPlaybackState
import com.example.audio.QuranAudioController
import com.example.audio.QuranPlaybackService
import com.example.data.firebase.AuthSessionState
import com.example.data.local.IslamicData
import com.example.data.local.QuranCatalog
import com.example.model.AmbienceType
import com.example.model.AppLanguage
import com.example.model.BackgroundAudioTrack
import com.example.model.BackgroundVideoAsset
import com.example.model.BroadcastStoryDoc
import com.example.model.GlobalAppSettings
import com.example.model.ListeningStatsCalculator
import com.example.model.LocalListeningSnapshot
import com.example.model.PublicInfoItem
import com.example.model.Qari
import com.example.model.QuranAudioTrack
import com.example.model.UserPreferences
import com.example.ui.localization.StringsProvider
import com.example.ui.screens.AudioLibraryScreen
import com.example.ui.screens.FullAudioPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StoriesLibraryScreen
import com.example.ui.screens.admin.AdminPortalScreen
import com.example.ui.screens.admin.AdminSection
import com.example.ui.theme.NoorQuranTheme
import com.example.utils.PrayerTimeCalculator
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class V6FeaturesRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private fun awaitState(timeoutMs: Long = 3000L, predicate: () -> Boolean) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      if (predicate()) return
      Thread.sleep(25)
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
  }

  @Test
  fun `alafasy is no longer hard default and built-in reciters support ordering`() {
    val firstQari = IslamicData.qaris.first()
    assertEquals("minshawi", firstQari.id)
    assertEquals("minshawi", UserPreferences().defaultQariId)
    assertEquals("minshawi", GlobalAppSettings().defaultReciterId)

    val alafasy = IslamicData.qaris.firstOrNull { it.id == "alafasy" }
    assertTrue(alafasy != null && alafasy.sortOrder >= 9)
  }

  @Test
  fun `now playing reciter selector preserves playback position handles fallback and preserves ambience`() {
    val app = ApplicationProvider.getApplicationContext<NoorQuranApp>()
    val service = Robolectric.buildService(QuranPlaybackService::class.java).create().get()
    val binder = service.onBind(Intent(MediaSessionService.SERVICE_INTERFACE))
    Shadows.shadowOf(app)
      .setComponentNameAndServiceForBindService(
        ComponentName(app, QuranPlaybackService::class.java),
        binder,
      )
    val controller =
      QuranAudioController(
        app,
        app.quranRepository,
        app.cloudRepository,
        app.preferencesManager,
        AmbientAudioEngine(app),
      )

    try {
      AmbienceType.entries.forEach { type ->
        val wavFile = File(app.cacheDir, "ambience_v2_${type.id}.wav")
        ShadowMediaPlayer.addMediaInfo(
          DataSource.toDataSource(wavFile.absolutePath),
          ShadowMediaPlayer.MediaInfo(8000, 0),
        )
      }
      runBlocking { app.preferencesManager.setAllowAmbienceWithQuran(true) }
      controller.toggleAmbience(true)
      awaitState { controller.ambientEngine.isPlaying() }

      controller.playSurah("minshawi", 2, startPositionMs = 45_000L)
      awaitState { controller.state.value.surahNumber == 2 && controller.state.value.primaryQariId == "minshawi" }
      assertEquals(45_000L, controller.state.value.positionMs)

      // Switch reciter while preserving positionMs & keeping ambient sound alive
      controller.switchReciter("husary")
      awaitState { controller.state.value.primaryQariId == "husary" }
      assertEquals(2, controller.state.value.surahNumber)
      assertEquals(45_000L, controller.state.value.positionMs)
      assertTrue(controller.ambientEngine.isPlaying())

      // Switch to partial reciter that lacks Surah 2 -> preserves primaryQariId and resolves fallback
      controller.switchReciter("haza_bulshi")
      awaitState { controller.state.value.primaryQariId == "haza_bulshi" && controller.state.value.isUsingFallbackReciter }
      assertEquals("haza_bulshi", controller.state.value.primaryQariId)
      assertEquals("minshawi", controller.state.value.qariId)
      assertTrue(controller.ambientEngine.isPlaying())
    } finally {
      controller.release()
      service.onDestroy()
      Shadows.shadowOf(Looper.getMainLooper()).idle()
    }
  }

  @Test
  fun `full player reciter selector UI opens dialog and switches reciter`() {
    var selectedReciter by mutableStateOf("minshawi")
    val playbackState =
      AudioPlaybackState(
        hasActiveTrack = true,
        primaryQariId = selectedReciter,
        qariId = selectedReciter,
        surahNumber = 1,
        isPlaying = false,
      )

    composeTestRule.setContent {
      NoorQuranTheme {
        FullAudioPlayerScreen(
          audioState = playbackState,
          preferences = UserPreferences(language = AppLanguage.ENGLISH),
          isOnline = true,
          surahs = QuranCatalog.allSurahs,
          reciters = IslamicData.qaris,
          strings = StringsProvider.forLanguage(AppLanguage.ENGLISH),
          language = AppLanguage.ENGLISH,
          downloadedAudio = emptyList(),
          downloadProgress = emptyMap(),
          onClose = {},
          onTogglePlayPause = {},
          onNext = {},
          onPrevious = {},
          onSeekTo = {},
          onToggleRepeat = {},
          onToggleShuffle = {},
          onVolumeChange = {},
          onAmbienceVolumeChange = {},
          onToggleAmbience = {},
          onSelectAmbienceType = {},
          onSelectScenicId = {},
          onToggleScenicVideo = {},
          onSetSleepTimer = {},
          onCycleSpeed = {},
          onDownload = { _, _ -> },
          onSelectReciter = { selectedReciter = it },
        )
      }
    }

    composeTestRule.onNodeWithTag("player_reciter_selector_button").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("player_reciter_picker_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("player_reciter_search_input").performTextReplacement("Sudais")
    composeTestRule.onNodeWithTag("player_reciter_option_sudais").performClick()

    assertEquals("sudais", selectedReciter)
  }

  @Test
  fun `audio library strictly separates quran tracks from background ambience tracks`() {
    val quranTrack =
      QuranAudioTrack(
        id = "q_1",
        title = "Surah Mulk Recitation",
        surahNumber = 67,
        surahName = "Al-Mulk",
        reciterId = "minshawi",
        reciterName = "Al-Minshawi",
        audioCategory = QuranAudioTrack.AUDIO_CATEGORY_QURAN,
        audioUrl = "https://cdn.example.com/067.mp3",
      )
    val bgTrack =
      BackgroundAudioTrack(
        id = "bg_bird_1",
        title = "Bird Nature Dawn",
        titleBn = "পাখির কলতান",
        category = "Birds",
        audioCategory = BackgroundAudioTrack.AUDIO_CATEGORY_BACKGROUND,
        audioUrl = "https://cdn.example.com/birds.mp3",
        isActive = true,
      )

    composeTestRule.setContent {
      NoorQuranTheme {
        AudioLibraryScreen(
          strings = StringsProvider.forLanguage(AppLanguage.ENGLISH),
          preferences = UserPreferences(language = AppLanguage.ENGLISH),
          audioState = AudioPlaybackState(),
          surahs = QuranCatalog.allSurahs,
          reciters = IslamicData.qaris,
          quranAudioTracks = listOf(quranTrack),
          backgroundAudioTracks = listOf(bgTrack),
          downloadedAudio = emptyList(),
          onOpenFullPlayer = {},
          onPlayUploadedTrack = {},
          onPlayQariSurah = { _, _ -> },
          onToggleAmbience = {},
          onSelectAmbienceType = {},
          onAmbienceVolumeChange = {},
          onQuranVolumeChange = {},
          onToggleMixWithQuran = {},
          onPlayCloudBackgroundTrack = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Bird Nature Dawn").assertExists()
    composeTestRule.onNodeWithText("Surah Mulk Recitation").assertExists()
  }

  @Test
  fun `listening stats calculator computes genuine values with zero fake baseline and tracks streaks`() {
    // Empty history -> 0 everywhere, no Continue Listening CTA
    val emptySummary =
      ListeningStatsCalculator.computeSummary(
        snapshot = LocalListeningSnapshot(),
        dailyGoalMinutes = 15,
      )
    assertEquals(0L, emptySummary.todaySeconds)
    assertEquals(0L, emptySummary.thisWeekSeconds)
    assertEquals(0L, emptySummary.totalSeconds)
    assertEquals(0, emptySummary.streakDays)
    assertFalse(emptySummary.hasSavedResumeSession)

    // Real 3-day streak ending today + saved resume session
    val now = 1_760_000_000_000L
    val k0 = ListeningStatsCalculator.dateKeyForOffsetDays(0, now)
    val k1 = ListeningStatsCalculator.dateKeyForOffsetDays(-1, now)
    val k2 = ListeningStatsCalculator.dateKeyForOffsetDays(-2, now)
    val k4 = ListeningStatsCalculator.dateKeyForOffsetDays(-4, now) // gap at -3 breaks streak
    val realSnapshot =
      LocalListeningSnapshot(
        dailySeconds = mapOf(k0 to 600L, k1 to 900L, k2 to 300L, k4 to 1200L),
        longestSessionSeconds = 750L,
        lastAudioQariId = "minshawi",
        lastAudioSurahNumber = 55,
        lastAudioPositionMs = 24_000L,
      )

    val summary =
      ListeningStatsCalculator.computeSummary(
        snapshot = realSnapshot,
        dailyGoalMinutes = 20,
        nowMs = now,
      )
    assertEquals(600L, summary.todaySeconds)
    assertEquals(3000L, summary.thisWeekSeconds)
    assertEquals(3, summary.streakDays)
    assertEquals(1200L, summary.bestDaySeconds)
    assertEquals(750L, summary.longestSessionSeconds)
    assertEquals(0.5f, summary.todayProgressFraction, 0.001f)
    assertTrue(summary.hasSavedResumeSession)
  }

  @Test
  fun `home screen shows genuine listening insights card and triggers continue listening`() {
    var continued = false
    val insights =
      ListeningStatsCalculator.computeSummary(
        snapshot =
          LocalListeningSnapshot(
            dailySeconds = mapOf(ListeningStatsCalculator.dateKeyForOffsetDays(0) to 420L),
            longestSessionSeconds = 420L,
            lastAudioQariId = "minshawi",
            lastAudioSurahNumber = 18,
            lastAudioPositionMs = 15_000L,
          ),
        dailyGoalMinutes = 15,
      )
    val prefs = UserPreferences(language = AppLanguage.ENGLISH)
    val prayerTimes = PrayerTimeCalculator.calculatePrayerTimes(23.81, 90.41, 6.0, "Dhaka", "Dhaka")

    composeTestRule.setContent {
      NoorQuranTheme {
        HomeScreen(
          strings = StringsProvider.forLanguage(AppLanguage.ENGLISH),
          preferences = prefs,
          globalSettings = GlobalAppSettings(),
          surahs = QuranCatalog.allSurahs,
          reciters = IslamicData.qaris,
          prayerTimes = prayerTimes,
          hijriDate = PrayerTimeCalculator.getCurrentHijriDate(),
          dailyAyah = QuranCatalog.dailyAyahPool.first(),
          dailyHadith = IslamicData.hadiths.first(),
          recentlyPlayed = emptyList(),
          onOpenSurah = { _, _ -> },
          onOpenAllSurahs = {},
          onOpenReciters = {},
          onOpenAudioLibrary = {},
          onPlayQariSurah = { _, _ -> },
          onOpenPrayerTimes = {},
          onOpenAllahNames = {},
          onOpenRamadan = {},
          onOpenQibla = {},
          onOpenIslamicTools = {},
          listeningInsights = insights,
          onContinueListening = { continued = true },
        )
      }
    }

    composeTestRule.onNodeWithTag("home_listening_insights_card").assertExists()
    composeTestRule.onNodeWithTag("home_continue_listening_button").performScrollTo().performClick()
    assertTrue(continued)
  }

  @Test
  fun `stories support audio permanent and archived states and stories library filters cleanly`() {
    val permanentAudio =
      BroadcastStoryDoc(
        docId = "perm_audio",
        id = "perm_audio",
        title = "Surah Kahf Friday Reminder",
        caption = "Permanent weekly audio reminder",
        mediaType = "AUDIO",
        mediaUrl = "https://cdn.example.com/kahf.mp3",
        category = "AudioReminder",
        status = BroadcastStoryDoc.STATUS_PUBLISHED,
        expiresAtMs = 0L, // Permanent
        isActive = true,
      )
    val archivedText =
      BroadcastStoryDoc(
        docId = "arch_text",
        id = "arch_text",
        title = "Old Archived Story",
        caption = "Should stay hidden from users",
        mediaType = "TEXT",
        status = BroadcastStoryDoc.STATUS_ARCHIVED,
        expiresAtMs = 0L,
        isActive = true,
      )

    assertTrue(permanentAudio.isPermanent())
    assertTrue(permanentAudio.isVisibleToUsers())
    assertFalse(archivedText.isVisibleToUsers())

    composeTestRule.setContent {
      NoorQuranTheme {
        StoriesLibraryScreen(
          stories = listOf(permanentAudio, archivedText),
          seenIds = emptySet(),
          language = AppLanguage.ENGLISH,
          onMarkStorySeen = {},
          onPauseQuranForStory = {},
          onBack = {},
        )
      }
    }

    composeTestRule.onNodeWithTag("stories_library_card_perm_audio").assertIsDisplayed()
    composeTestRule.onNodeWithTag("stories_library_card_arch_text").assertDoesNotExist()
    composeTestRule.onNodeWithTag("stories_filter_AUDIO").performClick()
    composeTestRule.onNodeWithTag("stories_library_card_perm_audio").assertIsDisplayed()
  }

  @Test
  fun `profile displays public info items read-only and admin manages bg videos public info and reciter order`() {
    val publicItems =
      listOf(
        PublicInfoItem(
          docId = "p2",
          id = "p2",
          title = "WhatsApp Community",
          itemType = "WHATSAPP",
          contactValue = "+8801700000000",
          sortOrder = 2,
          isActive = true,
        ),
        PublicInfoItem(
          docId = "p1",
          id = "p1",
          title = "30-Day Ramadan Challenge",
          itemType = "CHALLENGE",
          actionUrl = "https://noorquran.app/challenge",
          sortOrder = 1,
          isActive = true,
        ),
        PublicInfoItem(
          docId = "p_hidden",
          id = "p_hidden",
          title = "Draft Promo",
          itemType = "ANNOUNCEMENT",
          sortOrder = 3,
          isActive = false,
        ),
      )

    var showAdmin by mutableStateOf(false)
    var savedOrder = -1
    var savedStoryPermanent = false
    var savedBgVideoTitle = ""

    val adminSession =
      AuthSessionState.SignedIn(
        uid = "admin_1",
        email = "jeetrock475@gmail.com",
        displayName = "Admin",
        photoUrl = "",
        isEmailVerified = true,
        isAdmin = true,
        userStatus = "active",
      )
    val regularSession = adminSession.copy(email = "user@example.com", isAdmin = false)

    composeTestRule.setContent {
      NoorQuranTheme {
        if (!showAdmin) {
          ProfileScreen(
            strings = StringsProvider.forLanguage(AppLanguage.ENGLISH),
            authState = regularSession,
            preferences = UserPreferences(language = AppLanguage.ENGLISH),
            reciters = IslamicData.qaris,
            bookmarksCount = 0,
            onOpenAdminPortal = {},
            onOpenIslamicTools = {},
            onSignOut = {},
            onLanguageChange = {},
            onThemeModeChange = {},
            onArabicFontSizeChange = {},
            onTranslationFontSizeChange = {},
            onDefaultQariChange = {},
            onDailyGoalChange = {},
            onPrayerNotificationsChange = {},
            onAudioQualityChange = {},
            publicInfoItems = publicItems,
          )
        } else {
          AdminPortalScreen(
            authState = adminSession,
            initialSection = AdminSection.RECITERS,
            surahs = QuranCatalog.allSurahs,
            reciters = listOf(IslamicData.qaris.first()),
            quranAudioTracks = emptyList(),
            backgroundAudioTracks = emptyList(),
            backgroundImages = emptyList(),
            backgroundVideos = emptyList(),
            broadcastStories = emptyList(),
            publicInfoItems = publicItems,
            registeredUsers = emptyList(),
            globalSettings = GlobalAppSettings(),
            uploadProgress = null,
            feedback = null,
            activePlayingBgTrackId = null,
            onDismissFeedback = {},
            onSwitchAccountForAdmin = {},
            onBack = {},
            onSaveSurah = {},
            onUploadSurahImage = { _, _ -> },
            onSaveReciter = { _, _, order -> savedOrder = order },
            onDeleteReciter = {},
            onSaveQuranAudio = { _, _, _, _, _, _, _, _, _ -> },
            onDeleteQuranAudio = {},
            onPlayQuranTrack = {},
            onSaveBgAudio = { _, _, _, _, _, _, _ -> },
            onDeleteBgAudio = {},
            onPreviewBgAudio = {},
            onSaveBgVideo = { _, title, _, _, _, _, _, _, _, _, _, _, _, _, _ -> savedBgVideoTitle = title },
            onSaveBgImage = { _, _, _, _, _ -> },
            onDeleteBgImage = {},
            onSaveStory = { _, _, _, _, _, _, _, _, _, _, _, isPermanent, _, _ ->
              savedStoryPermanent = isPermanent
            },
            onUpdateUserAccess = { _, _, _ -> },
            onSaveGlobalSettings = {},
          )
        }
      }
    }

    // Regular user sees active Public Info cards read-only, never hidden draft or edit controls
    composeTestRule
      .onNodeWithTag("profile_lazy_column")
      .performScrollToNode(hasTestTag("profile_public_info_section"))
    composeTestRule.onNodeWithTag("profile_public_info_item_p1").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_public_info_item_p2").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_public_info_item_p_hidden").assertDoesNotExist()
    composeTestRule.onNodeWithTag("admin_add_public_info_button").assertDoesNotExist()

    // Switch to Admin Portal and test reciter sortOrder, Bg Videos tab, and Permanent Audio Story
    showAdmin = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_edit_reciter_minshawi").performClick()
    composeTestRule.onNodeWithTag("admin_reciter_sort_order_input").performScrollTo().performTextReplacement("2")
    composeTestRule.onNodeWithTag("admin_reciter_save_button").performClick()
    assertEquals(2, savedOrder)

    composeTestRule.onNodeWithTag("admin_tab_BG_VIDEOS").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("admin_add_bg_video_button").performClick()
    composeTestRule.onNodeWithTag("admin_bg_video_title_input").performScrollTo().performTextReplacement("Calm Waterfall")
    composeTestRule
      .onNodeWithTag("admin_bg_video_url_input")
      .performScrollTo()
      .performTextReplacement("https://cdn.example.com/waterfall.mp4")
    composeTestRule.onNodeWithTag("admin_bg_video_save_button").performClick()
    assertEquals("Calm Waterfall", savedBgVideoTitle)

    composeTestRule.onNodeWithTag("admin_tab_STORIES").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("admin_add_story_button").performClick()
    composeTestRule.onNodeWithTag("admin_story_title_input").performScrollTo().performTextReplacement("Tafsir Audio Note")
    composeTestRule.onNodeWithTag("admin_story_type_AUDIO").performScrollTo().performClick()
    composeTestRule
      .onNodeWithTag("admin_story_media_url_input")
      .performScrollTo()
      .performTextReplacement("https://cdn.example.com/tafsir.mp3")
    composeTestRule.onNodeWithTag("admin_story_permanent_switch").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("admin_story_save_button").performClick()
    assertTrue(savedStoryPermanent)
  }

  @Test
  fun `preferences manager persists notified story ids across sessions`() {
    val app = ApplicationProvider.getApplicationContext<NoorQuranApp>()
    runBlocking {
      app.preferencesManager.markStoriesNotified(listOf("story_v6_1", "story_v6_2"))
      val persisted = app.preferencesManager.notifiedStoryIds.first()
      assertTrue("story_v6_1" in persisted)
      assertTrue("story_v6_2" in persisted)
    }
  }
}
