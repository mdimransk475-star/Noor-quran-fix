package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlaybackState
import com.example.audio.RepeatModeState
import com.example.data.firebase.CloudContentRepository
import com.example.data.local.IslamicData
import com.example.data.local.PreferencesManager
import com.example.data.local.QuranCatalog
import com.example.model.AppLanguage
import com.example.model.QuranAudioTrack
import com.example.model.UserPreferences
import com.example.ui.localization.StringsProvider
import com.example.ui.screens.FullAudioPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.NoorQuranTheme
import com.example.utils.PrayerTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `app name matches Noor Quran and launches without crash`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Noor Quran", appName)
  }

  @Test
  fun `audio controller handles invalid audio url without crashing and sets error state`() {
    val app = ApplicationProvider.getApplicationContext<NoorQuranApp>()
    val controller = app.audioController

    // Invalid YouTube URL should safely fail validation instead of crashing ExoPlayer
    controller.playUploadedTrack(
      QuranAudioTrack(
        id = "invalid_yt",
        title = "Invalid Link",
        surahNumber = 1,
        surahName = "Al-Fatihah",
        reciterId = "alafasy",
        reciterName = "Mishary Rashid Alafasy",
        audioUrl = "https://www.youtube.com/watch?v=invalid",
      )
    )
    Thread.sleep(150)
    val state = controller.state.value
    assertTrue(state.hasActiveTrack)
    assertFalse(state.isPlaying)
    assertTrue(state.errorMessage?.contains("YouTube", ignoreCase = true) == true)

    controller.clearError()
    assertEquals(null, controller.state.value.errorMessage)
  }

  @Test
  fun `audio controller seekTo clamps within bounds cleanly`() {
    val app = ApplicationProvider.getApplicationContext<NoorQuranApp>()
    val controller = app.audioController

    controller.seekTo(-500L)
    assertEquals(0L, controller.state.value.positionMs)

    controller.seekTo(12_000L)
    assertEquals(12_000L, controller.state.value.positionMs)
  }
}
