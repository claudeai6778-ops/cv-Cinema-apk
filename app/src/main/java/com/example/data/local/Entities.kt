package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.DownloadStatus
import com.example.data.model.Movie
import com.example.data.model.MovieCategory
import com.example.data.model.MovieDownloadState
import com.example.data.model.WatchProgressState

@Entity(tableName = "movie_downloads")
data class MovieDownloadEntity(
  @PrimaryKey val movieId: String,
  val status: String,
  val downloadedBytes: Long,
  val totalBytes: Long,
  val localFilePath: String?,
  val errorMessage: String?,
  val updatedAt: Long
) {
  fun toDomain(): MovieDownloadState = MovieDownloadState(
    movieId = movieId,
    status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED),
    downloadedBytes = downloadedBytes,
    totalBytes = totalBytes,
    localFilePath = localFilePath,
    errorMessage = errorMessage
  )
}

@Entity(tableName = "watchlist")
data class WatchlistEntity(
  @PrimaryKey val movieId: String,
  val addedAt: Long
)

@Entity(tableName = "watch_progress")
data class WatchProgressEntity(
  @PrimaryKey val movieId: String,
  val positionMs: Long,
  val durationMs: Long,
  val updatedAt: Long
) {
  fun toDomain(): WatchProgressState = WatchProgressState(
    movieId = movieId,
    positionMs = positionMs,
    durationMs = durationMs,
    updatedAt = updatedAt
  )
}

@Entity(tableName = "cached_movies")
data class CachedMovieEntity(
  @PrimaryKey val id: String,
  val title: String,
  val year: String,
  val durationLabel: String,
  val durationSeconds: Long,
  val rating: String,
  val genresCsv: String,
  val director: String,
  val synopsis: String,
  val streamUrl: String?,
  val archiveIdentifier: String?,
  val posterResKey: String?,
  val posterUrl: String?,
  val estimatedSizeMb: Int,
  val licenseLabel: String,
  val category: String,
  val isFeatured: Boolean,
  val resolutionLabel: String,
  val cachedAt: Long
) {
  fun toDomain(): Movie = Movie(
    id = id,
    title = title,
    year = year,
    durationLabel = durationLabel,
    durationSeconds = durationSeconds,
    rating = rating,
    genres = genresCsv.split("|").filter { it.isNotBlank() },
    director = director,
    synopsis = synopsis,
    streamUrl = streamUrl,
    archiveIdentifier = archiveIdentifier,
    posterResKey = posterResKey,
    posterUrl = posterUrl,
    estimatedSizeMb = estimatedSizeMb,
    licenseLabel = licenseLabel,
    category = runCatching { MovieCategory.valueOf(category) }.getOrDefault(MovieCategory.ARCHIVE),
    isFeatured = isFeatured,
    resolutionLabel = resolutionLabel
  )
}

fun Movie.toEntity(cachedAt: Long = System.currentTimeMillis()): CachedMovieEntity = CachedMovieEntity(
  id = id,
  title = title,
  year = year,
  durationLabel = durationLabel,
  durationSeconds = durationSeconds,
  rating = rating,
  genresCsv = genres.joinToString("|"),
  director = director,
  synopsis = synopsis,
  streamUrl = streamUrl,
  archiveIdentifier = archiveIdentifier,
  posterResKey = posterResKey,
  posterUrl = posterUrl,
  estimatedSizeMb = estimatedSizeMb,
  licenseLabel = licenseLabel,
  category = category.name,
  isFeatured = isFeatured,
  resolutionLabel = resolutionLabel,
  cachedAt = cachedAt
)
