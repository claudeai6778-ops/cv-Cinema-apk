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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DownloadStatus
import com.example.data.model.Movie
import com.example.data.model.MovieDownloadState
import com.example.ui.CineVaultUiState
import com.example.ui.components.MovieArtwork
import com.example.ui.components.SectionHeader
import com.example.ui.theme.Alabaster
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OfflineEmerald
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHigh
import com.example.ui.theme.ZincMuted
import com.example.ui.theme.ZincSecondary
import com.example.util.FormatUtils

@Composable
fun DownloadsScreen(
  uiState: CineVaultUiState,
  onPlayOffline: (Movie) -> Unit,
  onMovieClick: (Movie) -> Unit,
  onResumeDownload: (Movie) -> Unit,
  onPauseDownload: (String) -> Unit,
  onDeleteDownload: (Movie) -> Unit,
  onClearAll: () -> Unit,
  modifier: Modifier = Modifier
) {
  var movieToDelete by remember { mutableStateOf<Movie?>(null) }
  var showClearAllDialog by remember { mutableStateOf(false) }

  val moviesById = remember(uiState.allKnownMovies) {
    uiState.allKnownMovies.associateBy { it.id }
  }

  val activeItems = remember(uiState.downloads, moviesById) {
    uiState.downloads.values
      .filter {
        it.status == DownloadStatus.DOWNLOADING ||
          it.status == DownloadStatus.QUEUED ||
          it.status == DownloadStatus.PAUSED ||
          it.status == DownloadStatus.FAILED
      }
      .mapNotNull { state -> moviesById[state.movieId]?.let { it to state } }
  }

  val completedItems = remember(uiState.downloads, moviesById) {
    uiState.downloads.values
      .filter { it.status == DownloadStatus.COMPLETED }
      .mapNotNull { state -> moviesById[state.movieId]?.let { it to state } }
  }

  val quickDownloadSuggestions = remember(uiState.curatedMovies, uiState.downloads) {
    uiState.curatedMovies
      .filter { it.streamUrl != null && uiState.downloads[it.id]?.status != DownloadStatus.COMPLETED }
      .take(4)
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.statusBars)
      .testTag("downloads_screen")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = stringResource(R.string.nav_downloads).uppercase(),
        style = MaterialTheme.typography.displaySmall,
        color = Alabaster
      )
      if (completedItems.isNotEmpty() || activeItems.isNotEmpty()) {
        TextButton(onClick = { showClearAllDialog = true }) {
          Text(
            text = "Clear Vault",
            color = CinemaCrimson
          )
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item(key = "storage_card") {
        StorageSummaryCard(
          usedBytes = uiState.totalStorageBytes,
          completedCount = completedItems.size,
          activeCount = activeItems.size,
          modifier = Modifier.padding(horizontal = 16.dp)
        )
      }

      if (activeItems.isNotEmpty()) {
        item(key = "active_header") {
          Spacer(modifier = Modifier.height(8.dp))
          SectionHeader(title = "Active Downloads")
        }
        items(activeItems, key = { "active_${it.first.id}" }) { (movie, state) ->
          ActiveDownloadCard(
            movie = movie,
            state = state,
            onPause = { onPauseDownload(movie.id) },
            onResume = { onResumeDownload(movie) },
            onCancel = { onDeleteDownload(movie) },
            modifier = Modifier.padding(horizontal = 16.dp)
          )
        }
      }

      if (completedItems.isNotEmpty()) {
        item(key = "completed_header") {
          Spacer(modifier = Modifier.height(8.dp))
          SectionHeader(
            title = "Offline Ready",
            trailingLabel = "${completedItems.size} movie${if (completedItems.size == 1) "" else "s"}"
          )
        }
        items(completedItems, key = { "done_${it.first.id}" }) { (movie, state) ->
          CompletedDownloadCard(
            movie = movie,
            state = state,
            onPlayOffline = { onPlayOffline(movie) },
            onOpenDetail = { onMovieClick(movie) },
            onDelete = { movieToDelete = movie },
            modifier = Modifier.padding(horizontal = 16.dp)
          )
        }
      }

      if (activeItems.isEmpty() && completedItems.isEmpty()) {
        item(key = "empty_downloads") {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Icon(
              imageVector = Icons.Rounded.DownloadForOffline,
              contentDescription = null,
              tint = ZincMuted,
              modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = stringResource(R.string.downloads_empty_title),
              style = MaterialTheme.typography.titleLarge,
              color = Alabaster
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = stringResource(R.string.downloads_empty_hint),
              style = MaterialTheme.typography.bodyMedium,
              color = ZincSecondary,
              textAlign = TextAlign.Center
            )
          }
        }
      }

      if (quickDownloadSuggestions.isNotEmpty()) {
        item(key = "suggestions_header") {
          Spacer(modifier = Modifier.height(8.dp))
          SectionHeader(
            title = "Quick Offline Picks",
            trailingLabel = "Direct MP4"
          )
        }
        items(quickDownloadSuggestions, key = { "sug_${it.id}" }) { movie ->
          SuggestionDownloadRow(
            movie = movie,
            onDownload = { onResumeDownload(movie) },
            onOpenDetail = { onMovieClick(movie) },
            modifier = Modifier.padding(horizontal = 16.dp)
          )
        }
      }
    }
  }

  movieToDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { movieToDelete = null },
      containerColor = SurfaceHigh,
      titleContentColor = Alabaster,
      textContentColor = ZincSecondary,
      title = { Text("Delete offline movie?") },
      text = {
        Text("This removes the downloaded MP4 file for ${target.title} from your device.")
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteDownload(target)
            movieToDelete = null
          }
        ) {
          Text(stringResource(R.string.action_delete), color = CinemaCrimson)
        }
      },
      dismissButton = {
        TextButton(onClick = { movieToDelete = null }) {
          Text(stringResource(R.string.action_cancel), color = Alabaster)
        }
      }
    )
  }

  if (showClearAllDialog) {
    AlertDialog(
      onDismissRequest = { showClearAllDialog = false },
      containerColor = SurfaceHigh,
      titleContentColor = Alabaster,
      textContentColor = ZincSecondary,
      title = { Text("Clear Offline Vault?") },
      text = {
        Text("All downloaded movies and active downloads will be removed from device storage.")
      },
      confirmButton = {
        TextButton(
          onClick = {
            onClearAll()
            showClearAllDialog = false
          }
        ) {
          Text("Clear All", color = CinemaCrimson)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearAllDialog = false }) {
          Text(stringResource(R.string.action_cancel), color = Alabaster)
        }
      }
    )
  }
}

@Composable
private fun StorageSummaryCard(
  usedBytes: Long,
  completedCount: Int,
  activeCount: Int,
  modifier: Modifier = Modifier
) {
  Surface(
    color = SurfaceElevated,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, OutlineHairline),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Rounded.OfflinePin,
            contentDescription = null,
            tint = OfflineEmerald,
            modifier = Modifier.size(22.dp)
          )
          Text(
            text = stringResource(R.string.downloads_storage_title),
            style = MaterialTheme.typography.titleMedium,
            color = Alabaster
          )
        }
        Text(
          text = FormatUtils.formatBytes(usedBytes),
          style = MaterialTheme.typography.titleMedium,
          color = OfflineEmerald
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      val visualCapBytes = (4L * 1024L * 1024L * 1024L).toFloat()
      LinearProgressIndicator(
        progress = { (usedBytes.toFloat() / visualCapBytes).coerceIn(if (usedBytes > 0L) 0.03f else 0f, 1f) },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(3.dp)),
        color = OfflineEmerald,
        trackColor = OutlineHairline
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "$completedCount offline ready  •  $activeCount active  •  Saved privately in app storage",
        style = MaterialTheme.typography.bodySmall,
        color = ZincSecondary
      )
    }
  }
}

@Composable
private fun ActiveDownloadCard(
  movie: Movie,
  state: MovieDownloadState,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onCancel: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = SurfaceElevated,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, OutlineHairline),
    modifier = modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      MovieArtwork(
        movie = movie,
        modifier = Modifier
          .width(88.dp)
          .height(58.dp)
          .clip(RoundedCornerShape(8.dp)),
        preferBundled = true
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = movie.title,
          style = MaterialTheme.typography.titleSmall,
          color = Alabaster,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
          progress = { state.progress.coerceAtLeast(0.02f) },
          modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp)),
          color = when (state.status) {
            DownloadStatus.PAUSED -> AmberGold
            DownloadStatus.FAILED -> CinemaCrimson
            else -> CinemaCrimson
          },
          trackColor = OutlineHairline
        )
        Spacer(modifier = Modifier.height(4.dp))
        val statusText = when (state.status) {
          DownloadStatus.QUEUED -> "Preparing download…"
          DownloadStatus.DOWNLOADING ->
            "${FormatUtils.formatBytes(state.downloadedBytes)} / ${FormatUtils.formatBytes(state.totalBytes)} (${(state.progress * 100).toInt()}%)"
          DownloadStatus.PAUSED -> "Paused · ${FormatUtils.formatBytes(state.downloadedBytes)}"
          DownloadStatus.FAILED -> state.errorMessage ?: "Download failed"
          else -> ""
        }
        Text(
          text = statusText,
          style = MaterialTheme.typography.labelSmall,
          color = if (state.status == DownloadStatus.FAILED) CinemaCrimson else ZincSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      if (state.status == DownloadStatus.DOWNLOADING || state.status == DownloadStatus.QUEUED) {
        IconButton(onClick = onPause) {
          Icon(
            imageVector = Icons.Rounded.Pause,
            contentDescription = stringResource(R.string.action_pause),
            tint = Alabaster
          )
        }
      } else {
        IconButton(onClick = onResume) {
          Icon(
            imageVector = if (state.status == DownloadStatus.FAILED) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.action_resume),
            tint = OfflineEmerald
          )
        }
      }
      IconButton(onClick = onCancel) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.action_cancel),
          tint = ZincSecondary
        )
      }
    }
  }
}

@Composable
private fun CompletedDownloadCard(
  movie: Movie,
  state: MovieDownloadState,
  onPlayOffline: () -> Unit,
  onOpenDetail: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = SurfaceElevated,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, OfflineEmerald.copy(alpha = 0.35f)),
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onOpenDetail)
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      MovieArtwork(
        movie = movie,
        modifier = Modifier
          .width(96.dp)
          .height(62.dp)
          .clip(RoundedCornerShape(8.dp)),
        preferBundled = true
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = movie.title,
          style = MaterialTheme.typography.titleMedium,
          color = Alabaster,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${movie.durationLabel} · ${FormatUtils.formatBytes(state.totalBytes)}",
          style = MaterialTheme.typography.bodySmall,
          color = ZincSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = stringResource(R.string.badge_offline_ready),
          style = MaterialTheme.typography.labelSmall,
          color = OfflineEmerald
        )
      }
      IconButton(onClick = onPlayOffline) {
        Icon(
          imageVector = Icons.Rounded.PlayArrow,
          contentDescription = stringResource(R.string.action_play_offline),
          tint = OfflineEmerald,
          modifier = Modifier.size(28.dp)
        )
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = stringResource(R.string.cd_remove_download),
          tint = ZincSecondary
        )
      }
    }
  }
}

@Composable
private fun SuggestionDownloadRow(
  movie: Movie,
  onDownload: () -> Unit,
  onOpenDetail: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = SurfaceElevated,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, OutlineHairline),
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onOpenDetail)
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      MovieArtwork(
        movie = movie,
        modifier = Modifier
          .width(84.dp)
          .height(54.dp)
          .clip(RoundedCornerShape(8.dp)),
        preferBundled = true
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = movie.title,
          style = MaterialTheme.typography.titleSmall,
          color = Alabaster,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${movie.durationLabel} · ~${movie.estimatedSizeMb} MB",
          style = MaterialTheme.typography.bodySmall,
          color = ZincSecondary
        )
      }
      Button(
        onClick = onDownload,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = CinemaCrimson,
          contentColor = Alabaster
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        modifier = Modifier.height(48.dp)
      ) {
        Icon(
          imageVector = Icons.Rounded.DownloadForOffline,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Save",
          style = MaterialTheme.typography.labelLarge
        )
      }
    }
  }
}
