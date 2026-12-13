package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.Ayah
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_ayahs", primaryKeys = ["surahNumber", "ayahNumber"])
data class CachedAyahEntity(
  val surahNumber: Int,
  val ayahNumber: Int,
  val globalNumber: Int,
  val arabicText: String,
  val bengaliText: String,
  val englishText: String,
  val juz: Int,
  val page: Int,
  val tafsirBn: String = "",
  val tafsirEn: String = "",
) {
  fun toDomain(): Ayah =
    Ayah(
      surahNumber = surahNumber,
      ayahNumber = ayahNumber,
      globalNumber = globalNumber,
      arabicText = arabicText,
      bengaliText = bengaliText,
      englishText = englishText,
      juz = juz,
      page = page,
      tafsirBn = tafsirBn,
      tafsirEn = tafsirEn,
    )
}

@Entity(tableName = "bookmarks", primaryKeys = ["surahNumber", "ayahNumber"])
data class BookmarkEntity(
  val surahNumber: Int,
  val ayahNumber: Int,
  val surahNameBn: String,
  val surahNameEn: String,
  val arabicPreview: String,
  val bengaliPreview: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reading_history")
data class ReadingHistoryEntity(
  @PrimaryKey val surahNumber: Int,
  val lastAyahNumber: Int,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "downloaded_audio", primaryKeys = ["qariId", "surahNumber"])
data class DownloadedAudioEntity(
  val qariId: String,
  val surahNumber: Int,
  val localFilePath: String,
  val fileSizeBytes: Long,
  val downloadedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "recently_played")
data class RecentlyPlayedEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val qariId: String,
  val surahNumber: Int,
  val playedAt: Long = System.currentTimeMillis(),
)

@Dao
interface QuranDao {
  @Query("SELECT * FROM cached_ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
  suspend fun getCachedSurahAyahs(surahNumber: Int): List<CachedAyahEntity>

  @Query("SELECT COUNT(*) FROM cached_ayahs")
  suspend fun getCachedAyahCount(): Int

  @Query(
    "SELECT * FROM cached_ayahs WHERE bengaliText LIKE '%' || :query || '%' OR englishText LIKE '%' || :query || '%' OR arabicText LIKE '%' || :query || '%' LIMIT 40"
  )
  suspend fun searchCachedAyahs(query: String): List<CachedAyahEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAyahs(ayahs: List<CachedAyahEntity>)

  @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
  fun observeBookmarks(): Flow<List<BookmarkEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBookmark(bookmark: BookmarkEntity)

  @Query("DELETE FROM bookmarks WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
  suspend fun deleteBookmark(surahNumber: Int, ayahNumber: Int)

  @Query("SELECT * FROM reading_history ORDER BY timestamp DESC LIMIT 20")
  fun observeReadingHistory(): Flow<List<ReadingHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertReadingHistory(entry: ReadingHistoryEntity)

  @Query("SELECT * FROM downloaded_audio ORDER BY downloadedAt DESC")
  fun observeDownloadedAudio(): Flow<List<DownloadedAudioEntity>>

  @Query("SELECT * FROM downloaded_audio")
  suspend fun getAllDownloadedAudio(): List<DownloadedAudioEntity>

  @Query("SELECT * FROM downloaded_audio WHERE qariId = :qariId AND surahNumber = :surahNumber LIMIT 1")
  suspend fun getDownloadedAudio(qariId: String, surahNumber: Int): DownloadedAudioEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDownloadedAudio(item: DownloadedAudioEntity)

  @Query("DELETE FROM downloaded_audio WHERE qariId = :qariId AND surahNumber = :surahNumber")
  suspend fun deleteDownloadedAudio(qariId: String, surahNumber: Int)

  @Query("SELECT * FROM recently_played ORDER BY playedAt DESC LIMIT 10")
  fun observeRecentlyPlayed(): Flow<List<RecentlyPlayedEntity>>

  @Query("DELETE FROM recently_played WHERE qariId = :qariId AND surahNumber = :surahNumber")
  suspend fun removeDuplicateRecent(qariId: String, surahNumber: Int)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecentlyPlayed(item: RecentlyPlayedEntity)
}

@Database(
  entities =
    [
      CachedAyahEntity::class,
      BookmarkEntity::class,
      ReadingHistoryEntity::class,
      DownloadedAudioEntity::class,
      RecentlyPlayedEntity::class,
    ],
  version = 2,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun quranDao(): QuranDao

  companion object {
    private val INSTANCES = java.util.concurrent.ConcurrentHashMap<String, AppDatabase>()

    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN tafsirBn TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN tafsirEn TEXT NOT NULL DEFAULT ''")
        }
      }

    fun getInstance(context: Context): AppDatabase {
      val appCtx = context.applicationContext ?: context
      val dbKey =
        runCatching { appCtx.getDatabasePath("noor_quran_db").canonicalPath }
          .getOrDefault("noor_quran_db")
      return INSTANCES[dbKey]
        ?: synchronized(this) {
          INSTANCES.getOrPut(dbKey) {
            Room.databaseBuilder(
                appCtx,
                AppDatabase::class.java,
                "noor_quran_db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
          }
        }
    }
  }
}
