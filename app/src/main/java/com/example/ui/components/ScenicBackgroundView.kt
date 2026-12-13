package com.example.ui.components

import android.net.Uri
import android.view.TextureView
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BackgroundVideoAsset
import com.example.model.ScenicBackground
import com.example.ui.theme.LocalIslamicPalette

@DrawableRes
fun scenicDrawableRes(scenic: ScenicBackground): Int =
  when (scenic) {
    ScenicBackground.NONE -> R.drawable.img_hero_sanctuary
    ScenicBackground.NATURE,
    ScenicBackground.FOREST,
    ScenicBackground.MOUNTAINS -> R.drawable.img_scenic_nature
    ScenicBackground.WATERFALLS,
    ScenicBackground.RIVERS,
    ScenicBackground.WAVES -> R.drawable.img_scenic_waterfall
    ScenicBackground.FIREPLACE -> R.drawable.img_scenic_fireplace
    ScenicBackground.RAINY -> R.drawable.img_ramadan_crescent
  }

@Composable
fun ScenicBackgroundView(
  scenic: ScenicBackground,
  videoEnabled: Boolean,
  isOnline: Boolean,
  modifier: Modifier = Modifier,
  customVideo: BackgroundVideoAsset? = null,
  videoSoundEnabled: Boolean = false,
  videoVolume: Float = 0.6f,
) {
  val palette = LocalIslamicPalette.current
  val context = LocalContext.current

  if (customVideo == null && scenic == ScenicBackground.NONE) {
    Box(
      modifier =
        modifier.background(
          Brush.verticalGradient(
            listOf(
              palette.emeraldGradientStart,
              palette.emeraldGradientEnd.copy(alpha = 0.9f),
              Color(0xFF061611),
            )
          )
        )
    )
    return
  }

  val transition = rememberInfiniteTransition(label = "scenicMotion")
  val scaleAnim by
    transition.animateFloat(
      initialValue = 1.02f,
      targetValue = 1.12f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 16000, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "scenicZoom",
    )

  val activeVideoUrl =
    if (customVideo != null) customVideo.videoUrl else scenic.videoUrl
  val activeKey = customVideo?.resolvedId() ?: scenic.id
  var videoReady by remember(activeKey, activeVideoUrl, videoEnabled, isOnline) {
    mutableStateOf(false)
  }

  Box(modifier = modifier) {
    // Always render high-resolution local animated scenic artwork (works 100% offline & while buffering)
    Image(
      painter = painterResource(id = scenicDrawableRes(scenic)),
      contentDescription = customVideo?.title ?: scenic.titleEn,
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.fillMaxSize().graphicsLayer {
          scaleX = scaleAnim
          scaleY = scaleAnim
        },
    )

    if (customVideo != null && customVideo.thumbnailUrl.startsWith("https://", ignoreCase = true)) {
      AsyncImage(
        model = customVideo.thumbnailUrl,
        contentDescription = customVideo.title,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxSize().graphicsLayer {
            scaleX = scaleAnim
            scaleY = scaleAnim
          },
      )
    }

    val isRobolectricTest = android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    if (!isRobolectricTest && videoEnabled && isOnline && activeVideoUrl.startsWith("https://", ignoreCase = true)) {
      val resolvedTargetVolume = if (videoSoundEnabled) videoVolume.coerceIn(0f, 1f) else 0f
      val exoPlayer =
        remember(activeKey, activeVideoUrl) {
          ExoPlayer.Builder(context).build().apply {
            volume = resolvedTargetVolume
            repeatMode = Player.REPEAT_MODE_ALL
            playWhenReady = true
            setMediaItem(MediaItem.fromUri(Uri.parse(activeVideoUrl)))
            prepare()
          }
        }

      LaunchedEffect(exoPlayer, resolvedTargetVolume) {
        exoPlayer.volume = resolvedTargetVolume
      }

      DisposableEffect(exoPlayer) {
        val listener =
          object : Player.Listener {
            override fun onRenderedFirstFrame() {
              videoReady = true
            }
          }
        exoPlayer.addListener(listener)
        onDispose {
          exoPlayer.removeListener(listener)
          exoPlayer.release()
        }
      }

      AndroidView(
        factory = { ctx ->
          TextureView(ctx).also { tv ->
            exoPlayer.setVideoTextureView(tv)
          }
        },
        update = { tv ->
          exoPlayer.setVideoTextureView(tv)
        },
        modifier = Modifier.fillMaxSize().alpha(if (videoReady) 1f else 0f),
      )
    }

    // Peaceful scrim so player controls & Surah typography stay crisp and legible
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(
                Color.Black.copy(alpha = 0.56f),
                Color.Black.copy(alpha = 0.38f),
                Color(0xFF04140F).copy(alpha = 0.88f),
              )
            )
          )
    )
  }
}
