package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DownloadStatus
import com.example.data.model.Movie
import com.example.data.model.MovieDownloadState
import com.example.data.model.WatchProgressState
import com.example.ui.components.MovieArtwork
import com.example.ui.components.PosterMovieCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.Alabaster
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OfflineEmerald
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceOverlay
import com.example.ui.theme.ZincSecondary
import com.example.util.FormatUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieDetailScreen(
  movie: Movie,
  downloadState: MovieDownloadState?,
  allDownloads: Map<String, MovieDownloadState>,
  watchProgress: WatchProgressState?,
  isSaved: Boolean,
  isResolvingPlayback: Boolean,
  relatedMovies: List<Movie>,
  onBack: () -> Unit,
  onPlay: (Movie) -> Unit,
  onDownload: (Movie) -> Unit,
  onPauseDownload: (String) -> Unit,
  onDeleteDownload: (Movie) -> Unit,
  onToggleWatchlist: (Movie) -> Unit,
  onOpenMovie: (Movie) -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val isOfflineReady = downloadState?.isOfflineReady == true
  val hasResume = watchProgress != null && watchProgress.fraction in 0.02f..0.95f

  val moreLikeThis = remember(movie, relatedMovies) {
    relatedMovies
      .filter { it.id != movie.id }
      .sortedByDescending { candidate ->
        candidate.genres.count { it in movie.genres }
      }
      .take(10)
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .testTag("movie_detail_screen"),
    contentPadding = PaddingValues(bottom = 32.dp)
  ) {
    item(key = "detail_hero") {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(310.dp)
      ) {
        MovieArtwork(
          movie = movie,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
          preferBundled = true
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  ObsidianBg.copy(alpha = 0.6f),
                  Color.Transparent,
                  ObsidianBg.copy(alpha = 0.85f),
                  ObsidianBg
                )
              )
            )
        )

        Surface(
          color = SurfaceOverlay,
          shape = CircleShape,
          modifier = Modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .align(Alignment.TopStart)
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("detail_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              tint = Alabaster
            )
          }
        }

        if (isOfflineReady) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, OfflineEmerald.copy(alpha = 0.6f)),
            modifier = Modifier
              .windowInsetsPadding(WindowInsets.statusBars)
              .padding(horizontal = 16.dp, vertical = 14.dp)
              .align(Alignment.TopEnd)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = OfflineEmerald,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = stringResource(R.string.badge_offline_ready),
                style = MaterialTheme.typography.labelMedium,
                color = OfflineEmerald
              )
            }
          }
        }
      }
    }

    item(key = "detail_body") {
      Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
          text = movie.title.uppercase(),
          style = MaterialTheme.typography.displayLarge,
          color = Alabaster
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = AmberGold,
            modifier = Modifier.size(16.dp)
          )
          Text(
            text = movie.rating,
            style = MaterialTheme.typography.titleSmall,
            color = AmberGold
          )
          Text(
            text = "·  ${movie.year}  ·  ${movie.durationLabel}  ·  ${movie.resolutionLabel}",
            style = MaterialTheme.typography.bodyMedium,
            color = ZincSecondary
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          movie.genres.forEach { genre ->
            Surface(
              color = SurfaceElevated,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, OutlineHairline)
            ) {
              Text(
                text = genre,
                style = MaterialTheme.typography.labelMedium,
                color = Alabaster,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
              )
            }
          }
          Surface(
            color = CinemaCrimson.copy(alpha = 0.18f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, CinemaCrimson.copy(alpha = 0.45f))
          ) {
            Text(
              text = movie.licenseLabel,
              style = MaterialTheme.typography.labelMedium,
              color = Alabaster,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Play / Resume / Play Offline primary CTA
        Button(
          onClick = { onPlay(movie) },
          enabled = !isResolvingPlayback,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isOfflineReady) OfflineEmerald else CinemaCrimson,
            contentColor = if (isOfflineReady) ObsidianBg else Alabaster
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("detail_play_button")
        ) {
          if (isResolvingPlayback) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
              color = Alabaster
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text("Preparing stream…", style = MaterialTheme.typography.labelLarge)
          } else {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            val label = when {
              isOfflineReady && hasResume -> "Resume Offline (${FormatUtils.formatTimeMs(watchProgress!!.positionMs)})"
              isOfflineReady -> stringResource(R.string.action_play_offline)
              hasResume -> "Resume (${FormatUtils.formatTimeMs(watchProgress!!.positionMs)})"
              else -> stringResource(R.string.action_play)
            }
            Text(text = label, style = MaterialTheme.typography.labelLarge)
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Download / Pause / Progress / Delete button
        DetailDownloadControl(
          movie = movie,
          state = downloadState,
          onDownload = { onDownload(movie) },
          onPause = { onPauseDownload(movie.id) },
          onDelete = { onDeleteDownload(movie) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Watchlist & Share row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = { onToggleWatchlist(movie) },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
              1.dp,
              if (isSaved) OfflineEmerald.copy(alpha = 0.6f) else OutlineHairline
            ),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = SurfaceElevated,
              contentColor = if (isSaved) OfflineEmerald else Alabaster
            ),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("detail_watchlist_button")
          ) {
            Icon(
              imageVector = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isSaved) stringResource(R.string.action_in_list) else stringResource(R.string.action_my_list),
              style = MaterialTheme.typography.labelLarge
            )
          }

          OutlinedButton(
            onClick = {
              val shareText = buildString {
                append("Watch \"${movie.title}\" (${movie.year}) on CineVault")
                movie.streamUrl?.let { append("\n$it") }
                movie.archiveIdentifier?.let { append("\nhttps://archive.org/details/$it") }
              }
              val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
              }
              context.startActivity(Intent.createChooser(intent, "Share movie"))
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, OutlineHairline),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = SurfaceElevated,
              contentColor = Alabaster
            ),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("detail_share_button")
          ) {
            Icon(
              imageVector = Icons.Rounded.Share,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.action_share),
              style = MaterialTheme.typography.labelLarge
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
          text = movie.synopsis,
          style = MaterialTheme.typography.bodyLarge,
          color = Alabaster.copy(alpha = 0.92f)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
          color = SurfaceElevated,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, OutlineHairline),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = "Director / Creator: ${movie.director}",
              style = MaterialTheme.typography.bodyMedium,
              color = ZincSecondary
            )
            val sizeLabel = if (downloadState?.isOfflineReady == true) {
              FormatUtils.formatBytes(downloadState.totalBytes)
            } else {
              "~${movie.estimatedSizeMb} MB"
            }
            Text(
              text = "Offline Size: $sizeLabel  ·  Format: ${movie.resolutionLabel}",
              style = MaterialTheme.typography.bodyMedium,
              color = ZincSecondary
            )
          }
        }
      }
    }

    if (moreLikeThis.isNotEmpty()) {
      item(key = "more_like_this") {
        Spacer(modifier = Modifier.height(26.dp))
        SectionHeader(title = stringResource(R.string.section_more_like_this))
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          items(moreLikeThis, key = { "rel_${it.id}" }) { candidate ->
            PosterMovieCard(
              movie = candidate,
              downloadState = allDownloads[candidate.id],
              onClick = { onOpenMovie(candidate) }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DetailDownloadControl(
  movie: Movie,
  state: MovieDownloadState?,
  onDownload: () -> Unit,
  onPause: () -> Unit,
  onDelete: () -> Unit
) {
  when (state?.status) {
    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
      Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CinemaCrimson.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (state.status == DownloadStatus.QUEUED) {
                  "Preparing offline download…"
                } else {
                  "Downloading ${(state.progress * 100).toInt()}%"
                },
                style = MaterialTheme.typography.titleSmall,
                color = Alabaster
              )
              Text(
                text = "${FormatUtils.formatBytes(state.downloadedBytes)} / ${FormatUtils.formatBytes(state.totalBytes)}",
                style = MaterialTheme.typography.bodySmall,
                color = ZincSecondary
              )
            }
            IconButton(onClick = onPause) {
              Icon(
                imageVector = Icons.Rounded.Pause,
                contentDescription = stringResource(R.string.action_pause),
                tint = Alabaster
              )
            }
            IconButton(onClick = onDelete) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.action_cancel),
                tint = ZincSecondary
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          LinearProgressIndicator(
            progress = { state.progress.coerceAtLeast(0.02f) },
            modifier = Modifier
              .fillMaxWidth()
              .height(5.dp)
              .clip(RoundedCornerShape(3.dp)),
            color = CinemaCrimson,
            trackColor = OutlineHairline
          )
        }
      }
    }

    DownloadStatus.PAUSED -> {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedButton(
          onClick = onDownload,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.7f)),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SurfaceElevated,
            contentColor = AmberGold
          ),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Resume Download (${(state.progress * 100).toInt()}%)")
        }
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = stringResource(R.string.action_delete),
            tint = ZincSecondary
          )
        }
      }
    }

    DownloadStatus.COMPLETED -> {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, OfflineEmerald.copy(alpha = 0.5f)),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = OfflineEmerald,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Downloaded · ${FormatUtils.formatBytes(state.totalBytes)}",
              style = MaterialTheme.typography.labelLarge,
              color = OfflineEmerald
            )
          }
        }
        Surface(
          color = SurfaceElevated,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, OutlineHairline)
        ) {
          IconButton(onClick = onDelete) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.cd_remove_download),
              tint = CinemaCrimson
            )
          }
        }
      }
    }

    DownloadStatus.FAILED -> {
      OutlinedButton(
        onClick = onDownload,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CinemaCrimson),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = SurfaceElevated,
          contentColor = CinemaCrimson
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Retry Download")
      }
    }

    else -> {
      OutlinedButton(
        onClick = onDownload,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, OutlineHairline),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = SurfaceElevated,
          contentColor = Alabaster
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("detail_download_button")
      ) {
        Icon(
          imageVector = Icons.Rounded.DownloadForOffline,
          contentDescription = null,
          modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Download for Offline (~${movie.estimatedSizeMb} MB)",
          style = MaterialTheme.typography.labelLarge
        )
      }
    }
  }
}
