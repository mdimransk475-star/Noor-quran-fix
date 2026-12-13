package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.HijriDateInfo
import com.example.model.PrayerTimesData
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.localization.AppStrings
import com.example.ui.theme.LocalIslamicPalette
import com.example.utils.PrayerTimeCalculator

enum class IslamicToolDestination {
  PRAYER_TIMES,
  QIBLA,
  ALLAH_NAMES,
  DUAS,
  TASBIH,
  HIJRI_CALENDAR,
  RAMADAN,
}

private data class ToolTile(
  val destination: IslamicToolDestination,
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val tag: String,
)

@Composable
fun IslamicToolsHubScreen(
  strings: AppStrings,
  language: AppLanguage,
  prayerTimes: PrayerTimesData,
  hijriDate: HijriDateInfo,
  tasbihCountToday: Int,
  ramadanJuzCount: Int,
  onNavigateTool: (IslamicToolDestination) -> Unit,
  onBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  val tiles =
    listOf(
      ToolTile(
        IslamicToolDestination.PRAYER_TIMES,
        strings.prayerTimesTitle,
        "${strings.nextPrayer}: ${prayerTimes.fajr}",
        Icons.Filled.AccessTime,
        "tool_prayer_times",
      ),
      ToolTile(
        IslamicToolDestination.QIBLA,
        strings.qiblaTitle,
        if (language == AppLanguage.BENGALI) prayerTimes.cityLabelBn else prayerTimes.cityLabelEn,
        Icons.Filled.Explore,
        "tool_qibla",
      ),
      ToolTile(
        IslamicToolDestination.ALLAH_NAMES,
        strings.namesOfAllah,
        if (language == AppLanguage.BENGALI) "আসমাউল হুসনা (৯৯)" else "Asmaul Husna (99)",
        Icons.Filled.AutoAwesome,
        "tool_allah_names",
      ),
      ToolTile(
        IslamicToolDestination.DUAS,
        strings.duasTitle,
        if (language == AppLanguage.BENGALI) "দৈনন্দিন দোয়া ও যিকির" else "Masnoon Duas",
        Icons.Filled.Favorite,
        "tool_duas",
      ),
      ToolTile(
        IslamicToolDestination.TASBIH,
        strings.tasbihTitle,
        if (language == AppLanguage.BENGALI)
          "${strings.todayTotal}: ${PrayerTimeCalculator.toBengaliDigits(tasbihCountToday)}"
        else "${strings.todayTotal}: $tasbihCountToday",
        Icons.Filled.TouchApp,
        "tool_tasbih",
      ),
      ToolTile(
        IslamicToolDestination.HIJRI_CALENDAR,
        strings.hijriCalendarTitle,
        if (language == AppLanguage.BENGALI)
          "${PrayerTimeCalculator.toBengaliDigits(hijriDate.day)} ${hijriDate.monthNameBn}"
        else "${hijriDate.day} ${hijriDate.monthNameEn}",
        Icons.Filled.CalendarMonth,
        "tool_hijri",
      ),
      ToolTile(
        IslamicToolDestination.RAMADAN,
        strings.ramadanSectionTitle,
        if (language == AppLanguage.BENGALI)
          "${PrayerTimeCalculator.toBengaliDigits(ramadanJuzCount)}/৩০ পারা সম্পন্ন"
        else "$ramadanJuzCount/30 Juz completed",
        Icons.Filled.NightsStay,
        "tool_ramadan",
      ),
    )

  Box(modifier = modifier.fillMaxSize()) {
    IslamicGeometricOverlay(modifier = Modifier.fillMaxSize())

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (onBack != null) {
          androidx.compose.material3.IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("tools_hub_back"),
          ) {
            Icon(
              imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
        }
        Text(
          text = strings.islamicToolsTitle,
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
        contentPadding = PaddingValues(bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(tiles, key = { it.destination.name }) { tile ->
          Card(
            modifier =
              Modifier.fillMaxWidth()
                .testTag(tile.tag)
                .clickable { onNavigateTool(tile.destination) },
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, palette.cardBorder),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.height(14.dp))
              Text(
                text = tile.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = tile.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
              )
            }
          }
        }
      }
    }
  }
}
