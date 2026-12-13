package com.example

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.firebase.AuthSessionState
import com.example.data.local.IslamicData
import com.example.model.AppLanguage
import com.example.model.BroadcastStoryDoc
import com.example.model.StoryEpisodeDoc
import com.example.model.StorySeriesDoc
import com.example.ui.components.UnifiedMiniPlayer
import com.example.ui.localization.StringsProvider
import com.example.ui.screens.AllahNamesScreen
import com.example.ui.screens.AudioLibraryScreen
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.DuasScreen
import com.example.ui.screens.FullAudioPlayerScreen
import com.example.ui.screens.HijriCalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IslamicToolDestination
import com.example.ui.screens.IslamicToolsHubScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QiblaCompassScreen
import com.example.ui.screens.QuranListScreen
import com.example.ui.screens.RamadanScreen
import com.example.ui.screens.RecitersScreen
import com.example.ui.screens.StoriesLibraryScreen
import com.example.ui.screens.StoryEpisodePlayerScreen
import com.example.ui.screens.StorySeriesDetailScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.screens.ThemeSelectionScreen
import com.example.ui.screens.admin.AdminPortalScreen
import com.example.ui.screens.admin.AdminSection
import com.example.ui.theme.LocalIslamicPalette
import com.example.ui.theme.NoorQuranTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute

@Serializable data object QuranRoute

@Serializable data object RecitersRoute

@Serializable data object AudioRoute

@Serializable data object ProfileRoute

@Serializable data object IslamicToolsHubRoute

@Serializable data object ThemeGalleryRoute

@Serializable data object PlaylistsRoute

@Serializable data object OnboardingRoute

@Serializable data object StoriesLibraryRoute

@Serializable data class StorySeriesDetailRoute(val seriesId: String)

@Serializable data class SurahReaderRoute(val surahNumber: Int, val initialAyah: Int = 1)

@Serializable data class IslamicToolRoute(val toolName: String)

@Serializable data class AdminPortalRoute(val initialSection: String = "OVERVIEW")

private data class TopNavItem(
  val route: Any,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
)

private const val BROADCAST_CHANNEL_ID = "noor_broadcast_stories"
private const val PODCAST_CHANNEL_ID = "noor_audio_episodes"

private fun postPodcastNotificationIfPermitted(
  context: Context,
  title: String,
  body: String,
  notificationKey: String,
) {
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    val granted =
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    if (!granted) return
  }
  runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      if (mgr?.getNotificationChannel(PODCAST_CHANNEL_ID) == null) {
        mgr?.createNotificationChannel(
          NotificationChannel(
            PODCAST_CHANNEL_ID,
            "Audio Stories & New Episodes",
            NotificationManager.IMPORTANCE_DEFAULT,
          )
        )
      }
    }
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pending =
      PendingIntent.getActivity(
        context,
        notificationKey.hashCode(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val builder =
      NotificationCompat.Builder(context, PODCAST_CHANNEL_ID)
        .setSmallIcon(R.drawable.noor_quran_icon)
        .setContentTitle(title)
        .setContentText(body)
        .setAutoCancel(true)
        .setContentIntent(pending)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
    NotificationManagerCompat.from(context).notify(notificationKey.hashCode(), builder.build())
  }
}

private fun postStoryNotificationIfPermitted(context: Context, story: BroadcastStoryDoc) {
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    val granted =
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    if (!granted) return
  }
  runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      if (mgr?.getNotificationChannel(BROADCAST_CHANNEL_ID) == null) {
        mgr?.createNotificationChannel(
          NotificationChannel(
            BROADCAST_CHANNEL_ID,
            "Islamic Stories & Announcements",
            NotificationManager.IMPORTANCE_DEFAULT,
          )
        )
      }
    }
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val sid = story.resolvedId()
    val pending =
      PendingIntent.getActivity(
        context,
        sid.hashCode(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val builder =
      NotificationCompat.Builder(context, BROADCAST_CHANNEL_ID)
        .setSmallIcon(R.drawable.noor_quran_icon)
        .setContentTitle(story.title.ifBlank { "Noor Quran Update" })
        .setContentText(story.caption.ifBlank { "Tap to view the new story" })
        .setAutoCancel(true)
        .setContentIntent(pending)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
    NotificationManagerCompat.from(context).notify(sid.hashCode(), builder.build())
  }
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { NoorQuranRootApp() }
  }
}

@Composable
fun NoorQuranRootApp(mainViewModel: MainViewModel = viewModel()) {
  val context = LocalContext.current
  val authState by mainViewModel.authState.collectAsStateWithLifecycle()
  val authBusy by mainViewModel.authBusy.collectAsStateWithLifecycle()
  val authError by mainViewModel.authError.collectAsStateWithLifecycle()
  val isOnline by mainViewModel.isOnline.collectAsStateWithLifecycle()

  val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
  val globalSettings by mainViewModel.globalAppSettings.collectAsStateWithLifecycle()
  val surahs by mainViewModel.surahs.collectAsStateWithLifecycle()
  val reciters by mainViewModel.reciters.collectAsStateWithLifecycle()
  val quranAudioTracks by mainViewModel.quranAudioTracks.collectAsStateWithLifecycle()
  val backgroundAudioTracks by mainViewModel.backgroundAudioTracks.collectAsStateWithLifecycle()
  val backgroundImages by mainViewModel.backgroundImages.collectAsStateWithLifecycle()
  val backgroundVideos by mainViewModel.backgroundVideos.collectAsStateWithLifecycle()
  val publicInfoItems by mainViewModel.publicInfoItems.collectAsStateWithLifecycle()
  val broadcastStories by mainViewModel.broadcastStories.collectAsStateWithLifecycle()
  val storySeries by mainViewModel.storySeries.collectAsStateWithLifecycle()
  val storyEpisodes by mainViewModel.storyEpisodes.collectAsStateWithLifecycle()
  val storyProgressMap by mainViewModel.storyProgressMap.collectAsStateWithLifecycle()
  val downloadedEpisodePaths by mainViewModel.downloadedEpisodePaths.collectAsStateWithLifecycle()
  val episodeDownloadProgress by mainViewModel.episodeDownloadProgress.collectAsStateWithLifecycle()
  val activeBroadcastStories by mainViewModel.activeBroadcastStories.collectAsStateWithLifecycle()
  val seenStoryIds by mainViewModel.seenStoryIds.collectAsStateWithLifecycle()
  val notifiedStoryIds by mainViewModel.notifiedStoryIds.collectAsStateWithLifecycle()
  val notifiedSeriesIds by mainViewModel.notifiedSeriesIds.collectAsStateWithLifecycle()
  val notifiedEpisodeIds by mainViewModel.notifiedEpisodeIds.collectAsStateWithLifecycle()
  val listeningInsights by mainViewModel.listeningInsights.collectAsStateWithLifecycle()
  val registeredUsers by mainViewModel.registeredUsers.collectAsStateWithLifecycle()
  val uploadProgress by mainViewModel.uploadProgress.collectAsStateWithLifecycle()
  val adminFeedback by mainViewModel.adminFeedback.collectAsStateWithLifecycle()

  val audioState by mainViewModel.audioState.collectAsStateWithLifecycle()
  val storyPlaybackState by mainViewModel.storyPlaybackState.collectAsStateWithLifecycle()
  val recorderState by mainViewModel.recorderState.collectAsStateWithLifecycle()
  val activeMiniPlayerMode by mainViewModel.activeMiniPlayerMode.collectAsStateWithLifecycle()
  val bookmarks by mainViewModel.bookmarks.collectAsStateWithLifecycle()
  val readingHistory by mainViewModel.readingHistory.collectAsStateWithLifecycle()
  val downloadedAudio by mainViewModel.downloadedAudio.collectAsStateWithLifecycle()
  val recentlyPlayed by mainViewModel.recentlyPlayed.collectAsStateWithLifecycle()
  val downloadProgress by mainViewModel.downloadProgress.collectAsStateWithLifecycle()
  val storageStats by mainViewModel.storageStats.collectAsStateWithLifecycle()
  val verseSearchResults by mainViewModel.verseSearchResults.collectAsStateWithLifecycle()
  val isSearchingVerses by mainViewModel.isSearchingVerses.collectAsStateWithLifecycle()

  val strings = remember(preferences.language) { StringsProvider.forLanguage(preferences.language) }
  val prayerTimes = remember(preferences) { mainViewModel.computePrayerTimes(preferences) }
  val hijriDate = mainViewModel.hijriDate
  var showFullPlayer by rememberSaveable { mutableStateOf(false) }
  var showFullStoryPlayer by rememberSaveable { mutableStateOf(false) }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  LaunchedEffect(Unit) {
    mainViewModel.attemptAutoSignInOnStart()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  LaunchedEffect(
    activeBroadcastStories,
    seenStoryIds,
    notifiedStoryIds,
    preferences.broadcastNotificationsEnabled,
  ) {
    if (!preferences.broadcastNotificationsEnabled) return@LaunchedEffect
    val newlyArrived =
      activeBroadcastStories.filter { story ->
        val sid = story.resolvedId()
        sid !in seenStoryIds && sid !in notifiedStoryIds
      }
    if (newlyArrived.isNotEmpty()) {
      newlyArrived.take(2).forEach { story -> postStoryNotificationIfPermitted(context, story) }
      mainViewModel.markStoriesNotified(newlyArrived.map { it.resolvedId() })
    }
  }

  LaunchedEffect(
    storySeries,
    storyEpisodes,
    notifiedSeriesIds,
    notifiedEpisodeIds,
    preferences.episodeNotificationsEnabled,
  ) {
    if (!preferences.episodeNotificationsEnabled) return@LaunchedEffect
    val nowMs = System.currentTimeMillis()
    val visibleSeries = storySeries.filter { it.isVisibleToUsers() }
    val newSeries = visibleSeries.filter { it.resolvedId() !in notifiedSeriesIds }
    if (newSeries.isNotEmpty()) {
      newSeries.take(2).forEach { ser ->
        postPodcastNotificationIfPermitted(
          context = context,
          title = "New Story Series: ${ser.title}",
          body = ser.creatorName.ifBlank { "Listen now in Audio Stories" },
          notificationKey = "ser_${ser.resolvedId()}",
        )
      }
      mainViewModel.markSeriesNotified(newSeries.map { it.resolvedId() })
    }

    val visibleEpisodes = storyEpisodes.filter { it.isVisibleToUsers(nowMs) }
    val newEpisodes = visibleEpisodes.filter { it.resolvedId() !in notifiedEpisodeIds }
    if (newEpisodes.isNotEmpty()) {
      newEpisodes.take(2).forEach { ep ->
        val parentTitle = visibleSeries.firstOrNull { it.resolvedId() == ep.seriesId }?.title ?: "Audio Story"
        postPodcastNotificationIfPermitted(
          context = context,
          title = "New Episode: ${ep.title}",
          body = "$parentTitle • Episode #${ep.episodeNumber}",
          notificationKey = "ep_${ep.resolvedId()}",
        )
      }
      mainViewModel.markEpisodesNotified(newEpisodes.map { it.resolvedId() })
    }
  }

  NoorQuranTheme(themeMode = preferences.themeMode) {
    when (val session = authState) {
      AuthSessionState.Loading -> {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = strings.appTitle,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
        }
      }

      AuthSessionState.SignedOut -> {
        AuthGateScreen(
          strings = strings,
          isBusy = authBusy,
          errorMessage = authError,
          onSignInWithGoogle = { ctx -> mainViewModel.signInWithGoogle(ctx) },
          onContinueOffline = { mainViewModel.continueOffline() },
        )
      }

      is AuthSessionState.SignedIn,
      is AuthSessionState.OfflineGuest -> {
        val signedInSession = session as? AuthSessionState.SignedIn
        val isAdmin = signedInSession?.isAdmin == true
        if (signedInSession != null && signedInSession.userStatus == "disabled" && !isAdmin) {
          DisabledAccountScreen(
            email = signedInSession.email,
            onSignOut = { mainViewModel.signOut() },
          )
        } else {
          val navController = rememberNavController()
          val backStackEntry by navController.currentBackStackEntryAsState()
          val currentDest = backStackEntry?.destination

          val topLevelItems =
            listOf(
              TopNavItem(
                HomeRoute,
                strings.navHome,
                Icons.Filled.Home,
                Icons.Outlined.Home,
                "nav_home",
              ),
              TopNavItem(
                QuranRoute,
                strings.navQuran,
                Icons.AutoMirrored.Filled.MenuBook,
                Icons.AutoMirrored.Outlined.MenuBook,
                "nav_quran",
              ),
              TopNavItem(
                RecitersRoute,
                strings.navQari,
                Icons.Filled.RecordVoiceOver,
                Icons.Outlined.RecordVoiceOver,
                "nav_qari",
              ),
              TopNavItem(
                AudioRoute,
                strings.navAudio,
                Icons.Filled.Headphones,
                Icons.Outlined.Headphones,
                "nav_audio",
              ),
              TopNavItem(
                ProfileRoute,
                strings.navProfile,
                Icons.Filled.Person,
                Icons.Outlined.Person,
                "nav_profile",
              ),
            )

          val isTopLevel =
            currentDest?.let { dest ->
              dest.hasRoute<HomeRoute>() ||
                dest.hasRoute<QuranRoute>() ||
                dest.hasRoute<RecitersRoute>() ||
                dest.hasRoute<AudioRoute>() ||
                dest.hasRoute<ProfileRoute>()
            } ?: true

          val isOnAdminScreen = currentDest?.hasRoute<AdminPortalRoute>() == true
          val isOnOnboarding = currentDest?.hasRoute<OnboardingRoute>() == true

          fun navigateTopLevel(route: Any) {
            navController.navigate(route) {
              popUpTo(navController.graph.findStartDestination().id) { saveState = true }
              launchSingleTop = true
              restoreState = true
            }
          }

          BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 700.dp

            Scaffold(
              contentWindowInsets = WindowInsets.safeDrawing,
              containerColor = MaterialTheme.colorScheme.background,
              bottomBar = {
                if (!useNavigationRail && !isOnAdminScreen && !isOnOnboarding) {
                  Column(modifier = Modifier.navigationBarsPadding()) {
                    UnifiedMiniPlayer(
                      activeMode = activeMiniPlayerMode,
                      audioState = audioState,
                      storyState = storyPlaybackState,
                      surahs = surahs,
                      reciters = reciters,
                      language = preferences.language,
                      onOpenQuranPlayer = { showFullPlayer = true },
                      onToggleQuranPlayPause = { mainViewModel.audioController.togglePlayPause() },
                      onNextQuran = { mainViewModel.audioController.playNextSurah() },
                      onOpenStoryPlayer = { showFullStoryPlayer = true },
                      onToggleStoryPlayPause = { mainViewModel.storyAudioController.togglePlayPause() },
                      onSkipStoryForward30 = { mainViewModel.storyAudioController.skipForward30() },
                    )
                    if (isTopLevel) {
                      NavigationBar {
                        topLevelItems.forEach { item ->
                          val selected = currentDest?.hasRoute(item.route::class) == true
                          NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = {
                              Icon(
                                imageVector =
                                  if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                              )
                            },
                            label = { Text(item.label, maxLines = 1) },
                            modifier = Modifier.testTag(item.tag),
                          )
                        }
                      }
                    }
                  }
                }
              },
            ) { innerPadding ->
              Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useNavigationRail && isTopLevel && !isOnAdminScreen && !isOnOnboarding) {
                  NavigationRail {
                    topLevelItems.forEach { item ->
                      val selected = currentDest?.hasRoute(item.route::class) == true
                      NavigationRailItem(
                        selected = selected,
                        onClick = { navigateTopLevel(item.route) },
                        icon = {
                          Icon(
                            imageVector =
                              if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                          )
                        },
                        label = { Text(item.label) },
                        modifier = Modifier.testTag(item.tag),
                      )
                    }
                  }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                  Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(navController = navController, startDestination = HomeRoute) {
                      composable<HomeRoute> {
                        HomeScreen(
                          strings = strings,
                          preferences = preferences,
                          globalSettings = globalSettings,
                          surahs = surahs,
                          reciters = reciters,
                          prayerTimes = prayerTimes,
                          hijriDate = hijriDate,
                          dailyAyah = mainViewModel.dailyAyah,
                          dailyHadith = mainViewModel.dailyHadith,
                          recentlyPlayed = recentlyPlayed,
                          isOnline = isOnline,
                          activeStories = activeBroadcastStories,
                          seenStoryIds = seenStoryIds,
                          onMarkStorySeen = { mainViewModel.markStorySeen(it) },
                          onOpenSurah = { surah, ayah ->
                            navController.navigate(SurahReaderRoute(surah, ayah))
                          },
                          onOpenAllSurahs = { navigateTopLevel(QuranRoute) },
                          onOpenReciters = { navigateTopLevel(RecitersRoute) },
                          onOpenAudioLibrary = { navigateTopLevel(AudioRoute) },
                          onOpenPlaylists = { navController.navigate(PlaylistsRoute) },
                          onPlayPlaylist = { playlist ->
                            mainViewModel.playPlaylist(playlist)
                            showFullPlayer = true
                          },
                          onOpenOnboarding = { navController.navigate(OnboardingRoute) },
                          onPlayQariSurah = { qariId, surah ->
                            mainViewModel.playSurah(qariId, surah)
                            showFullPlayer = true
                          },
                          onOpenPrayerTimes = {
                            navController.navigate(
                              IslamicToolRoute(IslamicToolDestination.PRAYER_TIMES.name)
                            )
                          },
                          onOpenAllahNames = {
                            navController.navigate(
                              IslamicToolRoute(IslamicToolDestination.ALLAH_NAMES.name)
                            )
                          },
                          onOpenRamadan = {
                            navController.navigate(
                              IslamicToolRoute(IslamicToolDestination.RAMADAN.name)
                            )
                          },
                          onOpenQibla = {
                            navController.navigate(
                              IslamicToolRoute(IslamicToolDestination.QIBLA.name)
                            )
                          },
                          onOpenIslamicTools = {
                            navController.navigate(IslamicToolsHubRoute)
                          },
                          listeningInsights = listeningInsights,
                          onContinueListening = {
                            mainViewModel.resumeLastAudioSession()
                            showFullPlayer = true
                          },
                          onOpenStoriesLibrary = {
                            navController.navigate(StoriesLibraryRoute)
                          },
                          onPauseQuranForStory = {
                            mainViewModel.pauseQuranForStoryPlayback()
                          },
                          storySeries = storySeries,
                          storyEpisodes = storyEpisodes,
                          onOpenStorySeries = { seriesId ->
                            navController.navigate(StorySeriesDetailRoute(seriesId))
                          },
                        )
                      }

                      composable<QuranRoute> {
                        QuranListScreen(
                          strings = strings,
                          language = preferences.language,
                          surahs = surahs,
                          bookmarks = bookmarks,
                          readingHistory = readingHistory,
                          verseSearchResults = verseSearchResults,
                          isSearchingVerses = isSearchingVerses,
                          onSearchVerses = { query ->
                            mainViewModel.searchVerses(
                              query,
                              preferBengali = preferences.language != AppLanguage.ENGLISH,
                            )
                          },
                          onOpenSurah = { surah, ayah ->
                            navController.navigate(SurahReaderRoute(surah, ayah))
                          },
                          onPlaySurah = { surahNum ->
                            val qariId =
                              reciters.firstOrNull { it.id == preferences.defaultQariId }?.id
                                ?: reciters.firstOrNull()?.id
                                ?: preferences.defaultQariId
                            mainViewModel.playSurah(qariId, surahNum)
                            showFullPlayer = true
                          },
                          onRemoveBookmark = { surah, ayah ->
                            mainViewModel.removeBookmark(surah, ayah)
                          },
                        )
                      }

                      composable<RecitersRoute> {
                        RecitersScreen(
                          strings = strings,
                          preferences = preferences,
                          reciters = reciters,
                          surahs = surahs,
                          quranAudioTracks = quranAudioTracks,
                          downloadedAudio = downloadedAudio,
                          downloadProgress = downloadProgress,
                          isAdmin = isAdmin,
                          onSelectDefaultQari = { mainViewModel.setDefaultQari(it) },
                          onToggleFavoriteQari = { mainViewModel.toggleFavoriteQari(it) },
                          onPlayQariSurah = { qariId, surah ->
                            mainViewModel.playSurah(qariId, surah)
                            showFullPlayer = true
                          },
                          onPlayUploadedTrack = { track ->
                            mainViewModel.playUploadedTrack(track)
                            showFullPlayer = true
                          },
                          onDownloadSurah = { qari, surah ->
                            mainViewModel.downloadSurahAudio(qari, surah)
                          },
                          onDeleteDownload = { qariId, surah ->
                            mainViewModel.deleteDownloadedAudio(qariId, surah)
                          },
                          onOpenAdminReciters = {
                            if (isAdmin) {
                              navController.navigate(
                                AdminPortalRoute(AdminSection.RECITERS.name)
                              )
                            }
                          },
                        )
                      }

                      composable<AudioRoute> {
                        AudioLibraryScreen(
                          strings = strings,
                          preferences = preferences,
                          audioState = audioState,
                          surahs = surahs,
                          reciters = reciters,
                          quranAudioTracks = quranAudioTracks,
                          backgroundAudioTracks = backgroundAudioTracks,
                          downloadedAudio = downloadedAudio,
                          onOpenFullPlayer = { showFullPlayer = true },
                          onPlayUploadedTrack = { track ->
                            mainViewModel.playUploadedTrack(track)
                            showFullPlayer = true
                          },
                          onPlayQariSurah = { qariId, surah ->
                            mainViewModel.playSurah(qariId, surah)
                            showFullPlayer = true
                          },
                          onToggleAmbience = { mainViewModel.toggleAmbience(it) },
                          onSelectAmbienceType = { mainViewModel.setAmbienceType(it) },
                          onAmbienceVolumeChange = { mainViewModel.setAmbienceVolume(it) },
                          onQuranVolumeChange = { mainViewModel.setQuranVolume(it) },
                          onToggleMixWithQuran = { mainViewModel.setAllowAmbienceWithQuran(it) },
                          onPlayCloudBackgroundTrack = { track ->
                            mainViewModel.playBackgroundTrack(track)
                          },
                          backgroundVideos = backgroundVideos,
                          onSelectScenicId = { mainViewModel.setSelectedScenicId(it) },
                          onScenicVideoSoundChange = { mainViewModel.setScenicVideoSoundEnabled(it) },
                          onScenicVideoVolumeChange = { mainViewModel.setScenicVideoVolume(it) },
                        )
                      }

                      composable<ProfileRoute> {
                        ProfileScreen(
                          strings = strings,
                          authState = session,
                          preferences = preferences,
                          reciters = reciters,
                          bookmarksCount = bookmarks.size,
                          storageStats = storageStats,
                          isOnline = isOnline,
                          activeSleepTimerMinutes =
                            if (audioState.sleepTimerRemainingMs > 0L)
                              ((audioState.sleepTimerRemainingMs + 59_999L) / 60_000L).toInt()
                            else 0,
                          onOpenAdminPortal = {
                            if (isAdmin) {
                              navController.navigate(
                                AdminPortalRoute(AdminSection.OVERVIEW.name)
                              )
                            }
                          },
                          onOpenIslamicTools = {
                            navController.navigate(IslamicToolsHubRoute)
                          },
                          onOpenThemeGallery = { navController.navigate(ThemeGalleryRoute) },
                          onOpenPlaylists = { navController.navigate(PlaylistsRoute) },
                          onOpenOnboarding = { navController.navigate(OnboardingRoute) },
                          onSignInWithGoogle = { ctx -> mainViewModel.signInWithGoogle(ctx) },
                          onSignOut = { mainViewModel.signOut() },
                          onUpdateDisplayName = { mainViewModel.updateUserDisplayName(it) },
                          onLanguageChange = { mainViewModel.setLanguage(it) },
                          onThemeModeChange = { mainViewModel.setThemeMode(it) },
                          onScenicVideoChange = { mainViewModel.setScenicVideoEnabled(it) },
                          onScenicVideoSoundChange = { mainViewModel.setScenicVideoSoundEnabled(it) },
                          onScenicVideoVolumeChange = { mainViewModel.setScenicVideoVolume(it) },
                          onArabicFontSizeChange = { mainViewModel.setArabicFontSize(it) },
                          onTranslationFontSizeChange = {
                            mainViewModel.setTranslationFontSize(it)
                          },
                          onShowTafsirChange = { mainViewModel.setShowTafsir(it) },
                          onVerseSyncChange = { mainViewModel.setVerseSyncEnabled(it) },
                          onDefaultQariChange = { mainViewModel.setDefaultQari(it) },
                          onDailyGoalChange = { mainViewModel.setDailyGoal(it) },
                          onPrayerNotificationsChange = {
                            mainViewModel.setPrayerNotifications(it)
                          },
                          onBroadcastNotificationsChange = {
                            mainViewModel.setBroadcastNotifications(it)
                          },
                          onEpisodeNotificationsChange = {
                            mainViewModel.setEpisodeNotifications(it)
                          },
                          onAudioQualityChange = { mainViewModel.setAudioQualityHigh(it) },
                          onQuranVolumeChange = { mainViewModel.setQuranVolume(it) },
                          onAmbienceVolumeChange = { mainViewModel.setAmbienceVolume(it) },
                          onAllowAmbienceWithQuranChange = {
                            mainViewModel.setAllowAmbienceWithQuran(it)
                          },
                          onSleepTimerChange = { mainViewModel.setSleepTimer(it) },
                          onClearTempCache = { mainViewModel.clearTempCache() },
                          publicInfoItems = publicInfoItems,
                          onDailyListeningGoalChange = {
                            mainViewModel.setDailyListeningGoalMinutes(it)
                          },
                        )
                      }

                      composable<ThemeGalleryRoute> {
                        ThemeSelectionScreen(
                          selectedTheme = preferences.themeMode,
                          language = preferences.language,
                          onSelectTheme = { mainViewModel.setThemeMode(it) },
                          onBack = { navController.popBackStack() },
                        )
                      }

                      composable<PlaylistsRoute> {
                        PlaylistsScreen(
                          preferences = preferences,
                          onPlayPlaylist = { playlist ->
                            mainViewModel.playPlaylist(playlist)
                            showFullPlayer = true
                          },
                          onOpenSurah = { surah ->
                            navController.navigate(SurahReaderRoute(surah, 1))
                          },
                          onBack = { navController.popBackStack() },
                        )
                      }

                      composable<OnboardingRoute> {
                        BackHandler { navController.popBackStack() }
                        OnboardingScreen(
                          preferences = preferences,
                          reciters = reciters,
                          onToggleFavoriteQari = { mainViewModel.toggleFavoriteQari(it) },
                          onSelectDefaultQari = { mainViewModel.setDefaultQari(it) },
                          onToggleAmbiencePreview = { mainViewModel.toggleAmbience(it) },
                          onSelectAmbienceType = { mainViewModel.setAmbienceType(it) },
                          onToggleFavoriteAmbience = { mainViewModel.toggleFavoriteAmbience(it) },
                          onSetArabicFontSize = { mainViewModel.setArabicFontSize(it) },
                          onSetShowTafsir = { mainViewModel.setShowTafsir(it) },
                          onSetVerseSync = { mainViewModel.setVerseSyncEnabled(it) },
                          onSetAllowMixing = { mainViewModel.setAllowAmbienceWithQuran(it) },
                          onComplete = {
                            mainViewModel.completeOnboarding()
                            navController.popBackStack()
                          },
                        )
                      }

                      composable<StoriesLibraryRoute> {
                        BackHandler { navController.popBackStack() }
                        StoriesLibraryScreen(
                          stories = activeBroadcastStories,
                          seenIds = seenStoryIds,
                          language = preferences.language,
                          onMarkStorySeen = { mainViewModel.markStorySeen(it) },
                          onPauseQuranForStory = { mainViewModel.pauseQuranForStoryPlayback() },
                          onBack = { navController.popBackStack() },
                        )
                      }

                      composable<StorySeriesDetailRoute> { entry ->
                        BackHandler { navController.popBackStack() }
                        val route: StorySeriesDetailRoute = entry.toRoute()
                        val targetSeries = storySeries.firstOrNull { it.resolvedId() == route.seriesId }
                        val targetEpisodes =
                          storyEpisodes.filter { it.seriesId == route.seriesId }
                        StorySeriesDetailScreen(
                          series = targetSeries,
                          episodes = targetEpisodes,
                          storyPlaybackState = storyPlaybackState,
                          progressMap = storyProgressMap,
                          downloadedEpisodePaths = downloadedEpisodePaths,
                          downloadProgress = episodeDownloadProgress,
                          language = preferences.language,
                          onBack = { navController.popBackStack() },
                          onPlayEpisode = { episode, resumeMs ->
                            mainViewModel.playStoryEpisode(episode, resumeMs)
                            showFullStoryPlayer = true
                          },
                          onDownloadEpisode = { episode ->
                            mainViewModel.downloadStoryEpisode(episode)
                          },
                          onDeleteDownloadedEpisode = { epId ->
                            mainViewModel.deleteDownloadedStoryEpisode(epId)
                          },
                        )
                      }

                      composable<IslamicToolsHubRoute> {
                        IslamicToolsHubScreen(
                          strings = strings,
                          language = preferences.language,
                          prayerTimes = prayerTimes,
                          hijriDate = hijriDate,
                          tasbihCountToday = preferences.tasbihCountToday,
                          ramadanJuzCount = preferences.ramadanCompletedJuz.size,
                          onNavigateTool = { dest ->
                            navController.navigate(IslamicToolRoute(dest.name))
                          },
                          onBack = { navController.popBackStack() },
                        )
                      }

                      composable<AdminPortalRoute> { entry ->
                        if (signedInSession == null || !signedInSession.isAdmin) {
                          LaunchedEffect(Unit) { navController.popBackStack() }
                          return@composable
                        }
                        val route: AdminPortalRoute = entry.toRoute()
                        val startSection =
                          AdminSection.entries.firstOrNull { it.name == route.initialSection }
                            ?: AdminSection.OVERVIEW

                        AdminPortalScreen(
                          authState = signedInSession,
                          initialSection = startSection,
                          surahs = surahs,
                          reciters = reciters,
                          quranAudioTracks = quranAudioTracks,
                          backgroundAudioTracks = backgroundAudioTracks,
                          backgroundImages = backgroundImages,
                          backgroundVideos = backgroundVideos,
                          broadcastStories = broadcastStories,
                          storySeries = storySeries,
                          storyEpisodes = storyEpisodes,
                          recorderState = recorderState,
                          publicInfoItems = publicInfoItems,
                          registeredUsers = registeredUsers,
                          globalSettings = globalSettings,
                          uploadProgress = uploadProgress,
                          feedback = adminFeedback,
                          activePlayingBgTrackId = audioState.activeBackgroundTrackId,
                          onDismissFeedback = { mainViewModel.clearAdminFeedback() },
                          onSwitchAccountForAdmin = { ctx ->
                            mainViewModel.signInWithGoogle(ctx)
                          },
                          onBack = { navController.popBackStack() },
                          onSaveSurah = { mainViewModel.saveSurahMetadata(it) },
                          onUploadSurahImage = { surah, uri ->
                            mainViewModel.uploadAndAssignSurahImage(surah, uri)
                          },
                          onSaveReciter = { qari, photoUri, sortOrder ->
                            mainViewModel.saveReciter(qari, photoUri, sortOrder)
                          },
                          onDeleteReciter = { mainViewModel.deleteReciter(it) },
                          onSaveQuranAudio = {
                            id,
                            title,
                            surahNum,
                            surahName,
                            reciterId,
                            reciterName,
                            type,
                            audioUri,
                            url ->
                            mainViewModel.uploadAndSaveQuranAudio(
                              existingId = id,
                              title = title,
                              surahNumber = surahNum,
                              surahName = surahName,
                              reciterId = reciterId,
                              reciterName = reciterName,
                              audioType = type,
                              audioUri = audioUri,
                              manualAudioUrl = url,
                            )
                          },
                          onDeleteQuranAudio = { mainViewModel.deleteQuranAudio(it) },
                          onPlayQuranTrack = { track ->
                            mainViewModel.playUploadedTrack(track)
                            showFullPlayer = true
                          },
                          onSaveBgAudio = { id, title, titleBn, cat, audioUri, url, active ->
                            mainViewModel.uploadAndSaveBackgroundAudio(
                              existingId = id,
                              title = title,
                              titleBn = titleBn,
                              category = cat,
                              audioUri = audioUri,
                              manualAudioUrl = url,
                              isActive = active,
                            )
                          },
                          onDeleteBgAudio = { mainViewModel.deleteBackgroundAudio(it) },
                          onPreviewBgAudio = { mainViewModel.playBackgroundTrack(it) },
                          onSaveBgVideo = {
                            id,
                            title,
                            titleBn,
                            desc,
                            cat,
                            ambId,
                            videoUri,
                            videoUrl,
                            thumbUri,
                            thumbUrl,
                            active,
                            order,
                            hasAudio,
                            defaultMuted,
                            defaultVolume ->
                            mainViewModel.uploadAndSaveBackgroundVideo(
                              existingId = id,
                              title = title,
                              titleBn = titleBn,
                              description = desc,
                              category = cat,
                              suggestedAmbienceId = ambId,
                              videoUri = videoUri,
                              manualVideoUrl = videoUrl,
                              thumbUri = thumbUri,
                              manualThumbUrl = thumbUrl,
                              isActive = active,
                              sortOrder = order,
                              hasAudio = hasAudio,
                              defaultMuted = defaultMuted,
                              defaultVolume = defaultVolume,
                            )
                          },
                          onDeleteBgVideo = { mainViewModel.deleteBackgroundVideo(it) },
                          onSaveBgImage = { id, title, surahNum, imageUri, url ->
                            mainViewModel.uploadAndSaveBackgroundImage(
                              existingId = id,
                              title = title,
                              assignedSurahNumber = surahNum,
                              imageUri = imageUri,
                              manualImageUrl = url,
                            )
                          },
                          onDeleteBgImage = { mainViewModel.deleteBackgroundImage(it) },
                          onSaveStory = {
                            id,
                            title,
                            caption,
                            contentKind,
                            articleBody,
                            mediaType,
                            uri,
                            url,
                            accentHex,
                            category,
                            status,
                            isPermanent,
                            durationHours,
                            isActive ->
                            mainViewModel.uploadAndSaveBroadcastStory(
                              existingId = id,
                              title = title,
                              caption = caption,
                              contentKind = contentKind,
                              articleBody = articleBody,
                              mediaType = mediaType,
                              mediaUri = uri,
                              manualMediaUrl = url,
                              accentHex = accentHex,
                              category = category,
                              status = status,
                              isPermanent = isPermanent,
                              durationHours = durationHours,
                              isActive = isActive,
                            )
                          },
                          onSetStoryStatus = { storyId, newStatus ->
                            mainViewModel.setStoryStatus(storyId, newStatus)
                          },
                          onDeleteStory = { mainViewModel.deleteBroadcastStory(it) },
                          onStartRecording = { mainViewModel.voiceRecorderEngine.startRecording() },
                          onPauseRecording = { mainViewModel.voiceRecorderEngine.pauseRecording() },
                          onResumeRecording = { mainViewModel.voiceRecorderEngine.resumeRecording() },
                          onStopRecording = { mainViewModel.voiceRecorderEngine.stopRecording() },
                          onToggleRecorderPreview = {
                            mainViewModel.voiceRecorderEngine.togglePreviewPlayback()
                          },
                          onDiscardRecording = {
                            mainViewModel.voiceRecorderEngine.discardRecording()
                          },
                          onSaveStorySeries = { ser, coverUri ->
                            mainViewModel.saveStorySeries(ser, coverUri)
                          },
                          onDeleteStorySeries = { mainViewModel.deleteStorySeries(it) },
                          onSaveStoryEpisode = { ep, audioUri, coverUri ->
                            mainViewModel.saveStoryEpisode(ep, audioUri, coverUri)
                          },
                          onSetEpisodeStatus = { epId, st ->
                            mainViewModel.setStoryEpisodeStatus(epId, st)
                          },
                          onDeleteStoryEpisode = { mainViewModel.deleteStoryEpisode(it) },
                          onReorderStoryEpisode = { serId, epId, moveUp ->
                            mainViewModel.reorderStoryEpisode(serId, epId, moveUp)
                          },
                          onSavePublicInfo = { mainViewModel.savePublicInfoItem(it) },
                          onDeletePublicInfo = { mainViewModel.deletePublicInfoItem(it) },
                          onMovePublicInfo = { id, moveUp ->
                            mainViewModel.movePublicInfoItem(id, moveUp)
                          },
                          onUpdateUserAccess = { user, role, status ->
                            mainViewModel.updateUserAccess(user, role, status)
                          },
                          onSaveGlobalSettings = { mainViewModel.saveGlobalAppSettings(it) },
                        )
                      }

                      composable<SurahReaderRoute> { entry ->
                        val route: SurahReaderRoute = entry.toRoute()
                        val defaultQari =
                          reciters.firstOrNull { it.id == preferences.defaultQariId }
                            ?: reciters.firstOrNull()
                            ?: IslamicData.qaris.first()

                        SurahReaderScreen(
                          surahNumber = route.surahNumber,
                          initialAyah = route.initialAyah,
                          surahs = surahs,
                          reciters = reciters,
                          strings = strings,
                          preferences = preferences,
                          bookmarks = bookmarks,
                          downloadedAudio = downloadedAudio,
                          downloadProgress = downloadProgress,
                          audioState = audioState,
                          onBack = { navController.popBackStack() },
                          onPlaySurah = { qariId, surah ->
                            mainViewModel.playSurah(qariId, surah)
                            showFullPlayer = true
                          },
                          onDownloadSurah = { surah ->
                            mainViewModel.downloadSurahAudio(defaultQari, surah)
                          },
                          onArabicFontSizeChange = { mainViewModel.setArabicFontSize(it) },
                          onTranslationFontSizeChange = {
                            mainViewModel.setTranslationFontSize(it)
                          },
                          onToggleTafsirPref = { mainViewModel.setShowTafsir(it) },
                          onToggleVerseSyncPref = { mainViewModel.setVerseSyncEnabled(it) },
                          onToggleFavoriteSurah = { mainViewModel.toggleFavoriteSurah(it) },
                        )
                      }

                      composable<IslamicToolRoute> { entry ->
                        val route: IslamicToolRoute = entry.toRoute()
                        val dest =
                          IslamicToolDestination.entries.firstOrNull { it.name == route.toolName }
                            ?: IslamicToolDestination.PRAYER_TIMES

                        when (dest) {
                          IslamicToolDestination.PRAYER_TIMES ->
                            PrayerTimesScreen(
                              strings = strings,
                              language = preferences.language,
                              prayerTimes = prayerTimes,
                              onSelectCity = { mainViewModel.selectCity(it) },
                              onUseLocationCoordinates = { lat, lon ->
                                mainViewModel.updateLocationFromCoordinates(lat, lon)
                              },
                              onBack = { navController.popBackStack() },
                            )
                          IslamicToolDestination.QIBLA ->
                            QiblaCompassScreen(
                              strings = strings,
                              language = preferences.language,
                              prayerTimes = prayerTimes,
                              onBack = { navController.popBackStack() },
                            )
                          IslamicToolDestination.ALLAH_NAMES ->
                            AllahNamesScreen(
                              strings = strings,
                              language = preferences.language,
                              onBack = { navController.popBackStack() },
                            )
                          IslamicToolDestination.DUAS ->
                            DuasScreen(
                              strings = strings,
                              language = preferences.language,
                              onBack = { navController.popBackStack() },
                            )
                          IslamicToolDestination.TASBIH ->
                            TasbihScreen(
                              strings = strings,
                              language = preferences.language,
                              todayTotal = preferences.tasbihCountToday,
                              onIncrementDailyTotal = { mainViewModel.incrementTasbih() },
                              onBack = { navController.popBackStack() },
                            )
                          IslamicToolDestination.HIJRI_CALENDAR ->
                            HijriCalendarScreen(
                              strings = strings,
                              language = preferences.language,
                              hijriDate = hijriDate,
                              onBack = { navController.popBackStack() },
                            )
                          IslamicToolDestination.RAMADAN ->
                            RamadanScreen(
                              strings = strings,
                              preferences = preferences,
                              prayerTimes = prayerTimes,
                              onToggleJuz = { mainViewModel.toggleRamadanJuz(it) },
                              onBack = { navController.popBackStack() },
                            )
                        }
                      }
                    }
                  }

                  if (useNavigationRail && !isOnAdminScreen && !isOnOnboarding) {
                    UnifiedMiniPlayer(
                      activeMode = activeMiniPlayerMode,
                      audioState = audioState,
                      storyState = storyPlaybackState,
                      surahs = surahs,
                      reciters = reciters,
                      language = preferences.language,
                      onOpenQuranPlayer = { showFullPlayer = true },
                      onToggleQuranPlayPause = { mainViewModel.audioController.togglePlayPause() },
                      onNextQuran = { mainViewModel.audioController.playNextSurah() },
                      onOpenStoryPlayer = { showFullStoryPlayer = true },
                      onToggleStoryPlayPause = { mainViewModel.storyAudioController.togglePlayPause() },
                      onSkipStoryForward30 = { mainViewModel.storyAudioController.skipForward30() },
                    )
                  }
                }
              }
            }

            AnimatedVisibility(
              visible = showFullPlayer,
              enter = slideInVertically(initialOffsetY = { it }),
              exit = slideOutVertically(targetOffsetY = { it }),
            ) {
              BackHandler { showFullPlayer = false }
              FullAudioPlayerScreen(
                audioState = audioState,
                preferences = preferences,
                isOnline = isOnline,
                surahs = surahs,
                reciters = reciters,
                strings = strings,
                language = preferences.language,
                downloadedAudio = downloadedAudio,
                downloadProgress = downloadProgress,
                onClose = { showFullPlayer = false },
                onTogglePlayPause = { mainViewModel.audioController.togglePlayPause() },
                onNext = { mainViewModel.audioController.playNextSurah() },
                onPrevious = { mainViewModel.audioController.playPreviousSurah() },
                onSeekTo = { mainViewModel.audioController.seekTo(it) },
                onToggleRepeat = { mainViewModel.audioController.toggleRepeatMode() },
                onToggleShuffle = { mainViewModel.audioController.toggleShuffle() },
                onVolumeChange = { mainViewModel.setQuranVolume(it) },
                onAmbienceVolumeChange = { mainViewModel.setAmbienceVolume(it) },
                onToggleAmbience = { mainViewModel.toggleAmbience(it) },
                onSelectAmbienceType = { mainViewModel.setAmbienceType(it) },
                onSelectScenicId = { mainViewModel.setSelectedScenicId(it) },
                onToggleScenicVideo = { mainViewModel.setScenicVideoEnabled(it) },
                onScenicVideoSoundChange = { mainViewModel.setScenicVideoSoundEnabled(it) },
                onScenicVideoVolumeChange = { mainViewModel.setScenicVideoVolume(it) },
                onSetSleepTimer = { mainViewModel.setSleepTimer(it) },
                onCycleSpeed = { mainViewModel.audioController.cyclePlaybackSpeed() },
                onDownload = { qari, surah -> mainViewModel.downloadSurahAudio(qari, surah) },
                backgroundAudioTracks = backgroundAudioTracks,
                backgroundVideos = backgroundVideos,
                onSelectReciter = { mainViewModel.switchReciterInPlayer(it) },
                onPlayCloudBackgroundTrack = { mainViewModel.playBackgroundTrack(it) },
              )
            }

            AnimatedVisibility(
              visible = showFullStoryPlayer && storyPlaybackState.hasActiveEpisode,
              enter = slideInVertically(initialOffsetY = { it }),
              exit = slideOutVertically(targetOffsetY = { it }),
            ) {
              BackHandler { showFullStoryPlayer = false }
              val currentEp =
                storyEpisodes.firstOrNull { it.resolvedId() == storyPlaybackState.episodeId }
              StoryEpisodePlayerScreen(
                storyState = storyPlaybackState,
                isDownloaded = downloadedEpisodePaths.containsKey(storyPlaybackState.episodeId),
                downloadProgress = episodeDownloadProgress[storyPlaybackState.episodeId],
                language = preferences.language,
                onClose = { showFullStoryPlayer = false },
                onTogglePlayPause = { mainViewModel.storyAudioController.togglePlayPause() },
                onSeekTo = { mainViewModel.storyAudioController.seekTo(it) },
                onSkipBackward15 = { mainViewModel.storyAudioController.skipBackward15() },
                onSkipForward30 = { mainViewModel.storyAudioController.skipForward30() },
                onPreviousEpisode = { mainViewModel.storyAudioController.playPreviousEpisode() },
                onNextEpisode = { mainViewModel.storyAudioController.playNextEpisode() },
                onCycleSpeed = { mainViewModel.storyAudioController.cyclePlaybackSpeed() },
                onDownloadCurrent = {
                  if (currentEp != null) mainViewModel.downloadStoryEpisode(currentEp)
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DisabledAccountScreen(
  email: String,
  onSignOut: () -> Unit,
) {
  val palette = LocalIslamicPalette.current
  Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
    Card(
      modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, palette.cardBorder),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          Icons.Filled.Block,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(48.dp),
        )
        Text(
          text = "Account Access Disabled",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Your account ($email) has been disabled by an administrator.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Button(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp)) {
          Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Sign Out")
        }
      }
    }
  }
}
