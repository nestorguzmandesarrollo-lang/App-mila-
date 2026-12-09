package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.LocationConfig
import com.example.model.ScheduleFilter
import com.example.model.ScheduleItem
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader

@Composable
fun ServicesScreen(
  schedules: List<ScheduleItem>,
  allSchedules: List<ScheduleItem>,
  locationConfig: LocationConfig,
  selectedFilter: ScheduleFilter,
  expandedScheduleId: String?,
  todayDayOfWeek: Int,
  onSelectFilter: (ScheduleFilter) -> Unit,
  onToggleExpand: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  val shareScheduleAction = {
    val shareBody = buildShareScheduleText(allSchedules, locationConfig.fullAddress)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Horarios - Casa de Paz")
        putExtra(Intent.EXTRA_TEXT, shareBody)
      }
    context.startActivity(Intent.createChooser(intent, "Compartir horarios"))
  }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    val horizontalPadding = if (maxWidth < 380.dp) 18.dp else 24.dp

    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Column {
          PageTitleHeader(
            title = "Servicios y Discipulados",
            eyebrow = "Agenda Semanal",
            trailingContent = {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
              ) {
                IconButton(
                  onClick = shareScheduleAction,
                  modifier = Modifier.testTag("header_share_schedule_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = "Compartir horarios",
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            },
            modifier = Modifier.testTag("services_header"),
          )

          Spacer(modifier = Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ScheduleFilter.entries.forEach { filter ->
              val selected = filter == selectedFilter
              FilterChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                label = {
                  Text(
                    text = filter.label,
                    style = MaterialTheme.typography.labelLarge,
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
                modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
              )
            }
          }
        }
      }

      items(items = schedules, key = { it.id }) { item ->
        val isToday = item.dayOfWeekCalendar == todayDayOfWeek
        val isExpanded = expandedScheduleId == item.id

        ScheduleDayCard(
          item = item,
          isToday = isToday,
          isExpanded = isExpanded,
          onClick = { onToggleExpand(item.id) },
        )
      }

      item {
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(
          onClick = shareScheduleAction,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("share_schedule_button"),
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
            text = "Compartir horarios de la semana",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleDayCard(
  item: ScheduleItem,
  isToday: Boolean,
  isExpanded: Boolean,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("schedule_card_${item.id}"),
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    border =
      BorderStroke(
        width = if (isToday) 1.5.dp else 1.dp,
        color =
          if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isToday) 3.dp else 1.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
      ) {
        Surface(
          modifier = Modifier.width(56.dp),
          shape = RoundedCornerShape(14.dp),
          color =
            if (isToday) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.primaryContainer,
          contentColor =
            if (isToday) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.primary,
        ) {
          Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = item.dayShort,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            if (isToday) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "HOY",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = item.dayName,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Icon(
              imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = if (isExpanded) "Ocultar detalles" else "Ver detalles",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }

          Spacer(modifier = Modifier.height(2.dp))

          Text(
            text = item.title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Text(
            text = item.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(modifier = Modifier.height(10.dp))

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (item.times.isNotEmpty()) {
              item.times.forEach { time ->
                InfoBadgePill(
                  text = time,
                  icon = Icons.Filled.Schedule,
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            } else {
              InfoBadgePill(
                text = "Reunión de sábado",
                icon = Icons.Filled.Schedule,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }

            InfoBadgePill(
              text = item.location,
              icon = Icons.Filled.LocationOn,
              containerColor = MaterialTheme.colorScheme.background,
              contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
              borderColor = MaterialTheme.colorScheme.outline,
            )
          }
        }
      }

      AnimatedVisibility(
        visible = isExpanded,
        enter =
          expandVertically(
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
          ) + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Column {
          Spacer(modifier = Modifier.height(12.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = item.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

private fun buildShareScheduleText(
  schedules: List<ScheduleItem>,
  fullAddress: String,
): String = buildString {
  appendLine("Servicios y Discipulados - Casa de Paz")
  appendLine("Dirección: $fullAddress")
  appendLine()
  schedules.forEach { item ->
    val timeText =
      if (item.times.isEmpty()) "Horario de sábado" else item.times.joinToString(" y ")
    appendLine("• ${item.dayName} ($timeText): ${item.title} (${item.subtitle}) — Ubicación: ${item.location}")
  }
}
