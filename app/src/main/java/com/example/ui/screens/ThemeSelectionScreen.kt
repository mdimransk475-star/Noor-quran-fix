package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Palette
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
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.ui.theme.themePreviewTuple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSelectionScreen(
  selectedTheme: AppThemeMode,
  language: AppLanguage,
  onSelectTheme: (AppThemeMode) -> Unit,
  onBack: () -> Unit,
) {
  val isBn = language == AppLanguage.BENGALI
  val systemDark = isSystemInDarkTheme()

  Scaffold(
    topBar = {
      TopAppBar(
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("theme_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Palette,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isBn) "অ্যাপ থিম গ্যালারি (১০টি)" else "Theme Gallery (10 Themes)",
              fontWeight = FontWeight.Bold,
            )
          }
        },
      )
    }
  ) { innerPadding ->
    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 160.dp),
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(AppThemeMode.entries, key = { it.name }) { mode ->
        val (previewScheme, previewPalette) = themePreviewTuple(mode, systemDark)
        val isSelected = selectedTheme == mode

        Card(
          modifier =
            Modifier.fillMaxWidth()
              .testTag("theme_card_${mode.name}")
              .clickable { onSelectTheme(mode) },
          shape = RoundedCornerShape(18.dp),
          border =
            BorderStroke(
              width = if (isSelected) 2.5.dp else 1.dp,
              color =
                if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
            ),
          colors = CardDefaults.cardColors(containerColor = previewScheme.surface),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            // Live color preview header strip
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(74.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    Brush.linearGradient(
                      listOf(previewPalette.emeraldGradientStart, previewPalette.emeraldGradientEnd)
                    )
                  )
                  .padding(10.dp)
            ) {
              Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                  text = "بِسْمِ اللَّهِ",
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                )
              }
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Selected",
                  tint = previewPalette.goldAccent,
                  modifier = Modifier.align(Alignment.TopEnd).size(22.dp),
                )
              }
            }
            Spacer(Modifier.height(10.dp))
            Text(
              text = if (isBn) mode.titleBn else mode.titleEn,
              style = MaterialTheme.typography.titleSmall,
              color = previewScheme.onSurface,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Surface(
                modifier = Modifier.size(16.dp),
                shape = CircleShape,
                color = previewScheme.primary,
              ) {}
              Surface(
                modifier = Modifier.size(16.dp),
                shape = CircleShape,
                color = previewPalette.goldAccent,
              ) {}
              Surface(
                modifier = Modifier.size(16.dp),
                shape = CircleShape,
                color = previewScheme.background,
                border = BorderStroke(1.dp, previewPalette.cardBorder),
              ) {}
            }
          }
        }
      }
    }
  }
}
