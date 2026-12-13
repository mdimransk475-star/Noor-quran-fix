package com.example.utils

import java.net.URI

sealed interface UrlValidationResult {
  data class Valid(val normalizedUrl: String) : UrlValidationResult

  data class Invalid(val reason: String) : UrlValidationResult
}

object AudioUrlValidator {

  private val blockedVideoAndViewerHosts =
    setOf(
      "youtube.com",
      "www.youtube.com",
      "m.youtube.com",
      "music.youtube.com",
      "youtu.be",
      "drive.google.com",
      "docs.google.com",
      "vimeo.com",
      "www.vimeo.com",
      "facebook.com",
      "www.facebook.com",
      "m.facebook.com",
      "instagram.com",
      "www.instagram.com",
      "tiktok.com",
      "www.tiktok.com",
    )

  fun validateHttpsAudioUrl(rawUrl: String): UrlValidationResult =
    validateDirectMediaUrl(rawUrl, "Audio")

  fun validateHttpsVideoUrl(rawUrl: String): UrlValidationResult =
    validateDirectMediaUrl(rawUrl, "Video")

  private fun validateDirectMediaUrl(rawUrl: String, label: String): UrlValidationResult {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) {
      return UrlValidationResult.Invalid("$label URL cannot be empty.")
    }
    if (trimmed.contains(" ")) {
      return UrlValidationResult.Invalid("$label URL must not contain spaces.")
    }
    if (!trimmed.startsWith("https://", ignoreCase = true)) {
      return if (trimmed.startsWith("http://", ignoreCase = true)) {
        UrlValidationResult.Invalid(
          "Insecure http:// URLs are blocked on Android. Use a direct https:// $label URL."
        )
      } else {
        UrlValidationResult.Invalid(
          "$label URL must start with https:// and point directly to a media file."
        )
      }
    }

    val uri =
      try {
        URI(trimmed)
      } catch (_: Exception) {
        return UrlValidationResult.Invalid("$label URL format is invalid.")
      }

    val host = uri.host?.lowercase()?.trim().orEmpty()
    if (host.isBlank() || !host.contains('.')) {
      return UrlValidationResult.Invalid("$label URL has an invalid domain name.")
    }

    if (blockedVideoAndViewerHosts.any { host == it || host.endsWith(".$it") }) {
      val reason =
        when {
          host.contains("youtube") || host == "youtu.be" ->
            "YouTube links are web pages and cannot play directly in ExoPlayer. Use a direct HTTPS MP3/M4A file URL."
          host.contains("google.com") ->
            "Google Drive / Docs sharing links are HTML viewer pages, not direct streams. Use a direct CDN/R2/Archive.org HTTPS URL."
          else ->
            "Social/video webpage links are not direct streams. Provide a direct HTTPS media URL."
        }
      return UrlValidationResult.Invalid(reason)
    }

    val normalized = "https://" + trimmed.substring(8)
    return UrlValidationResult.Valid(normalized)
  }

  fun validatePlayableUri(rawUri: String): UrlValidationResult {
    val trimmed = rawUri.trim()
    if (trimmed.isBlank()) {
      return UrlValidationResult.Invalid("No audio URL is configured for this Surah or Reciter.")
    }
    if (trimmed.startsWith("file://")) {
      val path = trimmed.removePrefix("file://")
      return if (path.isNotBlank()) {
        UrlValidationResult.Valid(trimmed)
      } else {
        UrlValidationResult.Invalid("Local downloaded audio file path is invalid.")
      }
    }
    return validateHttpsAudioUrl(trimmed)
  }

  fun validateOptionalHttpsUrl(rawUrl: String): UrlValidationResult {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return UrlValidationResult.Valid("")
    if (!trimmed.startsWith("https://", ignoreCase = true)) {
      return UrlValidationResult.Invalid("URL must start with https://.")
    }
    val uri =
      try {
        URI(trimmed)
      } catch (_: Exception) {
        return UrlValidationResult.Invalid("URL format is invalid.")
      }
    val host = uri.host?.lowercase()?.trim().orEmpty()
    if (host.isBlank() || !host.contains('.')) {
      return UrlValidationResult.Invalid("URL has an invalid domain.")
    }
    return UrlValidationResult.Valid("https://" + trimmed.substring(8))
  }
}
