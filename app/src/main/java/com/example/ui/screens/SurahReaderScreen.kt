package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.AudioPlaybackState
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.IslamicData
import com.example.data.local.QuranCatalog
import com.example.model.AppLanguage
import com.example.model.Qari
import com.example.model.RevelationType
import com.example.model.SurahInfo
import com.example.model.UserPreferences
import com.example.ui.components.OrnamentalDivider
import com.example.ui.components.SurahArtworkImage
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicPalette
import com.example.ui.viewmodel.QuranReaderViewModel
import com.example.ui.viewmodel.SurahReaderUiState
import com.example.utils.PrayerTimeCalculator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahReaderScreen(
  surahNumber: Int,
  initialAyah: Int,
  surahs: List<SurahInfo>,
  reciters: List<Qari>,
  strings: AppStrings,
  preferences: UserPreferences,
  bookmarks: List<BookmarkEntity>,
  downloadedAudio: List<DownloadedAudioEntity>,
  downloadProgress: Map<String, Float>,
  audioState: AudioPlaybackState? = null,
  onBack: () -> Unit,
  onPlaySurah: (String, Int) -> Unit,
  onDownloadSurah: (Int) -> Unit,
  onArabicFontSizeChange: (Float) -> Unit,
  onTranslationFontSizeChange: (Float) -> Unit,
  onToggleTafsirPref: (Boolean) -> Unit = {},
  onToggleVerseSyncPref: (Boolean) -> Unit = {},
  onToggleFavoriteSurah: (Int) -> Unit = {},
  readerViewModel: QuranReaderViewModel = viewModel(),
) {
  val uiState by readerViewModel.uiState.collectAsStateWithLifecycle()
  val palette = LocalIslamicPalette.current
  val context = LocalContext.current
  @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
  var showFontPanel by remember { mutableStateOf(false) }
  val expandedTafsirMap = remember { mutableStateMapOf<Int, Boolean>() }

  val surahInfo =
    surahs.firstOrNull { it.number == surahNumber } ?: QuranCatalog.getSurah(surahNumber)
  val isFavSurah = surahNumber in preferences.favoriteSurahNumbers
  val defaultQari =
    reciters.firstOrNull { it.id == preferences.defaultQariId }
      ?: reciters.firstOrNull()
      ?: IslamicData.qaris.first()
  val isDownloaded =
    downloadedAudio.any { it.qariId == defaultQari.id && it.surahNumber == surahNumber }
  val dlProgress = downloadProgress["${defaultQari.id}_$surahNumber"]

  LaunchedEffect(surahNumber, initialAyah) {
    readerViewModel.loadSurah(surahNumber, initialAyah)
  }

  val listState = rememberLazyListState()
  LaunchedEffect(uiState, initialAyah) {
    if (uiState is SurahReaderUiState.Success && initialAyah > 1) {
      val idx = (initialAyah).coerceAtMost((uiState as SurahReaderUiState.Success).ayahs.size)
      listState.scrollToItem(idx)
    }
  }

  // Live synchronized auto-scroll when Surah recitation is playing
  val syncedActiveAyah =
    if (
      audioState != null &&
        audioState.hasActiveTrack &&
        audioState.isPlaying &&
        audioState.surahNumber == surahNumber &&
        preferences.verseSyncEnabled
    ) {
      audioState.estimatedActiveAyah
    } else {
      null
    }

  LaunchedEffect(syncedActiveAyah) {
    if (syncedActiveAyah != null && uiState is SurahReaderUiState.Success) {
      val targetIndex = syncedActiveAyah.coerceIn(1, (uiState as SurahReaderUiState.Success).ayahs.size)
      listState.animateScrollToItem(targetIndex)
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text =
                when (preferences.language) {
                  AppLanguage.BENGALI -> surahInfo.bengaliName
                  AppLanguage.ARABIC -> surahInfo.arabicName
                  AppLanguage.ENGLISH -> surahInfo.englishName
                },
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "${surahInfo.arabicName} • ${surahInfo.ayahCount} ${strings.ayahsLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(
            onClick = { onToggleFavoriteSurah(surahNumber) },
            modifier = Modifier.testTag("reader_favorite_button"),
          ) {
            Icon(
              imageVector = if (isFavSurah) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
              contentDescription = "Favorite Surah",
              tint = if (isFavSurah) palette.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = { showFontPanel = !showFontPanel },
            modifier = Modifier.testTag("reader_font_toggle"),
          ) {
            Icon(Icons.Filled.FormatSize, contentDescription = "Font size settings")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      AnimatedVisibility(visible = showFontPanel) {
        Surface(
          modifier =
            Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.5f)),
          tonalElevation = 4.dp,
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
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
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.showTafsirLabel,
                style = MaterialTheme.typography.bodyMedium,
              )
              Switch(
                checked = preferences.showTafsir,
                onCheckedChange = onToggleTafsirPref,
                modifier = Modifier.testTag("reader_tafsir_switch"),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.verseSyncLabel,
                style = MaterialTheme.typography.bodyMedium,
              )
              Switch(
                checked = preferences.verseSyncEnabled,
                onCheckedChange = onToggleVerseSyncPref,
                modifier = Modifier.testTag("reader_verse_sync_switch"),
              )
            }
          }
        }
      }

      when (val state = uiState) {
        is SurahReaderUiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
          }
        }
        is SurahReaderUiState.Error -> {
          Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = state.message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(12.dp))
              Button(onClick = { readerViewModel.loadSurah(surahNumber, initialAyah) }) {
                Text(strings.retry)
              }
            }
          }
        }
        is SurahReaderUiState.Success -> {
          LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // Surah Ornamental Header Card with Peaceful Background Image
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.55f)),
              ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                  SurahArtworkImage(
                    surah = surahInfo,
                    modifier = Modifier.matchParentSize(),
                  )
                  Box(
                    modifier =
                      Modifier.matchParentSize()
                        .background(
                          Brush.verticalGradient(
                            listOf(
                              Color(0xCF06281F),
                              Color(0xC20A3A2D),
                              Color(0xEB07241B),
                            )
                          )
                        )
                  )
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text = surahInfo.arabicName,
                      fontFamily = AmiriFontFamily,
                      fontSize = 34.sp,
                      color = palette.goldAccent,
                    )
                    Text(
                      text = "${surahInfo.bengaliName} (${surahInfo.englishName})",
                      style = MaterialTheme.typography.titleLarge,
                      color = Color.White,
                    )
                    val rev =
                      if (surahInfo.revelationType == RevelationType.MAKKAH) strings.makki
                      else strings.madani
                    Text(
                      text =
                        "${surahInfo.bengaliMeaning} • $rev • ${surahInfo.ayahCount} ${strings.ayahsLabel} • ${strings.juzLabel} ${surahInfo.juzStart}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = Color.White.copy(alpha = 0.85f),
                      textAlign = TextAlign.Center,
                    )
                    if (surahNumber != 1 && surahNumber != 9) {
                      Spacer(modifier = Modifier.height(14.dp))
                      Text(
                        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                        fontFamily = AmiriFontFamily,
                        fontSize = 26.sp,
                        color = Color.White,
                      )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      Button(
                        onClick = { onPlaySurah(defaultQari.id, surahNumber) },
                        modifier = Modifier.weight(1f).testTag("reader_play_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.goldAccent),
                        shape = RoundedCornerShape(14.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.PlayArrow,
                          contentDescription = null,
                          tint = Color(0xFF0A241B),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.listenSurah, color = Color(0xFF0A241B))
                      }
                      OutlinedButton(
                        onClick = { onDownloadSurah(surahNumber) },
                        modifier = Modifier.weight(1f).testTag("reader_download_button"),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                      ) {
                        Icon(
                          imageVector =
                            if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                          contentDescription = null,
                          tint = Color.White,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text =
                            when {
                              dlProgress != null -> strings.downloading
                              isDownloaded -> strings.downloaded
                              else -> strings.downloadOffline
                            },
                          color = Color.White,
                        )
                      }
                    }
                    if (dlProgress != null) {
                      Spacer(modifier = Modifier.height(8.dp))
                      LinearProgressIndicator(
                        progress = { dlProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.goldAccent,
                      )
                    }
                  }
                }
              }
            }

            // Ayahs List
            items(state.ayahs, key = { it.ayahNumber }) { ayah ->
              val isSelected = state.selectedAyahNumber == ayah.ayahNumber
              val isLiveAudioAyah = syncedActiveAyah == ayah.ayahNumber
              val isHighlighted = isSelected || isLiveAudioAyah
              val isBookmarked =
                bookmarks.any {
                  it.surahNumber == ayah.surahNumber && it.ayahNumber == ayah.ayahNumber
                }
              val tafsirExpanded = expandedTafsirMap[ayah.ayahNumber] == true
              val isBn = preferences.language == AppLanguage.BENGALI
              val tafsirBody =
                when {
                  isBn && ayah.tafsirBn.isNotBlank() -> ayah.tafsirBn
                  !isBn && ayah.tafsirEn.isNotBlank() -> ayah.tafsirEn
                  else ->
                    IslamicData.getConciseTafsir(
                      surahNumber = surahNumber,
                      ayahNumber = ayah.ayahNumber,
                      isBengali = isBn,
                      surahNameBn = surahInfo.bengaliName,
                      surahNameEn = surahInfo.englishName,
                    )
                }

              Card(
                modifier =
                  Modifier.fillMaxWidth()
                    .testTag("ayah_card_${ayah.ayahNumber}")
                    .clickable { readerViewModel.selectAyah(ayah.ayahNumber) },
                shape = RoundedCornerShape(20.dp),
                colors =
                  CardDefaults.cardColors(
                    containerColor =
                      when {
                        isLiveAudioAyah -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.52f)
                        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.surface
                      }
                  ),
                border =
                  BorderStroke(
                    width = if (isHighlighted) 1.5.dp else 1.dp,
                    color = if (isHighlighted) palette.goldAccent else palette.cardBorder,
                  ),
              ) {
                Column(modifier = Modifier.padding(18.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Surface(
                        shape = CircleShape,
                        color = palette.goldSubtle,
                        border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.5f)),
                      ) {
                        Text(
                          text =
                            if (preferences.language == AppLanguage.BENGALI)
                              PrayerTimeCalculator.toBengaliDigits(ayah.ayahNumber)
                            else ayah.ayahNumber.toString(),
                          modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                          style = MaterialTheme.typography.labelLarge,
                          color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                      }
                      if (isLiveAudioAyah) {
                        Surface(
                          shape = RoundedCornerShape(999.dp),
                          color = palette.goldAccent.copy(alpha = 0.22f),
                          modifier = Modifier.testTag("ayah_live_badge_${ayah.ayahNumber}"),
                        ) {
                          Text(
                            text = strings.nowPlaying,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.goldAccent,
                          )
                        }
                      }
                    }

                    Row {
                      IconButton(
                        onClick = {
                          val textToCopy =
                            "${ayah.arabicText}\n\n${ayah.bengaliText}\n${ayah.englishText}\n— ${surahInfo.bengaliName} (${ayah.surahNumber}:${ayah.ayahNumber})"
                          clipboard.setText(AnnotatedString(textToCopy))
                          Toast.makeText(context, strings.copiedVerse, Toast.LENGTH_SHORT).show()
                        }
                      ) {
                        Icon(
                          imageVector = Icons.Filled.ContentCopy,
                          contentDescription = "Copy verse",
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                      IconButton(
                        onClick = { readerViewModel.toggleBookmark(ayah, isBookmarked) },
                        modifier = Modifier.testTag("bookmark_ayah_${ayah.ayahNumber}"),
                      ) {
                        Icon(
                          imageVector =
                            if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                          contentDescription = "Bookmark verse",
                          tint =
                            if (isBookmarked) palette.goldAccent
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                  }

                  Spacer(modifier = Modifier.height(10.dp))

                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                      text = ayah.arabicText,
                      fontFamily = AmiriFontFamily,
                      fontSize = preferences.arabicFontSize.sp,
                      lineHeight = (preferences.arabicFontSize * 1.75f).sp,
                      color = MaterialTheme.colorScheme.onSurface,
                      textAlign = TextAlign.Right,
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }

                  OrnamentalDivider()

                  if (ayah.bengaliText.isNotBlank()) {
                    Text(
                      text = ayah.bengaliText,
                      fontSize = preferences.translationFontSize.sp,
                      lineHeight = (preferences.translationFontSize * 1.55f).sp,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                  }
                  if (ayah.englishText.isNotBlank()) {
                    Text(
                      text = ayah.englishText,
                      fontSize = (preferences.translationFontSize - 1f).coerceAtLeast(12f).sp,
                      lineHeight = (preferences.translationFontSize * 1.45f).sp,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }

                  if (preferences.showTafsir) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                      border = BorderStroke(0.8.dp, palette.goldAccent.copy(alpha = 0.35f)),
                      modifier =
                        Modifier.fillMaxWidth()
                          .testTag("ayah_tafsir_toggle_${ayah.ayahNumber}")
                          .clickable {
                            expandedTafsirMap[ayah.ayahNumber] = !tafsirExpanded
                          },
                    ) {
                      Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                              imageVector = Icons.Filled.MenuBook,
                              contentDescription = null,
                              tint = MaterialTheme.colorScheme.primary,
                              modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                              text = if (isBn) "তাফসীর" else "Tafsir",
                              style = MaterialTheme.typography.labelLarge,
                              fontWeight = FontWeight.SemiBold,
                              color = MaterialTheme.colorScheme.primary,
                            )
                          }
                          Icon(
                            imageVector =
                              if (tafsirExpanded) Icons.Filled.ExpandLess
                              else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle Tafsir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        AnimatedVisibility(visible = tafsirExpanded) {
                          Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                              text = tafsirBody,
                              style = MaterialTheme.typography.bodyMedium,
                              color = MaterialTheme.colorScheme.onSurface,
                              modifier = Modifier.testTag("ayah_tafsir_body_${ayah.ayahNumber}"),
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
      }
    }
  }
}
