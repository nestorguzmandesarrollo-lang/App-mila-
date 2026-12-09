package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val WhiteAndCrimsonColorScheme =
  lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = PureWhite,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = OnCrimsonContainer,
    secondary = CrimsonDark,
    onSecondary = PureWhite,
    secondaryContainer = SoftRoseVariant,
    onSecondaryContainer = CrimsonDark,
    tertiary = CrimsonBright,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = InkDark,
    surface = PureWhite,
    onSurface = InkDark,
    surfaceVariant = SoftRoseSurface,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = WarmWhite,
    surfaceContainer = SoftRoseSurface,
    surfaceContainerHigh = SoftRoseVariant,
    outline = CrimsonOutline,
    outlineVariant = CrimsonOutline,
  )

@Composable
fun CasaDePazTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = WhiteAndCrimsonColorScheme,
    typography = AppTypography,
    content = content,
  )
}
