package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.audio.StoryPlaybackState
import com.example.data.local.IslamicData
import com.example.data.local.QuranCatalog
import com.example.model.AppLanguage
import com.example.model.Qari
import com.example.model.SurahInfo
import com.example.ui.theme.LocalIslamicPalette
import kotlin.math.cos
import kotlin.math.sin

@Suppress("UNUSED_PARAMETER")
@Composable
fun IslamicGeometricOverlay(
  modifier: Modifier = Modifier,
  tint: Color = LocalIslamicPalette.current.subtlePatternTint,
) {
  // V7 clean AMOLED aesthetic: watermark lattice patterns intentionally removed
  Box(modifier = modifier)
}

@Composable
fun OrnamentalDivider(modifier: Modifier = Modifier) {
  val gold = LocalIslamicPalette.current.goldAccent
  Row(
    modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier =
        Modifier.weight(1f)
          .height(1.dp)
          .background(
            Brush.horizontalGradient(listOf(Color.Transparent, gold.copy(alpha = 0.65f)))
          )
    )
    Canvas(modifier = Modifier.padding(horizontal = 12.dp).size(16.dp)) {
      val c = Offset(size.width / 2f, size.height / 2f)
      val r = size.minDimension / 2f
      val path = Path().apply {
        for (i in 0 until 8) {
          val angle = i * (Math.PI / 4.0)
          val dist = if (i % 2 == 0) r else r * 0.45f
          val x = c.x + (dist * cos(angle)).toFloat()
          val y = c.y + (dist * sin(angle)).toFloat()
          if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
      }
      drawPath(path, color = gold)
    }
    Box(
      modifier =
        Modifier.weight(1f)
          .height(1.dp)
          .background(
            Brush.horizontalGradient(listOf(gold.copy(alpha = 0.65f), Color.Transparent))
          )
    )
  }
}

@Composable
fun SurahArtworkImage(
  surah: SurahInfo,
  modifier: Modifier = Modifier,
) {
  val fallbackRes =
    when (surah.number % 3) {
      0 -> R.drawable.img_ramadan_crescent
      1 -> R.drawable.img_hero_sanctuary
      else -> R.drawable.img_qari_emblem
    }
  if (surah.backgroundImageUrl.isNotBlank()) {
    SubcomposeAsyncImage(
      model = surah.backgroundImageUrl,
      contentDescription = surah.englishName,
      contentScale = ContentScale.Crop,
      modifier = modifier,
      loading = {
        Image(
          painter = painterResource(id = fallbackRes),
          contentDescription = surah.englishName,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      },
      error = {
        Image(
          painter = painterResource(id = fallbackRes),
          contentDescription = surah.englishName,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      },
    )
  } else {
    Image(
      painter = painterResource(id = fallbackRes),
      contentDescription = surah.englishName,
      contentScale = ContentScale.Crop,
      modifier = modifier,
    )
  }
}

@Composable
fun QariAvatar(
  qari: Qari,
  size: Dp = 64.dp,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .border(1.5.dp, palette.goldAccent.copy(alpha = 0.8f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    if (qari.imageUrl.isNotBlank()) {
      SubcomposeAsyncImage(
        model = qari.imageUrl,
        contentDescription = qari.nameEn,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
        loading = { QariInitialsPlaceholder(qari) },
        error = { QariInitialsPlaceholder(qari) },
      )
    } else {
      QariInitialsPlaceholder(qari)
    }
  }
}

@Composable
private fun QariInitialsPlaceholder(qari: Qari) {
  val palette = LocalIslamicPalette.current
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Image(
      painter = painterResource(id = R.drawable.img_qari_emblem),
      contentDescription = qari.nameEn,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(palette.emeraldGradientStart.copy(alpha = 0.56f)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text =
          qari.nameEn
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "Q" },
        style = MaterialTheme.typography.titleMedium,
        color = palette.goldAccent,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun PersistentMiniPlayer(
  audioState: AudioPlaybackState,
  surahs: List<SurahInfo>,
  reciters: List<Qari>,
  language: AppLanguage,
  onOpenPlayer: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onNext: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (!audioState.hasActiveTrack) return

  val palette = LocalIslamicPalette.current
  val surah =
    surahs.firstOrNull { it.number == audioState.surahNumber }
      ?: QuranCatalog.getSurah(audioState.surahNumber)
  val qari =
    reciters.firstOrNull { it.id == audioState.qariId }
      ?: IslamicData.qaris.firstOrNull { it.id == audioState.qariId }
      ?: reciters.firstOrNull()
      ?: IslamicData.qaris.first()

  val progress =
    if (audioState.durationMs > 0) {
      (audioState.positionMs.toFloat() / audioState.durationMs).coerceIn(0f, 1f)
    } else 0f

  val surahTitle =
    audioState.customTrackTitle?.takeIf { it.isNotBlank() }
      ?: when (language) {
        AppLanguage.BENGALI -> "${surah.bengaliName} • ${surah.arabicName}"
        AppLanguage.ARABIC -> surah.arabicName
        AppLanguage.ENGLISH -> "${surah.englishName} • ${surah.arabicName}"
      }
  val qariName =
    audioState.customReciterName?.takeIf { it.isNotBlank() }
      ?: when (language) {
        AppLanguage.BENGALI -> qari.nameBn
        AppLanguage.ARABIC -> qari.nameAr
        AppLanguage.ENGLISH -> qari.nameEn
      }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .testTag("mini_player_bar")
        .clickable(onClick = onOpenPlayer),
    shape = RoundedCornerShape(18.dp),
    color = palette.emeraldGradientStart,
    contentColor = Color.White,
    border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.55f)),
    tonalElevation = 6.dp,
    shadowElevation = 6.dp,
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        QariAvatar(qari = qari, size = 42.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = surahTitle,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = qariName,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.goldAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (audioState.isBuffering) {
          CircularProgressIndicator(
            modifier = Modifier.padding(10.dp).size(24.dp),
            color = palette.goldAccent,
            strokeWidth = 2.dp,
          )
        } else {
          IconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier.testTag("mini_player_play_pause"),
          ) {
            Icon(
              imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription = if (audioState.isPlaying) "Pause" else "Play",
              tint = Color.White,
            )
          }
        }
        IconButton(
          onClick = onNext,
          modifier = Modifier.testTag("mini_player_next"),
        ) {
          Icon(
            imageVector = Icons.Filled.SkipNext,
            contentDescription = "Next Surah",
            tint = palette.goldAccent,
          )
        }
      }
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(2.5.dp),
        color = palette.goldAccent,
        trackColor = Color.White.copy(alpha = 0.2f),
      )
    }
  }
}

@Composable
fun UnifiedMiniPlayer(
  activeMode: String, // "QURAN" or "STORY"
  audioState: AudioPlaybackState,
  storyState: StoryPlaybackState,
  surahs: List<SurahInfo>,
  reciters: List<Qari>,
  language: AppLanguage,
  onOpenQuranPlayer: () -> Unit,
  onToggleQuranPlayPause: () -> Unit,
  onNextQuran: () -> Unit,
  onOpenStoryPlayer: () -> Unit,
  onToggleStoryPlayPause: () -> Unit,
  onSkipStoryForward30: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val showStory =
    (activeMode == "STORY" && storyState.hasActiveEpisode) ||
      (!audioState.hasActiveTrack && storyState.hasActiveEpisode) ||
      (storyState.isPlaying && !audioState.isPlaying)

  if (showStory && storyState.hasActiveEpisode) {
    StoryMiniPlayerBar(
      storyState = storyState,
      onOpenPlayer = onOpenStoryPlayer,
      onTogglePlayPause = onToggleStoryPlayPause,
      onSkipForward30 = onSkipStoryForward30,
      modifier = modifier,
    )
  } else if (audioState.hasActiveTrack) {
    PersistentMiniPlayer(
      audioState = audioState,
      surahs = surahs,
      reciters = reciters,
      language = language,
      onOpenPlayer = onOpenQuranPlayer,
      onTogglePlayPause = onToggleQuranPlayPause,
      onNext = onNextQuran,
      modifier = modifier,
    )
  }
}

@Composable
fun StoryMiniPlayerBar(
  storyState: StoryPlaybackState,
  onOpenPlayer: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onSkipForward30: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .testTag("story_mini_player_bar")
        .clickable(onClick = onOpenPlayer),
    shape = RoundedCornerShape(18.dp),
    color = Color(0xFF101513),
    contentColor = Color.White,
    border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.55f)),
    tonalElevation = 6.dp,
    shadowElevation = 6.dp,
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(42.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(palette.emeraldGradientStart),
          contentAlignment = Alignment.Center,
        ) {
          if (storyState.coverImageUrl.startsWith("https://", ignoreCase = true)) {
            SubcomposeAsyncImage(
              model = storyState.coverImageUrl,
              contentDescription = storyState.episodeTitle,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Icon(
              imageVector = Icons.Filled.Podcasts,
              contentDescription = storyState.episodeTitle,
              tint = palette.goldAccent,
            )
          }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = storyState.episodeTitle.ifBlank { "Audio Story" },
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = storyState.seriesTitle.ifBlank { "Podcast Studio" },
            style = MaterialTheme.typography.bodySmall,
            color = palette.goldAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (storyState.isBuffering) {
          CircularProgressIndicator(
            modifier = Modifier.padding(10.dp).size(24.dp),
            color = palette.goldAccent,
            strokeWidth = 2.dp,
          )
        } else {
          IconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier.testTag("story_mini_player_play_pause"),
          ) {
            Icon(
              imageVector = if (storyState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription = if (storyState.isPlaying) "Pause Episode" else "Play Episode",
              tint = Color.White,
            )
          }
        }
        IconButton(
          onClick = onSkipForward30,
          modifier = Modifier.testTag("story_mini_player_forward_30"),
        ) {
          Icon(
            imageVector = Icons.Filled.Forward30,
            contentDescription = "Forward 30 seconds",
            tint = palette.goldAccent,
          )
        }
      }
      LinearProgressIndicator(
        progress = { storyState.progressFraction() },
        modifier = Modifier.fillMaxWidth().height(2.5.dp),
        color = palette.goldAccent,
        trackColor = Color.White.copy(alpha = 0.2f),
      )
    }
  }
}
