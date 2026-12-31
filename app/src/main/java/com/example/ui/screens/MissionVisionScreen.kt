package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ChurchData
import com.example.ui.components.ChurchEmblemImage
import com.example.ui.components.PageTitleHeader
import com.example.ui.components.bounceOnPress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissionVisionScreen(
  onOpenPlanSalvacion: () -> Unit = {},
  onBack: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  val scrollState = rememberScrollState()

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.statusBars,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "Misión y Visión",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Lazos de amor • Identidad y propósito",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("mision_vision_back_button"),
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
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .background(MaterialTheme.colorScheme.background),
      contentAlignment = Alignment.TopCenter,
    ) {
    val horizontalPadding = if (maxWidth < 380.dp) 18.dp else 24.dp
    val useTwoColumnStatements = maxWidth >= 560.dp

    Column(
      modifier =
        Modifier.widthIn(max = 720.dp)
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(horizontal = horizontalPadding, vertical = 20.dp),
    ) {
      PageTitleHeader(
        title = "Misión",
        subtitle = "Visión",
        eyebrow = "Identidad y Propósito",
        modifier = Modifier.testTag("mision_vision_header"),
      )

      Spacer(modifier = Modifier.height(20.dp))

      if (useTwoColumnStatements) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          StatementCard(
            badge = "NUESTRA MISIÓN",
            body = ChurchData.MISSION_TEXT,
            icon = Icons.Filled.LocalFireDepartment,
            highlighted = true,
            modifier = Modifier.weight(1f).testTag("mission_card"),
          )
          StatementCard(
            badge = "NUESTRA VISIÓN",
            body = ChurchData.VISION_TEXT,
            icon = Icons.Filled.Visibility,
            highlighted = false,
            modifier = Modifier.weight(1f).testTag("vision_card"),
          )
        }
      } else {
        StatementCard(
          badge = "NUESTRA MISIÓN",
          body = ChurchData.MISSION_TEXT,
          icon = Icons.Filled.LocalFireDepartment,
          highlighted = true,
          modifier = Modifier.testTag("mission_card"),
        )

        Spacer(modifier = Modifier.height(14.dp))

        StatementCard(
          badge = "NUESTRA VISIÓN",
          body = ChurchData.VISION_TEXT,
          icon = Icons.Filled.Visibility,
          highlighted = false,
          modifier = Modifier.testTag("vision_card"),
        )
      }

      Spacer(modifier = Modifier.height(26.dp))

      Text(
        text = "PILARES DE NUESTRA COMUNIDAD",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )

      Spacer(modifier = Modifier.height(12.dp))

      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ChurchData.valuePillars.forEachIndexed { index, pillar ->
          PillarCard(
            number = "0${index + 1}",
            title = pillar.title,
            description = pillar.description,
          )
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      val planInteraction = remember { MutableInteractionSource() }
      Button(
        onClick = onOpenPlanSalvacion,
        interactionSource = planInteraction,
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .bounceOnPress(planInteraction)
            .testTag("mission_plan_salvacion_button"),
        shape = RoundedCornerShape(16.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        Icon(
          imageVector = Icons.Filled.AutoAwesome,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Plan de Salvación y Oración de Fe",
          style = MaterialTheme.typography.labelLarge,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ChurchEmblemImage(size = 52.dp)
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = "Lazos de amor",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = ChurchData.NEIGHBORHOOD_DISPLAY,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
  }
}

@Composable
private fun StatementCard(
  badge: String,
  body: String,
  icon: ImageVector,
  highlighted: Boolean,
  modifier: Modifier = Modifier,
) {
  val contentColor =
    if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
  val badgeColor =
    if (highlighted) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
    else MaterialTheme.colorScheme.primaryContainer
  val badgeTextColor =
    if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = if (highlighted) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentColor = contentColor,
      ),
    border =
      if (highlighted) null
      else BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    elevation = CardDefaults.cardElevation(defaultElevation = if (highlighted) 4.dp else 1.dp),
  ) {
    val boxModifier =
      if (highlighted) {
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
      } else {
        Modifier.fillMaxWidth().padding(20.dp)
      }

    Box(modifier = boxModifier) {
      Column {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = badgeColor,
            contentColor = badgeTextColor,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Text(
            text = badge,
            style = MaterialTheme.typography.labelLarge,
            color = badgeTextColor,
            fontWeight = FontWeight.Bold,
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = body,
          style = MaterialTheme.typography.bodyLarge,
          color = contentColor,
        )
      }
    }
  }
}

@Composable
private fun PillarCard(
  number: String,
  title: String,
  description: String,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Surface(
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = number,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
