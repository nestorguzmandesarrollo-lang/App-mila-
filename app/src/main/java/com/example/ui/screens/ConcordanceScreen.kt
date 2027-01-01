package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.bible.ConcordanceBiblicalDefinition
import com.example.bible.ConcordanceDictionary
import com.example.bible.ConcordanceShareHelper
import com.example.bible.ConcordanceTermItem
import com.example.bible.ConcordanceTextUtils
import com.example.bible.ConcordanceUiState
import com.example.bible.ConcordanceVerseEntry
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader
import com.example.ui.components.WrapFlowRow
import kotlinx.coroutines.launch

private const val TERMS_PAGE_SIZE = 40

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConcordanceScreen(
  state: ConcordanceUiState,
  onEnsureLoaded: () -> Unit,
  onRetryIndex: () -> Unit,
  onQueryChange: (String) -> Unit,
  onSubmitSearch: () -> Unit,
  onClearSearch: () -> Unit,
  onSelectTerm: (ConcordanceTermItem) -> Unit,
  onClearSelectedTerm: () -> Unit,
  onLoadMoreVerses: () -> Unit,
  onOpenVerseInBible: (bookId: Int, chapter: Int, verse: Int) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  // Solo interceptar atrás cuando no hay palabra seleccionada (el contenido maneja la palabra seleccionada)
  BackHandler(enabled = state.selectedTerm == null, onBack = onBack)

  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
            onClick = {
              if (state.selectedTerm != null) onClearSelectedTerm() else onBack()
            },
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
      onEnsureLoaded = onEnsureLoaded,
      onRetryIndex = onRetryIndex,
      onQueryChange = onQueryChange,
      onSubmitSearch = onSubmitSearch,
      onClearSearch = onClearSearch,
      onSelectTerm = onSelectTerm,
      onClearSelectedTerm = onClearSelectedTerm,
      onLoadMoreVerses = onLoadMoreVerses,
      onOpenVerseInBible = onOpenVerseInBible,
      onShareStatusMessage = { msg ->
        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
      },
      showHeaderTitle = true,
      modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(),
    )
  }
}

@Composable
fun ConcordanceContent(
  state: ConcordanceUiState,
  onEnsureLoaded: () -> Unit,
  onRetryIndex: () -> Unit,
  onQueryChange: (String) -> Unit,
  onSubmitSearch: () -> Unit,
  onClearSearch: () -> Unit,
  onSelectTerm: (ConcordanceTermItem) -> Unit,
  onClearSelectedTerm: () -> Unit,
  onLoadMoreVerses: () -> Unit,
  onOpenVerseInBible: (bookId: Int, chapter: Int, verse: Int) -> Unit,
  onShareStatusMessage: ((String) -> Unit)? = null,
  showHeaderTitle: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val listState = rememberLazyListState()
  val focusManager = LocalFocusManager.current
  val context = LocalContext.current
  var visibleTermsLimit by remember(state.searchQuery) { mutableIntStateOf(TERMS_PAGE_SIZE) }
  var shareNoticeMessage by remember(state.selectedTerm?.normalizedTerm) { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    onEnsureLoaded()
  }

  BackHandler(enabled = state.selectedTerm != null) {
    onClearSelectedTerm()
  }

  // Reiniciar scroll al principio cuando cambie la palabra seleccionada
  LaunchedEffect(state.selectedTerm?.normalizedTerm) {
    if (state.selectedTerm != null) {
      runCatching { listState.scrollToItem(0) }
    }
  }

  // Carga progresiva automática al acercarse al final de los versículos visibles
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

  val visibleTerms =
    remember(state.matchingTerms, visibleTermsLimit) {
      if (state.matchingTerms.size <= visibleTermsLimit) {
        state.matchingTerms
      } else {
        state.matchingTerms.take(visibleTermsLimit)
      }
    }

  val resolvedDefinition =
    remember(state.selectedTerm?.normalizedTerm, state.selectedDefinition, state.verses) {
      val selected = state.selectedTerm ?: return@remember null
      state.selectedDefinition ?: ConcordanceDictionary.resolve(term = selected, verses = state.verses)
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
      verticalArrangement = Arrangement.spacedBy(10.dp),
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
              text = "Buscar palabra...",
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

      when {
        state.errorMessage != null -> {
          item(key = "concordance_error_state", contentType = "error_state") {
            Card(
              modifier = Modifier.fillMaxWidth().testTag("concordancia_error_state"),
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  imageVector = Icons.Filled.ErrorOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(34.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = state.errorMessage,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.SemiBold,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                  onClick = onRetryIndex,
                  shape = RoundedCornerShape(14.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                  modifier =
                    Modifier.defaultMinSize(minHeight = 48.dp)
                      .testTag("concordancia_retry_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Reintentar",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }

        state.isLoadingIndex -> {
          item(key = "concordance_loading", contentType = "loading") {
            Card(
              modifier = Modifier.fillMaxWidth().testTag("concordancia_loading_state"),
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                  text = "Preparando índice de Concordancia...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }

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
                  text = "No se encontraron resultados para \"${state.searchQuery.trim()}\"",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.SemiBold,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text =
                    "Intenta con otra palabra bíblica (por ejemplo: amor, fe, paz, gracia o esperanza).",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }

        state.selectedTerm == null -> {
          item(key = "concordance_terms_header", contentType = "terms_header") {
            Text(
              text =
                if (state.searchQuery.isBlank()) {
                  "Palabras del índice bíblico (${state.matchingTerms.size})"
                } else {
                  "Palabras coincidentes (${state.matchingTerms.size})"
                },
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            )
          }

          itemsIndexed(
            items = visibleTerms,
            key = { index, term -> "term_${term.normalizedTerm}_$index" },
            contentType = { _, _ -> "concordance_term_row" },
          ) { _, term ->
            ConcordanceTermRow(
              term = term,
              onClick = {
                focusManager.clearFocus()
                onSelectTerm(term)
              },
            )
          }

          if (state.matchingTerms.size > visibleTerms.size) {
            item(key = "concordance_terms_load_more", contentType = "load_more_terms") {
              val remainingTerms = state.matchingTerms.size - visibleTerms.size
              OutlinedButton(
                onClick = { visibleTermsLimit += TERMS_PAGE_SIZE },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
              ) {
                Text(
                  text = "Mostrar más palabras ($remainingTerms restantes)",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        else -> {
          val selectedTerm = state.selectedTerm
          val definition = resolvedDefinition

          item(key = "concordance_results_header", contentType = "results_header") {
            Card(
              modifier = Modifier.fillMaxWidth().testTag("concordancia_selected_header"),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
              elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = selectedTerm.displayTerm,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text =
                      "${state.verses.size} versículo${if (state.verses.size == 1) "" else "s"} · Orden alfabético",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                  )
                }
                Spacer(modifier = Modifier.width(10.dp))
                OutlinedButton(
                  onClick = onClearSelectedTerm,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier =
                    Modifier.defaultMinSize(minHeight = 48.dp)
                      .testTag("concordancia_change_word_button"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Cambiar palabra",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }

          if (definition != null && definition.description.isNotBlank()) {
            item(key = "concordance_biblical_definition", contentType = "biblical_definition") {
              ConcordanceBiblicalDefinitionCard(
                definition = definition,
                shareNoticeMessage = shareNoticeMessage,
                onShareWhatsApp = {
                  val result =
                    ConcordanceShareHelper.shareViaWhatsApp(
                      context = context,
                      term = selectedTerm,
                      definition = definition,
                      allSortedVerses = state.verses,
                    )
                  val msg = result.statusMessage
                  shareNoticeMessage = msg
                  if (!msg.isNullOrBlank()) {
                    onShareStatusMessage?.invoke(msg)
                  }
                },
              )
            }
          }

          itemsIndexed(
            items = state.visibleVerses,
            key = { index, item -> "${item.bookId}_${item.chapter}_${item.verse}_$index" },
            contentType = { _, _ -> "concordance_verse_card" },
          ) { _, entry ->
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

@Composable
private fun ConcordanceTermRow(
  term: ConcordanceTermItem,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier =
      Modifier.fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .testTag("concordancia_term_${term.normalizedTerm}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = term.displayTerm,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
      ) {
        Text(
          text =
            "${term.count} ${if (term.count == 1) "aparición" else "apariciones"}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = "Ver versículos",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
private fun ConcordanceBiblicalDefinitionCard(
  definition: ConcordanceBiblicalDefinition,
  shareNoticeMessage: String? = null,
  onShareWhatsApp: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag("concordancia_definition_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      InfoBadgePill(
        text = "DEFINICIÓN BÍBLICA",
        icon = Icons.AutoMirrored.Filled.MenuBook,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
        modifier = Modifier.testTag("concordancia_definition_pill"),
      )

      WrapFlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalSpacing = 8.dp,
        verticalSpacing = 6.dp,
      ) {
        Text(
          text = definition.wordDisplay,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.testTag("concordancia_definition_title"),
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text =
              "${definition.occurrenceCount} ${if (definition.occurrenceCount == 1) "aparición" else "apariciones"} en la Biblia",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = definition.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth().testTag("concordancia_definition_description"),
      )

      val originalRoot = definition.originalRootLine?.takeIf { it.isNotBlank() }
      if (originalRoot != null) {
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("concordancia_definition_root"),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Translate,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(top = 2.dp).size(15.dp),
            )
            Text(
              text = originalRoot,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      Button(
        onClick = onShareWhatsApp,
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("concordancia_share_whatsapp_button"),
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
          text = "Enviar por WhatsApp",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
      }

      if (!shareNoticeMessage.isNullOrBlank()) {
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("concordancia_share_status_banner"),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        ) {
          Text(
            text = shareNoticeMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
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
): AnnotatedString =
  runCatching {
    val ranges =
      ConcordanceTextUtils.findHighlightRanges(
        originalText = verseText,
        queryTokens = tokens,
        exactWordOnly = exactWordOnly,
      )
    if (ranges.isEmpty()) return@runCatching AnnotatedString(verseText)

    buildAnnotatedString {
      var cursor = 0
      ranges.forEach { range ->
        if (range.first in cursor..verseText.length && range.last < verseText.length) {
          if (range.first > cursor) {
            append(verseText.substring(cursor, range.first))
          }
          pushStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold))
          append(verseText.substring(range.first, range.last + 1))
          pop()
          cursor = range.last + 1
        }
      }
      if (cursor < verseText.length) {
        append(verseText.substring(cursor))
      }
    }
  }.getOrElse { AnnotatedString(verseText) }
