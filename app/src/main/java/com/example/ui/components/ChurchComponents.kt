package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.WarmGoldAccent
import kotlinx.coroutines.launch

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt

private object EmblemBitmapCache {
  @Volatile
  private var cachedId: Int = 0
  @Volatile
  private var cachedTargetPx: Int = 0
  @Volatile
  private var cachedBitmap: ImageBitmap? = null

  fun getOrLoad(resources: Resources, resId: Int, targetPx: Int): ImageBitmap {
    val safeTarget = targetPx.coerceAtLeast(128)
    val existing = cachedBitmap
    if (existing != null && cachedId == resId && cachedTargetPx >= safeTarget) {
      return existing
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(resources, resId, bounds)
    var inSampleSize = 1
    while (bounds.outWidth / (inSampleSize * 2) >= safeTarget &&
      bounds.outHeight / (inSampleSize * 2) >= safeTarget
    ) {
      inSampleSize *= 2
    }
    val decoded =
      BitmapFactory.decodeResource(
        resources,
        resId,
        BitmapFactory.Options().apply { this.inSampleSize = inSampleSize },
      )
    val scaled =
      if (decoded != null && (decoded.width > safeTarget * 1.4f || decoded.height > safeTarget * 1.4f)) {
        val ratio = minOf(safeTarget.toFloat() / decoded.width, safeTarget.toFloat() / decoded.height)
        val w = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(decoded, w, h, true).also {
          if (it !== decoded) decoded.recycle()
        }
      } else {
        decoded
      }
    val result = scaled?.asImageBitmap()
    if (result != null) {
      cachedId = resId
      cachedTargetPx = safeTarget
      cachedBitmap = result
      return result
    }
    return ImageBitmap(1, 1)
  }
}

@Composable
fun ChurchEmblemImage(
  modifier: Modifier = Modifier,
  size: Dp = 200.dp,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val targetPx = with(density) { size.roundToPx() }
  val emblemBitmap =
    remember(targetPx) {
      EmblemBitmapCache.getOrLoad(context.resources, R.drawable.church_emblem, targetPx)
    }
  val emblemDescription = stringResource(id = R.string.emblem_content_description)

  Surface(
    modifier = modifier.size(size),
    shape = CircleShape,
    color = Color.White,
    shadowElevation = 2.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    tonalElevation = 0.dp,
  ) {
    Image(
      bitmap = emblemBitmap,
      contentDescription = emblemDescription,
      contentScale = ContentScale.Fit,
      filterQuality = FilterQuality.Medium,
      modifier = Modifier.fillMaxSize().clip(CircleShape),
    )
  }
}

@Composable
fun AnimatedChurchEmblem(
  modifier: Modifier = Modifier,
  size: Dp = 180.dp,
  glowIntensity: Float = 1f,
  shadowElevation: Dp = 8.dp,
) {
  val isDark = LocalIsDarkTheme.current
  val context = LocalContext.current
  val density = LocalDensity.current
  val targetPx = with(density) { size.roundToPx() }
  val emblemBitmap =
    remember(targetPx) {
      EmblemBitmapCache.getOrLoad(context.resources, R.drawable.church_emblem, targetPx)
    }
  val emblemDescription = stringResource(id = R.string.emblem_content_description)

  // Entrada suave: escala 0.82f -> 1.0f con spring y aparición gradual
  val entranceScale = remember { Animatable(0.82f) }
  val entranceAlpha = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    launch {
      entranceAlpha.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
      )
    }
    launch {
      entranceScale.animateTo(
        targetValue = 1f,
        animationSpec =
          spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessLow,
          ),
      )
    }
  }

  val infiniteTransition = rememberInfiniteTransition(label = "mila_emblem_living_motion")

  // 1. Halo cálido pulsante en tonos guinda (#9B1B30) y dorado (#D4AF37)
  val outerGlowScale by
    infiniteTransition.animateFloat(
      initialValue = 0.92f,
      targetValue = 1.09f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "outer_glow_scale",
    )
  val innerGlowPulse by
    infiniteTransition.animateFloat(
      initialValue = 0.72f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1750, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "inner_glow_pulse",
    )

  // 2. Flotación vertical muy sutil y lenta (±3.dp)
  val floatOffsetDp by
    infiniteTransition.animateFloat(
      initialValue = -3f,
      targetValue = 3f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "vertical_float",
    )

  // 3. Destello diagonal translúcido blanco/dorado sobre la superficie del emblema
  val shimmerCycle by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "diagonal_shimmer",
    )

  val containerSize = size + 36.dp
  val darkBoost = if (isDark) 1.35f else 1.0f

  Box(
    modifier = modifier.size(containerSize),
    contentAlignment = Alignment.Center,
  ) {
    // Halo exterior pulsante guinda + dorado simulando el calor del fuego
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            alpha = entranceAlpha.value
            scaleX = outerGlowScale
            scaleY = outerGlowScale
            translationY = (floatOffsetDp * 0.45f).dp.toPx()
          }
    ) {
      val radius = this.size.minDimension * 0.50f
      val crimsonAlpha = (0.28f * glowIntensity * darkBoost * innerGlowPulse).coerceIn(0f, 0.55f)
      val goldAlpha = (0.22f * glowIntensity * darkBoost * innerGlowPulse).coerceIn(0f, 0.48f)

      drawCircle(
        brush =
          Brush.radialGradient(
            colorStops =
              arrayOf(
                0.00f to WarmGoldAccent.copy(alpha = goldAlpha),
                0.56f to CrimsonPrimary.copy(alpha = crimsonAlpha),
                0.80f to WarmGoldAccent.copy(alpha = goldAlpha * 0.55f),
                1.00f to Color.Transparent,
              ),
            center = center,
            radius = radius,
          ),
        radius = radius,
      )
    }

    // Logotipo original exacto con entrada spring, flotación ±3.dp y shimmer diagonal
    Surface(
      modifier =
        Modifier.size(size)
          .graphicsLayer {
            alpha = entranceAlpha.value
            scaleX = entranceScale.value
            scaleY = entranceScale.value
            translationY = floatOffsetDp.dp.toPx()
          },
      shape = CircleShape,
      color = Color.White,
      shadowElevation = shadowElevation,
      border =
        BorderStroke(
          width = 1.dp,
          color =
            if (isDark) WarmGoldAccent.copy(alpha = 0.28f)
            else CrimsonPrimary.copy(alpha = 0.14f),
        ),
      tonalElevation = 0.dp,
    ) {
      Box(modifier = Modifier.fillMaxSize().clip(CircleShape)) {
        Image(
          bitmap = emblemBitmap,
          contentDescription = emblemDescription,
          contentScale = ContentScale.Fit,
          filterQuality = FilterQuality.Medium,
          modifier = Modifier.fillMaxSize(),
        )

        // Reflejo diagonal blanco/dorado translúcido (barre suavemente durante el 46% del ciclo y descansa)
        if (shimmerCycle <= 0.48f) {
          val sweepProgress = (shimmerCycle / 0.48f).coerceIn(0f, 1f)
          Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val bandWidth = w * 0.34f
            val travel = maxOf(w, h) + bandWidth * 2f
            val offset = -bandWidth + sweepProgress * travel
            val edgeFade =
              when {
                sweepProgress < 0.15f -> sweepProgress / 0.15f
                sweepProgress > 0.85f -> (1f - sweepProgress) / 0.15f
                else -> 1f
              }.coerceIn(0f, 1f)

            val shimmerBrush =
              Brush.linearGradient(
                colorStops =
                  arrayOf(
                    0.00f to Color.Transparent,
                    0.30f to WarmGoldAccent.copy(alpha = 0.11f * edgeFade),
                    0.50f to Color.White.copy(alpha = 0.34f * edgeFade),
                    0.70f to Color(0xFFFFF3C4).copy(alpha = 0.14f * edgeFade),
                    1.00f to Color.Transparent,
                  ),
                start = Offset(offset - bandWidth, offset - bandWidth),
                end = Offset(offset + bandWidth, offset + bandWidth),
              )
            drawRect(brush = shimmerBrush)
          }
        }
      }
    }
  }
}

@Composable
fun PageTitleHeader(
  title: String,
  subtitle: String? = null,
  eyebrow: String? = null,
  trailingContent: (@Composable () -> Unit)? = null,
  titleStyle: TextStyle = MaterialTheme.typography.headlineLarge,
  titleMaxLines: Int = Int.MAX_VALUE,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        if (!eyebrow.isNullOrBlank()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier =
                Modifier.size(6.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = eyebrow.uppercase(),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              Modifier.width(4.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                  Brush.verticalGradient(
                    listOf(
                      MaterialTheme.colorScheme.primary,
                      MaterialTheme.colorScheme.secondary,
                    )
                  )
                )
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = title,
            style = titleStyle,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (!subtitle.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = subtitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp),
          )
        }
      }

      if (trailingContent != null) {
        Spacer(modifier = Modifier.width(8.dp))
        trailingContent()
      }
    }

    Spacer(modifier = Modifier.height(14.dp))
    HorizontalDivider(
      thickness = 1.dp,
      color = MaterialTheme.colorScheme.outlineVariant,
    )
  }
}

@Composable
fun InfoBadgePill(
  text: String,
  icon: ImageVector? = null,
  containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
  contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
  borderColor: Color? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = containerColor,
    contentColor = contentColor,
    border = borderColor?.let { BorderStroke(1.dp, it) },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
