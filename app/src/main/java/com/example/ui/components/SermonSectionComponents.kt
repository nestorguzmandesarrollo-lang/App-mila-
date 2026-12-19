package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.SermonItem

@Composable
fun LiveSermonHighlightCard(
  sermon: SermonItem,
  onOpenOfrendas: () -> Unit,
  onOpenPrayerRequest: () -> Unit,
  modifier: Modifier = Modifier,
  suppressEmbeddedPlayer: Boolean = false,
) {
  var notesExpanded by remember(sermon.id) { mutableStateOf(false) }

  val pulseTransition = rememberInfiniteTransition(label = "live_badge_pulse")
  val pulseAlpha by
    pulseTransition.animateFloat(
      initialValue = 1f,
      targetValue = 0.35f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "live_dot_alpha",
    )
  val pulseScale by
    pulseTransition.animateFloat(
      initialValue = 1f,
      targetValue = 1.25f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "live_dot_scale",
    )

  Card(
    modifier = modifier.fillMaxWidth().testTag("live_sermon_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color(0xFFC62828),
          contentColor = Color.White,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            Box(
              modifier =
                Modifier.size(9.dp)
                  .scale(pulseScale)
                  .alpha(pulseAlpha)
                  .clip(CircleShape)
                  .background(Color(0xFFFFCDD2))
            )
            Text(
              text = "🔴 EN VIVO AHORA",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
            )
          }
        }

        InfoBadgePill(
          text = sermon.platformDisplayName,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      if (sermon.isNativeAudioPlayable) {
        NativeAudioPlayer(
          audioUrl = sermon.resolvedAudioStreamUrl,
          spotifyUrl = sermon.urlOriginal,
          title = sermon.titulo,
          preacher = sermon.predicador,
          thumbnailUrl = sermon.resolvedThumbnailUrl,
          isSpotifyAudio = sermon.isSpotifyAudio,
        )
      } else if (suppressEmbeddedPlayer) {
        Surface(
          modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF141414),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
              text = "Transmisión en pausa mientras ves otra prédica",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.85f),
            )
          }
        }
      } else {
        VideoPlayerEmbed(
          urlEmbed = sermon.integratedEmbedUrl(autoplay = false),
          urlOriginal = sermon.urlOriginal,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = sermon.titulo,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Spacer(modifier = Modifier.height(4.dp))

      WrapFlowRow(
        horizontalSpacing = 8.dp,
        verticalSpacing = 6.dp,
      ) {
        Text(
          text = sermon.predicador,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
        if (sermon.serie.isNotBlank()) {
          Text(
            text = "• Serie: ${sermon.serie}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (sermon.notas.isNotBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
          onClick = { notesExpanded = !notesExpanded },
          modifier = Modifier.testTag("live_notes_toggle"),
        ) {
          Icon(
            imageVector = Icons.Filled.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (notesExpanded) "Ocultar notas de la prédica" else "Ver notas y citas bíblicas",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = if (notesExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }

        AnimatedVisibility(
          visible = notesExpanded,
          enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Text(
              text = sermon.notas,
              style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(14.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(12.dp))

      WrapFlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalSpacing = 10.dp,
        verticalSpacing = 10.dp,
      ) {
        Button(
          onClick = onOpenOfrendas,
          modifier = Modifier.height(48.dp).testTag("live_dar_ofrenda_button"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
          Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "💛 Dar Ofrenda",
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        OutlinedButton(
          onClick = onOpenPrayerRequest,
          modifier =
            Modifier.height(48.dp)
              .testTag("live_peticion_oracion_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
        ) {
          Icon(
            imageVector = Icons.Filled.VolunteerActivism,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "🙏 Enviar Petición de Oración",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun SermonArchiveCard(
  sermon: SermonItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    modifier = modifier.fillMaxWidth().testTag("sermon_archive_card_${sermon.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val thumbUrl = sermon.resolvedThumbnailUrl
      val isAudioCard = sermon.isSpotifyAudio || sermon.resolvedPlataforma == "audio"
      if (thumbUrl.isNotBlank()) {
        Surface(
          modifier =
            if (isAudioCard) Modifier.size(72.dp)
            else Modifier.width(112.dp).aspectRatio(16f / 9f),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        ) {
          Box(
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
          ) {
            AsyncImage(
              model = thumbUrl,
              contentDescription = "Miniatura de ${sermon.titulo}",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(Color.Black.copy(alpha = 0.62f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (isAudioCard) Icons.Filled.Headphones else Icons.Filled.PlayArrow,
                contentDescription = if (isAudioCard) "Escuchar audio" else "Reproducir prédica",
                tint = Color.White,
                modifier = Modifier.size(19.dp),
              )
            }
          }
        }
      } else {
        Surface(
          modifier = Modifier.size(48.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (isAudioCard) Icons.Filled.Headphones else Icons.Filled.PlayArrow,
              contentDescription = if (isAudioCard) "Escuchar audio" else "Reproducir prédica",
              modifier = Modifier.size(24.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        WrapFlowRow(
          horizontalSpacing = 6.dp,
          verticalSpacing = 4.dp,
        ) {
          InfoBadgePill(
            text = sermon.platformDisplayName,
            icon = if (isAudioCard) Icons.Filled.Headphones else Icons.Filled.VideoLibrary,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
          )
          if (sermon.serie.isNotBlank()) {
            InfoBadgePill(
              text = sermon.serie,
              containerColor = MaterialTheme.colorScheme.background,
              contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
              borderColor = MaterialTheme.colorScheme.outline,
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = sermon.titulo,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
          text = "${sermon.predicador} • ${sermon.formattedDate}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )

        if (sermon.notas.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = sermon.notas,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
