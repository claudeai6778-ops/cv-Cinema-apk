package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ArchiveApi {
  @GET("advancedsearch.php")
  suspend fun searchFeatureFilms(
    @Query("q") query: String,
    @Query("fl[]") fields: List<String> = listOf(
      "identifier",
      "title",
      "description",
      "year",
      "creator",
      "downloads",
      "avg_rating",
      "runtime"
    ),
    @Query("sort[]") sort: List<String> = listOf("downloads desc"),
    @Query("rows") rows: Int = 24,
    @Query("output") output: String = "json"
  ): ArchiveSearchResponse

  @GET("metadata/{identifier}")
  suspend fun getMetadata(
    @Path("identifier") identifier: String
  ): ArchiveMetadataResponse
}
