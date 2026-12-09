package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Reproductor incrustado 16:9 con WebView para YouTube y Facebook Live,
 * soporte de pantalla completa vía WebChromeClient y botón de respaldo externo.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VideoPlayerEmbed(
  urlEmbed: String,
  urlOriginal: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isPageLoading by remember(urlEmbed) { mutableStateOf(true) }
  var fullscreenView by remember { mutableStateOf<View?>(null) }
  var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

  val webView = remember {
    WebView(context).apply {
      setBackgroundColor(AndroidColor.BLACK)
      layoutParams =
        ViewGroup.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT,
        )
      settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        mediaPlaybackRequiresUserGesture = false
        loadWithOverviewMode = true
        useWideViewPort = true
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
      }
      webViewClient =
        object : WebViewClient() {
          override fun onPageFinished(view: WebView?, url: String?) {
            isPageLoading = false
          }

          override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?,
          ): Boolean {
            val targetUrl = request?.url?.toString().orEmpty()
            if (targetUrl.isBlank()) return false
            val host = request?.url?.host?.lowercase().orEmpty()
            val isEmbeddedHost =
              "youtube.com" in host ||
                "youtube-nocookie.com" in host ||
                "googlevideo.com" in host ||
                "facebook.com" in host ||
                "fbcdn.net" in host
            if (isEmbeddedHost) {
              return false
            }
            runCatching {
              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
            }
            return true
          }
        }
      webChromeClient =
        object : WebChromeClient() {
          override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
            if (fullscreenView != null) {
              callback?.onCustomViewHidden()
              return
            }
            fullscreenView = view
            fullscreenCallback = callback
          }

          override fun onHideCustomView() {
            fullscreenView = null
            fullscreenCallback?.onCustomViewHidden()
            fullscreenCallback = null
          }
        }
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      fullscreenCallback?.onCustomViewHidden()
      fullscreenView = null
      fullscreenCallback = null
      webView.stopLoading()
      webView.destroy()
    }
  }

  Column(modifier = modifier.fillMaxWidth()) {
    Surface(
      modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
      shape = RoundedCornerShape(16.dp),
      color = Color(0xFF141414),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))) {
        if (urlEmbed.isNotBlank()) {
          AndroidView(
            factory = { webView },
            update = { view ->
              if (view.tag != urlEmbed) {
                isPageLoading = true
                view.tag = urlEmbed
                view.loadUrl(urlEmbed)
              }
            },
            modifier = Modifier.fillMaxSize().testTag("video_player_webview"),
          )
        } else {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
              text = "Video disponible en enlace externo",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White,
            )
          }
        }

        if (isPageLoading && urlEmbed.isNotBlank()) {
          Box(
            modifier = Modifier.fillMaxSize().background(Color(0x66000000)),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(32.dp),
            )
          }
        }
      }
    }

    val externalUrl = urlOriginal.ifBlank { urlEmbed }
    if (externalUrl.isNotBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(
          onClick = {
            runCatching {
              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalUrl)))
            }
          },
          modifier = Modifier.testTag("video_open_external_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Abrir en app externa",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }

  val activeFullscreenView = fullscreenView
  if (activeFullscreenView != null) {
    Dialog(
      onDismissRequest = {
        fullscreenCallback?.onCustomViewHidden()
        fullscreenView = null
        fullscreenCallback = null
      },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
          factory = { ctx ->
            FrameLayout(ctx).apply {
              (activeFullscreenView.parent as? ViewGroup)?.removeView(activeFullscreenView)
              addView(
                activeFullscreenView,
                FrameLayout.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT,
                  ViewGroup.LayoutParams.MATCH_PARENT,
                ),
              )
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
        IconButton(
          onClick = {
            fullscreenCallback?.onCustomViewHidden()
            fullscreenView = null
            fullscreenCallback = null
          },
          modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Salir de pantalla completa",
            tint = Color.White,
          )
        }
      }
    }
  }
}
