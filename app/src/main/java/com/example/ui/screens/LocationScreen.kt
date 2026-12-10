package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChurchData
import com.example.model.LocationConfig
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader
import com.example.ui.components.bounceOnPress
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.WarmGoldAccent

internal const val DEFAULT_CHURCH_GEO_URI =
  "geo:0,0?q=Calle+Independencia+76,+San+Lorenzo+Tepaltitlan,+50010+Toluca,+Mexico"

internal const val DEFAULT_CHURCH_NAV_URI =
  "google.navigation:q=Calle+Independencia+76,+San+Lorenzo+Tepaltitlan,+50010+Toluca,+Mexico"

internal const val DEFAULT_CHURCH_WEB_SEARCH_URL =
  "https://www.google.com/maps/search/?api=1&query=Calle+Independencia+76,+San+Lorenzo+Tepaltitlan,+50010+Toluca,+Mexico"

internal const val DEFAULT_CHURCH_WEB_DIR_URL =
  "https://www.google.com/maps/dir/?api=1&destination=Calle+Independencia+76,+San+Lorenzo+Tepaltitlan,+50010+Toluca,+Mexico"

@Composable
fun LocationScreen(
  locationConfig: LocationConfig,
  onShowMessage: (String) -> Unit,
  onOpenCasasDePaz: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current
  val scrollState = rememberScrollState()

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    val horizontalPadding = if (maxWidth < 380.dp) 18.dp else 24.dp
    val mapHeight = if (maxHeight < 660.dp) 244.dp else 290.dp
    val useRowActions = maxWidth >= 520.dp

    Column(
      modifier =
        Modifier.widthIn(max = 680.dp)
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(horizontal = horizontalPadding, vertical = 20.dp),
    ) {
      PageTitleHeader(
        title = "Ubicación",
        eyebrow = "Mapa de San Lorenzo Tepaltitlán",
        modifier = Modifier.testTag("location_header"),
      )

      Spacer(modifier = Modifier.height(18.dp))

      Card(
        modifier = Modifier.fillMaxWidth().testTag("location_address_card"),
        shape = RoundedCornerShape(20.dp),
        colors =
          CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
          ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(26.dp),
              )
            }
          }

          Spacer(modifier = Modifier.width(14.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = locationConfig.addressLine,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = locationConfig.neighborhood,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = locationConfig.cityState,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            IconButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(locationConfig.fullAddress))
                onShowMessage("Dirección copiada al portapapeles")
              },
              modifier = Modifier.testTag("copy_address_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Copiar dirección",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Mapa vectorial ilustrado offline en Jetpack Compose Canvas
      SanLorenzoVectorMapCard(
        locationConfig = locationConfig,
        height = mapHeight,
        onOpenMaps = { openGoogleMaps(context, locationConfig.mapsLinkOrQuery, isNavigation = false) },
      )

      Spacer(modifier = Modifier.height(18.dp))

      if (useRowActions) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OpenMapsButton(
            onClick = { openGoogleMaps(context, locationConfig.mapsLinkOrQuery, isNavigation = false) },
            modifier = Modifier.weight(1f),
          )
          DirectionsButton(
            onClick = { openGoogleMaps(context, locationConfig.mapsLinkOrQuery, isNavigation = true) },
            modifier = Modifier.weight(1f),
          )
        }
      } else {
        OpenMapsButton(
          onClick = { openGoogleMaps(context, locationConfig.mapsLinkOrQuery, isNavigation = false) },
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        DirectionsButton(
          onClick = { openGoogleMaps(context, locationConfig.mapsLinkOrQuery, isNavigation = true) },
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      val casasInteraction = remember { MutableInteractionSource() }
      Card(
        onClick = onOpenCasasDePaz,
        interactionSource = casasInteraction,
        modifier =
          Modifier.fillMaxWidth()
            .bounceOnPress(casasInteraction)
            .testTag("casa_de_paz_location_card"),
        shape = RoundedCornerShape(18.dp),
        colors =
          CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
          ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.Home,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Casas de Paz",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Casa de Paz 1: Hombres Ilustres No. 123 (Lunes 7:00 p. m.)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Casa de Paz 2: Galaxias San Lorenzo (Jueves 20:30 hrs)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun OpenMapsButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  Button(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier =
      modifier
        .height(52.dp)
        .bounceOnPress(interactionSource)
        .testTag("open_google_maps_button"),
    shape = RoundedCornerShape(14.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
  ) {
    Icon(
      imageVector = Icons.Filled.Map,
      contentDescription = null,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = "Abrir en Google Maps",
      style = MaterialTheme.typography.labelLarge,
    )
  }
}

@Composable
private fun DirectionsButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  OutlinedButton(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier =
      modifier
        .height(52.dp)
        .bounceOnPress(interactionSource)
        .testTag("directions_button"),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
  ) {
    Icon(
      imageVector = Icons.Filled.Directions,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = "Cómo llegar",
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.primary,
    )
  }
}

@Composable
private fun SanLorenzoVectorMapCard(
  locationConfig: LocationConfig,
  height: Dp,
  onOpenMaps: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val textMeasurer = rememberTextMeasurer()
  val interactionSource = remember { MutableInteractionSource() }

  val infiniteTransition = rememberInfiniteTransition(label = "vector_map_pin_pulse")
  val pulseFactor by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "pin_ripple",
    )

  // Paleta adaptativa Claro / Oscuro para el mapa vectorial
  val landBg = if (isDark) Color(0xFF161412) else Color(0xFFF4EFE6)
  val blockFill = if (isDark) Color(0xFF211E1B) else Color(0xFFE9E2D4)
  val blockStroke = if (isDark) Color(0xFF2D2824) else Color(0xFFDCD3C4)
  val parkFill = if (isDark) Color(0xFF1D2920) else Color(0xFFDCE9D5)
  val treeFill = if (isDark) Color(0xFF2C4231) else Color(0xFFB5CFA8)
  val localRoadCasing = if (isDark) Color(0xFF3A342E) else Color(0xFFD6CEC0)
  val localRoadFill = if (isDark) Color(0xFF2B2723) else Color(0xFFFFFFFF)
  val arterialCasing = if (isDark) WarmGoldAccent.copy(alpha = 0.55f) else Color(0xFFD6B773)
  val arterialFill = if (isDark) Color(0xFF3B3224) else Color(0xFFF9E2AA)
  val arterialDivider = if (isDark) WarmGoldAccent.copy(alpha = 0.40f) else Color(0xFFD7AE52)
  val crimsonPin = MaterialTheme.colorScheme.primary
  val streetLabelColor = if (isDark) Color(0xFFE5DFD5) else Color(0xFF474038)
  val arterialLabelColor = if (isDark) WarmGoldAccent else Color(0xFF6B4C12)
  val highlightStreetTint = crimsonPin.copy(alpha = if (isDark) 0.45f else 0.30f)

  val streetStyle =
    TextStyle(
      color = streetLabelColor,
      fontSize = 10.sp,
      fontWeight = FontWeight.SemiBold,
    )
  val arterialStyle =
    TextStyle(
      color = arterialLabelColor,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
    )

  Card(
    onClick = onOpenMaps,
    interactionSource = interactionSource,
    modifier =
      Modifier.fillMaxWidth()
        .height(height)
        .bounceOnPress(interactionSource, pressedScale = 0.98f)
        .semantics {
          contentDescription =
            "Mapa ilustrado de San Lorenzo Tepaltitlán. Toca para abrir Mila Toluca en Google Maps"
        }
        .testTag("google_maps_card"),
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
    colors = CardDefaults.cardColors(containerColor = landBg),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(color = landBg)

        // Manzanas urbanas de San Lorenzo Tepaltitlán
        val blocks =
          listOf(
            Triple(Offset(w * 0.20f, h * 0.25f), Size(w * 0.19f, h * 0.16f), false),
            Triple(Offset(w * 0.43f, h * 0.25f), Size(w * 0.18f, h * 0.16f), false),
            Triple(Offset(w * 0.65f, h * 0.25f), Size(w * 0.24f, h * 0.16f), true),
            Triple(Offset(w * 0.20f, h * 0.45f), Size(w * 0.19f, h * 0.17f), false),
            Triple(Offset(w * 0.43f, h * 0.45f), Size(w * 0.18f, h * 0.17f), false),
            Triple(Offset(w * 0.65f, h * 0.45f), Size(w * 0.24f, h * 0.17f), false),
            Triple(Offset(w * 0.20f, h * 0.66f), Size(w * 0.19f, h * 0.20f), false),
            Triple(Offset(w * 0.43f, h * 0.66f), Size(w * 0.18f, h * 0.20f), false),
            Triple(Offset(w * 0.65f, h * 0.66f), Size(w * 0.24f, h * 0.20f), false),
          )

        blocks.forEach { (topLeft, blockSize, isPlaza) ->
          val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())
          drawRoundRect(
            color = if (isPlaza) parkFill else blockFill,
            topLeft = topLeft,
            size = blockSize,
            cornerRadius = corner,
          )
          drawRoundRect(
            color = blockStroke,
            topLeft = topLeft,
            size = blockSize,
            cornerRadius = corner,
            style = Stroke(width = 1.dp.toPx()),
          )
          if (isPlaza) {
            drawCircle(
              color = treeFill,
              radius = 6.dp.toPx(),
              center = Offset(topLeft.x + blockSize.width * 0.28f, topLeft.y + blockSize.height * 0.42f),
            )
            drawCircle(
              color = treeFill,
              radius = 5.dp.toPx(),
              center = Offset(topLeft.x + blockSize.width * 0.68f, topLeft.y + blockSize.height * 0.62f),
            )
          }
        }

        // Vialidades locales (Independencia, Hombres Ilustres, Juárez, Zaragoza)
        val localRoadWidth = 10.dp.toPx()
        val localCasingWidth = 12.dp.toPx()

        val localSegments =
          listOf(
            // Calle Independencia (horizontal central hacia el templo)
            Offset(w * 0.13f, h * 0.64f) to Offset(w * 0.96f, h * 0.64f),
            // Calle Benito Juárez (horizontal paralela media)
            Offset(w * 0.15f, h * 0.43f) to Offset(w * 0.96f, h * 0.43f),
            // Calle Hombres Ilustres (vertical central)
            Offset(w * 0.41f, h * 0.18f) to Offset(w * 0.41f, h * 0.96f),
            // Calle Ignacio Zaragoza (vertical derecha junto a Mila Toluca)
            Offset(w * 0.63f, h * 0.18f) to Offset(w * 0.63f, h * 0.96f),
          )

        localSegments.forEach { (start, end) ->
          drawLine(
            color = localRoadCasing,
            start = start,
            end = end,
            strokeWidth = localCasingWidth,
            cap = StrokeCap.Round,
          )
          drawLine(
            color = localRoadFill,
            start = start,
            end = end,
            strokeWidth = localRoadWidth,
            cap = StrokeCap.Round,
          )
        }

        // Resalte sutil guinda sobre Calle Independencia hasta el No. 76
        drawLine(
          color = highlightStreetTint,
          start = Offset(w * 0.18f, h * 0.64f),
          end = Offset(w * 0.68f, h * 0.64f),
          strokeWidth = 3.dp.toPx(),
          cap = StrokeCap.Round,
        )

        // Vialidad primaria norte: Blvd. J. López Portillo
        val lopezStart = Offset(0f, h * 0.19f)
        val lopezEnd = Offset(w, h * 0.17f)
        drawLine(
          color = arterialCasing,
          start = lopezStart,
          end = lopezEnd,
          strokeWidth = 19.dp.toPx(),
        )
        drawLine(
          color = arterialFill,
          start = lopezStart,
          end = lopezEnd,
          strokeWidth = 15.dp.toPx(),
        )
        drawLine(
          color = arterialDivider,
          start = lopezStart,
          end = lopezEnd,
          strokeWidth = 1.5.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
        )

        // Vialidad primaria oeste: Av. Alfredo del Mazo
        val mazoStart = Offset(w * 0.16f, 0f)
        val mazoEnd = Offset(w * 0.11f, h)
        drawLine(
          color = arterialCasing,
          start = mazoStart,
          end = mazoEnd,
          strokeWidth = 19.dp.toPx(),
        )
        drawLine(
          color = arterialFill,
          start = mazoStart,
          end = mazoEnd,
          strokeWidth = 15.dp.toPx(),
        )
        drawLine(
          color = arterialDivider,
          start = mazoStart,
          end = mazoEnd,
          strokeWidth = 1.5.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
        )

        // Etiquetas reales de la zona de San Lorenzo Tepaltitlán (C.P. 50010)
        val cincoMayoLayout = textMeasurer.measure("Calle 5 de Mayo", style = arterialStyle)
        drawText(
          textLayoutResult = cincoMayoLayout,
          topLeft = Offset(w * 0.28f, h * 0.18f - cincoMayoLayout.size.height / 2f),
        )

        val chihuahuaLayout = textMeasurer.measure("Calle Chihuahua", style = arterialStyle)
        rotate(
          degrees = -87f,
          pivot = Offset(w * 0.132f, h * 0.60f),
        ) {
          drawText(
            textLayoutResult = chihuahuaLayout,
            topLeft =
              Offset(
                w * 0.132f - chihuahuaLayout.size.width / 2f,
                h * 0.60f - chihuahuaLayout.size.height / 2f,
              ),
          )
        }

        val independenciaLayout =
          textMeasurer.measure("Calle Independencia No. 76", style = streetStyle)
        drawText(
          textLayoutResult = independenciaLayout,
          topLeft = Offset(w * 0.22f, h * 0.64f - independenciaLayout.size.height / 2f),
        )

        val sanLorenzoLayout =
          textMeasurer.measure("San Lorenzo Tepaltitlán", style = streetStyle)
        drawText(
          textLayoutResult = sanLorenzoLayout,
          topLeft = Offset(w * 0.62f, h * 0.28f),
        )
        val cpLayout = textMeasurer.measure("C.P. 50010", style = streetStyle)
        drawText(
          textLayoutResult = cpLayout,
          topLeft = Offset(w * 0.68f, h * 0.35f),
        )

        // Ubicación exacta del Pin Guinda: Calle Independencia No. 76
        val pinAnchor = Offset(w * 0.69f, h * 0.60f)

        // Onda pulsante alrededor del pin
        val pulseRadius = (14f + 22f * pulseFactor).dp.toPx()
        val pulseAlpha = (1f - pulseFactor) * 0.38f
        drawCircle(
          color = crimsonPin.copy(alpha = pulseAlpha),
          radius = pulseRadius,
          center = pinAnchor,
        )

        // Sombra suave debajo del pin
        drawOval(
          color = Color.Black.copy(alpha = if (isDark) 0.45f else 0.20f),
          topLeft = Offset(pinAnchor.x - 10.dp.toPx(), pinAnchor.y - 3.dp.toPx()),
          size = Size(20.dp.toPx(), 7.dp.toPx()),
        )

        // Pin guinda vectorial
        val pinHeadY = pinAnchor.y - 22.dp.toPx()
        val pinRadius = 12.dp.toPx()
        val pinPath =
          Path().apply {
            moveTo(pinAnchor.x, pinAnchor.y)
            cubicTo(
              pinAnchor.x - pinRadius * 0.9f, pinAnchor.y - 9.dp.toPx(),
              pinAnchor.x - pinRadius, pinHeadY + 4.dp.toPx(),
              pinAnchor.x - pinRadius, pinHeadY,
            )
            cubicTo(
              pinAnchor.x - pinRadius, pinHeadY - pinRadius * 0.85f,
              pinAnchor.x + pinRadius, pinHeadY - pinRadius * 0.85f,
              pinAnchor.x + pinRadius, pinHeadY,
            )
            cubicTo(
              pinAnchor.x + pinRadius, pinHeadY + 4.dp.toPx(),
              pinAnchor.x + pinRadius * 0.9f, pinAnchor.y - 9.dp.toPx(),
              pinAnchor.x, pinAnchor.y,
            )
            close()
          }
        drawPath(path = pinPath, color = crimsonPin)
        drawPath(
          path = pinPath,
          color = Color.White.copy(alpha = 0.85f),
          style = Stroke(width = 1.6.dp.toPx()),
        )
        drawCircle(
          color = Color.White,
          radius = 4.6.dp.toPx(),
          center = Offset(pinAnchor.x, pinHeadY),
        )
      }

      // Etiqueta flotante destacada del pin: Mila Toluca · Calle Independencia No. 76
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
        shadowElevation = 4.dp,
        modifier =
          Modifier.align(Alignment.TopStart)
            .padding(start = 12.dp, top = 12.dp, end = 64.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Surface(
            modifier = Modifier.size(10.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
          ) {}
          Text(
            text = "Mila Toluca · ${locationConfig.addressLine}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Insignia de abrir en Google Maps en la esquina superior derecha
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 3.dp,
        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.OpenInNew,
            contentDescription = "Abrir en Google Maps",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      // Pastilla inferior invitando a tocar el mapa
      InfoBadgePill(
        text = "San Lorenzo Tepaltitlán, C.P. 50010 • Abrir Maps",
        icon = Icons.Filled.LocationOn,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
      )
    }
  }
}

internal fun buildChurchGoogleMapsUri(
  mapsLinkOrQuery: String,
  isNavigation: Boolean,
): Uri {
  val trimmed = mapsLinkOrQuery.trim()
  val isDefaultLocation =
    trimmed.isBlank() ||
      trimmed.equals(ChurchData.MAPS_QUERY, ignoreCase = true) ||
      trimmed.contains("Independencia", ignoreCase = true)

  return when {
    trimmed.startsWith("geo:") || trimmed.startsWith("http://") || trimmed.startsWith("https://") ->
      Uri.parse(trimmed)
    isNavigation && isDefaultLocation ->
      Uri.parse(DEFAULT_CHURCH_NAV_URI)
    isNavigation ->
      Uri.parse("google.navigation:q=${Uri.encode(trimmed)}")
    isDefaultLocation ->
      Uri.parse(DEFAULT_CHURCH_GEO_URI)
    else ->
      Uri.parse("geo:0,0?q=${Uri.encode(trimmed)}")
  }
}

internal fun buildChurchGoogleMapsWebFallbackUrl(
  mapsLinkOrQuery: String,
  isNavigation: Boolean,
): String {
  val trimmed = mapsLinkOrQuery.trim()
  val isDirectUrl = trimmed.startsWith("http://") || trimmed.startsWith("https://")
  val isDefaultLocation =
    trimmed.isBlank() ||
      trimmed.equals(ChurchData.MAPS_QUERY, ignoreCase = true) ||
      trimmed.contains("Independencia", ignoreCase = true)

  return when {
    isDirectUrl && !isNavigation -> trimmed
    isNavigation && isDefaultLocation -> DEFAULT_CHURCH_WEB_DIR_URL
    isNavigation -> "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(trimmed)}"
    isDefaultLocation -> DEFAULT_CHURCH_WEB_SEARCH_URL
    else -> "https://www.google.com/maps/search/?api=1&query=${Uri.encode(trimmed)}"
  }
}

private fun openGoogleMaps(context: Context, mapsLinkOrQuery: String, isNavigation: Boolean) {
  val trimmed = mapsLinkOrQuery.trim()
  val primaryUri = buildChurchGoogleMapsUri(trimmed, isNavigation)

  val primaryIntent =
    Intent(Intent.ACTION_VIEW, primaryUri).apply {
      setPackage("com.google.android.apps.maps")
    }
  val fallbackWebUrl = buildChurchGoogleMapsWebFallbackUrl(trimmed, isNavigation)
  val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackWebUrl))

  runCatching {
    if (primaryIntent.resolveActivity(context.packageManager) != null) {
      context.startActivity(primaryIntent)
    } else {
      context.startActivity(fallbackIntent)
    }
  }.onFailure {
    runCatching { context.startActivity(fallbackIntent) }
  }
}
