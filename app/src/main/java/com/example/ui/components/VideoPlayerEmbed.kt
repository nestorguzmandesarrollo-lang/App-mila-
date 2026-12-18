package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import kotlinx.coroutines.delay

private const val MOBILE_CHROME_USER_AGENT =
  "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.6478.122 Mobile Safari/537.36"
private const val YOUTUBE_STALL_FALLBACK_TIMEOUT_MS = 6_000L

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

/**
 * Reproductor incrustado 16:9:
 * - Para YouTube utiliza la librería nativa oficial `YouTubePlayerView` 13.0.0
 *   (`com.pierfrancescosoffritti.androidyoutubeplayer:core`) enlazada al `LifecycleOwner`
 *   con `IFramePlayerOptions` y respaldo inmediato a YouTube ante cualquier error de reproducción.
 * - Para Facebook Live y otros enlaces incrustables conserva el WebView seguro con soporte de pantalla completa.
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

  var isPlayerLoading by remember(cleanId) { mutableStateOf(true) }
  var playerState by remember(cleanId) { mutableStateOf(PlayerConstants.PlayerState.UNKNOWN) }
  var hasStartedPlaying by remember(cleanId) { mutableStateOf(false) }
  var showStalledFallback by remember(cleanId) { mutableStateOf(false) }
  var playbackError by remember(cleanId) { mutableStateOf<PlayerConstants.PlayerError?>(null) }
  var activeYouTubePlayer by remember(cleanId) { mutableStateOf<YouTubePlayer?>(null) }
  var lastLoadedVideoId by remember(cleanId) { mutableStateOf<String?>(null) }
  var playerViewRef by remember(cleanId) { mutableStateOf<YouTubePlayerView?>(null) }
  var isReleased by remember(cleanId) { mutableStateOf(false) }

  val openInYouTubeApp: () -> Unit = remember(watchUrl, context) {
    {
      if (watchUrl.isNotBlank()) {
        runCatching {
          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl)))
        }
      }
    }
  }

  val releasePlayerSafely: (YouTubePlayerView?) -> Unit = remember(lifecycleOwner, cleanId) {
    { view ->
      if (view != null && !isReleased) {
        isReleased = true
        runCatching { lifecycleOwner.lifecycle.removeObserver(view) }
        runCatching { view.release() }
        if (playerViewRef === view) {
          playerViewRef = null
        }
        activeYouTubePlayer = null
      }
    }
  }

  DisposableEffect(lifecycleOwner, cleanId) {
    onDispose {
      releasePlayerSafely(playerViewRef)
    }
  }

  // Temporizador de respaldo (6 segundos): si sigue en BUFFERING / UNKNOWN sin iniciar PLAYING,
  // muestra el botón rojo para ver directamente en la app de YouTube.
  LaunchedEffect(cleanId, autoplay, hasStartedPlaying, playbackError, playerState) {
    if (!autoplay || hasStartedPlaying || playbackError != null) {
      showStalledFallback = false
      return@LaunchedEffect
    }
    if (isYouTubeStateStalled(playerState)) {
      delay(YOUTUBE_STALL_FALLBACK_TIMEOUT_MS)
      if (!hasStartedPlaying && playbackError == null && isYouTubeStateStalled(playerState)) {
        isPlayerLoading = false
        showStalledFallback = true
      }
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
        if (playbackError == null && cleanId.isNotEmpty()) {
          androidx.compose.runtime.key(cleanId) {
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

                  val options =
                    IFramePlayerOptions.Builder(ctx)
                      .controls(1)
                      .origin("https://www.youtube.com")
                      .build()

                  val listener =
                    object : AbstractYouTubePlayerListener() {
                      override fun onReady(youTubePlayer: YouTubePlayer) {
                        isPlayerLoading = false
                        activeYouTubePlayer = youTubePlayer
                        lastLoadedVideoId = cleanId
                        if (autoplay) {
                          runCatching { youTubePlayer.mute() }
                          youTubePlayer.loadVideo(cleanId, 0f)
                        } else {
                          youTubePlayer.cueVideo(cleanId, 0f)
                        }
                      }

                      override fun onStateChange(
                        youTubePlayer: YouTubePlayer,
                        state: PlayerConstants.PlayerState,
                      ) {
                        playerState = state
                        when (state) {
                          PlayerConstants.PlayerState.PLAYING -> {
                            isPlayerLoading = false
                            hasStartedPlaying = true
                            showStalledFallback = false
                            playbackError = null
                            runCatching { youTubePlayer.unMute() }
                          }
                          PlayerConstants.PlayerState.PAUSED,
                          PlayerConstants.PlayerState.VIDEO_CUED,
                          PlayerConstants.PlayerState.ENDED -> {
                            isPlayerLoading = false
                          }
                          else -> Unit
                        }
                      }

                      override fun onError(
                        youTubePlayer: YouTubePlayer,
                        error: PlayerConstants.PlayerError,
                      ) {
                        isPlayerLoading = false
                        showStalledFallback = false
                        playbackError = error
                      }
                    }

                  initialize(listener, options)
                }
              },
              update = {
                val player = activeYouTubePlayer
                if (player != null && lastLoadedVideoId != cleanId && cleanId.isNotEmpty()) {
                  lastLoadedVideoId = cleanId
                  hasStartedPlaying = false
                  showStalledFallback = false
                  playbackError = null
                  if (autoplay) {
                    runCatching { player.mute() }
                    player.loadVideo(cleanId, 0f)
                  } else {
                    player.cueVideo(cleanId, 0f)
                  }
                }
              },
              onRelease = { view ->
                releasePlayerSafely(view)
              },
              modifier = Modifier.fillMaxSize().testTag("video_player_youtube_native"),
            )
          }

          if (isPlayerLoading && !showStalledFallback) {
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

          if (showStalledFallback) {
            Box(
              modifier = Modifier.fillMaxSize().background(Color(0xD9101010)).padding(16.dp),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = stringResource(R.string.youtube_loading_slow_message),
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
                      .testTag("video_stalled_play_youtube_button"),
                ) {
                  Text(
                    text = stringResource(R.string.youtube_watch_in_app_cta),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
                TextButton(
                  onClick = { showStalledFallback = false },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                  Text(
                    text = stringResource(R.string.youtube_keep_waiting_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite.copy(alpha = 0.85f),
                  )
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

    if ((showExternalLink || playbackError != null || showStalledFallback) && watchUrl.isNotBlank()) {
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
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.youtube_open_external_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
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
  var isPageLoading by remember(urlEmbed) { mutableStateOf(true) }
  var fullscreenView by remember { mutableStateOf<View?>(null) }
  var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
  var isWebViewReleased by remember { mutableStateOf(false) }

  val openInExternalApp: () -> Unit = remember(externalWatchUrl, context) {
    {
      if (externalWatchUrl.isNotBlank()) {
        runCatching {
          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalWatchUrl)))
        }
      }
    }
  }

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
        if (urlEmbed.isNotBlank()) {
          AndroidView(
            factory = { webView.apply { onResume() } },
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
            onRelease = { view -> releaseWebViewSafely(view) },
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
