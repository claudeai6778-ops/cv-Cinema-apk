package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.ZincMuted
import com.example.ui.theme.ZincSecondary

private val GenreFilters = listOf("All", "Sci-Fi", "Horror", "Classic", "Comedy", "Animation", "Drama", "Mystery")

@Composable
fun SearchScreen(
  uiState: CineVaultUiState,
  onQueryChange: (String) -> Unit,
  onGenreSelect: (String) -> Unit,
  onMovieClick: (Movie) -> Unit,
  modifier: Modifier = Modifier
) {
  val filteredMovies = remember(
    uiState.searchQuery,
    uiState.selectedGenre,
    uiState.allKnownMovies,
    uiState.searchResults
  ) {
    val q = uiState.searchQuery.trim().lowercase()
    val pool = if (q.length >= 2) {
      val localMatches = uiState.allKnownMovies.filter { movie ->
        movie.title.lowercase().contains(q) ||
          movie.director.lowercase().contains(q) ||
          movie.genres.any { it.lowercase().contains(q) } ||
          movie.synopsis.lowercase().contains(q)
      }
      (localMatches + uiState.searchResults).distinctBy { it.id }
    } else {
      uiState.allKnownMovies
    }

    if (uiState.selectedGenre == "All") {
      pool
    } else {
      pool.filter { movie ->
        movie.genres.any { it.equals(uiState.selectedGenre, ignoreCase = true) }
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.statusBars)
  ) {
    Text(
      text = stringResource(R.string.nav_search).uppercase(),
      style = MaterialTheme.typography.displaySmall,
      color = Alabaster,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    )

    OutlinedTextField(
      value = uiState.searchQuery,
      onValueChange = onQueryChange,
      placeholder = {
        Text(
          text = stringResource(R.string.search_placeholder),
          color = ZincMuted
        )
      },
      leadingIcon = {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = null,
          tint = ZincSecondary
        )
      },
      trailingIcon = {
        if (uiState.isSearching) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = CinemaCrimson
          )
        } else if (uiState.searchQuery.isNotEmpty()) {
          IconButton(onClick = { onQueryChange("") }) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_close_search),
              tint = ZincSecondary
            )
          }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = SurfaceElevated,
        unfocusedContainerColor = SurfaceElevated,
        focusedBorderColor = CinemaCrimson,
        unfocusedBorderColor = OutlineHairline,
        focusedTextColor = Alabaster,
        unfocusedTextColor = Alabaster,
        cursorColor = CinemaCrimson
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .testTag("search_input")
    )

    Spacer(modifier = Modifier.height(10.dp))

    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      items(GenreFilters, key = { it }) { genre ->
        val selected = genre == uiState.selectedGenre
        FilterChip(
          selected = selected,
          onClick = { onGenreSelect(genre) },
          label = {
            Text(
              text = genre,
              style = MaterialTheme.typography.labelLarge
            )
          },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CinemaCrimson,
            selectedLabelColor = Alabaster,
            containerColor = SurfaceElevated,
            labelColor = ZincSecondary
          ),
          border = BorderStroke(
            1.dp,
            if (selected) CinemaCrimson else OutlineHairline
          ),
          modifier = Modifier.testTag("genre_chip_$genre")
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (filteredMovies.isEmpty() && !uiState.isSearching) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(32.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = ZincMuted,
            modifier = Modifier.size(56.dp)
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = stringResource(R.string.search_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = Alabaster
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.search_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = ZincSecondary,
            textAlign = TextAlign.Center
          )
        }
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
      ) {
        items(filteredMovies, key = { it.id }) { movie ->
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
