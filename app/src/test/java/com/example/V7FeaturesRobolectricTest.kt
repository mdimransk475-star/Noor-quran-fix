package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlaybackState
import com.example.audio.StoryPlaybackState
import com.example.audio.VoiceRecorderState
import com.example.data.local.IslamicData
import com.example.data.local.QuranCatalog
import com.example.model.AppLanguage
import com.example.model.BackgroundVideoAsset
import com.example.model.BroadcastStoryDoc
import com.example.model.GlobalAppSettings
import com.example.model.ListeningInsightsSummary
import com.example.model.StoryEpisodeDoc
import com.example.model.StoryEpisodeProgress
import com.example.model.StorySeriesDoc
import com.example.model.UserPreferences
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.localization.StringsProvider
import com.example.ui.screens.AudioLibraryScreen
import com.example.ui.screens.FullAudioPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.StoriesLibraryScreen
import com.example.ui.screens.StoryEpisodePlayerScreen
import com.example.ui.screens.StorySeriesDetailScreen
import com.example.ui.screens.admin.AdminPodcastStudioTab
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AmoledCard
import com.example.ui.theme.AmoledSurface
import com.example.ui.theme.NoorQuranTheme
import com.example.utils.ImageCropUtils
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
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class V7FeaturesRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `amoled palette is pure black and geometric overlay renders cleanly without watermark`() {
    assertEquals(Color(0xFF000000), AmoledBlack)
    assertEquals(Color(0xFF090C0B), AmoledSurface)
    assertEquals(Color(0xFF121715), AmoledCard)

    composeTestRule.setContent {
      NoorQuranTheme {
        IslamicGeometricOverlay()
      }
    }
    composeTestRule.waitForIdle()
  }

  @Test
  fun `background video sound defaults and 3-way player and audio library switches work`() {
    val videoAsset =
      BackgroundVideoAsset(
        docId = "vid_rain",
        id = "vid_rain",
        title = "Rain Window",
        videoUrl = "https://cdn.example.com/rain.mp4",
        hasAudio = true,
        defaultMuted = false,
        defaultVolume = 0.7f,
        isActive = true,
      )
    assertTrue(videoAsset.hasAudio)
    assertFalse(videoAsset.defaultMuted)
    assertEquals(0.7f, videoAsset.defaultVolume, 0.001f)

    var playerVideoSoundChangedTo: Boolean? = null
    composeTestRule.setContent {
      NoorQuranTheme {
        FullAudioPlayerScreen(
          audioState =
            AudioPlaybackState(
              hasActiveTrack = true,
              primaryQariId = "minshawi",
              qariId = "minshawi",
              surahNumber = 1,
            ),
          preferences = UserPreferences(language = AppLanguage.ENGLISH, scenicVideoEnabled = true),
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
          backgroundVideos = listOf(videoAsset),
          onScenicVideoSoundChange = { playerVideoSoundChangedTo = it },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("player_video_sound_switch").performScrollTo().performClick()
    assertEquals(true, playerVideoSoundChangedTo)
  }

  @Test
  fun `audio library renders scenic video sound switch and triggers callback`() {
    var audioLibVideoSoundChanged: Boolean? = null
    composeTestRule.setContent {
      NoorQuranTheme {
        AudioLibraryScreen(
          strings = StringsProvider.forLanguage(AppLanguage.ENGLISH),
          preferences = UserPreferences(language = AppLanguage.ENGLISH),
          audioState = AudioPlaybackState(),
          surahs = QuranCatalog.allSurahs,
          reciters = IslamicData.qaris,
          quranAudioTracks = emptyList(),
          backgroundAudioTracks = emptyList(),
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
          backgroundVideos = emptyList(),
          onScenicVideoSoundChange = { audioLibVideoSoundChanged = it },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("audio_lib_video_sound_switch").performScrollTo().performClick()
    assertEquals(true, audioLibVideoSoundChanged)
  }

  @Test
  fun `zero fake podcast episodes in fresh repository and episode scheduling rules work`() {
    val app = ApplicationProvider.getApplicationContext<NoorQuranApp>()
    assertTrue(app.cloudRepository.storySeries.value.isEmpty())
    assertTrue(app.cloudRepository.storyEpisodes.value.isEmpty())

    val publishedSeries = StorySeriesDoc(id = "s1", status = StorySeriesDoc.STATUS_PUBLISHED, isActive = true)
    val draftSeries = StorySeriesDoc(id = "s2", status = StorySeriesDoc.STATUS_DRAFT, isActive = true)
    assertTrue(publishedSeries.isPublishedToUsers())
    assertFalse(draftSeries.isPublishedToUsers())

    val now = 2_000_000_000L
    val epPublished = StoryEpisodeDoc(id = "e1", status = StoryEpisodeDoc.STATUS_PUBLISHED, isActive = true)
    val epDraft = StoryEpisodeDoc(id = "e2", status = StoryEpisodeDoc.STATUS_DRAFT, isActive = true)
    val epFuture =
      StoryEpisodeDoc(
        id = "e3",
        status = StoryEpisodeDoc.STATUS_SCHEDULED,
        publishAtMs = now + 60_000L,
        isActive = true,
      )
    val epElapsed =
      StoryEpisodeDoc(
        id = "e4",
        status = StoryEpisodeDoc.STATUS_SCHEDULED,
        publishAtMs = now - 5_000L,
        isActive = true,
      )
    val epArchived = StoryEpisodeDoc(id = "e5", status = StoryEpisodeDoc.STATUS_ARCHIVED, isActive = true)

    assertTrue(epPublished.isVisibleToUsers(now))
    assertFalse(epDraft.isVisibleToUsers(now))
    assertFalse(epFuture.isVisibleToUsers(now))
    assertTrue(epFuture.isScheduledPending(now))
    assertTrue(epElapsed.isVisibleToUsers(now))
    assertFalse(epElapsed.isScheduledPending(now))
    assertFalse(epArchived.isVisibleToUsers(now))
  }

  @Test
  fun `image crop computeCropRect clamps within bounds and honors aspect zoom and pan`() {
    val centerSquare =
      ImageCropUtils.computeCropRect(
        bitmapWidth = 2000,
        bitmapHeight = 1000,
        targetAspectRatio = 1f,
        zoom = 1f,
        panX = 0f,
        panY = 0f,
        viewportWidth = 400f,
        viewportHeight = 400f,
      )
    assertEquals(1000, centerSquare.width)
    assertEquals(1000, centerSquare.height)
    assertEquals(500, centerSquare.left)
    assertEquals(0, centerSquare.top)

    val zoomedPanned =
      ImageCropUtils.computeCropRect(
        bitmapWidth = 1600,
        bitmapHeight = 1200,
        targetAspectRatio = 16f / 9f,
        zoom = 2f,
        panX = 5000f, // Extreme pan should clamp cleanly inside bitmap
        panY = -5000f,
        viewportWidth = 400f,
        viewportHeight = 400f,
      )
    assertTrue(zoomedPanned.left >= 0)
    assertTrue(zoomedPanned.top >= 0)
    assertTrue(zoomedPanned.left + zoomedPanned.width <= 1600)
    assertTrue(zoomedPanned.top + zoomedPanned.height <= 1200)
    assertTrue(zoomedPanned.width > 0 && zoomedPanned.height > 0)
  }

  @Test
  fun `stories library displays islamic stories and discussions header and rich article body`() {
    val discussion =
      BroadcastStoryDoc(
        docId = "disc_1",
        id = "disc_1",
        title = "The Virtue of Sincerity",
        caption = "Short caption",
        contentKind = BroadcastStoryDoc.KIND_DISCUSSION,
        articleBody = "Rich discussion body exploring ikhlas in daily worship.",
        mediaType = "TEXT",
        status = BroadcastStoryDoc.STATUS_PUBLISHED,
        expiresAtMs = 0L,
        isActive = true,
      )

    composeTestRule.setContent {
      NoorQuranTheme {
        StoriesLibraryScreen(
          stories = listOf(discussion),
          seenIds = emptySet(),
          language = AppLanguage.ENGLISH,
          onMarkStorySeen = {},
          onPauseQuranForStory = {},
          onBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Islamic Stories & Discussions").assertIsDisplayed()
    composeTestRule.onNodeWithTag("stories_library_card_disc_1").assertIsDisplayed()
    composeTestRule.onNodeWithText("Rich discussion body exploring ikhlas in daily worship.").assertIsDisplayed()
  }

  @Test
  fun `story series detail and episode player render episodes and handle controls`() {
    val series =
      StorySeriesDoc(
        docId = "ser_seerah",
        id = "ser_seerah",
        title = "Makkan Seerah Chronicles",
        creatorName = "Ustadh Tariq",
        category = "Seerah",
        status = StorySeriesDoc.STATUS_PUBLISHED,
        isActive = true,
      )
    val ep1 =
      StoryEpisodeDoc(
        docId = "ep_1",
        id = "ep_1",
        seriesId = "ser_seerah",
        title = "The First Revelation in Hira",
        audioUrl = "https://cdn.example.com/ep1.mp3",
        episodeNumber = 1,
        durationSec = 420,
        status = StoryEpisodeDoc.STATUS_PUBLISHED,
        isActive = true,
      )
    val futureEp =
      StoryEpisodeDoc(
        docId = "ep_future",
        id = "ep_future",
        seriesId = "ser_seerah",
        title = "Scheduled Episode Not Yet Released",
        audioUrl = "https://cdn.example.com/ep2.mp3",
        episodeNumber = 2,
        publishAtMs = System.currentTimeMillis() + 86_400_000L,
        status = StoryEpisodeDoc.STATUS_SCHEDULED,
        isActive = true,
      )

    var playedEpisodeId: String? = null
    var playToggleCount = 0
    var showPlayer by mutableStateOf(false)

    composeTestRule.setContent {
      NoorQuranTheme {
        if (!showPlayer) {
          StorySeriesDetailScreen(
            series = series,
            episodes = listOf(ep1, futureEp),
            storyPlaybackState = StoryPlaybackState(),
            progressMap =
              mapOf(
                "ep_1" to StoryEpisodeProgress(episodeId = "ep_1", seriesId = "ser_seerah", positionMs = 30_000L, durationMs = 420_000L)
              ),
            downloadedEpisodePaths = emptyMap(),
            downloadProgress = emptyMap(),
            language = AppLanguage.ENGLISH,
            onBack = {},
            onPlayEpisode = { ep, _ -> playedEpisodeId = ep.resolvedId() },
            onDownloadEpisode = {},
            onDeleteDownloadedEpisode = {},
          )
        } else {
          StoryEpisodePlayerScreen(
            storyState =
              StoryPlaybackState(
                hasActiveEpisode = true,
                seriesId = "ser_seerah",
                seriesTitle = series.title,
                creatorName = series.creatorName,
                episodeId = "ep_1",
                episodeTitle = ep1.title,
                episodeNumber = 1,
                isPlaying = true,
                positionMs = 30_000L,
                durationMs = 420_000L,
              ),
            isDownloaded = false,
            downloadProgress = null,
            language = AppLanguage.ENGLISH,
            onClose = {},
            onTogglePlayPause = { playToggleCount++ },
            onSeekTo = {},
            onSkipBackward15 = {},
            onSkipForward30 = {},
            onPreviousEpisode = {},
            onNextEpisode = {},
            onCycleSpeed = {},
            onDownloadCurrent = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("story_episode_card_ep_1").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("story_episode_card_ep_future").assertDoesNotExist()
    composeTestRule.onNodeWithTag("story_series_play_primary_button").performScrollTo().performClick()
    assertEquals("ep_1", playedEpisodeId)

    showPlayer = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("story_player_play_pause_button").performClick()
    assertEquals(1, playToggleCount)
    composeTestRule.onNodeWithTag("story_player_rewind15_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("story_player_forward30_button").assertIsDisplayed()
  }

  @Test
  fun `admin podcast studio starts empty and exposes voice recorder in add episode dialog`() {
    val series =
      StorySeriesDoc(
        docId = "ser_studio_1",
        id = "ser_studio_1",
        title = "Studio Reflections",
        status = StorySeriesDoc.STATUS_PUBLISHED,
        isActive = true,
      )
    var usePopulated by mutableStateOf(false)

    composeTestRule.setContent {
      NoorQuranTheme {
        AdminPodcastStudioTab(
          seriesList = if (usePopulated) listOf(series) else emptyList(),
          episodesList = emptyList(),
          recorderState = VoiceRecorderState(),
          onStartRecording = {},
          onPauseRecording = {},
          onResumeRecording = {},
          onStopRecording = {},
          onToggleRecorderPreview = {},
          onDiscardRecording = {},
          onSaveSeries = { _, _ -> },
          onDeleteSeries = {},
          onSaveEpisode = { _, _, _ -> },
          onSetEpisodeStatus = { _, _ -> },
          onDeleteEpisode = {},
          onReorderEpisode = { _, _, _ -> },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_podcast_empty_state").assertIsDisplayed()

    usePopulated = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_add_episode_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("admin_voice_recorder_panel").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_recorder_start_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `home screen displays audio stories carousel and analytics circular ring when series exist`() {
    val series =
      StorySeriesDoc(
        docId = "home_ser_1",
        id = "home_ser_1",
        title = "Prophetic Stories",
        creatorName = "Noor Studio",
        status = StorySeriesDoc.STATUS_PUBLISHED,
        isFeatured = true,
        isActive = true,
      )
    var openedSeriesId: String? = null
    val prayerTimes = PrayerTimeCalculator.calculatePrayerTimes(23.81, 90.41, 6.0, "Dhaka", "Dhaka")

    composeTestRule.setContent {
      NoorQuranTheme {
        HomeScreen(
          strings = StringsProvider.forLanguage(AppLanguage.ENGLISH),
          preferences = UserPreferences(language = AppLanguage.ENGLISH),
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
          listeningInsights =
            ListeningInsightsSummary(
              todaySeconds = 450L,
              dailyGoalMinutes = 15,
              thisWeekSeconds = 1200L,
              totalSeconds = 2400L,
              streakDays = 2,
            ),
          storySeries = listOf(series),
          storyEpisodes = emptyList(),
          onOpenStorySeries = { openedSeriesId = it },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("insight_circular_progress").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_audio_stories_section").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_story_series_card_home_ser_1").performScrollTo().performClick()
    assertEquals("home_ser_1", openedSeriesId)
  }
}
