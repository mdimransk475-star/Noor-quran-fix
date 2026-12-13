package com.example

import com.example.data.local.AllahNamesData
import com.example.data.local.IslamicData
import com.example.data.local.QuranCatalog
import com.example.model.QuranAudioTrack
import com.example.utils.AudioUrlValidator
import com.example.utils.PrayerTimeCalculator
import com.example.utils.UrlValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun quranCatalogHasAll114SurahsAnd30Juz() {
    assertEquals(114, QuranCatalog.allSurahs.size)
    assertEquals(30, QuranCatalog.allJuz.size)
    assertEquals(6236, QuranCatalog.allSurahs.sumOf { it.ayahCount })
  }

  @Test
  fun allahNamesHas99Entries() {
    assertEquals(99, AllahNamesData.all99Names.size)
    assertEquals(99, AllahNamesData.all99Names.map { it.number }.toSet().size)
  }

  @Test
  fun qariAudioUrlsAreValid() {
    assertTrue(IslamicData.qaris.size >= 8)
    IslamicData.qaris.forEach { qari ->
      val url = qari.surahAudioUrl(1)
      assertTrue(url.startsWith("https://"))
      assertTrue(url.endsWith("001.mp3"))
      assertTrue(AudioUrlValidator.validateHttpsAudioUrl(url) is UrlValidationResult.Valid)
    }
  }

  @Test
  fun audioUrlValidatorAcceptsDirectHttpsUrlsAndNormalizesScheme() {
    val mp3 = AudioUrlValidator.validateHttpsAudioUrl("https://server8.mp3quran.net/afs/001.mp3")
    assertTrue(mp3 is UrlValidationResult.Valid)
    assertEquals(
      "https://server8.mp3quran.net/afs/001.mp3",
      (mp3 as UrlValidationResult.Valid).normalizedUrl,
    )

    val uppercaseScheme =
      AudioUrlValidator.validateHttpsAudioUrl("  HTTPS://cdn.example.com/audio/002.m4a?dl=1  ")
    assertTrue(uppercaseScheme is UrlValidationResult.Valid)
    assertEquals(
      "https://cdn.example.com/audio/002.m4a?dl=1",
      (uppercaseScheme as UrlValidationResult.Valid).normalizedUrl,
    )
  }

  @Test
  fun audioUrlValidatorRejectsEmptyHttpRelativeAndViewerUrls() {
    val invalidInputs =
      listOf(
        "",
        "   ",
        "/001.mp3",
        "http://server8.mp3quran.net/afs/001.mp3",
        "https://cdn.example.com/surah 001.mp3",
        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        "https://youtu.be/abc123",
        "https://drive.google.com/file/d/123456/view?usp=sharing",
        "https://docs.google.com/uc?id=123",
        "https://vimeo.com/123456",
        "https://localhost/001.mp3",
      )

    invalidInputs.forEach { url ->
      val res = AudioUrlValidator.validateHttpsAudioUrl(url)
      assertTrue("Expected '$url' to be rejected", res is UrlValidationResult.Invalid)
    }

    assertTrue(AudioUrlValidator.validatePlayableUri("/001.mp3") is UrlValidationResult.Invalid)
    assertTrue(AudioUrlValidator.validatePlayableUri("file://") is UrlValidationResult.Invalid)
    assertTrue(
      AudioUrlValidator.validatePlayableUri("file:///data/user/0/app/001.mp3")
        is UrlValidationResult.Valid
    )
  }

  @Test
  fun quranAudioTrackMetadataPreservesSurahAndReciterNames() {
    val track =
      QuranAudioTrack(
        id = "aud_1",
        title = "Surah Al-Fatihah",
        surahNumber = 1,
        surahName = "Al-Fatihah",
        reciterId = "alafasy",
        reciterName = "Mishary Rashid Alafasy",
        audioType = "Complete Surah",
        audioUrl = "https://server8.mp3quran.net/afs/001.mp3",
      )
    assertEquals(1, track.surahNumber)
    assertEquals("Al-Fatihah", track.surahName)
    assertEquals("Mishary Rashid Alafasy", track.reciterName)
  }

  @Test
  fun prayerTimesAndQiblaCalculationForDhaka() {
    val bearing = PrayerTimeCalculator.calculateQiblaBearing(23.8103, 90.4125)
    assertTrue("Qibla bearing from Dhaka should be ~277 deg, was $bearing", bearing in 275f..280f)

    val prayer =
      PrayerTimeCalculator.calculatePrayerTimes(23.8103, 90.4125, 6.0, "ঢাকা", "Dhaka")
    assertTrue(prayer.fajr.endsWith("AM"))
    assertTrue(prayer.maghrib.endsWith("PM"))
    assertEquals("১২৩", PrayerTimeCalculator.toBengaliDigits(123))
  }
}
