package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private const val THEME_TRANSITION_MS = 350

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

@Composable
private fun animateThemeColor(target: Color, label: String): Color {
  val animated by
    animateColorAsState(
      targetValue = target,
      animationSpec = tween(durationMillis = THEME_TRANSITION_MS, easing = FastOutSlowInEasing),
      label = label,
    )
  return animated
}

@Composable
private fun ColorScheme.animateTo(target: ColorScheme): ColorScheme =
  copy(
    primary = animateThemeColor(target.primary, "primary"),
    onPrimary = animateThemeColor(target.onPrimary, "onPrimary"),
    primaryContainer = animateThemeColor(target.primaryContainer, "primaryContainer"),
    onPrimaryContainer = animateThemeColor(target.onPrimaryContainer, "onPrimaryContainer"),
    secondary = animateThemeColor(target.secondary, "secondary"),
    onSecondary = animateThemeColor(target.onSecondary, "onSecondary"),
    secondaryContainer = animateThemeColor(target.secondaryContainer, "secondaryContainer"),
    onSecondaryContainer = animateThemeColor(target.onSecondaryContainer, "onSecondaryContainer"),
    tertiary = animateThemeColor(target.tertiary, "tertiary"),
    onTertiary = animateThemeColor(target.onTertiary, "onTertiary"),
    background = animateThemeColor(target.background, "background"),
    onBackground = animateThemeColor(target.onBackground, "onBackground"),
    surface = animateThemeColor(target.surface, "surface"),
    onSurface = animateThemeColor(target.onSurface, "onSurface"),
    surfaceVariant = animateThemeColor(target.surfaceVariant, "surfaceVariant"),
    onSurfaceVariant = animateThemeColor(target.onSurfaceVariant, "onSurfaceVariant"),
    surfaceContainerLowest = animateThemeColor(target.surfaceContainerLowest, "surfaceContainerLowest"),
    surfaceContainerLow = animateThemeColor(target.surfaceContainerLow, "surfaceContainerLow"),
    surfaceContainer = animateThemeColor(target.surfaceContainer, "surfaceContainer"),
    surfaceContainerHigh = animateThemeColor(target.surfaceContainerHigh, "surfaceContainerHigh"),
    outline = animateThemeColor(target.outline, "outline"),
    outlineVariant = animateThemeColor(target.outlineVariant, "outlineVariant"),
    error = animateThemeColor(target.error, "error"),
    onError = animateThemeColor(target.onError, "onError"),
    errorContainer = animateThemeColor(target.errorContainer, "errorContainer"),
    onErrorContainer = animateThemeColor(target.onErrorContainer, "onErrorContainer"),
  )

@Composable
fun CasaDePazTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val targetScheme =
    if (darkTheme) CasaDePazDarkColorScheme else CasaDePazLightColorScheme
  val animatedColorScheme = targetScheme.animateTo(targetScheme)
  CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
    MaterialTheme(
      colorScheme = animatedColorScheme,
      typography = AppTypography,
      content = content,
    )
  }
}
