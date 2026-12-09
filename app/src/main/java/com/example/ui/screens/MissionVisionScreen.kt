package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChurchData
import com.example.ui.components.ChurchEmblemImage
import com.example.ui.components.PageTitleHeader

@Composable
fun MissionVisionScreen(modifier: Modifier = Modifier) {
  val scrollState = rememberScrollState()

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 620.dp)
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
      PageTitleHeader(
        title = "Misión",
        subtitle = "Visión",
        eyebrow = "Identidad y Propósito",
        modifier = Modifier.testTag("mision_vision_header"),
      )

      Spacer(modifier = Modifier.height(20.dp))

      // Mission Hero Card (Crimson with crisp white text)
      StatementCard(
        badge = "NUESTRA MISIÓN",
        body = ChurchData.MISSION_TEXT,
        icon = Icons.Filled.LocalFireDepartment,
        highlighted = true,
        modifier = Modifier.testTag("mission_card"),
      )

      Spacer(modifier = Modifier.height(16.dp))

      // Vision Card (Pure White with crimson accents)
      StatementCard(
        badge = "NUESTRA VISIÓN",
        body = ChurchData.VISION_TEXT,
        icon = Icons.Filled.Visibility,
        highlighted = false,
        modifier = Modifier.testTag("vision_card"),
      )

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

      Spacer(modifier = Modifier.height(28.dp))

      // Subtle footer emblem sign-off
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ChurchEmblemImage(size = 56.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = "Casa de Paz",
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

      Spacer(modifier = Modifier.height(16.dp))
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
  val containerColor =
    if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background
  val contentColor =
    if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
  val badgeColor =
    if (highlighted) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
    else MaterialTheme.colorScheme.primaryContainer
  val badgeTextColor =
    if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = containerColor,
        contentColor = contentColor,
      ),
    border =
      if (highlighted) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    elevation = CardDefaults.cardElevation(defaultElevation = if (highlighted) 4.dp else 0.dp),
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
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

@Composable
private fun PillarCard(
  number: String,
  title: String,
  description: String,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onBackground,
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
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
