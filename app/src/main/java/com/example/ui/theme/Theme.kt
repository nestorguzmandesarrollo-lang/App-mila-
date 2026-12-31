package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private const val THEME_TRANSITION_MS = 180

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
    error = SemanticErrorLight,
    onError = PureWhite,
    errorContainer = SemanticErrorContainerLight,
    onErrorContainer = SemanticErrorLight,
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
    error = SemanticErrorDark,
    onError = DarkCharcoalCanvas,
    errorContainer = SemanticErrorContainerDark,
    onErrorContainer = SemanticErrorDark,
  )

private fun lerpColorScheme(
  light: ColorScheme,
  dark: ColorScheme,
  fraction: Float,
): ColorScheme =
  light.copy(
    primary = lerp(light.primary, dark.primary, fraction),
    onPrimary = lerp(light.onPrimary, dark.onPrimary, fraction),
    primaryContainer = lerp(light.primaryContainer, dark.primaryContainer, fraction),
    onPrimaryContainer = lerp(light.onPrimaryContainer, dark.onPrimaryContainer, fraction),
    secondary = lerp(light.secondary, dark.secondary, fraction),
    onSecondary = lerp(light.onSecondary, dark.onSecondary, fraction),
    secondaryContainer = lerp(light.secondaryContainer, dark.secondaryContainer, fraction),
    onSecondaryContainer = lerp(light.onSecondaryContainer, dark.onSecondaryContainer, fraction),
    tertiary = lerp(light.tertiary, dark.tertiary, fraction),
    onTertiary = lerp(light.onTertiary, dark.onTertiary, fraction),
    background = lerp(light.background, dark.background, fraction),
    onBackground = lerp(light.onBackground, dark.onBackground, fraction),
    surface = lerp(light.surface, dark.surface, fraction),
    onSurface = lerp(light.onSurface, dark.onSurface, fraction),
    surfaceVariant = lerp(light.surfaceVariant, dark.surfaceVariant, fraction),
    onSurfaceVariant = lerp(light.onSurfaceVariant, dark.onSurfaceVariant, fraction),
    surfaceContainerLowest = lerp(light.surfaceContainerLowest, dark.surfaceContainerLowest, fraction),
    surfaceContainerLow = lerp(light.surfaceContainerLow, dark.surfaceContainerLow, fraction),
    surfaceContainer = lerp(light.surfaceContainer, dark.surfaceContainer, fraction),
    surfaceContainerHigh = lerp(light.surfaceContainerHigh, dark.surfaceContainerHigh, fraction),
    outline = lerp(light.outline, dark.outline, fraction),
    outlineVariant = lerp(light.outlineVariant, dark.outlineVariant, fraction),
    error = lerp(light.error, dark.error, fraction),
    onError = lerp(light.onError, dark.onError, fraction),
    errorContainer = lerp(light.errorContainer, dark.errorContainer, fraction),
    onErrorContainer = lerp(light.onErrorContainer, dark.onErrorContainer, fraction),
  )

@Composable
fun CasaDePazTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val darkFraction by
    animateFloatAsState(
      targetValue = if (darkTheme) 1f else 0f,
      animationSpec = tween(durationMillis = THEME_TRANSITION_MS, easing = FastOutSlowInEasing),
      label = "theme_dark_fraction",
    )
  val activeScheme =
    remember(darkFraction) {
      when {
        darkFraction <= 0.001f -> CasaDePazLightColorScheme
        darkFraction >= 0.999f -> CasaDePazDarkColorScheme
        else -> lerpColorScheme(CasaDePazLightColorScheme, CasaDePazDarkColorScheme, darkFraction)
      }
    }
  CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
    MaterialTheme(
      colorScheme = activeScheme,
      typography = AppTypography,
      content = content,
    )
  }
}
