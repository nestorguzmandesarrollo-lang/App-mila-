package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyReflectionCatalog
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReflexionDelDiaScreen(
  onBack: () -> Unit,
  onOpenBibleReference: (bookId: Int, chapter: Int, verse: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val scrollState = rememberScrollState()
  var dayOffset by rememberSaveable { mutableIntStateOf(0) }

  val targetCalendar = remember(dayOffset) { DailyReflectionCatalog.calendarForOffset(dayOffset) }
  val reflection = remember(dayOffset) { DailyReflectionCatalog.reflectionForCalendar(targetCalendar) }
  val formattedDate = remember(dayOffset) { DailyReflectionCatalog.formatSpanishDate(targetCalendar) }
  val badgeText =
    remember(dayOffset) { DailyReflectionCatalog.formatShortBadge(dayOffset, targetCalendar) }

  val shareReflection = {
    val shareText = buildString {
      appendLine("Reflexión del día • Lazos de amor")
      appendLine(formattedDate.replaceFirstChar { it.uppercase() })
      appendLine()
      appendLine("\"${reflection.verseText}\"")
      appendLine("— ${reflection.verseReference}")
      appendLine()
      appendLine(reflection.reflectionTitle)
      appendLine(reflection.reflectionBody)
      appendLine()
      appendLine("Oración del día:")
      appendLine(reflection.prayer)
    }
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Reflexión del día - ${reflection.verseReference}")
        putExtra(Intent.EXTRA_TEXT, shareText)
      }
    context.startActivity(Intent.createChooser(intent, "Compartir Reflexión del día"))
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Reflexión del día",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("reflexion_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Regresar",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
        actions = {
          IconButton(
            onClick = shareReflection,
            modifier = Modifier.testTag("reflexion_top_share_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = "Compartir reflexión del día",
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

      Column(
        modifier =
          Modifier.widthIn(max = 680.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = horizontalPadding, vertical = 18.dp),
      ) {
        PageTitleHeader(
          title = "Reflexión del día",
          subtitle = "Un versículo bíblico y una palabra devocional para acompañar tu jornada.",
          eyebrow = "Lazos de amor • Palabra Diaria",
          modifier = Modifier.testTag("reflexion_header"),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Selector rápido de día (Anterior / Fecha / Siguiente)
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("reflexion_date_selector"),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            IconButton(
              onClick = { dayOffset -= 1 },
              modifier = Modifier.size(48.dp).testTag("reflexion_prev_day_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Día anterior",
                tint = MaterialTheme.colorScheme.primary,
              )
            }

            Column(
              modifier = Modifier.weight(1f),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = formattedDate,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (dayOffset != 0) {
                TextButton(
                  onClick = { dayOffset = 0 },
                  modifier = Modifier.height(30.dp).testTag("reflexion_today_reset_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Today,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Volver a hoy",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            IconButton(
              onClick = { dayOffset += 1 },
              modifier = Modifier.size(48.dp).testTag("reflexion_next_day_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Día siguiente",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(
          targetState = dayOffset,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "daily_reflection_transition",
        ) { _ ->
          Column {
            // Tarjeta destacada con el versículo del día
            Card(
              modifier = Modifier.fillMaxWidth().testTag("reflexion_verse_hero_card"),
              shape = RoundedCornerShape(22.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor = Color.Transparent,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            ) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .background(
                      Brush.linearGradient(
                        listOf(
                          MaterialTheme.colorScheme.primary,
                          MaterialTheme.colorScheme.secondary,
                        )
                      )
                    )
                    .padding(20.dp)
              ) {
                Column {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    InfoBadgePill(
                      text = badgeText,
                      icon = Icons.Filled.WbSunny,
                      containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    )
                  }

                  Spacer(modifier = Modifier.height(12.dp))

                  Text(
                    text = reflection.theme.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Bold,
                  )

                  Spacer(modifier = Modifier.height(8.dp))

                  Text(
                    text = "\"${reflection.verseText}\"",
                    style =
                      MaterialTheme.typography.titleLarge.copy(
                        fontStyle = FontStyle.Italic,
                        lineHeight = 28.sp,
                      ),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("reflexion_verse_text"),
                  )

                  Spacer(modifier = Modifier.height(12.dp))

                  Text(
                    text = reflection.verseReference,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("reflexion_verse_reference"),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Tarjeta de reflexión pastoral y oración del día
            Card(
              modifier = Modifier.fillMaxWidth().testTag("reflexion_body_card"),
              shape = RoundedCornerShape(22.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
              elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
              Column(modifier = Modifier.padding(20.dp)) {
                Text(
                  text = "MEDITACIÓN PARA HOY",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                  text = reflection.reflectionTitle,
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                  text = reflection.reflectionBody,
                  style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                  text = "ORACIÓN DEL DÍA",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                ) {
                  Text(
                    text = reflection.prayer,
                    style =
                      MaterialTheme.typography.bodyMedium.copy(
                        fontStyle = FontStyle.Italic,
                        lineHeight = 22.sp,
                      ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = {
                  onOpenBibleReference(
                    reflection.bookId,
                    reflection.chapter,
                    reflection.verseNumber,
                  )
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("reflexion_open_bible_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
              ) {
                Icon(
                  imageVector = Icons.Filled.MenuBook,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Leer capítulo",
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Button(
                onClick = shareReflection,
                modifier = Modifier.weight(1f).height(48.dp).testTag("reflexion_share_button"),
                shape = RoundedCornerShape(14.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
              ) {
                Icon(
                  imageVector = Icons.Filled.Share,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Compartir",
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}
