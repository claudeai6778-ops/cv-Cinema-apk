package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.Movie
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHigh
import com.example.ui.theme.ZincMuted

@Composable
fun MovieArtwork(
  movie: Movie,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
  preferBundled: Boolean = false
) {
  val bundledRes = when (movie.posterResKey) {
    "sintel" -> R.drawable.img_hero_sintel_1797957779347
    "tears" -> R.drawable.img_poster_tears_1797957781321
    "horror" -> R.drawable.img_poster_horror_1797957780650
    "adventure" -> R.drawable.img_poster_adventure_1797957781253
    else -> null
  }

  val contentDesc = "${movie.title} ${stringResource(R.string.cd_poster_suffix)}"

  if (bundledRes != null && (preferBundled || movie.posterUrl.isNullOrBlank())) {
    Image(
      painter = painterResource(id = bundledRes),
      contentDescription = contentDesc,
      contentScale = contentScale,
      modifier = modifier
    )
  } else if (!movie.posterUrl.isNullOrBlank()) {
    SubcomposeAsyncImage(
      model = ImageRequest.Builder(LocalContext.current)
        .data(movie.posterUrl)
        .crossfade(true)
        .build(),
      contentDescription = contentDesc,
      contentScale = contentScale,
      modifier = modifier,
      loading = {
        if (bundledRes != null) {
          Image(
            painter = painterResource(id = bundledRes),
            contentDescription = contentDesc,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize()
          )
        } else {
          ArtworkPlaceholder(title = movie.title)
        }
      },
      error = {
        if (bundledRes != null) {
          Image(
            painter = painterResource(id = bundledRes),
            contentDescription = contentDesc,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize()
          )
        } else {
          ArtworkPlaceholder(title = movie.title)
        }
      }
    )
  } else {
    ArtworkPlaceholder(title = movie.title, modifier = modifier)
  }
}

@Composable
private fun ArtworkPlaceholder(
  title: String,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .background(
        Brush.linearGradient(
          colors = listOf(SurfaceHigh, CrimsonDark.copy(alpha = 0.5f), ObsidianBg)
        )
      )
      .padding(12.dp),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = Icons.Rounded.Movie,
      contentDescription = null,
      tint = ZincMuted.copy(alpha = 0.35f),
      modifier = Modifier
        .size(40.dp)
        .align(Alignment.TopCenter)
        .padding(top = 8.dp)
    )
    Text(
      text = title,
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
      textAlign = TextAlign.Center,
      maxLines = 3,
      overflow = TextOverflow.Ellipsis
    )
  }
}
