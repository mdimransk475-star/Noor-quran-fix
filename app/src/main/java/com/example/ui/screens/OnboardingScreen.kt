package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.IslamicData
import com.example.model.AmbienceType
import com.example.model.AppLanguage
import com.example.model.Qari
import com.example.model.UserPreferences
import com.example.ui.theme.LocalIslamicPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
  preferences: UserPreferences,
  reciters: List<Qari>,
  onToggleFavoriteQari: (String) -> Unit,
  onSelectDefaultQari: (String) -> Unit,
  onToggleAmbiencePreview: (Boolean) -> Unit,
  onSelectAmbienceType: (AmbienceType) -> Unit,
  onToggleFavoriteAmbience: (String) -> Unit,
  onSetArabicFontSize: (Float) -> Unit,
  onSetShowTafsir: (Boolean) -> Unit,
  onSetVerseSync: (Boolean) -> Unit,
  onSetAllowMixing: (Boolean) -> Unit,
  onComplete: () -> Unit,
) {
  val isBn = preferences.language == AppLanguage.BENGALI
  val palette = LocalIslamicPalette.current
  var step by remember { mutableIntStateOf(0) }
  var qariQuery by remember { mutableStateOf("") }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(horizontal = 20.dp, vertical = 16.dp)
  ) {
    // Header progress + Skip button
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = palette.goldAccent,
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (isBn) "ব্যক্তিগতকরণ (${step + 1}/4)" else "Personalize (${step + 1}/4)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      TextButton(
        onClick = onComplete,
        modifier = Modifier.testTag("onboarding_skip_button"),
      ) {
        Text(if (isBn) "এড়িয়ে যান" else "Skip")
      }
    }

    LinearProgressIndicator(
      progress = { (step + 1) / 4f },
      modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(8.dp)),
    )

    Column(
      modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      when (step) {
        0 -> {
          Text(
            text =
              if (isBn) "আপনার পছন্দের ক্বারিগণ নির্বাচন করুন"
              else "Choose Your Favourite Reciters",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (isBn)
                "একাধিক ক্বারি নির্বাচন করুন। কোনো সূরা অনুপস্থিত থাকলে স্বয়ংক্রিয়ভাবে আল-মিনশাওয়ি থেকে প্লে হবে।"
              else
                "Pick one or more Qaris. Partial reciters automatically fall back to Al-Minshawi cleanly per Surah.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = qariQuery,
            onValueChange = { qariQuery = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = {
              Text(if (isBn) "ক্বারি খুঁজুন..." else "Search reciter or country...")
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          val filteredQaris =
            reciters.filter { q ->
              qariQuery.isBlank() ||
                q.nameEn.contains(qariQuery, ignoreCase = true) ||
                q.nameBn.contains(qariQuery, ignoreCase = true) ||
                q.countryEn.contains(qariQuery, ignoreCase = true)
            }
          filteredQaris.forEach { qari ->
            val isFav = qari.id in preferences.favoriteQariIds || qari.id == preferences.defaultQariId
            Card(
              modifier =
                Modifier.fillMaxWidth()
                  .testTag("onboarding_qari_${qari.id}")
                  .clickable {
                    onToggleFavoriteQari(qari.id)
                    onSelectDefaultQari(qari.id)
                  },
              border =
                if (isFav) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              colors =
                CardDefaults.cardColors(
                  containerColor =
                    if (isFav) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surface
                ),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                AsyncImage(
                  model = qari.imageUrl,
                  contentDescription = qari.nameEn,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(48.dp).clip(CircleShape),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isBn) qari.nameBn else qari.nameEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text =
                      if (qari.availableSurahs.isEmpty()) qari.countryEn
                      else "${qari.countryEn} • ${qari.availableSurahs.size} Surahs (Auto Fallback)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (isFav) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
        1 -> {
          Text(
            text =
              if (isBn) "প্রশান্তিদায়ক ব্যাকগ্রাউন্ড সাউন্ড বেছে নিন"
              else "Pick Ambient Sounds to Mix with Recitation",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (isBn)
                "প্রিভিউ চালু করে আপনার পছন্দের প্রকৃতি, বৃষ্টি, পাখি বা বাতাসের সুর নির্বাচন করুন।"
              else
                "Tap any ambience to preview & save to your favourites for simultaneous playback.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp).fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VolumeUp, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(
                  text = if (isBn) "লাইভ অডিও প্রিভিউ" else "Live Sound Preview",
                  fontWeight = FontWeight.SemiBold,
                )
              }
              Switch(
                checked = preferences.ambienceEnabled,
                onCheckedChange = onToggleAmbiencePreview,
              )
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AmbienceType.entries.forEach { type ->
              val selected =
                type.id in preferences.favoriteAmbienceIds || preferences.ambienceType == type
              FilterChip(
                selected = selected,
                onClick = {
                  onSelectAmbienceType(type)
                  onToggleFavoriteAmbience(type.id)
                  if (!preferences.ambienceEnabled) onToggleAmbiencePreview(true)
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = { Text(if (isBn) type.titleBn else type.titleEn) },
              )
            }
          }
        }
        2 -> {
          Text(
            text =
              if (isBn) "কুরআন পাঠ, তাফসীর ও সিঙ্ক সেটআপ"
              else "Customize Reading, Tafsir & Audio Sync",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                  fontSize = preferences.arabicFontSize.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              Text(
                text =
                  if (isBn) "আরবি ফন্ট সাইজ: ${preferences.arabicFontSize.toInt()}sp"
                  else "Arabic Font Size: ${preferences.arabicFontSize.toInt()}sp",
                style = MaterialTheme.typography.labelLarge,
              )
              Slider(
                value = preferences.arabicFontSize,
                onValueChange = onSetArabicFontSize,
                valueRange = 20f..40f,
              )
            }
          }
          Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    if (isBn) "আয়াতভিত্তিক তাফসীর দেখান" else "Show Per-Ayah Tafsir",
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    if (isBn) "প্রতিটি আয়াতের নিচে সংক্ষিপ্ত তাফসীর"
                    else "Expandable concise commentary under each verse",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(checked = preferences.showTafsir, onCheckedChange = onSetShowTafsir)
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    if (isBn) "লাইভ আয়াত সিঙ্ক" else "Live Verse Highlight Sync",
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    if (isBn) "তেলাওয়াতের সাথে চলমান আয়াত হাইলাইট হবে"
                    else "Follow active Ayah highlight during audio playback",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(checked = preferences.verseSyncEnabled, onCheckedChange = onSetVerseSync)
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    if (isBn) "তেলাওয়াত + ব্যাকগ্রাউন্ড মিক্সিং" else "Mix Ambience with Quran",
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    if (isBn) "উভয় অডিও একসাথে চলবে ও আলাদা ভলিউম থাকবে"
                    else "Play gentle nature ambience simultaneously with recitation",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = preferences.allowAmbienceWithQuran,
                  onCheckedChange = onSetAllowMixing,
                )
              }
            }
          }
        }
        else -> {
          Text(
            text =
              if (isBn) "আপনার জন্য প্রস্তুত বিশেষ প্লেলিস্টসমূহ"
              else "Tailored Playlists Ready for You",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (isBn)
                "প্রতিদিন সকাল, কর্মক্ষেত্র, ঘুমের সময় ও রুকইয়াহ আমলের জন্য সাজানো প্লেলিস্ট ব্যবহার করুন।"
              else
                "Quick-start collections tailored for Focus, Sleep Timer, Favourites, and Dua & Ruqya.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          IslamicData.tailoredPlaylists.forEach { playlist ->
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.size(44.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(
                        Brush.linearGradient(
                          listOf(palette.emeraldGradientStart, palette.emeraldGradientEnd)
                        )
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isBn) playlist.titleBn else playlist.titleEn,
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
          }
        }
      }
    }

    Spacer(Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (step > 0) {
        OutlinedButton(
          onClick = { step -= 1 },
          modifier = Modifier.weight(1f).height(50.dp),
        ) {
          Text(if (isBn) "পেছনে" else "Back")
        }
      }
      Button(
        onClick = {
          if (step < 3) step += 1 else onComplete()
        },
        modifier = Modifier.weight(1.5f).height(50.dp).testTag("onboarding_next_button"),
      ) {
        Text(
          text =
            when {
              step < 3 && isBn -> "পরবর্তী ধাপ"
              step < 3 -> "Next Step"
              isBn -> "নূর কুরআন শুরু করুন"
              else -> "Enter Noor Quran"
            },
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}
