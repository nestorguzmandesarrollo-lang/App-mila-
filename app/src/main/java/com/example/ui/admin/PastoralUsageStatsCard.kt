package com.example.ui.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AppMemberUsageRecord
import com.example.model.CongregationUsageStats
import com.example.model.formatActiveDayKey
import com.example.model.formatPresenceElapsed

@Composable
fun PastoralUsageStatsCard(
  usageStats: CongregationUsageStats,
  modifier: Modifier = Modifier,
) {
  var isListExpanded by rememberSaveable { mutableStateOf(false) }
  val nowMillis = remember(usageStats) { System.currentTimeMillis() }
  val todayKey = remember(nowMillis) { formatActiveDayKey(nowMillis) }

  Card(
    modifier = modifier.fillMaxWidth().testTag("pastoral_usage_stats_card"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        1.dp,
        if (isListExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Analytics,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Estadísticas de Uso de la Congregación",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Resumen en tiempo real de actividad y dispositivos",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          UsageMetricTile(
            emoji = "🟢",
            value = usageStats.onlineNowCount.coerceAtLeast(1).toString(),
            label = "En línea ahora",
            emphasized = true,
            modifier = Modifier.weight(1f).testTag("usage_stat_online_now"),
          )
          UsageMetricTile(
            emoji = "📅",
            value = usageStats.activeTodayCount.coerceAtLeast(1).toString(),
            label = "Activos hoy",
            emphasized = false,
            modifier = Modifier.weight(1f).testTag("usage_stat_active_today"),
          )
          UsageMetricTile(
            emoji = "📱",
            value = usageStats.totalMembersCount.coerceAtLeast(1).toString(),
            label = "Total miembros",
            emphasized = false,
            modifier = Modifier.weight(1f).testTag("usage_stat_total_members"),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { isListExpanded = !isListExpanded }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("pastoral_usage_members_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text =
            if (isListExpanded) {
              "Ocultar actividad reciente y versiones"
            } else {
              "Ver actividad reciente y versiones (${usageStats.verifiedGoogleMembers.size} Gmail · ${usageStats.visitorMembers.size} visitantes)"
            },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector =
            if (isListExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription =
            if (isListExpanded) "Ocultar listado de miembros" else "Ver listado de miembros",
          tint = MaterialTheme.colorScheme.primary,
        )
      }

      AnimatedVisibility(visible = isListExpanded) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
              .testTag("pastoral_usage_members_list"),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

          // Sección 1: Miembros identificados con Gmail
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Miembros identificados con Gmail (${usageStats.verifiedGoogleMembers.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
              )
            }

            if (usageStats.verifiedGoogleMembers.isEmpty()) {
              Text(
                text = "Aún no hay congregantes vinculados con cuenta Google.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              usageStats.verifiedGoogleMembers.forEach { member ->
                MemberActivityRow(
                  member = member,
                  todayKey = todayKey,
                  nowMillis = nowMillis,
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

          // Sección 2: Dispositivos visitantes
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Smartphone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Dispositivos visitantes (${usageStats.visitorMembers.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
              )
            }

            if (usageStats.visitorMembers.isEmpty()) {
              Text(
                text = "No hay dispositivos visitantes sin vincular registrados.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              usageStats.visitorMembers.forEach { visitor ->
                MemberActivityRow(
                  member = visitor,
                  todayKey = todayKey,
                  nowMillis = nowMillis,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun UsageMetricTile(
  emoji: String,
  value: String,
  label: String,
  emphasized: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color =
      if (emphasized) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    border =
      BorderStroke(
        1.dp,
        if (emphasized) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = emoji,
        style = MaterialTheme.typography.labelLarge,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color =
          if (emphasized) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun MemberActivityRow(
  member: AppMemberUsageRecord,
  todayKey: String,
  nowMillis: Long,
) {
  val isActiveToday = member.diaActivo == todayKey

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (member.fotoUrl.isNotBlank()) {
        AsyncImage(
          model = member.fotoUrl,
          contentDescription = "Foto de perfil de ${member.nombre}",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
        )
      } else {
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(
                if (member.isVerifiedGoogleMember) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector =
              when {
                member.isAdminRole -> Icons.Filled.AdminPanelSettings
                member.isVerifiedGoogleMember -> Icons.Filled.Person
                else -> Icons.Filled.Smartphone
              },
            contentDescription = null,
            tint =
              if (member.isVerifiedGoogleMember) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = member.nombre,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
          ) {
            Text(
              text = "v${member.versionApp}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }

        if (member.correo.isNotBlank()) {
          Text(
            text = member.correo,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        val todayTag = if (isActiveToday) " · Hoy" else ""
        Text(
          text =
            "${member.modeloDispositivo} • ${formatPresenceElapsed(member.ultimaConexionMillis, nowMillis)}$todayTag",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
