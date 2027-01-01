package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bible.ConcordanceTermItem
import com.example.bible.ConcordanceTextUtils
import com.example.bible.ConcordanceUiState
import com.example.bible.ConcordanceVerseEntry
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConcordanceScreen(
  state: ConcordanceUiState,
  onQueryChange: (String) -> Unit,
  onSubmitSearch: () -> Unit,
  onClearSearch: () -> Unit,
  onSelectTerm: (ConcordanceTermItem) -> Unit,
  onLoadMoreVerses: () -> Unit,
  onOpenVerseInBible: (bookId: Int, chapter: Int, verse: Int) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Concordancia",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("concordancia_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Regresar",
              tint = MaterialTheme.colorScheme.onSurface,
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
    ConcordanceContent(
      state = state,
      onQueryChange = onQueryChange,
      onSubmitSearch = onSubmitSearch,
      onClearSearch = onClearSearch,
      onSelectTerm = onSelectTerm,
      onLoadMoreVerses = onLoadMoreVerses,
      onOpenVerseInBible = onOpenVerseInBible,
      showHeaderTitle = true,
      modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConcordanceContent(
  state: ConcordanceUiState,
  onQueryChange: (String) -> Unit,
  onSubmitSearch: () -> Unit,
  onClearSearch: () -> Unit,
  onSelectTerm: (ConcordanceTermItem) -> Unit,
  onLoadMoreVerses: () -> Unit,
  onOpenVerseInBible: (bookId: Int, chapter: Int, verse: Int) -> Unit,
  showHeaderTitle: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val listState = rememberLazyListState()
  val focusManager = LocalFocusManager.current
  var showAllTerms by remember(state.searchQuery) { mutableStateOf(false) }

  // Reiniciar scroll al principio cuando cambie el término seleccionado
  LaunchedEffect(state.selectedTerm?.normalizedTerm, state.verses.size) {
    if (state.selectedTerm != null) {
      listState.scrollToItem(0)
    }
  }

  // Renderizado progresivo automático al acercarse al final de la lista
  val shouldLoadMore by
    remember(state.hasMoreVerses, state.visibleVerses.size) {
      derivedStateOf {
        if (!state.hasMoreVerses) return@derivedStateOf false
        val layoutInfo = listState.layoutInfo
        val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        lastVisible >= (layoutInfo.totalItemsCount - 4).coerceAtLeast(0)
      }
    }

  LaunchedEffect(shouldLoadMore) {
    if (shouldLoadMore) {
      onLoadMoreVerses()
    }
  }

  val displayedTerms =
    remember(state.matchingTerms, showAllTerms, state.searchQuery) {
      val maxInitial = if (state.searchQuery.isBlank()) 18 else 24
      if (showAllTerms || state.matchingTerms.size <= maxInitial) {
        state.matchingTerms
      } else {
        state.matchingTerms.take(maxInitial)
      }
    }

  BoxWithConstraints(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    val horizontalPadding = if (maxWidth < 380.dp) 16.dp else 20.dp

    LazyColumn(
      state = listState,
      modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().testTag("concordancia_list"),
      contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (showHeaderTitle) {
        item(key = "concordance_header", contentType = "header") {
          PageTitleHeader(
            title = "Concordancia",
            eyebrow = "ÍNDICE BÍBLICO ALFABÉTICO",
            trailingContent = {
              if (state.totalIndexedVerses > 0) {
                InfoBadgePill(
                  text = "${state.totalIndexedVerses} versículos",
                  icon = Icons.Filled.SortByAlpha,
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.primary,
                )
              }
            },
            modifier = Modifier.testTag("concordancia_header"),
          )
        }
      }

      // Barra de búsqueda superior
      item(key = "concordance_search_bar", contentType = "search_bar") {
        OutlinedTextField(
          value = state.searchQuery,
          onValueChange = onQueryChange,
          placeholder = {
            Text(
              text = "Buscar palabra o palabras...",
              style = MaterialTheme.typography.bodyMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          },
          trailingIcon = {
            if (state.searchQuery.isNotEmpty()) {
              IconButton(
                onClick = onClearSearch,
                modifier = Modifier.testTag("concordancia_clear_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Limpiar búsqueda",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions =
            KeyboardActions(
              onSearch = {
                focusManager.clearFocus()
                onSubmitSearch()
              }
            ),
          shape = RoundedCornerShape(16.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surface,
              unfocusedContainerColor = MaterialTheme.colorScheme.surface,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            ),
          modifier = Modifier.fillMaxWidth().testTag("concordancia_search_input"),
        )
      }

      if (state.isLoadingIndex) {
        item(key = "concordance_loading") {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "Preparando índice de concordancia...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        // Lista de términos coincidentes
        if (state.matchingTerms.isNotEmpty()) {
          item(key = "concordance_terms_section", contentType = "terms_section") {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text =
                      if (state.searchQuery.isBlank()) {
                        "Términos bíblicos (${state.matchingTerms.size})"
                      } else {
                        "Términos coincidentes (${state.matchingTerms.size})"
                      },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                  if (state.matchingTerms.size > displayedTerms.size || showAllTerms) {
                    TextButton(
                      onClick = { showAllTerms = !showAllTerms },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                      Text(
                        text = if (showAllTerms) "Ver menos" else "Ver todos",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  displayedTerms.forEach { term ->
                    val isSelected = state.selectedTerm?.normalizedTerm == term.normalizedTerm
                    ConcordanceTermChip(
                      term = term,
                      selected = isSelected,
                      onClick = {
                        focusManager.clearFocus()
                        onSelectTerm(term)
                      },
                    )
                  }
                }
              }
            }
          }
        }

        // Resultados alfabéticos o estados vacío / guía
        when {
          state.hasNoResults -> {
            item(key = "concordance_no_results", contentType = "empty_state") {
              Card(
                modifier = Modifier.fillMaxWidth().testTag("concordancia_empty_state"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Icon(
                    imageVector = Icons.Filled.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                  )
                  Spacer(modifier = Modifier.height(10.dp))
                  Text(
                    text = "No se encontraron versículos para \"${state.searchQuery.trim()}\"",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text =
                      "Intenta con otra palabra clave (por ejemplo: amor, fe, paz, esperanza) o combina palabras más generales.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          }

          state.selectedTerm == null -> {
            item(key = "concordance_prompt", contentType = "prompt") {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                      )
                    }
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Text(
                    text =
                      "Toca cualquier término arriba o escribe una o varias palabras (como \"paz corazón\") para ver todos los versículos ordenados alfabéticamente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
          }

          else -> {
            item(key = "concordance_results_header", contentType = "results_header") {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text =
                    "${state.verses.size} versículo${if (state.verses.size == 1) "" else "s"} · Orden alfabético",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onBackground,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                InfoBadgePill(
                  text = state.selectedTerm.displayTerm,
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.primary,
                )
              }
            }

            items(
              items = state.visibleVerses,
              key = { "${it.bookId}_${it.chapter}_${it.verse}" },
              contentType = { "concordance_verse_card" },
            ) { entry ->
              ConcordanceVerseResultCard(
                entry = entry,
                highlightTokens = state.activeHighlightTokens,
                exactWordOnly = state.exactWordHighlight,
                onClick = { onOpenVerseInBible(entry.bookId, entry.chapter, entry.verse) },
              )
            }

            if (state.hasMoreVerses) {
              item(key = "concordance_load_more", contentType = "load_more") {
                OutlinedButton(
                  onClick = onLoadMoreVerses,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                  modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                  Text(
                    text = "Mostrar más (${state.remainingVersesCount} restantes)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }

        item(key = "concordance_bottom_spacer") {
          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  }
}

@Composable
private fun ConcordanceTermChip(
  term: ConcordanceTermItem,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val containerColor =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
  val contentColor =
    if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
  val borderColor =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
  val countBgColor =
    if (selected) {
      MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
    } else {
      MaterialTheme.colorScheme.primaryContainer
    }
  val countTextColor =
    if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary

  Surface(
    onClick = onClick,
    modifier =
      Modifier.defaultMinSize(minHeight = 48.dp)
        .testTag("concordancia_term_${term.normalizedTerm}"),
    shape = RoundedCornerShape(14.dp),
    color = containerColor,
    contentColor = contentColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = term.displayTerm,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (selected || term.isCombination) FontWeight.Bold else FontWeight.Medium,
      )
      Surface(
        shape = RoundedCornerShape(50),
        color = countBgColor,
      ) {
        Text(
          text = "${term.count}",
          style = MaterialTheme.typography.labelSmall,
          color = countTextColor,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
      }
    }
  }
}

@Composable
private fun ConcordanceVerseResultCard(
  entry: ConcordanceVerseEntry,
  highlightTokens: List<String>,
  exactWordOnly: Boolean,
  onClick: () -> Unit,
) {
  val highlightColor = MaterialTheme.colorScheme.primary
  val highlightedText =
    remember(entry.text, highlightTokens, exactWordOnly, highlightColor) {
      buildHighlightedVerseText(
        verseText = entry.text,
        tokens = highlightTokens,
        exactWordOnly = exactWordOnly,
        highlightColor = highlightColor,
      )
    }

  Card(
    onClick = onClick,
    modifier =
      Modifier.fillMaxWidth()
        .testTag("concordancia_verse_${entry.bookId}_${entry.chapter}_${entry.verse}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = entry.reference,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = "Leer en Biblia",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = highlightedText,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

private fun buildHighlightedVerseText(
  verseText: String,
  tokens: List<String>,
  exactWordOnly: Boolean,
  highlightColor: Color,
): AnnotatedString {
  val ranges =
    ConcordanceTextUtils.findHighlightRanges(
      originalText = verseText,
      queryTokens = tokens,
      exactWordOnly = exactWordOnly,
    )
  if (ranges.isEmpty()) return AnnotatedString(verseText)

  return buildAnnotatedString {
    var cursor = 0
    ranges.forEach { range ->
      if (range.first > cursor) {
        append(verseText.substring(cursor, range.first))
      }
      pushStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold))
      append(verseText.substring(range.first, range.last + 1))
      pop()
      cursor = range.last + 1
    }
    if (cursor < verseText.length) {
      append(verseText.substring(cursor))
    }
  }
}
