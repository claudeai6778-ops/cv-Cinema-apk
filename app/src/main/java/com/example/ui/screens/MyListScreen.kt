package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Movie
import com.example.ui.CineVaultUiState
import com.example.ui.components.PosterMovieCard
import com.example.ui.theme.Alabaster
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ZincMuted
import com.example.ui.theme.ZincSecondary

@Composable
fun MyListScreen(
  uiState: CineVaultUiState,
  onMovieClick: (Movie) -> Unit,
  modifier: Modifier = Modifier
) {
  val savedMovies = remember(uiState.watchlistIds, uiState.allKnownMovies) {
    uiState.allKnownMovies.filter { uiState.watchlistIds.contains(it.id) }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.statusBars)
      .testTag("my_list_screen")
  ) {
    Text(
      text = stringResource(R.string.nav_my_list).uppercase(),
      style = MaterialTheme.typography.displaySmall,
      color = Alabaster,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    )

    if (savedMovies.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(32.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = Icons.Rounded.BookmarkBorder,
            contentDescription = null,
            tint = ZincMuted,
            modifier = Modifier.size(64.dp)
          )
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = stringResource(R.string.my_list_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = Alabaster
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.my_list_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = ZincSecondary,
            textAlign = TextAlign.Center
          )
        }
      }
    } else {
      Text(
        text = "${savedMovies.size} saved title${if (savedMovies.size == 1) "" else "s"}",
        style = MaterialTheme.typography.bodySmall,
        color = ZincSecondary,
        modifier = Modifier.padding(horizontal = 16.dp)
      )
      Spacer(modifier = Modifier.height(12.dp))
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
      ) {
        items(savedMovies, key = { it.id }) { movie ->
          PosterMovieCard(
            movie = movie,
            downloadState = uiState.downloads[movie.id],
            onClick = { onMovieClick(movie) },
            modifier = Modifier.fillMaxWidth()
          )
        }
      }
    }
  }
}
