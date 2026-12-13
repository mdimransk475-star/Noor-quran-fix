package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.StoryPlaybackState
import com.example.model.AppLanguage
import com.example.model.StoryEpisodeDoc
import com.example.model.StoryEpisodeProgress
import com.example.model.StorySeriesDoc
import com.example.ui.theme.LocalIslamicPalette
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorySeriesDetailScreen(
  series: StorySeriesDoc?,
  episodes: List<StoryEpisodeDoc>,
  storyPlaybackState: StoryPlaybackState,
  progressMap: Map<String, StoryEpisodeProgress>,
  downloadedEpisodePaths: Map<String, String>,
  downloadProgress: Map<String, Float>,
  language: AppLanguage,
  onBack: () -> Unit,
  onPlayEpisode: (StoryEpisodeDoc, Long?) -> Unit,
  onDownloadEpisode: (StoryEpisodeDoc) -> Unit,
  onDeleteDownloadedEpisode: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  val context = LocalContext.current
  val isBn = language == AppLanguage.BENGALI

  var descriptionExpanded by remember { mutableStateOf(false) }
  var showInfoDialog by remember { mutableStateOf(false) }

  val visibleEpisodes =
    remember(episodes) {
      val now = System.currentTimeMillis()
      episodes.filter { it.isVisibleToUsers(now) }.sortedBy { it.episodeNumber }
    }

  val resumeCandidate =
    remember(visibleEpisodes, progressMap) {
      visibleEpisodes.firstOrNull { ep ->
        val prog = progressMap[ep.resolvedId()]
        prog != null && !prog.completed && prog.positionMs > 1500L
      } ?: visibleEpisodes.firstOrNull { ep -> progressMap[ep.resolvedId()]?.completed != true }
        ?: visibleEpisodes.firstOrNull()
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = series?.let { if (isBn && it.titleBn.isNotBlank()) it.titleBn else it.title }
              ?: if (isBn) "অডিও স্টোরি" else "Audio Story Series",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("story_series_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (series != null) {
            IconButton(
              onClick = { showInfoDialog = true },
              modifier = Modifier.testTag("story_series_info_button"),
            ) {
              Icon(Icons.Filled.Info, contentDescription = "Series Info")
            }
            IconButton(
              onClick = {
                val shareText = buildString {
                  append(series.title)
                  if (series.creatorName.isNotBlank()) append(" — ${series.creatorName}")
                  if (series.description.isNotBlank()) append("\n\n${series.description}")
                  append("\n\nNoor Quran Audio Stories")
                }
                val intent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, series.title)
                    putExtra(Intent.EXTRA_TEXT, shareText)
                  }
                runCatching {
                  context.startActivity(Intent.createChooser(intent, "Share Story Series"))
                }
              },
              modifier = Modifier.testTag("story_series_share_button"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = "Share Series")
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      )
    },
  ) { innerPadding ->
    if (series == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (isBn) "সিরিজটি খুঁজে পাওয়া যায়নি।" else "Story series not found.",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      return@Scaffold
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("story_series_detail_list"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Hero Artwork & Metadata Card
      item {
        Card(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier =
                Modifier.widthIn(max = 220.dp)
                  .fillMaxWidth(0.68f)
                  .aspectRatio(1f)
                  .clip(RoundedCornerShape(22.dp))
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
                  modifier = Modifier.size(64.dp),
                )
              }
            }

            Spacer(Modifier.height(14.dp))
            Text(
              text = if (isBn && series.titleBn.isNotBlank()) series.titleBn else series.title,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (series.creatorName.isNotBlank()) {
              Spacer(Modifier.height(4.dp))
              Text(
                text = series.creatorName,
                style = MaterialTheme.typography.titleSmall,
                color = palette.goldAccent,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Spacer(Modifier.height(8.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Text(
                  text = series.category,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Text(
                  text = "${visibleEpisodes.size} ${if (isBn) "পর্ব" else "Episodes"}",
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
              if (series.language.isNotBlank()) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                  Text(
                    text = series.language,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
            }

            if (series.description.isNotBlank()) {
              Spacer(Modifier.height(12.dp))
              Column(
                modifier = Modifier.fillMaxWidth().animateContentSize(),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = series.description,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = if (descriptionExpanded) Int.MAX_VALUE else 3,
                  overflow = TextOverflow.Ellipsis,
                )
                if (series.description.length > 110) {
                  TextButton(
                    onClick = { descriptionExpanded = !descriptionExpanded },
                    contentPadding = PaddingValues(0.dp),
                  ) {
                    Text(
                      text =
                        if (descriptionExpanded) (if (isBn) "কম দেখুন" else "Show less")
                        else (if (isBn) "আরও পড়ুন" else "More"),
                      color = palette.goldAccent,
                    )
                  }
                }
              }
            }

            Spacer(Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = {
                  resumeCandidate?.let { ep ->
                    val savedPos = progressMap[ep.resolvedId()]?.positionMs
                    onPlayEpisode(ep, savedPos)
                  }
                },
                enabled = resumeCandidate != null,
                modifier = Modifier.weight(1f).testTag("story_series_play_primary_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                val label =
                  resumeCandidate?.let { ep ->
                    val prog = progressMap[ep.resolvedId()]
                    if (prog != null && !prog.completed && prog.positionMs > 1500L) {
                      if (isBn) "চালিয়ে যান • পর্ব ${ep.episodeNumber}" else "Continue Ep ${ep.episodeNumber}"
                    } else {
                      if (isBn) "শুনুন • পর্ব ${ep.episodeNumber}" else "Play Ep ${ep.episodeNumber}"
                    }
                  } ?: if (isBn) "কোনো পর্ব নেই" else "No Episodes"
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }

              OutlinedButton(
                onClick = {
                  visibleEpisodes.forEach { ep ->
                    val epId = ep.resolvedId()
                    val existing = downloadedEpisodePaths[epId]?.let { File(it) }?.exists() == true
                    if (!existing && downloadProgress[epId] == null) {
                      onDownloadEpisode(ep)
                    }
                  }
                },
                enabled = visibleEpisodes.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("story_series_download_all_button"),
              ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isBn) "সব ডাউনলোড" else "Download All", maxLines = 1)
              }
            }
          }
        }
      }

      // Episode List Header
      item {
        Text(
          text =
            if (isBn) "সকল পর্ব (${visibleEpisodes.size})"
            else "Episodes (${visibleEpisodes.size})",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
        )
      }

      if (visibleEpisodes.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, palette.cardBorder),
          ) {
            Text(
              text =
                if (isBn) "এই সিরিজে এখনও কোনো প্রকাশিত পর্ব নেই।"
                else "No published episodes available in this series yet.",
              modifier = Modifier.padding(20.dp),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(visibleEpisodes, key = { it.resolvedId() }) { episode ->
          val epId = episode.resolvedId()
          val progress = progressMap[epId]
          val isCurrent = storyPlaybackState.hasActiveEpisode && storyPlaybackState.episodeId == epId
          val isPlayingThis = isCurrent && storyPlaybackState.isPlaying
          val isDownloaded = downloadedEpisodePaths[epId]?.let { File(it).exists() } == true
          val dlProgress = downloadProgress[epId]

          Card(
            modifier =
              Modifier.widthIn(max = 760.dp)
                .fillMaxWidth()
                .testTag("story_episode_card_$epId")
                .clickable { onPlayEpisode(episode, progress?.positionMs) },
            shape = RoundedCornerShape(18.dp),
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                  else MaterialTheme.colorScheme.surface
              ),
            border =
              BorderStroke(
                1.dp,
                if (isCurrent) palette.goldAccent else palette.cardBorder,
              ),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  shape = CircleShape,
                  color =
                    if (isPlayingThis) palette.goldAccent
                    else MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.size(44.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                      contentDescription = "Play Episode ${episode.episodeNumber}",
                      tint =
                        if (isPlayingThis) Color(0xFF051811)
                        else MaterialTheme.colorScheme.primary,
                    )
                  }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = "EP ${episode.episodeNumber}",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = palette.goldAccent,
                    )
                    if (episode.durationSec > 0) {
                      Text(
                        text = "• ${formatEpisodeDuration(episode.durationSec * 1000L)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    if (progress?.completed == true) {
                      Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Completed",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                      )
                    }
                  }
                  Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (episode.description.isNotBlank()) {
                    Text(
                      text = episode.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                Spacer(Modifier.width(6.dp))
                if (dlProgress != null) {
                  CircularProgressIndicator(
                    progress = { dlProgress },
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp,
                  )
                } else if (isDownloaded) {
                  IconButton(
                    onClick = { onDeleteDownloadedEpisode(epId) },
                    modifier = Modifier.testTag("story_episode_delete_dl_$epId"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.DownloadDone,
                      contentDescription = "Downloaded (Tap to remove)",
                      tint = palette.goldAccent,
                    )
                  }
                } else {
                  IconButton(
                    onClick = { onDownloadEpisode(episode) },
                    modifier = Modifier.testTag("story_episode_download_$epId"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Download,
                      contentDescription = "Download episode",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              val fraction = progress?.progressFraction() ?: 0f
              if (fraction > 0f) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                  progress = { fraction },
                  modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                  color = palette.goldAccent,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }

  if (showInfoDialog && series != null) {
    AlertDialog(
      onDismissRequest = { showInfoDialog = false },
      title = { Text(series.title, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (series.creatorName.isNotBlank()) {
            Text(
              text = "${if (isBn) "প্রস্তুতকারক:" else "Creator:"} ${series.creatorName}",
              style = MaterialTheme.typography.bodyMedium,
            )
          }
          Text(
            text = "${if (isBn) "বিভাগ:" else "Category:"} ${series.category}",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = "${if (isBn) "ভাষা:" else "Language:"} ${series.language}",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = "${if (isBn) "মোট পর্ব:" else "Published Episodes:"} ${visibleEpisodes.size}",
            style = MaterialTheme.typography.bodyMedium,
          )
          if (series.updatedAtMs > 0L) {
            val formatted = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(series.updatedAtMs))
            Text(
              text = "${if (isBn) "হালনাগাদ:" else "Updated:"} $formatted",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (series.description.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(text = series.description, style = MaterialTheme.typography.bodySmall)
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showInfoDialog = false }) { Text("Close") }
      },
    )
  }
}

internal fun formatEpisodeDuration(ms: Long): String {
  if (ms <= 0L) return "00:00"
  val totalSec = ms / 1000L
  val hours = totalSec / 3600L
  val minutes = (totalSec % 3600L) / 60L
  val seconds = totalSec % 60L
  return if (hours > 0L) {
    String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format(Locale.US, "%02d:%02d", minutes, seconds)
  }
}
