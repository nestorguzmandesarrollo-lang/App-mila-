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
import com.example.model.extraerIdYoutube
import com.example.model.isDirectAudioStreamUrl

/**
 * Reproductor incrustado 16:9 con WebView para YouTube (youtube-nocookie.com), Facebook Live
 * y audio, soporte de pantalla completa vía WebChromeClient y liberación segura en onRelease.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VideoPlayerEmbed(
  urlEmbed: String,
  urlOriginal: String,
  modifier: Modifier = Modifier,
  showExternalLink: Boolean = true,
) {
  val context = LocalContext.current
  val resolvedEmbed =
    remember(urlEmbed, urlOriginal) {
      val ytId = extraerIdYoutube(urlOriginal) ?: extraerIdYoutube(urlEmbed)
      if (!ytId.isNullOrBlank()) {
        val autoplay = if ("autoplay=0" in urlEmbed) 0 else 1
        "https://www.youtube-nocookie.com/embed/$ytId?autoplay=$autoplay&rel=0"
      } else {
        urlEmbed
      }
    }
  var isPageLoading by remember(resolvedEmbed) { mutableStateOf(true) }
  var fullscreenView by remember { mutableStateOf<View?>(null) }
  var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
  var isWebViewReleased by remember { mutableStateOf(false) }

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
            if (targetUrl.equals("about:blank", ignoreCase = true)) return false
            val host = request?.url?.host?.lowercase().orEmpty()
            val isEmbeddedHost =
              "youtube.com" in host ||
                "youtube-nocookie.com" in host ||
                "googlevideo.com" in host ||
                "ytimg.com" in host ||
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

  val releaseWebViewSafely = remember(webView) {
    { view: WebView ->
      fullscreenCallback?.onCustomViewHidden()
      fullscreenView = null
      fullscreenCallback = null
      if (!isWebViewReleased) {
        isWebViewReleased = true
        runCatching {
          view.onPause()
          view.stopLoading()
          view.loadUrl("about:blank")
          view.clearHistory()
          view.removeAllViews()
          view.destroy()
        }
      }
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      releaseWebViewSafely(webView)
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
        if (resolvedEmbed.isNotBlank()) {
          AndroidView(
            factory = {
              webView.apply { onResume() }
            },
            update = { view ->
              if (view.tag != resolvedEmbed) {
                isPageLoading = true
                view.tag = resolvedEmbed
                if (isDirectAudioStreamUrl(resolvedEmbed)) {
                  val escaped = resolvedEmbed.replace("\"", "&quot;")
                  val audioHtml =
                    """
                    <!DOCTYPE html>
                    <html>
                    <body style="margin:0;background:#141414;display:flex;align-items:center;justify-content:center;height:100vh;">
                      <audio controls autoplay style="width:92%;">
                        <source src="$escaped" />
                      </audio>
                    </body>
                    </html>
                    """.trimIndent()
                  view.loadDataWithBaseURL(null, audioHtml, "text/html", "utf-8", null)
                } else {
                  view.loadUrl(resolvedEmbed)
                }
              }
            },
            onRelease = { view ->
              releaseWebViewSafely(view)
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

        if (isPageLoading && resolvedEmbed.isNotBlank()) {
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

    val externalUrl = urlOriginal.ifBlank { resolvedEmbed }
    if (showExternalLink && externalUrl.isNotBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      val externalLabel =
        when {
          extraerIdYoutube(externalUrl) != null -> "Abrir en YouTube"
          "facebook.com" in externalUrl.lowercase() || "fb.watch" in externalUrl.lowercase() ->
            "Abrir en Facebook"
          else -> "Abrir en app externa"
        }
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
            text = externalLabel,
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
