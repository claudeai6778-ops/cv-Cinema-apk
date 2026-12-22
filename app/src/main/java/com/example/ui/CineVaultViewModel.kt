package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.DownloadStatus
import com.example.data.model.Movie
import com.example.data.model.MovieDownloadState
import com.example.data.model.WatchProgressState
import com.example.data.repository.MovieRepository
import com.example.util.NetworkMonitor
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CineVaultTab(val label: String) {
  HOME("Home"),
  SEARCH("Search"),
  MY_LIST("My List"),
  DOWNLOADS("Downloads")
}

@Immutable
data class PlaybackSession(
  val movie: Movie,
  val mediaUri: String,
  val isOfflinePlayback: Boolean,
  val startPositionMs: Long
)

@Immutable
data class CineVaultUiState(
  val curatedMovies: List<Movie> = emptyList(),
  val archiveMovies: List<Movie> = emptyList(),
  val searchResults: List<Movie> = emptyList(),
  val searchQuery: String = "",
  val selectedGenre: String = "All",
  val isSearching: Boolean = false,
  val isLoadingArchive: Boolean = false,
  val archiveError: String? = null,
  val downloads: Map<String, MovieDownloadState> = emptyMap(),
  val watchlistIds: Set<String> = emptySet(),
  val watchProgress: Map<String, WatchProgressState> = emptyMap(),
  val isOnline: Boolean = true,
  val isResolvingPlayback: Boolean = false,
  val activeDetailMovie: Movie? = null,
  val activePlayback: PlaybackSession? = null,
  val currentTab: CineVaultTab = CineVaultTab.HOME
) {
  val allKnownMovies: List<Movie>
    get() = (curatedMovies + archiveMovies + searchResults).distinctBy { it.id }

  val totalStorageBytes: Long
    get() = downloads.values
      .filter { it.status == DownloadStatus.COMPLETED }
      .sumOf { it.totalBytes.coerceAtLeast(it.downloadedBytes) }

  val completedDownloadCount: Int
    get() = downloads.values.count { it.status == DownloadStatus.COMPLETED }

  val activeDownloadCount: Int
    get() = downloads.values.count {
      it.status == DownloadStatus.DOWNLOADING ||
        it.status == DownloadStatus.QUEUED ||
        it.status == DownloadStatus.PAUSED
    }
}

class CineVaultViewModel(
  application: Application,
  private val repository: MovieRepository,
  private val networkMonitor: NetworkMonitor
) : AndroidViewModel(application) {

  private val _currentTab = MutableStateFlow(CineVaultTab.HOME)
  private val _searchQuery = MutableStateFlow("")
  private val _selectedGenre = MutableStateFlow("All")
  private val _isSearching = MutableStateFlow(false)
  private val _searchResults = MutableStateFlow<List<Movie>>(emptyList())
  private val _isLoadingArchive = MutableStateFlow(false)
  private val _archiveError = MutableStateFlow<String?>(null)
  private val _archiveMovies = MutableStateFlow<List<Movie>>(emptyList())
  private val _activeDetailMovie = MutableStateFlow<Movie?>(null)
  private val _activePlayback = MutableStateFlow<PlaybackSession?>(null)
  private val _isResolvingPlayback = MutableStateFlow(false)

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  private var searchJob: Job? = null

  private data class SearchAndFeedState(
    val archiveMovies: List<Movie>,
    val searchResults: List<Movie>,
    val searchQuery: String,
    val selectedGenre: String,
    val isSearching: Boolean,
    val isLoadingArchive: Boolean,
    val archiveError: String?
  )

  private val feedState = combine(
    _archiveMovies,
    _searchResults,
    _searchQuery,
    _selectedGenre,
    _isSearching,
    _isLoadingArchive,
    _archiveError
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    SearchAndFeedState(
      archiveMovies = values[0] as List<Movie>,
      searchResults = values[1] as List<Movie>,
      searchQuery = values[2] as String,
      selectedGenre = values[3] as String,
      isSearching = values[4] as Boolean,
      isLoadingArchive = values[5] as Boolean,
      archiveError = values[6] as String?
    )
  }

  private data class OverlayState(
    val tab: CineVaultTab,
    val detailMovie: Movie?,
    val playback: PlaybackSession?,
    val isResolving: Boolean,
    val isOnline: Boolean
  )

  private val overlayState = combine(
    _currentTab,
    _activeDetailMovie,
    _activePlayback,
    _isResolvingPlayback,
    networkMonitor.isOnline
  ) { tab, detail, playback, resolving, online ->
    OverlayState(tab, detail, playback, resolving, online)
  }

  val uiState: StateFlow<CineVaultUiState> = combine(
    feedState,
    repository.downloadsFlow,
    repository.watchlistIdsFlow,
    repository.watchProgressFlow,
    repository.cachedMoviesFlow,
    overlayState
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    val feed = values[0] as SearchAndFeedState
    @Suppress("UNCHECKED_CAST")
    val downloads = values[1] as Map<String, MovieDownloadState>
    @Suppress("UNCHECKED_CAST")
    val watchlist = values[2] as Set<String>
    @Suppress("UNCHECKED_CAST")
    val progress = values[3] as Map<String, WatchProgressState>
    @Suppress("UNCHECKED_CAST")
    val cached = values[4] as List<Movie>
    val overlay = values[5] as OverlayState

    val curatedIds = repository.curatedMovies.map { it.id }.toSet()
    val mergedArchive = (feed.archiveMovies + cached.filter { it.id !in curatedIds })
      .distinctBy { it.id }

    CineVaultUiState(
      curatedMovies = repository.curatedMovies,
      archiveMovies = mergedArchive,
      searchResults = feed.searchResults,
      searchQuery = feed.searchQuery,
      selectedGenre = feed.selectedGenre,
      isSearching = feed.isSearching,
      isLoadingArchive = feed.isLoadingArchive,
      archiveError = feed.archiveError,
      downloads = downloads,
      watchlistIds = watchlist,
      watchProgress = progress,
      isOnline = overlay.isOnline,
      isResolvingPlayback = overlay.isResolving,
      activeDetailMovie = overlay.detailMovie,
      activePlayback = overlay.playback,
      currentTab = overlay.tab
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = CineVaultUiState(curatedMovies = repository.curatedMovies)
  )

  init {
    viewModelScope.launch {
      repository.seedCuratedCache()
      refreshArchiveCatalog()
    }
  }

  fun selectTab(tab: CineVaultTab) {
    _currentTab.value = tab
    _activeDetailMovie.value = null
  }

  fun openMovieDetail(movie: Movie) {
    _activeDetailMovie.value = movie
  }

  fun closeMovieDetail() {
    _activeDetailMovie.value = null
  }

  fun refreshArchiveCatalog() {
    if (_isLoadingArchive.value) return
    viewModelScope.launch {
      _isLoadingArchive.value = true
      _archiveError.value = null
      repository.refreshArchiveDiscovery()
        .onSuccess { movies ->
          _archiveMovies.value = movies
        }
        .onFailure {
          _archiveError.value = "Showing offline catalog right now."
        }
      _isLoadingArchive.value = false
    }
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
    searchJob?.cancel()
    if (query.trim().length < 2) {
      _searchResults.value = emptyList()
      _isSearching.value = false
      return
    }
    searchJob = viewModelScope.launch {
      delay(350L)
      _isSearching.value = true
      repository.searchArchiveMovies(query)
        .onSuccess { results ->
          _searchResults.value = results
        }
        .onFailure {
          _searchResults.value = emptyList()
        }
      _isSearching.value = false
    }
  }

  fun selectGenre(genre: String) {
    _selectedGenre.value = genre
  }

  fun toggleWatchlist(movie: Movie) {
    val isSaved = uiState.value.watchlistIds.contains(movie.id)
    viewModelScope.launch {
      repository.toggleWatchlist(movie, isSaved)
      _messages.emit(
        if (isSaved) "Removed ${movie.title} from My List"
        else "Saved ${movie.title} to My List"
      )
    }
  }

  fun startDownload(movie: Movie) {
    if (!uiState.value.isOnline) {
      _messages.tryEmit("You are offline. Connect to download ${movie.title}.")
      return
    }
    repository.startDownload(movie)
    _messages.tryEmit("Downloading ${movie.title} for offline viewing")
  }

  fun pauseDownload(movieId: String) {
    repository.pauseDownload(movieId)
  }

  fun deleteOrCancelDownload(movie: Movie) {
    repository.cancelOrDeleteDownload(movie.id)
    _messages.tryEmit("Removed offline copy of ${movie.title}")
  }

  fun clearAllDownloads() {
    repository.clearAllDownloads()
    _messages.tryEmit("Cleared Offline Vault storage")
  }

  fun playMovie(movie: Movie) {
    if (_isResolvingPlayback.value) return
    val downloadState = uiState.value.downloads[movie.id]
    val resumeMs = uiState.value.watchProgress[movie.id]?.let { prog ->
      if (prog.fraction in 0.02f..0.95f) prog.positionMs else 0L
    } ?: 0L

    // Play directly from local offline file whenever downloaded!
    if (downloadState?.status == DownloadStatus.COMPLETED && !downloadState.localFilePath.isNullOrBlank()) {
      val localFile = File(downloadState.localFilePath)
      if (localFile.exists() && localFile.length() > 1024L) {
        _activePlayback.value = PlaybackSession(
          movie = movie,
          mediaUri = localFile.toURI().toString(),
          isOfflinePlayback = true,
          startPositionMs = resumeMs
        )
        return
      }
    }

    if (!uiState.value.isOnline) {
      _messages.tryEmit("Offline: download ${movie.title} first to watch without internet.")
      return
    }

    viewModelScope.launch {
      _isResolvingPlayback.value = true
      val url = repository.resolvePlayableUrl(movie)
      _isResolvingPlayback.value = false
      if (url.isNullOrBlank()) {
        _messages.emit("Could not find a playable MP4 stream for ${movie.title}.")
      } else {
        _activePlayback.value = PlaybackSession(
          movie = movie,
          mediaUri = url,
          isOfflinePlayback = false,
          startPositionMs = resumeMs
        )
      }
    }
  }

  fun closePlayer(lastPositionMs: Long, durationMs: Long) {
    val current = _activePlayback.value
    if (current != null && lastPositionMs > 0L) {
      viewModelScope.launch {
        repository.saveWatchProgress(current.movie.id, lastPositionMs, durationMs)
      }
    }
    _activePlayback.value = null
  }

  fun saveProgress(movieId: String, positionMs: Long, durationMs: Long) {
    viewModelScope.launch {
      repository.saveWatchProgress(movieId, positionMs, durationMs)
    }
  }

  override fun onCleared() {
    super.onCleared()
    networkMonitor.unregister()
  }

  class Factory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
      val repo = MovieRepository(application)
      val monitor = NetworkMonitor(application)
      @Suppress("UNCHECKED_CAST")
      return CineVaultViewModel(application, repo, monitor) as T
    }
  }
}
