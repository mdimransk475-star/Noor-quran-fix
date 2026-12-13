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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.IslamicData
import com.example.data.local.QuranCatalog
import com.example.model.AppLanguage
import com.example.model.QuranPlaylist
import com.example.model.UserPreferences
import com.example.ui.theme.LocalIslamicPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
  preferences: UserPreferences,
  onPlayPlaylist: (QuranPlaylist) -> Unit,
  onOpenSurah: (Int) -> Unit,
  onBack: () -> Unit,
) {
  val isBn = preferences.language == AppLanguage.BENGALI
  val palette = LocalIslamicPalette.current

  val playlists =
    IslamicData.tailoredPlaylists.map { item ->
      if (item.id == "favourites" && preferences.favoriteSurahNumbers.isNotEmpty()) {
        item.copy(surahNumbers = preferences.favoriteSurahNumbers.sorted())
      } else {
        item
      }
    }

  Scaffold(
    topBar = {
      TopAppBar(
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("playlists_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        title = {
          Text(
            text = if (isBn) "বিশেষ কুরআন প্লেলিস্ট" else "Tailored Quran Playlists",
            fontWeight = FontWeight.Bold,
          )
        },
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      items(playlists, key = { it.id }) { playlist ->
        val icon =
          when (playlist.id) {
            "favourites" -> Icons.Rounded.Favorite
            "focus" -> Icons.Rounded.SelfImprovement
            "sleep" -> Icons.Rounded.Bedtime
            "dua_ruqya" -> Icons.Rounded.Healing
            else -> Icons.Rounded.AutoAwesome
          }
        Card(
          modifier = Modifier.fillMaxWidth().testTag("playlist_card_${playlist.id}"),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Box(
                  modifier =
                    Modifier.size(48.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .background(
                        Brush.linearGradient(
                          listOf(palette.emeraldGradientStart, palette.emeraldGradientEnd)
                        )
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(icon, contentDescription = null, tint = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                  Text(
                    text = if (isBn) playlist.titleBn else playlist.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = if (isBn) playlist.subtitleBn else playlist.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(playlist.surahNumbers) { surahNum ->
                val surah = QuranCatalog.getSurah(surahNum)
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.clickable { onOpenSurah(surahNum) },
                ) {
                  Text(
                    text =
                      if (isBn) "$surahNum. ${surah.bengaliName}"
                      else "$surahNum. ${surah.englishName}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text =
                  (if (isBn) "সাউন্ড: ${playlist.recommendedAmbience.titleBn}"
                  else "Ambience: ${playlist.recommendedAmbience.titleEn}") +
                    if (playlist.isSleepPreset) " • 20m Sleep Timer" else "",
                style = MaterialTheme.typography.labelSmall,
                color = palette.goldAccent,
                fontWeight = FontWeight.SemiBold,
              )
              Button(
                onClick = { onPlayPlaylist(playlist) },
                modifier = Modifier.testTag("play_playlist_${playlist.id}"),
              ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(if (isBn) "চালু করুন" else "Play")
              }
            }
          }
        }
      }
    }
  }
}
