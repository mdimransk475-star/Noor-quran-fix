package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class AlQuranSurahEditionsResponse(
  val code: Int,
  val status: String,
  val data: List<AlQuranEditionData>,
)

@JsonClass(generateAdapter = true)
data class AlQuranEditionData(
  val number: Int,
  val name: String,
  val englishName: String,
  val englishNameTranslation: String,
  val revelationType: String,
  val numberOfAyahs: Int,
  val ayahs: List<AlQuranAyahDto>,
  val edition: AlQuranEditionInfo,
)

@JsonClass(generateAdapter = true)
data class AlQuranEditionInfo(
  val identifier: String,
  val language: String,
  val name: String,
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahDto(
  val number: Int,
  val text: String,
  val numberInSurah: Int,
  val juz: Int,
  val page: Int,
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchResponse(
  val code: Int,
  val status: String,
  val data: AlQuranSearchData?,
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchData(
  val count: Int,
  val matches: List<AlQuranSearchMatch>,
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchMatch(
  val number: Int,
  val text: String,
  val numberInSurah: Int,
  val surah: AlQuranSearchSurahRef,
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchSurahRef(
  val number: Int,
  val name: String,
  val englishName: String,
)

interface AlQuranApi {
  @GET("surah/{surahNumber}/editions/quran-uthmani,bn.bengali,en.sahih")
  suspend fun getSurahWithTranslations(
    @Path("surahNumber") surahNumber: Int
  ): AlQuranSurahEditionsResponse

  @GET("surah/{surahNumber}/editions/en.asad,ar.muyassar")
  suspend fun getSurahTafsirEditions(
    @Path("surahNumber") surahNumber: Int
  ): AlQuranSurahEditionsResponse

  @GET("search/{query}/all/{edition}")
  suspend fun searchVerses(
    @Path("query") query: String,
    @Path("edition") edition: String,
  ): AlQuranSearchResponse
}
