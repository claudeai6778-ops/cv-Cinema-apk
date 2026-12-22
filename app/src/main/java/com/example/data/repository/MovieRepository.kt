package com.example.data.repository

import android.content.Context
import com.example.data.download.MovieDownloadManager
import com.example.data.local.CineVaultDatabase
import com.example.data.local.WatchProgressEntity
import com.example.data.local.WatchlistEntity
import com.example.data.local.toEntity
import com.example.data.model.Movie
import com.example.data.model.MovieCategory
import com.example.data.model.MovieDownloadState
import com.example.data.model.WatchProgressState
import com.example.data.remote.ArchiveApi
import com.example.data.remote.ArchiveDoc
import com.example.util.FormatUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class MovieRepository(context: Context) {
  private val database = CineVaultDatabase.getInstance(context)
  private val dao = database.cineVaultDao()

  private val apiClient = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .followRedirects(true)
    .followSslRedirects(true)
    .build()

  private val downloadClient = OkHttpClient.Builder()
    .connectTimeout(25, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .followRedirects(true)
    .followSslRedirects(true)
    .build()

  private val moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val archiveApi: ArchiveApi = Retrofit.Builder()
    .baseUrl("https://archive.org/")
    .client(apiClient)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(ArchiveApi::class.java)

  private val downloadManager = MovieDownloadManager(
    context = context,
    dao = dao,
    okHttpClient = downloadClient,
    resolveUrl = ::resolvePlayableUrl
  )

  private val resolvedUrlCache = mutableMapOf<String, String>()

  val curatedMovies: List<Movie> = buildCuratedCatalog()

  val downloadsFlow: Flow<Map<String, MovieDownloadState>> =
    dao.observeDownloads().map { list ->
      list.associate { it.movieId to it.toDomain() }
    }

  val watchlistIdsFlow: Flow<Set<String>> =
    dao.observeWatchlist().map { list ->
      list.map { it.movieId }.toSet()
    }

  val watchProgressFlow: Flow<Map<String, WatchProgressState>> =
    dao.observeWatchProgress().map { list ->
      list.associate { it.movieId to it.toDomain() }
    }

  val cachedMoviesFlow: Flow<List<Movie>> =
    dao.observeCachedMovies().map { entities ->
      entities.map { it.toDomain() }
    }

  suspend fun seedCuratedCache() = withContext(Dispatchers.IO) {
    dao.upsertCachedMovies(curatedMovies.map { it.toEntity() })
  }

  suspend fun refreshArchiveDiscovery(): Result<List<Movie>> = withContext(Dispatchers.IO) {
    runCatching {
      val query = "collection:(feature_films) AND mediatype:(movies) AND format:(MPEG4 OR h.264)"
      val response = archiveApi.searchFeatureFilms(query = query, rows = 20)
      val docs = response.response?.docs.orEmpty()
      val mapped = docs.mapNotNull { it.toMovie() }
      if (mapped.isNotEmpty()) {
        dao.upsertCachedMovies(mapped.map { it.toEntity() })
      }
      mapped
    }
  }

  suspend fun searchArchiveMovies(rawQuery: String): Result<List<Movie>> = withContext(Dispatchers.IO) {
    runCatching {
      val sanitized = rawQuery.trim().replace(Regex("[^a-zA-Z0-9 ]"), " ").trim()
      if (sanitized.isBlank()) return@runCatching emptyList()
      val query = "collection:(feature_films) AND mediatype:(movies) AND (title:($sanitized) OR description:($sanitized))"
      val response = archiveApi.searchFeatureFilms(query = query, rows = 24)
      val mapped = response.response?.docs.orEmpty().mapNotNull { it.toMovie() }
      if (mapped.isNotEmpty()) {
        dao.upsertCachedMovies(mapped.map { it.toEntity() })
      }
      mapped
    }
  }

  suspend fun resolvePlayableUrl(movie: Movie): String? = withContext(Dispatchers.IO) {
    movie.streamUrl?.takeIf { it.startsWith("https://") }?.let { return@withContext it }
    resolvedUrlCache[movie.id]?.let { return@withContext it }

    val identifier = movie.archiveIdentifier ?: return@withContext movie.streamUrl
    runCatching {
      val metadata = archiveApi.getMetadata(identifier)
      val mp4Candidates = metadata.files.filter { file ->
        val name = file.name.orEmpty()
        val format = file.format.orEmpty().lowercase()
        name.endsWith(".mp4", ignoreCase = true) &&
          !name.contains("trailer", ignoreCase = true) &&
          !name.contains("sample", ignoreCase = true) &&
          (format.contains("mpeg4") || format.contains("h.264") || format.isBlank())
      }

      val sorted = mp4Candidates.sortedBy { file ->
        val sizeBytes = file.size?.toLongOrNull() ?: Long.MAX_VALUE
        when {
          sizeBytes in (40L * 1024 * 1024)..(750L * 1024 * 1024) -> sizeBytes / 2
          else -> sizeBytes
        }
      }

      val chosen = sorted.firstOrNull()?.name ?: return@runCatching null
      val encodedName = chosen.split("/").joinToString("/") { segment ->
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
      }
      val url = "https://archive.org/download/$identifier/$encodedName"
      resolvedUrlCache[movie.id] = url
      url
    }.getOrNull() ?: movie.streamUrl
  }

  fun startDownload(movie: Movie) = downloadManager.startDownload(movie)

  fun pauseDownload(movieId: String) = downloadManager.pauseDownload(movieId)

  fun cancelOrDeleteDownload(movieId: String) = downloadManager.cancelOrDeleteDownload(movieId)

  fun clearAllDownloads() = downloadManager.clearAllDownloads()

  suspend fun toggleWatchlist(movie: Movie, isCurrentlySaved: Boolean) = withContext(Dispatchers.IO) {
    dao.upsertCachedMovie(movie.toEntity())
    if (isCurrentlySaved) {
      dao.removeFromWatchlist(movie.id)
    } else {
      dao.addToWatchlist(WatchlistEntity(movieId = movie.id, addedAt = System.currentTimeMillis()))
    }
  }

  suspend fun saveWatchProgress(movieId: String, positionMs: Long, durationMs: Long) =
    withContext(Dispatchers.IO) {
      if (positionMs < 1500L && durationMs <= 0L) return@withContext
      dao.upsertWatchProgress(
        WatchProgressEntity(
          movieId = movieId,
          positionMs = positionMs,
          durationMs = durationMs,
          updatedAt = System.currentTimeMillis()
        )
      )
    }

  private fun ArchiveDoc.toMovie(): Movie? {
    val id = identifier?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val rawTitle = title?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val descText = when (description) {
      is String -> description
      is List<*> -> description.filterIsInstance<String>().joinToString(" ")
      else -> "Full-length public domain feature film preserved on the Internet Archive."
    }
    val creatorText = when (creator) {
      is String -> creator
      is List<*> -> creator.filterIsInstance<String>().joinToString(", ")
      else -> "Classic Archive Studio"
    }.ifBlank { "Classic Archive Studio" }
    val yearText = when (year) {
      is Number -> year.toInt().toString()
      is String -> year.take(4)
      else -> "Classic"
    }.ifBlank { "Classic" }

    val ratingValue = avgRating?.takeIf { it > 0.0 } ?: 4.1
    val cleanSynopsis = FormatUtils.cleanHtml(descText)
      .ifBlank { "Full-length public domain film available to stream and download for offline viewing." }
      .take(420)

    return Movie(
      id = "archive_$id",
      title = rawTitle,
      year = yearText,
      durationLabel = runtime?.takeIf { it.isNotBlank() } ?: "Full Film",
      durationSeconds = 0L,
      rating = String.format(java.util.Locale.US, "%.1f", ratingValue),
      genres = listOf("Classic", "Public Domain"),
      director = creatorText,
      synopsis = cleanSynopsis,
      streamUrl = null,
      archiveIdentifier = id,
      posterResKey = null,
      posterUrl = "https://archive.org/services/img/$id",
      estimatedSizeMb = 380,
      licenseLabel = "Public Domain",
      category = MovieCategory.ARCHIVE,
      isFeatured = false,
      resolutionLabel = "MP4 · Archive"
    )
  }

  private fun buildCuratedCatalog(): List<Movie> = listOf(
    Movie(
      id = "sintel_2010",
      title = "Sintel",
      year = "2010",
      durationLabel = "15m",
      durationSeconds = 888L,
      rating = "4.8",
      genres = listOf("Fantasy", "Adventure", "Animation"),
      director = "Colin Levy · Blender Foundation",
      synopsis = "A lone young warrior journeys across blazing deserts and frozen peaks to rescue a baby dragon she once nursed back to health — only to confront a heartbreaking truth waiting in the dragon's lair.",
      streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
      archiveIdentifier = null,
      posterResKey = "sintel",
      posterUrl = null,
      estimatedSizeMb = 128,
      licenseLabel = "CC-BY Open Cinema",
      category = MovieCategory.OPEN_CINEMA,
      isFeatured = true,
      resolutionLabel = "HD · MP4"
    ),
    Movie(
      id = "tears_of_steel_2012",
      title = "Tears of Steel",
      year = "2012",
      durationLabel = "12m",
      durationSeconds = 734L,
      rating = "4.6",
      genres = listOf("Sci-Fi", "Action", "Drama"),
      director = "Ian Hubert · Blender Foundation",
      synopsis = "In a neon-drenched ruined Amsterdam overrun by rogue machines, a band of resistance fighters stages one final experiment inside a crumbling bridge to rewrite the mistake that doomed humanity.",
      streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
      archiveIdentifier = null,
      posterResKey = "tears",
      posterUrl = null,
      estimatedSizeMb = 175,
      licenseLabel = "CC-BY Open Cinema",
      category = MovieCategory.SCIFI,
      isFeatured = true,
      resolutionLabel = "HD · MP4"
    ),
    Movie(
      id = "night_living_dead_1968",
      title = "Night of the Living Dead",
      year = "1968",
      durationLabel = "1h 36m",
      durationSeconds = 5760L,
      rating = "4.9",
      genres = listOf("Horror", "Thriller", "Classic"),
      director = "George A. Romero",
      synopsis = "When the dead abruptly rise across rural Pennsylvania, a small group of strangers barricades themselves inside an isolated farmhouse as night falls and panic tears them apart from within.",
      streamUrl = null,
      archiveIdentifier = "night_of_the_living_dead",
      posterResKey = "horror",
      posterUrl = "https://archive.org/services/img/night_of_the_living_dead",
      estimatedSizeMb = 620,
      licenseLabel = "Public Domain",
      category = MovieCategory.HORROR,
      isFeatured = true,
      resolutionLabel = "MP4 · Full Film"
    ),
    Movie(
      id = "the_general_1926",
      title = "The General",
      year = "1926",
      durationLabel = "1h 18m",
      durationSeconds = 4680L,
      rating = "4.8",
      genres = listOf("Adventure", "Comedy", "Classic"),
      director = "Buster Keaton",
      synopsis = "A devoted railroad engineer risks everything behind enemy lines to recapture his stolen steam locomotive and rescue the woman he loves in one of cinema's greatest practical-stunt epics.",
      streamUrl = null,
      archiveIdentifier = "The_General_Buster_Keaton",
      posterResKey = "adventure",
      posterUrl = "https://archive.org/services/img/The_General_Buster_Keaton",
      estimatedSizeMb = 510,
      licenseLabel = "Public Domain",
      category = MovieCategory.CLASSIC,
      isFeatured = true,
      resolutionLabel = "MP4 · Full Film"
    ),
    Movie(
      id = "big_buck_bunny_2008",
      title = "Big Buck Bunny",
      year = "2008",
      durationLabel = "10m",
      durationSeconds = 596L,
      rating = "4.5",
      genres = listOf("Animation", "Comedy", "Family"),
      director = "Sacha Goedegebure · Blender",
      synopsis = "After three mischievous woodland bullies ruin a peaceful spring morning, a gentle giant rabbit trades patience for ingenious slapstick payback across the sunlit forest.",
      streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
      archiveIdentifier = null,
      posterResKey = "sintel",
      posterUrl = null,
      estimatedSizeMb = 158,
      licenseLabel = "CC-BY Open Cinema",
      category = MovieCategory.OPEN_CINEMA,
      resolutionLabel = "HD · MP4"
    ),
    Movie(
      id = "elephants_dream_2006",
      title = "Elephants Dream",
      year = "2006",
      durationLabel = "11m",
      durationSeconds = 653L,
      rating = "4.3",
      genres = listOf("Sci-Fi", "Mystery", "Animation"),
      director = "Bassam Kurdali · Blender",
      synopsis = "Two travelers wander through an endless surreal clockwork machine where every doorway shifts between mechanical wonder and fragile illusion.",
      streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
      archiveIdentifier = null,
      posterResKey = "tears",
      posterUrl = null,
      estimatedSizeMb = 140,
      licenseLabel = "CC-BY Open Cinema",
      category = MovieCategory.SCIFI,
      resolutionLabel = "HD · MP4"
    ),
    Movie(
      id = "his_girl_friday_1940",
      title = "His Girl Friday",
      year = "1940",
      durationLabel = "1h 32m",
      durationSeconds = 5520L,
      rating = "4.7",
      genres = listOf("Comedy", "Romance", "Classic"),
      director = "Howard Hawks",
      synopsis = "A razor-sharp newspaper editor pulls out every outrageous trick in the book to lure his star reporter ex-wife back onto one last breaking murder story before she remarries.",
      streamUrl = null,
      archiveIdentifier = "his_girl_friday",
      posterResKey = "adventure",
      posterUrl = "https://archive.org/services/img/his_girl_friday",
      estimatedSizeMb = 590,
      licenseLabel = "Public Domain",
      category = MovieCategory.COMEDY,
      resolutionLabel = "MP4 · Full Film"
    ),
    Movie(
      id = "house_haunted_hill_1959",
      title = "House on Haunted Hill",
      year = "1959",
      durationLabel = "1h 15m",
      durationSeconds = 4500L,
      rating = "4.4",
      genres = listOf("Horror", "Mystery", "Classic"),
      director = "William Castle",
      synopsis = "An eccentric millionaire invites five strangers to survive a single night locked inside an allegedly haunted mansion for a ten-thousand-dollar prize.",
      streamUrl = null,
      archiveIdentifier = "HouseOnHauntedHill1959",
      posterResKey = "horror",
      posterUrl = "https://archive.org/services/img/HouseOnHauntedHill1959",
      estimatedSizeMb = 440,
      licenseLabel = "Public Domain",
      category = MovieCategory.HORROR,
      resolutionLabel = "MP4 · Full Film"
    ),
    Movie(
      id = "nosferatu_1922",
      title = "Nosferatu",
      year = "1922",
      durationLabel = "1h 34m",
      durationSeconds = 5640L,
      rating = "4.7",
      genres = listOf("Horror", "Drama", "Classic"),
      director = "F. W. Murnau",
      synopsis = "A young estate clerk travels deep into the Carpathian Mountains only to discover his mysterious client is an ancient vampire determined to sail plague and shadow to his hometown.",
      streamUrl = null,
      archiveIdentifier = "nosferatu-1922_202504",
      posterResKey = "horror",
      posterUrl = "https://archive.org/services/img/nosferatu-1922_202504",
      estimatedSizeMb = 530,
      licenseLabel = "Public Domain",
      category = MovieCategory.HORROR,
      resolutionLabel = "MP4 · Full Film"
    ),
    Movie(
      id = "plan_9_outer_space_1957",
      title = "Plan 9 from Outer Space",
      year = "1957",
      durationLabel = "1h 19m",
      durationSeconds = 4740L,
      rating = "3.9",
      genres = listOf("Sci-Fi", "Horror", "Classic"),
      director = "Ed Wood",
      synopsis = "Alien visitors hovering above California enact their desperate ninth plan to stop humanity from unlocking destructive weapons in this legendary cult midnight sci-fi feature.",
      streamUrl = null,
      archiveIdentifier = "plan.-9.-from.-outer.-space.-1957",
      posterResKey = "tears",
      posterUrl = "https://archive.org/services/img/plan.-9.-from.-outer.-space.-1957",
      estimatedSizeMb = 470,
      licenseLabel = "Public Domain",
      category = MovieCategory.SCIFI,
      resolutionLabel = "MP4 · Full Film"
    ),
    Movie(
      id = "last_man_on_earth_1964",
      title = "The Last Man on Earth",
      year = "1964",
      durationLabel = "1h 26m",
      durationSeconds = 5160L,
      rating = "4.5",
      genres = listOf("Sci-Fi", "Horror", "Drama"),
      director = "Ubaldo Ragona · Sidney Salkow",
      synopsis = "After a global plague turns humanity into nocturnal creatures, one lone scientist fights to maintain his sanity and hunt down a cure in an empty world.",
      streamUrl = null,
      archiveIdentifier = "TheLastManOnEarth_1964",
      posterResKey = "horror",
      posterUrl = "https://archive.org/services/img/TheLastManOnEarth_1964",
      estimatedSizeMb = 560,
      licenseLabel = "Public Domain",
      category = MovieCategory.CLASSIC,
      resolutionLabel = "MP4 · Full Film"
    ),
    Movie(
      id = "detour_1945",
      title = "Detour",
      year = "1945",
      durationLabel = "1h 08m",
      durationSeconds = 4080L,
      rating = "4.5",
      genres = listOf("Drama", "Mystery", "Classic"),
      director = "Edgar G. Ulmer",
      synopsis = "A down-on-his-luck pianist hitchhiking cross-country to reunite with his sweetheart takes one fateful ride that spirals into a classic film noir nightmare.",
      streamUrl = null,
      archiveIdentifier = "Detour",
      posterResKey = "adventure",
      posterUrl = "https://archive.org/services/img/Detour",
      estimatedSizeMb = 390,
      licenseLabel = "Public Domain",
      category = MovieCategory.CLASSIC,
      resolutionLabel = "MP4 · Full Film"
    )
  )
}
