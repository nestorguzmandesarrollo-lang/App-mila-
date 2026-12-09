package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val CasaDePazColorScheme =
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

@Composable
fun CasaDePazTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = CasaDePazColorScheme,
    typography = AppTypography,
    content = content,
  )
}
