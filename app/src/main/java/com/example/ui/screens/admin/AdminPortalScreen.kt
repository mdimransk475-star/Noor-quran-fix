package com.example.ui.screens.admin

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.audio.VoiceRecorderState
import com.example.data.firebase.AuthSessionState
import com.example.model.BackgroundAudioTrack
import com.example.model.BackgroundImageAsset
import com.example.model.BackgroundVideoAsset
import com.example.model.BroadcastStoryDoc
import com.example.model.GlobalAppSettings
import com.example.model.PublicInfoItem
import com.example.model.Qari
import com.example.model.QuranAudioTrack
import com.example.model.StoryEpisodeDoc
import com.example.model.StorySeriesDoc
import com.example.model.SurahInfo
import com.example.model.UserProfileDoc
import com.example.ui.components.ImageCropEditorDialog
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.components.QariAvatar
import com.example.ui.components.SurahArtworkImage
import com.example.ui.theme.LocalIslamicPalette
import com.example.ui.viewmodel.AdminOpFeedback
import com.example.utils.AudioUrlValidator
import com.example.utils.CropAspectPreset
import com.example.utils.UrlValidationResult

internal fun resolveUriDisplayName(context: Context, uri: Uri): String {
  val queried =
    runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
      }
    }.getOrNull()
  return queried?.takeIf { it.isNotBlank() }
    ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    ?: "Selected file"
}

enum class AdminSection(val title: String, val icon: ImageVector) {
  OVERVIEW("Overview", Icons.Filled.Dashboard),
  QURAN("Surahs", Icons.AutoMirrored.Filled.MenuBook),
  RECITERS("Reciters", Icons.Filled.RecordVoiceOver),
  QURAN_AUDIO("Quran Audio", Icons.Filled.AudioFile),
  BG_AUDIO("Bg Audio", Icons.Filled.MusicNote),
  BG_VIDEOS("Bg Videos", Icons.Filled.Movie),
  BG_IMAGES("Bg Images", Icons.Filled.Image),
  STORIES("Stories", Icons.Filled.Campaign),
  PODCAST_STUDIO("Podcast Studio", Icons.Filled.Podcasts),
  PUBLIC_INFO("Public Info", Icons.Filled.Public),
  USERS("Users", Icons.Filled.Group),
  SETTINGS("App Settings", Icons.Filled.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalScreen(
  authState: AuthSessionState.SignedIn,
  initialSection: AdminSection = AdminSection.OVERVIEW,
  surahs: List<SurahInfo>,
  reciters: List<Qari>,
  quranAudioTracks: List<QuranAudioTrack>,
  backgroundAudioTracks: List<BackgroundAudioTrack>,
  backgroundImages: List<BackgroundImageAsset>,
  backgroundVideos: List<BackgroundVideoAsset> = emptyList(),
  broadcastStories: List<BroadcastStoryDoc> = emptyList(),
  storySeries: List<StorySeriesDoc> = emptyList(),
  storyEpisodes: List<StoryEpisodeDoc> = emptyList(),
  recorderState: VoiceRecorderState = VoiceRecorderState(),
  publicInfoItems: List<PublicInfoItem> = emptyList(),
  registeredUsers: List<UserProfileDoc>,
  globalSettings: GlobalAppSettings,
  uploadProgress: Float?,
  feedback: AdminOpFeedback?,
  activePlayingBgTrackId: String?,
  onDismissFeedback: () -> Unit,
  onSwitchAccountForAdmin: (android.content.Context) -> Unit,
  onBack: () -> Unit,
  onSaveSurah: (SurahInfo) -> Unit,
  onUploadSurahImage: (SurahInfo, Uri) -> Unit,
  onSaveReciter: (Qari, Uri?, Int) -> Unit,
  onDeleteReciter: (String) -> Unit,
  onSaveQuranAudio: (String, String, Int, String, String, String, String, Uri?, String) -> Unit,
  onDeleteQuranAudio: (String) -> Unit,
  onPlayQuranTrack: (QuranAudioTrack) -> Unit,
  onSaveBgAudio: (String, String, String, String, Uri?, String, Boolean) -> Unit,
  onDeleteBgAudio: (String) -> Unit,
  onPreviewBgAudio: (BackgroundAudioTrack) -> Unit,
  onSaveBgVideo: (String, String, String, String, String, String, Uri?, String, Uri?, String, Boolean, Int, Boolean, Boolean, Float) -> Unit =
    { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
  onDeleteBgVideo: (String) -> Unit = {},
  onSaveBgImage: (String, String, Int, Uri?, String) -> Unit,
  onDeleteBgImage: (String) -> Unit,
  onSaveStory: (String, String, String, String, String, String, Uri?, String, String, String, String, Boolean, Int, Boolean) -> Unit =
    { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
  onSetStoryStatus: (String, String) -> Unit = { _, _ -> },
  onDeleteStory: (String) -> Unit = {},
  onStartRecording: () -> Unit = {},
  onPauseRecording: () -> Unit = {},
  onResumeRecording: () -> Unit = {},
  onStopRecording: () -> Unit = {},
  onToggleRecorderPreview: () -> Unit = {},
  onDiscardRecording: () -> Unit = {},
  onSaveStorySeries: (StorySeriesDoc, Uri?) -> Unit = { _, _ -> },
  onDeleteStorySeries: (String) -> Unit = {},
  onSaveStoryEpisode: (StoryEpisodeDoc, Uri?, Uri?) -> Unit = { _, _, _ -> },
  onSetEpisodeStatus: (String, String) -> Unit = { _, _ -> },
  onDeleteStoryEpisode: (String) -> Unit = {},
  onReorderStoryEpisode: (String, String, Boolean) -> Unit = { _, _, _ -> },
  onSavePublicInfo: (PublicInfoItem) -> Unit = {},
  onDeletePublicInfo: (String) -> Unit = {},
  onMovePublicInfo: (String, Boolean) -> Unit = { _, _ -> },
  onUpdateUserAccess: (UserProfileDoc, String, String) -> Unit,
  onSaveGlobalSettings: (GlobalAppSettings) -> Unit,
) {
  val context = LocalContext.current
  var selectedSection by rememberSaveable { mutableStateOf(initialSection) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = if (authState.isAdmin) "Admin Dashboard" else "Admin Login",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = authState.email,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    }
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      IslamicGeometricOverlay(modifier = Modifier.fillMaxSize())

      if (!authState.isAdmin) {
        AdminAccessDeniedGate(
          email = authState.email,
          onSwitchAccount = { onSwitchAccountForAdmin(context) },
          onBack = onBack,
        )
      } else {
        Column(
          modifier = Modifier.fillMaxSize(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          if (uploadProgress != null) {
            Column(
              modifier =
                Modifier.widthIn(max = 820.dp)
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
              LinearProgressIndicator(
                progress = { uploadProgress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().testTag("admin_upload_progress"),
              )
              Text(
                text = "Uploading media to Cloud Storage: ${(uploadProgress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          if (feedback != null) {
            Surface(
              modifier =
                Modifier.widthIn(max = 820.dp)
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 6.dp),
              shape = RoundedCornerShape(14.dp),
              color =
                if (feedback.isError) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.primaryContainer,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = feedback.message,
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    if (feedback.isError) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDismissFeedback) { Text("Dismiss") }
              }
            }
          }

          Row(
            modifier =
              Modifier.widthIn(max = 820.dp)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AdminSection.entries.forEach { section ->
              FilterChip(
                selected = selectedSection == section,
                onClick = { selectedSection = section },
                leadingIcon = {
                  Icon(section.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text(section.title) },
                modifier = Modifier.testTag("admin_tab_${section.name}"),
              )
            }
          }

          Box(modifier = Modifier.weight(1f).widthIn(max = 820.dp).fillMaxWidth()) {
            when (selectedSection) {
              AdminSection.OVERVIEW ->
                AdminOverviewTab(
                  totalSurahs = surahs.size,
                  totalReciters = reciters.size,
                  totalQuranAudio = quranAudioTracks.size,
                  totalBgAudio = backgroundAudioTracks.size,
                  totalBgVideos = backgroundVideos.size,
                  totalUsers = registeredUsers.size,
                  totalBgImages = backgroundImages.size,
                  totalStories = broadcastStories.size,
                  totalPodcastSeries = storySeries.size,
                  totalPublicInfo = publicInfoItems.size,
                  onNavigateSection = { selectedSection = it },
                )
              AdminSection.QURAN ->
                AdminQuranTab(
                  surahs = surahs,
                  onSaveSurah = onSaveSurah,
                  onUploadSurahImage = onUploadSurahImage,
                )
              AdminSection.RECITERS ->
                AdminRecitersTab(
                  reciters = reciters,
                  onSaveReciter = onSaveReciter,
                  onDeleteReciter = onDeleteReciter,
                )
              AdminSection.QURAN_AUDIO ->
                AdminQuranAudioTab(
                  surahs = surahs,
                  reciters = reciters,
                  tracks = quranAudioTracks,
                  onSaveTrack = onSaveQuranAudio,
                  onDelete = onDeleteQuranAudio,
                  onPlay = onPlayQuranTrack,
                )
              AdminSection.BG_AUDIO ->
                AdminBackgroundAudioTab(
                  tracks = backgroundAudioTracks,
                  activePlayingId = activePlayingBgTrackId,
                  onSaveTrack = onSaveBgAudio,
                  onDelete = onDeleteBgAudio,
                  onPreview = onPreviewBgAudio,
                )
              AdminSection.BG_VIDEOS ->
                AdminBackgroundVideosTab(
                  videos = backgroundVideos,
                  onSaveVideo = onSaveBgVideo,
                  onDeleteVideo = onDeleteBgVideo,
                )
              AdminSection.BG_IMAGES ->
                AdminBackgroundImagesTab(
                  images = backgroundImages,
                  surahs = surahs,
                  onSaveImage = onSaveBgImage,
                  onDelete = onDeleteBgImage,
                )
              AdminSection.STORIES ->
                AdminStoriesTab(
                  stories = broadcastStories,
                  onSaveStory = onSaveStory,
                  onDeleteStory = onDeleteStory,
                  onSetStoryStatus = onSetStoryStatus,
                )
              AdminSection.PODCAST_STUDIO ->
                AdminPodcastStudioTab(
                  seriesList = storySeries,
                  episodesList = storyEpisodes,
                  recorderState = recorderState,
                  onStartRecording = onStartRecording,
                  onPauseRecording = onPauseRecording,
                  onResumeRecording = onResumeRecording,
                  onStopRecording = onStopRecording,
                  onToggleRecorderPreview = onToggleRecorderPreview,
                  onDiscardRecording = onDiscardRecording,
                  onSaveSeries = onSaveStorySeries,
                  onDeleteSeries = onDeleteStorySeries,
                  onSaveEpisode = onSaveStoryEpisode,
                  onSetEpisodeStatus = onSetEpisodeStatus,
                  onDeleteEpisode = onDeleteStoryEpisode,
                  onReorderEpisode = onReorderStoryEpisode,
                )
              AdminSection.PUBLIC_INFO ->
                AdminPublicInfoTab(
                  items = publicInfoItems,
                  onSaveItem = onSavePublicInfo,
                  onDeleteItem = onDeletePublicInfo,
                  onMoveItem = onMovePublicInfo,
                )
              AdminSection.USERS ->
                AdminUsersTab(
                  currentUid = authState.uid,
                  users = registeredUsers,
                  onUpdateAccess = onUpdateUserAccess,
                )
              AdminSection.SETTINGS ->
                AdminAppSettingsTab(
                  settings = globalSettings,
                  reciters = reciters,
                  onSave = onSaveGlobalSettings,
                )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminAccessDeniedGate(
  email: String,
  onSwitchAccount: () -> Unit,
  onBack: () -> Unit,
) {
  val palette = LocalIslamicPalette.current
  Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
    Card(
      modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, palette.goldAccent),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.size(64.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              Icons.Filled.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(30.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "Admin Authorization Required",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text =
            "Signed in as $email.\n\nOnly verified Administrator accounts allowlisted in Firebase Firestore may enter the Admin Dashboard.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
          onClick = onSwitchAccount,
          modifier = Modifier.fillMaxWidth().testTag("admin_switch_account_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text("Sign In with Authorized Admin Google Account")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
          onClick = onBack,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text("Return to Profile")
        }
      }
    }
  }
}

@Composable
private fun AdminOverviewTab(
  totalSurahs: Int,
  totalReciters: Int,
  totalQuranAudio: Int,
  totalBgAudio: Int,
  totalBgVideos: Int,
  totalUsers: Int,
  totalBgImages: Int,
  totalStories: Int,
  totalPodcastSeries: Int,
  totalPublicInfo: Int,
  onNavigateSection: (AdminSection) -> Unit,
) {
  val metrics =
    listOf(
      Triple("Total Surahs", totalSurahs.toString(), AdminSection.QURAN),
      Triple("Total Reciters", totalReciters.toString(), AdminSection.RECITERS),
      Triple("Quran Audio URLs", totalQuranAudio.toString(), AdminSection.QURAN_AUDIO),
      Triple("Background Audio", totalBgAudio.toString(), AdminSection.BG_AUDIO),
      Triple("Scenic Bg Videos", totalBgVideos.toString(), AdminSection.BG_VIDEOS),
      Triple("Stories & Discussions", totalStories.toString(), AdminSection.STORIES),
      Triple("Podcast Series", totalPodcastSeries.toString(), AdminSection.PODCAST_STUDIO),
      Triple("Public Info Cards", totalPublicInfo.toString(), AdminSection.PUBLIC_INFO),
      Triple("Registered Users", totalUsers.toString(), AdminSection.USERS),
      Triple("Background Images", totalBgImages.toString(), AdminSection.BG_IMAGES),
    )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = "System Overview",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    }
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            Icons.Filled.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          Text(
            text =
              "Pick local images & MP3 files to upload via Firebase Storage, or paste direct HTTPS URLs to store in Firestore.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }
    }
    items(metrics.chunked(2)) { pair ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        pair.forEach { (label, value, target) ->
          Card(
            modifier = Modifier.weight(1f),
            onClick = { onNavigateSection(target) },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, LocalIslamicPalette.current.cardBorder),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Icon(
                imageVector = target.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminQuranTab(
  surahs: List<SurahInfo>,
  onSaveSurah: (SurahInfo) -> Unit,
  onUploadSurahImage: (SurahInfo, Uri) -> Unit,
) {
  val context = LocalContext.current
  var search by rememberSaveable { mutableStateOf("") }
  var editingSurah by remember { mutableStateOf<SurahInfo?>(null) }
  var pickedSurahImageUri by remember { mutableStateOf<Uri?>(null) }
  var pendingSurahCropSource by remember { mutableStateOf<String?>(null) }

  val surahImagePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        pendingSurahCropSource = uri.toString()
      }
    }

  val filtered =
    if (search.isBlank()) surahs
    else {
      val q = search.trim().lowercase()
      surahs.filter {
        it.number.toString() == q ||
          it.englishName.lowercase().contains(q) ||
          it.bengaliName.contains(q)
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        placeholder = { Text("Search Surah # or name...") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
      )
    }
    items(filtered, key = { it.number }) { surah ->
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalIslamicPalette.current.cardBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          SurahArtworkImage(
            surah = surah,
            modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${surah.number}. ${surah.bengaliName} (${surah.englishName})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${surah.arabicName} • ${surah.ayahCount} Ayahs",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = {
              pickedSurahImageUri = null
              editingSurah = surah
            },
            modifier = Modifier.testTag("admin_edit_surah_${surah.number}"),
          ) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit Surah")
          }
        }
      }
    }
  }

  editingSurah?.let { target ->
    var bnName by remember(target.number) { mutableStateOf(target.bengaliName) }
    var enName by remember(target.number) { mutableStateOf(target.englishName) }
    var bnMeaning by remember(target.number) { mutableStateOf(target.bengaliMeaning) }
    var imageUrl by remember(target.number) { mutableStateOf(target.backgroundImageUrl) }
    var validationError by remember(target.number) { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { editingSurah = null },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = { Text("Edit Surah #${target.number}") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          val previewModel: Any? =
            pickedSurahImageUri
              ?: imageUrl.takeIf { it.startsWith("https://", ignoreCase = true) }
          if (previewModel != null) {
            AsyncImage(
              model = previewModel,
              contentDescription = "Surah Artwork Preview",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = {
                surahImagePicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier.weight(1f).testTag("admin_surah_pick_image_button"),
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                if (pickedSurahImageUri != null)
                  "Image Selected: ${resolveUriDisplayName(context, pickedSurahImageUri!!)}"
                else "Pick & Crop Artwork"
              )
            }
            val cropTarget =
              pickedSurahImageUri?.toString()
                ?: imageUrl.trim().takeIf { it.startsWith("https://", true) }
            if (cropTarget != null) {
              OutlinedButton(
                onClick = { pendingSurahCropSource = cropTarget },
                modifier = Modifier.testTag("admin_surah_crop_button"),
              ) {
                Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            }
          }
          OutlinedTextField(
            value = bnName,
            onValueChange = { bnName = it },
            label = { Text("Bengali Name") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = enName,
            onValueChange = { enName = it },
            label = { Text("English Name") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = bnMeaning,
            onValueChange = { bnMeaning = it },
            label = { Text("Bengali Meaning") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = imageUrl,
            onValueChange = {
              imageUrl = it
              if (it.isNotBlank()) pickedSurahImageUri = null
              validationError = null
            },
            label = { Text("Or Artwork Image HTTPS URL (optional)") },
            placeholder = { Text("https://cdn.example.com/surah.jpg") },
            modifier = Modifier.fillMaxWidth(),
          )
          if (validationError != null) {
            Text(
              text = validationError!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val baseUpdated =
              target.copy(
                bengaliName = bnName.trim().ifBlank { target.bengaliName },
                englishName = enName.trim().ifBlank { target.englishName },
                bengaliMeaning = bnMeaning.trim(),
              )
            val chosenUri = pickedSurahImageUri
            if (chosenUri != null) {
              onUploadSurahImage(baseUpdated, chosenUri)
              editingSurah = null
            } else {
              when (val check = AudioUrlValidator.validateOptionalHttpsUrl(imageUrl)) {
                is UrlValidationResult.Invalid -> validationError = check.reason
                is UrlValidationResult.Valid -> {
                  onSaveSurah(baseUpdated.copy(backgroundImageUrl = check.normalizedUrl))
                  editingSurah = null
                }
              }
            }
          }
        ) {
          Text(if (pickedSurahImageUri != null) "Upload & Save" else "Save")
        }
      },
      dismissButton = { TextButton(onClick = { editingSurah = null }) { Text("Cancel") } },
    )
  }

  pendingSurahCropSource?.let { src ->
    ImageCropEditorDialog(
      sourceUriOrUrl = src,
      title = "Crop Surah Artwork",
      initialAspect = CropAspectPreset.LANDSCAPE_16_9,
      onDismiss = { pendingSurahCropSource = null },
      onCropped = { uri ->
        pickedSurahImageUri = uri
        pendingSurahCropSource = null
      },
    )
  }
}

@Composable
private fun AdminRecitersTab(
  reciters: List<Qari>,
  onSaveReciter: (Qari, Uri?, Int) -> Unit,
  onDeleteReciter: (String) -> Unit,
) {
  val context = LocalContext.current
  var editingReciter by remember { mutableStateOf<Qari?>(null) }
  var isCreating by remember { mutableStateOf(false) }
  var pickedReciterPhotoUri by remember { mutableStateOf<Uri?>(null) }
  var pendingReciterCropSource by remember { mutableStateOf<String?>(null) }

  val reciterPhotoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        pendingReciterCropSource = uri.toString()
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Button(
        onClick = {
          pickedReciterPhotoUri = null
          isCreating = true
          editingReciter =
            Qari(
              id = "",
              nameEn = "",
              nameBn = "",
              nameAr = "",
              countryEn = "",
              countryBn = "",
              bioEn = "",
              bioBn = "",
              styleEn = "Hafs 'an Asim • Murattal",
              styleBn = "হাফস আন আসিম",
              imageUrl = "",
              streamBaseUrl = "",
              sortOrder = (reciters.maxOfOrNull { it.sortOrder } ?: 0) + 10,
            )
        },
        modifier = Modifier.fillMaxWidth().testTag("admin_add_reciter_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Add New Reciter")
      }
    }

    items(reciters, key = { it.id }) { qari ->
      Card(
        modifier = Modifier.fillMaxWidth().testTag("admin_reciter_card_${qari.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalIslamicPalette.current.cardBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          QariAvatar(qari = qari, size = 56.dp)
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(qari.nameEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(qari.nameBn, style = MaterialTheme.typography.bodySmall)
            Text(
              text = "${qari.countryEn} • Order #${qari.sortOrder}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
          IconButton(
            onClick = {
              pickedReciterPhotoUri = null
              isCreating = false
              editingReciter = qari
            },
            modifier = Modifier.testTag("admin_edit_reciter_${qari.id}"),
          ) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit Reciter")
          }
          IconButton(
            onClick = { onDeleteReciter(qari.id) },
            modifier = Modifier.testTag("admin_delete_reciter_${qari.id}"),
          ) {
            Icon(
              Icons.Filled.DeleteOutline,
              contentDescription = "Delete Reciter",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }

  editingReciter?.let { target ->
    var nameEn by remember(target.id) { mutableStateOf(target.nameEn) }
    var nameBn by remember(target.id) { mutableStateOf(target.nameBn) }
    var countryEn by remember(target.id) { mutableStateOf(target.countryEn) }
    var countryBn by remember(target.id) { mutableStateOf(target.countryBn) }
    var bioBn by remember(target.id) { mutableStateOf(target.bioBn) }
    var bioEn by remember(target.id) { mutableStateOf(target.bioEn) }
    var streamUrl by remember(target.id) { mutableStateOf(target.streamBaseUrl) }
    var photoUrl by remember(target.id) { mutableStateOf(target.imageUrl) }
    var availableSurahsCsv by remember(target.id) {
      mutableStateOf(target.availableSurahs.sorted().joinToString(","))
    }
    var fallbackQariId by remember(target.id) { mutableStateOf(target.fallbackQariId) }
    var sortOrderText by remember(target.id) { mutableStateOf(target.sortOrder.toString()) }
    var validationError by remember(target.id) { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { editingReciter = null },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = { Text(if (isCreating) "Add Reciter" else "Edit Reciter") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = CircleShape,
            border = BorderStroke(2.dp, LocalIslamicPalette.current.goldAccent),
            modifier = Modifier.size(92.dp),
          ) {
            if (pickedReciterPhotoUri != null) {
              AsyncImage(
                model = pickedReciterPhotoUri,
                contentDescription = "Selected Reciter Picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
              )
            } else {
              QariAvatar(qari = target.copy(imageUrl = photoUrl), size = 92.dp)
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = {
                reciterPhotoPicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier.weight(1f).testTag("admin_reciter_pick_image_button"),
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                if (pickedReciterPhotoUri != null)
                  "Photo Selected: ${resolveUriDisplayName(context, pickedReciterPhotoUri!!)}"
                else "Pick & Crop Reciter Photo"
              )
            }
            val cropTarget =
              pickedReciterPhotoUri?.toString()
                ?: photoUrl.trim().takeIf { it.startsWith("https://", true) }
            if (cropTarget != null) {
              OutlinedButton(
                onClick = { pendingReciterCropSource = cropTarget },
                modifier = Modifier.testTag("admin_reciter_crop_button"),
              ) {
                Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            }
          }

          OutlinedTextField(
            value = nameEn,
            onValueChange = {
              nameEn = it
              validationError = null
            },
            label = { Text("Full Name (English) *") },
            modifier = Modifier.fillMaxWidth().testTag("admin_reciter_name_en_input"),
          )
          OutlinedTextField(
            value = nameBn,
            onValueChange = {
              nameBn = it
              validationError = null
            },
            label = { Text("Full Name (Bengali) *") },
            modifier = Modifier.fillMaxWidth().testTag("admin_reciter_name_bn_input"),
          )
          OutlinedTextField(
            value = countryEn,
            onValueChange = { countryEn = it },
            label = { Text("Country (English)") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = countryBn,
            onValueChange = { countryBn = it },
            label = { Text("Country (Bengali)") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = bioBn,
            onValueChange = { bioBn = it },
            label = { Text("Biography (Bengali)") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = bioEn,
            onValueChange = { bioEn = it },
            label = { Text("Biography (English)") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = streamUrl,
            onValueChange = {
              streamUrl = it
              validationError = null
            },
            label = { Text("Base Stream URL (https://.../ )") },
            placeholder = { Text("https://server8.mp3quran.net/afs/") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = photoUrl,
            onValueChange = {
              photoUrl = it
              if (it.isNotBlank()) pickedReciterPhotoUri = null
              validationError = null
            },
            label = { Text("Or Direct HTTPS Picture URL (optional)") },
            placeholder = { Text("https://example.com/reciter.jpg") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = availableSurahsCsv,
            onValueChange = { availableSurahsCsv = it },
            label = { Text("Supported Surahs CSV (empty = all 114)") },
            placeholder = { Text("e.g. 1,36,55,67") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = fallbackQariId,
            onValueChange = { fallbackQariId = it },
            label = { Text("Fallback Reciter ID") },
            placeholder = { Text("minshawi") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = sortOrderText,
            onValueChange = { sortOrderText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Display Order (1 = Featured Top)") },
            modifier = Modifier.fillMaxWidth().testTag("admin_reciter_sort_order_input"),
          )
          if (validationError != null) {
            Text(
              text = validationError!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (nameEn.isBlank() || nameBn.isBlank()) {
              validationError = "Reciter English and Bengali names are required."
              return@Button
            }
            val chosenPhoto = pickedReciterPhotoUri
            val photoCheck =
              if (chosenPhoto != null) UrlValidationResult.Valid(photoUrl)
              else AudioUrlValidator.validateOptionalHttpsUrl(photoUrl)
            if (photoCheck is UrlValidationResult.Invalid) {
              validationError = photoCheck.reason
              return@Button
            }
            val streamCheck = AudioUrlValidator.validateOptionalHttpsUrl(streamUrl)
            if (streamCheck is UrlValidationResult.Invalid) {
              validationError = streamCheck.reason
              return@Button
            }
            val parsedSurahs =
              availableSurahsCsv
                .split(',')
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..114 }
                .toSet()
            val resolvedOrder = sortOrderText.toIntOrNull()?.coerceIn(1, 999) ?: target.sortOrder
            onSaveReciter(
              target.copy(
                nameEn = nameEn.trim(),
                nameBn = nameBn.trim(),
                countryEn = countryEn.trim(),
                countryBn = countryBn.trim(),
                bioBn = bioBn.trim(),
                bioEn = bioEn.trim(),
                streamBaseUrl = (streamCheck as UrlValidationResult.Valid).normalizedUrl,
                imageUrl = (photoCheck as UrlValidationResult.Valid).normalizedUrl,
                availableSurahs = parsedSurahs,
                fallbackQariId = fallbackQariId.trim().ifBlank { "minshawi" },
                sortOrder = resolvedOrder,
              ),
              chosenPhoto,
              resolvedOrder,
            )
            editingReciter = null
          },
          modifier = Modifier.testTag("admin_reciter_save_button"),
        ) {
          Text(if (pickedReciterPhotoUri != null) "Upload Photo & Save" else "Save")
        }
      },
      dismissButton = { TextButton(onClick = { editingReciter = null }) { Text("Cancel") } },
    )
  }

  pendingReciterCropSource?.let { src ->
    ImageCropEditorDialog(
      sourceUriOrUrl = src,
      title = "Crop Reciter Portrait",
      initialAspect = CropAspectPreset.SQUARE_1_1,
      onDismiss = { pendingReciterCropSource = null },
      onCropped = { uri ->
        pickedReciterPhotoUri = uri
        pendingReciterCropSource = null
      },
    )
  }
}

@Composable
private fun AdminQuranAudioTab(
  surahs: List<SurahInfo>,
  reciters: List<Qari>,
  tracks: List<QuranAudioTrack>,
  onSaveTrack: (String, String, Int, String, String, String, String, Uri?, String) -> Unit,
  onDelete: (String) -> Unit,
  onPlay: (QuranAudioTrack) -> Unit,
) {
  val context = LocalContext.current
  var showDialog by remember { mutableStateOf(false) }
  var editingTrack by remember { mutableStateOf<QuranAudioTrack?>(null) }
  var pickedAudioUri by remember { mutableStateOf<Uri?>(null) }

  val quranAudioPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        pickedAudioUri = uri
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Audio Upload (Storage File or Direct HTTPS URL)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text =
              "Pick an MP3/M4A/AAC file from your device to upload to Cloud Storage, OR paste any direct HTTPS audio URL (for Firebase Free Plan / external CDN).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
    }

    item {
      Button(
        onClick = {
          pickedAudioUri = null
          editingTrack = null
          showDialog = true
        },
        modifier = Modifier.fillMaxWidth().testTag("admin_upload_quran_audio_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Filled.CloudUpload, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Upload MP3 or Add Audio URL")
      }
    }

    if (tracks.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Text(
            text =
              "No custom Quran audio tracks added yet. Tap above to pick an MP3 file or add a direct HTTPS Surah audio link.",
            modifier = Modifier.padding(18.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    items(tracks, key = { it.id }) { track ->
      val surah = surahs.firstOrNull { it.number == track.surahNumber }
      val reciter = reciters.firstOrNull { it.id == track.reciterId }
      val displaySurahName =
        track.surahName.ifBlank { surah?.englishName ?: "Surah ${track.surahNumber}" }
      val displayReciterName =
        track.reciterName.ifBlank { reciter?.nameEn ?: track.reciterId }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalIslamicPalette.current.cardBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            Icons.Filled.GraphicEq,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              text =
                "Surah #${track.surahNumber} ($displaySurahName) • $displayReciterName • ${track.audioType}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = track.audioUrl,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(onClick = { onPlay(track) }) {
            Icon(Icons.Filled.PlayArrow, contentDescription = "Test Play Audio")
          }
          IconButton(
            onClick = {
              pickedAudioUri = null
              editingTrack = track
              showDialog = true
            }
          ) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit or Replace")
          }
          IconButton(onClick = { onDelete(track.id) }) {
            Icon(
              Icons.Filled.DeleteOutline,
              contentDescription = "Delete Audio",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }

  if (showDialog) {
    val existing = editingTrack
    val initialSurahNum = existing?.surahNumber ?: 1
    val initialSurahObj = surahs.firstOrNull { it.number == initialSurahNum }
    val initialReciterId = existing?.reciterId ?: reciters.firstOrNull()?.id ?: "minshawi"
    val initialReciterObj = reciters.firstOrNull { it.id == initialReciterId }

    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var surahNumberText by remember(existing?.id) { mutableStateOf(initialSurahNum.toString()) }
    var surahName by remember(existing?.id) {
      mutableStateOf(
        existing?.surahName?.ifBlank { null } ?: initialSurahObj?.englishName ?: "Al-Fatihah"
      )
    }
    var selectedReciterId by remember(existing?.id) { mutableStateOf(initialReciterId) }
    var reciterName by remember(existing?.id) {
      mutableStateOf(
        existing?.reciterName?.ifBlank { null }
          ?: initialReciterObj?.nameEn
          ?: "Muhammad Siddiq Al-Minshawi"
      )
    }
    var audioType by remember(existing?.id) { mutableStateOf(existing?.audioType ?: "Complete Surah") }
    var audioUrl by remember(existing?.id) { mutableStateOf(existing?.audioUrl ?: "") }
    var validationError by remember(existing?.id) { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = {
        Text(if (existing == null) "Upload / Add Quran Audio" else "Edit / Replace Quran Audio")
      },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = surahNumberText,
            onValueChange = { raw ->
              val digits = raw.filter { c -> c.isDigit() }
              surahNumberText = digits
              val num = digits.toIntOrNull()
              if (num != null && num in 1..114) {
                surahs.firstOrNull { it.number == num }?.let { matched ->
                  surahName = matched.englishName
                }
              }
            },
            label = { Text("Surah Number (1-114) *") },
            modifier = Modifier.fillMaxWidth().testTag("admin_audio_surah_number_input"),
          )
          OutlinedTextField(
            value = surahName,
            onValueChange = { surahName = it },
            label = { Text("Surah Name *") },
            modifier = Modifier.fillMaxWidth().testTag("admin_audio_surah_name_input"),
          )
          Text("Select Reciter:", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(reciters, key = { it.id }) { qari ->
              FilterChip(
                selected = selectedReciterId == qari.id,
                onClick = {
                  selectedReciterId = qari.id
                  reciterName = qari.nameEn
                },
                label = { Text(qari.nameEn.substringBefore(" ")) },
              )
            }
          }
          OutlinedTextField(
            value = reciterName,
            onValueChange = { reciterName = it },
            label = { Text("Reciter Name *") },
            modifier = Modifier.fillMaxWidth().testTag("admin_audio_reciter_name_input"),
          )
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Audio Track Title (optional)") },
            placeholder = { Text("e.g. Surah $surahName Full Recitation") },
            modifier = Modifier.fillMaxWidth(),
          )
          Text("Audio Type:", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Complete Surah", "Tilawat", "Tafsir").forEach { typeOption ->
              FilterChip(
                selected = audioType == typeOption,
                onClick = { audioType = typeOption },
                label = { Text(typeOption) },
              )
            }
          }
          OutlinedButton(
            onClick = { quranAudioPicker.launch(arrayOf("audio/*")) },
            modifier = Modifier.fillMaxWidth().testTag("admin_audio_pick_file_button"),
          ) {
            Icon(Icons.Filled.AudioFile, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              if (pickedAudioUri != null)
                "Audio File: ${resolveUriDisplayName(context, pickedAudioUri!!)}"
              else "Pick MP3 / Audio File from Device"
            )
          }
          OutlinedTextField(
            value = audioUrl,
            onValueChange = {
              audioUrl = it
              if (it.isNotBlank()) pickedAudioUri = null
              validationError = null
            },
            label = {
              Text(
                if (pickedAudioUri != null) "Selected local file will upload (or enter HTTPS URL)"
                else "Or Direct HTTPS Audio URL *"
              )
            },
            placeholder = { Text("https://server8.mp3quran.net/afs/001.mp3") },
            supportingText = {
              Text(
                "Pick a local MP3/M4A file (requires Storage enabled) or paste a direct https:// audio URL."
              )
            },
            isError = validationError != null,
            modifier = Modifier.fillMaxWidth().testTag("admin_audio_url_input"),
          )
          if (validationError != null) {
            Text(
              text = validationError!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("admin_audio_url_error"),
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val surahNum = surahNumberText.toIntOrNull()
            if (surahNum == null || surahNum !in 1..114) {
              validationError = "Enter a valid Surah number between 1 and 114."
              return@Button
            }
            val cleanSurahName =
              surahName.trim().ifBlank {
                surahs.firstOrNull { it.number == surahNum }?.englishName ?: "Surah #$surahNum"
              }
            val cleanReciterName = reciterName.trim().ifBlank { "Quran Reciter" }
            val resolvedTitle = title.trim().ifBlank { "$cleanSurahName ($audioType)" }
            val chosenUri = pickedAudioUri

            if (chosenUri != null) {
              onSaveTrack(
                existing?.id ?: "",
                resolvedTitle,
                surahNum,
                cleanSurahName,
                selectedReciterId,
                cleanReciterName,
                audioType,
                chosenUri,
                "",
              )
              showDialog = false
            } else {
              when (val urlCheck = AudioUrlValidator.validateHttpsAudioUrl(audioUrl)) {
                is UrlValidationResult.Invalid -> {
                  validationError = urlCheck.reason
                }
                is UrlValidationResult.Valid -> {
                  onSaveTrack(
                    existing?.id ?: "",
                    resolvedTitle,
                    surahNum,
                    cleanSurahName,
                    selectedReciterId,
                    cleanReciterName,
                    audioType,
                    null,
                    urlCheck.normalizedUrl,
                  )
                  showDialog = false
                }
              }
            }
          },
          modifier = Modifier.testTag("admin_audio_save_button"),
        ) {
          Text(
            if (pickedAudioUri != null) "Upload & Save"
            else if (existing == null) "Save Audio URL" else "Update Audio URL"
          )
        }
      },
      dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
    )
  }
}
