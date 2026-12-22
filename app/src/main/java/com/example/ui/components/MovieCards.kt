package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DownloadStatus
import com.example.data.model.Movie
import com.example.data.model.MovieDownloadState
import com.example.data.model.WatchProgressState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OfflineEmerald
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceOverlay
import com.example.ui.theme.ZincSecondary
import com.example.util.FormatUtils

@Composable
fun SectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  trailingLabel: String? = null
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = title.uppercase(),
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onBackground,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    if (!trailingLabel.isNullOrBlank()) {
      Text(
        text = trailingLabel,
        style = MaterialTheme.typography.labelMedium,
        color = ZincSecondary
      )
    }
  }
}

@Composable
fun PosterMovieCard(
  movie: Movie,
  downloadState: MovieDownloadState?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .width(136.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .testTag("movie_card_${movie.id}")
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(0.70f)
        .clip(RoundedCornerShape(12.dp))
        .background(SurfaceElevated)
    ) {
      MovieArtwork(
        movie = movie,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
      )

      // Subtle bottom scrim for legibility
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .align(Alignment.BottomCenter)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.88f))
            )
          )
      )

      // Rating chip top-left
      Surface(
        color = SurfaceOverlay,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(6.dp)
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = AmberGold,
            modifier = Modifier.size(11.dp)
          )
          Text(
            text = movie.rating,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
          )
        }
      }

      // Download status badge top-right
      if (downloadState != null && downloadState.status != DownloadStatus.NOT_DOWNLOADED) {
        DownloadCornerBadge(
          state = downloadState,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp)
        )
      }

      // Duration bottom-left
      Text(
        text = movie.durationLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(horizontal = 8.dp, vertical = 6.dp)
      )
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = movie.title,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    Text(
      text = "${movie.year} · ${movie.genres.firstOrNull().orEmpty()}",
      style = MaterialTheme.typography.bodySmall,
      color = ZincSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
fun ContinueWatchingCard(
  movie: Movie,
  progressState: WatchProgressState,
  downloadState: MovieDownloadState?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = SurfaceElevated,
    border = BorderStroke(1.dp, OutlineHairline),
    modifier = modifier
      .width(248.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .testTag("continue_card_${movie.id}")
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(132.dp)
      ) {
        MovieArtwork(
          movie = movie,
          modifier = Modifier.fillMaxSize(),
          preferBundled = true
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.28f))
        )
        Surface(
          color = SurfaceOverlay,
          shape = CircleShape,
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)),
          modifier = Modifier
            .size(48.dp)
            .align(Alignment.Center)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(28.dp)
            )
          }
        }
        if (downloadState?.isOfflineReady == true) {
          DownloadCornerBadge(
            state = downloadState,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(8.dp)
          )
        }
      }
      LinearProgressIndicator(
        progress = { progressState.fraction.coerceIn(0.03f, 1f) },
        modifier = Modifier
          .fillMaxWidth()
          .height(3.dp),
        color = CinemaCrimson,
        trackColor = OutlineHairline
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = movie.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          val remainingMs = (progressState.durationMs - progressState.positionMs).coerceAtLeast(0L)
          Text(
            text = if (remainingMs > 0L) {
              "${FormatUtils.formatTimeMs(remainingMs)} left"
            } else {
              "Resume at ${FormatUtils.formatTimeMs(progressState.positionMs)}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = ZincSecondary,
            maxLines = 1
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (downloadState?.isOfflineReady == true) "Offline" else "Stream",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = if (downloadState?.isOfflineReady == true) OfflineEmerald else ZincSecondary
        )
      }
    }
  }
}

@Composable
fun DownloadCornerBadge(
  state: MovieDownloadState,
  modifier: Modifier = Modifier
) {
  Surface(
    color = SurfaceOverlay,
    shape = CircleShape,
    modifier = modifier.size(26.dp)
  ) {
    Box(contentAlignment = Alignment.Center) {
      when (state.status) {
        DownloadStatus.COMPLETED -> Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = OfflineEmerald,
          modifier = Modifier.size(18.dp)
        )
        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> CircularProgressIndicator(
          progress = { state.progress.coerceAtLeast(0.08f) },
          modifier = Modifier.size(18.dp),
          strokeWidth = 2.5.dp,
          color = CinemaCrimson,
          trackColor = OutlineHairline
        )
        DownloadStatus.PAUSED -> Icon(
          imageVector = Icons.Rounded.Pause,
          contentDescription = null,
          tint = AmberGold,
          modifier = Modifier.size(16.dp)
        )
        else -> Icon(
          imageVector = Icons.Rounded.DownloadForOffline,
          contentDescription = null,
          tint = ZincSecondary,
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

@Composable
fun OfflineModeBanner(
  downloadedCount: Int,
  onOpenDownloads: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = MaterialTheme.colorScheme.secondaryContainer,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, OfflineEmerald.copy(alpha = 0.4f)),
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onOpenDownloads)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = Icons.Rounded.DownloadForOffline,
        contentDescription = null,
        tint = OfflineEmerald,
        modifier = Modifier.size(20.dp)
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Offline Mode",
          style = MaterialTheme.typography.titleSmall,
          color = OfflineEmerald
        )
        Text(
          text = "$downloadedCount movie${if (downloadedCount == 1) "" else "s"} ready to watch without internet",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
        )
      }
    }
  }
}
