package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MoodEmotion
import com.example.model.PastoralWordResult
import com.example.ui.MoodGenerationUiState
import com.example.ui.MoodScreenState
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SelectedCrimsonDarkBg
import com.example.ui.theme.SelectedRoseCreamLight

@Composable
fun MoodInteractiveSection(
  state: MoodScreenState,
  columns: Int,
  onSelectEmotion: (MoodEmotion) -> Unit,
  onCustomTextChanged: (String) -> Unit,
  onRequestWord: () -> Unit,
  onAnotherVerse: () -> Unit,
  onUseOfflineFallback: () -> Unit,
  onOpenBibleChapter: (bookId: Int, chapter: Int, verse: Int) -> Unit,
  tagPrefix: String = "mood",
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val focusManager = LocalFocusManager.current
  val moodRows = MoodEmotion.entries.chunked(columns.coerceAtLeast(2))

  Column(modifier = modifier.fillMaxWidth()) {
    Text(
      text = "ELIGE TU ESTADO DE ÁNIMO",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.Bold,
    )

    Spacer(modifier = Modifier.height(10.dp))

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      moodRows.forEach { rowEmotions ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          rowEmotions.forEach { emotion ->
            MoodEmotionChipCard(
              emotion = emotion,
              selected = state.selectedEmotion == emotion,
              onClick = {
                focusManager.clearFocus()
                onSelectEmotion(emotion)
              },
              modifier = Modifier.weight(1f).testTag("${tagPrefix}_chip_${emotion.id}"),
            )
          }
          if (rowEmotions.size < columns) {
            repeat(columns - rowEmotions.size) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    OutlinedTextField(
      value = state.customFeelingText,
      onValueChange = onCustomTextChanged,
      label = { Text("O escribe cómo te sientes hoy (opcional)...") },
      placeholder = { Text("Ej. Hoy tengo una decisión importante en mi familia...") },
      minLines = 2,
      maxLines = 4,
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
      keyboardActions =
        KeyboardActions(
          onSend = {
            focusManager.clearFocus()
            onRequestWord()
          }
        ),
      shape = RoundedCornerShape(16.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outline,
          focusedLabelColor = MaterialTheme.colorScheme.primary,
        ),
      modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_custom_input"),
    )

    Spacer(modifier = Modifier.height(12.dp))

    val isLoading = state.generationState is MoodGenerationUiState.Loading
    val submitInteraction = remember { MutableInteractionSource() }
    Button(
      onClick = {
        focusManager.clearFocus()
        onRequestWord()
      },
      enabled = !isLoading,
      interactionSource = submitInteraction,
      modifier =
        Modifier.fillMaxWidth()
          .defaultMinSize(minHeight = 50.dp)
          .bounceOnPress(submitInteraction)
          .testTag("${tagPrefix}_submit_button"),
      shape = RoundedCornerShape(16.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          color = MaterialTheme.colorScheme.onPrimary,
          strokeWidth = 2.dp,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "Buscando palabra de aliento...",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      } else {
        Icon(
          imageVector = Icons.Filled.VolunteerActivism,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Recibir palabra de ánimo",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    when (val generation = state.generationState) {
      MoodGenerationUiState.Idle -> {
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.MenuBook,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = "Toca una emoción o envía tu mensaje para recibir un versículo bíblico (NTV/NVI), una reflexión pastoral y una oración.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      MoodGenerationUiState.Loading -> {
        Spacer(modifier = Modifier.height(16.dp))
        Card(
          modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_loading_card"),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Preparando un pasaje bíblico y reflexión para ti...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      is MoodGenerationUiState.Error -> {
        Spacer(modifier = Modifier.height(16.dp))
        Card(
          modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_error_card"),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "Elige una emoción o escribe un mensaje",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = generation.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
              onClick = onUseOfflineFallback,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("${tagPrefix}_offline_fallback_button"),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            ) {
              Text("Ver palabra recomendada", color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }

      is MoodGenerationUiState.Success -> {
        Spacer(modifier = Modifier.height(16.dp))
        PastoralVerseResultCard(
          result = generation.result,
          onReadFullChapter = {
            onOpenBibleChapter(
              generation.result.bookId,
              generation.result.chapter,
              generation.result.verse,
            )
          },
          onAnotherVerse = onAnotherVerse,
          onShareWhatsApp = { shareWordOnWhatsApp(context, generation.result) },
          tagPrefix = tagPrefix,
        )
      }
    }
  }
}

@Composable
private fun MoodEmotionChipCard(
  emotion: MoodEmotion,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = LocalIsDarkTheme.current
  val interactionSource = remember { MutableInteractionSource() }

  val targetContainerColor =
    if (selected) {
      if (isDark) SelectedCrimsonDarkBg else SelectedRoseCreamLight
    } else {
      if (isDark) MaterialTheme.colorScheme.surface else PureWhite
    }
  val targetBorderColor =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
  val targetIconBgColor =
    if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.primaryContainer
  val targetIconContentColor =
    if (selected) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.primary
  val targetLabelColor =
    if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurface

  val animatedContainerColor by
    animateColorAsState(
      targetValue = targetContainerColor,
      animationSpec = tween(220),
      label = "interactive_mood_card_bg",
    )
  val animatedBorderColor by
    animateColorAsState(
      targetValue = targetBorderColor,
      animationSpec = tween(220),
      label = "interactive_mood_card_border",
    )
  val animatedIconBg by
    animateColorAsState(
      targetValue = targetIconBgColor,
      animationSpec = tween(220),
      label = "interactive_mood_icon_bg",
    )
  val animatedIconTint by
    animateColorAsState(
      targetValue = targetIconContentColor,
      animationSpec = tween(220),
      label = "interactive_mood_icon_tint",
    )
  val animatedTextColor by
    animateColorAsState(
      targetValue = targetLabelColor,
      animationSpec = tween(220),
      label = "interactive_mood_text_color",
    )

  Surface(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier = modifier.defaultMinSize(minHeight = 98.dp).bounceOnPress(interactionSource),
    shape = RoundedCornerShape(16.dp),
    color = animatedContainerColor,
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color = animatedBorderColor,
      ),
    shadowElevation = 0.dp,
    tonalElevation = 0.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        modifier = Modifier.size(32.dp),
        shape = CircleShape,
        color = animatedIconBg,
        contentColor = animatedIconTint,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = emotion.icon,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
          )
        }
      }

      Text(
        text = emotion.label,
        style = MaterialTheme.typography.labelLarge,
        color = animatedTextColor,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun PastoralVerseResultCard(
  result: PastoralWordResult,
  onReadFullChapter: () -> Unit,
  onAnotherVerse: () -> Unit,
  onShareWhatsApp: () -> Unit,
  tagPrefix: String = "mood",
) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_result_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.4.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        InfoBadgePill(
          text =
            if (result.isOfflineFallback) "PALABRA NTV • SIN CONEXIÓN"
            else "PALABRA PARA TU CORAZÓN",
          icon = if (result.isOfflineFallback) Icons.Filled.CloudOff else Icons.Filled.AutoAwesome,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Versículo bíblico (Reina-Valera 1960)
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = "VERSÍCULO BÍBLICO",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "\"${result.versiculoTexto}\"",
            style =
              MaterialTheme.typography.bodyLarge.copy(
                fontStyle = FontStyle.Italic,
                lineHeight = 24.sp,
              ),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = result.versiculoCita,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Reflexión breve
      Text(
        text = "REFLEXIÓN PASTORAL",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = result.reflexion,
        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
        color = MaterialTheme.colorScheme.onSurface,
      )

      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(12.dp))

      // Oración corta
      Text(
        text = "ORACIÓN CORTA",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      ) {
        Text(
          text = result.oracion,
          style =
            MaterialTheme.typography.bodyMedium.copy(
              fontStyle = FontStyle.Italic,
              lineHeight = 22.sp,
            ),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(14.dp),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 1. Botón principal: Leer capítulo completo en Biblia
      val readChapterInteraction = remember { MutableInteractionSource() }
      Button(
        onClick = onReadFullChapter,
        interactionSource = readChapterInteraction,
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .bounceOnPress(readChapterInteraction)
            .testTag("${tagPrefix}_read_chapter_button"),
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.MenuBook,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Leer capítulo completo",
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // 2 y 3: Otro versículo para esto + Compartir por WhatsApp
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val anotherVerseInteraction = remember { MutableInteractionSource() }
        OutlinedButton(
          onClick = onAnotherVerse,
          interactionSource = anotherVerseInteraction,
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .bounceOnPress(anotherVerseInteraction)
              .testTag("${tagPrefix}_another_verse_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Otro versículo",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        val shareWhatsappInteraction = remember { MutableInteractionSource() }
        OutlinedButton(
          onClick = onShareWhatsApp,
          interactionSource = shareWhatsappInteraction,
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .bounceOnPress(shareWhatsappInteraction)
              .testTag("${tagPrefix}_share_whatsapp_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        ) {
          Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "WhatsApp",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

private fun shareWordOnWhatsApp(
  context: Context,
  result: PastoralWordResult,
) {
  val shareText = buildString {
    appendLine("💛 ¿Cómo te sientes hoy? • Lazos de amor")
    appendLine("Estado: ${result.emotionLabel}")
    appendLine()
    appendLine("\"${result.versiculoTexto}\"")
    appendLine("— ${result.versiculoCita}")
    appendLine()
    appendLine("Reflexión:")
    appendLine(result.reflexion)
    appendLine()
    appendLine("Oración:")
    appendLine(result.oracion)
  }

  val whatsappIntent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      setPackage("com.whatsapp")
      putExtra(Intent.EXTRA_TEXT, shareText)
    }

  val launchedDirect =
    runCatching {
      if (whatsappIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(whatsappIntent)
        true
      } else {
        false
      }
    }.getOrDefault(false)

  if (!launchedDirect) {
    val chooserIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Palabra para tu corazón - ${result.versiculoCita}")
        putExtra(Intent.EXTRA_TEXT, shareText)
      }
    runCatching {
      context.startActivity(Intent.createChooser(chooserIntent, "Compartir por WhatsApp"))
    }
  }
}
