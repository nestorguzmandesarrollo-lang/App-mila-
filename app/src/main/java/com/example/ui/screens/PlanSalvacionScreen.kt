package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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

private data class SalvationStep(
  val number: String,
  val title: String,
  val explanation: String,
  val verseText: String,
  val verseRef: String,
)

private val salvationSteps =
  listOf(
    SalvationStep(
      number = "01",
      title = "El amor y el propósito de Dios",
      explanation =
        "Dios te ama personalmente y te creó para tener una relación cercana con Él, llena de paz, propósito y vida eterna.",
      verseText =
        "Pues Dios amó tanto al mundo que dio a su único Hijo, para que todo el que crea en él no se pierda, sino que tenga vida eterna.",
      verseRef = "Juan 3:16 (NTV)",
    ),
    SalvationStep(
      number = "02",
      title = "Nuestra necesidad de salvación",
      explanation =
        "Todos hemos pecado y nos hemos apartado de Dios. Nuestras buenas obras no bastan para restaurar esa relación por cuenta propia.",
      verseText =
        "Pues todos hemos pecado; nadie puede alcanzar la meta gloriosa establecida por Dios... Pues la paga que deja el pecado es la muerte, pero el regalo que Dios da es la vida eterna por medio de Cristo Jesús nuestro Señor.",
      verseRef = "Romanos 3:23; 6:23 (NTV)",
    ),
    SalvationStep(
      number = "03",
      title = "Jesús es el único camino",
      explanation =
        "Jesucristo murió en la cruz tomando nuestro lugar y resucitó al tercer día para darnos perdón completo y entrada libre al Padre.",
      verseText =
        "Pero Dios mostró el gran amor que nos tiene al enviar a Cristo a morir por nosotros cuando todavía éramos pecadores.",
      verseRef = "Romanos 5:8 • Juan 14:6 (NTV)",
    ),
    SalvationStep(
      number = "04",
      title = "Recibe el regalo por fe",
      explanation =
        "La salvación es gratuita. Solo necesitas arrepentirte con sinceridad, creer en Jesús y confesarlo como tu Señor y Salvador.",
      verseText =
        "Si declaras abiertamente que Jesús es el Señor y crees en tu corazón que Dios lo levantó de los muertos, serás salvo.",
      verseRef = "Romanos 10:9 (NTV)",
    ),
  )

private const val PRAYER_OF_FAITH_TEXT =
  "\"Señor Jesús, hoy reconozco que te necesito. Creo con todo mi corazón que eres el Hijo de Dios, que moriste en la cruz por mis pecados y que resucitaste al tercer día.\n\n" +
    "Te pido perdón por todas mis faltas y me arrepiento sinceramente. Hoy te abro las puertas de mi corazón y te recibo como mi único Señor y Salvador.\n\n" +
    "Toma el control de mi vida, escribe mi nombre en el Libro de la Vida y lléname de Tu Espíritu Santo para caminar cada día en Tu paz y Tu propósito. En el nombre de Jesús, amén.\""

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanSalvacionScreen(
  onBack: () -> Unit,
  onGoToBible: () -> Unit,
  onGoToServices: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val scrollState = rememberScrollState()
  var prayerCompleted by rememberSaveable { mutableStateOf(false) }

  val shareSalvationAction = {
    val shareText = buildString {
      appendLine("Plan de Salvación - Lazos de amor")
      appendLine()
      salvationSteps.forEach { step ->
        appendLine("${step.number}. ${step.title}")
        appendLine("\"${step.verseText}\" — ${step.verseRef}")
        appendLine()
      }
      appendLine("ORACIÓN DE FE:")
      appendLine(PRAYER_OF_FAITH_TEXT)
    }
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Plan de Salvación y Oración de Fe")
        putExtra(Intent.EXTRA_TEXT, shareText)
      }
    context.startActivity(Intent.createChooser(intent, "Compartir Plan de Salvación"))
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Plan de Salvación",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("salvation_back_button"),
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
            onClick = shareSalvationAction,
            modifier = Modifier.testTag("salvation_share_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = "Compartir Plan de Salvación",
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
          title = "Plan de Salvación",
          subtitle = "El mensaje de Jesús para tu vida",
          eyebrow = "Buenas Nuevas",
          modifier = Modifier.testTag("salvation_header"),
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text =
            "Dios tiene un propósito eterno para ti. Conoce en cuatro pasos sencillos cómo recibir el perdón, la paz y la vida nueva en Cristo Jesús.",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 4 pasos del Plan de Salvación de Jesús
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          salvationSteps.forEach { step ->
            SalvationStepCard(step = step)
          }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Tarjeta principal de la Oración de Fe
        Card(
          modifier = Modifier.fillMaxWidth().testTag("prayer_of_faith_card"),
          shape = RoundedCornerShape(24.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = Color.Transparent,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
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
                .padding(22.dp)
          ) {
            Column {
              InfoBadgePill(
                text = "DA EL PASO HOY",
                icon = Icons.Filled.Favorite,
                containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                contentColor = MaterialTheme.colorScheme.onPrimary,
              )

              Spacer(modifier = Modifier.height(12.dp))

              Text(
                text = "Oración de Fe",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onPrimary,
              )

              Spacer(modifier = Modifier.height(6.dp))

              Text(
                text =
                  "Si deseas entregarle tu vida a Jesús hoy, haz esta oración en voz alta con todo tu corazón:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.90f),
              )

              Spacer(modifier = Modifier.height(16.dp))

              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                border =
                  BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)),
              ) {
                Text(
                  text = PRAYER_OF_FAITH_TEXT,
                  style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                  color = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.padding(16.dp),
                )
              }

              Spacer(modifier = Modifier.height(18.dp))

              Button(
                onClick = { prayerCompleted = true },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp).testTag("pray_decision_button"),
                shape = RoundedCornerShape(14.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onPrimary,
                    contentColor = MaterialTheme.colorScheme.primary,
                  ),
              ) {
                Icon(
                  imageVector =
                    if (prayerCompleted) Icons.Filled.CheckCircle else Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text =
                    if (prayerCompleted) "¡Decisión confirmada! Amén"
                    else "Hice esta oración hoy",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        AnimatedVisibility(
          visible = prayerCompleted,
          enter = expandVertically() + fadeIn(),
        ) {
          Column {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
              modifier = Modifier.fillMaxWidth().testTag("salvation_welcome_card"),
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            ) {
              Column(modifier = Modifier.padding(18.dp)) {
                Text(
                  text = "¡Bienvenido a la familia de Dios!",
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text =
                    "\"Esto significa que todo el que pertenece a Cristo se ha convertido en una persona nueva. La vida antigua ha pasado; ¡una nueva vida ha comenzado!\" — 2 Corintios 5:17 (NTV)",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text =
                    "Nos encantaría acompañarte en tus primeros pasos en la fe. Te esperamos en nuestros servicios y discipulados en Lazos de amor.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  OutlinedButton(
                    onClick = onGoToBible,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.MenuBook,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Leer Biblia", color = MaterialTheme.colorScheme.primary)
                  }
                  Button(
                    onClick = onGoToServices,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                      ),
                  ) {
                    Text("Ver Servicios")
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
          onClick = shareSalvationAction,
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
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
            text = "Compartir Plan de Salvación",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }
}

@Composable
private fun SalvationStepCard(step: SalvationStep) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag("salvation_step_${step.number}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          modifier = Modifier.size(38.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = step.number,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = step.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = step.explanation,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
          Text(
            text = "\"${step.verseText}\"",
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = step.verseRef,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
