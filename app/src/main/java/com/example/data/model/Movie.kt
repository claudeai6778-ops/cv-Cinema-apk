package com.example.data.model

import androidx.compose.runtime.Immutable

enum class MovieCategory(val label: String) {
  OPEN_CINEMA("Open Cinema"),
  HORROR("Horror"),
  CLASSIC("Classics"),
  SCIFI("Sci-Fi"),
  COMEDY("Comedy"),
  ARCHIVE("Archive")
}

@Immutable
data class Movie(
  val id: String,
  val title: String,
  val year: String,
  val durationLabel: String,
  val durationSeconds: Long,
  val rating: String,
  val genres: List<String>,
  val director: String,
  val synopsis: String,
  val streamUrl: String?,
  val archiveIdentifier: String?,
  val posterResKey: String?,
  val posterUrl: String?,
  val estimatedSizeMb: Int,
  val licenseLabel: String,
  val category: MovieCategory,
  val isFeatured: Boolean = false,
  val resolutionLabel: String = "HD · MP4"
)

enum class DownloadStatus {
  NOT_DOWNLOADED,
  QUEUED,
  DOWNLOADING,
  PAUSED,
  COMPLETED,
  FAILED
}

@Immutable
data class MovieDownloadState(
  val movieId: String,
  val status: DownloadStatus,
  val downloadedBytes: Long,
  val totalBytes: Long,
  val localFilePath: String?,
  val errorMessage: String? = null
) {
  val progress: Float
    get() = when {
      status == DownloadStatus.COMPLETED -> 1f
      totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
      else -> 0f
    }

  val isOfflineReady: Boolean
    get() = status == DownloadStatus.COMPLETED && !localFilePath.isNullOrBlank()
}

@Immutable
data class WatchProgressState(
  val movieId: String,
  val positionMs: Long,
  val durationMs: Long,
  val updatedAt: Long
) {
  val fraction: Float
    get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}
