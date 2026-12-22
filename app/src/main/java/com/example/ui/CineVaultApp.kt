package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MovieDetailScreen
import com.example.ui.screens.MyListScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.Alabaster
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.OfflineEmerald
import com.example.ui.theme.ZincMuted

private data class NavDestinationItem(
  val tab: CineVaultTab,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector
)

private val NavItems = listOf(
  NavDestinationItem(CineVaultTab.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
  NavDestinationItem(CineVaultTab.SEARCH, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search),
  NavDestinationItem(CineVaultTab.MY_LIST, R.string.nav_my_list, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
  NavDestinationItem(CineVaultTab.DOWNLOADS, R.string.nav_downloads, Icons.Rounded.DownloadForOffline, Icons.Outlined.DownloadForOffline)
)

@Composable
fun CineVaultApp(viewModel: CineVaultViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(viewModel) {
    viewModel.messages.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  // Fullscreen video player overlays everything
  val activePlayback = uiState.activePlayback
  if (activePlayback != null) {
    VideoPlayerScreen(
      session = activePlayback,
      onSaveProgress = { id, pos, dur -> viewModel.saveProgress(id, pos, dur) },
      onClose = { lastPos, dur -> viewModel.closePlayer(lastPos, dur) }
    )
    return
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 700.dp
    val detailMovie = uiState.activeDetailMovie

    Scaffold(
      containerColor = ObsidianBg,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
        )
      },
      bottomBar = {
        if (!useNavigationRail && detailMovie == null) {
          NavigationBar(
            containerColor = ObsidianDeep,
            contentColor = Alabaster,
            tonalElevation = 0.dp
          ) {
            NavItems.forEach { item ->
              val selected = uiState.currentTab == item.tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  NavTabIcon(
                    item = item,
                    selected = selected,
                    activeDownloads = uiState.activeDownloadCount,
                    completedDownloads = uiState.completedDownloadCount
                  )
                },
                label = {
                  Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.labelSmall
                  )
                },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = Alabaster,
                  selectedTextColor = Alabaster,
                  unselectedIconColor = ZincMuted,
                  unselectedTextColor = ZincMuted,
                  indicatorColor = CrimsonDark
                ),
                modifier = Modifier.testTag("nav_tab_${item.tab.name.lowercase()}")
              )
            }
          }
        }
      }
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(bottom = innerPadding.calculateBottomPadding())
      ) {
        if (useNavigationRail && detailMovie == null) {
          NavigationRail(
            containerColor = ObsidianDeep,
            contentColor = Alabaster
          ) {
            NavItems.forEach { item ->
              val selected = uiState.currentTab == item.tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  NavTabIcon(
                    item = item,
                    selected = selected,
                    activeDownloads = uiState.activeDownloadCount,
                    completedDownloads = uiState.completedDownloadCount
                  )
                },
                label = { Text(stringResource(item.labelRes)) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = Alabaster,
                  selectedTextColor = Alabaster,
                  unselectedIconColor = ZincMuted,
                  unselectedTextColor = ZincMuted,
                  indicatorColor = CrimsonDark
                )
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          if (detailMovie != null) {
            MovieDetailScreen(
              movie = detailMovie,
              downloadState = uiState.downloads[detailMovie.id],
              allDownloads = uiState.downloads,
              watchProgress = uiState.watchProgress[detailMovie.id],
              isSaved = uiState.watchlistIds.contains(detailMovie.id),
              isResolvingPlayback = uiState.isResolvingPlayback,
              relatedMovies = uiState.allKnownMovies,
              onBack = viewModel::closeMovieDetail,
              onPlay = viewModel::playMovie,
              onDownload = viewModel::startDownload,
              onPauseDownload = viewModel::pauseDownload,
              onDeleteDownload = viewModel::deleteOrCancelDownload,
              onToggleWatchlist = viewModel::toggleWatchlist,
              onOpenMovie = viewModel::openMovieDetail
            )
          } else {
            when (uiState.currentTab) {
              CineVaultTab.HOME -> HomeScreen(
                uiState = uiState,
                onMovieClick = viewModel::openMovieDetail,
                onPlayClick = viewModel::playMovie,
                onDownloadClick = viewModel::startDownload,
                onToggleWatchlist = viewModel::toggleWatchlist,
                onOpenDownloadsTab = { viewModel.selectTab(CineVaultTab.DOWNLOADS) },
                onRefreshArchive = viewModel::refreshArchiveCatalog
              )

              CineVaultTab.SEARCH -> SearchScreen(
                uiState = uiState,
                onQueryChange = viewModel::updateSearchQuery,
                onGenreSelect = viewModel::selectGenre,
                onMovieClick = viewModel::openMovieDetail
              )

              CineVaultTab.MY_LIST -> MyListScreen(
                uiState = uiState,
                onMovieClick = viewModel::openMovieDetail
              )

              CineVaultTab.DOWNLOADS -> DownloadsScreen(
                uiState = uiState,
                onPlayOffline = viewModel::playMovie,
                onMovieClick = viewModel::openMovieDetail,
                onResumeDownload = viewModel::startDownload,
                onPauseDownload = viewModel::pauseDownload,
                onDeleteDownload = viewModel::deleteOrCancelDownload,
                onClearAll = viewModel::clearAllDownloads
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NavTabIcon(
  item: NavDestinationItem,
  selected: Boolean,
  activeDownloads: Int,
  completedDownloads: Int
) {
  val icon = if (selected) item.selectedIcon else item.unselectedIcon
  if (item.tab == CineVaultTab.DOWNLOADS && (activeDownloads > 0 || completedDownloads > 0)) {
    BadgedBox(
      badge = {
        Badge(
          containerColor = if (activeDownloads > 0) CinemaCrimson else OfflineEmerald,
          contentColor = Alabaster
        ) {
          Text(
            text = if (activeDownloads > 0) activeDownloads.toString() else completedDownloads.toString(),
            style = MaterialTheme.typography.labelSmall
          )
        }
      }
    ) {
      Icon(imageVector = icon, contentDescription = null)
    }
  } else {
    Icon(imageVector = icon, contentDescription = null)
  }
}
