package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader

private data class SemilleroStage(
  val number: String,
  val title: String,
  val subtitle: String,
  val description: String,
)

private data class SemilleroVerse(
  val label: String,
  val text: String,
  val reference: String,
)

private val semilleroStages =
  listOf(
    SemilleroStage(
      number = "01",
      title = "Preparar la tierra",
      subtitle = "Primeros pasos en la fe",
      description =
        "Acompañamiento cercano para quienes comienzan su caminar con Jesús, fortaleciendo la oración diaria y la comunión con Dios.",
    ),
    SemilleroStage(
      number = "02",
      title = "Sembrar la Palabra",
      subtitle = "Discipulado • Miércoles 6:00 p. m. y 7:00 p. m.",
      description =
        "Enseñanza bíblica práctica en nuestras reuniones de Sembrando en Casa (Iglesia) para edificar bases firmes en Cristo.",
    ),
    SemilleroStage(
      number = "03",
      title = "Crecer y dar fruto",
      subtitle = "Servicio y liderazgo",
      description =
        "Capacitación continua en Formando Líderes (Martes 6:00 p. m.) y vida en Casas de Paz para bendecir a más familias.",
    ),
  )

private val semilleroVerses =
  listOf(
    SemilleroVerse(
      label = "La Semilla",
      text = "Este es el significado de la parábola: La semilla es la palabra de Dios.",
      reference = "Lucas 8:11 (NTV)",
    ),
    SemilleroVerse(
      label = "Raíces Firmes",
      text =
        "Son como árboles plantados a la orilla de un río, que siempre dan fruto en su tiempo. Sus hojas nunca se marchitan, y prosperan en todo lo que hacen.",
      reference = "Salmos 1:3 (NTV)",
    ),
    SemilleroVerse(
      label = "Cosecha",
      text =
        "Así que no nos cansemos de hacer el bien. A su debido tiempo, cosecharemos numerosas bendiciones si no nos damos por vencidos.",
      reference = "Gálatas 6:9 (NTV)",
    ),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SemilleroScreen(
  onBack: () -> Unit,
  onGoToBible: () -> Unit,
  onGoToServices: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val scrollState = rememberScrollState()
  var selectedVerseIndex by rememberSaveable { mutableIntStateOf(0) }

  val shareAction = {
    val body = buildString {
      appendLine("Semillero - Lazos de amor")
      appendLine("Creciendo juntos en la Palabra de Dios.")
      appendLine()
      semilleroStages.forEach { stage ->
        appendLine("${stage.number}. ${stage.title} (${stage.subtitle})")
        appendLine("   ${stage.description}")
      }
      appendLine()
      val verse = semilleroVerses[selectedVerseIndex]
      appendLine("\"${verse.text}\" — ${verse.reference}")
    }
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Semillero - Lazos de amor")
        putExtra(Intent.EXTRA_TEXT, body)
      }
    context.startActivity(Intent.createChooser(intent, "Compartir Semillero"))
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Semillero",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("semillero_back_button"),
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
            onClick = shareAction,
            modifier = Modifier.testTag("semillero_share_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = "Compartir Semillero",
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
          title = "Semillero",
          subtitle = "Sembrando la Palabra en cada corazón",
          eyebrow = "Lazos de amor • Crecimiento Espiritual",
          modifier = Modifier.testTag("semillero_header"),
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Banner guinda principal
        Card(
          modifier = Modifier.fillMaxWidth(),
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
              InfoBadgePill(
                text = "FORMACIÓN Y DISCIPULADO",
                icon = Icons.Filled.Spa,
                containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                contentColor = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = "Una semilla que transforma vidas",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text =
                  "Nuestro Semillero existe para nutrir, cuidar y fortalecer a cada persona en la Palabra de Dios, acompañándola desde sus primeros pasos hasta dar fruto abundante.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
          text = "RUTA DE CRECIMIENTO",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          semilleroStages.forEach { stage ->
            SemilleroStageCard(stage = stage)
          }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
          text = "PALABRA DE SIEMBRA",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          semilleroVerses.forEachIndexed { index, verse ->
            val selected = index == selectedVerseIndex
            FilterChip(
              selected = selected,
              onClick = { selectedVerseIndex = index },
              label = {
                Text(
                  text = verse.label,
                  style = MaterialTheme.typography.labelMedium,
                )
              },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                  containerColor = MaterialTheme.colorScheme.surface,
                  labelColor = MaterialTheme.colorScheme.onSurface,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = MaterialTheme.colorScheme.outline,
                  selectedBorderColor = MaterialTheme.colorScheme.primary,
                ),
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val activeVerse = semilleroVerses[selectedVerseIndex]
        Card(
          modifier = Modifier.fillMaxWidth().testTag("semillero_verse_card"),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "\"${activeVerse.text}\"",
              style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = activeVerse.reference,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onGoToBible,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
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
            Text("Leer Biblia", color = MaterialTheme.colorScheme.primary)
          }

          Button(
            onClick = onGoToServices,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Icon(
              imageVector = Icons.Filled.CalendarMonth,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Ver Horarios")
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }
}

@Composable
private fun SemilleroStageCard(stage: SemilleroStage) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag("semillero_stage_${stage.number}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          modifier = Modifier.size(40.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = stage.number,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stage.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stage.subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = stage.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
