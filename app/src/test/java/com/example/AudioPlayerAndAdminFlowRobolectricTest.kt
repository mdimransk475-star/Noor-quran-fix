package com.example

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
import com.example.model.AppThemeMode
import java.io.File
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource
import com.example.model.BroadcastStoryDoc
import com.example.model.GlobalAppSettings
import com.example.model.QuranAudioTrack
import com.example.model.UserPreferences
import com.example.ui.components.BroadcastStoriesStrip
import com.example.ui.localization.StringsProvider
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.FullAudioPlayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ThemeSelectionScreen
import com.example.ui.screens.admin.AdminPortalScreen
import com.example.ui.screens.admin.AdminSection
import com.example.ui.theme.NoorQuranTheme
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class AudioPlayerAndAdminFlowRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `full audio player handles play pause resume next previous mixing panel and error banner`() {
    var playbackState by
      mutableStateOf(
        AudioPlaybackState(
          hasActiveTrack = true,
          qariId = "alafasy",
          surahNumber = 1,
          isPlaying = false,
          durationMs = 60_000L,
          positionMs = 15_000L,
        )
      )
    var prefs by mutableStateOf(UserPreferences(language = AppLanguage.ENGLISH))

    composeTestRule.setContent {
      NoorQuranTheme {
        FullAudioPlayerScreen(
          audioState = playbackState,
          preferences = prefs,
          isOnline = true,
          surahs = QuranCatalog.allSurahs,
          reciters = IslamicData.qaris,
          strings = StringsProvider.forLanguage(AppLanguage.ENGLISH),
          language = AppLanguage.ENGLISH,
          downloadedAudio = emptyList(),
          downloadProgress = emptyMap(),
          onClose = {},
          onTogglePlayPause = { playbackState = playbackState.copy(isPlaying = !playbackState.isPlaying) },
          onNext = {
            val next = if (playbackState.surahNumber >= 114) 1 else playbackState.surahNumber + 1
            playbackState = playbackState.copy(surahNumber = next, positionMs = 0L)
          },
          onPrevious = {
            val prev = if (playbackState.surahNumber <= 1) 114 else playbackState.surahNumber - 1
            playbackState = playbackState.copy(surahNumber = prev, positionMs = 0L)
          },
          onSeekTo = { pos -> playbackState = playbackState.copy(positionMs = pos) },
          onToggleRepeat = {},
          onToggleShuffle = {},
          onVolumeChange = { prefs = prefs.copy(quranVolume = it) },
          onAmbienceVolumeChange = { prefs = prefs.copy(ambienceVolume = it) },
          onToggleAmbience = { enabled ->
            prefs = prefs.copy(ambienceEnabled = enabled)
          },
          onSelectAmbienceType = { prefs = prefs.copy(ambienceType = it) },
          onSelectScenicId = { prefs = prefs.copy(selectedScenicId = it) },
          onToggleScenicVideo = { prefs = prefs.copy(scenicVideoEnabled = it) },
          onSetSleepTimer = { mins ->
            playbackState = playbackState.copy(sleepTimerRemainingMs = mins * 60_000L)
          },
          onCycleSpeed = {},
          onDownload = { _, _ -> },
        )
      }
    }

    // Play
    composeTestRule
      .onNodeWithTag("player_play_pause_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    assertTrue(playbackState.isPlaying)

    // Pause
    composeTestRule.onNodeWithTag("player_play_pause_button").performClick()
    assertFalse(playbackState.isPlaying)

    // Resume
    composeTestRule.onNodeWithTag("player_play_pause_button").performClick()
    assertTrue(playbackState.isPlaying)

    // Next Surah (1 -> 2)
    composeTestRule.onNodeWithTag("player_next_button").performScrollTo().performClick()
    assertEquals(2, playbackState.surahNumber)

    // Previous Surah (2 -> 1 -> wraps to 114)
    composeTestRule.onNodeWithTag("player_prev_button").performScrollTo().performClick()
    assertEquals(1, playbackState.surahNumber)
    composeTestRule.onNodeWithTag("player_prev_button").performClick()
    assertEquals(114, playbackState.surahNumber)

    // Error state displays safely
    playbackState =
      playbackState.copy(
        isPlaying = false,
        errorMessage = "Network connection lost. Please check your internet.",
      )
    composeTestRule
      .onNodeWithText("Network connection lost. Please check your internet.")
      .performScrollTo()
      .assertIsDisplayed()
  }

  private fun awaitState(
    timeoutMs: Long = 2000L,
    predicate: () -> Boolean,
  ) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      if (predicate()) return
      Thread.sleep(25)
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
  }

  @Test
  fun `controller supports simultaneous mixing automatic hazza fallback and invalid url rejection`() {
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
      // Register local WAV paths with Robolectric ShadowMediaPlayer so MediaPlayer.prepare() succeeds
      AmbienceType.entries.forEach { type ->
        val wavFile = File(app.cacheDir, "ambience_v2_${type.id}.wav")
        ShadowMediaPlayer.addMediaInfo(
          DataSource.toDataSource(wavFile.absolutePath),
          ShadowMediaPlayer.MediaInfo(8000, 0),
        )
      }
      // Simultaneous mixing ON by default -> ambience remains active when playing Surah
      runBlocking { app.preferencesManager.setAllowAmbienceWithQuran(true) }
      controller.toggleAmbience(true)
      awaitState(timeoutMs = 5000L) { controller.ambientEngine.isPlaying() }
      assertTrue(
        "Ambient engine failed to start: ${controller.ambientEngine.errorMessage.value}",
        controller.ambientEngine.isPlaying(),
      )

      controller.playSurah("alafasy", 1)
      awaitState { controller.state.value.hasActiveTrack && controller.state.value.surahNumber == 1 }
      assertTrue(controller.state.value.hasActiveTrack)
      assertEquals(1, controller.state.value.surahNumber)
      assertTrue(controller.ambientEngine.isPlaying())
      assertNull(controller.state.value.activeBackgroundTrackId)

      // Partial reciter Hazza Al Balushi plays Surah 1 directly without fallback
      controller.playSurah("haza_bulshi", 1)
      awaitState { controller.state.value.primaryQariId == "haza_bulshi" && controller.state.value.surahNumber == 1 }
      assertEquals("haza_bulshi", controller.state.value.primaryQariId)
      assertEquals("haza_bulshi", controller.state.value.qariId)
      assertFalse(controller.state.value.isUsingFallbackReciter)

      // Next Surah (Surah 2) is unsupported by haza_bulshi -> seamlessly falls back to minshawi while preserving primaryQariId
      controller.playNextSurah()
      awaitState { controller.state.value.surahNumber == 2 && controller.state.value.isUsingFallbackReciter }
      assertEquals(2, controller.state.value.surahNumber)
      assertEquals("haza_bulshi", controller.state.value.primaryQariId)
      assertEquals("minshawi", controller.state.value.qariId)
      assertTrue(controller.state.value.isUsingFallbackReciter)

      // Stepping Previous back to Surah 1 automatically restores haza_bulshi without fallback
      controller.playPreviousSurah()
      awaitState { controller.state.value.surahNumber == 1 && !controller.state.value.isUsingFallbackReciter }
      assertEquals("haza_bulshi", controller.state.value.qariId)
      assertFalse(controller.state.value.isUsingFallbackReciter)

      // Reject Google Drive viewer link safely
      controller.playUploadedTrack(
        QuranAudioTrack(
          id = "drive_bad",
          title = "Drive Link",
          surahNumber = 2,
          surahName = "Al-Baqarah",
          reciterId = "alafasy",
          reciterName = "Mishary Rashid Alafasy",
          audioUrl = "https://drive.google.com/file/d/abc123/view",
        )
      )
      awaitState { controller.state.value.errorMessage?.contains("Google Drive") == true }
      assertFalse(controller.state.value.isPlaying)
      assertTrue(
        "Expected Google Drive rejection (fp=${android.os.Build.FINGERPRINT}), got state=${controller.state.value}",
        controller.state.value.errorMessage?.contains("Google Drive") == true,
      )

      // Reject insecure http:// link safely
      controller.playUploadedTrack(
        QuranAudioTrack(
          id = "http_bad",
          title = "HTTP Link",
          surahNumber = 2,
          surahName = "Al-Baqarah",
          reciterId = "alafasy",
          reciterName = "Mishary Rashid Alafasy",
          audioUrl = "http://example.com/002.mp3",
        )
      )
      awaitState { controller.state.value.errorMessage?.contains("http://") == true }
      assertFalse(controller.state.value.isPlaying)
      assertTrue(
        "Expected http:// rejection (fp=${android.os.Build.FINGERPRINT}, hw=${android.os.Build.HARDWARE}), got state=${controller.state.value}",
        controller.state.value.errorMessage?.contains("http://") == true,
      )

      // Custom reciter track preserves custom reciterId & metadata across playUploadedTrack
      controller.playUploadedTrack(
        QuranAudioTrack(
          id = "custom_1",
          title = "Custom Fatihah",
          surahNumber = 1,
          surahName = "Al-Fatihah",
          reciterId = "custom_qari_42",
          reciterName = "Qari Abdullah",
          audioUrl = "https://server8.mp3quran.net/afs/001.mp3",
        )
      )
      awaitState { controller.state.value.qariId == "custom_qari_42" }
      assertEquals("custom_qari_42", controller.state.value.qariId)
      assertEquals("Qari Abdullah", controller.state.value.customReciterName)
    } finally {
      controller.release()
      service.onDestroy()
      Shadows.shadowOf(Looper.getMainLooper()).idle()
    }
  }

  @Test
  fun `profile screen hides admin portal from regular and offline users while exposing it for admins`() {
    val regularUser =
      AuthSessionState.SignedIn(
        uid = "user_1",
        email = "reader@example.com",
        displayName = "Normal User",
        photoUrl = "",
        isEmailVerified = true,
        isAdmin = false,
        userStatus = "active",
      )

    var session: AuthSessionState by mutableStateOf(regularUser)

    composeTestRule.setContent {
      NoorQuranTheme {
        ProfileScreen(
          strings = StringsProvider.forLanguage(AppLanguage.ENGLISH),
          authState = session,
          preferences = UserPreferences(language = AppLanguage.ENGLISH),
          reciters = IslamicData.qaris,
          bookmarksCount = 3,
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
        )
      }
    }

    // Ordinary signed-in user must NOT see Admin Portal card
    composeTestRule.onNodeWithTag("admin_portal_card").assertDoesNotExist()

    // Offline guest must NOT see Admin Portal card
    session = AuthSessionState.OfflineGuest(displayName = "Offline Reader")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_portal_card").assertDoesNotExist()

    // Verified Admin DOES see Admin Portal card
    session = regularUser.copy(isAdmin = true, email = "jeetrock475@gmail.com")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_portal_card").assertExists()
  }

  @Test
  fun `built-in reciter deletion removes alafasy cleanly and persists tombstone offline`() {
    val app = ApplicationProvider.getApplicationContext<NoorQuranApp>()
    runBlocking {
      app.preferencesManager.markReciterDeletedLocally("alafasy", false)
      app.preferencesManager.setDefaultQari("alafasy")
      val delRes = app.cloudRepository.deleteReciter("alafasy")
      assertTrue(delRes.isSuccess)
      assertFalse(app.cloudRepository.reciters.value.any { it.id == "alafasy" })
      val prefs = app.preferencesManager.userPreferences.first()
      assertFalse(prefs.defaultQariId == "alafasy")
      // Restore clean state after test assertion
      app.preferencesManager.markReciterDeletedLocally("alafasy", false)
    }
  }

  @Test
  fun `auth gate exposes offline launch option and theme gallery renders 10 themes`() {
    var offlineClicked = false
    var selectedTheme by mutableStateOf(AppThemeMode.SYSTEM)
    var showThemes by mutableStateOf(false)

    composeTestRule.setContent {
      NoorQuranTheme(themeMode = selectedTheme) {
        if (!showThemes) {
          AuthGateScreen(
            strings = StringsProvider.forLanguage(AppLanguage.ENGLISH),
            isBusy = false,
            errorMessage = null,
            onSignInWithGoogle = {},
            onContinueOffline = { offlineClicked = true },
          )
        } else {
          ThemeSelectionScreen(
            selectedTheme = selectedTheme,
            language = AppLanguage.ENGLISH,
            onSelectTheme = { selectedTheme = it },
            onBack = {},
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("auth_continue_offline_button").performClick()
    assertTrue(offlineClicked)

    showThemes = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("theme_card_AMOLED_BLACK").performClick()
    assertEquals(AppThemeMode.AMOLED_BLACK, selectedTheme)
    composeTestRule.onNodeWithTag("theme_card_GOLD_BLACK").assertExists()
    composeTestRule.onNodeWithTag("theme_card_PURPLE_ROYAL").assertExists()
  }

  @Test
  fun `broadcast stories strip renders active story rings and fires selection`() {
    val story =
      BroadcastStoryDoc(
        docId = "s_1",
        id = "s_1",
        title = "Jumuah Reminder",
        caption = "Recite Surah Al-Kahf today",
        mediaType = "TEXT",
        accentHex = "#1E6F5C",
        createdAtMs = 1_000_000L,
        expiresAtMs = System.currentTimeMillis() + 86_400_000L,
        isActive = true,
      )
    var tappedId = ""
    composeTestRule.setContent {
      NoorQuranTheme {
        BroadcastStoriesStrip(
          stories = listOf(story),
          seenIds = emptySet(),
          sectionTitle = "Islamic Stories & Announcements",
          isBengali = false,
          onSelectStory = { tappedId = it.id },
        )
      }
    }

    composeTestRule.onNodeWithTag("story_ring_s_1").assertIsDisplayed().performClick()
    assertEquals("s_1", tappedId)
  }

  @Test
  fun `admin portal exposes image picker audio picker stories tab and associates surah audio URLs`() {
    var savedSurahNum = -1
    var savedSurahName = ""
    var savedReciterName = ""
    var savedAudioUrl = ""
    var savedUri: Uri? = null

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

    val testSurahs = QuranCatalog.allSurahs.map { it.copy(backgroundImageUrl = "") }
    val testReciters = IslamicData.qaris.map { it.copy(imageUrl = "") }

    composeTestRule.setContent {
      NoorQuranTheme {
        AdminPortalScreen(
          authState = adminSession,
          initialSection = AdminSection.RECITERS,
          surahs = testSurahs,
          reciters = testReciters,
          quranAudioTracks = emptyList(),
          backgroundAudioTracks = emptyList(),
          backgroundImages = emptyList(),
          broadcastStories = emptyList(),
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
          onSaveReciter = { _, _, _ -> },
          onDeleteReciter = {},
          onSaveQuranAudio = { _, _, surahNum, surahName, _, reciterName, _, uri, url ->
            savedSurahNum = surahNum
            savedSurahName = surahName
            savedReciterName = reciterName
            savedUri = uri
            savedAudioUrl = url
          },
          onDeleteQuranAudio = {},
          onPlayQuranTrack = {},
          onSaveBgAudio = { _, _, _, _, _, _, _ -> },
          onDeleteBgAudio = {},
          onPreviewBgAudio = {},
          onSaveBgImage = { _, _, _, _, _ -> },
          onDeleteBgImage = {},
          onUpdateUserAccess = { _, _, _ -> },
          onSaveGlobalSettings = {},
        )
      }
    }

    // Verify Add Reciter dialog exposes Gallery Photo Picker button
    composeTestRule.onNodeWithTag("admin_add_reciter_button").performClick()
    composeTestRule
      .onNodeWithTag("admin_reciter_pick_image_button")
      .assertExists()
    composeTestRule.onNodeWithText("Cancel").performClick()

    // Verify Stories Tab exists and opens Broadcast Story creator
    composeTestRule.onNodeWithTag("admin_tab_STORIES").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("admin_add_story_button").assertExists()

    // Switch to Quran Audio tab & verify file picker + HTTPS validation + metadata association
    composeTestRule.onNodeWithTag("admin_tab_QURAN_AUDIO").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("admin_upload_quran_audio_button").performClick()

    composeTestRule
      .onNodeWithTag("admin_audio_pick_file_button")
      .assertExists()

    composeTestRule.onNodeWithTag("admin_audio_surah_number_input").performTextReplacement("2")
    composeTestRule
      .onNodeWithTag("admin_audio_url_input")
      .performTextReplacement("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
    composeTestRule.onNodeWithTag("admin_audio_save_button").performClick()
    composeTestRule.onNodeWithTag("admin_audio_url_error").assertExists()

    composeTestRule
      .onNodeWithTag("admin_audio_url_input")
      .performTextReplacement("https://server8.mp3quran.net/afs/002.mp3")
    composeTestRule.onNodeWithTag("admin_audio_save_button").performClick()

    assertEquals(2, savedSurahNum)
    assertEquals("Al-Baqarah", savedSurahName)
    assertTrue(savedReciterName.isNotBlank())
    assertEquals("https://server8.mp3quran.net/afs/002.mp3", savedAudioUrl)
    assertNull(savedUri)
  }
}
