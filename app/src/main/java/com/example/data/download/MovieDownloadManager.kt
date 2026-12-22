package com.example.data.download

import android.content.Context
import com.example.data.local.CineVaultDao
import com.example.data.local.MovieDownloadEntity
import com.example.data.local.toEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.Movie
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

class MovieDownloadManager(
  context: Context,
  private val dao: CineVaultDao,
  private val okHttpClient: OkHttpClient,
  private val resolveUrl: suspend (Movie) -> String?
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val moviesDir: File = File(context.applicationContext.filesDir, "offline_movies").apply {
    if (!exists()) mkdirs()
  }
  private val activeJobs = ConcurrentHashMap<String, Job>()
  private val pauseRequested = ConcurrentHashMap.newKeySet<String>()

  init {
    scope.launch {
      reconcileStoredDownloads()
    }
  }

  private suspend fun reconcileStoredDownloads() {
    val existing = dao.getAllDownloadsOnce()
    for (entry in existing) {
      when (entry.status) {
        DownloadStatus.DOWNLOADING.name, DownloadStatus.QUEUED.name -> {
          dao.upsertDownload(
            entry.copy(
              status = DownloadStatus.PAUSED.name,
              errorMessage = null,
              updatedAt = System.currentTimeMillis()
            )
          )
        }
        DownloadStatus.COMPLETED.name -> {
          val path = entry.localFilePath
          if (path.isNullOrBlank() || !File(path).exists()) {
            dao.deleteDownload(entry.movieId)
          }
        }
      }
    }
  }

  fun startDownload(movie: Movie) {
    if (activeJobs.containsKey(movie.id)) return
    pauseRequested.remove(movie.id)

    val job = scope.launch {
      try {
        dao.upsertCachedMovie(movie.toEntity())
        val existing = dao.getDownloadById(movie.id)
        val safeName = sanitizeFileName(movie.id)
        val partFile = File(moviesDir, "$safeName.mp4.part")
        val finalFile = File(moviesDir, "$safeName.mp4")

        if (finalFile.exists() && finalFile.length() > 1024L && existing?.status == DownloadStatus.COMPLETED.name) {
          return@launch
        }

        val initialBytes = if (partFile.exists()) partFile.length() else 0L
        dao.upsertDownload(
          MovieDownloadEntity(
            movieId = movie.id,
            status = DownloadStatus.QUEUED.name,
            downloadedBytes = initialBytes,
            totalBytes = existing?.totalBytes ?: (movie.estimatedSizeMb * 1024L * 1024L),
            localFilePath = null,
            errorMessage = null,
            updatedAt = System.currentTimeMillis()
          )
        )

        val resolvedUrl = resolveUrl(movie)
          ?: throw IOException("No downloadable MP4 stream was found for this title.")

        val requestBuilder = Request.Builder()
          .url(resolvedUrl)
          .header("User-Agent", "CineVault-Android/1.0")

        var resumeFrom = if (partFile.exists()) partFile.length() else 0L
        if (resumeFrom > 0L) {
          requestBuilder.header("Range", "bytes=$resumeFrom-")
        }

        okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
          if (!response.isSuccessful && response.code != 206) {
            throw IOException("Download failed (HTTP ${response.code})")
          }

          val body = response.body ?: throw IOException("Empty response from video server.")
          val isPartial = response.code == 206
          if (!isPartial && resumeFrom > 0L) {
            resumeFrom = 0L
            partFile.delete()
          }

          val contentLength = body.contentLength()
          val totalBytes = when {
            isPartial && contentLength > 0L -> resumeFrom + contentLength
            contentLength > 0L -> contentLength
            else -> movie.estimatedSizeMb * 1024L * 1024L
          }

          var downloadedBytes = resumeFrom
          var lastEmitTime = 0L

          dao.upsertDownload(
            MovieDownloadEntity(
              movieId = movie.id,
              status = DownloadStatus.DOWNLOADING.name,
              downloadedBytes = downloadedBytes,
              totalBytes = totalBytes,
              localFilePath = null,
              errorMessage = null,
              updatedAt = System.currentTimeMillis()
            )
          )

          body.byteStream().use { input ->
            FileOutputStream(partFile, isPartial).use { output ->
              val buffer = ByteArray(64 * 1024)
              while (true) {
                if (pauseRequested.contains(movie.id)) {
                  output.flush()
                  dao.upsertDownload(
                    MovieDownloadEntity(
                      movieId = movie.id,
                      status = DownloadStatus.PAUSED.name,
                      downloadedBytes = downloadedBytes,
                      totalBytes = totalBytes,
                      localFilePath = null,
                      errorMessage = null,
                      updatedAt = System.currentTimeMillis()
                    )
                  )
                  return@launch
                }

                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloadedBytes += read

                val now = System.currentTimeMillis()
                if (now - lastEmitTime >= 250L) {
                  lastEmitTime = now
                  dao.upsertDownload(
                    MovieDownloadEntity(
                      movieId = movie.id,
                      status = DownloadStatus.DOWNLOADING.name,
                      downloadedBytes = downloadedBytes,
                      totalBytes = totalBytes.coerceAtLeast(downloadedBytes),
                      localFilePath = null,
                      errorMessage = null,
                      updatedAt = now
                    )
                  )
                }
              }
              output.flush()
            }
          }

          if (finalFile.exists()) finalFile.delete()
          val renamed = partFile.renameTo(finalFile)
          if (!renamed) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
          }

          val finalSize = finalFile.length()
          dao.upsertDownload(
            MovieDownloadEntity(
              movieId = movie.id,
              status = DownloadStatus.COMPLETED.name,
              downloadedBytes = finalSize,
              totalBytes = finalSize,
              localFilePath = finalFile.absolutePath,
              errorMessage = null,
              updatedAt = System.currentTimeMillis()
            )
          )
        }
      } catch (cancel: CancellationException) {
        if (!pauseRequested.contains(movie.id)) {
          val safeName = sanitizeFileName(movie.id)
          File(moviesDir, "$safeName.mp4.part").delete()
          dao.deleteDownload(movie.id)
        }
        throw cancel
      } catch (ex: Exception) {
        if (pauseRequested.contains(movie.id)) return@launch
        val safeName = sanitizeFileName(movie.id)
        val partial = File(moviesDir, "$safeName.mp4.part")
        val existingBytes = if (partial.exists()) partial.length() else 0L
        dao.upsertDownload(
          MovieDownloadEntity(
            movieId = movie.id,
            status = DownloadStatus.FAILED.name,
            downloadedBytes = existingBytes,
            totalBytes = movie.estimatedSizeMb * 1024L * 1024L,
            localFilePath = null,
            errorMessage = ex.message ?: "Unable to download movie.",
            updatedAt = System.currentTimeMillis()
          )
        )
      } finally {
        activeJobs.remove(movie.id)
        pauseRequested.remove(movie.id)
      }
    }

    activeJobs[movie.id] = job
  }

  fun pauseDownload(movieId: String) {
    pauseRequested.add(movieId)
    scope.launch {
      val existing = dao.getDownloadById(movieId)
      if (existing != null && (existing.status == DownloadStatus.DOWNLOADING.name || existing.status == DownloadStatus.QUEUED.name)) {
        dao.upsertDownload(
          existing.copy(
            status = DownloadStatus.PAUSED.name,
            updatedAt = System.currentTimeMillis()
          )
        )
      }
    }
  }

  fun cancelOrDeleteDownload(movieId: String) {
    pauseRequested.remove(movieId)
    activeJobs[movieId]?.cancel()
    activeJobs.remove(movieId)
    scope.launch {
      val existing = dao.getDownloadById(movieId)
      existing?.localFilePath?.let { File(it).delete() }
      val safeName = sanitizeFileName(movieId)
      File(moviesDir, "$safeName.mp4").delete()
      File(moviesDir, "$safeName.mp4.part").delete()
      dao.deleteDownload(movieId)
    }
  }

  fun clearAllDownloads() {
    val ids = activeJobs.keys.toList()
    ids.forEach { cancelOrDeleteDownload(it) }
    scope.launch {
      val all = dao.getAllDownloadsOnce()
      all.forEach { entity ->
        entity.localFilePath?.let { File(it).delete() }
        dao.deleteDownload(entity.movieId)
      }
      moviesDir.listFiles()?.forEach { it.delete() }
    }
  }

  private fun sanitizeFileName(raw: String): String {
    return raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
  }
}
