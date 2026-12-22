package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    MovieDownloadEntity::class,
    WatchlistEntity::class,
    WatchProgressEntity::class,
    CachedMovieEntity::class
  ],
  version = 1,
  exportSchema = false
)
abstract class CineVaultDatabase : RoomDatabase() {
  abstract fun cineVaultDao(): CineVaultDao

  companion object {
    @Volatile
    private var INSTANCE: CineVaultDatabase? = null

    fun getInstance(context: Context): CineVaultDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          CineVaultDatabase::class.java,
          "cinevault.db"
        ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
      }
    }
  }
}
