package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Aplica una pulsación táctil elástica suave (escala a 0.96f al presionar y rebota con spring).
 */
fun Modifier.bounceOnPress(
  interactionSource: InteractionSource,
  pressedScale: Float = 0.96f,
): Modifier = composed {
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) pressedScale else 1f,
      animationSpec =
        spring(
          dampingRatio = 0.7f,
          stiffness = Spring.StiffnessMedium,
        ),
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
  pressedScale: Float = 0.96f,
): Float {
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) pressedScale else 1f,
      animationSpec =
        spring(
          dampingRatio = 0.7f,
          stiffness = Spring.StiffnessMedium,
        ),
      label = "remember_press_scale",
    )
  return scale
}
