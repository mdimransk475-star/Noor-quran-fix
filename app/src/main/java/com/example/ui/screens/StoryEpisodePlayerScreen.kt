package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.StoryPlaybackState
import com.example.model.AppLanguage
import com.example.ui.theme.LocalIslamicPalette

@Composable
fun StoryEpisodePlayerScreen(
  storyState: StoryPlaybackState,
  isDownloaded: Boolean,
  downloadProgress: Float?,
  language: AppLanguage,
  onClose: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onSkipBackward15: () -> Unit,
  onSkipForward30: () -> Unit,
  onPreviousEpisode: () -> Unit,
  onNextEpisode: () -> Unit,
  onCycleSpeed: () -> Unit,
  onDownloadCurrent: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  val context = LocalContext.current
  val isBn = language == AppLanguage.BENGALI

  val duration = storyState.durationMs.coerceAtLeast(1L)
  val position = storyState.positionMs.coerceIn(0L, duration)

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF000000), Color(0xFF06110D), Color(0xFF000000))
          )
        )
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 580.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .statusBarsPadding()
          .navigationBarsPadding()
          .align(Alignment.Center)
          .padding(horizontal = 24.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onClose, modifier = Modifier.testTag("story_player_close_button")) {
          Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = "Minimize story player",
            tint = Color.White,
            modifier = Modifier.size(32.dp),
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = if (isBn) "অডিও স্টোরি প্লেয়ার" else "NOW PLAYING STORY",
            style = MaterialTheme.typography.labelLarge,
            color = palette.goldAccent,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (isBn) "পর্ব #${storyState.episodeNumber}" else "Episode #${storyState.episodeNumber}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
          )
        }
        IconButton(
          onClick = {
            val text =
              "${storyState.episodeTitle} (${storyState.seriesTitle}) — Noor Quran Audio Stories"
            val intent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
              }
            runCatching { context.startActivity(Intent.createChooser(intent, "Share Episode")) }
          },
          modifier = Modifier.testTag("story_player_share_button"),
        ) {
          Icon(Icons.Filled.Share, contentDescription = "Share Episode", tint = Color.White)
        }
      }

      // 1:1 Cover Artwork + Episode Title
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Surface(
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.5.dp, palette.goldAccent.copy(alpha = 0.7f)),
          shadowElevation = 14.dp,
          modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth(0.75f).aspectRatio(1f),
        ) {
          if (storyState.coverImageUrl.startsWith("https://", ignoreCase = true)) {
            AsyncImage(
              model = storyState.coverImageUrl,
              contentDescription = storyState.episodeTitle,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)),
            )
          } else {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.linearGradient(
                      listOf(palette.emeraldGradientStart, palette.emeraldGradientEnd)
                    )
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Podcasts,
                contentDescription = storyState.episodeTitle,
                tint = palette.goldAccent,
                modifier = Modifier.size(84.dp),
              )
            }
          }
        }

        Spacer(Modifier.height(20.dp))
        Text(
          text = storyState.episodeTitle,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text =
            listOf(storyState.seriesTitle, storyState.creatorName)
              .filter { it.isNotBlank() }
              .joinToString(" • "),
          style = MaterialTheme.typography.bodyLarge,
          color = palette.goldAccent,
          textAlign = TextAlign.Center,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        if (storyState.isLocalOffline) {
          Spacer(Modifier.height(8.dp))
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.goldAccent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.55f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                Icons.Filled.OfflinePin,
                contentDescription = null,
                tint = palette.goldAccent,
                modifier = Modifier.size(14.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = if (isBn) "অফলাইন প্লেব্যাক" else "Playing Offline",
                style = MaterialTheme.typography.labelSmall,
                color = palette.goldAccent,
              )
            }
          }
        }

        if (storyState.errorMessage != null) {
          Spacer(Modifier.height(10.dp))
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xCC5C1212),
            border = BorderStroke(1.dp, Color(0xFFFFB4AB).copy(alpha = 0.5f)),
          ) {
            Text(
              text = storyState.errorMessage,
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFFFDAD6),
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }

      // Scrubber, Transport Row & Action Chips
      Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
          value = position.toFloat(),
          onValueChange = { if (storyState.durationMs > 0L) onSeekTo(it.toLong()) },
          enabled = storyState.durationMs > 0L,
          valueRange = 0f..duration.toFloat(),
          colors =
            SliderDefaults.colors(
              thumbColor = palette.goldAccent,
              activeTrackColor = palette.goldAccent,
              inactiveTrackColor = Color.White.copy(alpha = 0.22f),
            ),
          modifier = Modifier.testTag("story_player_seek_slider"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = formatEpisodeDuration(position),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
          )
          Text(
            text = formatEpisodeDuration(storyState.durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
          )
        }

        Spacer(Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onPreviousEpisode,
            modifier = Modifier.testTag("story_player_prev_button"),
          ) {
            Icon(
              Icons.Filled.SkipPrevious,
              contentDescription = "Previous Episode",
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }

          IconButton(
            onClick = onSkipBackward15,
            modifier = Modifier.testTag("story_player_rewind15_button"),
          ) {
            Icon(
              Icons.Filled.Replay10,
              contentDescription = "Back 15 seconds",
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }

          FilledIconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier.size(68.dp).testTag("story_player_play_pause_button"),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = palette.goldAccent),
          ) {
            if (storyState.isBuffering) {
              CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = Color(0xFF051811),
                strokeWidth = 3.dp,
              )
            } else {
              Icon(
                imageVector = if (storyState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (storyState.isPlaying) "Pause" else "Play",
                tint = Color(0xFF051811),
                modifier = Modifier.size(36.dp),
              )
            }
          }

          IconButton(
            onClick = onSkipForward30,
            modifier = Modifier.testTag("story_player_forward30_button"),
          ) {
            Icon(
              Icons.Filled.Forward30,
              contentDescription = "Forward 30 seconds",
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }

          IconButton(
            onClick = onNextEpisode,
            modifier = Modifier.testTag("story_player_next_button"),
          ) {
            Icon(
              Icons.Filled.SkipNext,
              contentDescription = "Next Episode",
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }
        }

        Spacer(Modifier.height(16.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        ) {
          OutlinedButton(
            onClick = onCycleSpeed,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("story_player_speed_button"),
          ) {
            Text(
              text = "${storyState.playbackSpeed}x",
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }

          OutlinedButton(
            onClick = onDownloadCurrent,
            enabled = downloadProgress == null,
            border =
              BorderStroke(
                1.dp,
                if (isDownloaded) palette.goldAccent else Color.White.copy(alpha = 0.4f),
              ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("story_player_download_button"),
          ) {
            Icon(
              imageVector = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
              contentDescription = null,
              tint = if (isDownloaded) palette.goldAccent else Color.White,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text =
                when {
                  downloadProgress != null -> "${(downloadProgress * 100).toInt()}%"
                  isDownloaded -> if (isBn) "সংরক্ষিত" else "Saved Offline"
                  else -> if (isBn) "ডাউনলোড" else "Download"
                },
              color = if (isDownloaded) palette.goldAccent else Color.White,
            )
          }
        }
      }
    }
  }
}
