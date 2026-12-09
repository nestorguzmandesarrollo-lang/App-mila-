package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.ChurchData
import com.example.ui.components.PageTitleHeader

@Composable
fun LocationScreen(
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current
  val scrollState = rememberScrollState()

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 620.dp)
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
      PageTitleHeader(
        title = "Ubicación",
        eyebrow = "Google Maps y Dirección",
        modifier = Modifier.testTag("location_header"),
      )

      Spacer(modifier = Modifier.height(18.dp))

      // Primary Address Card
      Card(
        modifier = Modifier.fillMaxWidth().testTag("location_address_card"),
        shape = RoundedCornerShape(20.dp),
        colors =
          CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onBackground,
          ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
              text = ChurchData.ADDRESS_DISPLAY,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = ChurchData.NEIGHBORHOOD_DISPLAY,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Toluca, Estado de México",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          IconButton(
            onClick = {
              clipboardManager.setText(AnnotatedString(ChurchData.FULL_ADDRESS))
              onShowMessage("Dirección copiada al portapapeles")
            },
            modifier = Modifier.testTag("copy_address_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.ContentCopy,
              contentDescription = "Copiar dirección",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Embedded Google Maps Preview
      GoogleMapsEmbedCard(
        onOpenMaps = { openGoogleMaps(context, isNavigation = false) },
      )

      Spacer(modifier = Modifier.height(18.dp))

      // Action Buttons
      Button(
        onClick = { openGoogleMaps(context, isNavigation = false) },
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("open_google_maps_button"),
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
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "Abrir en Google Maps",
          style = MaterialTheme.typography.labelLarge,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedButton(
        onClick = { openGoogleMaps(context, isNavigation = true) },
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("directions_button"),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
      ) {
        Icon(
          imageVector = Icons.Filled.Directions,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "Cómo llegar (Indicaciones)",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      // Secondary note for Monday Casa de Paz location
      Card(
        modifier = Modifier.fillMaxWidth().testTag("casa_de_paz_location_card"),
        shape = RoundedCornerShape(16.dp),
        colors =
          CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
          ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
              text = "Casa de Paz (Lunes 7:00 p. m.)",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "San Lorenzo Tepaltitlán 125",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun GoogleMapsEmbedCard(
  onOpenMaps: () -> Unit,
) {
  var isLoading by remember { mutableStateOf(true) }
  var hasError by remember { mutableStateOf(false) }
  var reloadTrigger by remember { mutableIntStateOf(0) }

  val encodedQuery = Uri.encode(ChurchData.MAPS_QUERY)
  val embedUrl = "https://maps.google.com/maps?q=$encodedQuery&t=&z=16&ie=UTF8&iwloc=&output=embed"

  Card(
    modifier = Modifier.fillMaxWidth().height(270.dp).testTag("google_maps_card"),
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (!hasError) {
        AndroidView(
          factory = { ctx ->
            WebView(ctx).apply {
              settings.javaScriptEnabled = true
              settings.domStorageEnabled = true
              settings.loadWithOverviewMode = true
              settings.useWideViewPort = true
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

                  override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                  ): Boolean {
                    val url = request?.url?.toString().orEmpty()
                    return if (url.startsWith("https://maps.google.com/maps") && url.contains("output=embed")) {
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
            if (reloadTrigger > 0 && webView.url != embedUrl) {
              webView.loadUrl(embedUrl)
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
      }

      if (isLoading && !hasError) {
        Box(
          modifier =
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(32.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "Cargando mapa de Google Maps…",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (hasError) {
        OfflineStyledMapFallback(
          onRetry = {
            hasError = false
            isLoading = true
            reloadTrigger++
          },
        )
      }
    }
  }
}

@Composable
private fun OfflineStyledMapFallback(onRetry: () -> Unit) {
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
  val roadColor = Color.White
  val primaryColor = MaterialTheme.colorScheme.primary

  Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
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
      // Main street representation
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
        modifier = Modifier.size(52.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 6.dp,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            modifier = Modifier.size(28.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = ChurchData.ADDRESS_DISPLAY,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = ChurchData.NEIGHBORHOOD_DISPLAY,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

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

private fun openGoogleMaps(context: Context, isNavigation: Boolean) {
  val encodedQuery = Uri.encode(ChurchData.MAPS_QUERY)
  val primaryUri =
    if (isNavigation) {
      Uri.parse("google.navigation:q=$encodedQuery")
    } else {
      Uri.parse("geo:0,0?q=$encodedQuery")
    }
  val primaryIntent = Intent(Intent.ACTION_VIEW, primaryUri).apply {
    setPackage("com.google.android.apps.maps")
  }
  val fallbackWebUrl =
    if (isNavigation) {
      "https://www.google.com/maps/dir/?api=1&destination=$encodedQuery"
    } else {
      "https://www.google.com/maps/search/?api=1&query=$encodedQuery"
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
