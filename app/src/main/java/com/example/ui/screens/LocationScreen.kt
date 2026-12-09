package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.toArgb
import java.util.Locale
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.LocationConfig
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader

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
    val mapHeight = if (maxHeight < 660.dp) 220.dp else 268.dp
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
        eyebrow = "Mapa Interactivo y Dirección",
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
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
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

      OpenStreetMapEmbedCard(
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

      Card(
        onClick = onOpenCasasDePaz,
        modifier = Modifier.fillMaxWidth().testTag("casa_de_paz_location_card"),
        shape = RoundedCornerShape(18.dp),
        colors =
          CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
          ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
  Button(
    onClick = onClick,
    modifier = modifier.height(52.dp).testTag("open_google_maps_button"),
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
  OutlinedButton(
    onClick = onClick,
    modifier = modifier.height(52.dp).testTag("directions_button"),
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

internal data class MapCoordinates(val latitude: Double, val longitude: Double)

internal fun resolveCoordinatesForLocation(queryOrUrl: String): MapCoordinates {
  // Calle Independencia No. 76, San Lorenzo Tepaltitlán, Toluca, Estado de México
  val defaultCoords = MapCoordinates(19.316865, -99.626047)
  val coordMatch =
    Regex("""(-?\d{1,2}\.\d{3,})\s*,\s*(-?\d{1,3}\.\d{3,})""").find(queryOrUrl)
  if (coordMatch != null) {
    val lat = coordMatch.groupValues[1].toDoubleOrNull()
    val lon = coordMatch.groupValues[2].toDoubleOrNull()
    if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
      return MapCoordinates(lat, lon)
    }
  }
  return defaultCoords
}

internal fun buildOpenStreetMapEmbedUrl(coords: MapCoordinates): String {
  val deltaLon = 0.0045
  val deltaLat = 0.0032
  val minLon = coords.longitude - deltaLon
  val minLat = coords.latitude - deltaLat
  val maxLon = coords.longitude + deltaLon
  val maxLat = coords.latitude + deltaLat
  return String.format(
    Locale.US,
    "https://www.openstreetmap.org/export/embed.html?bbox=%.6f,%.6f,%.6f,%.6f&layer=mapnik&marker=%.6f,%.6f",
    minLon,
    minLat,
    maxLon,
    maxLat,
    coords.latitude,
    coords.longitude,
  )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun OpenStreetMapEmbedCard(
  locationConfig: LocationConfig,
  height: Dp,
  onOpenMaps: () -> Unit,
) {
  var isLoading by remember { mutableStateOf(true) }
  var hasError by remember { mutableStateOf(false) }
  var reloadTrigger by remember { mutableIntStateOf(0) }
  var lastAppliedTrigger by remember { mutableIntStateOf(0) }

  val surfaceArgb = MaterialTheme.colorScheme.surface.toArgb()
  val queryOrUrl = locationConfig.mapsLinkOrQuery.trim()
  val embedUrl =
    remember(queryOrUrl) {
      val coords = resolveCoordinatesForLocation(queryOrUrl)
      buildOpenStreetMapEmbedUrl(coords)
    }

  Card(
    modifier = Modifier.fillMaxWidth().height(height).testTag("google_maps_card"),
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (!hasError) {
        AndroidView(
          factory = { ctx ->
            WebView(ctx).apply {
              setBackgroundColor(surfaceArgb)
              settings.javaScriptEnabled = true
              settings.domStorageEnabled = true
              settings.loadWithOverviewMode = true
              settings.useWideViewPort = true
              settings.setSupportZoom(true)
              settings.builtInZoomControls = true
              settings.displayZoomControls = false
              settings.userAgentString = "${settings.userAgentString} MilaToluca/1.0"
              webViewClient =
                object : WebViewClient() {
                  override fun onPageFinished(view: WebView?, url: String?) {
                    isLoading = false
                  }

                  override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                  ) {
                    if (request?.isForMainFrame == true) {
                      isLoading = false
                      hasError = true
                    }
                  }

                  override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?,
                  ) {
                    if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) {
                      isLoading = false
                      hasError = true
                    }
                  }

                  override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                  ): Boolean {
                    val url = request?.url?.toString().orEmpty()
                    return if (url.startsWith("https://www.openstreetmap.org/export/embed.html")) {
                      false
                    } else {
                      onOpenMaps()
                      true
                    }
                  }
                }
              loadUrl(embedUrl)
            }
          },
          update = { webView ->
            webView.setBackgroundColor(surfaceArgb)
            if (webView.url != embedUrl || reloadTrigger != lastAppliedTrigger) {
              lastAppliedTrigger = reloadTrigger
              webView.loadUrl(embedUrl)
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
      }

      if (isLoading && !hasError) {
        Box(
          modifier =
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(32.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "Cargando mapa de OpenStreetMap…",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (hasError) {
        OfflineStyledMapFallback(
          addressLine = locationConfig.addressLine,
          neighborhood = locationConfig.neighborhood,
          onRetry = {
            hasError = false
            isLoading = true
            reloadTrigger++
          },
        )
      }

      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 3.dp,
        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
      ) {
        IconButton(
          onClick = {
            hasError = false
            isLoading = true
            reloadTrigger++
          },
          modifier = Modifier.size(48.dp).testTag("osm_recenter_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = "Centrar y recargar mapa",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      InfoBadgePill(
        text = "${locationConfig.addressLine} • ${locationConfig.neighborhood}",
        icon = Icons.Filled.LocationOn,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
      )
    }
  }
}

@Composable
private fun OfflineStyledMapFallback(
  addressLine: String,
  neighborhood: String,
  onRetry: () -> Unit,
) {
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
  val roadColor = MaterialTheme.colorScheme.surface
  val primaryColor = MaterialTheme.colorScheme.primary

  Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val step = size.width / 8f
      var x = step
      while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2f)
        x += step
      }
      var y = step
      while (y < size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
        y += step
      }
      drawLine(
        color = roadColor,
        start = Offset(0f, size.height * 0.58f),
        end = Offset(size.width, size.height * 0.42f),
        strokeWidth = 18f,
      )
      drawLine(
        color = primaryColor.copy(alpha = 0.25f),
        start = Offset(0f, size.height * 0.58f),
        end = Offset(size.width, size.height * 0.42f),
        strokeWidth = 4f,
      )
    }

    Column(
      modifier = Modifier.align(Alignment.Center).padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        modifier = Modifier.size(50.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 6.dp,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            modifier = Modifier.size(26.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = addressLine,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = neighborhood,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      TextButton(onClick = onRetry) {
        Icon(
          imageVector = Icons.Filled.Refresh,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Reintentar vista de mapa")
      }
    }
  }
}

private fun openGoogleMaps(context: Context, mapsLinkOrQuery: String, isNavigation: Boolean) {
  val trimmed = mapsLinkOrQuery.trim()
  val isDirectUrl = trimmed.startsWith("http://") || trimmed.startsWith("https://")
  val encodedQuery = Uri.encode(trimmed)

  val primaryUri =
    when {
      isDirectUrl && !isNavigation -> Uri.parse(trimmed)
      isNavigation -> Uri.parse("google.navigation:q=$encodedQuery")
      else -> Uri.parse("geo:0,0?q=$encodedQuery")
    }
  val primaryIntent = Intent(Intent.ACTION_VIEW, primaryUri).apply {
    setPackage("com.google.android.apps.maps")
  }
  val fallbackWebUrl =
    when {
      isDirectUrl && !isNavigation -> trimmed
      isNavigation -> "https://www.google.com/maps/dir/?api=1&destination=$encodedQuery"
      else -> "https://www.google.com/maps/search/?api=1&query=$encodedQuery"
    }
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
