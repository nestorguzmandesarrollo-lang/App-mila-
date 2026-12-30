package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppDestination
import com.example.model.ArticleCatalog
import com.example.model.ChurchArticle
import com.example.model.ComunicadoUi
import com.example.model.DailyReflection
import com.example.model.DiscipuladoItem
import com.example.model.LocationConfig
import com.example.model.TriviaCategory
import com.example.ui.FeaturedEventDisplay
import com.example.ui.components.ChurchEmblemImage
import com.example.ui.components.InfoBadgePill
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
  featuredEvent: FeaturedEventDisplay,
  locationConfig: LocationConfig,
  comunicado: ComunicadoUi,
  latestDiscipulado: DiscipuladoItem? = null,
  todayReflection: DailyReflection,
  isCloudSyncActive: Boolean,
  isDarkMode: Boolean = false,
  onToggleDarkMode: () -> Unit = {},
  onOpenSettings: () -> Unit = {},
  onNavigate: (AppDestination) -> Unit,
  onOpenPlanSalvacion: () -> Unit,
  onOpenMissionVision: () -> Unit = {},
  onOpenCasasDePaz: () -> Unit,
  onOpenSemillero: () -> Unit,
  onOpenAvisos: () -> Unit,
  onOpenEstadoAnimo: () -> Unit,
  onOpenReflexionDelDia: () -> Unit,
  onOpenTriviaCategory: (TriviaCategory) -> Unit = {},
  onOpenArticle: (ChurchArticle) -> Unit = {},
  onRequestAdminAccess: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  val coroutineScope = rememberCoroutineScope()

  // Estado discreto para acceso oculto manteniendo presionado el logo 3 segundos
  var holdProgress by remember { mutableFloatStateOf(0f) }

  // Estado discreto para acceso oculto tocando 5 veces seguidas el título "Casa de Paz"
  var tapCount by remember { mutableIntStateOf(0) }
  var lastTapTimeMs by remember { mutableLongStateOf(0L) }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    val isCompactHeight = maxHeight < 660.dp
    val horizontalPadding = if (maxWidth < 380.dp) 18.dp else 24.dp
    val emblemSize = if (isCompactHeight) 172.dp else 208.dp

    Column(
      modifier =
        Modifier.widthIn(max = 620.dp)
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(horizontal = horizontalPadding, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 12.dp))

      Box(modifier = Modifier.fillMaxWidth()) {
        // Logotipo circular superior con gesto oculto de 3 segundos para Administrador
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.align(Alignment.Center)
              .pointerInput(Unit) {
                detectTapGestures(
                  onPress = {
                    val holdJob =
                      coroutineScope.launch {
                        val totalMs = 3000L
                        val stepMs = 50L
                        var elapsed = 0L
                        delay(250L) // Pequeño umbral para no mostrar progreso en toques accidentales
                        elapsed = 250L
                        while (elapsed < totalMs) {
                          holdProgress = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                          delay(stepMs)
                          elapsed += stepMs
                        }
                        holdProgress = 0f
                        onRequestAdminAccess()
                      }
                    tryAwaitRelease()
                    holdJob.cancel()
                    holdProgress = 0f
                  }
                )
              }
              .testTag("home_emblem_image"),
        ) {
          ChurchEmblemImage(size = emblemSize)
          if (holdProgress > 0f) {
            CircularProgressIndicator(
              progress = { holdProgress },
              modifier = Modifier.size(emblemSize + 6.dp),
              color = MaterialTheme.colorScheme.primary,
              strokeWidth = 3.dp,
            )
          }
        }

        Row(
          modifier = Modifier.align(Alignment.TopEnd),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 2.dp,
          ) {
            IconButton(
              onClick = onToggleDarkMode,
              modifier = Modifier.size(48.dp).testTag("home_dark_mode_toggle"),
            ) {
              Icon(
                imageVector = if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription =
                  if (isDarkMode) "Cambiar a modo claro" else "Cambiar a modo oscuro",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }

          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 2.dp,
          ) {
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier.size(48.dp).testTag("home_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Ajustes",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 16.dp))

      // Título con gesto oculto de 5 toques consecutivos para Administrador
      Text(
        text = "Mila Toluca",
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier =
          Modifier.clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) {
              val now = System.currentTimeMillis()
              tapCount = if (now - lastTapTimeMs <= 1200L) tapCount + 1 else 1
              lastTapTimeMs = now
              if (tapCount >= 5) {
                tapCount = 0
                onRequestAdminAccess()
              }
            }
            .testTag("home_title_casa_de_paz"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      Box(
        modifier =
          Modifier.width(56.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(
              Brush.horizontalGradient(
                listOf(
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                  MaterialTheme.colorScheme.primary,
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                )
              )
            )
      )

      Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 20.dp))

      // Tarjeta roja destacada para el evento del día
      TodayHighlightCard(
        featuredEvent = featuredEvent,
        onClick = { onNavigate(AppDestination.SERVICIOS) },
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Tarjeta visible de Avisos y Comunicados (sincronizada en tiempo real)
      ComunicadoHighlightCard(
        comunicado = comunicado,
        isCloudSyncActive = isCloudSyncActive,
        onClick = onOpenAvisos,
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Tarjeta destacada de Reflexión del día (versículo de acuerdo al día)
      ReflexionDelDiaHighlightCard(
        reflection = todayReflection,
        onClick = onOpenReflexionDelDia,
      )

      Spacer(modifier = Modifier.height(22.dp))

      // Lista vertical de tarjetas bajo "EXPLORA NUESTRA IGLESIA"
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "EXPLORA NUESTRA IGLESIA",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(start = 4.dp),
        )

        HomeNavigationCard(
          title = "Reflexión del día",
          subtitle = "${todayReflection.verseReference} • ${todayReflection.theme}",
          icon = Icons.Filled.WbSunny,
          testTag = "home_card_reflexion_del_dia",
          onClick = onOpenReflexionDelDia,
        )

        HomeNavigationCard(
          title = "Avisos y Comunicados",
          subtitle = comunicado.titulo,
          icon = Icons.Filled.Campaign,
          testTag = "home_card_avisos",
          onClick = onOpenAvisos,
        )

        HomeNavigationCard(
          title = "¿Cómo te sientes hoy?",
          subtitle = "Recibe una palabra bíblica según tu estado de ánimo",
          icon = Icons.Filled.VolunteerActivism,
          testTag = "home_card_estado_animo",
          onClick = onOpenEstadoAnimo,
        )

        HomeNavigationCard(
          title = "Plan de Salvación",
          subtitle = "El mensaje de Jesús y la Oración de Fe",
          icon = Icons.Filled.AutoAwesome,
          testTag = "home_card_plan_salvacion",
          onClick = onOpenPlanSalvacion,
        )

        HomeNavigationCard(
          title = "Misión y Visión",
          subtitle = "Nuestro propósito, fe y pilares",
          icon = Icons.Filled.Favorite,
          testTag = "home_card_mision",
          onClick = onOpenMissionVision,
        )

        HomeNavigationCard(
          title = "Discipulado Semanal",
          subtitle = latestDiscipulado?.titulo ?: "Estudios semanales y versículos clave",
          icon = Icons.Filled.Groups,
          testTag = "home_card_discipulado_semanal",
          onClick = { onNavigate(AppDestination.DISCIPULADO) },
        )

        HomeNavigationCard(
          title = "Servicios y Discipulados",
          subtitle = "Horarios semanales de Lunes a Domingo",
          icon = Icons.Filled.CalendarMonth,
          testTag = "home_card_servicios",
          onClick = { onNavigate(AppDestination.SERVICIOS) },
        )

        HomeNavigationCard(
          title = "Casas de Paz",
          subtitle = "Casa de Paz 1 y 2 • Lunes y Jueves",
          icon = Icons.Filled.Home,
          testTag = "home_card_casas_de_paz",
          onClick = onOpenCasasDePaz,
        )

        HomeNavigationCard(
          title = "Semillero",
          subtitle = "Formación espiritual y crecimiento en la Palabra",
          icon = Icons.Filled.Spa,
          testTag = "home_card_semillero",
          onClick = onOpenSemillero,
        )

        HomeNavigationCard(
          title = "Biblia",
          subtitle = "Lectura Reina-Valera 1960 y buscador",
          icon = Icons.Filled.MenuBook,
          testTag = "home_card_biblia",
          onClick = { onNavigate(AppDestination.BIBLIA) },
        )

        HomeNavigationCard(
          title = "Ubicación",
          subtitle = "${locationConfig.addressLine} • Google Maps",
          icon = Icons.Filled.LocationOn,
          testTag = "home_card_ubicacion",
          onClick = { onNavigate(AppDestination.UBICACION) },
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      // Apartado "Trivias" con las 5 categorías de juegos bíblicos
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Trivias",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(start = 4.dp).testTag("home_section_trivias"),
        )

        TriviaCategory.entries.forEach { category ->
          TriviaCategoryCard(
            category = category,
            onClick = { onOpenTriviaCategory(category) },
          )
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      // Apartado "Artículos" con lecturas y reflexiones para fortalecer la fe
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(modifier = Modifier.padding(start = 4.dp)) {
          Text(
            text = "Artículos",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("home_section_articulos"),
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = ArticleCatalog.SECTION_SUBTITLE,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("home_articulos_subtitle"),
          )
        }

        ArticleCatalog.articles.forEach { article ->
          ArticlePreviewCard(
            article = article,
            onClick = { onOpenArticle(article) },
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun ComunicadoHighlightCard(
  comunicado: ComunicadoUi,
  isCloudSyncActive: Boolean,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("home_avisos_highlight_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        InfoBadgePill(
          text = "AVISOS Y COMUNICADOS",
          icon = Icons.Filled.Campaign,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = if (isCloudSyncActive) "En vivo" else "Guardado",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = comunicado.titulo,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = comunicado.formattedDate,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = comunicado.previewSummary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = "Leer comunicado completo",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun ReflexionDelDiaHighlightCard(
  reflection: DailyReflection,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("home_reflexion_highlight_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        InfoBadgePill(
          text = "REFLEXIÓN DEL DÍA",
          icon = Icons.Filled.WbSunny,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = reflection.theme,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = "\"${reflection.verseText}\"",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = reflection.verseReference,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = "Abrir Reflexión del día",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun TodayHighlightCard(
  featuredEvent: FeaturedEventDisplay,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("home_today_card"),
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
              colors =
                listOf(
                  MaterialTheme.colorScheme.primary,
                  MaterialTheme.colorScheme.secondary,
                )
            )
          )
          .padding(18.dp)
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          InfoBadgePill(
            text = featuredEvent.badgeText,
            icon = Icons.Filled.Schedule,
            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
            contentColor = MaterialTheme.colorScheme.onPrimary,
          )
          if (featuredEvent.timeText.isNotBlank()) {
            Text(
              text = featuredEvent.timeText,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onPrimary,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = featuredEvent.title,
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            if (featuredEvent.subtitleAndLocation.isNotBlank()) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = featuredEvent.subtitleAndLocation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.90f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "Ver agenda semanal",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun HomeNavigationCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  testTag: String,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      Surface(
        modifier = Modifier.size(32.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.primary,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun TriviaCategoryCard(
  category: TriviaCategory,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("home_trivia_card_${category.id}"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = category.icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(14.dp))

      Text(
        text = category.title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f),
      )

      Spacer(modifier = Modifier.width(10.dp))

      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = "Jugar trivia ${category.title}",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun ArticlePreviewCard(
  article: ChurchArticle,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("home_articulo_card_${article.id}"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      InfoBadgePill(
        text = article.type.badgeLabel.uppercase(),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
      )

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = article.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = article.excerpt,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = "Leer ${article.title}",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
