package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AudioPlaybackState
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.QuranCatalog
import com.example.model.AmbienceType
import com.example.model.AppLanguage
import com.example.model.BackgroundAudioTrack
import com.example.model.BackgroundVideoAsset
import com.example.model.Qari
import com.example.model.QuranAudioTrack
import com.example.model.SurahInfo
import com.example.model.UserPreferences
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.components.QariAvatar
import com.example.ui.localization.AppStrings
import com.example.ui.theme.LocalIslamicPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioLibraryScreen(
  strings: AppStrings,
  preferences: UserPreferences,
  audioState: AudioPlaybackState,
  surahs: List<SurahInfo>,
  reciters: List<Qari>,
  quranAudioTracks: List<QuranAudioTrack>,
  backgroundAudioTracks: List<BackgroundAudioTrack>,
  downloadedAudio: List<DownloadedAudioEntity>,
  onOpenFullPlayer: () -> Unit,
  onPlayUploadedTrack: (QuranAudioTrack) -> Unit,
  onPlayQariSurah: (String, Int) -> Unit,
  onToggleAmbience: (Boolean) -> Unit,
  onSelectAmbienceType: (AmbienceType) -> Unit,
  onAmbienceVolumeChange: (Float) -> Unit,
  onQuranVolumeChange: (Float) -> Unit,
  onToggleMixWithQuran: (Boolean) -> Unit,
  onPlayCloudBackgroundTrack: (BackgroundAudioTrack) -> Unit,
  modifier: Modifier = Modifier,
  backgroundVideos: List<BackgroundVideoAsset> = emptyList(),
  onSelectScenicId: (String) -> Unit = {},
  onScenicVideoSoundChange: (Boolean) -> Unit = {},
  onScenicVideoVolumeChange: (Float) -> Unit = {},
) {
  val palette = LocalIslamicPalette.current
  val lang = preferences.language
  val isBn = lang == AppLanguage.BENGALI

  val filteredQuranTracks =
    remember(quranAudioTracks) {
      quranAudioTracks.filter {
        it.audioCategory.isBlank() || it.audioCategory == QuranAudioTrack.AUDIO_CATEGORY_QURAN
      }
    }
  val activeBgTracks =
    remember(backgroundAudioTracks) {
      backgroundAudioTracks.filter {
        it.isActive &&
          (it.audioCategory.isBlank() ||
            it.audioCategory == BackgroundAudioTrack.AUDIO_CATEGORY_BACKGROUND)
      }
    }
  val activeVideos =
    remember(backgroundVideos) {
      backgroundVideos.filter { it.isActive }.sortedWith(compareBy({ it.sortOrder }, { it.title }))
    }

  Box(modifier = modifier.fillMaxSize()) {
    IslamicGeometricOverlay(modifier = Modifier.fillMaxSize())

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        Row(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.audioLibraryTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
          )
          if (audioState.hasActiveTrack) {
            Button(onClick = onOpenFullPlayer, shape = RoundedCornerShape(14.dp)) {
              Icon(Icons.Filled.Headphones, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.nowPlaying)
            }
          }
        }
      }

      // Background Audio Library & Simultaneous Mixing Mixer
      item {
        Card(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().testTag("ambience_control_card"),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.5f)),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                  imageVector = Icons.Filled.MusicNote,
                  contentDescription = null,
                  tint = palette.goldAccent,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = strings.ambientAudioTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = strings.ambientAudioSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = preferences.ambienceEnabled,
                onCheckedChange = onToggleAmbience,
                modifier = Modifier.testTag("ambience_switch"),
              )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = strings.allowAmbienceWithQuran,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.weight(1f),
                )
                Switch(
                  checked = preferences.allowAmbienceWithQuran,
                  onCheckedChange = onToggleMixWithQuran,
                  modifier = Modifier.testTag("mix_with_quran_switch"),
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AmbienceType.entries.forEach { type ->
                FilterChip(
                  selected =
                    preferences.ambienceEnabled &&
                      audioState.activeBackgroundTrackId == null &&
                      preferences.ambienceType == type,
                  onClick = {
                    onSelectAmbienceType(type)
                    if (!preferences.ambienceEnabled) onToggleAmbience(true)
                  },
                  label = {
                    Text(
                      text = if (isBn) type.titleBn else type.titleEn,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  },
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            // Independent Background Audio Volume
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = strings.ambienceVolumeLabel,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.ambienceVolumeLabel,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.width(120.dp),
              )
              Slider(
                value = preferences.ambienceVolume,
                onValueChange = onAmbienceVolumeChange,
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f),
              )
            }

            // Independent Quran Recitation Volume
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.VolumeUp,
                contentDescription = strings.quranVolumeLabel,
                tint = palette.goldAccent,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.quranVolumeLabel,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.width(120.dp),
              )
              Slider(
                value = preferences.quranVolume,
                onValueChange = onQuranVolumeChange,
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f).testTag("audio_lib_quran_volume_slider"),
              )
            }

            // Independent Scenic Video Sound Switch & Volume
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Landscape,
                contentDescription = strings.scenicVideoSoundLabel,
                tint =
                  if (preferences.scenicVideoSoundEnabled) palette.goldAccent
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.scenicVideoSoundLabel,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.width(120.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Slider(
                value = preferences.scenicVideoVolume,
                onValueChange = onScenicVideoVolumeChange,
                enabled = preferences.scenicVideoSoundEnabled,
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f).testTag("audio_lib_video_volume_slider"),
              )
              Switch(
                checked = preferences.scenicVideoSoundEnabled,
                onCheckedChange = onScenicVideoSoundChange,
                modifier = Modifier.testTag("audio_lib_video_sound_switch"),
              )
            }

            // Admin-Uploaded Background Audio Tracks (Strictly separated from Quran Recitations)
            if (activeBgTracks.isNotEmpty()) {
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text =
                  if (isBn) "অ্যাডমিন সংযুক্ত ব্যাকগ্রাউন্ড অডিও"
                  else "Cloud Background Audio Tracks",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activeBgTracks.forEach { track ->
                  val isPlayingThis =
                    preferences.ambienceEnabled &&
                      (audioState.activeBackgroundTrackId == track.id ||
                        audioState.activeBackgroundTrackId == track.docId)
                  Surface(
                    modifier =
                      Modifier.fillMaxWidth()
                        .testTag("bg_audio_track_${track.id}")
                        .clickable { onPlayCloudBackgroundTrack(track) },
                    shape = RoundedCornerShape(14.dp),
                    color =
                      if (isPlayingThis) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border =
                      if (isPlayingThis) BorderStroke(1.dp, palette.goldAccent) else null,
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                      )
                      Spacer(modifier = Modifier.width(10.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text =
                            if (isBn && track.titleBn.isNotBlank()) track.titleBn
                            else track.title,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                          text = track.category,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Icon(
                        imageVector =
                          if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlayingThis) "Stop" else "Play",
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }
              }
            }

            if (activeVideos.isNotEmpty()) {
              Spacer(modifier = Modifier.height(12.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.Landscape,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = if (isBn) "সিনিক ব্যাকগ্রাউন্ড ভিডিও" else "Scenic Background Videos",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                activeVideos.forEach { video ->
                  val key = "video_${video.resolvedId()}"
                  FilterChip(
                    selected = preferences.selectedScenicId == key,
                    onClick = {
                      onSelectScenicId(key)
                      if (video.hasAudio) {
                        onScenicVideoSoundChange(!video.defaultMuted)
                        onScenicVideoVolumeChange(video.defaultVolume.coerceIn(0f, 1f))
                      } else {
                        onScenicVideoSoundChange(false)
                      }
                    },
                    label = {
                      val base = if (isBn && video.titleBn.isNotBlank()) video.titleBn else video.title
                      Text(if (video.hasAudio) "$base • 🔊" else base)
                    },
                  )
                }
              }
            }
          }
        }
      }

      // Admin-Uploaded Quran Audio Catalog
      if (filteredQuranTracks.isNotEmpty()) {
        item {
          Text(
            text =
              if (isBn) "বিশেষ কুরআন অডিও সংগ্রহ"
              else "Uploaded Quran Recitations",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
          )
        }
        items(filteredQuranTracks, key = { it.id }) { track ->
          val qari = reciters.firstOrNull { it.id == track.reciterId }
          val surah =
            surahs.firstOrNull { it.number == track.surahNumber }
              ?: QuranCatalog.getSurah(track.surahNumber)
          Card(
            modifier =
              Modifier.widthIn(max = 760.dp)
                .fillMaxWidth()
                .testTag("quran_audio_track_${track.id}")
                .clickable { onPlayUploadedTrack(track) },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, palette.cardBorder),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (qari != null) {
                QariAvatar(qari = qari, size = 48.dp)
              } else {
                Icon(Icons.Filled.Headphones, contentDescription = null, modifier = Modifier.size(40.dp))
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  text =
                    "${if (isBn) surah.bengaliName else surah.englishName} • ${track.audioType}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = { onPlayUploadedTrack(track) }) {
                Icon(Icons.Filled.PlayArrow, contentDescription = strings.listenSurah)
              }
            }
          }
        }
      }

      // Offline Saved Surahs
      item {
        Text(
          text =
            if (isBn)
              "অফলাইনে সংরক্ষিত তেলাওয়াত (${downloadedAudio.size})"
            else "Offline Saved Recitations (${downloadedAudio.size})",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
        )
      }

      if (downloadedAudio.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, palette.cardBorder),
          ) {
            Text(
              text =
                if (isBn)
                  "ক্বারি বিভাগ বা সূরা রিডার থেকে যেকোনো সূরা অফলাইন শোনার জন্য ডাউনলোড করুন।"
                else "Download any Surah from Reciters or the Surah Reader for offline listening.",
              modifier = Modifier.padding(18.dp),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(downloadedAudio, key = { "dl_${it.qariId}_${it.surahNumber}" }) { dl ->
          val surah =
            surahs.firstOrNull { it.number == dl.surahNumber }
              ?: QuranCatalog.getSurah(dl.surahNumber)
          val qari = reciters.firstOrNull { it.id == dl.qariId }
          Card(
            modifier =
              Modifier.widthIn(max = 760.dp)
                .fillMaxWidth()
                .clickable { onPlayQariSurah(dl.qariId, dl.surahNumber) },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, palette.cardBorder),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (qari != null) QariAvatar(qari = qari, size = 44.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isBn) surah.bengaliName else surah.englishName,
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = (qari?.let { if (isBn) it.nameBn else it.nameEn } ?: dl.qariId),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = { onPlayQariSurah(dl.qariId, dl.surahNumber) }) {
                Icon(Icons.Filled.PlayArrow, contentDescription = strings.listenSurah)
              }
            }
          }
        }
      }
    }
  }
}
