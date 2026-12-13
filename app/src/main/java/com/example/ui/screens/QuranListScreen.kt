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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookmarkEntity
import com.example.data.local.QuranCatalog
import com.example.data.local.ReadingHistoryEntity
import com.example.data.repository.VerseSearchResult
import com.example.model.AppLanguage
import com.example.model.RevelationType
import com.example.model.SurahInfo
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.components.SurahArtworkImage
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicPalette
import com.example.utils.PrayerTimeCalculator
import kotlinx.coroutines.delay

@Composable
fun QuranListScreen(
  strings: AppStrings,
  language: AppLanguage,
  surahs: List<SurahInfo>,
  bookmarks: List<BookmarkEntity>,
  readingHistory: List<ReadingHistoryEntity>,
  verseSearchResults: List<VerseSearchResult>,
  isSearchingVerses: Boolean,
  onSearchVerses: (String) -> Unit,
  onOpenSurah: (Int, Int) -> Unit,
  onPlaySurah: (Int) -> Unit,
  onRemoveBookmark: (Int, Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var revelationFilter by rememberSaveable { mutableIntStateOf(0) } // 0: All, 1: Makki, 2: Madani
  var searchQuery by rememberSaveable { mutableStateOf("") }

  LaunchedEffect(searchQuery) {
    delay(350)
    onSearchVerses(searchQuery)
  }

  val filteredSurahs =
    surahs.filter { surah ->
      val revMatch =
        when (revelationFilter) {
          1 -> surah.revelationType == RevelationType.MAKKAH
          2 -> surah.revelationType == RevelationType.MADINAH
          else -> true
        }
      val queryMatch =
        if (searchQuery.isBlank()) true
        else {
          val q = searchQuery.trim().lowercase()
          surah.number.toString() == q ||
            surah.englishName.lowercase().contains(q) ||
            surah.bengaliName.contains(q) ||
            surah.bengaliMeaning.contains(q) ||
            surah.englishMeaning.lowercase().contains(q) ||
            surah.arabicName.contains(q)
        }
      revMatch && queryMatch
    }

  Box(modifier = modifier.fillMaxSize()) {
    IslamicGeometricOverlay(modifier = Modifier.fillMaxSize())

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().testTag("quran_search_input"),
        placeholder = { Text(strings.searchSurahOrVerse) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Filled.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
      )

      Spacer(modifier = Modifier.height(10.dp))
      val tabs = listOf(strings.allSurahs, strings.allJuz, strings.bookmarks, strings.readingHistory)
      LazyRow(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(tabs.indices.toList()) { idx ->
          FilterChip(
            selected = selectedTab == idx,
            onClick = { selectedTab = idx },
            label = { Text(tabs[idx]) },
            modifier = Modifier.testTag("quran_tab_$idx"),
          )
        }
      }

      if (selectedTab == 0) {
        Row(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val revOptions = listOf("সব (114)" to 0, strings.makki to 1, strings.madani to 2)
          revOptions.forEach { (label, idx) ->
            FilterChip(
              selected = revelationFilter == idx,
              onClick = { revelationFilter = idx },
              label = { Text(label) },
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      LazyColumn(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        contentPadding = PaddingValues(bottom = 108.dp, top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (searchQuery.trim().length >= 2 && (isSearchingVerses || verseSearchResults.isNotEmpty())) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.searchResults,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              if (isSearchingVerses) {
                Spacer(modifier = Modifier.width(8.dp))
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              }
            }
          }
          items(verseSearchResults.take(8), key = { "vs_${it.surahNumber}_${it.ayahNumber}" }) { match ->
            Card(
              modifier =
                Modifier.fillMaxWidth().clickable { onOpenSurah(match.surahNumber, match.ayahNumber) },
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.45f)),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text(
                  text =
                    if (language == AppLanguage.BENGALI)
                      "${match.surahNameBn} • আয়াত ${PrayerTimeCalculator.toBengaliDigits(match.ayahNumber)}"
                    else "${match.surahNameEn} • Ayah ${match.ayahNumber}",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = match.text,
                  style = MaterialTheme.typography.bodyMedium,
                  maxLines = 3,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        when (selectedTab) {
          0 -> {
            items(filteredSurahs, key = { it.number }) { surah ->
              Card(
                modifier =
                  Modifier.fillMaxWidth()
                    .testTag("surah_item_${surah.number}")
                    .clickable { onOpenSurah(surah.number, 1) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, palette.cardBorder),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  // Peaceful Surah Thumbnail Artwork with Surah Number
                  Box(
                    modifier =
                      Modifier.size(56.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                  ) {
                    SurahArtworkImage(surah = surah, modifier = Modifier.fillMaxSize())
                    Box(
                      modifier =
                        Modifier.fillMaxSize()
                          .background(
                            Brush.verticalGradient(listOf(Color(0x9906281F), Color(0xBB07241B)))
                          )
                    )
                    Text(
                      text =
                        if (language == AppLanguage.BENGALI)
                          PrayerTimeCalculator.toBengaliDigits(surah.number)
                        else surah.number.toString(),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = palette.goldAccent,
                    )
                  }

                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text =
                        when (language) {
                          AppLanguage.BENGALI -> surah.bengaliName
                          AppLanguage.ARABIC -> surah.arabicName
                          AppLanguage.ENGLISH -> surah.englishName
                        },
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.SemiBold,
                    )
                    val revLabel =
                      if (surah.revelationType == RevelationType.MAKKAH) strings.makki else strings.madani
                    val countLabel =
                      if (language == AppLanguage.BENGALI)
                        "${PrayerTimeCalculator.toBengaliDigits(surah.ayahCount)} ${strings.ayahsLabel}"
                      else "${surah.ayahCount} ${strings.ayahsLabel}"
                    val meaning =
                      if (language == AppLanguage.BENGALI) surah.bengaliMeaning else surah.englishMeaning
                    Text(
                      text = "$meaning • $revLabel • $countLabel",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = surah.arabicName,
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  IconButton(
                    onClick = { onPlaySurah(surah.number) },
                    modifier =
                      Modifier.size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .testTag("play_surah_${surah.number}"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.PlayArrow,
                      contentDescription = strings.listenSurah,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }
          1 -> {
            items(QuranCatalog.allJuz, key = { it.number }) { juz ->
              val startSurah =
                surahs.firstOrNull { it.number == juz.startSurah }
                  ?: QuranCatalog.getSurah(juz.startSurah)
              val endSurah =
                surahs.firstOrNull { it.number == juz.endSurah }
                  ?: QuranCatalog.getSurah(juz.endSurah)
              Card(
                modifier =
                  Modifier.fillMaxWidth()
                    .testTag("juz_item_${juz.number}")
                    .clickable { onOpenSurah(juz.startSurah, juz.startAyah) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, palette.cardBorder),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.goldSubtle,
                    modifier = Modifier.size(44.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text =
                          if (language == AppLanguage.BENGALI)
                            PrayerTimeCalculator.toBengaliDigits(juz.number)
                          else juz.number.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text =
                        if (language == AppLanguage.BENGALI)
                          "${strings.juzLabel} ${PrayerTimeCalculator.toBengaliDigits(juz.number)} — ${juz.bengaliName}"
                        else "${strings.juzLabel} ${juz.number} — ${juz.englishName}",
                      style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                      text =
                        if (language == AppLanguage.BENGALI)
                          "${startSurah.bengaliName} (${juz.startAyah}) → ${endSurah.bengaliName} (${juz.endAyah})"
                        else
                          "${startSurah.englishName} (${juz.startAyah}) → ${endSurah.englishName} (${juz.endAyah})",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Text(
                    text = juz.arabicName,
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
          2 -> {
            if (bookmarks.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Filled.Bookmark,
                  message = strings.emptyBookmarks,
                )
              }
            } else {
              items(bookmarks, key = { "${it.surahNumber}_${it.ayahNumber}" }) { bm ->
                Card(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clickable { onOpenSurah(bm.surahNumber, bm.ayahNumber) },
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, palette.cardBorder),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text =
                          if (language == AppLanguage.BENGALI)
                            "${bm.surahNameBn} • আয়াত ${PrayerTimeCalculator.toBengaliDigits(bm.ayahNumber)}"
                          else "${bm.surahNameEn} • Ayah ${bm.ayahNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = bm.arabicPreview,
                        fontFamily = AmiriFontFamily,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = bm.bengaliPreview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    IconButton(onClick = { onRemoveBookmark(bm.surahNumber, bm.ayahNumber) }) {
                      Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove bookmark")
                    }
                  }
                }
              }
            }
          }
          3 -> {
            if (readingHistory.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Filled.History,
                  message = strings.emptyHistory,
                )
              }
            } else {
              items(readingHistory, key = { it.surahNumber }) { item ->
                val surah =
                  surahs.firstOrNull { it.number == item.surahNumber }
                    ?: QuranCatalog.getSurah(item.surahNumber)
                Card(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clickable { onOpenSurah(item.surahNumber, item.lastAyahNumber) },
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, palette.cardBorder),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column {
                      Text(
                        text =
                          if (language == AppLanguage.BENGALI) surah.bengaliName
                          else surah.englishName,
                        style = MaterialTheme.typography.titleMedium,
                      )
                      Text(
                        text =
                          if (language == AppLanguage.BENGALI)
                            "আয়াত ${PrayerTimeCalculator.toBengaliDigits(item.lastAyahNumber)}"
                          else "Ayah ${item.lastAyahNumber}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    Text(
                      text = surah.arabicName,
                      fontFamily = AmiriFontFamily,
                      fontSize = 22.sp,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyStateCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  message: String,
) {
  Card(
    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
        modifier = Modifier.size(44.dp),
      )
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
