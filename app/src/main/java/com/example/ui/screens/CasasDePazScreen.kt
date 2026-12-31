package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CasaDePazItem
import com.example.model.ChurchData
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CasasDePazScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()
  val scrollState = rememberScrollState()

  val shareAllAction = {
    val text = buildString {
      appendLine("Casas de Paz - Lazos de amor")
      appendLine()
      ChurchData.casasDePaz.forEach { casa ->
        appendLine("• ${casa.name}: ${casa.address}")
        appendLine("  Horario: ${casa.scheduleText}")
      }
    }
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Casas de Paz - Lazos de amor")
        putExtra(Intent.EXTRA_TEXT, text)
      }
    context.startActivity(Intent.createChooser(intent, "Compartir Casas de Paz"))
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Casas de Paz",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("casas_de_paz_back_button"),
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
            onClick = shareAllAction,
            modifier = Modifier.testTag("casas_de_paz_share_all"),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = "Compartir Casas de Paz",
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
          title = "Casas de Paz",
          subtitle = "Iglesia en los hogares",
          eyebrow = "Lazos de amor • Grupos Familiares",
          modifier = Modifier.testTag("casas_de_paz_header"),
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Banner informativo en guinda
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = Color.Transparent,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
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
                .padding(18.dp)
          ) {
            Row(verticalAlignment = Alignment.Top) {
              Surface(
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Un lugar de paz cerca de ti",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text =
                    "Nuestras Casas de Paz son reuniones semanales en hogares para compartir la Palabra de Dios, orar por las familias y crecer en comunidad.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          ChurchData.casasDePaz.forEachIndexed { index, casa ->
            CasaDePazDetailCard(
              index = index + 1,
              casa = casa,
              onCopyAddress = {
                clipboardManager.setText(AnnotatedString("${casa.name}: ${casa.address}"))
                coroutineScope.launch {
                  snackbarHostState.showSnackbar("Dirección copiada al portapapeles")
                }
              },
              onOpenMap = { openCasaInMaps(context, casa.mapsQuery) },
              onShare = {
                val invite =
                  "Te invitamos a ${casa.name} de Lazos de amor.\nDirección: ${casa.address}\nHorario: ${casa.scheduleText}"
                val intent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, invite)
                  }
                context.startActivity(Intent.createChooser(intent, "Compartir ${casa.name}"))
              },
            )
          }
        }

        Spacer(modifier = Modifier.height(22.dp))
      }
    }
  }
}

@Composable
private fun CasaDePazDetailCard(
  index: Int,
  casa: CasaDePazItem,
  onCopyAddress: () -> Unit,
  onOpenMap: () -> Unit,
  onShare: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag("casa_de_paz_card_$index"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          modifier = Modifier.size(42.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.primary,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "0$index",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = casa.name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(4.dp))
          InfoBadgePill(
            text = casa.scheduleText,
            icon = Icons.Filled.Schedule,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
          )
        }

        IconButton(onClick = onCopyAddress) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = "Copiar dirección de ${casa.name}",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(12.dp))

      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Filled.LocationOn,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "DIRECCIÓN",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = casa.address,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onOpenMap,
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
          shape = RoundedCornerShape(12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Icon(
            imageVector = Icons.Filled.Map,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Ver mapa", style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
          onClick = onShare,
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        ) {
          Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Invitar",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}

private fun openCasaInMaps(context: Context, query: String) {
  val encoded = Uri.encode(query)
  val mapsIntent =
    Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")).apply {
      setPackage("com.google.android.apps.maps")
    }
  val webIntent =
    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded"))
  runCatching {
    if (mapsIntent.resolveActivity(context.packageManager) != null) {
      context.startActivity(mapsIntent)
    } else {
      context.startActivity(webIntent)
    }
  }.onFailure {
    runCatching { context.startActivity(webIntent) }
  }
}
