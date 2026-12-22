package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CineVaultDao {
  @Query("SELECT * FROM movie_downloads ORDER BY updatedAt DESC")
  fun observeDownloads(): Flow<List<MovieDownloadEntity>>

  @Query("SELECT * FROM movie_downloads WHERE movieId = :movieId LIMIT 1")
  suspend fun getDownloadById(movieId: String): MovieDownloadEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDownload(entity: MovieDownloadEntity)

  @Query("DELETE FROM movie_downloads WHERE movieId = :movieId")
  suspend fun deleteDownload(movieId: String)

  @Query("SELECT * FROM movie_downloads")
  suspend fun getAllDownloadsOnce(): List<MovieDownloadEntity>

  @Query("SELECT * FROM watchlist ORDER BY addedAt DESC")
  fun observeWatchlist(): Flow<List<WatchlistEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun addToWatchlist(entity: WatchlistEntity)

  @Query("DELETE FROM watchlist WHERE movieId = :movieId")
  suspend fun removeFromWatchlist(movieId: String)

  @Query("SELECT * FROM watch_progress ORDER BY updatedAt DESC")
  fun observeWatchProgress(): Flow<List<WatchProgressEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWatchProgress(entity: WatchProgressEntity)

  @Query("SELECT * FROM cached_movies ORDER BY cachedAt DESC")
  fun observeCachedMovies(): Flow<List<CachedMovieEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCachedMovies(entities: List<CachedMovieEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCachedMovie(entity: CachedMovieEntity)

  @Query("SELECT * FROM cached_movies WHERE id = :id LIMIT 1")
  suspend fun getCachedMovieById(id: String): CachedMovieEntity?
}
