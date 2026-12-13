package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.audio.AudioPlaybackState
import com.example.audio.RepeatModeState
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.IslamicData
import com.example.data.local.QuranCatalog
import com.example.model.AmbienceType
import com.example.model.AppLanguage
import com.example.model.BackgroundAudioTrack
import com.example.model.BackgroundVideoAsset
import com.example.model.Qari
import com.example.model.ScenicBackground
import com.example.model.SurahInfo
import com.example.model.UserPreferences
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.components.QariAvatar
import com.example.ui.components.ScenicBackgroundView
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicPalette
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullAudioPlayerScreen(
  audioState: AudioPlaybackState,
  preferences: UserPreferences,
  isOnline: Boolean,
  surahs: List<SurahInfo>,
  reciters: List<Qari>,
  strings: AppStrings,
  language: AppLanguage,
  downloadedAudio: List<DownloadedAudioEntity>,
  downloadProgress: Map<String, Float>,
  onClose: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrevious: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onToggleRepeat: () -> Unit,
  onToggleShuffle: () -> Unit,
  onVolumeChange: (Float) -> Unit,
  onAmbienceVolumeChange: (Float) -> Unit,
  onToggleAmbience: (Boolean) -> Unit,
  onSelectAmbienceType: (AmbienceType) -> Unit,
  onSelectScenicId: (String) -> Unit,
  onToggleScenicVideo: (Boolean) -> Unit,
  onSetSleepTimer: (Int) -> Unit,
  onCycleSpeed: () -> Unit,
  onDownload: (Qari, Int) -> Unit,
  modifier: Modifier = Modifier,
  backgroundAudioTracks: List<BackgroundAudioTrack> = emptyList(),
  backgroundVideos: List<BackgroundVideoAsset> = emptyList(),
  onSelectReciter: (String) -> Unit = {},
  onPlayCloudBackgroundTrack: (BackgroundAudioTrack) -> Unit = {},
  onScenicVideoSoundChange: (Boolean) -> Unit = {},
  onScenicVideoVolumeChange: (Float) -> Unit = {},
) {
  val palette = LocalIslamicPalette.current
  val isBn = language == AppLanguage.BENGALI
  var showAmbienceMixerPanel by remember { mutableStateOf(false) }
  var showScenicPanel by remember { mutableStateOf(false) }
  var showSleepTimerDialog by remember { mutableStateOf(false) }
  var showReciterPickerDialog by remember { mutableStateOf(false) }

  val activeVideos =
    remember(backgroundVideos) {
      backgroundVideos.filter { it.isActive }.sortedWith(compareBy({ it.sortOrder }, { it.title }))
    }
  val activeBgTracks =
    remember(backgroundAudioTracks) {
      backgroundAudioTracks.filter {
        it.isActive && it.audioCategory == BackgroundAudioTrack.AUDIO_CATEGORY_BACKGROUND
      }
    }

  val selectedCustomVideo =
    if (preferences.selectedScenicId.startsWith("video_")) {
      val vidId = preferences.selectedScenicId.removePrefix("video_")
      activeVideos.firstOrNull { it.resolvedId() == vidId }
    } else null

  val currentScenic =
    ScenicBackground.entries.firstOrNull { it.id == preferences.selectedScenicId }
      ?: ScenicBackground.NATURE

  val surah =
    surahs.firstOrNull { it.number == audioState.surahNumber }
      ?: QuranCatalog.getSurah(audioState.surahNumber)

  val matchedQari =
    reciters.firstOrNull { it.id == audioState.qariId }
      ?: IslamicData.qaris.firstOrNull { it.id == audioState.qariId }

  val qari =
    matchedQari
      ?: if (!audioState.customReciterName.isNullOrBlank()) {
        Qari(
          id = audioState.qariId,
          nameEn = audioState.customReciterName,
          nameBn = audioState.customReciterName,
          nameAr = "",
          countryEn = "",
          countryBn = "",
          bioEn = "",
          bioBn = "",
          styleEn = "Quran Recitation",
          styleBn = "কুরআন তেলাওয়াত",
          imageUrl = "",
          streamBaseUrl = "",
        )
      } else {
        reciters.firstOrNull() ?: IslamicData.qaris.first()
      }

  val activeCloudBgTrack =
    audioState.activeBackgroundTrackId?.let { id ->
      activeBgTracks.firstOrNull { it.id == id || it.docId == id }
    }

  val isDownloaded =
    downloadedAudio.any { it.qariId == qari.id && it.surahNumber == surah.number }
  val dlProgress = downloadProgress["${qari.id}_${surah.number}"]

  val duration = audioState.durationMs.coerceAtLeast(1L)
  val position = audioState.positionMs.coerceIn(0L, duration)

  Box(modifier = modifier.fillMaxSize()) {
    // Dynamic Scenic Visual / Video Backdrop (built-in or admin custom video)
    ScenicBackgroundView(
      scenic = currentScenic,
      videoEnabled = preferences.scenicVideoEnabled,
      isOnline = isOnline,
      modifier = Modifier.fillMaxSize(),
      customVideo = selectedCustomVideo,
      videoSoundEnabled = preferences.scenicVideoSoundEnabled,
      videoVolume = preferences.scenicVideoVolume,
    )

    IslamicGeometricOverlay(
      modifier = Modifier.fillMaxSize(),
      tint = palette.goldAccent.copy(alpha = 0.06f),
    )

    Column(
      modifier =
        Modifier.widthIn(max = 580.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .statusBarsPadding()
          .navigationBarsPadding()
          .align(Alignment.Center)
          .padding(horizontal = 22.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onClose, modifier = Modifier.testTag("player_close_button")) {
          Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = "Minimize player",
            tint = Color.White,
            modifier = Modifier.size(32.dp),
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = strings.nowPlaying,
            style = MaterialTheme.typography.titleMedium,
            color = palette.goldAccent,
          )
          Text(
            text =
              (if (isBn) "সূরা #${surah.number}" else "Surah #${surah.number}") +
                if (preferences.verseSyncEnabled) " • Ayah ${audioState.estimatedActiveAyah}" else "",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { showSleepTimerDialog = true },
            modifier = Modifier.testTag("player_sleep_timer_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Bedtime,
              contentDescription = strings.sleepTimerLabel,
              tint = if (audioState.sleepTimerRemainingMs > 0L) palette.goldAccent else Color.White,
            )
          }
          IconButton(onClick = { onDownload(qari, surah.number) }) {
            Icon(
              imageVector =
                if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
              contentDescription = strings.downloadOffline,
              tint = if (isDownloaded) palette.goldAccent else Color.White,
            )
          }
        }
      }

      // Quick Ambient & Scenic Pill Strip
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color =
            if (preferences.ambienceEnabled || showAmbienceMixerPanel) palette.goldAccent.copy(alpha = 0.25f)
            else Color.White.copy(alpha = 0.14f),
          border =
            BorderStroke(
              1.dp,
              if (preferences.ambienceEnabled) palette.goldAccent else Color.White.copy(alpha = 0.3f),
            ),
          modifier =
            Modifier.testTag("player_ambience_toggle_chip")
              .clickable {
                showAmbienceMixerPanel = !showAmbienceMixerPanel
                if (showAmbienceMixerPanel) showScenicPanel = false
              },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Filled.MusicNote,
              contentDescription = null,
              tint = palette.goldAccent,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text =
                if (preferences.ambienceEnabled) {
                  activeCloudBgTrack?.let {
                    if (isBn && it.titleBn.isNotBlank()) it.titleBn else it.title
                  } ?: if (isBn) preferences.ambienceType.titleBn else preferences.ambienceType.titleEn
                } else if (isBn) "ব্যাকগ্রাউন্ড সাউন্ড" else "Background Audio",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(999.dp),
          color =
            if (showScenicPanel) palette.goldAccent.copy(alpha = 0.25f)
            else Color.White.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
          modifier =
            Modifier.testTag("player_scenic_toggle_chip")
              .clickable {
                showScenicPanel = !showScenicPanel
                if (showScenicPanel) showAmbienceMixerPanel = false
              },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Filled.Landscape,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text =
                selectedCustomVideo?.let {
                  if (isBn && it.titleBn.isNotBlank()) it.titleBn else it.title
                } ?: if (isBn) currentScenic.titleBn else currentScenic.titleEn,
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (audioState.sleepTimerRemainingMs > 0L) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, palette.goldAccent),
            modifier = Modifier.clickable { showSleepTimerDialog = true },
          ) {
            Text(
              text = formatDuration(audioState.sleepTimerRemainingMs),
              style = MaterialTheme.typography.labelMedium,
              color = palette.goldAccent,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }

      // Expandable Inline Background Audio Mixer (Strictly Ambient/Background Audio — never Quran tracks)
      AnimatedVisibility(visible = showAmbienceMixerPanel) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xE6090C0B),
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("player_ambience_panel"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.ambientAudioTitle,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
              Switch(
                checked = preferences.ambienceEnabled,
                onCheckedChange = onToggleAmbience,
                modifier = Modifier.testTag("player_ambience_switch"),
              )
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              AmbienceType.entries.forEach { type ->
                val selected =
                  preferences.ambienceEnabled &&
                    audioState.activeBackgroundTrackId == null &&
                    preferences.ambienceType == type
                FilterChip(
                  selected = selected,
                  onClick = {
                    onSelectAmbienceType(type)
                    if (!preferences.ambienceEnabled) onToggleAmbience(true)
                  },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = palette.goldAccent,
                      selectedLabelColor = Color(0xFF0A241B),
                      labelColor = Color.White,
                    ),
                  label = {
                    Text(if (isBn) type.titleBn else type.titleEn, style = MaterialTheme.typography.labelSmall)
                  },
                )
              }
            }

            if (activeBgTracks.isNotEmpty()) {
              Text(
                text = if (isBn) "অ্যাডমিন সংযুক্ত ব্যাকগ্রাউন্ড সাউন্ড" else "Background Audio Tracks",
                style = MaterialTheme.typography.labelSmall,
                color = palette.goldAccent,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                activeBgTracks.forEach { track ->
                  val selected =
                    preferences.ambienceEnabled &&
                      (audioState.activeBackgroundTrackId == track.id ||
                        audioState.activeBackgroundTrackId == track.docId)
                  FilterChip(
                    selected = selected,
                    onClick = { onPlayCloudBackgroundTrack(track) },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.goldAccent,
                        selectedLabelColor = Color(0xFF0A241B),
                        labelColor = Color.White,
                      ),
                    label = {
                      Text(
                        text = if (isBn && track.titleBn.isNotBlank()) track.titleBn else track.title,
                        style = MaterialTheme.typography.labelSmall,
                      )
                    },
                  )
                }
              }
            }
          }
        }
      }

      // Expandable Inline Scenic Backdrop Picker (Built-in + Admin Background Videos)
      AnimatedVisibility(visible = showScenicPanel) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xE6090C0B),
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("player_scenic_panel"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (isBn) "ভিডিও লুপ প্লেব্যাক" else "Ambient Video Loop",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
              Switch(
                checked = preferences.scenicVideoEnabled,
                onCheckedChange = onToggleScenicVideo,
              )
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              ScenicBackground.entries.forEach { scenic ->
                val selected = selectedCustomVideo == null && currentScenic == scenic
                FilterChip(
                  selected = selected,
                  onClick = {
                    onSelectScenicId(scenic.id)
                    if (scenic != ScenicBackground.NONE) {
                      onSelectAmbienceType(scenic.suggestedAmbience)
                    }
                  },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = palette.goldAccent,
                      selectedLabelColor = Color(0xFF0A241B),
                      labelColor = Color.White,
                    ),
                  label = {
                    Text(if (isBn) scenic.titleBn else scenic.titleEn, style = MaterialTheme.typography.labelSmall)
                  },
                )
              }
            }

            if (activeVideos.isNotEmpty()) {
              Text(
                text = if (isBn) "কাস্টম ব্যাকগ্রাউন্ড ভিডিও" else "Custom Scenic Videos",
                style = MaterialTheme.typography.labelSmall,
                color = palette.goldAccent,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                activeVideos.forEach { video ->
                  val vidKey = "video_${video.resolvedId()}"
                  val selected = selectedCustomVideo?.resolvedId() == video.resolvedId()
                  FilterChip(
                    selected = selected,
                    onClick = {
                      onSelectScenicId(vidKey)
                      AmbienceType.entries.firstOrNull { it.id == video.suggestedAmbienceId }?.let {
                        onSelectAmbienceType(it)
                      }
                      if (video.hasAudio) {
                        onScenicVideoSoundChange(!video.defaultMuted)
                        onScenicVideoVolumeChange(video.defaultVolume.coerceIn(0f, 1f))
                      } else {
                        onScenicVideoSoundChange(false)
                      }
                    },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.goldAccent,
                        selectedLabelColor = Color(0xFF0A241B),
                        labelColor = Color.White,
                      ),
                    label = {
                      Text(
                        text = if (isBn && video.titleBn.isNotBlank()) video.titleBn else video.title,
                        style = MaterialTheme.typography.labelSmall,
                      )
                    },
                  )
                }
              }
            }
          }
        }
      }

      // Reciter Photo, Surah Info & In-Player Reciter Selector
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
          shape = CircleShape,
          color = Color.Transparent,
          border = BorderStroke(2.5.dp, palette.goldAccent.copy(alpha = 0.85f)),
          shadowElevation = 12.dp,
        ) {
          QariAvatar(qari = qari, size = 156.dp)
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = surah.arabicName,
          fontFamily = AmiriFontFamily,
          fontSize = 32.sp,
          color = palette.goldAccent,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text =
            audioState.customTrackTitle?.takeIf { it.isNotBlank() }
              ?: when (language) {
                AppLanguage.BENGALI -> "${surah.bengaliName} (${surah.englishName})"
                else -> surah.englishName
              },
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text =
            audioState.customReciterName?.takeIf { it.isNotBlank() }
              ?: if (isBn) qari.nameBn else qari.nameEn,
          style = MaterialTheme.typography.bodyLarge,
          color = Color.White.copy(alpha = 0.88f),
          textAlign = TextAlign.Center,
        )

        if (reciters.isNotEmpty()) {
          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.65f)),
            modifier =
              Modifier.testTag("player_reciter_selector_button")
                .clickable { showReciterPickerDialog = true },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.RecordVoiceOver,
                contentDescription = null,
                tint = palette.goldAccent,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isBn) "ক্বারি পরিবর্তন করুন" else "Change Reciter",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
              )
              Spacer(Modifier.width(4.dp))
              Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = null,
                tint = palette.goldAccent,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        if (audioState.isUsingFallbackReciter && !audioState.fallbackReasonText.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.goldAccent.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.7f)),
            modifier = Modifier.testTag("player_fallback_reciter_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.SwapHoriz,
                contentDescription = null,
                tint = palette.goldAccent,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = audioState.fallbackReasonText,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
              )
            }
          }
        }

        if (audioState.errorMessage != null) {
          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xCC5C1212),
            border = BorderStroke(1.dp, Color(0xFFFFB4AB).copy(alpha = 0.5f)),
          ) {
            Text(
              text = audioState.errorMessage,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFFFDAD6),
              textAlign = TextAlign.Center,
            )
          }
        }
        if (dlProgress != null) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "${strings.downloading} ${(dlProgress * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = palette.goldAccent,
          )
        }
      }

      // Seek Bar, Transport Controls & Dual Independent Volume Sliders
      Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
          value = position.toFloat(),
          onValueChange = { if (audioState.durationMs > 0L) onSeekTo(it.toLong()) },
          enabled = audioState.durationMs > 0L,
          valueRange = 0f..duration.toFloat(),
          colors =
            SliderDefaults.colors(
              thumbColor = palette.goldAccent,
              activeTrackColor = palette.goldAccent,
              inactiveTrackColor = Color.White.copy(alpha = 0.25f),
            ),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = formatDuration(position),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
          )
          Text(
            text = formatDuration(audioState.durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onToggleShuffle, modifier = Modifier.testTag("player_shuffle_button")) {
            Icon(
              imageVector = Icons.Filled.Shuffle,
              contentDescription = "Shuffle",
              tint =
                if (audioState.isShuffleEnabled) palette.goldAccent
                else Color.White.copy(alpha = 0.55f),
            )
          }

          IconButton(onClick = onPrevious, modifier = Modifier.testTag("player_prev_button")) {
            Icon(
              imageVector = Icons.Filled.SkipPrevious,
              contentDescription = "Previous Surah",
              tint = Color.White,
              modifier = Modifier.size(36.dp),
            )
          }

          FilledIconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier.size(68.dp).testTag("player_play_pause_button"),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = palette.goldAccent),
          ) {
            if (audioState.isBuffering) {
              CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = Color(0xFF0A241B),
                strokeWidth = 3.dp,
              )
            } else {
              Icon(
                imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (audioState.isPlaying) "Pause" else "Play",
                tint = Color(0xFF0A241B),
                modifier = Modifier.size(36.dp),
              )
            }
          }

          IconButton(onClick = onNext, modifier = Modifier.testTag("player_next_button")) {
            Icon(
              imageVector = Icons.Filled.SkipNext,
              contentDescription = "Next Surah",
              tint = Color.White,
              modifier = Modifier.size(36.dp),
            )
          }

          IconButton(onClick = onToggleRepeat, modifier = Modifier.testTag("player_repeat_button")) {
            val icon =
              when (audioState.repeatMode) {
                RepeatModeState.REPEAT_ONE -> Icons.Filled.RepeatOne
                else -> Icons.Filled.Repeat
              }
            Icon(
              imageVector = icon,
              contentDescription = "Repeat mode",
              tint =
                if (audioState.repeatMode == RepeatModeState.OFF) Color.White.copy(alpha = 0.55f)
                else palette.goldAccent,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        // 1. Quran Volume Slider
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.VolumeUp,
            contentDescription = strings.quranVolumeLabel,
            tint = palette.goldAccent,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = if (isBn) "কুরআন" else "Quran",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.width(54.dp),
          )
          Slider(
            value = audioState.volume,
            onValueChange = onVolumeChange,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f).testTag("player_quran_volume_slider"),
            colors =
              SliderDefaults.colors(
                thumbColor = palette.goldAccent,
                activeTrackColor = palette.goldAccent,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
              ),
          )
          OutlinedButton(
            onClick = onCycleSpeed,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("player_speed_button"),
          ) {
            Text(
              text = "${audioState.playbackSpeed}x",
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        // 2. Background Audio / Ambience Volume Slider
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.GraphicEq,
            contentDescription = strings.ambienceVolumeLabel,
            tint = if (preferences.ambienceEnabled) palette.goldAccent else Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = if (isBn) "আবহ" else "Ambience",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.width(54.dp),
          )
          Slider(
            value = preferences.ambienceVolume,
            onValueChange = onAmbienceVolumeChange,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f).testTag("player_ambience_volume_slider"),
            colors =
              SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White.copy(alpha = 0.8f),
                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
              ),
          )
          Switch(
            checked = preferences.ambienceEnabled,
            onCheckedChange = onToggleAmbience,
          )
        }

        // 3. Independent Scenic Video Sound Control
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Landscape,
            contentDescription = strings.scenicVideoSoundLabel,
            tint =
              if (preferences.scenicVideoEnabled && preferences.scenicVideoSoundEnabled) palette.goldAccent
              else Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = if (isBn) "ভিডিও" else "Video",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.width(54.dp),
          )
          Slider(
            value = preferences.scenicVideoVolume,
            onValueChange = onScenicVideoVolumeChange,
            enabled = preferences.scenicVideoSoundEnabled,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f).testTag("player_video_sound_volume_slider"),
            colors =
              SliderDefaults.colors(
                thumbColor = palette.goldAccent,
                activeTrackColor = palette.goldAccent.copy(alpha = 0.85f),
                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
              ),
          )
          Switch(
            checked = preferences.scenicVideoSoundEnabled,
            onCheckedChange = onScenicVideoSoundChange,
            modifier = Modifier.testTag("player_video_sound_switch"),
          )
        }
      }
    }
  }

  if (showReciterPickerDialog) {
    var reciterSearch by remember { mutableStateOf("") }
    val filteredReciters =
      remember(reciters, reciterSearch) {
        if (reciterSearch.isBlank()) reciters
        else {
          val query = reciterSearch.trim().lowercase()
          reciters.filter {
            it.nameEn.lowercase().contains(query) ||
              it.nameBn.contains(query) ||
              it.countryEn.lowercase().contains(query)
          }
        }
      }

    AlertDialog(
      onDismissRequest = { showReciterPickerDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 20.dp).testTag("player_reciter_picker_dialog"),
      title = { Text(strings.selectQari) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = reciterSearch,
            onValueChange = { reciterSearch = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text(strings.searchQari) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("player_reciter_search_input"),
          )
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(filteredReciters, key = { it.id }) { candidate ->
              val isSelected = candidate.id == qari.id
              val supportsSurah = candidate.supportsSurah(surah.number)
              Surface(
                shape = RoundedCornerShape(14.dp),
                color =
                  if (isSelected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = if (isSelected) BorderStroke(1.dp, palette.goldAccent) else null,
                modifier =
                  Modifier.fillMaxWidth()
                    .testTag("player_reciter_option_${candidate.id}")
                    .clickable {
                      onSelectReciter(candidate.id)
                      showReciterPickerDialog = false
                    },
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  QariAvatar(qari = candidate, size = 42.dp)
                  Spacer(Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = if (isBn) candidate.nameBn else candidate.nameEn,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text =
                        (if (isBn) candidate.countryBn else candidate.countryEn) +
                          if (!supportsSurah) " • Fallback for Surah #${surah.number}" else "",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Filled.Check,
                      contentDescription = "Selected",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showReciterPickerDialog = false }) { Text("Close") }
      },
    )
  }

  if (showSleepTimerDialog) {
    AlertDialog(
      onDismissRequest = { showSleepTimerDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = { Text(strings.sleepTimerLabel) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text =
              if (isBn) "নির্ধারিত সময় শেষে কুরআন ও ব্যাকগ্রাউন্ড অডিও স্বয়ংক্রিয়ভাবে বন্ধ হবে।"
              else "Automatically pauses both Quran recitation and background sound after timer.",
            style = MaterialTheme.typography.bodySmall,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(0, 10, 15, 20, 30, 45, 60).forEach { mins ->
              FilterChip(
                selected =
                  (mins == 0 && audioState.sleepTimerRemainingMs == 0L) ||
                    (mins > 0 && audioState.sleepTimerRemainingMs in ((mins - 1) * 60_000L)..(mins * 60_000L)),
                onClick = {
                  onSetSleepTimer(mins)
                  showSleepTimerDialog = false
                },
                label = {
                  Text(
                    if (mins == 0) (if (isBn) "বন্ধ" else "Off")
                    else "${mins}m"
                  )
                },
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showSleepTimerDialog = false }) { Text("Close") }
      },
    )
  }
}

private fun formatDuration(ms: Long): String {
  if (ms <= 0L) return "00:00"
  val totalSeconds = ms / 1000
  val minutes = totalSeconds / 60
  val seconds = totalSeconds % 60
  return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
