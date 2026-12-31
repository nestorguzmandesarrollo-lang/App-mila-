package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Aplica una pulsación táctil rápida y ligera por GPU (transformación scale sin bloquear el scroll).
 */
fun Modifier.bounceOnPress(
  interactionSource: InteractionSource,
  pressedScale: Float = 0.97f,
): Modifier = composed {
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) pressedScale else 1f,
      animationSpec = tween(durationMillis = 110),
      label = "bounce_on_press_scale",
    )
  this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

@Composable
fun rememberPressScale(
  interactionSource: InteractionSource,
  pressedScale: Float = 0.97f,
): Float {
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) pressedScale else 1f,
      animationSpec = tween(durationMillis = 110),
      label = "remember_press_scale",
    )
  return scale
}
