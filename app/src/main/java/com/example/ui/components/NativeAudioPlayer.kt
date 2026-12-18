package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun NativeAudioPlayer(
  audioUrl: String,
  spotifyUrl: String,
  title: String,
  preacher: String,
  thumbnailUrl: String,
  isSpotifyAudio: Boolean,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var retryNonce by remember(audioUrl) { mutableIntStateOf(0) }
  var isPreparing by remember(audioUrl, retryNonce) { mutableStateOf(true) }
  var isPlaying by remember(audioUrl, retryNonce) { mutableStateOf(false) }
  var isCompleted by remember(audioUrl, retryNonce) { mutableStateOf(false) }
  var errorMessage by remember(audioUrl, retryNonce) { mutableStateOf<String?>(null) }
  var durationMs by remember(audioUrl, retryNonce) { mutableLongStateOf(0L) }
  var positionMs by remember(audioUrl, retryNonce) { mutableLongStateOf(0L) }
  var isUserSeeking by remember(audioUrl, retryNonce) { mutableStateOf(false) }
  var seekSliderMs by remember(audioUrl, retryNonce) { mutableLongStateOf(0L) }
  var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

  DisposableEffect(audioUrl, retryNonce) {
    val cleanUrl = audioUrl.trim()
    if (cleanUrl.isBlank()) {
      isPreparing = false
      errorMessage = "No se encontró un enlace de audio reproducible."
      onDispose {}
    } else {
      val mediaPlayer = MediaPlayer()
      activePlayer = mediaPlayer
      var released = false

      val safeRelease = {
        if (!released) {
          released = true
          runCatching {
            if (mediaPlayer.isPlaying) mediaPlayer.stop()
          }
          runCatching { mediaPlayer.reset() }
          runCatching { mediaPlayer.release() }
          if (activePlayer === mediaPlayer) {
            activePlayer = null
          }
        }
      }

      runCatching {
        mediaPlayer.setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        )
        mediaPlayer.setDataSource(cleanUrl)
        mediaPlayer.setOnPreparedListener { mp ->
          if (released) return@setOnPreparedListener
          isPreparing = false
          errorMessage = null
          durationMs = mp.duration.takeIf { it > 0 }?.toLong() ?: 0L
          positionMs = 0L
          runCatching {
            mp.start()
            isPlaying = true
            isCompleted = false
          }.onFailure {
            errorMessage = "No se pudo iniciar la reproducción del audio."
          }
        }
        mediaPlayer.setOnCompletionListener {
          if (released) return@setOnCompletionListener
          isPlaying = false
          isCompleted = true
          if (durationMs > 0L) {
            positionMs = durationMs
          }
        }
        mediaPlayer.setOnErrorListener { _, _, _ ->
          if (released) return@setOnErrorListener true
          isPreparing = false
          isPlaying = false
          errorMessage = "No se pudo cargar el audio. Verifica tu conexión o ábrelo en Spotify."
          true
        }
        mediaPlayer.prepareAsync()
      }.onFailure {
        isPreparing = false
        isPlaying = false
        errorMessage = "No se pudo preparar el reproductor de audio."
        safeRelease()
      }

      onDispose {
        isPlaying = false
        safeRelease()
      }
    }
  }

  LaunchedEffect(activePlayer, isPlaying, isUserSeeking) {
    while (isPlaying) {
      val mp = activePlayer
      if (mp != null && !isUserSeeking) {
        val currentPos = runCatching { mp.currentPosition.toLong().coerceAtLeast(0L) }.getOrNull()
        val totalDur = runCatching { mp.duration.toLong() }.getOrNull()
        if (totalDur != null && totalDur > 0L) {
          durationMs = totalDur
        }
        if (currentPos != null) {
          positionMs = currentPos
        }
      }
      delay(250L)
    }
  }

  val seekByMillis: (Long) -> Unit = { deltaMs ->
    val mp = activePlayer
    if (mp != null && !isPreparing && errorMessage == null) {
      val current = runCatching { mp.currentPosition.toLong() }.getOrDefault(positionMs)
      val maxDur =
        if (durationMs > 0L) durationMs
        else runCatching { mp.duration.toLong() }.getOrDefault(0L)
      val target =
        if (maxDur > 0L) (current + deltaMs).coerceIn(0L, maxDur)
        else (current + deltaMs).coerceAtLeast(0L)
      runCatching {
        mp.seekTo(target.toInt())
        positionMs = target
        isCompleted = false
      }
    }
  }

  val togglePlayPause: () -> Unit = {
    val mp = activePlayer
    if (mp != null && !isPreparing && errorMessage == null) {
      runCatching {
        if (mp.isPlaying) {
          mp.pause()
          isPlaying = false
        } else {
          if (isCompleted) {
            mp.seekTo(0)
            positionMs = 0L
            isCompleted = false
          }
          mp.start()
          isPlaying = true
        }
      }
    }
  }

  val displayPositionMs = if (isUserSeeking) seekSliderMs else positionMs
  val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
  val sliderValue = displayPositionMs.coerceIn(0L, durationMs.coerceAtLeast(1L)).toFloat()

  Surface(
    modifier = modifier.fillMaxWidth().testTag("native_audio_player_card"),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          modifier = Modifier.size(64.dp),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        ) {
          if (thumbnailUrl.isNotBlank()) {
            AsyncImage(
              model = thumbnailUrl,
              contentDescription = "Portada de $title",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
            )
          } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
              Icon(
                imageVector = Icons.Filled.Headphones,
                contentDescription = "Audio de prédica",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          InfoBadgePill(
            text = if (isSpotifyAudio) "🎧 Audio Spotify" else "🎧 Audio",
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (preacher.isNotBlank()) {
            Text(
              text = preacher,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (errorMessage != null) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.errorContainer,
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = errorMessage!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              fontWeight = FontWeight.Medium,
            )
            OutlinedButton(
              onClick = {
                errorMessage = null
                isPreparing = true
                retryNonce += 1
              },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Reintentar reproducción")
            }
          }
        }
      } else {
        Column(modifier = Modifier.fillMaxWidth()) {
          Slider(
            value = if (durationMs > 0L) sliderValue else 0f,
            onValueChange = { nextValue ->
              isUserSeeking = true
              seekSliderMs = nextValue.toLong()
            },
            onValueChangeFinished = {
              val target = seekSliderMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
              val mp = activePlayer
              if (mp != null && !isPreparing && durationMs > 0L) {
                runCatching {
                  mp.seekTo(target.toInt())
                  positionMs = target
                  isCompleted = false
                }
              }
              isUserSeeking = false
            },
            valueRange = 0f..sliderMax,
            enabled = !isPreparing && durationMs > 0L,
            colors =
              SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
              ),
            modifier = Modifier.fillMaxWidth().testTag("audio_player_slider"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = formatAudioTime(displayPositionMs),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text =
                if (isPreparing) "Cargando audio..."
                else if (durationMs > 0L) formatAudioTime(durationMs)
                else "--:--",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = { seekByMillis(-15_000L) },
            enabled = !isPreparing,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier =
              Modifier.defaultMinSize(minWidth = 76.dp, minHeight = 48.dp)
                .testTag("audio_rewind_15_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Replay10,
              contentDescription = "Retroceder 15 segundos",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = "-15s",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold,
            )
          }

          Spacer(modifier = Modifier.width(16.dp))

          FilledIconButton(
            onClick = togglePlayPause,
            enabled = !isPreparing,
            shape = CircleShape,
            colors =
              IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.size(56.dp).testTag("audio_play_pause_button"),
          ) {
            if (isPreparing) {
              CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp,
              )
            } else {
              Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pausar audio" else "Reproducir audio",
                modifier = Modifier.size(30.dp),
              )
            }
          }

          Spacer(modifier = Modifier.width(16.dp))

          OutlinedButton(
            onClick = { seekByMillis(15_000L) },
            enabled = !isPreparing,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier =
              Modifier.defaultMinSize(minWidth = 76.dp, minHeight = 48.dp)
                .testTag("audio_forward_15_button"),
          ) {
            Text(
              text = "+15s",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
              imageVector = Icons.Filled.Forward10,
              contentDescription = "Adelantar 15 segundos",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      val targetSpotifyUrl = spotifyUrl.ifBlank { audioUrl }.trim()
      if (isSpotifyAudio && targetSpotifyUrl.isNotBlank()) {
        Button(
          onClick = { openInSpotifyOrBrowser(context, targetSpotifyUrl) },
          shape = RoundedCornerShape(12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.primary,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .testTag("audio_open_spotify_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Abrir en Spotify",
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

fun formatAudioTime(millis: Long): String {
  val totalSeconds = (millis.coerceAtLeast(0L) / 1000L)
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0L) {
    String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format(Locale.US, "%02d:%02d", minutes, seconds)
  }
}

fun openInSpotifyOrBrowser(context: Context, url: String) {
  val uri = Uri.parse(url.trim())
  val lower = url.lowercase(Locale.ROOT)
  if ("spotify.com" in lower || "spotify:" in lower) {
    val spotifyIntent =
      Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.spotify.music")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val openedInSpotify = runCatching { context.startActivity(spotifyIntent) }.isSuccess
    if (openedInSpotify) return
  }
  runCatching {
    context.startActivity(
      Intent(Intent.ACTION_VIEW, uri).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    )
  }
}
