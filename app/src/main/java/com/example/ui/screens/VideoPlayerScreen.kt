package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.ui.PlaybackSession
import com.example.ui.theme.Alabaster
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.OfflineEmerald
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SurfaceHigh
import com.example.ui.theme.SurfaceOverlay
import com.example.ui.theme.ZincSecondary
import com.example.util.FormatUtils
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
  session: PlaybackSession,
  onSaveProgress: (movieId: String, positionMs: Long, durationMs: Long) -> Unit,
  onClose: (lastPositionMs: Long, durationMs: Long) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val view = LocalView.current
  val activity = context as? Activity

  var isPlaying by remember { mutableStateOf(true) }
  var isBuffering by remember { mutableStateOf(true) }
  var playbackError by remember { mutableStateOf<String?>(null) }
  var currentPositionMs by remember { mutableLongStateOf(session.startPositionMs) }
  var durationMs by remember { mutableLongStateOf(session.movie.durationSeconds * 1000L) }
  var controlsVisible by remember { mutableStateOf(true) }
  var isDraggingSlider by remember { mutableStateOf(false) }
  var sliderPosition by remember { mutableFloatStateOf(0f) }
  var isLandscape by remember { mutableStateOf(false) }
  var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
  var playbackSpeed by remember { mutableFloatStateOf(1f) }
  var showSpeedMenu by remember { mutableStateOf(false) }

  val exoPlayer = remember(session.mediaUri) {
    ExoPlayer.Builder(context).build().apply {
      setMediaItem(MediaItem.fromUri(Uri.parse(session.mediaUri)))
      if (session.startPositionMs > 1500L) {
        seekTo(session.startPositionMs)
      }
      playWhenReady = true
      prepare()
    }
  }

  // Enter immersive cinema mode
  DisposableEffect(activity, view) {
    val window = activity?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, view) }
    controller?.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller?.hide(WindowInsetsCompat.Type.systemBars())

    onDispose {
      controller?.show(WindowInsetsCompat.Type.systemBars())
      activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
  }

  // Attach player listener and release safely
  DisposableEffect(exoPlayer) {
    val listener = object : Player.Listener {
      override fun onIsPlayingChanged(playing: Boolean) {
        isPlaying = playing
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        isBuffering = playbackState == Player.STATE_BUFFERING
        if (playbackState == Player.STATE_READY) {
          playbackError = null
          val d = exoPlayer.duration
          if (d > 0L) durationMs = d
        }
      }

      override fun onPlayerError(error: PlaybackException) {
        isBuffering = false
        playbackError = error.localizedMessage ?: "Unable to load this video stream."
      }
    }
    exoPlayer.addListener(listener)
    onDispose {
      val finalPos = exoPlayer.currentPosition.coerceAtLeast(0L)
      val finalDur = exoPlayer.duration.coerceAtLeast(0L)
      onSaveProgress(session.movie.id, finalPos, finalDur)
      exoPlayer.removeListener(listener)
      exoPlayer.release()
    }
  }

  // Sync position & auto-save every 5 seconds
  LaunchedEffect(exoPlayer) {
    var ticks = 0
    while (true) {
      if (!isDraggingSlider) {
        currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
        val d = exoPlayer.duration
        if (d > 0L) durationMs = d
        sliderPosition = if (durationMs > 0L) {
          (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
          0f
        }
      }
      ticks++
      if (ticks % 10 == 0 && currentPositionMs > 1500L) {
        onSaveProgress(session.movie.id, currentPositionMs, durationMs)
      }
      delay(500L)
    }
  }

  // Auto-hide controls while playing
  LaunchedEffect(controlsVisible, isPlaying, isDraggingSlider, showSpeedMenu) {
    if (controlsVisible && isPlaying && !isDraggingSlider && !showSpeedMenu) {
      delay(4000L)
      controlsVisible = false
    }
  }

  val exitPlayer: () -> Unit = {
    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    onClose(exoPlayer.currentPosition.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L))
  }

  BackHandler(onBack = exitPlayer)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianDeep)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null
      ) { controlsVisible = !controlsVisible }
      .testTag("video_player_screen")
  ) {
    AndroidView(
      factory = { ctx ->
        PlayerView(ctx).apply {
          player = exoPlayer
          useController = false
          this.resizeMode = resizeMode
          keepScreenOn = true
          layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
          )
        }
      },
      update = { playerView ->
        playerView.resizeMode = resizeMode
      },
      modifier = Modifier.fillMaxSize()
    )

    if (isBuffering && playbackError == null) {
      CircularProgressIndicator(
        color = if (session.isOfflinePlayback) OfflineEmerald else CinemaCrimson,
        strokeWidth = 3.dp,
        modifier = Modifier
          .size(52.dp)
          .align(Alignment.Center)
      )
    }

    if (playbackError != null) {
      Surface(
        color = SurfaceOverlay,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineHairline),
        modifier = Modifier
          .align(Alignment.Center)
          .padding(24.dp)
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = stringResource(R.string.player_error_title),
            style = MaterialTheme.typography.titleLarge,
            color = Alabaster
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = if (session.isOfflinePlayback) {
              playbackError.orEmpty()
            } else {
              stringResource(R.string.player_error_generic)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = ZincSecondary,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(16.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
              onClick = {
                playbackError = null
                isBuffering = true
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = CinemaCrimson,
                contentColor = Alabaster
              ),
              modifier = Modifier.height(48.dp)
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.action_retry))
            }
            Button(
              onClick = exitPlayer,
              colors = ButtonDefaults.buttonColors(
                containerColor = SurfaceHigh,
                contentColor = Alabaster
              ),
              modifier = Modifier.height(48.dp)
            ) {
              Text("Close")
            }
          }
        }
      }
    }

    AnimatedVisibility(
      visible = controlsVisible || playbackError != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize()
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                ObsidianDeep.copy(alpha = 0.82f),
                ObsidianDeep.copy(alpha = 0.2f),
                ObsidianDeep.copy(alpha = 0.25f),
                ObsidianDeep.copy(alpha = 0.88f)
              )
            )
          )
      ) {
        // Top control bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .align(Alignment.TopCenter),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = exitPlayer,
            modifier = Modifier.testTag("player_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              tint = Alabaster
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = session.movie.title,
              style = MaterialTheme.typography.titleMedium,
              color = Alabaster,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = if (session.isOfflinePlayback) Icons.Rounded.OfflinePin else Icons.Rounded.Wifi,
                contentDescription = null,
                tint = if (session.isOfflinePlayback) OfflineEmerald else ZincSecondary,
                modifier = Modifier.size(13.dp)
              )
              Text(
                text = if (session.isOfflinePlayback) {
                  stringResource(R.string.badge_playing_offline)
                } else {
                  stringResource(R.string.badge_streaming)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (session.isOfflinePlayback) OfflineEmerald else ZincSecondary
              )
            }
          }

          IconButton(
            onClick = {
              resizeMode = if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) {
                AspectRatioFrameLayout.RESIZE_MODE_ZOOM
              } else {
                AspectRatioFrameLayout.RESIZE_MODE_FIT
              }
            }
          ) {
            Icon(
              imageVector = Icons.Rounded.AspectRatio,
              contentDescription = stringResource(R.string.cd_resize_mode),
              tint = Alabaster
            )
          }

          IconButton(
            onClick = {
              isLandscape = !isLandscape
              activity?.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
              } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
              }
            },
            modifier = Modifier.testTag("player_fullscreen_button")
          ) {
            Icon(
              imageVector = if (isLandscape) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
              contentDescription = stringResource(R.string.cd_fullscreen),
              tint = Alabaster
            )
          }
        }

        // Center playback buttons
        if (playbackError == null) {
          Row(
            modifier = Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Surface(
              color = SurfaceOverlay,
              shape = CircleShape,
              modifier = Modifier.size(56.dp)
            ) {
              IconButton(
                onClick = {
                  exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                },
                modifier = Modifier.testTag("player_rewind_button")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Replay10,
                  contentDescription = stringResource(R.string.cd_rewind_10),
                  tint = Alabaster,
                  modifier = Modifier.size(30.dp)
                )
              }
            }

            Surface(
              color = if (session.isOfflinePlayback) OfflineEmerald else CinemaCrimson,
              shape = CircleShape,
              modifier = Modifier.size(72.dp)
            ) {
              IconButton(
                onClick = {
                  if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
                modifier = Modifier.testTag("player_play_pause_button")
              ) {
                Icon(
                  imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                  contentDescription = stringResource(R.string.cd_play_pause),
                  tint = if (session.isOfflinePlayback) ObsidianDeep else Alabaster,
                  modifier = Modifier.size(40.dp)
                )
              }
            }

            Surface(
              color = SurfaceOverlay,
              shape = CircleShape,
              modifier = Modifier.size(56.dp)
            ) {
              IconButton(
                onClick = {
                  val target = (exoPlayer.currentPosition + 10_000L)
                    .coerceAtMost(durationMs.coerceAtLeast(exoPlayer.currentPosition + 10_000L))
                  exoPlayer.seekTo(target)
                },
                modifier = Modifier.testTag("player_forward_button")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Forward10,
                  contentDescription = stringResource(R.string.cd_forward_10),
                  tint = Alabaster,
                  modifier = Modifier.size(30.dp)
                )
              }
            }
          }
        }

        // Bottom scrub bar & speed selector
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .align(Alignment.BottomCenter)
        ) {
          Slider(
            value = sliderPosition,
            onValueChange = { fraction ->
              isDraggingSlider = true
              sliderPosition = fraction
              if (durationMs > 0L) {
                currentPositionMs = (fraction * durationMs).toLong()
              }
            },
            onValueChangeFinished = {
              if (durationMs > 0L) {
                exoPlayer.seekTo((sliderPosition * durationMs).toLong())
              }
              isDraggingSlider = false
            },
            colors = SliderDefaults.colors(
              thumbColor = if (session.isOfflinePlayback) OfflineEmerald else CinemaCrimson,
              activeTrackColor = if (session.isOfflinePlayback) OfflineEmerald else CinemaCrimson,
              inactiveTrackColor = Color.White.copy(alpha = 0.25f)
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("player_seek_slider")
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "${FormatUtils.formatTimeMs(currentPositionMs)} / ${FormatUtils.formatTimeMs(durationMs)}",
              style = MaterialTheme.typography.labelMedium,
              color = Alabaster
            )

            Box {
              Surface(
                color = SurfaceOverlay,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, OutlineHairline),
                modifier = Modifier.clickable { showSpeedMenu = true }
              ) {
                Text(
                  text = "${playbackSpeed}x",
                  style = MaterialTheme.typography.labelMedium,
                  color = Alabaster,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
              }

              DropdownMenu(
                expanded = showSpeedMenu,
                onDismissRequest = { showSpeedMenu = false },
                containerColor = SurfaceHigh
              ) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = "${speed}x",
                        color = if (speed == playbackSpeed) CinemaCrimson else Alabaster
                      )
                    },
                    onClick = {
                      playbackSpeed = speed
                      exoPlayer.setPlaybackSpeed(speed)
                      showSpeedMenu = false
                    }
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
