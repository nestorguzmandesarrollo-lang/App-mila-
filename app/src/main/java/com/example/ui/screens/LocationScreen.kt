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
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ChurchData
import com.example.model.LocationConfig
import com.example.ui.components.PageTitleHeader
import com.example.ui.components.bounceOnPress

internal const val OFFICIAL_CHURCH_TITLE = "Iglesia Cristiana Lazos de amor"
internal const val OFFICIAL_CHURCH_ADDRESS =
  "Calle Independencia Nte. 70, Delegación San Lorenzo Tepaltitlán I, C.P. 50010, Toluca, Méx."
internal const val OFFICIAL_ARRIVAL_REFERENCE =
  "A 180m de Vía José López Portillo · Esquina Cda. del Cedro"

internal const val DEFAULT_CHURCH_GEO_URI =
  "geo:0,0?q=Iglesia+Cristiana+Lazos+de+amor"

internal const val DEFAULT_CHURCH_NAV_URI =
  "google.navigation:q=Iglesia+Cristiana+Lazos+de+amor"

internal const val DEFAULT_CHURCH_WEB_SEARCH_URL =
  "https://www.google.com/maps/search/?api=1&query=Iglesia+Cristiana+Lazos+de+amor"

internal const val DEFAULT_CHURCH_WEB_DIR_URL =
  "https://www.google.com/maps/dir/?api=1&destination=Iglesia+Cristiana+Lazos+de+amor"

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

  val displayAddress =
    remember(locationConfig) {
      if (locationConfig.addressLine.contains("Independencia", ignoreCase = true)) {
        OFFICIAL_CHURCH_ADDRESS
      } else {
        locationConfig.fullAddress
      }
    }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    val horizontalPadding = if (maxWidth < 380.dp) 18.dp else 24.dp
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
        eyebrow = "Ficha oficial • San Lorenzo Tepaltitlán",
        modifier = Modifier.testTag("location_header"),
      )

      Spacer(modifier = Modifier.height(18.dp))

      // Tarjeta oficial minimalista y elegante (marfil cálido en modo día / carbón en modo noche)
      OfficialLocationCard(
        addressText = displayAddress,
        onCopyAddress = {
          clipboardManager.setText(AnnotatedString(displayAddress))
          onShowMessage("Dirección copiada al portapapeles")
        },
        onOpenMaps = {
          openGoogleMaps(context, locationConfig.mapsLinkOrQuery, isNavigation = false)
        },
        onOpenDirections = {
          openGoogleMaps(context, locationConfig.mapsLinkOrQuery, isNavigation = true)
        },
        onShareWhatsApp = {
          shareLocationViaWhatsApp(
            context = context,
            addressText = displayAddress,
            mapsLinkOrQuery = locationConfig.mapsLinkOrQuery,
          )
        },
        useRowActions = useRowActions,
      )

      Spacer(modifier = Modifier.height(20.dp))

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
private fun OfficialLocationCard(
  addressText: String,
  onCopyAddress: () -> Unit,
  onOpenMaps: () -> Unit,
  onOpenDirections: () -> Unit,
  onShareWhatsApp: () -> Unit,
  useRowActions: Boolean,
) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag("location_address_card"),
    shape = RoundedCornerShape(24.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Pin guinda animado suavemente
      AnimatedGuindaLocationPin()

      Spacer(modifier = Modifier.height(14.dp))

      // Distintivo de ubicación verificada
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Verified,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "Ubicación oficial en Google Maps",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Text(
        text = OFFICIAL_CHURCH_TITLE,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Dirección oficial con botón de copiar
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = addressText,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.background,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          IconButton(
            onClick = onCopyAddress,
            modifier = Modifier.size(48.dp).testTag("copy_address_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.ContentCopy,
              contentDescription = "Copiar dirección",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Referencias de llegada
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.NearMe,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = OFFICIAL_ARRIVAL_REFERENCE,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
          )
        }
      }

      Spacer(modifier = Modifier.height(20.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
      Spacer(modifier = Modifier.height(18.dp))

      if (useRowActions) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OpenMapsButton(
            onClick = onOpenMaps,
            modifier = Modifier.weight(1f),
          )
          DirectionsButton(
            onClick = onOpenDirections,
            modifier = Modifier.weight(1f),
          )
        }
      } else {
        OpenMapsButton(
          onClick = onOpenMaps,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        DirectionsButton(
          onClick = onOpenDirections,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      ShareWhatsAppButton(
        onClick = onShareWhatsApp,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun AnimatedGuindaLocationPin() {
  val transition = rememberInfiniteTransition(label = "guinda_pin_animation")
  val floatY by
    transition.animateFloat(
      initialValue = -4f,
      targetValue = 2f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pin_float_y",
    )
  val haloScale by
    transition.animateFloat(
      initialValue = 0.92f,
      targetValue = 1.18f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pin_halo_scale",
    )
  val haloAlpha by
    transition.animateFloat(
      initialValue = 0.24f,
      targetValue = 0.06f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pin_halo_alpha",
    )
  val shadowScale by
    transition.animateFloat(
      initialValue = 0.78f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pin_shadow_scale",
    )

  Box(
    modifier = Modifier.size(84.dp).testTag("animated_guinda_pin"),
    contentAlignment = Alignment.Center,
  ) {
    // Halo pulsante guinda suave
    Box(
      modifier =
        Modifier.size(72.dp)
          .scale(haloScale)
          .background(
            color = MaterialTheme.colorScheme.primary.copy(alpha = haloAlpha),
            shape = CircleShape,
          ),
    )

    // Sombra sutil debajo del pin
    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .padding(bottom = 10.dp)
          .size(width = 26.dp, height = 7.dp)
          .scale(shadowScale)
          .background(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
            shape = CircleShape,
          ),
    )

    // Pin guinda flotando suavemente
    Surface(
      modifier = Modifier.offset(y = floatY.dp).size(54.dp),
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      shadowElevation = 6.dp,
      border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Filled.LocationOn,
          contentDescription = "Pin de ubicación oficial de Lazos de amor",
          modifier = Modifier.size(30.dp),
        )
      }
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
        .defaultMinSize(minHeight = 52.dp)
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
        .defaultMinSize(minHeight = 52.dp)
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
private fun ShareWhatsAppButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  FilledTonalButton(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier =
      modifier
        .defaultMinSize(minHeight = 50.dp)
        .bounceOnPress(interactionSource)
        .testTag("share_whatsapp_location_button"),
    shape = RoundedCornerShape(14.dp),
  ) {
    Icon(
      imageVector = Icons.Filled.Share,
      contentDescription = null,
      modifier = Modifier.size(19.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = "Compartir ubicación por WhatsApp",
      style = MaterialTheme.typography.labelLarge,
    )
  }
}

internal fun buildChurchGoogleMapsUri(
  mapsLinkOrQuery: String,
  isNavigation: Boolean,
): Uri {
  val trimmed = mapsLinkOrQuery.trim()
  val isDirectMapsUrl =
    trimmed.startsWith("geo:") ||
      trimmed.startsWith("http://") ||
      trimmed.startsWith("https://")
  val isDefaultLocation =
    trimmed.isBlank() ||
      trimmed.equals(ChurchData.MAPS_QUERY, ignoreCase = true) ||
      trimmed.contains("Independencia", ignoreCase = true) ||
      trimmed.contains("Lazos de Amor", ignoreCase = true)

  return when {
    isDirectMapsUrl -> Uri.parse(trimmed)
    isNavigation && isDefaultLocation -> Uri.parse(DEFAULT_CHURCH_NAV_URI)
    isNavigation -> Uri.parse("google.navigation:q=${Uri.encode(trimmed)}")
    isDefaultLocation -> Uri.parse(DEFAULT_CHURCH_GEO_URI)
    else -> Uri.parse("geo:0,0?q=${Uri.encode(trimmed)}")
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
      trimmed.contains("Independencia", ignoreCase = true) ||
      trimmed.contains("Lazos de Amor", ignoreCase = true)

  return when {
    isDirectUrl -> trimmed
    isNavigation && isDefaultLocation -> DEFAULT_CHURCH_WEB_DIR_URL
    isNavigation -> "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(trimmed)}"
    isDefaultLocation -> DEFAULT_CHURCH_WEB_SEARCH_URL
    else -> "https://www.google.com/maps/search/?api=1&query=${Uri.encode(trimmed)}"
  }
}

internal fun buildWhatsAppLocationShareText(
  addressText: String,
  mapsLinkOrQuery: String,
): String {
  val shareUrl = buildChurchGoogleMapsWebFallbackUrl(mapsLinkOrQuery, isNavigation = false)
  return buildString {
    appendLine(OFFICIAL_CHURCH_TITLE)
    appendLine(addressText)
    appendLine("Referencia: $OFFICIAL_ARRIVAL_REFERENCE")
    append("Ver en Google Maps: $shareUrl")
  }
}

private fun openGoogleMaps(context: Context, mapsLinkOrQuery: String, isNavigation: Boolean) {
  val trimmed = mapsLinkOrQuery.trim()
  val primaryUri = buildChurchGoogleMapsUri(trimmed, isNavigation)
  val fallbackGeoUri = Uri.parse(DEFAULT_CHURCH_GEO_URI)
  val fallbackWebUrl = buildChurchGoogleMapsWebFallbackUrl(trimmed, isNavigation)

  val mapsPackageIntent =
    Intent(Intent.ACTION_VIEW, primaryUri).apply {
      setPackage("com.google.android.apps.maps")
    }
  val genericPrimaryIntent = Intent(Intent.ACTION_VIEW, primaryUri)
  val geoBackupIntent = Intent(Intent.ACTION_VIEW, fallbackGeoUri)
  val webFallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackWebUrl))

  runCatching {
    when {
      mapsPackageIntent.resolveActivity(context.packageManager) != null ->
        context.startActivity(mapsPackageIntent)
      genericPrimaryIntent.resolveActivity(context.packageManager) != null ->
        context.startActivity(genericPrimaryIntent)
      geoBackupIntent.resolveActivity(context.packageManager) != null ->
        context.startActivity(geoBackupIntent)
      else ->
        context.startActivity(webFallbackIntent)
    }
  }.onFailure {
    runCatching { context.startActivity(webFallbackIntent) }
  }
}

private fun shareLocationViaWhatsApp(
  context: Context,
  addressText: String,
  mapsLinkOrQuery: String,
) {
  val message = buildWhatsAppLocationShareText(addressText, mapsLinkOrQuery)
  val whatsAppIntent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, message)
      setPackage("com.whatsapp")
    }
  val whatsAppBusinessIntent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, message)
      setPackage("com.whatsapp.w4b")
    }
  val chooserIntent =
    Intent.createChooser(
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
      },
      "Compartir ubicación de Lazos de amor",
    )

  runCatching {
    when {
      whatsAppIntent.resolveActivity(context.packageManager) != null ->
        context.startActivity(whatsAppIntent)
      whatsAppBusinessIntent.resolveActivity(context.packageManager) != null ->
        context.startActivity(whatsAppBusinessIntent)
      else ->
        context.startActivity(chooserIntent)
    }
  }.onFailure {
    runCatching { context.startActivity(chooserIntent) }
  }
}
