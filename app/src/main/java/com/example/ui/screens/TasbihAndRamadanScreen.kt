package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.IslamicData
import com.example.model.AppLanguage
import com.example.model.DuaCategory
import com.example.model.HijriDateInfo
import com.example.model.PrayerTimesData
import com.example.model.UserPreferences
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicPalette
import com.example.utils.PrayerTimeCalculator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbihScreen(
  strings: AppStrings,
  language: AppLanguage,
  todayTotal: Int,
  onIncrementDailyTotal: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val palette = LocalIslamicPalette.current
  val haptic = LocalHapticFeedback.current

  val presets =
    listOf(
      Triple("سُبْحَانَ اللَّهِ", "সুবহানাল্লাহ • SubhanAllah", 33),
      Triple("الْحَمْدُ لِلَّهِ", "আলহামদুলিল্লাহ • Alhamdulillah", 33),
      Triple("اللَّهُ أَكْبَرُ", "আল্লাহু আকবার • Allahu Akbar", 34),
      Triple("أَسْتَغْفِرُ اللَّهَ", "আস্তাগফিরুল্লাহ • Astaghfirullah", 100),
      Triple("لَا إِلَهَ إِلَّا اللَّهُ", "লা ইলাহা ইল্লাল্লাহ", 100),
    )

  var selectedPresetIdx by rememberSaveable { mutableIntStateOf(0) }
  var currentCount by rememberSaveable { mutableIntStateOf(0) }
  val activePreset = presets[selectedPresetIdx]
  val target = activePreset.third
  val animatedProgress by animateFloatAsState(
    targetValue = (currentCount.toFloat() / target).coerceIn(0f, 1f),
    label = "tasbih_ring",
  )

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.tasbihTitle) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(presets.indices.toList()) { idx ->
          FilterChip(
            selected = selectedPresetIdx == idx,
            onClick = {
              selectedPresetIdx = idx
              currentCount = 0
            },
            label = { Text(presets[idx].second) },
          )
        }
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = activePreset.first,
          fontFamily = AmiriFontFamily,
          fontSize = 36.sp,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = activePreset.second,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(24.dp))

        Box(
          modifier =
            Modifier.size(230.dp)
              .clip(CircleShape)
              .testTag("tasbih_tap_circle")
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentCount = if (currentCount >= target) 1 else currentCount + 1
                onIncrementDailyTotal()
              },
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier.fillMaxSize(),
            strokeWidth = 12.dp,
            color = palette.goldAccent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
          )
          Surface(
            modifier = Modifier.size(190.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            border = BorderStroke(1.5.dp, palette.goldAccent.copy(alpha = 0.6f)),
          ) {
            Column(
              modifier = Modifier.fillMaxSize(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Text(
                text =
                  if (language == AppLanguage.BENGALI)
                    PrayerTimeCalculator.toBengaliDigits(currentCount)
                  else currentCount.toString(),
                style = MaterialTheme.typography.displayLarge,
                fontSize = 54.sp,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text =
                  if (language == AppLanguage.BENGALI)
                    "/ ${PrayerTimeCalculator.toBengaliDigits(target)}"
                  else "/ $target",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = strings.tapToCount,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.widthIn(max = 500.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = palette.goldSubtle,
        ) {
          Text(
            text =
              if (language == AppLanguage.BENGALI)
                "${strings.todayTotal}: ${PrayerTimeCalculator.toBengaliDigits(todayTotal)}"
              else "${strings.todayTotal}: $todayTotal",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            style = MaterialTheme.typography.titleMedium,
          )
        }
        OutlinedButton(onClick = { currentCount = 0 }, modifier = Modifier.testTag("tasbih_reset")) {
          Icon(Icons.Filled.Refresh, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.resetCount)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HijriCalendarScreen(
  strings: AppStrings,
  language: AppLanguage,
  hijriDate: HijriDateInfo,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val palette = LocalIslamicPalette.current

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.hijriCalendarTitle) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        Card(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.55f)),
        ) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    listOf(palette.emeraldGradientStart, palette.emeraldGradientEnd)
                  )
                )
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "${hijriDate.day} ${hijriDate.monthNameAr} ${hijriDate.year}",
              fontFamily = AmiriFontFamily,
              fontSize = 30.sp,
              color = palette.goldAccent,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text =
                if (language == AppLanguage.BENGALI)
                  "${PrayerTimeCalculator.toBengaliDigits(hijriDate.day)} ${hijriDate.monthNameBn} ${PrayerTimeCalculator.toBengaliDigits(hijriDate.year)} হিজরি"
                else "${hijriDate.day} ${hijriDate.monthNameEn} ${hijriDate.year} AH",
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
            )
            Text(
              text =
                if (language == AppLanguage.BENGALI) hijriDate.gregorianLabelBn
                else hijriDate.gregorianLabelEn,
              style = MaterialTheme.typography.bodyLarge,
              color = Color.White.copy(alpha = 0.85f),
            )
          }
        }
      }

      items(IslamicData.islamicEvents, key = { "${it.hijriMonth}_${it.hijriDay}" }) { ev ->
        Card(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, palette.cardBorder),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(shape = RoundedCornerShape(12.dp), color = palette.goldSubtle) {
              Text(
                text =
                  if (language == AppLanguage.BENGALI)
                    "${PrayerTimeCalculator.toBengaliDigits(ev.hijriDay)}/${PrayerTimeCalculator.toBengaliDigits(ev.hijriMonth)}"
                  else "${ev.hijriDay}/${ev.hijriMonth}",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (language == AppLanguage.BENGALI) ev.titleBn else ev.titleEn,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if (language == AppLanguage.BENGALI) ev.descBn else ev.descEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = ev.titleAr,
              fontFamily = AmiriFontFamily,
              fontSize = 20.sp,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamadanScreen(
  strings: AppStrings,
  preferences: UserPreferences,
  prayerTimes: PrayerTimesData,
  onToggleJuz: (Int) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val palette = LocalIslamicPalette.current
  val lang = preferences.language
  val ramadanDuas = IslamicData.duas.filter { it.category == DuaCategory.RAMADAN }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.ramadanSectionTitle) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        Card(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.6f)),
        ) {
          Box(modifier = Modifier.fillMaxWidth().height(170.dp)) {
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
                    Brush.verticalGradient(listOf(Color(0x88051E16), Color(0xE0051E16)))
                  )
            )
            Row(
              modifier = Modifier.fillMaxSize().padding(20.dp),
              horizontalArrangement = Arrangement.SpaceEvenly,
              verticalAlignment = Alignment.Bottom,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(strings.suhoorEnds, color = palette.goldAccent, style = MaterialTheme.typography.labelLarge)
                Text(prayerTimes.suhoorEnd, color = Color.White, style = MaterialTheme.typography.headlineMedium)
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(strings.iftarStarts, color = palette.goldAccent, style = MaterialTheme.typography.labelLarge)
                Text(prayerTimes.iftarTime, color = Color.White, style = MaterialTheme.typography.headlineMedium)
              }
            }
          }
        }
      }

      // 30-Juz Khatam Tracker
      item {
        Card(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, palette.cardBorder),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "${strings.khatamTracker} (${preferences.ramadanCompletedJuz.size}/30)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyVerticalGrid(
              columns = GridCells.Fixed(6),
              modifier = Modifier.fillMaxWidth().height(250.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(30) { idx ->
                val juzNum = idx + 1
                val done = preferences.ramadanCompletedJuz.contains(juzNum)
                Surface(
                  modifier = Modifier.height(42.dp).clickable { onToggleJuz(juzNum) },
                  shape = RoundedCornerShape(10.dp),
                  color =
                    if (done) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant,
                  border =
                    if (done) BorderStroke(1.dp, palette.goldAccent)
                    else null,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    if (done) {
                      Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Juz $juzNum completed",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                      )
                    } else {
                      Text(
                        text =
                          if (lang == AppLanguage.BENGALI)
                            PrayerTimeCalculator.toBengaliDigits(juzNum)
                          else juzNum.toString(),
                        style = MaterialTheme.typography.labelLarge,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      items(ramadanDuas, key = { it.id }) { dua ->
        Card(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, palette.cardBorder),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = if (lang == AppLanguage.BENGALI) dua.titleBn else dua.titleEn,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = dua.arabic,
              fontFamily = AmiriFontFamily,
              fontSize = 23.sp,
              lineHeight = 40.sp,
              textAlign = TextAlign.Right,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(dua.pronunciationBn, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(if (lang == AppLanguage.ENGLISH) dua.meaningEn else dua.meaningBn, style = MaterialTheme.typography.bodyLarge)
          }
        }
      }
    }
  }
}
