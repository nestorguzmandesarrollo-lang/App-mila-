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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AppDestination
import com.example.model.ChurchData
import com.example.model.ScheduleItem
import com.example.ui.components.ChurchEmblemImage
import com.example.ui.components.InfoBadgePill

@Composable
fun HomeScreen(
  todaySchedule: ScheduleItem,
  onNavigate: (AppDestination) -> Unit,
  modifier: Modifier = Modifier,
) {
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
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.height(12.dp))

      // Hero White Canvas with Emblem Image
      ChurchEmblemImage(
        size = 224.dp,
        modifier = Modifier.testTag("home_emblem_image"),
      )

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = "Casa de Paz",
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = ChurchData.NEIGHBORHOOD_DISPLAY,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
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

      Spacer(modifier = Modifier.height(24.dp))

      // Today's highlight card
      TodayHighlightCard(
        schedule = todaySchedule,
        onClick = { onNavigate(AppDestination.SERVICIOS) },
      )

      Spacer(modifier = Modifier.height(24.dp))

      // Quick navigation sheets
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "EXPLORA NUESTRA IGLESIA",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(start = 4.dp),
        )

        HomeNavigationCard(
          title = "Misión y Visión",
          subtitle = "Nuestro propósito, fe y pilares",
          icon = Icons.Filled.Favorite,
          testTag = "home_card_mision",
          onClick = { onNavigate(AppDestination.MISION) },
        )

        HomeNavigationCard(
          title = "Servicios y Discipulados",
          subtitle = "Horarios semanales de Lunes a Domingo",
          icon = Icons.Filled.CalendarMonth,
          testTag = "home_card_servicios",
          onClick = { onNavigate(AppDestination.SERVICIOS) },
        )

        HomeNavigationCard(
          title = "Ubicación",
          subtitle = "Calle Independencia No. 16 • Google Maps",
          icon = Icons.Filled.LocationOn,
          testTag = "home_card_ubicacion",
          onClick = { onNavigate(AppDestination.UBICACION) },
        )
      }

      Spacer(modifier = Modifier.height(20.dp))
    }
  }
}

@Composable
private fun TodayHighlightCard(
  schedule: ScheduleItem,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("home_today_card"),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        InfoBadgePill(
          text = "HOY • ${schedule.dayName.uppercase()}",
          icon = Icons.Filled.Schedule,
          containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
          contentColor = MaterialTheme.colorScheme.onPrimary,
        )
        if (schedule.times.isNotEmpty()) {
          Text(
            text = schedule.times.joinToString(" / "),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = schedule.title,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onPrimary,
      )

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = "${schedule.subtitle} • Ubicación: ${schedule.location}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
      )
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
    shape = RoundedCornerShape(16.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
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
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
