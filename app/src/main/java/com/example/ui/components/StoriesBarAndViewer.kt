package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.example.model.BroadcastStoryDoc
import com.example.ui.theme.LocalIslamicPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private fun parseAccentColor(hex: String): Color =
  runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF1E6F5C))

private fun formatStoryDuration(ms: Long): String {
  if (ms <= 0L) return "00:00"
  val totalSeconds = ms / 1000L
  val mins = totalSeconds / 60L
  val secs = totalSeconds % 60L
  return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
fun BroadcastStoriesStrip(
  stories: List<BroadcastStoryDoc>,
  seenIds: Set<String>,
  sectionTitle: String,
  isBengali: Boolean,
  onSelectStory: (BroadcastStoryDoc) -> Unit,
  modifier: Modifier = Modifier,
  onViewAll: (() -> Unit)? = null,
) {
  if (stories.isEmpty()) return
  val palette = LocalIslamicPalette.current

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = sectionTitle,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.weight(1f),
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        val unseenCount = stories.count { it.resolvedId() !in seenIds }
        if (unseenCount > 0) {
          Surface(
            color = palette.goldAccent.copy(alpha = 0.18f),
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = if (isBengali) "$unseenCount টি নতুন" else "$unseenCount New",
              style = MaterialTheme.typography.labelSmall,
              color = palette.goldAccent,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
        if (onViewAll != null) {
          TextButton(
            onClick = onViewAll,
            modifier = Modifier.testTag("stories_view_all_button"),
          ) {
            Text(
              text = if (isBengali) "সব দেখুন" else "View All",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
    Spacer(Modifier.height(10.dp))
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      contentPadding = PaddingValues(horizontal = 2.dp),
    ) {
      items(stories, key = { it.resolvedId() }) { story ->
        val storyId = story.resolvedId()
        val isSeen = storyId in seenIds
        val ringBrush =
          if (!isSeen) {
            Brush.linearGradient(listOf(palette.goldAccent, palette.successEmerald))
          } else {
            Brush.linearGradient(
              listOf(
                MaterialTheme.colorScheme.outline,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
              )
            )
          }
        val accent = parseAccentColor(story.accentHex)

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier =
            Modifier.width(78.dp)
              .testTag("story_ring_$storyId")
              .clickable { onSelectStory(story) },
        ) {
          Box(
            modifier =
              Modifier.size(68.dp)
                .border(2.5.dp, ringBrush, CircleShape)
                .padding(4.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
          ) {
            when (story.mediaType.uppercase()) {
              "IMAGE" ->
                AsyncImage(
                  model = story.mediaUrl,
                  contentDescription = story.title,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              "VIDEO" ->
                Box(
                  modifier =
                    Modifier.fillMaxSize()
                      .background(
                        Brush.verticalGradient(listOf(accent, Color(0xFF0A1D16)))
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = story.title,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp),
                  )
                }
              "AUDIO" ->
                Box(
                  modifier =
                    Modifier.fillMaxSize()
                      .background(
                        Brush.linearGradient(listOf(accent, palette.goldAccent.copy(alpha = 0.7f)))
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = story.title,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                  )
                }
              else ->
                Box(
                  modifier =
                    Modifier.fillMaxSize()
                      .background(
                        Brush.linearGradient(listOf(accent, palette.emeraldGradientStart))
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = story.title,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                  )
                }
            }
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = story.title.ifBlank { "Noor Story" },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (!isSeen) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}

@Composable
fun StoryViewerDialog(
  story: BroadcastStoryDoc,
  onDismiss: () -> Unit,
  onAudioOrVideoStart: () -> Unit = {},
) {
  val palette = LocalIslamicPalette.current
  val accent = parseAccentColor(story.accentHex)
  val context = LocalContext.current
  val mediaType = story.mediaType.uppercase()
  val isRobolectricTest = android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
  var isMuted by remember(story.id) { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize().padding(12.dp).testTag("story_viewer_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF091410),
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        when (mediaType) {
          "IMAGE" -> {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(Brush.verticalGradient(listOf(accent, Color(0xFF071A14))))
            )
            if (story.mediaUrl.isNotBlank()) {
              AsyncImage(
                model = story.mediaUrl,
                contentDescription = story.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(
                        Color.Black.copy(alpha = 0.55f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.85f),
                      )
                    )
                  )
            )
          }
          "VIDEO" -> {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(Brush.verticalGradient(listOf(accent, Color(0xFF071A14))))
            )
            val isPlayableVideo =
              !isRobolectricTest &&
                (story.mediaUrl.startsWith("https://", ignoreCase = true) ||
                  story.mediaUrl.startsWith("content://", ignoreCase = true) ||
                  story.mediaUrl.startsWith("file://", ignoreCase = true))
            if (isPlayableVideo) {
              LaunchedEffect(story.id, isMuted) {
                if (!isMuted) onAudioOrVideoStart()
              }
              val videoPlayer =
                remember(story.id, story.mediaUrl) {
                  ExoPlayer.Builder(context).build().apply {
                    volume = if (isMuted) 0f else 1f
                    repeatMode = Player.REPEAT_MODE_ONE
                    playWhenReady = true
                    setMediaItem(MediaItem.fromUri(Uri.parse(story.mediaUrl)))
                    prepare()
                  }
                }
              DisposableEffect(videoPlayer) {
                onDispose { videoPlayer.release() }
              }
              DisposableEffect(isMuted) {
                videoPlayer.volume = if (isMuted) 0f else 1f
                onDispose {}
              }
              AndroidView(
                factory = { ctx -> TextureView(ctx).also { videoPlayer.setVideoTextureView(it) } },
                modifier = Modifier.fillMaxSize(),
              )
            }
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(
                        Color.Black.copy(alpha = 0.5f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.82f),
                      )
                    )
                  )
            )
          }
          else -> {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(
                        accent,
                        accent.copy(alpha = 0.72f),
                        Color(0xFF071A14),
                      )
                    )
                  )
            )
          }
        }

        // Top Bar
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp).align(Alignment.TopCenter),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = story.title.ifBlank { "Announcement" },
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val metaParts = buildList {
              if (story.contentKind.isNotBlank()) add(story.contentKind.lowercase().replaceFirstChar { it.uppercase() })
              if (story.category.isNotBlank()) add(story.category)
              add(if (story.isPermanent()) "Permanent" else "Story")
              if (story.createdAtMs > 0L) {
                add(
                  SimpleDateFormat("MMM d • h:mm a", Locale.getDefault())
                    .format(Date(story.createdAtMs))
                )
              }
            }
            Text(
              text = metaParts.joinToString(" • "),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.8f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = {
                val shareBody = buildString {
                  append(story.title.ifBlank { "Noor Quran" })
                  val bodyText = story.displayBody()
                  if (bodyText.isNotBlank()) append("\n\n").append(bodyText)
                }
                val shareIntent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, story.title)
                    putExtra(Intent.EXTRA_TEXT, shareBody)
                  }
                runCatching {
                  context.startActivity(Intent.createChooser(shareIntent, "Share Islamic Content"))
                }
              },
              modifier = Modifier.testTag("story_viewer_share_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = "Share",
                tint = Color.White,
              )
            }
            if (mediaType == "VIDEO") {
              IconButton(onClick = { isMuted = !isMuted }) {
                Icon(
                  imageVector =
                    if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                    else Icons.AutoMirrored.Rounded.VolumeUp,
                  contentDescription = "Toggle Story Sound",
                  tint = Color.White,
                )
              }
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("story_viewer_close_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close story",
                tint = Color.White,
              )
            }
          }
        }

        // Center Showcase for TEXT or AUDIO Stories
        when (mediaType) {
          "TEXT" -> {
            Column(
              modifier =
                Modifier.align(Alignment.Center)
                  .verticalScroll(rememberScrollState())
                  .padding(horizontal = 24.dp, vertical = 80.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.14f),
              ) {
                Text(
                  text = "${story.contentKind.ifBlank { "STORY" }} • ${story.category.ifBlank { "Islamic" }}",
                  style = MaterialTheme.typography.labelMedium,
                  color = palette.goldAccent,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
              }
              Text(
                text = story.title.ifBlank { "Islamic Reflection" },
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
              )
              if (story.caption.isNotBlank() && story.articleBody.isNotBlank()) {
                Text(
                  text = story.caption,
                  style = MaterialTheme.typography.titleSmall,
                  color = palette.goldAccent,
                  textAlign = TextAlign.Center,
                )
              }
              val fullBody = story.displayBody()
              if (fullBody.isNotBlank()) {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = Color.Black.copy(alpha = 0.42f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = fullBody,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.94f),
                    textAlign = if (story.articleBody.isNotBlank()) TextAlign.Start else TextAlign.Center,
                    modifier = Modifier.padding(18.dp),
                  )
                }
              }
            }
          }
          "AUDIO" -> {
            val playableUrl = story.mediaUrl.trim()
            val canStream =
              !isRobolectricTest &&
                (playableUrl.startsWith("https://", ignoreCase = true) ||
                  playableUrl.startsWith("content://", ignoreCase = true) ||
                  playableUrl.startsWith("file://", ignoreCase = true))
            var audioPlaying by remember(story.id) { mutableStateOf(canStream) }
            var audioDurationMs by remember(story.id) { mutableLongStateOf(0L) }
            var audioPositionMs by remember(story.id) { mutableLongStateOf(0L) }
            var audioError by remember(story.id) { mutableStateOf<String?>(null) }

            val audioPlayer =
              remember(story.id, playableUrl) {
                if (canStream) {
                  ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(Uri.parse(playableUrl)))
                    prepare()
                    playWhenReady = true
                  }
                } else null
              }

            LaunchedEffect(story.id, canStream) {
              if (canStream) onAudioOrVideoStart()
            }

            if (audioPlayer != null) {
              DisposableEffect(audioPlayer) {
                val listener =
                  object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                      audioPlaying = isPlaying
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                      val dur = audioPlayer.duration
                      if (dur > 0L) audioDurationMs = dur
                      if (playbackState == Player.STATE_ENDED) {
                        audioPlaying = false
                        audioPositionMs = 0L
                        audioPlayer.seekTo(0L)
                        audioPlayer.pause()
                      }
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                      audioPlaying = false
                      audioError = "Unable to stream audio right now. Check connection or audio URL."
                    }
                  }
                audioPlayer.addListener(listener)
                onDispose {
                  audioPlayer.removeListener(listener)
                  audioPlayer.release()
                }
              }

              LaunchedEffect(audioPlayer, audioPlaying) {
                while (true) {
                  val pos = audioPlayer.currentPosition.coerceAtLeast(0L)
                  val dur = audioPlayer.duration
                  audioPositionMs = pos
                  if (dur > 0L) audioDurationMs = dur
                  delay(300L)
                }
              }
            }

            Column(
              modifier =
                Modifier.align(Alignment.Center)
                  .fillMaxWidth()
                  .padding(horizontal = 24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.size(96.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = palette.goldAccent,
                    modifier = Modifier.size(48.dp),
                  )
                }
              }
              if (story.caption.isNotBlank()) {
                Text(
                  text = story.caption,
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                  textAlign = TextAlign.Center,
                )
              }

              Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  if (audioError != null) {
                    Text(
                      text = audioError!!,
                      style = MaterialTheme.typography.bodySmall,
                      color = Color(0xFFFFDAD6),
                      textAlign = TextAlign.Center,
                    )
                  } else if (!canStream) {
                    Text(
                      text = "Audio URL unavailable.",
                      style = MaterialTheme.typography.bodySmall,
                      color = Color.White.copy(alpha = 0.78f),
                    )
                  } else if (audioPlayer != null) {
                    val safeDuration = audioDurationMs.coerceAtLeast(1L)
                    Slider(
                      value = audioPositionMs.coerceIn(0L, safeDuration).toFloat(),
                      onValueChange = { pos ->
                        if (audioDurationMs > 0L) {
                          val target = pos.toLong()
                          audioPositionMs = target
                          audioPlayer.seekTo(target)
                        }
                      },
                      valueRange = 0f..safeDuration.toFloat(),
                      colors =
                        SliderDefaults.colors(
                          thumbColor = palette.goldAccent,
                          activeTrackColor = palette.goldAccent,
                          inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                        ),
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = formatStoryDuration(audioPositionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                      )
                      Text(
                        text = formatStoryDuration(audioDurationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                      )
                    }
                    Spacer(Modifier.height(8.dp))
                    FilledIconButton(
                      onClick = {
                        if (audioPlayer.isPlaying) {
                          audioPlayer.pause()
                        } else {
                          onAudioOrVideoStart()
                          audioPlayer.play()
                        }
                      },
                      modifier = Modifier.size(56.dp).testTag("story_audio_play_pause_button"),
                      colors = IconButtonDefaults.filledIconButtonColors(containerColor = palette.goldAccent),
                    ) {
                      Icon(
                        imageVector = if (audioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (audioPlaying) "Pause Audio" else "Play Audio",
                        tint = Color(0xFF0A241B),
                        modifier = Modifier.size(30.dp),
                      )
                    }
                  }
                }
              }
            }
          }
          else -> {
            if (story.caption.isNotBlank()) {
              Surface(
                color = Color.Black.copy(alpha = 0.52f),
                shape = RoundedCornerShape(16.dp),
                modifier =
                  Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (mediaType == "IMAGE") {
                    Icon(
                      imageVector = Icons.Rounded.Image,
                      contentDescription = null,
                      tint = Color.White.copy(alpha = 0.8f),
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                  }
                  Text(
                    text = story.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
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
