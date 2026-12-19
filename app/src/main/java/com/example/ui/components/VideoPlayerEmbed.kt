package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.extractCleanYouTubeId
import com.example.model.isDirectAudioStreamUrl
import com.example.ui.theme.PureWhite
import com.example.ui.theme.YouTubeActionRed
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.FullscreenListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

private const val MOBILE_CHROME_USER_AGENT =
  "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.6478.122 Mobile Safari/537.36"

fun buildYouTubeWatchUrl(videoId: String): String {
  val cleanId = extractCleanYouTubeId(videoId)
  return if (cleanId.isNotEmpty()) "https://www.youtube.com/watch?v=$cleanId" else ""
}

fun shouldFallbackToExternalYouTubeApp(error: PlayerConstants.PlayerError): Boolean =
  error == PlayerConstants.PlayerError.VIDEO_NOT_PLAYABLE_IN_EMBEDDED_PLAYER

fun isYouTubeStateStalled(state: PlayerConstants.PlayerState): Boolean =
  state == PlayerConstants.PlayerState.UNKNOWN ||
    state == PlayerConstants.PlayerState.BUFFERING ||
    state == PlayerConstants.PlayerState.UNSTARTED

private fun findNestedWebView(root: View): WebView? {
  if (root is WebView) return root
  if (root is ViewGroup) {
    for (i in 0 until root.childCount) {
      val found = findNestedWebView(root.getChildAt(i))
      if (found != null) return found
    }
  }
  return null
}

private fun attachRenderCrashGuardToWebView(
  webView: WebView,
  onRendererProcessCrashed: () -> Unit,
) {
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    runCatching {
      webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
    }
  }

  val existingClient =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      runCatching { webView.webViewClient }.getOrNull()
    } else {
      null
    }
  val delegateClient =
    existingClient?.takeIf { it.javaClass != WebViewClient::class.java }

  webView.webViewClient =
    object : WebViewClient() {
      override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        if (delegateClient != null) {
          delegateClient.onPageStarted(view, url, favicon)
        } else {
          super.onPageStarted(view, url, favicon)
        }
      }

      override fun onPageFinished(view: WebView?, url: String?) {
        if (delegateClient != null) {
          delegateClient.onPageFinished(view, url)
        } else {
          super.onPageFinished(view, url)
        }
      }

      override fun shouldOverrideUrlLoading(
        view: WebView?,
        request: WebResourceRequest?,
      ): Boolean =
        delegateClient?.shouldOverrideUrlLoading(view, request)
          ?: super.shouldOverrideUrlLoading(view, request)

      override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest?,
      ): WebResourceResponse? =
        delegateClient?.shouldInterceptRequest(view, request)
          ?: super.shouldInterceptRequest(view, request)

      override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?,
      ) {
        if (delegateClient != null) {
          delegateClient.onReceivedError(view, request, error)
        } else {
          super.onReceivedError(view, request, error)
        }
      }

      override fun onRenderProcessGone(
        view: WebView?,
        detail: RenderProcessGoneDetail?,
      ): Boolean {
        onRendererProcessCrashed()
        return true
      }
    }
}

/**
 * Reproductor incrustado 16:9:
 * - Para YouTube utiliza la librería nativa oficial `YouTubePlayerView` 13.0.0
 *   (`com.pierfrancescosoffritti.androidyoutubeplayer:core`) enlazada al `LifecycleOwner`
 *   con `IFramePlayerOptions`, protección ante caída del proceso de renderizado Chromium
 *   (`onRenderProcessGone`) con recuperación en la app, reproducción directa dentro de la app
 *   (incluyendo pantalla completa) y respaldo externo únicamente cuando YouTube reporta
 *   `VIDEO_NOT_PLAYABLE_IN_EMBEDDED_PLAYER`.
 * - Para Facebook Live y otros enlaces incrustables conserva el WebView seguro con soporte de
 *   pantalla completa y manejo de `onRenderProcessGone`.
 */
@Composable
fun VideoPlayerEmbed(
  urlEmbed: String,
  urlOriginal: String,
  modifier: Modifier = Modifier,
  showExternalLink: Boolean = true,
) {
  val cleanYoutubeId =
    remember(urlEmbed, urlOriginal) {
      extractCleanYouTubeId(urlOriginal).ifEmpty { extractCleanYouTubeId(urlEmbed) }
    }
  val autoplayEnabled = remember(urlEmbed) { "autoplay=0" !in urlEmbed }

  if (cleanYoutubeId.isNotEmpty()) {
    NativeYouTubePlayerEmbed(
      rawVideoId = cleanYoutubeId,
      autoplay = autoplayEnabled,
      showExternalLink = showExternalLink,
      modifier = modifier,
    )
  } else {
    WebViewFallbackEmbed(
      urlEmbed = urlEmbed,
      urlOriginal = urlOriginal,
      showExternalLink = showExternalLink,
      modifier = modifier,
    )
  }
}

@Composable
private fun NativeYouTubePlayerEmbed(
  rawVideoId: String,
  autoplay: Boolean,
  showExternalLink: Boolean,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val cleanId = remember(rawVideoId) { extractCleanYouTubeId(rawVideoId) }
  val watchUrl = remember(cleanId) { buildYouTubeWatchUrl(cleanId) }

  var retrySessionKey by remember(cleanId) { mutableIntStateOf(0) }
  var isEmbedRestricted by remember(cleanId, retrySessionKey) { mutableStateOf(false) }
  var hasRendererCrashed by remember(cleanId, retrySessionKey) { mutableStateOf(false) }
  var activeYouTubePlayer by remember(cleanId, retrySessionKey) { mutableStateOf<YouTubePlayer?>(null) }
  var lastLoadedVideoId by remember(cleanId, retrySessionKey) { mutableStateOf<String?>(null) }
  var playerViewRef by remember(cleanId, retrySessionKey) { mutableStateOf<YouTubePlayerView?>(null) }
  var isReleased by remember(cleanId, retrySessionKey) { mutableStateOf(false) }
  var fullscreenYouTubeView by remember(cleanId, retrySessionKey) { mutableStateOf<View?>(null) }
  var exitYouTubeFullscreen by remember(cleanId, retrySessionKey) { mutableStateOf<(() -> Unit)?>(null) }

  val openInYouTubeApp: () -> Unit = remember(watchUrl, context) {
    {
      if (watchUrl.isNotBlank()) {
        runCatching {
          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl)))
        }
      }
    }
  }

  val releasePlayerSafely: (YouTubePlayerView?, Boolean) -> Unit =
    remember(lifecycleOwner, cleanId, retrySessionKey) {
      { view, fromRendererCrash ->
        fullscreenYouTubeView = null
        exitYouTubeFullscreen = null
        if (view != null && !isReleased) {
          isReleased = true
          runCatching { activeYouTubePlayer?.pause() }
          runCatching { lifecycleOwner.lifecycle.removeObserver(view) }
          runCatching {
            findNestedWebView(view)?.let { nestedWebView ->
              nestedWebView.onPause()
              nestedWebView.stopLoading()
              if (!fromRendererCrash) {
                nestedWebView.loadUrl("about:blank")
              }
            }
          }
          runCatching { (view.parent as? ViewGroup)?.removeView(view) }
          runCatching { view.release() }
          if (playerViewRef === view) {
            playerViewRef = null
          }
          activeYouTubePlayer = null
        }
      }
    }

  DisposableEffect(lifecycleOwner, cleanId, retrySessionKey) {
    onDispose {
      releasePlayerSafely(playerViewRef, false)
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
        if (!isEmbedRestricted && !hasRendererCrashed && cleanId.isNotEmpty()) {
          androidx.compose.runtime.key(cleanId, retrySessionKey) {
            AndroidView(
              factory = { ctx ->
                YouTubePlayerView(ctx).apply {
                  layoutParams =
                    ViewGroup.LayoutParams(
                      ViewGroup.LayoutParams.MATCH_PARENT,
                      ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                  enableAutomaticInitialization = false
                  lifecycleOwner.lifecycle.addObserver(this)
                  playerViewRef = this

                  addFullscreenListener(
                    object : FullscreenListener {
                      override fun onEnterFullscreen(
                        fullscreenView: View,
                        exitFullscreen: () -> Unit,
                      ) {
                        fullscreenYouTubeView = fullscreenView
                        exitYouTubeFullscreen = exitFullscreen
                      }

                      override fun onExitFullscreen() {
                        fullscreenYouTubeView = null
                        exitYouTubeFullscreen = null
                      }
                    }
                  )

                  val options =
                    IFramePlayerOptions.Builder(ctx)
                      .controls(1)
                      .fullscreen(1)
                      .origin("https://www.youtube.com")
                      .build()

                  val listener =
                    object : AbstractYouTubePlayerListener() {
                      override fun onReady(youTubePlayer: YouTubePlayer) {
                        activeYouTubePlayer = youTubePlayer
                        lastLoadedVideoId = cleanId
                        if (autoplay) {
                          youTubePlayer.loadVideo(cleanId, 0f)
                        } else {
                          youTubePlayer.cueVideo(cleanId, 0f)
                        }
                      }

                      override fun onError(
                        youTubePlayer: YouTubePlayer,
                        error: PlayerConstants.PlayerError,
                      ) {
                        if (shouldFallbackToExternalYouTubeApp(error)) {
                          isEmbedRestricted = true
                        }
                      }
                    }

                  initialize(listener, options)

                  findNestedWebView(this)?.let { nestedWebView ->
                    attachRenderCrashGuardToWebView(nestedWebView) {
                      releasePlayerSafely(this, true)
                      hasRendererCrashed = true
                    }
                  }
                }
              },
              update = {
                val player = activeYouTubePlayer
                if (player != null && lastLoadedVideoId != cleanId && cleanId.isNotEmpty()) {
                  lastLoadedVideoId = cleanId
                  isEmbedRestricted = false
                  if (autoplay) {
                    player.loadVideo(cleanId, 0f)
                  } else {
                    player.cueVideo(cleanId, 0f)
                  }
                }
              },
              onRelease = { view ->
                releasePlayerSafely(view, false)
              },
              modifier = Modifier.fillMaxSize().testTag("video_player_youtube_native"),
            )
          }
        } else if (hasRendererCrashed) {
          Box(
            modifier = Modifier.fillMaxSize().background(Color(0xEB121212)).padding(16.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = stringResource(R.string.youtube_renderer_crashed_message),
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite,
                textAlign = TextAlign.Center,
              )
              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedButton(
                  onClick = {
                    hasRendererCrashed = false
                    retrySessionKey += 1
                  },
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.7f)),
                  modifier =
                    Modifier.defaultMinSize(minHeight = 48.dp)
                      .testTag("video_retry_player_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = stringResource(R.string.youtube_retry_player_cta),
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                if (watchUrl.isNotBlank()) {
                  Button(
                    onClick = openInYouTubeApp,
                    shape = RoundedCornerShape(14.dp),
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = YouTubeActionRed,
                        contentColor = PureWhite,
                      ),
                    modifier =
                      Modifier.defaultMinSize(minHeight = 48.dp)
                        .testTag("video_error_fallback_youtube_button"),
                  ) {
                    Text(
                      text = stringResource(R.string.youtube_watch_in_app_cta),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }
        } else {
          Box(
            modifier = Modifier.fillMaxSize().background(Color(0xEB121212)).padding(16.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = stringResource(R.string.youtube_playback_error_message),
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite,
                textAlign = TextAlign.Center,
              )
              Button(
                onClick = openInYouTubeApp,
                shape = RoundedCornerShape(14.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = YouTubeActionRed,
                    contentColor = PureWhite,
                  ),
                modifier =
                  Modifier.defaultMinSize(minHeight = 52.dp)
                    .testTag("video_error_fallback_youtube_button"),
              ) {
                Text(
                  text = stringResource(R.string.youtube_watch_in_app_cta),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }

    if ((showExternalLink || isEmbedRestricted) && watchUrl.isNotBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(
          onClick = openInYouTubeApp,
          modifier =
            Modifier.defaultMinSize(minHeight = 48.dp)
              .testTag("video_open_external_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.youtube_open_external_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }
  }

  val activeFullscreen = fullscreenYouTubeView
  if (activeFullscreen != null) {
    Dialog(
      onDismissRequest = {
        exitYouTubeFullscreen?.invoke()
        fullscreenYouTubeView = null
        exitYouTubeFullscreen = null
      },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
          factory = { ctx ->
            FrameLayout(ctx).apply {
              (activeFullscreen.parent as? ViewGroup)?.removeView(activeFullscreen)
              addView(
                activeFullscreen,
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
            exitYouTubeFullscreen?.invoke()
            fullscreenYouTubeView = null
            exitYouTubeFullscreen = null
          },
          modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Salir de pantalla completa",
            tint = PureWhite,
          )
        }
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebViewFallbackEmbed(
  urlEmbed: String,
  urlOriginal: String,
  showExternalLink: Boolean,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val externalWatchUrl = remember(urlOriginal, urlEmbed) { urlOriginal.ifBlank { urlEmbed } }
  var retrySessionKey by remember(urlEmbed) { mutableIntStateOf(0) }
  var isPageLoading by remember(urlEmbed, retrySessionKey) { mutableStateOf(true) }
  var hasRendererCrashed by remember(urlEmbed, retrySessionKey) { mutableStateOf(false) }
  var fullscreenView by remember(urlEmbed, retrySessionKey) { mutableStateOf<View?>(null) }
  var fullscreenCallback by
    remember(urlEmbed, retrySessionKey) { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
  var webViewRef by remember(urlEmbed, retrySessionKey) { mutableStateOf<WebView?>(null) }
  var isWebViewReleased by remember(urlEmbed, retrySessionKey) { mutableStateOf(false) }

  val openInExternalApp: () -> Unit = remember(externalWatchUrl, context) {
    {
      if (externalWatchUrl.isNotBlank()) {
        runCatching {
          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalWatchUrl)))
        }
      }
    }
  }

  val releaseWebViewSafely: (WebView?, Boolean) -> Unit = remember(urlEmbed, retrySessionKey) {
    { view, fromRendererCrash ->
      fullscreenCallback?.onCustomViewHidden()
      fullscreenView = null
      fullscreenCallback = null
      if (view != null && !isWebViewReleased) {
        isWebViewReleased = true
        runCatching {
          view.onPause()
          view.stopLoading()
          if (!fromRendererCrash) {
            view.loadUrl("about:blank")
          }
          view.clearHistory()
          (view.parent as? ViewGroup)?.removeView(view)
          view.removeAllViews()
          view.destroy()
        }
        if (webViewRef === view) {
          webViewRef = null
        }
      }
    }
  }

  DisposableEffect(urlEmbed, retrySessionKey) {
    onDispose {
      releaseWebViewSafely(webViewRef, false)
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
        if (hasRendererCrashed) {
          Box(
            modifier = Modifier.fillMaxSize().background(Color(0xEB121212)).padding(16.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = stringResource(R.string.youtube_renderer_crashed_message),
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite,
                textAlign = TextAlign.Center,
              )
              OutlinedButton(
                onClick = {
                  hasRendererCrashed = false
                  retrySessionKey += 1
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.7f)),
                modifier =
                  Modifier.defaultMinSize(minHeight = 48.dp)
                    .testTag("video_webview_retry_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Refresh,
                  contentDescription = null,
                  tint = PureWhite,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = stringResource(R.string.youtube_retry_player_cta),
                  style = MaterialTheme.typography.labelLarge,
                  color = PureWhite,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        } else if (urlEmbed.isNotBlank()) {
          androidx.compose.runtime.key(urlEmbed, retrySessionKey) {
            AndroidView(
              factory = { ctx ->
                WebView(ctx).apply {
                  setBackgroundColor(AndroidColor.BLACK)
                  layoutParams =
                    ViewGroup.LayoutParams(
                      ViewGroup.LayoutParams.MATCH_PARENT,
                      ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    runCatching {
                      setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                    }
                  }
                  settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    userAgentString = MOBILE_CHROME_USER_AGENT
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                  }
                  runCatching {
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                  }
                  webViewClient =
                    object : WebViewClient() {
                      override fun onPageFinished(view: WebView?, url: String?) {
                        isPageLoading = false
                      }

                      override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                      ) {
                        if (request?.isForMainFrame == true) {
                          isPageLoading = false
                        }
                      }

                      override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                      ): Boolean {
                        val targetUrl = request?.url?.toString().orEmpty()
                        if (targetUrl.isBlank() || targetUrl.equals("about:blank", ignoreCase = true)) {
                          return false
                        }
                        val host = request?.url?.host?.lowercase().orEmpty()
                        val isEmbeddedHost = "facebook.com" in host || "fbcdn.net" in host
                        if (isEmbeddedHost) {
                          return false
                        }
                        runCatching {
                          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                        }
                        return true
                      }

                      override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?,
                      ): Boolean {
                        isPageLoading = false
                        releaseWebViewSafely(view, true)
                        hasRendererCrashed = true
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
                  webViewRef = this
                  onResume()
                }
              },
              update = { view ->
                if (view.tag != urlEmbed) {
                  isPageLoading = true
                  view.tag = urlEmbed
                  if (isDirectAudioStreamUrl(urlEmbed)) {
                    val escaped = urlEmbed.replace("\"", "&quot;")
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
                    view.loadUrl(urlEmbed)
                  }
                }
              },
              onRelease = { view -> releaseWebViewSafely(view, false) },
              modifier = Modifier.fillMaxSize().testTag("video_player_webview"),
            )
          }
        } else {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
              text = "Video disponible en enlace externo",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White,
            )
          }
        }

        if (isPageLoading && !hasRendererCrashed && urlEmbed.isNotBlank()) {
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

    if (showExternalLink && externalWatchUrl.isNotBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      val externalLabel =
        if ("facebook.com" in externalWatchUrl.lowercase() || "fb.watch" in externalWatchUrl.lowercase()) {
          "Abrir en Facebook"
        } else {
          "Abrir en app externa"
        }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(
          onClick = openInExternalApp,
          modifier =
            Modifier.defaultMinSize(minHeight = 48.dp)
              .testTag("video_open_external_button"),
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
