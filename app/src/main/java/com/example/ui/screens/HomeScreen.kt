package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DownloadStatus
import com.example.data.model.Movie
import com.example.data.model.MovieCategory
import com.example.data.model.MovieDownloadState
import com.example.ui.CineVaultUiState
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.MovieArtwork
import com.example.ui.components.OfflineModeBanner
import com.example.ui.components.PosterMovieCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.Alabaster
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OfflineEmerald
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SurfaceOverlay
import com.example.ui.theme.ZincSecondary

@Composable
fun HomeScreen(
  uiState: CineVaultUiState,
  onMovieClick: (Movie) -> Unit,
  onPlayClick: (Movie) -> Unit,
  onDownloadClick: (Movie) -> Unit,
  onToggleWatchlist: (Movie) -> Unit,
  onOpenDownloadsTab: () -> Unit,
  onRefreshArchive: () -> Unit,
  modifier: Modifier = Modifier
) {
  val featuredList = remember(uiState.curatedMovies) {
    uiState.curatedMovies.filter { it.isFeatured }.ifEmpty { uiState.curatedMovies.take(4) }
  }
  var featuredIndex by remember { mutableIntStateOf(0) }
  val heroMovie = featuredList.getOrNull(featuredIndex % featuredList.size.coerceAtLeast(1))

  val continueWatchingMovies = remember(uiState.watchProgress, uiState.allKnownMovies) {
    val byId = uiState.allKnownMovies.associateBy { it.id }
    uiState.watchProgress.values
      .filter { it.positionMs > 1500L && it.fraction < 0.96f }
      .sortedByDescending { it.updatedAt }
      .mapNotNull { prog -> byId[prog.movieId]?.let { it to prog } }
  }

  val openCinema = remember(uiState.curatedMovies) {
    uiState.curatedMovies.filter {
      it.category == MovieCategory.OPEN_CINEMA || it.streamUrl != null
    }
  }
  val horrorMovies = remember(uiState.curatedMovies) {
    uiState.curatedMovies.filter { it.category == MovieCategory.HORROR }
  }
  val classicMovies = remember(uiState.curatedMovies) {
    uiState.curatedMovies.filter {
      it.category == MovieCategory.CLASSIC || it.category == MovieCategory.COMEDY
    }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .testTag("home_feed_list"),
    contentPadding = PaddingValues(bottom = 28.dp)
  ) {
    if (heroMovie != null) {
      item(key = "hero_banner") {
        HeroBanner(
          movie = heroMovie,
          featuredCount = featuredList.size,
          selectedIndex = featuredIndex % featuredList.size.coerceAtLeast(1),
          onSelectFeatured = { featuredIndex = it },
          downloadState = uiState.downloads[heroMovie.id],
          isSaved = uiState.watchlistIds.contains(heroMovie.id),
          completedOfflineCount = uiState.completedDownloadCount,
          onPlay = { onPlayClick(heroMovie) },
          onDownload = { onDownloadClick(heroMovie) },
          onToggleWatchlist = { onToggleWatchlist(heroMovie) },
          onInfo = { onMovieClick(heroMovie) },
          onOpenDownloads = onOpenDownloadsTab
        )
      }
    }

    if (!uiState.isOnline) {
      item(key = "offline_banner") {
        Spacer(modifier = Modifier.height(12.dp))
        OfflineModeBanner(
          downloadedCount = uiState.completedDownloadCount,
          onOpenDownloads = onOpenDownloadsTab
        )
      }
    }

    if (continueWatchingMovies.isNotEmpty()) {
      item(key = "continue_watching") {
        Spacer(modifier = Modifier.height(22.dp))
        SectionHeader(title = stringResource(R.string.section_continue_watching))
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          items(continueWatchingMovies, key = { "cw_${it.first.id}" }) { (movie, progress) ->
            ContinueWatchingCard(
              movie = movie,
              progressState = progress,
              downloadState = uiState.downloads[movie.id],
              onClick = { onPlayClick(movie) }
            )
          }
        }
      }
    }

    item(key = "section_open_cinema") {
      Spacer(modifier = Modifier.height(24.dp))
      SectionHeader(
        title = stringResource(R.string.section_open_cinema),
        trailingLabel = "Instant Stream"
      )
      Spacer(modifier = Modifier.height(10.dp))
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(openCinema, key = { "oc_${it.id}" }) { movie ->
          PosterMovieCard(
            movie = movie,
            downloadState = uiState.downloads[movie.id],
            onClick = { onMovieClick(movie) }
          )
        }
      }
    }

    item(key = "section_trending") {
      Spacer(modifier = Modifier.height(24.dp))
      SectionHeader(
        title = stringResource(R.string.section_trending),
        trailingLabel = "${uiState.curatedMovies.size} films"
      )
      Spacer(modifier = Modifier.height(10.dp))
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(uiState.curatedMovies, key = { "tr_${it.id}" }) { movie ->
          PosterMovieCard(
            movie = movie,
            downloadState = uiState.downloads[movie.id],
            onClick = { onMovieClick(movie) }
          )
        }
      }
    }

    item(key = "section_horror") {
      Spacer(modifier = Modifier.height(24.dp))
      SectionHeader(title = stringResource(R.string.section_horror))
      Spacer(modifier = Modifier.height(10.dp))
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(horrorMovies, key = { "hr_${it.id}" }) { movie ->
          PosterMovieCard(
            movie = movie,
            downloadState = uiState.downloads[movie.id],
            onClick = { onMovieClick(movie) }
          )
        }
      }
    }

    item(key = "section_classics") {
      Spacer(modifier = Modifier.height(24.dp))
      SectionHeader(title = stringResource(R.string.section_classics))
      Spacer(modifier = Modifier.height(10.dp))
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(classicMovies, key = { "cl_${it.id}" }) { movie ->
          PosterMovieCard(
            movie = movie,
            downloadState = uiState.downloads[movie.id],
            onClick = { onMovieClick(movie) }
          )
        }
      }
    }

    item(key = "section_archive") {
      Spacer(modifier = Modifier.height(24.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stringResource(R.string.section_archive_library).uppercase(),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground
        )
        IconButton(onClick = onRefreshArchive) {
          if (uiState.isLoadingArchive) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = CinemaCrimson
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh archive library",
              tint = ZincSecondary
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      if (uiState.archiveMovies.isEmpty()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, OutlineHairline),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
        ) {
          Text(
            text = uiState.archiveError ?: "Loading free public domain movies from Internet Archive…",
            style = MaterialTheme.typography.bodyMedium,
            color = ZincSecondary,
            modifier = Modifier.padding(16.dp)
          )
        }
      } else {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          items(uiState.archiveMovies, key = { "ar_${it.id}" }) { movie ->
            PosterMovieCard(
              movie = movie,
              downloadState = uiState.downloads[movie.id],
              onClick = { onMovieClick(movie) }
            )
          }
        }
      }
    }

    item(key = "license_footer") {
      Spacer(modifier = Modifier.height(28.dp))
      Text(
        text = stringResource(R.string.license_footer),
        style = MaterialTheme.typography.bodySmall,
        color = ZincSecondary.copy(alpha = 0.7f),
        textAlign = TextAlign.Center,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp)
      )
    }
  }
}

@Composable
private fun HeroBanner(
  movie: Movie,
  featuredCount: Int,
  selectedIndex: Int,
  onSelectFeatured: (Int) -> Unit,
  downloadState: MovieDownloadState?,
  isSaved: Boolean,
  completedOfflineCount: Int,
  onPlay: () -> Unit,
  onDownload: () -> Unit,
  onToggleWatchlist: () -> Unit,
  onInfo: () -> Unit,
  onOpenDownloads: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(470.dp)
  ) {
    MovieArtwork(
      movie = movie,
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Crop,
      preferBundled = true
    )

    // Top scrim for brand bar
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(110.dp)
        .align(Alignment.TopCenter)
        .background(
          Brush.verticalGradient(
            colors = listOf(ObsidianBg.copy(alpha = 0.90f), Color.Transparent)
          )
        )
    )

    // Bottom deep obsidian fade
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(300.dp)
        .align(Alignment.BottomCenter)
        .background(
          Brush.verticalGradient(
            colors = listOf(
              Color.Transparent,
              ObsidianBg.copy(alpha = 0.68f),
              ObsidianBg.copy(alpha = 0.96f),
              ObsidianBg
            )
          )
        )
    )

    // Branded top bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(horizontal = 16.dp, vertical = 10.dp)
        .align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .background(CinemaCrimson, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "CINEVAULT",
          style = MaterialTheme.typography.headlineMedium,
          color = Alabaster
        )
      }

      Surface(
        color = SurfaceOverlay,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
          1.dp,
          if (completedOfflineCount > 0) OfflineEmerald.copy(alpha = 0.55f) else OutlineHairline
        ),
        modifier = Modifier
          .clip(RoundedCornerShape(20.dp))
          .clickable(onClick = onOpenDownloads)
          .testTag("hero_offline_chip")
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = Icons.Rounded.OfflinePin,
            contentDescription = null,
            tint = if (completedOfflineCount > 0) OfflineEmerald else ZincSecondary,
            modifier = Modifier.size(16.dp)
          )
          Text(
            text = if (completedOfflineCount > 0) "$completedOfflineCount Offline" else "Vault",
            style = MaterialTheme.typography.labelMedium,
            color = Alabaster
          )
        }
      }
    }

    // Bottom hero details + actions
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
        .padding(horizontal = 18.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // License / Featured badge
      Surface(
        color = CinemaCrimson.copy(alpha = 0.22f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, CinemaCrimson.copy(alpha = 0.55f))
      ) {
        Text(
          text = movie.licenseLabel.uppercase(),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = Alabaster,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = movie.title.uppercase(),
        style = MaterialTheme.typography.displayLarge,
        color = Alabaster,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = Icons.Rounded.Star,
          contentDescription = null,
          tint = AmberGold,
          modifier = Modifier.size(14.dp)
        )
        Text(
          text = "${movie.rating}  •  ${movie.year}  •  ${movie.durationLabel}  •  ${movie.genres.take(2).joinToString(" / ")}",
          style = MaterialTheme.typography.bodySmall,
          color = ZincSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Primary actions row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        val isOfflineReady = downloadState?.isOfflineReady == true
        Button(
          onClick = onPlay,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isOfflineReady) OfflineEmerald else CinemaCrimson,
            contentColor = if (isOfflineReady) ObsidianBg else Alabaster
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1.25f)
            .height(48.dp)
            .testTag("hero_play_button")
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(22.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isOfflineReady) stringResource(R.string.action_play_offline) else stringResource(R.string.action_play),
            style = MaterialTheme.typography.labelLarge
          )
        }

        val isDownloading = downloadState?.status == DownloadStatus.DOWNLOADING ||
          downloadState?.status == DownloadStatus.QUEUED
        OutlinedButton(
          onClick = if (isOfflineReady) onOpenDownloads else onDownload,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(
            1.dp,
            when {
              isOfflineReady -> OfflineEmerald.copy(alpha = 0.7f)
              isDownloading -> CinemaCrimson.copy(alpha = 0.7f)
              else -> OutlineHairline
            }
          ),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SurfaceOverlay,
            contentColor = Alabaster
          ),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("hero_download_button")
        ) {
          when {
            isDownloading -> {
              CircularProgressIndicator(
                progress = { downloadState?.progress ?: 0.1f },
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = CinemaCrimson
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${((downloadState?.progress ?: 0f) * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge
              )
            }
            isOfflineReady -> {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = OfflineEmerald,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Saved",
                style = MaterialTheme.typography.labelLarge,
                color = OfflineEmerald
              )
            }
            else -> {
              Icon(
                imageVector = Icons.Rounded.DownloadForOffline,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.action_download),
                style = MaterialTheme.typography.labelLarge
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Secondary quick actions + carousel indicator dots
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onToggleWatchlist,
          modifier = Modifier.testTag("hero_watchlist_button")
        ) {
          Icon(
            imageVector = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Add,
            contentDescription = stringResource(R.string.action_my_list),
            tint = if (isSaved) OfflineEmerald else Alabaster
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          repeat(featuredCount) { idx ->
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .clickable { onSelectFeatured(idx) }
                .padding(4.dp)
            ) {
              Box(
                modifier = Modifier
                  .width(if (idx == selectedIndex) 20.dp else 7.dp)
                  .height(7.dp)
                  .background(
                    if (idx == selectedIndex) CinemaCrimson else Alabaster.copy(alpha = 0.35f),
                    CircleShape
                  )
              )
            }
          }
        }

        IconButton(
          onClick = onInfo,
          modifier = Modifier.testTag("hero_info_button")
        ) {
          Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = stringResource(R.string.action_more_info),
            tint = Alabaster
          )
        }
      }
    }
  }
}
