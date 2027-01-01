package com.example.bible

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

data class ConcordanceSharePayload(
  val fullMessage: String,
  val webUrlMessage: String,
  val webUrl: String,
  val wasTruncatedForWebUrl: Boolean,
  val totalVersesCount: Int,
  val webIncludedVersesCount: Int,
)

data class ConcordanceShareDispatchResult(
  val launched: Boolean,
  val copiedFullTextToClipboard: Boolean,
  val statusMessage: String? = null,
)

object ConcordanceShareHelper {
  const val WEB_URL_SAFE_CHAR_LIMIT = 3500

  fun encodeUriComponent(value: String): String =
    URLEncoder.encode(value, "UTF-8").replace("+", "%20")

  fun buildPayload(
    term: ConcordanceTermItem?,
    definition: ConcordanceBiblicalDefinition?,
    allSortedVerses: List<ConcordanceVerseEntry>?,
    webCharLimit: Int = WEB_URL_SAFE_CHAR_LIMIT,
  ): ConcordanceSharePayload? {
    if (term == null) return null

    return runCatching {
      val safeVerses =
        allSortedVerses
          .orEmpty()
          .filter { it.bookName.isNotBlank() && it.text.isNotBlank() && it.chapter > 0 && it.verse > 0 }

      val resolvedDefinition =
        definition ?: ConcordanceDictionary.resolve(term = term, verses = safeVerses)
      val wordTitle =
        resolvedDefinition?.wordDisplay?.takeIf { it.isNotBlank() }
          ?: formatCapitalized(term.displayTerm.ifBlank { term.normalizedTerm })
      if (wordTitle.isBlank()) return@runCatching null

      val totalCount =
        when {
          safeVerses.isNotEmpty() -> safeVerses.size
          resolvedDefinition != null && resolvedDefinition.occurrenceCount > 0 ->
            resolvedDefinition.occurrenceCount
          else -> term.count.coerceAtLeast(0)
        }
      val countLabel = if (totalCount == 1) "1 aparición" else "$totalCount apariciones"

      // Bloque 1: Encabezado
      val headerBlock =
        buildString {
          appendLine("*Concordancia - Lazos de amor*")
          append("*$wordTitle* ($countLabel)")
        }

      // Bloque 2: Contenido completo de la tarjeta de descripción bíblica
      val definitionText = resolvedDefinition?.description?.trim().orEmpty()
      val rootText = resolvedDefinition?.originalRootLine?.trim().orEmpty()
      val definitionBlock =
        buildString {
          if (definitionText.isNotEmpty()) {
            append(definitionText)
          }
          if (rootText.isNotEmpty()) {
            if (isNotEmpty()) appendLine()
            append("*Raíz original:* $rootText")
          }
        }

      // Bloque 3: Todos los versículos ordenados alfabéticamente en español
      val verseLines =
        safeVerses.map { entry ->
          val cleanRef = entry.reference.trim()
          val cleanBody = entry.text.trim()
          "*$cleanRef:* $cleanBody"
        }

      val prefixWithoutVerses =
        buildString {
          append(headerBlock)
          if (definitionBlock.isNotBlank()) {
            appendLine()
            appendLine()
            append(definitionBlock)
          }
          if (verseLines.isNotEmpty()) {
            appendLine()
            appendLine()
            append("*Versículos en orden alfabético ($totalCount):*")
          }
        }

      val fullMessage =
        buildString {
          append(prefixWithoutVerses)
          verseLines.forEach { line ->
            appendLine()
            append(line)
          }
        }

      val safeLimit = webCharLimit.coerceAtLeast(400)
      val (webMessage, wasTruncated, includedCount) =
        buildSafeWebUrlMessage(
          prefixWithoutVerses = prefixWithoutVerses,
          verseLines = verseLines,
          fullMessage = fullMessage,
          totalVerses = verseLines.size,
          maxCharsBeforeEncoding = safeLimit,
        )

      ConcordanceSharePayload(
        fullMessage = fullMessage,
        webUrlMessage = webMessage,
        webUrl = "https://wa.me/?text=${encodeUriComponent(webMessage)}",
        wasTruncatedForWebUrl = wasTruncated,
        totalVersesCount = verseLines.size,
        webIncludedVersesCount = includedCount,
      )
    }.getOrNull()
  }

  private fun buildSafeWebUrlMessage(
    prefixWithoutVerses: String,
    verseLines: List<String>,
    fullMessage: String,
    totalVerses: Int,
    maxCharsBeforeEncoding: Int,
  ): Triple<String, Boolean, Int> {
    if (fullMessage.length <= maxCharsBeforeEncoding) {
      return Triple(fullMessage, false, totalVerses)
    }

    val footer =
      "\n\n_(Estudio completo con $totalVerses versículos copiado al portapapeles para pegar en WhatsApp)_"
    val builder = StringBuilder()

    if (prefixWithoutVerses.length + footer.length <= maxCharsBeforeEncoding) {
      builder.append(prefixWithoutVerses)
    } else {
      val maxPrefix = (maxCharsBeforeEncoding - footer.length).coerceAtLeast(80)
      builder.append(prefixWithoutVerses.take(maxPrefix).trimEnd())
      builder.append(footer)
      return Triple(builder.toString(), true, 0)
    }

    var included = 0
    for (line in verseLines) {
      val candidateLength = builder.length + 1 + line.length + footer.length
      if (candidateLength <= maxCharsBeforeEncoding) {
        builder.append('\n').append(line)
        included++
      } else {
        break
      }
    }

    builder.append(footer)
    return Triple(builder.toString(), true, included)
  }

  fun shareViaWhatsApp(
    context: Context,
    term: ConcordanceTermItem?,
    definition: ConcordanceBiblicalDefinition?,
    allSortedVerses: List<ConcordanceVerseEntry>?,
  ): ConcordanceShareDispatchResult {
    val payload = buildPayload(term, definition, allSortedVerses)
      ?: return ConcordanceShareDispatchResult(
        launched = false,
        copiedFullTextToClipboard = false,
        statusMessage = "No hay contenido válido para compartir en este momento.",
      )

    // 1. Contenedor móvil nativo: enviar texto íntegro directamente a WhatsApp si está instalado
    val nativePackages = listOf("com.whatsapp", "com.whatsapp.w4b")
    for (pkg in nativePackages) {
      val directIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_TEXT, payload.fullMessage)
          setPackage(pkg)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      val canResolve =
        runCatching { directIntent.resolveActivity(context.packageManager) != null }
          .getOrDefault(false)
      if (canResolve && runCatching { context.startActivity(directIntent) }.isSuccess) {
        return ConcordanceShareDispatchResult(
          launched = true,
          copiedFullTextToClipboard = false,
          statusMessage = null,
        )
      }
    }

    // 2. Fallback por enlace web oficial de WhatsApp (https://wa.me/?text=...)
    val webIntent =
      Intent(Intent.ACTION_VIEW, Uri.parse(payload.webUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val canResolveWeb =
      runCatching { webIntent.resolveActivity(context.packageManager) != null }
        .getOrDefault(false)
    if (canResolveWeb) {
      var copiedToClipboard = false
      var notice: String? = null
      if (payload.wasTruncatedForWebUrl) {
        copiedToClipboard =
          copyToClipboard(context, "Concordancia - Lazos de amor", payload.fullMessage)
        notice =
          if (copiedToClipboard) {
            "El estudio completo (${payload.totalVersesCount} versículos) ya se copió al portapapeles para pegarlo en WhatsApp."
          } else {
            "Se abrió WhatsApp con la primera parte del estudio."
          }
      }
      if (runCatching { context.startActivity(webIntent) }.isSuccess) {
        return ConcordanceShareDispatchResult(
          launched = true,
          copiedFullTextToClipboard = copiedToClipboard,
          statusMessage = notice,
        )
      }
    }

    // 3. Fallback nativo del selector del sistema con el texto completo sin recortar
    val chooserIntent =
      Intent.createChooser(
        Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_TEXT, payload.fullMessage)
        },
        "Enviar estudio de Concordancia por WhatsApp",
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    if (runCatching { context.startActivity(chooserIntent) }.isSuccess) {
      return ConcordanceShareDispatchResult(
        launched = true,
        copiedFullTextToClipboard = false,
        statusMessage = null,
      )
    }

    // 4. Respaldo final al portapapeles si no hay actividad disponible
    val copiedFallback = copyToClipboard(context, "Concordancia - Lazos de amor", payload.fullMessage)
    return ConcordanceShareDispatchResult(
      launched = false,
      copiedFullTextToClipboard = copiedFallback,
      statusMessage =
        if (copiedFallback) {
          "Estudio completo copiado al portapapeles para pegarlo en WhatsApp."
        } else {
          "No se encontró WhatsApp o navegador para compartir el estudio."
        },
    )
  }

  private fun copyToClipboard(
    context: Context,
    label: String,
    text: String,
  ): Boolean =
    runCatching {
      val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return@runCatching false
      clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
      true
    }.getOrDefault(false)

  private fun formatCapitalized(raw: String): String {
    val clean = raw.trim()
    if (clean.isEmpty()) return ""
    return clean.replaceFirstChar { ch ->
      if (ch.isLowerCase()) ch.titlecase(java.util.Locale.forLanguageTag("es")) else ch.toString()
    }
  }
}
