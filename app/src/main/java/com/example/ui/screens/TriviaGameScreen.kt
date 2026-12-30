package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TriviaCatalog
import com.example.model.TriviaCategory
import com.example.ui.components.InfoBadgePill
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun TriviaGameScreen(
  category: TriviaCategory,
  fontSizeSp: Float,
  onIncreaseFontSize: () -> Unit,
  onDecreaseFontSize: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val questions = remember(category) { TriviaCatalog.questionsForCategory(category) }
  var currentIndex by rememberSaveable(category) { mutableIntStateOf(0) }
  var selectedOptionIndex by rememberSaveable(category) { mutableStateOf<Int?>(null) }
  var score by rememberSaveable(category) { mutableIntStateOf(0) }
  var isFinished by rememberSaveable(category) { mutableStateOf(false) }

  val isDark = LocalIsDarkTheme.current
  val scrollState = rememberScrollState()

  val correctGreen = if (isDark) Color(0xFF4CAF50) else Color(0xFF2E7D32)
  val correctBg = if (isDark) Color(0xFF1B3320) else Color(0xFFEAF7EC)
  val wrongRed = MaterialTheme.colorScheme.primary
  val wrongBg = MaterialTheme.colorScheme.primaryContainer

  val restartGame = {
    currentIndex = 0
    selectedOptionIndex = null
    score = 0
    isFinished = false
  }

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
  ) {
    // Encabezado compacto conservando la barra de navegación inferior del Scaffold principal
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 2.dp,
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("trivia_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Volver a Inicio",
              tint = MaterialTheme.colorScheme.primary,
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = category.title,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                if (isFinished) "Resultado final • $score/${questions.size}"
                else "Pregunta ${currentIndex + 1} de ${questions.size} • Aciertos: $score",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          TextButton(
            onClick = onDecreaseFontSize,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("trivia_font_decrease"),
          ) {
            Text(
              text = "A-",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
          TextButton(
            onClick = onIncreaseFontSize,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("trivia_font_increase"),
          ) {
            Text(
              text = "A+",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
      }
    }

    BoxWithConstraints(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val horizontalPadding = if (maxWidth < 380.dp) 18.dp else 24.dp

      Column(
        modifier =
          Modifier.widthIn(max = 680.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = horizontalPadding, vertical = 18.dp),
      ) {
        if (questions.isEmpty()) {
          Text(
            text = "No hay preguntas disponibles para esta categoría.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
        } else if (isFinished) {
          val percentage = ((score.toFloat() / questions.size.toFloat()) * 100f).toInt()
          val feedbackTitle =
            when {
              percentage >= 85 -> "¡Excelente conocimiento bíblico!"
              percentage >= 60 -> "¡Muy buen trabajo!"
              else -> "¡Sigue creciendo en la Palabra!"
            }
          val feedbackBody =
            when {
              percentage >= 85 ->
                "Se nota tu dedicación al estudio de las Escrituras. Comparte este reto con tu Casa de Paz."
              percentage >= 60 ->
                "Tienes una base sólida en ${category.title}. Juega una ronda más para alcanzar el puntaje perfecto."
              else ->
                "Cada pregunta es una oportunidad para descubrir más tesoros en la Biblia. ¡Inténtalo de nuevo!"
            }

          Card(
            modifier = Modifier.fillMaxWidth().testTag("trivia_result_card"),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Surface(
                modifier = Modifier.size(68.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                  )
                }
              }

              Spacer(modifier = Modifier.height(14.dp))

              InfoBadgePill(
                text = category.title.uppercase(),
                icon = category.icon,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
              )

              Spacer(modifier = Modifier.height(12.dp))

              Text(
                text = "$score de ${questions.size} aciertos",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
              )

              Spacer(modifier = Modifier.height(6.dp))

              Text(
                text = feedbackTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
              )

              Spacer(modifier = Modifier.height(8.dp))

              Text(
                text = feedbackBody,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.45f).sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )

              Spacer(modifier = Modifier.height(22.dp))

              Button(
                onClick = restartGame,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp).testTag("trivia_restart_button"),
                shape = RoundedCornerShape(14.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
              ) {
                Icon(
                  imageVector = Icons.Filled.Refresh,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Jugar de nuevo", fontWeight = FontWeight.Bold)
              }

              Spacer(modifier = Modifier.height(10.dp))

              OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp).testTag("trivia_finish_back_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
              ) {
                Text("Volver a Inicio", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        } else {
          val currentQuestion = questions[currentIndex]
          val hasAnswered = selectedOptionIndex != null
          val progress = (currentIndex + 1).toFloat() / questions.size.toFloat()

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            InfoBadgePill(
              text = category.title.uppercase(),
              icon = category.icon,
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "${currentIndex + 1} / ${questions.size}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          LinearProgressIndicator(
            progress = { progress },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
          )

          Spacer(modifier = Modifier.height(16.dp))

          Card(
            modifier = Modifier.fillMaxWidth().testTag("trivia_question_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
              Text(
                text = currentQuestion.question,
                fontSize = (fontSizeSp + 2f).sp,
                lineHeight = ((fontSizeSp + 2f) * 1.4f).sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            currentQuestion.options.forEachIndexed { optionIndex, optionText ->
              val isSelected = selectedOptionIndex == optionIndex
              val isCorrectOption = optionIndex == currentQuestion.correctIndex

              val targetBg =
                when {
                  !hasAnswered -> MaterialTheme.colorScheme.surface
                  isCorrectOption -> correctBg
                  isSelected -> wrongBg
                  else -> MaterialTheme.colorScheme.surface
                }
              val targetBorder =
                when {
                  !hasAnswered -> MaterialTheme.colorScheme.outline
                  isCorrectOption -> correctGreen
                  isSelected -> wrongRed
                  else -> MaterialTheme.colorScheme.outline
                }

              val animatedBg by
                animateColorAsState(
                  targetValue = targetBg,
                  animationSpec = tween(200),
                  label = "trivia_option_bg_$optionIndex",
                )
              val animatedBorder by
                animateColorAsState(
                  targetValue = targetBorder,
                  animationSpec = tween(200),
                  label = "trivia_option_border_$optionIndex",
                )

              val optionLetter = ('A' + optionIndex).toString()

              Card(
                onClick = {
                  if (!hasAnswered) {
                    selectedOptionIndex = optionIndex
                    if (optionIndex == currentQuestion.correctIndex) {
                      score += 1
                    }
                  }
                },
                enabled = !hasAnswered,
                modifier =
                  Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp)
                    .testTag("trivia_option_$optionIndex"),
                shape = RoundedCornerShape(16.dp),
                colors =
                  CardDefaults.cardColors(
                    containerColor = animatedBg,
                    disabledContainerColor = animatedBg,
                  ),
                border =
                  BorderStroke(
                    width = if (hasAnswered && (isCorrectOption || isSelected)) 1.6.dp else 1.dp,
                    color = animatedBorder,
                  ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    modifier = Modifier.size(32.dp),
                    shape = CircleShape,
                    color =
                      when {
                        hasAnswered && isCorrectOption -> correctGreen
                        hasAnswered && isSelected -> wrongRed
                        else -> MaterialTheme.colorScheme.primaryContainer
                      },
                    contentColor =
                      when {
                        hasAnswered && (isCorrectOption || isSelected) -> Color.White
                        else -> MaterialTheme.colorScheme.primary
                      },
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = optionLetter,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }

                  Spacer(modifier = Modifier.width(12.dp))

                  Text(
                    text = optionText,
                    fontSize = (fontSizeSp - 0.5f).sp,
                    lineHeight = ((fontSizeSp - 0.5f) * 1.38f).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (hasAnswered && isCorrectOption) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                  )

                  if (hasAnswered && (isCorrectOption || isSelected)) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                      imageVector = if (isCorrectOption) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                      contentDescription = if (isCorrectOption) "Respuesta correcta" else "Respuesta incorrecta",
                      tint = if (isCorrectOption) correctGreen else wrongRed,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                }
              }
            }
          }

          AnimatedVisibility(
            visible = hasAnswered,
            enter = expandVertically() + fadeIn(),
          ) {
            Column {
              Spacer(modifier = Modifier.height(16.dp))
              val wasRight = selectedOptionIndex == currentQuestion.correctIndex

              Card(
                modifier = Modifier.fillMaxWidth().testTag("trivia_explanation_card"),
                shape = RoundedCornerShape(18.dp),
                colors =
                  CardDefaults.cardColors(
                    containerColor = if (wasRight) correctBg else MaterialTheme.colorScheme.surface,
                  ),
                border =
                  BorderStroke(
                    width = 1.dp,
                    color = if (wasRight) correctGreen else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                  ),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                  Text(
                    text =
                      if (wasRight) "¡Correcto! • ${currentQuestion.reference}"
                      else "Respuesta bíblica • ${currentQuestion.reference}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (wasRight) correctGreen else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = currentQuestion.explanation,
                    fontSize = (fontSizeSp - 1f).sp,
                    lineHeight = ((fontSizeSp - 1f) * 1.45f).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }

              Spacer(modifier = Modifier.height(14.dp))

              Button(
                onClick = {
                  if (currentIndex + 1 < questions.size) {
                    currentIndex += 1
                    selectedOptionIndex = null
                  } else {
                    isFinished = true
                  }
                },
                modifier =
                  Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("trivia_next_button"),
                shape = RoundedCornerShape(14.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
              ) {
                Text(
                  text =
                    if (currentIndex + 1 < questions.size) "Siguiente pregunta"
                    else "Ver resultado final",
                  fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  }
}
