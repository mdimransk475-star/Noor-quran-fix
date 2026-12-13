package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class CropAspectPreset(
  val label: String,
  val ratio: Float?, // width / height; null = original image ratio
) {
  SQUARE_1_1("1:1 Square", 1f),
  PORTRAIT_4_5("4:5 Portrait", 4f / 5f),
  PORTRAIT_9_16("9:16 Story", 9f / 16f),
  LANDSCAPE_16_9("16:9 Wide", 16f / 9f),
  ORIGINAL("Original", null),
}

data class CropRectSpec(
  val left: Int,
  val top: Int,
  val width: Int,
  val height: Int,
)

object ImageCropUtils {

  /**
   * Computes pixel coordinates inside [bitmapWidth] x [bitmapHeight] corresponding to the
   * user's interactive zoom & pan inside the square/rectangular crop viewport.
   */
  fun computeCropRect(
    bitmapWidth: Int,
    bitmapHeight: Int,
    targetAspectRatio: Float?,
    zoom: Float,
    panX: Float,
    panY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
  ): CropRectSpec {
    val safeBmpW = bitmapWidth.coerceAtLeast(1)
    val safeBmpH = bitmapHeight.coerceAtLeast(1)
    val vpW = viewportWidth.coerceAtLeast(1f)
    val vpH = viewportHeight.coerceAtLeast(1f)

    val resolvedAspect = targetAspectRatio ?: (safeBmpW.toFloat() / safeBmpH.toFloat())
    // Crop frame occupies as much of viewport as fits with aspect ratio
    val frameW: Float
    val frameH: Float
    if (vpW / vpH > resolvedAspect) {
      frameH = vpH
      frameW = frameH * resolvedAspect
    } else {
      frameW = vpW
      frameH = frameW / resolvedAspect
    }

    // At zoom=1f, base scale fits image tightly to cover the crop frame
    val baseScale = max(frameW / safeBmpW.toFloat(), frameH / safeBmpH.toFloat())
    val effectiveScale = baseScale * zoom.coerceIn(1f, 5f)

    val displayedW = safeBmpW * effectiveScale
    val displayedH = safeBmpH * effectiveScale

    val maxPanX = max(0f, (displayedW - frameW) / 2f)
    val maxPanY = max(0f, (displayedH - frameH) / 2f)
    val clampedPanX = panX.coerceIn(-maxPanX, maxPanX)
    val clampedPanY = panY.coerceIn(-maxPanY, maxPanY)

    // Frame center relative to displayed image top-left:
    val imgLeftInFrame = (frameW - displayedW) / 2f + clampedPanX
    val imgTopInFrame = (frameH - displayedH) / 2f + clampedPanY

    val rawLeft = ((-imgLeftInFrame) / effectiveScale).roundToInt().coerceIn(0, safeBmpW - 1)
    val rawTop = ((-imgTopInFrame) / effectiveScale).roundToInt().coerceIn(0, safeBmpH - 1)
    val rawWidth = (frameW / effectiveScale).roundToInt().coerceIn(1, safeBmpW - rawLeft)
    val rawHeight = (frameH / effectiveScale).roundToInt().coerceIn(1, safeBmpH - rawTop)

    return CropRectSpec(
      left = rawLeft,
      top = rawTop,
      width = rawWidth,
      height = rawHeight,
    )
  }

  suspend fun decodeBitmapForCrop(
    context: Context,
    source: String,
    maxDimensionPx: Int = 2048,
  ): Result<Bitmap> =
    withContext(Dispatchers.IO) {
      try {
        val bytes =
          if (source.startsWith("https://", ignoreCase = true) || source.startsWith("http://", ignoreCase = true)) {
            val conn = (URL(source).openConnection() as HttpURLConnection).apply {
              connectTimeout = 15_000
              readTimeout = 20_000
              instanceFollowRedirects = true
            }
            conn.inputStream.use { it.readBytes() }
          } else {
            val uri = Uri.parse(source)
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
              ?: throw IllegalStateException("Cannot read image file.")
          }

        if (bytes.isEmpty()) {
          throw IllegalStateException("Image file is empty.")
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
          throw IllegalStateException("Invalid or unsupported image format.")
        }

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDimensionPx || bounds.outHeight / sampleSize > maxDimensionPx) {
          sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
          inSampleSize = sampleSize
          inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp =
          BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
            ?: throw IllegalStateException("Failed to decode selected image.")
        Result.success(bmp)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun cropBitmapAndSaveJpeg(
    context: Context,
    sourceBitmap: Bitmap,
    targetAspectRatio: Float?,
    zoom: Float,
    panX: Float,
    panY: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    outputMaxDimPx: Int = 1440,
  ): Result<Uri> =
    withContext(Dispatchers.IO) {
      try {
        val rect =
          computeCropRect(
            bitmapWidth = sourceBitmap.width,
            bitmapHeight = sourceBitmap.height,
            targetAspectRatio = targetAspectRatio,
            zoom = zoom,
            panX = panX,
            panY = panY,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
          )
        val cropped = Bitmap.createBitmap(sourceBitmap, rect.left, rect.top, rect.width, rect.height)
        val maxSide = max(cropped.width, cropped.height)
        val finalBitmap =
          if (maxSide > outputMaxDimPx) {
            val scale = outputMaxDimPx.toFloat() / maxSide.toFloat()
            val w = max(1, (cropped.width * scale).roundToInt())
            val h = max(1, (cropped.height * scale).roundToInt())
            Bitmap.createScaledBitmap(cropped, w, h, true).also {
              if (it !== cropped) cropped.recycle()
            }
          } else {
            cropped
          }

        val outDir = File(context.cacheDir, "cropped_images").apply { mkdirs() }
        val outFile = File(outDir, "crop_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
          finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        if (finalBitmap !== sourceBitmap) {
          finalBitmap.recycle()
        }
        Result.success(Uri.fromFile(outFile))
      } catch (e: Exception) {
        Result.failure(e)
      }
    }
}
