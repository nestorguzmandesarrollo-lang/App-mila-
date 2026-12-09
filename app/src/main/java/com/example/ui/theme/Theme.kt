package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val CasaDePazLightColorScheme =
  lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = PureWhite,
    primaryContainer = CrimsonTint,
    onPrimaryContainer = OnCrimsonTint,
    secondary = CrimsonDeep,
    onSecondary = PureWhite,
    secondaryContainer = SoftNeutralSurface,
    onSecondaryContainer = CrimsonDeep,
    tertiary = CrimsonBright,
    onTertiary = PureWhite,
    background = LightCanvas,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftNeutralSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = LightCanvas,
    surfaceContainer = SoftNeutralSurface,
    surfaceContainerHigh = CrimsonTint,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder,
  )

private val CasaDePazDarkColorScheme =
  darkColorScheme(
    primary = DarkCrimsonPrimary,
    onPrimary = DarkCharcoalCanvas,
    primaryContainer = DarkCrimsonTint,
    onPrimaryContainer = DarkCrimsonPrimary,
    secondary = WarmGoldAccent,
    onSecondary = DarkCharcoalCanvas,
    secondaryContainer = DarkGoldTint,
    onSecondaryContainer = WarmGoldAccent,
    tertiary = WarmGoldAccent,
    onTertiary = DarkCharcoalCanvas,
    background = DarkCharcoalCanvas,
    onBackground = IvoryText,
    surface = DarkCardSurface,
    onSurface = IvoryText,
    surfaceVariant = DarkElevatedSurface,
    onSurfaceVariant = DarkSecondaryText,
    surfaceContainerLowest = DarkCharcoalCanvas,
    surfaceContainerLow = DarkCharcoalCanvas,
    surfaceContainer = DarkCardSurface,
    surfaceContainerHigh = DarkElevatedSurface,
    outline = DarkSubtleBorder,
    outlineVariant = DarkSubtleBorder,
  )

@Composable
fun CasaDePazTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    if (darkTheme) CasaDePazDarkColorScheme else CasaDePazLightColorScheme
  CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      content = content,
    )
  }
}
