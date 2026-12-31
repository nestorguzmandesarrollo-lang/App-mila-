package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.DailyPrayerCatalog
import com.example.model.DailyPrayerItem

@Composable
fun OracionDelDiaHomeSection(
  cardWidth: Dp,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val prayers = DailyPrayerCatalog.prayers
  val rowState = rememberLazyListState()

  Column(
    modifier = modifier.fillMaxWidth().testTag("home_section_oracion_del_dia"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      InfoBadgePill(
        text = "ORACIÓN DEL DÍA",
        icon = Icons.Filled.Favorite,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "${prayers.size} oraciones • Desliza",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Medium,
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = "Oración del Día",
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 2.dp),
    )

    Spacer(modifier = Modifier.height(12.dp))

    LazyRow(
      state = rowState,
      modifier = Modifier.fillMaxWidth().testTag("home_oracion_del_dia_list"),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(end = 4.dp),
    ) {
      itemsIndexed(
        items = prayers,
        key = { _, item -> item.id },
        contentType = { _, _ -> "daily_prayer_card" },
      ) { index, prayer ->
        DailyPrayerCard(
          prayer = prayer,
          index = index,
          totalCount = prayers.size,
          onShareWhatsApp = { sharePrayerOnWhatsApp(context, prayer) },
          modifier = Modifier.width(cardWidth),
        )
      }
    }
  }
}

@Composable
private fun DailyPrayerCard(
  prayer: DailyPrayerItem,
  index: Int,
  totalCount: Int,
  onShareWhatsApp: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.testTag("prayer_card_${prayer.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          modifier = Modifier.weight(1f, fill = false),
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        ) {
          Text(
            text = prayer.category,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "${index + 1}/$totalCount",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = prayer.title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = prayer.prayerText,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Spacer(modifier = Modifier.height(12.dp))

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
          Text(
            text = "\"${prayer.verseText}\"",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontStyle = FontStyle.Italic,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = prayer.verseReference,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Button(
        onClick = onShareWhatsApp,
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("prayer_whatsapp_button_${prayer.id}"),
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
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Compartir por WhatsApp",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

private fun sharePrayerOnWhatsApp(
  context: Context,
  prayer: DailyPrayerItem,
) {
  val waUri = Uri.parse(DailyPrayerCatalog.buildWhatsAppShareUrl(prayer))
  val viewIntent =
    Intent(Intent.ACTION_VIEW, waUri).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

  val launchedUrl = runCatching { context.startActivity(viewIntent) }.isSuccess
  if (!launchedUrl) {
    val fallbackIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Oración del Día — ${prayer.title}")
        putExtra(Intent.EXTRA_TEXT, DailyPrayerCatalog.buildWhatsAppShareText(prayer))
      }
    runCatching {
      context.startActivity(
        Intent.createChooser(fallbackIntent, "Compartir por WhatsApp").apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      )
    }
  }
}
