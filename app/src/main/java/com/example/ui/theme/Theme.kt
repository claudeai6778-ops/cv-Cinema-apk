package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val CineVaultDarkColorScheme = darkColorScheme(
  primary = CinemaCrimson,
  onPrimary = Alabaster,
  primaryContainer = CrimsonDark,
  onPrimaryContainer = Alabaster,
  secondary = OfflineEmerald,
  onSecondary = ObsidianDeep,
  secondaryContainer = OfflineEmeraldContainer,
  onSecondaryContainer = OfflineEmerald,
  tertiary = AmberGold,
  onTertiary = ObsidianDeep,
  background = ObsidianBg,
  onBackground = Alabaster,
  surface = ObsidianBg,
  onSurface = Alabaster,
  surfaceVariant = SurfaceElevated,
  onSurfaceVariant = ZincSecondary,
  surfaceContainerLowest = ObsidianDeep,
  surfaceContainerLow = SurfaceElevated,
  surfaceContainer = SurfaceElevated,
  surfaceContainerHigh = SurfaceHigh,
  surfaceContainerHighest = SurfaceHigh,
  outline = OutlineHairline,
  outlineVariant = OutlineHairline,
  error = CrimsonBright,
  onError = Alabaster
)

val CineVaultShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CineVaultTheme(content: @Composable () -> Unit) {
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val insetsController = WindowCompat.getInsetsController(window, view)
      insetsController.isAppearanceLightStatusBars = false
      insetsController.isAppearanceLightNavigationBars = false
    }
  }

  MaterialTheme(
    colorScheme = CineVaultDarkColorScheme,
    typography = CineVaultTypography,
    shapes = CineVaultShapes,
    content = content
  )
}
