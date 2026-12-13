package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AllahNamesData
import com.example.data.local.IslamicData
import com.example.data.local.QuranCatalog
import com.example.data.local.RecentlyPlayedEntity
import com.example.model.AppLanguage
import com.example.model.Ayah
import com.example.model.BroadcastStoryDoc
import com.example.model.GlobalAppSettings
import com.example.model.HadithItem
import com.example.model.HijriDateInfo
import com.example.model.ListeningInsightsSummary
import com.example.model.ListeningStatsCalculator
import com.example.model.PrayerTimesData
import com.example.model.Qari
import com.example.model.QuranPlaylist
import com.example.model.SurahInfo
import com.example.model.UserPreferences
import com.example.ui.components.BroadcastStoriesStrip
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.components.OrnamentalDivider
import com.example.ui.components.QariAvatar
import com.example.ui.components.StoryViewerDialog
import com.example.ui.components.SurahArtworkImage
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicPalette
import com.example.utils.PrayerTimeCalculator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import coil.compose.AsyncImage
import com.example.model.StoryEpisodeDoc
import com.example.model.StorySeriesDoc
import java.util.Locale

@Composable
fun HomeScreen(
  strings: AppStrings,
  preferences: UserPreferences,
  globalSettings: GlobalAppSettings,
  surahs: List<SurahInfo>,
  reciters: List<Qari>,
  prayerTimes: PrayerTimesData,
  hijriDate: HijriDateInfo,
  dailyAyah: Ayah,
  dailyHadith: HadithItem,
  recentlyPlayed: List<RecentlyPlayedEntity>,
  isOnline: Boolean = true,
  activeStories: List<BroadcastStoryDoc> = emptyList(),
  seenStoryIds: Set<String> = emptySet(),
  onMarkStorySeen: (String) -> Unit = {},
  onOpenSurah: (Int, Int) -> Unit,
  onOpenAllSurahs: () -> Unit,
  onOpenReciters: () -> Unit,
  onOpenAudioLibrary: () -> Unit,
  onOpenPlaylists: () -> Unit = {},
  onPlayPlaylist: (QuranPlaylist) -> Unit = {},
  onOpenOnboarding: () -> Unit = {},
  onPlayQariSurah: (String, Int) -> Unit,
  onOpenPrayerTimes: () -> Unit,
  onOpenAllahNames: () -> Unit,
  onOpenRamadan: () -> Unit,
  onOpenQibla: () -> Unit,
  onOpenIslamicTools: () -> Unit,
  modifier: Modifier = Modifier,
  listeningInsights: ListeningInsightsSummary = ListeningInsightsSummary(),
  onContinueListening: () -> Unit = {},
  onOpenStoriesLibrary: () -> Unit = {},
  onPauseQuranForStory: () -> Unit = {},
  storySeries: List<StorySeriesDoc> = emptyList(),
  storyEpisodes: List<StoryEpisodeDoc> = emptyList(),
  onOpenStorySeries: (String) -> Unit = {},
) {
  val palette = LocalIslamicPalette.current
  val lang = preferences.language
  val isBn = lang == AppLanguage.BENGALI
  var viewingStory by remember { mutableStateOf<BroadcastStoryDoc?>(null) }

  val publishedSeries =
    remember(storySeries, storyEpisodes) {
      val now = System.currentTimeMillis()
      storySeries
        .filter { it.isPublishedToUsers() }
        .sortedWith(compareByDescending<StorySeriesDoc> { it.isFeatured }.thenBy { it.sortOrder }.thenByDescending { it.updatedAtMs })
        .map { series ->
          val count = storyEpisodes.count { it.seriesId == series.resolvedId() && it.isVisibleToUsers(now) }
          series to count
        }
    }

  val lastSurah =
    surahs.firstOrNull { it.number == preferences.lastReadSurah }
      ?: QuranCatalog.getSurah(preferences.lastReadSurah)

  Box(modifier = modifier.fillMaxSize()) {
    IslamicGeometricOverlay(modifier = Modifier.fillMaxSize())

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Offline mode banner pill when disconnected
      if (!isOnline) {
        item {
          Surface(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().testTag("home_offline_banner"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.5f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = strings.offlineBadgeLabel,
                tint = palette.goldAccent,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text =
                  if (isBn)
                    "${strings.offlineBadgeLabel} — সংরক্ষিত সূরা, অডিও এবং ইসলামিক টুলস ব্যবহার করুন"
                  else
                    "${strings.offlineBadgeLabel} — Saved Surahs, downloaded audio & tools are available",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
      }

      // Broadcast Stories Strip when active stories exist
      if (activeStories.isNotEmpty()) {
        item {
          BroadcastStoriesStrip(
            stories = activeStories,
            seenIds = seenStoryIds,
            sectionTitle = strings.storiesSectionTitle,
            isBengali = isBn,
            onSelectStory = { story ->
              onMarkStorySeen(story.resolvedId())
              viewingStory = story
            },
            modifier = Modifier.widthIn(max = 760.dp),
            onViewAll = onOpenStoriesLibrary,
          )
        }
      }

      // Audio Stories & Podcasts Carousel (Real Admin-Published Series Only — Zero Sample Data)
      if (publishedSeries.isNotEmpty()) {
        item {
          Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().testTag("home_audio_stories_section")) {
            SectionHeader(
              title = strings.audioStoriesSectionTitle,
              actionText = strings.viewAll,
              onAction = { publishedSeries.firstOrNull()?.first?.resolvedId()?.let(onOpenStorySeries) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              items(publishedSeries, key = { it.first.resolvedId() }) { (series, epCount) ->
                val sId = series.resolvedId()
                Card(
                  modifier =
                    Modifier.width(164.dp)
                      .testTag("home_story_series_card_$sId")
                      .clickable { onOpenStorySeries(sId) },
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.45f)),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Box(
                      modifier =
                        Modifier.fillMaxWidth()
                          .aspectRatio(1f)
                          .clip(RoundedCornerShape(12.dp))
                          .background(
                            Brush.linearGradient(
                              listOf(palette.emeraldGradientStart, palette.emeraldGradientEnd)
                            )
                          ),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (series.coverImageUrl.startsWith("https://", ignoreCase = true)) {
                        AsyncImage(
                          model = series.coverImageUrl,
                          contentDescription = series.title,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.fillMaxSize(),
                        )
                      } else {
                        Icon(
                          imageVector = Icons.Filled.Podcasts,
                          contentDescription = series.title,
                          tint = palette.goldAccent,
                          modifier = Modifier.size(40.dp),
                        )
                      }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                      text = if (isBn && series.titleBn.isNotBlank()) series.titleBn else series.title,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text =
                        listOf(
                          series.creatorName.takeIf { it.isNotBlank() },
                          "$epCount ${if (isBn) "পর্ব" else "ep"}",
                        ).filterNotNull().joinToString(" • "),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 1. Welcome Hero Banner
      item {
        HeroSanctuaryCard(
          strings = strings,
          language = lang,
          globalSettings = globalSettings,
          hijriDate = hijriDate,
          preferences = preferences,
          modifier = Modifier.widthIn(max = 760.dp),
        )
      }

      // Personalization / Tailored Playlists Strip
      item {
        Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
          SectionHeader(
            title = strings.playlistsSectionTitle,
            actionText = strings.viewAll,
            onAction = onOpenPlaylists,
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(IslamicData.tailoredPlaylists, key = { it.id }) { playlist ->
              Card(
                modifier =
                  Modifier.width(178.dp)
                    .testTag("home_playlist_card_${playlist.id}")
                    .clickable { onPlayPlaylist(playlist) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.4f)),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.LibraryMusic,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp),
                    )
                    Icon(
                      imageVector = Icons.Filled.PlayArrow,
                      contentDescription = "Play playlist",
                      tint = palette.goldAccent,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  Text(
                    text = if (isBn) playlist.titleBn else playlist.titleEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = if (isBn) playlist.subtitleBn else playlist.subtitleEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
          if (!preferences.onboardingCompleted) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenOnboarding),
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = palette.goldAccent, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = strings.personalizationTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      // Admin Announcement if configured
      if (globalSettings.announcementText.isNotBlank()) {
        item {
          Surface(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = palette.goldSubtle,
            border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.6f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.Campaign,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = globalSettings.announcementText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
      }

      // 2. Continue Reading
      item {
        Card(
          modifier =
            Modifier.widthIn(max = 760.dp)
              .fillMaxWidth()
              .testTag("continue_reading_card")
              .clickable { onOpenSurah(preferences.lastReadSurah, preferences.lastReadAyah) },
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.5f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(54.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(
                    Brush.linearGradient(
                      listOf(palette.emeraldGradientStart, palette.emeraldGradientEnd)
                    )
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = strings.continueReading,
                tint = palette.goldAccent,
                modifier = Modifier.size(28.dp),
              )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.continueReading,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
              )
              Text(
                text =
                  when (lang) {
                    AppLanguage.BENGALI ->
                      "${lastSurah.bengaliName} • আয়াত ${PrayerTimeCalculator.toBengaliDigits(preferences.lastReadAyah)}"
                    AppLanguage.ARABIC -> "${lastSurah.arabicName} • آية ${preferences.lastReadAyah}"
                    AppLanguage.ENGLISH ->
                      "${lastSurah.englishName} • Ayah ${preferences.lastReadAyah}"
                  },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = lastSurah.arabicName,
                fontFamily = AmiriFontFamily,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Button(
              onClick = { onOpenSurah(preferences.lastReadSurah, preferences.lastReadAyah) },
              modifier = Modifier.testTag("continue_reading_button"),
              colors =
                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text(strings.readNow)
            }
          }
        }
      }

      // 2B. Noor Quran Listening Insights (Real Active Playback Metrics Only)
      item {
        ListeningInsightsCard(
          insights = listeningInsights,
          surahs = surahs,
          reciters = reciters,
          isBengali = isBn,
          onContinueListening = onContinueListening,
          modifier = Modifier.widthIn(max = 760.dp),
        )
      }

      // 3. Daily Quran Card
      item {
        val dailySurah =
          surahs.firstOrNull { it.number == dailyAyah.surahNumber }
            ?: QuranCatalog.getSurah(dailyAyah.surahNumber)
        Card(
          modifier =
            Modifier.widthIn(max = 760.dp)
              .fillMaxWidth()
              .testTag("daily_ayah_card")
              .clickable { onOpenSurah(dailyAyah.surahNumber, dailyAyah.ayahNumber) },
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, palette.cardBorder),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Column(modifier = Modifier.padding(20.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  tint = palette.goldAccent,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = strings.dailyAyah,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
              }
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.goldSubtle,
              ) {
                Text(
                  text =
                    when (lang) {
                      AppLanguage.BENGALI ->
                        "${dailySurah.bengaliName} ${PrayerTimeCalculator.toBengaliDigits(dailyAyah.surahNumber)}:${PrayerTimeCalculator.toBengaliDigits(dailyAyah.ayahNumber)}"
                      else ->
                        "${dailySurah.englishName} ${dailyAyah.surahNumber}:${dailyAyah.ayahNumber}"
                    },
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }

            OrnamentalDivider()

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
              Text(
                text = dailyAyah.arabicText,
                fontFamily = AmiriFontFamily,
                fontSize = 26.sp,
                lineHeight = 46.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth(),
              )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = if (lang == AppLanguage.ENGLISH) dailyAyah.englishText else dailyAyah.bengaliText,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (lang == AppLanguage.BENGALI) {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = dailyAyah.englishText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
              )
            }
          }
        }
      }

      // 4. Surah Library Quick Strip
      item {
        val featuredSurahs =
          listOf(
            surahs.firstOrNull { it.number == globalSettings.featuredSurahNumber },
            surahs.firstOrNull { it.number == 36 },
            surahs.firstOrNull { it.number == 55 },
            surahs.firstOrNull { it.number == 67 },
            surahs.firstOrNull { it.number == 18 },
            surahs.firstOrNull { it.number == 2 },
          ).filterNotNull().distinctBy { it.number }

        Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
          SectionHeader(
            title = strings.surahLibraryTitle,
            actionText = strings.viewAll,
            onAction = onOpenAllSurahs,
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(featuredSurahs, key = { it.number }) { surah ->
              Card(
                modifier =
                  Modifier.width(172.dp)
                    .clickable { onOpenSurah(surah.number, 1) },
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.45f)),
              ) {
                Box(modifier = Modifier.fillMaxWidth().height(118.dp)) {
                  SurahArtworkImage(surah = surah, modifier = Modifier.fillMaxSize())
                  Box(
                    modifier =
                      Modifier.fillMaxSize()
                        .background(
                          Brush.verticalGradient(
                            listOf(Color(0x8806281F), Color(0xE0072019))
                          )
                        )
                  )
                  Column(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = surah.arabicName,
                      fontFamily = AmiriFontFamily,
                      fontSize = 22.sp,
                      color = palette.goldAccent,
                    )
                    Column {
                      Text(
                        text =
                          when (lang) {
                            AppLanguage.BENGALI -> surah.bengaliName
                            AppLanguage.ARABIC -> surah.arabicName
                            AppLanguage.ENGLISH -> surah.englishName
                          },
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text =
                          if (lang == AppLanguage.BENGALI)
                            "${PrayerTimeCalculator.toBengaliDigits(surah.ayahCount)} ${strings.ayahsLabel}"
                          else "${surah.ayahCount} ${strings.ayahsLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 5. Popular Reciters Carousel (reflects Admin edits immediately!)
      item {
        Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
          SectionHeader(
            title = strings.popularQaris,
            actionText = strings.viewAll,
            onAction = onOpenReciters,
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(reciters, key = { it.id }) { qari ->
              Card(
                modifier =
                  Modifier.width(168.dp)
                    .testTag("home_qari_card_${qari.id}")
                    .clickable { onPlayQariSurah(qari.id, 1) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, palette.cardBorder),
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  QariAvatar(qari = qari, size = 68.dp)
                  Spacer(modifier = Modifier.height(10.dp))
                  Text(
                    text =
                      when (lang) {
                        AppLanguage.BENGALI -> qari.nameBn
                        AppLanguage.ARABIC -> qari.nameAr
                        AppLanguage.ENGLISH -> qari.nameEn
                      },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = if (lang == AppLanguage.BENGALI) qari.countryBn else qari.countryEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = strings.listenSurah,
                        style = MaterialTheme.typography.labelSmall,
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

      // 6. Recently Played Recitations
      if (recentlyPlayed.isNotEmpty()) {
        item {
          Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
            SectionHeader(
              title = strings.recentlyPlayed,
              actionText = strings.viewAll,
              onAction = onOpenAudioLibrary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(recentlyPlayed, key = { "${it.qariId}_${it.surahNumber}_${it.id}" }) { item ->
                val surah =
                  surahs.firstOrNull { it.number == item.surahNumber }
                    ?: QuranCatalog.getSurah(item.surahNumber)
                val qari = reciters.firstOrNull { it.id == item.qariId }
                if (qari != null) {
                  Surface(
                    modifier = Modifier.clickable { onPlayQariSurah(qari.id, surah.number) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, palette.cardBorder),
                  ) {
                    Row(
                      modifier = Modifier.padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      QariAvatar(qari = qari, size = 40.dp)
                      Spacer(modifier = Modifier.width(10.dp))
                      Column {
                        Text(
                          text =
                            if (lang == AppLanguage.BENGALI) surah.bengaliName else surah.englishName,
                          style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                          text = if (lang == AppLanguage.BENGALI) qari.nameBn else qari.nameEn,
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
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

      // 7. Audio Library Shortcut Card
      item {
        Card(
          modifier =
            Modifier.widthIn(max = 760.dp)
              .fillMaxWidth()
              .clickable(onClick = onOpenAudioLibrary),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(50.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.GraphicEq,
                  contentDescription = strings.audioLibraryTitle,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.audioLibraryTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = strings.ambientAudioSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      // 8. Daily Islamic Content (Prayer Times, Quick Tools, Ramadan, 99 Names, Daily Hadith)
      item {
        Column(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          SectionHeader(
            title = strings.islamicToolsTitle,
            actionText = strings.viewAll,
            onAction = onOpenIslamicTools,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            QuickActionTile(
              title = strings.qiblaTitle,
              icon = Icons.Filled.Explore,
              onClick = onOpenQibla,
              modifier = Modifier.weight(1f).testTag("quick_qibla"),
            )
            QuickActionTile(
              title = strings.navTools,
              icon = Icons.Filled.Headphones,
              onClick = onOpenIslamicTools,
              modifier = Modifier.weight(1f).testTag("quick_islamic_tools"),
            )
          }

          PrayerOverviewCard(
            strings = strings,
            language = lang,
            prayerTimes = prayerTimes,
            onClick = onOpenPrayerTimes,
          )

          Card(
            modifier =
              Modifier.fillMaxWidth()
                .testTag("home_ramadan_card")
                .clickable(onClick = onOpenRamadan),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.5f)),
          ) {
            Box(modifier = Modifier.fillMaxWidth().height(145.dp)) {
              Image(
                painter = painterResource(id = R.drawable.img_ramadan_crescent),
                contentDescription = strings.ramadanSectionTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .background(
                      Brush.horizontalGradient(
                        listOf(Color(0xD9071F17), Color(0x99071F17), Color.Transparent)
                      )
                    )
              )
              Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = palette.goldAccent.copy(alpha = 0.22f),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.NightsStay,
                      contentDescription = null,
                      tint = palette.goldAccent,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = strings.ramadanSectionTitle,
                      style = MaterialTheme.typography.labelLarge,
                      color = palette.goldAccent,
                    )
                  }
                }
                Column {
                  Text(
                    text =
                      "${strings.suhoorEnds}: ${prayerTimes.suhoorEnd}  •  ${strings.iftarStarts}: ${prayerTimes.iftarTime}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                  )
                  Text(
                    text = strings.khatamTracker,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                  )
                }
              }
            }
          }

          Card(
            modifier =
              Modifier.fillMaxWidth()
                .testTag("home_allah_names_card")
                .clickable(onClick = onOpenAllahNames),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, palette.cardBorder),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              SectionHeader(
                title = strings.namesOfAllah,
                actionText = strings.viewAll,
                onAction = onOpenAllahNames,
              )
              Spacer(modifier = Modifier.height(10.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(AllahNamesData.all99Names.take(6), key = { it.number }) { name ->
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.35f)),
                  ) {
                    Column(
                      modifier = Modifier.width(120.dp).padding(12.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                      Text(
                        text = name.arabic,
                        fontFamily = AmiriFontFamily,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.primary,
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text =
                          if (lang == AppLanguage.BENGALI) name.transliterationBn
                          else name.transliterationEn,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = if (lang == AppLanguage.BENGALI) name.meaningBn else name.meaningEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }
          }

          Card(
            modifier = Modifier.fillMaxWidth().testTag("daily_hadith_card"),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, palette.cardBorder),
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.RecordVoiceOver,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = strings.dailyHadith,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                  text = dailyHadith.arabic,
                  fontFamily = AmiriFontFamily,
                  fontSize = 21.sp,
                  lineHeight = 36.sp,
                  modifier = Modifier.fillMaxWidth(),
                  textAlign = TextAlign.Right,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = if (lang == AppLanguage.ENGLISH) dailyHadith.textEn else dailyHadith.textBn,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text =
                  if (lang == AppLanguage.ENGLISH)
                    "${dailyHadith.narratorEn} • ${dailyHadith.sourceEn}"
                  else "${dailyHadith.narratorBn} • ${dailyHadith.sourceBn}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
          }
        }
      }
    }

    viewingStory?.let { story ->
      StoryViewerDialog(
        story = story,
        onDismiss = { viewingStory = null },
        onAudioOrVideoStart = onPauseQuranForStory,
      )
    }
  }
}

@Composable
private fun ListeningInsightsCard(
  insights: ListeningInsightsSummary,
  surahs: List<SurahInfo>,
  reciters: List<Qari>,
  isBengali: Boolean,
  onContinueListening: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  val maxWeekBarSec =
    (insights.weeklyDays.maxOfOrNull { it.seconds } ?: 0L).coerceAtLeast(1L)
  val recordSeconds = maxOf(insights.bestDaySeconds, insights.longestSessionSeconds)

  Card(
    modifier = modifier.fillMaxWidth().testTag("home_listening_insights_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.55f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Filled.Headphones,
            contentDescription = null,
            tint = palette.goldAccent,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text =
              if (isBengali) "নূর কুরআন শ্রবণ বিশ্লেষণ"
              else "Noor Quran Listening Insights",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = palette.goldSubtle,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.LocalFireDepartment,
              contentDescription = null,
              tint = palette.goldAccent,
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text =
                if (isBengali)
                  "${PrayerTimeCalculator.toBengaliDigits(insights.streakDays)} দিন ধারা"
                else "${insights.streakDays}d Streak",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }

      // Summary Pills (Strictly Derived from Real Listening Seconds)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        InsightStatPill(
          label = if (isBengali) "এই সপ্তাহ" else "This Week",
          value = ListeningStatsCalculator.formatDurationCompact(insights.thisWeekSeconds, isBengali),
          modifier = Modifier.weight(1f).testTag("insight_this_week_value"),
        )
        InsightStatPill(
          label = if (isBengali) "সর্বোচ্চ রেকর্ড" else "Best Record",
          value = ListeningStatsCalculator.formatDurationCompact(recordSeconds, isBengali),
          modifier = Modifier.weight(1f).testTag("insight_record_value"),
        )
        InsightStatPill(
          label = if (isBengali) "আজকের শ্রবণ" else "Today",
          value = ListeningStatsCalculator.formatDurationCompact(insights.todaySeconds, isBengali),
          modifier = Modifier.weight(1f).testTag("insight_today_value"),
        )
      }

      // Visual Circular Arc Progress + Daily Listening Goal Summary
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        val ringTrack = MaterialTheme.colorScheme.surfaceVariant
        val ringFill = palette.goldAccent
        val progressPct = (insights.todayProgressFraction * 100).toInt()
        Box(
          modifier = Modifier.size(64.dp).testTag("insight_circular_progress"),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
              color = ringTrack,
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              style = stroke,
            )
            drawArc(
              color = ringFill,
              startAngle = -90f,
              sweepAngle = 360f * insights.todayProgressFraction.coerceIn(0f, 1f),
              useCenter = false,
              style = stroke,
            )
          }
          Text(
            text = "$progressPct%",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text =
              if (isBengali) "দৈনিক শ্রবণ লক্ষ্য (${insights.dailyGoalMinutes} মিনিট)"
              else "Daily Listening Goal (${insights.dailyGoalMinutes}m)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          LinearProgressIndicator(
            progress = { insights.todayProgressFraction },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
            color = palette.goldAccent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
          )
        }
      }

      // 7-Day Activity Mini Chart
      if (insights.weeklyDays.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth().height(54.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          insights.weeklyDays.forEach { day ->
            val ratio = (day.seconds.toFloat() / maxWeekBarSec.toFloat()).coerceIn(0f, 1f)
            Column(
              modifier = Modifier.weight(1f),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Bottom,
            ) {
              Box(
                modifier = Modifier.width(14.dp).height(34.dp),
                contentAlignment = Alignment.BottomCenter,
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(if (day.seconds > 0L) (6f + ratio * 28f).dp else 4.dp)
                      .clip(RoundedCornerShape(4.dp))
                      .background(
                        when {
                          day.seconds <= 0L -> MaterialTheme.colorScheme.surfaceVariant
                          day.isToday -> palette.goldAccent
                          else -> MaterialTheme.colorScheme.primary
                        }
                      )
                )
              }
              Spacer(Modifier.height(4.dp))
              Text(
                text = if (isBengali) day.shortLabelBn else day.shortLabelEn,
                style = MaterialTheme.typography.labelSmall,
                color =
                  if (day.isToday) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
              )
            }
          }
        }
      }

      // Continue Listening Action
      val resumeSurah =
        if (insights.hasSavedResumeSession)
          surahs.firstOrNull { it.number == insights.lastAudioSurahNumber }
            ?: QuranCatalog.getSurah(insights.lastAudioSurahNumber)
        else null
      val resumeQari =
        if (insights.hasSavedResumeSession)
          reciters.firstOrNull { it.id == insights.lastAudioQariId }
        else null

      Button(
        onClick = onContinueListening,
        modifier = Modifier.fillMaxWidth().testTag("home_continue_listening_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        val posLabel =
          if (insights.lastAudioPositionMs > 0L) {
            val totalSec = insights.lastAudioPositionMs / 1000L
            String.format(Locale.US, " (%02d:%02d)", totalSec / 60L, totalSec % 60L)
          } else ""
        val ctaLabel =
          if (resumeSurah != null) {
            val sName = if (isBengali) resumeSurah.bengaliName else resumeSurah.englishName
            val qName = resumeQari?.let { if (isBengali) it.nameBn else it.nameEn }.orEmpty()
            val detail = if (qName.isNotBlank()) "$sName • $qName$posLabel" else "$sName$posLabel"
            if (isBengali) "পুনরায় শুনুন: $detail" else "Continue Listening: $detail"
          } else {
            if (isBengali) "তেলাওয়াত শুরু করুন" else "Start Listening to Quran"
          }
        Text(
          text = ctaLabel,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun InsightStatPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun HeroSanctuaryCard(
  strings: AppStrings,
  language: AppLanguage,
  globalSettings: GlobalAppSettings,
  hijriDate: HijriDateInfo,
  preferences: UserPreferences,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  val goalProgress =
    (preferences.todayReadAyahs.toFloat() / preferences.dailyGoalAyahs.coerceAtLeast(1))
      .coerceIn(0f, 1f)

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(26.dp),
    border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.55f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_hero_sanctuary),
        contentDescription = strings.appTitle,
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier =
          Modifier.matchParentSize()
            .background(
              Brush.verticalGradient(
                listOf(Color(0xCC06281F), Color(0xBD0A3A2D), Color(0xEB07241B))
              )
            )
      )
      Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.goldAccent.copy(alpha = 0.2f),
          ) {
            Text(
              text =
                when (language) {
                  AppLanguage.BENGALI ->
                    "${PrayerTimeCalculator.toBengaliDigits(hijriDate.day)} ${hijriDate.monthNameBn} ${PrayerTimeCalculator.toBengaliDigits(hijriDate.year)} হিজরি"
                  AppLanguage.ARABIC ->
                    "${hijriDate.day} ${hijriDate.monthNameAr} ${hijriDate.year} هـ"
                  AppLanguage.ENGLISH ->
                    "${hijriDate.day} ${hijriDate.monthNameEn} ${hijriDate.year} AH"
                },
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
              style = MaterialTheme.typography.labelLarge,
              color = palette.goldAccent,
            )
          }
          Text(
            text =
              if (language == AppLanguage.BENGALI) hijriDate.gregorianLabelBn
              else hijriDate.gregorianLabelEn,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
          )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text =
            if (language == AppLanguage.BENGALI && globalSettings.welcomeBannerTitle.isNotBlank())
              globalSettings.welcomeBannerTitle
            else strings.greetingSalam,
          style = MaterialTheme.typography.headlineLarge,
          color = Color.White,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text =
            if (language == AppLanguage.BENGALI && globalSettings.welcomeBannerSubtitle.isNotBlank())
              globalSettings.welcomeBannerSubtitle
            else strings.greetingSubtitle,
          style = MaterialTheme.typography.bodyLarge,
          color = Color.White.copy(alpha = 0.86f),
        )

        Spacer(modifier = Modifier.height(16.dp))
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color.Black.copy(alpha = 0.3f),
          border = BorderStroke(0.8.dp, palette.goldAccent.copy(alpha = 0.35f)),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.dailyGoalTitle,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
              )
              Text(
                text =
                  if (language == AppLanguage.BENGALI)
                    "${PrayerTimeCalculator.toBengaliDigits(preferences.todayReadAyahs)} / ${PrayerTimeCalculator.toBengaliDigits(preferences.dailyGoalAyahs)} ${strings.ayahsLabel}"
                  else "${preferences.todayReadAyahs} / ${preferences.dailyGoalAyahs} ${strings.ayahsLabel}",
                style = MaterialTheme.typography.labelLarge,
                color = palette.goldAccent,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
              progress = { goalProgress },
              modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
              color = palette.goldAccent,
              trackColor = Color.White.copy(alpha = 0.22f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PrayerOverviewCard(
  strings: AppStrings,
  language: AppLanguage,
  prayerTimes: PrayerTimesData,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  val nextName =
    when (prayerTimes.nextPrayerKey) {
      "fajr" -> strings.fajr
      "sunrise" -> strings.sunrise
      "dhuhr" -> strings.dhuhr
      "asr" -> strings.asr
      "maghrib" -> strings.maghrib
      else -> strings.isha
    }

  Card(
    modifier = modifier.fillMaxWidth().testTag("home_prayer_card").clickable(onClick = onClick),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, palette.cardBorder),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.AccessTime,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = strings.prayerOverview,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          text =
            if (language == AppLanguage.BENGALI) prayerTimes.cityLabelBn else prayerTimes.cityLabelEn,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.secondary,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${strings.nextPrayer}: $nextName",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text =
              if (language == AppLanguage.BENGALI) prayerTimes.countdownTextBn
              else prayerTimes.countdownTextEn,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        val slots =
          listOf(
            "fajr" to (strings.fajr to prayerTimes.fajr),
            "dhuhr" to (strings.dhuhr to prayerTimes.dhuhr),
            "asr" to (strings.asr to prayerTimes.asr),
            "maghrib" to (strings.maghrib to prayerTimes.maghrib),
            "isha" to (strings.isha to prayerTimes.isha),
          )
        slots.forEach { (key, pair) ->
          val active = prayerTimes.nextPrayerKey == key
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
              Modifier.clip(RoundedCornerShape(12.dp))
                .background(if (active) palette.goldSubtle else Color.Transparent)
                .padding(horizontal = 6.dp, vertical = 6.dp),
          ) {
            Text(
              text = pair.first,
              style = MaterialTheme.typography.labelSmall,
              color =
                if (active) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = pair.second.substringBefore(" "),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionTile(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  Card(
    modifier = modifier.clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, palette.cardBorder),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
private fun SectionHeader(title: String, actionText: String, onAction: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    TextButton(onClick = onAction) {
      Text(text = actionText, color = MaterialTheme.colorScheme.primary)
    }
  }
}
