package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.IslamicData
import com.example.data.local.QuranCatalog
import com.example.model.AmbienceType
import com.example.model.AppLanguage
import com.example.model.Qari
import com.example.model.UserPreferences
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.components.QariAvatar
import com.example.ui.localization.AppStrings
import com.example.ui.theme.LocalIslamicPalette
import com.example.utils.PrayerTimeCalculator

@Composable
fun QariAndAudioScreen(
  strings: AppStrings,
  preferences: UserPreferences,
  downloadedAudio: List<DownloadedAudioEntity>,
  downloadProgress: Map<String, Float>,
  onSelectDefaultQari: (String) -> Unit,
  onPlayQariSurah: (String, Int) -> Unit,
  onDownloadSurah: (Qari, Int) -> Unit,
  onDeleteDownload: (String, Int) -> Unit,
  onToggleAmbience: (Boolean) -> Unit,
  onSelectAmbienceType: (AmbienceType) -> Unit,
  onAmbienceVolumeChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  val lang = preferences.language
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var qariForSurahPicker by remember { mutableStateOf<Qari?>(null) }

  val filteredQaris =
    if (searchQuery.isBlank()) IslamicData.qaris
    else {
      val q = searchQuery.trim().lowercase()
      IslamicData.qaris.filter {
        it.nameEn.lowercase().contains(q) ||
          it.nameBn.contains(q) ||
          it.nameAr.contains(q) ||
          it.countryEn.lowercase().contains(q) ||
          it.countryBn.contains(q)
      }
    }

  Box(modifier = modifier.fillMaxSize()) {
    IslamicGeometricOverlay(modifier = Modifier.fillMaxSize())

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Background Ambience Card
      item {
        Card(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().testTag("ambience_control_card"),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.45f)),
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
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              val presets =
                listOf(
                  AmbienceType.SERENE_DAWN to strings.ambientSereneDawn,
                  AmbienceType.GENTLE_RAIN to strings.ambientGentleRain,
                  AmbienceType.NIGHT_BREEZE to strings.ambientNightBreeze,
                )
              presets.forEach { (type, label) ->
                FilterChip(
                  selected = preferences.ambienceType == type,
                  onClick = { onSelectAmbienceType(type) },
                  label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  modifier = Modifier.weight(1f),
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.VolumeUp,
                contentDescription = strings.volumeLabel,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Slider(
                value = preferences.ambienceVolume,
                onValueChange = onAmbienceVolumeChange,
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Search Qaris
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().testTag("qari_search_input"),
          placeholder = { Text(strings.searchQari) },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Filled.Close, contentDescription = "Clear")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
        )
      }

      // Qari Directory Cards
      items(filteredQaris, key = { it.id }) { qari ->
        val isDefault = qari.id == preferences.defaultQariId
        Card(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().testTag("qari_card_${qari.id}"),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border =
            BorderStroke(
              width = if (isDefault) 1.5.dp else 1.dp,
              color = if (isDefault) palette.goldAccent else palette.cardBorder,
            ),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              QariAvatar(qari = qari, size = 72.dp)
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text =
                    when (lang) {
                      AppLanguage.BENGALI -> qari.nameBn
                      AppLanguage.ARABIC -> qari.nameAr
                      AppLanguage.ENGLISH -> qari.nameEn
                    },
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    if (lang == AppLanguage.BENGALI) "${qari.countryBn} • ${qari.styleBn}"
                    else "${qari.countryEn} • ${qari.styleEn}",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
              if (isDefault) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = "Default Qari",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = if (lang == AppLanguage.BENGALI) qari.bioBn else qari.bioEn,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = { qariForSurahPicker = qari },
                modifier = Modifier.weight(1f).testTag("qari_play_${qari.id}"),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.listenSurah)
              }
              OutlinedButton(
                onClick = { onSelectDefaultQari(qari.id) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
              ) {
                Text(if (isDefault) "✓ Default" else strings.selectQari, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      }
    }
  }

  // Surah Picker & Offline Download Dialog for selected Qari
  qariForSurahPicker?.let { selectedQari ->
    var surahFilter by remember { mutableStateOf("") }
    val matchingSurahs =
      if (surahFilter.isBlank()) QuranCatalog.allSurahs
      else {
        val f = surahFilter.trim().lowercase()
        QuranCatalog.allSurahs.filter {
          it.number.toString() == f ||
            it.bengaliName.contains(f) ||
            it.englishName.lowercase().contains(f)
        }
      }

    AlertDialog(
      onDismissRequest = { qariForSurahPicker = null },
      title = {
        Text(
          text =
            if (lang == AppLanguage.BENGALI) selectedQari.nameBn else selectedQari.nameEn,
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Column(modifier = Modifier.fillMaxWidth().height(380.dp)) {
          OutlinedTextField(
            value = surahFilter,
            onValueChange = { surahFilter = it },
            placeholder = { Text(strings.searchSurahOrVerse) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(matchingSurahs, key = { it.number }) { surah ->
              val isDl =
                downloadedAudio.any {
                  it.qariId == selectedQari.id && it.surahNumber == surah.number
                }
              val prog = downloadProgress["${selectedQari.id}_${surah.number}"]
              Surface(
                modifier =
                  Modifier.fillMaxWidth().clickable {
                    onPlayQariSurah(selectedQari.id, surah.number)
                    qariForSurahPicker = null
                  },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text =
                        if (lang == AppLanguage.BENGALI)
                          "${PrayerTimeCalculator.toBengaliDigits(surah.number)}. ${surah.bengaliName}"
                        else "${surah.number}. ${surah.englishName}",
                      style = MaterialTheme.typography.titleMedium,
                      modifier = Modifier.weight(1f),
                    )
                    if (isDl) {
                      IconButton(
                        onClick = { onDeleteDownload(selectedQari.id, surah.number) },
                        modifier = Modifier.size(36.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.DeleteOutline,
                          contentDescription = "Delete offline audio",
                          tint = MaterialTheme.colorScheme.primary,
                        )
                      }
                    } else {
                      IconButton(
                        onClick = { onDownloadSurah(selectedQari, surah.number) },
                        modifier = Modifier.size(36.dp),
                      ) {
                        Icon(
                          imageVector =
                            if (isDl) Icons.Filled.DownloadDone else Icons.Filled.Download,
                          contentDescription = strings.downloadOffline,
                        )
                      }
                    }
                  }
                  if (prog != null) {
                    LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth())
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { qariForSurahPicker = null }) { Text("Close") }
      },
    )
  }
}
