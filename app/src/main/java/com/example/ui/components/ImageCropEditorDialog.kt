package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.utils.CropAspectPreset
import com.example.utils.ImageCropUtils
import kotlin.math.max
import kotlinx.coroutines.launch

@Composable
fun ImageCropEditorDialog(
  sourceUriOrUrl: String,
  title: String = "Crop & Frame Artwork",
  initialAspect: CropAspectPreset = CropAspectPreset.SQUARE_1_1,
  onDismiss: () -> Unit,
  onCropped: (Uri) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var bitmap by remember { mutableStateOf<Bitmap?>(null) }
  var loadError by remember { mutableStateOf<String?>(null) }
  var isLoading by remember { mutableStateOf(true) }
  var isSaving by remember { mutableStateOf(false) }

  var selectedPreset by remember { mutableStateOf(initialAspect) }
  var zoom by remember { mutableFloatStateOf(1f) }
  var panX by remember { mutableFloatStateOf(0f) }
  var panY by remember { mutableFloatStateOf(0f) }
  var showCleanPreview by remember { mutableStateOf(false) }
  var viewportSize by remember { mutableStateOf(IntSize(600, 600)) }

  LaunchedEffect(sourceUriOrUrl) {
    isLoading = true
    loadError = null
    val res = ImageCropUtils.decodeBitmapForCrop(context, sourceUriOrUrl)
    res
      .onSuccess { bmp ->
        bitmap = bmp
        isLoading = false
      }
      .onFailure { err ->
        loadError = err.localizedMessage ?: "Failed to load image for cropping."
        isLoading = false
      }
  }

  Dialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize().padding(12.dp),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF0A0C0B),
      tonalElevation = 8.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Crop, contentDescription = null, tint = Color(0xFFD4AF37))
            Spacer(Modifier.width(8.dp))
            Text(
              title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
          }
          IconButton(
            onClick = { if (!isSaving) onDismiss() },
            modifier = Modifier.testTag("crop_close_button"),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
          }
        }

        // Aspect ratio selector
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CropAspectPreset.entries.forEach { preset ->
            FilterChip(
              selected = selectedPreset == preset,
              onClick = {
                selectedPreset = preset
                zoom = 1f
                panX = 0f
                panY = 0f
              },
              label = { Text(preset.label) },
              modifier = Modifier.testTag("crop_aspect_${preset.name.lowercase()}"),
            )
          }
        }

        // Interactive Crop Viewport
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .weight(1f)
              .clip(RoundedCornerShape(18.dp))
              .background(Color.Black)
              .clipToBounds()
              .onSizeChanged { viewportSize = it }
              .pointerInput(bitmap, selectedPreset) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                  val bmp = bitmap ?: return@detectTransformGestures
                  val nextZoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                  val vpW = viewportSize.width.toFloat().coerceAtLeast(1f)
                  val vpH = viewportSize.height.toFloat().coerceAtLeast(1f)
                  val aspect = selectedPreset.ratio ?: (bmp.width.toFloat() / bmp.height.toFloat())
                  val (frameW, frameH) =
                    if (vpW / vpH > aspect) (vpH * aspect) to vpH else vpW to (vpW / aspect)
                  val baseScale = max(frameW / bmp.width.toFloat(), frameH / bmp.height.toFloat())
                  val maxPanX = max(0f, (bmp.width * baseScale * nextZoom - frameW) / 2f)
                  val maxPanY = max(0f, (bmp.height * baseScale * nextZoom - frameH) / 2f)
                  zoom = nextZoom
                  panX = (panX + pan.x).coerceIn(-maxPanX, maxPanX)
                  panY = (panY + pan.y).coerceIn(-maxPanY, maxPanY)
                }
              },
          contentAlignment = Alignment.Center,
        ) {
          when {
            isLoading -> CircularProgressIndicator(color = Color(0xFFD4AF37))
            loadError != null ->
              Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(loadError.orEmpty(), color = Color(0xFFFFB4AB))
                TextButton(onClick = onDismiss) { Text("Close") }
              }
            bitmap != null -> {
              val bmp = bitmap!!
              val vpW = viewportSize.width.toFloat().coerceAtLeast(1f)
              val vpH = viewportSize.height.toFloat().coerceAtLeast(1f)
              val aspect = selectedPreset.ratio ?: (bmp.width.toFloat() / bmp.height.toFloat())
              val (frameW, frameH) =
                if (vpW / vpH > aspect) (vpH * aspect) to vpH else vpW to (vpW / aspect)
              val baseScale = max(frameW / bmp.width.toFloat(), frameH / bmp.height.toFloat())
              val imageScale =
                if (showCleanPreview) 1f else zoom

              // Image
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Crop preview image",
                contentScale = ContentScale.Fit,
                modifier =
                  Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                      // Map baseScale relative to ContentScale.Fit size inside Box
                      val fitScale = kotlin.math.min(vpW / bmp.width.toFloat(), vpH / bmp.height.toFloat())
                      val ratio = (baseScale / fitScale) * imageScale
                      scaleX = ratio
                      scaleY = ratio
                      translationX = panX
                      translationY = panY
                    },
              )

              // Crop frame overlay + rule-of-thirds grid
              Canvas(modifier = Modifier.fillMaxSize()) {
                val fw = frameW
                val fh = frameH
                val left = (size.width - fw) / 2f
                val top = (size.height - fh) / 2f
                val scrimAlpha = if (showCleanPreview) 0.92f else 0.58f
                val scrim = Color.Black.copy(alpha = scrimAlpha)

                // Darkened exterior around crop frame
                drawRect(scrim, topLeft = Offset(0f, 0f), size = Size(size.width, top))
                drawRect(scrim, topLeft = Offset(0f, top + fh), size = Size(size.width, (size.height - top - fh).coerceAtLeast(0f)))
                drawRect(scrim, topLeft = Offset(0f, top), size = Size(left, fh))
                drawRect(scrim, topLeft = Offset(left + fw, top), size = Size((size.width - left - fw).coerceAtLeast(0f), fh))

                // Frame border
                drawRect(
                  color = Color(0xFFD4AF37),
                  topLeft = Offset(left, top),
                  size = Size(fw, fh),
                  style = Stroke(width = 3f),
                )

                if (!showCleanPreview) {
                  val gridColor = Color.White.copy(alpha = 0.25f)
                  for (i in 1..2) {
                    val x = left + fw * (i / 3f)
                    val y = top + fh * (i / 3f)
                    drawLine(gridColor, Offset(x, top), Offset(x, top + fh), strokeWidth = 1.5f)
                    drawLine(gridColor, Offset(left, y), Offset(left + fw, y), strokeWidth = 1.5f)
                  }
                }
              }
            }
          }
        }

        // Zoom & Reset Controls
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
              onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f) },
              modifier = Modifier.testTag("crop_zoom_out"),
            ) {
              Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = Color.White)
            }
            IconButton(
              onClick = { zoom = (zoom + 0.25f).coerceAtMost(5f) },
              modifier = Modifier.testTag("crop_zoom_in"),
            ) {
              Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = Color.White)
            }
            IconButton(
              onClick = {
                zoom = 1f
                panX = 0f
                panY = 0f
              },
              modifier = Modifier.testTag("crop_reset_button"),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = "Reset crop", tint = Color.White)
            }
          }

          OutlinedButton(
            onClick = { showCleanPreview = !showCleanPreview },
            modifier = Modifier.testTag("crop_preview_toggle"),
          ) {
            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (showCleanPreview) "Edit Grid" else "Preview")
          }
        }

        // Bottom Action Buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { if (!isSaving) onDismiss() },
            modifier = Modifier.weight(1f).height(48.dp),
            enabled = !isSaving,
          ) {
            Text("Cancel")
          }
          Button(
            onClick = {
              val bmp = bitmap ?: return@Button
              if (isSaving) return@Button
              isSaving = true
              scope.launch {
                val res =
                  ImageCropUtils.cropBitmapAndSaveJpeg(
                    context = context,
                    sourceBitmap = bmp,
                    targetAspectRatio = selectedPreset.ratio,
                    zoom = zoom,
                    panX = panX,
                    panY = panY,
                    viewportWidth = viewportSize.width.toFloat().coerceAtLeast(1f),
                    viewportHeight = viewportSize.height.toFloat().coerceAtLeast(1f),
                  )
                isSaving = false
                res
                  .onSuccess { uri -> onCropped(uri) }
                  .onFailure { err ->
                    loadError = err.localizedMessage ?: "Failed to crop image."
                  }
              }
            },
            enabled = !isLoading && bitmap != null && !isSaving,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E6F5C), contentColor = Color.White),
            modifier = Modifier.weight(1f).height(48.dp).testTag("crop_apply_button"),
          ) {
            if (isSaving) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
              Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Save Crop", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}
