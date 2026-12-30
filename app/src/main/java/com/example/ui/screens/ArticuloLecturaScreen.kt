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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ArticleCatalog
import com.example.model.ChurchArticle
import com.example.ui.components.InfoBadgePill

@Composable
fun ArticuloLecturaScreen(
  article: ChurchArticle,
  fontSizeSp: Float,
  onIncreaseFontSize: () -> Unit,
  onDecreaseFontSize: () -> Unit,
  onOpenBibleReference: (bookId: Int, chapter: Int, verse: Int) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val scrollState = rememberScrollState()

  val shareArticleAction = {
    val shareText = buildString {
      appendLine("${article.type.badgeLabel}: ${article.title}")
      appendLine("Mila Toluca • ${ArticleCatalog.COLLECTION_TITLE}")
      appendLine()
      appendLine("\"${article.verseText}\" — ${article.verseReference}")
      appendLine()
      article.paragraphs.forEach { paragraph ->
        appendLine(paragraph)
        appendLine()
      }
      appendLine("Aplicación práctica:")
      appendLine(article.practicalStep)
      appendLine()
      appendLine("Oración:")
      appendLine(article.prayer)
    }
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, article.title)
        putExtra(Intent.EXTRA_TEXT, shareText)
      }
    context.startActivity(Intent.createChooser(intent, "Compartir lectura"))
  }

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
  ) {
    // Barra superior de lectura manteniendo visible la navegación inferior
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 2.dp,
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("articulo_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Volver a Inicio",
              tint = MaterialTheme.colorScheme.primary,
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = article.type.badgeLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = article.title,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          TextButton(
            onClick = onDecreaseFontSize,
            modifier =
              Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("articulo_font_decrease"),
          ) {
            Text(
              text = "A-",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
          TextButton(
            onClick = onIncreaseFontSize,
            modifier =
              Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("articulo_font_increase"),
          ) {
            Text(
              text = "A+",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }

          IconButton(
            onClick = shareArticleAction,
            modifier = Modifier.testTag("articulo_share_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = "Compartir lectura",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
      }
    }

    BoxWithConstraints(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val horizontalPadding = if (maxWidth < 380.dp) 18.dp else 24.dp

      Column(
        modifier =
          Modifier.widthIn(max = 680.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = horizontalPadding, vertical = 20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          InfoBadgePill(
            text = article.type.badgeLabel.uppercase(),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
          )
          InfoBadgePill(
            text = "${article.readingTimeMinutes} min de lectura",
            icon = Icons.Filled.Schedule,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            borderColor = MaterialTheme.colorScheme.outline,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = article.title,
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = "${article.author} • ${ArticleCatalog.COLLECTION_TITLE}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Tarjeta de versículo base
        Card(
          modifier = Modifier.fillMaxWidth().testTag("articulo_verse_card"),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            Text(
              text = "\"${article.verseText}\"",
              fontSize = fontSizeSp.sp,
              lineHeight = (fontSizeSp * 1.5f).sp,
              fontStyle = FontStyle.Italic,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = article.verseReference,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = {
                onOpenBibleReference(
                  article.bibleBookId,
                  article.bibleChapter,
                  article.bibleVerse,
                )
              },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("articulo_open_bible_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Leer capítulo en la Biblia",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Cuerpo completo del artículo / reflexión
        Card(
          modifier = Modifier.fillMaxWidth().testTag("articulo_body_card"),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            article.paragraphs.forEach { paragraph ->
              Text(
                text = paragraph,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.58f).sp,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Aplicación práctica
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            InfoBadgePill(
              text = "PASO PRÁCTICO",
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = article.practicalStep,
              fontSize = (fontSizeSp - 0.5f).sp,
              lineHeight = ((fontSizeSp - 0.5f) * 1.5f).sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Oración final
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            Text(
              text = "Oración",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = article.prayer,
              fontSize = (fontSizeSp - 0.5f).sp,
              lineHeight = ((fontSizeSp - 0.5f) * 1.5f).sp,
              fontStyle = FontStyle.Italic,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
          onClick = onBack,
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp).testTag("articulo_done_back_button"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Text("Volver a Inicio", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}
