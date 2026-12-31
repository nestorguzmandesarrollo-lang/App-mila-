package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.DarkCharcoalCanvas
import com.example.ui.theme.DarkCrimsonPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.WarmGoldAccent
import com.example.ui.theme.WarmIvoryPaper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreenOverlay(
  visible: Boolean,
  onSplashFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = LocalIsDarkTheme.current

  val ringExpand = remember { Animatable(0f) }
  val titleAlpha = remember { Animatable(0f) }

  LaunchedEffect(visible) {
    if (!visible) return@LaunchedEffect

    delay(380L)

    // Destello armónico sutil y aparición del nombre Lazos de amor
    launch {
      ringExpand.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 740, easing = FastOutSlowInEasing),
      )
    }
    launch {
      titleAlpha.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 540, easing = FastOutSlowInEasing),
      )
    }

    delay(1500L)
    onSplashFinished()
  }

  AnimatedVisibility(
    visible = visible,
    exit = fadeOut(animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)),
    modifier = modifier,
  ) {
    val infiniteTransition = rememberInfiniteTransition(label = "splash_ambient_glow")
    val ambientPulse by
      infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "ambient_pulse",
      )

    val bgColor by
      animateColorAsState(
        targetValue = if (isDark) DarkCharcoalCanvas else WarmIvoryPaper,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "splash_bg_color",
      )
    val accentCrimson = if (isDark) DarkCrimsonPrimary else CrimsonPrimary
    val titleColor = if (isDark) IvoryText else MaterialTheme.colorScheme.onBackground

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(bgColor)
          .then(
            if (visible) {
              Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSplashFinished,
              )
            } else {
              Modifier
            }
          )
          .semantics { contentDescription = "Pantalla de bienvenida de Lazos de amor" }
          .testTag("splash_screen_overlay"),
      contentAlignment = Alignment.Center,
    ) {
      // Halo ambiental amplio cálido detrás del emblema vivo
      Box(
        modifier =
          Modifier.size(340.dp)
            .graphicsLayer {
              scaleX = ambientPulse
              scaleY = ambientPulse
            }
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors =
                  listOf(
                    CrimsonPrimary.copy(alpha = if (isDark) 0.24f else 0.12f),
                    WarmGoldAccent.copy(alpha = if (isDark) 0.14f else 0.09f),
                    Color.Transparent,
                  )
              )
            )
      )

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(24.dp),
      ) {
        Box(
          modifier = Modifier.size(252.dp),
          contentAlignment = Alignment.Center,
        ) {
          // Onda armónica dorada al entrar el emblema
          if (ringExpand.value > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val radius = size.minDimension * (0.34f + 0.16f * ringExpand.value)
              val alpha = (1f - ringExpand.value) * 0.36f
              drawCircle(
                color = WarmGoldAccent.copy(alpha = alpha),
                radius = radius,
                style = Stroke(width = 2.5.dp.toPx()),
              )
            }
          }

          // Logotipo original animado (glow pulsante guinda/dorado + spring + flotación ±3.dp + shimmer diagonal)
          AnimatedChurchEmblem(
            size = 196.dp,
            glowIntensity = 1.15f,
            shadowElevation = 10.dp,
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.alpha(titleAlpha.value),
        ) {
          Text(
            text = "Lazos de amor",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp),
            color = titleColor,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "CASA DE PAZ • SAN LORENZO TEPALTITLÁN",
            style = MaterialTheme.typography.labelMedium,
            color = accentCrimson,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
          )
        }
      }
    }
  }
}
