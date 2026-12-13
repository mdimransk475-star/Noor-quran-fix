package com.example.data.repository

import android.content.Context
import com.example.data.local.BookmarkEntity
import com.example.data.local.CachedAyahEntity
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.QuranCatalog
import com.example.data.local.QuranDao
import com.example.data.local.ReadingHistoryEntity
import com.example.data.local.RecentlyPlayedEntity
import com.example.data.remote.AlQuranApi
import com.example.model.Ayah
import com.example.model.Qari
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

sealed interface SurahLoadResult {
  data class Success(val ayahs: List<Ayah>, val fromCache: Boolean) : SurahLoadResult

  data class Error(val message: String, val fallbackAyahs: List<Ayah> = emptyList()) : SurahLoadResult
}

data class StorageStats(
  val totalAudioBytes: Long = 0L,
  val audioTrackCount: Int = 0,
  val cachedSurahAyahCount: Int = 0,
  val tempCacheBytes: Long = 0L,
)

data class VerseSearchResult(
  val surahNumber: Int,
  val ayahNumber: Int,
  val surahNameBn: String,
  val surahNameEn: String,
  val text: String,
)

class QuranRepository(
  private val context: Context,
  private val quranDao: QuranDao,
) {

  private val okHttpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .build()

  private val quickProbeClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(4, TimeUnit.SECONDS)
      .readTimeout(4, TimeUnit.SECONDS)
      .build()

  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  private val api: AlQuranApi =
    Retrofit.Builder()
      .baseUrl("https://api.alquran.cloud/v1/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(AlQuranApi::class.java)

  val bookmarks: Flow<List<BookmarkEntity>> = quranDao.observeBookmarks()
  val readingHistory: Flow<List<ReadingHistoryEntity>> = quranDao.observeReadingHistory()
  val downloadedAudio: Flow<List<DownloadedAudioEntity>> = quranDao.observeDownloadedAudio()
  val recentlyPlayed: Flow<List<RecentlyPlayedEntity>> = quranDao.observeRecentlyPlayed()

  suspend fun getSurahAyahs(surahNumber: Int): SurahLoadResult =
    withContext(Dispatchers.IO) {
      val expectedCount = QuranCatalog.getSurah(surahNumber).ayahCount
      val cached = quranDao.getCachedSurahAyahs(surahNumber)
      if (cached.size >= expectedCount) {
        return@withContext SurahLoadResult.Success(cached.map { it.toDomain() }, fromCache = true)
      }

      try {
        val response = api.getSurahWithTranslations(surahNumber)
        val editions = response.data
        val arabicEdition = editions.firstOrNull { it.edition.identifier.contains("quran") } ?: editions.getOrNull(0)
        val bengaliEdition = editions.firstOrNull { it.edition.language == "bn" } ?: editions.getOrNull(1)
        val englishEdition = editions.firstOrNull { it.edition.language == "en" } ?: editions.getOrNull(2)

        if (arabicEdition == null || arabicEdition.ayahs.isEmpty()) {
          val fallback = QuranCatalog.bundledSurahAyahs[surahNumber].orEmpty()
          return@withContext if (fallback.isNotEmpty()) {
            SurahLoadResult.Success(fallback, fromCache = true)
          } else {
            SurahLoadResult.Error("Unable to load Surah $surahNumber", fallback)
          }
        }

        val tafsirResponse = runCatching { api.getSurahTafsirEditions(surahNumber) }.getOrNull()
        val tafsirEnEdition = tafsirResponse?.data?.firstOrNull { it.edition.language == "en" }
        val tafsirArEdition = tafsirResponse?.data?.firstOrNull { it.edition.identifier.contains("muyassar") }
        val surahInfo = QuranCatalog.getSurah(surahNumber)

        val entities =
          arabicEdition.ayahs.mapIndexed { index, arAyah ->
            val bnText = bengaliEdition?.ayahs?.getOrNull(index)?.text ?: ""
            val enText = englishEdition?.ayahs?.getOrNull(index)?.text ?: ""
            val remoteTafsirEn = tafsirEnEdition?.ayahs?.getOrNull(index)?.text.orEmpty()
            val remoteTafsirAr = tafsirArEdition?.ayahs?.getOrNull(index)?.text.orEmpty()
            val composedTafsirEn =
              if (remoteTafsirEn.isNotBlank()) remoteTafsirEn
              else com.example.data.local.IslamicData.getConciseTafsir(
                surahNumber = surahNumber,
                ayahNumber = arAyah.numberInSurah,
                isBengali = false,
                surahNameBn = surahInfo.bengaliName,
                surahNameEn = surahInfo.englishName,
              )
            val composedTafsirBn =
              buildString {
                if (bnText.isNotBlank()) {
                  append(
                    com.example.data.local.IslamicData.getConciseTafsir(
                      surahNumber = surahNumber,
                      ayahNumber = arAyah.numberInSurah,
                      isBengali = true,
                      surahNameBn = surahInfo.bengaliName,
                      surahNameEn = surahInfo.englishName,
                    )
                  )
                }
                if (remoteTafsirAr.isNotBlank()) {
                  append("\nতাফসীরে মুয়াসসার: ").append(remoteTafsirAr)
                }
              }

            CachedAyahEntity(
              surahNumber = surahNumber,
              ayahNumber = arAyah.numberInSurah,
              globalNumber = arAyah.number,
              arabicText = arAyah.text,
              bengaliText = bnText,
              englishText = enText,
              juz = arAyah.juz,
              page = arAyah.page,
              tafsirBn = composedTafsirBn,
              tafsirEn = composedTafsirEn,
            )
          }

        quranDao.insertAyahs(entities)
        SurahLoadResult.Success(entities.map { it.toDomain() }, fromCache = false)
      } catch (e: Exception) {
        val bundled = QuranCatalog.bundledSurahAyahs[surahNumber].orEmpty()
        if (bundled.isNotEmpty()) {
          SurahLoadResult.Success(bundled, fromCache = true)
        } else if (cached.isNotEmpty()) {
          SurahLoadResult.Success(cached.map { it.toDomain() }, fromCache = true)
        } else {
          SurahLoadResult.Error(e.localizedMessage ?: "Network unavailable", emptyList())
        }
      }
    }

  suspend fun getStorageStats(): StorageStats =
    withContext(Dispatchers.IO) {
      val downloaded = quranDao.getAllDownloadedAudio()
      val audioBytes = downloaded.sumOf { entity ->
        val f = File(entity.localFilePath)
        if (f.exists()) f.length() else entity.fileSizeBytes
      }
      val ayahCount = quranDao.getCachedAyahCount()
      val tempBytes = directorySize(context.cacheDir)
      StorageStats(
        totalAudioBytes = audioBytes,
        audioTrackCount = downloaded.size,
        cachedSurahAyahCount = ayahCount,
        tempCacheBytes = tempBytes,
      )
    }

  suspend fun clearCacheFiles(): Long =
    withContext(Dispatchers.IO) {
      val before = directorySize(context.cacheDir)
      context.cacheDir.listFiles()?.forEach { child ->
        runCatching { child.deleteRecursively() }
      }
      before
    }

  suspend fun isAudioUrlReachable(url: String): Boolean =
    withContext(Dispatchers.IO) {
      if (url.startsWith("file://")) {
        return@withContext File(url.removePrefix("file://")).exists()
      }
      if (!url.startsWith("https://") && !url.startsWith("http://")) return@withContext false
      runCatching {
        val headReq = Request.Builder().url(url).head().build()
        quickProbeClient.newCall(headReq).execute().use { resp ->
          if (resp.isSuccessful) return@withContext true
          if (resp.code == 405 || resp.code == 403) {
            val rangeReq = Request.Builder().url(url).addHeader("Range", "bytes=0-1").build()
            quickProbeClient.newCall(rangeReq).execute().use { rangeResp ->
              return@withContext rangeResp.isSuccessful || rangeResp.code == 206
            }
          }
          false
        }
      }.getOrDefault(false)
    }

  private fun directorySize(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var total = 0L
    dir.listFiles()?.forEach { file ->
      total += if (file.isDirectory) directorySize(file) else file.length()
    }
    return total
  }

  suspend fun searchVerses(query: String, preferBengali: Boolean): List<VerseSearchResult> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.length < 2) return@withContext emptyList()

      val localMatches =
        quranDao.searchCachedAyahs(trimmed).map { entity ->
          val surah = QuranCatalog.getSurah(entity.surahNumber)
          VerseSearchResult(
            surahNumber = entity.surahNumber,
            ayahNumber = entity.ayahNumber,
            surahNameBn = surah.bengaliName,
            surahNameEn = surah.englishName,
            text = if (preferBengali) entity.bengaliText else entity.englishText,
          )
        }

      try {
        val edition = if (preferBengali) "bn.bengali" else "en.sahih"
        val remote = api.searchVerses(trimmed, edition)
        val remoteMatches =
          remote.data?.matches?.take(30)?.map { match ->
            val surah = QuranCatalog.getSurah(match.surah.number)
            VerseSearchResult(
              surahNumber = match.surah.number,
              ayahNumber = match.numberInSurah,
              surahNameBn = surah.bengaliName,
              surahNameEn = surah.englishName,
              text = match.text,
            )
          } ?: emptyList()

        (remoteMatches + localMatches).distinctBy { it.surahNumber to it.ayahNumber }
      } catch (_: Exception) {
        localMatches
      }
    }

  suspend fun toggleBookmark(ayah: Ayah) {
    withContext(Dispatchers.IO) {
      val surah = QuranCatalog.getSurah(ayah.surahNumber)
      quranDao.insertBookmark(
        BookmarkEntity(
          surahNumber = ayah.surahNumber,
          ayahNumber = ayah.ayahNumber,
          surahNameBn = surah.bengaliName,
          surahNameEn = surah.englishName,
          arabicPreview = ayah.arabicText,
          bengaliPreview = ayah.bengaliText,
        )
      )
      val user = com.example.data.firebase.FirebaseClient.auth().currentUser
      if (user != null) {
        runCatching {
          val docId = "${ayah.surahNumber}_${ayah.ayahNumber}"
          com.example.data.firebase.FirebaseClient.firestore(context)
            .collection("users")
            .document(user.uid)
            .collection("bookmarks")
            .document(docId)
            .set(
              mapOf(
                "surahNumber" to ayah.surahNumber,
                "ayahNumber" to ayah.ayahNumber,
                "surahNameBn" to surah.bengaliName,
                "surahNameEn" to surah.englishName,
                "arabicPreview" to ayah.arabicText,
                "bengaliPreview" to ayah.bengaliText,
                "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
              )
            )
        }
      }
    }
  }

  suspend fun removeBookmark(surahNumber: Int, ayahNumber: Int) {
    withContext(Dispatchers.IO) {
      quranDao.deleteBookmark(surahNumber, ayahNumber)
      val user = com.example.data.firebase.FirebaseClient.auth().currentUser
      if (user != null) {
        runCatching {
          com.example.data.firebase.FirebaseClient.firestore(context)
            .collection("users")
            .document(user.uid)
            .collection("bookmarks")
            .document("${surahNumber}_${ayahNumber}")
            .delete()
        }
      }
    }
  }

  suspend fun recordReadingHistory(surahNumber: Int, ayahNumber: Int) {
    withContext(Dispatchers.IO) {
      quranDao.upsertReadingHistory(
        ReadingHistoryEntity(surahNumber = surahNumber, lastAyahNumber = ayahNumber)
      )
    }
  }

  suspend fun recordRecentlyPlayed(qariId: String, surahNumber: Int) {
    withContext(Dispatchers.IO) {
      quranDao.removeDuplicateRecent(qariId, surahNumber)
      quranDao.insertRecentlyPlayed(RecentlyPlayedEntity(qariId = qariId, surahNumber = surahNumber))
    }
  }

  suspend fun getDownloadedLocalUriOrNull(qariId: String, surahNumber: Int): String? =
    withContext(Dispatchers.IO) {
      val local = quranDao.getDownloadedAudio(qariId, surahNumber)
      if (local != null && File(local.localFilePath).exists()) {
        "file://${local.localFilePath}"
      } else {
        null
      }
    }

  suspend fun getPlayableUri(qari: Qari, surahNumber: Int): String =
    withContext(Dispatchers.IO) {
      val local = quranDao.getDownloadedAudio(qari.id, surahNumber)
      if (local != null && File(local.localFilePath).exists()) {
        "file://${local.localFilePath}"
      } else if (qari.streamBaseUrl.isBlank()) {
        ""
      } else {
        qari.surahAudioUrl(surahNumber)
      }
    }

  suspend fun downloadSurahAudio(
    qari: Qari,
    surahNumber: Int,
    onProgress: (Float) -> Unit,
  ): Result<DownloadedAudioEntity> =
    withContext(Dispatchers.IO) {
      try {
        val rawUrl = if (qari.streamBaseUrl.isBlank()) "" else qari.surahAudioUrl(surahNumber)
        val validation = com.example.utils.AudioUrlValidator.validateHttpsAudioUrl(rawUrl)
        if (validation is com.example.utils.UrlValidationResult.Invalid) {
          return@withContext Result.failure(Exception(validation.reason))
        }
        val validUrl = (validation as com.example.utils.UrlValidationResult.Valid).normalizedUrl

        val dir = File(context.filesDir, "recitations/${qari.id}")
        if (!dir.exists()) dir.mkdirs()
        val padded = surahNumber.toString().padStart(3, '0')
        val targetFile = File(dir, "$padded.mp3")
        val tempFile = File(dir, "$padded.mp3.tmp")

        val request = Request.Builder().url(validUrl).build()
        okHttpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            return@withContext Result.failure(Exception("HTTP ${response.code}"))
          }
          val body = response.body ?: return@withContext Result.failure(Exception("Empty stream"))
          val totalBytes = body.contentLength()
          body.byteStream().use { input ->
            FileOutputStream(tempFile).use { output ->
              val buffer = ByteArray(8 * 1024)
              var downloaded = 0L
              var read: Int
              while (input.read(buffer).also { read = it } != -1) {
                output.write(buffer, 0, read)
                downloaded += read
                if (totalBytes > 0) {
                  onProgress((downloaded.toFloat() / totalBytes).coerceIn(0f, 1f))
                }
              }
            }
          }
        }
        if (targetFile.exists()) targetFile.delete()
        tempFile.renameTo(targetFile)

        val entity =
          DownloadedAudioEntity(
            qariId = qari.id,
            surahNumber = surahNumber,
            localFilePath = targetFile.absolutePath,
            fileSizeBytes = targetFile.length(),
          )
        quranDao.insertDownloadedAudio(entity)
        onProgress(1f)
        Result.success(entity)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun deleteDownloadedAudio(qariId: String, surahNumber: Int) {
    withContext(Dispatchers.IO) {
      val existing = quranDao.getDownloadedAudio(qariId, surahNumber)
      if (existing != null) {
        File(existing.localFilePath).delete()
      }
      quranDao.deleteDownloadedAudio(qariId, surahNumber)
    }
  }
}
