package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MoodEmotion
import com.example.model.PastoralWordResult
import com.example.ui.MoodGenerationUiState
import com.example.ui.MoodScreenState
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader
import com.example.ui.components.bounceOnPress
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SelectedCrimsonDarkBg
import com.example.ui.theme.SelectedRoseCreamLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EstadoAnimoScreen(
  state: MoodScreenState,
  onSelectEmotion: (MoodEmotion) -> Unit,
  onCustomTextChanged: (String) -> Unit,
  onRequestWord: () -> Unit,
  onUseOfflineFallback: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val scrollState = rememberScrollState()
  val coroutineScope = rememberCoroutineScope()
  val inputAndSubmitRequester = remember { BringIntoViewRequester() }

  val shareWord: (PastoralWordResult) -> Unit = { result ->
    val shareText = buildString {
      appendLine("Palabra para tu corazón • Lazos de amor")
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
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Palabra para tu corazón - ${result.versiculoCita}")
        putExtra(Intent.EXTRA_TEXT, shareText)
      }
    context.startActivity(Intent.createChooser(intent, "Compartir palabra bíblica"))
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.statusBars,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "¿Cómo te sientes hoy?",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("mood_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Regresar",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
          ),
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      val horizontalPadding = if (maxWidth < 380.dp) 18.dp else 24.dp
      val columns = if (maxWidth >= 560.dp) 3 else 2
      val moodRows = MoodEmotion.entries.chunked(columns)

      Column(
        modifier =
          Modifier.widthIn(max = 680.dp)
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = horizontalPadding, vertical = 18.dp),
      ) {
        PageTitleHeader(
          title = "Palabra para tu corazón",
          subtitle = "Selecciona tu estado de ánimo o cuéntanos cómo te sientes para recibir un versículo y una reflexión pastoral.",
          eyebrow = "Lazos de amor • Acompañamiento Bíblico",
          modifier = Modifier.testTag("mood_header"),
        )

        Spacer(modifier = Modifier.height(18.dp))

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
                  onClick = { onSelectEmotion(emotion) },
                  modifier = Modifier.weight(1f),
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

        Spacer(modifier = Modifier.height(16.dp))

        Column(
          modifier = Modifier.fillMaxWidth().bringIntoViewRequester(inputAndSubmitRequester)
        ) {
          OutlinedTextField(
            value = state.customFeelingText,
            onValueChange = onCustomTextChanged,
            label = { Text("O escribe con tus palabras cómo te sientes...") },
            placeholder = { Text("Ej. Hoy tengo una decisión importante en mi familia...") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(16.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .onFocusEvent { focusState ->
                  if (focusState.isFocused) {
                    coroutineScope.launch {
                      delay(220)
                      inputAndSubmitRequester.bringIntoView()
                    }
                  }
                }
                .testTag("mood_custom_input"),
          )

          Spacer(modifier = Modifier.height(14.dp))

          val isLoading = state.generationState is MoodGenerationUiState.Loading
          val submitInteraction = remember { MutableInteractionSource() }
          Button(
            onClick = onRequestWord,
            enabled = !isLoading,
            interactionSource = submitInteraction,
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .bounceOnPress(submitInteraction)
                .testTag("mood_submit_button"),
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
        }

        Spacer(modifier = Modifier.height(20.dp))

        when (val generation = state.generationState) {
          MoodGenerationUiState.Idle -> {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.MenuBook,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = "Toca \"Recibir palabra de ánimo\" para recibir un versículo bíblico (NTV/NVI), una reflexión pastoral y una oración corta.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          MoodGenerationUiState.Loading -> {
            Card(
              modifier = Modifier.fillMaxWidth().testTag("mood_loading_card"),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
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
            Card(
              modifier = Modifier.fillMaxWidth().testTag("mood_error_card"),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            ) {
              Column(modifier = Modifier.padding(18.dp)) {
                Text(
                  text = "Elige cómo te sientes",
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
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  OutlinedButton(
                    onClick = onRequestWord,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Refresh,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reintentar", color = MaterialTheme.colorScheme.primary)
                  }
                  Button(
                    onClick = onUseOfflineFallback,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("mood_offline_fallback_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                      ),
                  ) {
                    Text("Palabra guardada", maxLines = 2, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }

          is MoodGenerationUiState.Success -> {
            PastoralResultCard(
              result = generation.result,
              onRequestAnotherVerse = onRequestWord,
              onShare = { shareWord(generation.result) },
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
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
      label = "mood_card_bg",
    )
  val animatedBorderColor by
    animateColorAsState(
      targetValue = targetBorderColor,
      animationSpec = tween(220),
      label = "mood_card_border",
    )
  val animatedIconBg by
    animateColorAsState(
      targetValue = targetIconBgColor,
      animationSpec = tween(220),
      label = "mood_icon_bg",
    )
  val animatedIconTint by
    animateColorAsState(
      targetValue = targetIconContentColor,
      animationSpec = tween(220),
      label = "mood_icon_tint",
    )
  val animatedTextColor by
    animateColorAsState(
      targetValue = targetLabelColor,
      animationSpec = tween(220),
      label = "mood_text_color",
    )

  Surface(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier =
      modifier
        .defaultMinSize(minHeight = 104.dp)
        .bounceOnPress(interactionSource)
        .testTag("mood_chip_${emotion.id}"),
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
        modifier = Modifier.size(34.dp),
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
            modifier = Modifier.size(18.dp),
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
private fun PastoralResultCard(
  result: PastoralWordResult,
  onRequestAnotherVerse: () -> Unit,
  onShare: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag("mood_result_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.4.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        InfoBadgePill(
          text = if (result.isOfflineFallback) "RESPALDO SIN CONEXIÓN" else "PALABRA PARA TU CORAZÓN",
          icon = if (result.isOfflineFallback) Icons.Filled.CloudOff else Icons.Filled.AutoAwesome,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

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
            style = MaterialTheme.typography.bodyLarge.copy(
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

      Spacer(modifier = Modifier.height(16.dp))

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

      Spacer(modifier = Modifier.height(14.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(14.dp))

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
          style = MaterialTheme.typography.bodyMedium.copy(
            fontStyle = FontStyle.Italic,
            lineHeight = 22.sp,
          ),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(14.dp),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      val anotherInteraction = remember { MutableInteractionSource() }
      Button(
        onClick = onRequestAnotherVerse,
        interactionSource = anotherInteraction,
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .bounceOnPress(anotherInteraction)
            .testTag("mood_another_verse_button"),
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
          ),
      ) {
        Icon(
          imageVector = Icons.Filled.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Otro versículo",
          fontWeight = FontWeight.Bold,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      val shareInteraction = remember { MutableInteractionSource() }
      OutlinedButton(
        onClick = onShare,
        interactionSource = shareInteraction,
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .bounceOnPress(shareInteraction)
            .testTag("mood_share_button"),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
      ) {
        Icon(
          imageVector = Icons.Filled.Share,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Compartir por WhatsApp u otra app",
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}
