package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AllahNamesData
import com.example.data.local.IslamicData
import com.example.model.AppLanguage
import com.example.model.DuaCategory
import com.example.ui.components.OrnamentalDivider
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicPalette
import com.example.utils.PrayerTimeCalculator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllahNamesScreen(
  strings: AppStrings,
  language: AppLanguage,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val palette = LocalIslamicPalette.current
  var query by rememberSaveable { mutableStateOf("") }

  val filtered =
    if (query.isBlank()) AllahNamesData.all99Names
    else {
      val q = query.trim().lowercase()
      AllahNamesData.all99Names.filter {
        it.transliterationEn.lowercase().contains(q) ||
          it.transliterationBn.contains(q) ||
          it.meaningEn.lowercase().contains(q) ||
          it.meaningBn.contains(q) ||
          it.arabic.contains(q)
      }
    }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.namesOfAllah) },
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
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
        placeholder = { Text(strings.searchSurahOrVerse) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { query = "" }) {
              Icon(Icons.Filled.Close, contentDescription = "Clear")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))
      LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filtered, key = { it.number }) { item ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, palette.cardBorder),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.goldSubtle,
              ) {
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                  Text(
                    text =
                      if (language == AppLanguage.BENGALI)
                        PrayerTimeCalculator.toBengaliDigits(item.number)
                      else item.number.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text =
                    if (language == AppLanguage.BENGALI) item.transliterationBn
                    else item.transliterationEn,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = item.meaningBn,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = item.meaningEn,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
              Text(
                text = item.arabic,
                fontFamily = AmiriFontFamily,
                fontSize = 28.sp,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuasScreen(
  strings: AppStrings,
  language: AppLanguage,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val palette = LocalIslamicPalette.current
  var selectedCategory by rememberSaveable { mutableStateOf<DuaCategory?>(null) }

  val filteredDuas =
    if (selectedCategory == null) IslamicData.duas
    else IslamicData.duas.filter { it.category == selectedCategory }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.duasTitle) },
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
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      val categories =
        listOf(
          null to (if (language == AppLanguage.BENGALI) "সব" else "All"),
          DuaCategory.MORNING_EVENING to (if (language == AppLanguage.BENGALI) "সকাল-সন্ধ্যা" else "Morning"),
          DuaCategory.DAILY_LIFE to (if (language == AppLanguage.BENGALI) "দৈনন্দিন" else "Daily"),
          DuaCategory.FORGIVENESS to (if (language == AppLanguage.BENGALI) "ক্ষমা ও বিপদ" else "Forgiveness"),
          DuaCategory.PARENTS_FAMILY to (if (language == AppLanguage.BENGALI) "পিতা-মাতা" else "Family"),
          DuaCategory.RAMADAN to (if (language == AppLanguage.BENGALI) "রমজান" else "Ramadan"),
        )
      LazyRow(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(categories) { (cat, label) ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = cat },
            label = { Text(label) },
          )
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(filteredDuas, key = { it.id }) { dua ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, palette.cardBorder),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (language == AppLanguage.BENGALI) dua.titleBn else dua.titleEn,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = dua.reference,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                  text = dua.arabic,
                  fontFamily = AmiriFontFamily,
                  fontSize = 24.sp,
                  lineHeight = 42.sp,
                  textAlign = TextAlign.Right,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
              OrnamentalDivider()
              Text(
                text = dua.pronunciationBn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = if (language == AppLanguage.ENGLISH) dua.meaningEn else dua.meaningBn,
                style = MaterialTheme.typography.bodyLarge,
              )
            }
          }
        }
      }
    }
  }
}
