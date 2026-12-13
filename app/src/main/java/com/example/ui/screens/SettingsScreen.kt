package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.IslamicData
import com.example.data.repository.StorageStats
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.UserPreferences
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  strings: AppStrings,
  preferences: UserPreferences,
  storageStats: StorageStats = StorageStats(),
  isOnline: Boolean = true,
  onOpenThemeGallery: () -> Unit = {},
  onLanguageChange: (AppLanguage) -> Unit,
  onThemeModeChange: (AppThemeMode) -> Unit,
  onArabicFontSizeChange: (Float) -> Unit,
  onTranslationFontSizeChange: (Float) -> Unit,
  onShowTafsirChange: (Boolean) -> Unit = {},
  onVerseSyncChange: (Boolean) -> Unit = {},
  onToggleAmbience: (Boolean) -> Unit,
  onQuranVolumeChange: (Float) -> Unit = {},
  onAmbienceVolumeChange: (Float) -> Unit,
  onAllowAmbienceWithQuranChange: (Boolean) -> Unit,
  onDefaultQariChange: (String) -> Unit,
  onDailyGoalChange: (Int) -> Unit,
  onPrayerNotificationsChange: (Boolean) -> Unit,
  onBroadcastNotificationsChange: (Boolean) -> Unit = {},
  onAudioQualityChange: (Boolean) -> Unit,
  onClearTempCache: () -> Unit = {},
  modifier: Modifier = Modifier,
  onDailyListeningGoalChange: (Int) -> Unit = {},
  onScenicVideoChange: (Boolean) -> Unit = {},
  onScenicVideoSoundChange: (Boolean) -> Unit = {},
  onScenicVideoVolumeChange: (Float) -> Unit = {},
  onEpisodeNotificationsChange: (Boolean) -> Unit = {},
) {
  val palette = LocalIslamicPalette.current
  val lang = preferences.language
  val isBn = lang == AppLanguage.BENGALI

  Box(modifier = modifier.fillMaxSize()) {
    IslamicGeometricOverlay(modifier = Modifier.fillMaxSize())

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        Text(
          text = strings.settingsTitle,
          style = MaterialTheme.typography.headlineMedium,
          modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
        )
      }

      // Language Selection
      item {
        SettingsCard(title = strings.languageLabel, border = palette.cardBorder) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AppLanguage.entries.forEach { option ->
              FilterChip(
                selected = preferences.language == option,
                onClick = { onLanguageChange(option) },
                label = { Text(option.nativeName) },
                modifier = Modifier.weight(1f).testTag("lang_chip_${option.code}"),
              )
            }
          }
        }
      }

      // Theme Selection
      item {
        SettingsCard(title = strings.themeLabel, border = palette.cardBorder) {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val themes =
              listOf(
                AppThemeMode.SYSTEM to strings.themeSystem,
                AppThemeMode.LIGHT to strings.themeLight,
                AppThemeMode.DARK to strings.themeDark,
                AppThemeMode.AMOLED_BLACK to "AMOLED",
                AppThemeMode.ISLAMIC_EMERALD to "Emerald",
                AppThemeMode.GOLD_BLACK to "Gold Black",
              )
            themes.forEach { (mode, label) ->
              FilterChip(
                selected = preferences.themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                label = { Text(label) },
                modifier = Modifier.testTag("theme_chip_${mode.name}"),
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Button(onClick = onOpenThemeGallery, modifier = Modifier.fillMaxWidth()) {
            Text(if (isBn) "সব ১০টি থিম দেখুন" else "Open 10-Theme Gallery")
          }
        }
      }

      // Typography Size & Tafsir Controls
      item {
        SettingsCard(
          title = "${strings.arabicFontSizeLabel} & ${strings.translationFontSizeLabel}",
          border = palette.cardBorder,
        ) {
          Text(
            text = strings.arabicPreviewSample,
            fontFamily = AmiriFontFamily,
            fontSize = preferences.arabicFontSize.sp,
            lineHeight = (preferences.arabicFontSize * 1.6f).sp,
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = strings.bengaliPreviewSample,
            fontSize = preferences.translationFontSize.sp,
            lineHeight = (preferences.translationFontSize * 1.5f).sp,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "${strings.arabicFontSizeLabel}: ${preferences.arabicFontSize.toInt()}sp",
            style = MaterialTheme.typography.labelLarge,
          )
          Slider(
            value = preferences.arabicFontSize,
            onValueChange = onArabicFontSizeChange,
            valueRange = 18f..42f,
          )
          Text(
            text = "${strings.translationFontSizeLabel}: ${preferences.translationFontSize.toInt()}sp",
            style = MaterialTheme.typography.labelLarge,
          )
          Slider(
            value = preferences.translationFontSize,
            onValueChange = onTranslationFontSizeChange,
            valueRange = 12f..24f,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.showTafsirLabel, style = MaterialTheme.typography.bodyMedium)
            Switch(checked = preferences.showTafsir, onCheckedChange = onShowTafsirChange)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.verseSyncLabel, style = MaterialTheme.typography.bodyMedium)
            Switch(checked = preferences.verseSyncEnabled, onCheckedChange = onVerseSyncChange)
          }
        }
      }

      // Background Ambience & Mixing Preferences
      item {
        SettingsCard(title = strings.ambientAudioTitle, border = palette.cardBorder) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (preferences.ambienceEnabled) strings.ambientOn else strings.ambientOff,
              style = MaterialTheme.typography.titleMedium,
            )
            Switch(
              checked = preferences.ambienceEnabled,
              onCheckedChange = onToggleAmbience,
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(strings.quranVolumeLabel, style = MaterialTheme.typography.labelLarge)
          Slider(
            value = preferences.quranVolume,
            onValueChange = onQuranVolumeChange,
            valueRange = 0f..1f,
          )
          Text(strings.ambienceVolumeLabel, style = MaterialTheme.typography.labelLarge)
          Slider(
            value = preferences.ambienceVolume,
            onValueChange = onAmbienceVolumeChange,
            valueRange = 0f..1f,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.allowAmbienceWithQuran,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
              checked = preferences.allowAmbienceWithQuran,
              onCheckedChange = onAllowAmbienceWithQuranChange,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.scenicBackgroundLabel,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
              checked = preferences.scenicVideoEnabled,
              onCheckedChange = onScenicVideoChange,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.scenicVideoSoundLabel,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
              checked = preferences.scenicVideoSoundEnabled,
              onCheckedChange = onScenicVideoSoundChange,
              modifier = Modifier.testTag("settings_video_sound_switch"),
            )
          }
          if (preferences.scenicVideoSoundEnabled) {
            Text(strings.scenicVideoVolumeLabel, style = MaterialTheme.typography.labelLarge)
            Slider(
              value = preferences.scenicVideoVolume,
              onValueChange = onScenicVideoVolumeChange,
              valueRange = 0f..1f,
              modifier = Modifier.testTag("settings_video_volume_slider"),
            )
          }
        }
      }

      // Default Qari & Audio Quality
      item {
        SettingsCard(title = strings.defaultQariLabel, border = palette.cardBorder) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            IslamicData.qaris.take(4).forEach { qari ->
              FilterChip(
                selected = preferences.defaultQariId == qari.id,
                onClick = { onDefaultQariChange(qari.id) },
                label = {
                  Text(if (lang == AppLanguage.BENGALI) qari.nameBn else qari.nameEn)
                },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text(strings.audioQualityLabel, style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = preferences.audioQualityHigh,
              onClick = { onAudioQualityChange(true) },
              label = { Text(strings.qualityHigh) },
              modifier = Modifier.weight(1f),
            )
            FilterChip(
              selected = !preferences.audioQualityHigh,
              onClick = { onAudioQualityChange(false) },
              label = { Text(strings.qualityStandard) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Storage & Clear Cache
      item {
        SettingsCard(
          title = if (isBn) "স্টোরেজ ও অফলাইন ক্যাশ" else "Storage & Offline Cache",
          border = palette.cardBorder,
        ) {
          Text(
            text =
              "${if (isOnline) strings.onlineBadgeLabel else strings.offlineBadgeLabel} • ${storageStats.audioTrackCount} audio • ${storageStats.cachedSurahAyahCount} ayahs",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedButton(onClick = onClearTempCache, modifier = Modifier.fillMaxWidth()) {
            Text(if (isBn) "ক্যাশ পরিষ্কার করুন" else "Clear Temp Cache")
          }
        }
      }

      // Daily Goal & Notifications
      item {
        SettingsCard(title = strings.dailyGoalLabel, border = palette.cardBorder) {
          Text(
            text = "${preferences.dailyGoalAyahs} ${strings.ayahsLabel}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Slider(
            value = preferences.dailyGoalAyahs.toFloat(),
            onValueChange = { onDailyGoalChange(it.toInt()) },
            valueRange = 5f..100f,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text =
              if (isBn) "দৈনিক শ্রবণ লক্ষ্য: ${preferences.dailyListeningGoalMinutes} মিনিট"
              else "Daily Listening Goal: ${preferences.dailyListeningGoalMinutes} min",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Slider(
            value = preferences.dailyListeningGoalMinutes.toFloat(),
            onValueChange = { onDailyListeningGoalChange(it.toInt()) },
            valueRange = 5f..120f,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.prayerNotificationsLabel,
              style = MaterialTheme.typography.bodyLarge,
            )
            Switch(
              checked = preferences.prayerNotificationsEnabled,
              onCheckedChange = onPrayerNotificationsChange,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.broadcastNotificationsLabel,
              style = MaterialTheme.typography.bodyLarge,
            )
            Switch(
              checked = preferences.broadcastNotificationsEnabled,
              onCheckedChange = onBroadcastNotificationsChange,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.episodeNotificationsLabel,
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
              checked = preferences.episodeNotificationsEnabled,
              onCheckedChange = onEpisodeNotificationsChange,
              modifier = Modifier.testTag("settings_episode_notifications_switch"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsCard(
  title: String,
  border: androidx.compose.ui.graphics.Color,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, border),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.height(10.dp))
      content()
    }
  }
}
