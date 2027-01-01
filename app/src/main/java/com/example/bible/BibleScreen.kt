package com.example.bible

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.InfoBadgePill
import com.example.ui.components.PageTitleHeader
import com.example.ui.components.bounceOnPress
import com.example.ui.screens.ConcordanceContent

@Composable
fun BibliaScreen(
  viewModel: BibleViewModel = viewModel(),
  concordanceViewModel: ConcordanceViewModel = viewModel(),
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val concordanceState by concordanceViewModel.uiState.collectAsStateWithLifecycle()
  var isConcordanceTab by remember { mutableStateOf(false) }
  val listState = rememberLazyListState()
  val focusManager = LocalFocusManager.current
  val context = LocalContext.current

  BackHandler(enabled = isConcordanceTab) {
    isConcordanceTab = false
  }

  // Desplazar automáticamente al versículo seleccionado cuando se elija o venga de búsqueda
  LaunchedEffect(state.selectedVerse, state.verses) {
    val targetVerse = state.selectedVerse ?: return@LaunchedEffect
    val index = state.verses.indexOfFirst { it.number == targetVerse }
    if (index >= 0) {
      listState.animateScrollToItem(index + 1)
    }
  }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    val horizontalPadding = if (maxWidth < 380.dp) 16.dp else 20.dp

    Column(
      modifier =
        Modifier.widthIn(max = 720.dp)
          .fillMaxSize()
          .imePadding()
          .padding(horizontal = horizontalPadding),
    ) {
      Spacer(modifier = Modifier.height(16.dp))

      // Selector de modo dentro de Biblia: Lectura | Concordancia
      BibleModeTabBar(
        isConcordanceSelected = isConcordanceTab,
        onSelectConcordance = { selected ->
          isConcordanceTab = selected
          if (selected) {
            concordanceViewModel.ensureIndexLoaded()
          }
        },
      )

      Spacer(modifier = Modifier.height(10.dp))

      if (isConcordanceTab) {
        ConcordanceContent(
          state = concordanceState,
          onEnsureLoaded = concordanceViewModel::ensureIndexLoaded,
          onRetryIndex = concordanceViewModel::retryIndex,
          onQueryChange = concordanceViewModel::updateSearchQuery,
          onSubmitSearch = concordanceViewModel::submitSearch,
          onClearSearch = concordanceViewModel::clearSearch,
          onSelectTerm = concordanceViewModel::selectTerm,
          onClearSelectedTerm = concordanceViewModel::clearSelectedTerm,
          onLoadMoreVerses = concordanceViewModel::loadMoreVerses,
          onOpenVerseInBible = { bookId, chapter, verse ->
            viewModel.openReference(bookId = bookId, chapter = chapter, verse = verse)
            isConcordanceTab = false
          },
          showHeaderTitle = true,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      } else {
        // Encabezado con versión bíblica activa y controles de tamaño de fuente
        PageTitleHeader(
          title = "Biblia",
          eyebrow = "${state.selectedTranslation.fullName} (${state.selectedTranslation.displayAcronym})",
          trailingContent = {
            FontSizeControlRow(
              fontSizeSp = state.fontSizeSp,
              onDecrease = viewModel::decreaseFontSize,
              onIncrease = viewModel::increaseFontSize,
            )
          },
          modifier = Modifier.testTag("biblia_header"),
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Selector limpio de las 2 versiones cristianas integradas (RVR y BLP)
        BibleTranslationSelectorBar(
          selectedTranslation = state.selectedTranslation,
          onSelectTranslation = viewModel::selectTranslation,
        )

        Spacer(modifier = Modifier.height(10.dp))

      // Buscador por palabras clave
      OutlinedTextField(
        value = state.searchQuery,
        onValueChange = viewModel::updateSearchQuery,
        placeholder = {
          Text(
            text = "Buscar libro, cita (Juan 3:16) o palabra (amor, fe)...",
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
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.searchQuery.isNotEmpty()) {
              IconButton(onClick = viewModel::clearSearch) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Limpiar búsqueda",
                )
              }
            }
            if (state.searchQuery.trim().length >= 2) {
              IconButton(
                onClick = {
                  focusManager.clearFocus()
                  viewModel.executeSearch()
                },
                modifier = Modifier.testTag("bible_search_submit"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                  contentDescription = "Buscar",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions =
          KeyboardActions(
            onSearch = {
              focusManager.clearFocus()
              viewModel.executeSearch()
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
        modifier = Modifier.fillMaxWidth().testTag("bible_search_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      if (state.hasSearched) {
        // Resultados de búsqueda
        BibleSearchResultsSection(
          isSearching = state.isSearching,
          results = state.searchResults,
          query = state.searchQuery,
          onSelectMatch = viewModel::openSearchResult,
          onBackToReader = viewModel::clearSearch,
          modifier = Modifier.weight(1f),
        )
      } else {
        // Selectores desplegables de Libro, Capítulo y Versículo
        BibleSelectorsRow(
          selectedBook = state.selectedBook,
          selectedChapter = state.selectedChapter,
          selectedVerse = state.selectedVerse,
          versesCount = state.verses.size,
          onSelectBook = viewModel::selectBook,
          onSelectChapter = viewModel::selectChapter,
          onSelectVerse = viewModel::selectVerse,
        )

        if (state.isOfflineFallback) {
          Spacer(modifier = Modifier.height(8.dp))
          InfoBadgePill(
            text = "Sin conexión • Base local ${state.selectedTranslation.displayAcronym}",
            icon = Icons.Filled.MenuBook,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Contenido del capítulo
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          when {
            state.isLoadingChapter -> {
              Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text =
                    "Cargando ${state.selectedBook.name} ${state.selectedChapter} (${state.selectedTranslation.displayAcronym})…",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            state.errorMessage != null -> {
              Card(
                modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Column(
                  modifier = Modifier.padding(20.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = state.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(modifier = Modifier.height(14.dp))
                  Button(
                    onClick = viewModel::retryCurrentChapter,
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                      ),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Refresh,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reintentar")
                  }
                }
              }
            }
            else -> {
              Card(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
              ) {
                LazyColumn(
                  state = listState,
                  contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  item(key = "chapter_header", contentType = "chapter_header") {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "${state.selectedBook.name} ${state.selectedChapter}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                      )
                      InfoBadgePill(
                        text = state.selectedTranslation.displayAcronym,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                      )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                  }

                  items(
                    items = state.verses,
                    key = { it.number },
                    contentType = { "verse_row" },
                  ) { verse ->
                    val isHighlighted = state.selectedVerse == verse.number
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                    val annotatedVerse =
                      remember(verse.number, verse.text, state.fontSizeSp, primaryColor, onSurfaceColor) {
                        buildAnnotatedString {
                          withStyle(
                            SpanStyle(
                              color = primaryColor,
                              fontWeight = FontWeight.Bold,
                              fontSize = (state.fontSizeSp * 0.82f).sp,
                            )
                          ) {
                            append("${verse.number}  ")
                          }
                          withStyle(
                            SpanStyle(
                              color = onSurfaceColor,
                              fontSize = state.fontSizeSp.sp,
                            )
                          ) {
                            append(verse.text)
                          }
                        }
                      }
                    Surface(
                      modifier =
                        Modifier.fillMaxWidth()
                          .clickable {
                            val shareText =
                              "\"${verse.text}\" — ${state.selectedBook.name} ${state.selectedChapter}:${verse.number} (${state.selectedTranslation.displayAcronym})"
                            val intent =
                              Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                              }
                            context.startActivity(Intent.createChooser(intent, "Compartir versículo"))
                          },
                      shape = RoundedCornerShape(12.dp),
                      color =
                        if (isHighlighted) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Top,
                      ) {
                        Text(
                          text = annotatedVerse,
                          lineHeight = (state.fontSizeSp * 1.55f).sp,
                          modifier = Modifier.weight(1f),
                        )
                        if (isHighlighted) {
                          Spacer(modifier = Modifier.width(6.dp))
                          Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Compartir versículo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp).padding(top = 4.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Botones de Capítulo anterior / siguiente
        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = viewModel::previousChapter,
            enabled = state.hasPreviousChapter,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("bible_prev_chapter"),
            shape = RoundedCornerShape(14.dp),
            border =
              BorderStroke(
                1.dp,
                if (state.hasPreviousChapter) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline,
              ),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = null,
              modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Cap. anterior",
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              style = MaterialTheme.typography.labelLarge,
            )
          }

          Button(
            onClick = viewModel::nextChapter,
            enabled = state.hasNextChapter,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("bible_next_chapter"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Text(
              text = "Cap. siguiente",
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              style = MaterialTheme.typography.labelLarge,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              modifier = Modifier.size(17.dp),
            )
          }
        }
      }
      }
    }
  }
}

@Composable
private fun BibleModeTabBar(
  isConcordanceSelected: Boolean,
  onSelectConcordance: (Boolean) -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("bible_mode_selector"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val tabs =
        listOf(
          Triple(false, "Lectura", Icons.Filled.MenuBook),
          Triple(true, "Concordancia", Icons.Filled.SortByAlpha),
        )
      tabs.forEach { (isConcordance, label, icon) ->
        val selected = isConcordanceSelected == isConcordance
        val bgColor by
          animateColorAsState(
            targetValue =
              if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surface,
            animationSpec = tween(200),
            label = "bible_mode_bg_$label",
          )
        val fgColor by
          animateColorAsState(
            targetValue =
              if (selected) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(200),
            label = "bible_mode_fg_$label",
          )
        Surface(
          onClick = { onSelectConcordance(isConcordance) },
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .testTag("bible_mode_tab_${label.lowercase()}"),
          shape = RoundedCornerShape(12.dp),
          color = bgColor,
          contentColor = fgColor,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BibleTranslationSelectorBar(
  selectedTranslation: BibleTranslation,
  onSelectTranslation: (BibleTranslation) -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("bible_version_selector"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      BibleTranslation.entries.forEach { translation ->
        val isSelected = translation == selectedTranslation
        val interactionSource = remember { MutableInteractionSource() }
        val bgColor by
          animateColorAsState(
            targetValue =
              if (isSelected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surface,
            animationSpec = tween(220),
            label = "bible_version_bg_${translation.code}",
          )
        val textColor by
          animateColorAsState(
            targetValue =
              if (isSelected) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(220),
            label = "bible_version_text_${translation.code}",
          )

        Surface(
          onClick = { onSelectTranslation(translation) },
          interactionSource = interactionSource,
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 52.dp)
              .bounceOnPress(interactionSource)
              .testTag("bible_version_${translation.code.lowercase()}"),
          shape = RoundedCornerShape(12.dp),
          color = bgColor,
          tonalElevation = 0.dp,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = translation.displayAcronym,
              style = MaterialTheme.typography.labelLarge,
              color = textColor,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = translation.shortLabel,
              style = MaterialTheme.typography.labelSmall,
              color = textColor.copy(alpha = if (isSelected) 0.92f else 0.78f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FontSizeControlRow(
  fontSizeSp: Float,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 2.dp),
    ) {
      IconButton(
        onClick = onDecrease,
        modifier = Modifier.testTag("bible_font_decrease"),
      ) {
        Icon(
          imageVector = Icons.Filled.TextDecrease,
          contentDescription = "Reducir letra",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = "${fontSizeSp.toInt()}",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      IconButton(
        onClick = onIncrease,
        modifier = Modifier.testTag("bible_font_increase"),
      ) {
        Icon(
          imageVector = Icons.Filled.TextIncrease,
          contentDescription = "Aumentar letra",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun BibleSelectorsRow(
  selectedBook: BibleBook,
  selectedChapter: Int,
  selectedVerse: Int?,
  versesCount: Int,
  onSelectBook: (Int) -> Unit,
  onSelectChapter: (Int) -> Unit,
  onSelectVerse: (Int?) -> Unit,
) {
  var bookExpanded by remember { mutableStateOf(false) }
  var chapterExpanded by remember { mutableStateOf(false) }
  var verseExpanded by remember { mutableStateOf(false) }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Selector de Libro
    Box(modifier = Modifier.weight(1.7f)) {
      DropdownSelectorButton(
        label = "Libro",
        value = selectedBook.name,
        onClick = { bookExpanded = true },
        testTag = "bible_book_selector",
      )
      DropdownMenu(
        expanded = bookExpanded,
        onDismissRequest = { bookExpanded = false },
        modifier = Modifier.heightIn(max = 360.dp).background(MaterialTheme.colorScheme.surface),
      ) {
        Text(
          text = "Antiguo Testamento (${BibleCatalog.oldTestamentBooks.size} libros)",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
        BibleCatalog.oldTestamentBooks.forEach { book ->
          DropdownMenuItem(
            text = {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = book.name,
                  fontWeight = if (book.id == selectedBook.id) FontWeight.Bold else FontWeight.Normal,
                  color =
                    if (book.id == selectedBook.id) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "AT",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            },
            onClick = {
              bookExpanded = false
              onSelectBook(book.id)
            },
          )
        }
        HorizontalDivider(
          color = MaterialTheme.colorScheme.outlineVariant,
          modifier = Modifier.padding(vertical = 4.dp),
        )
        Text(
          text = "Nuevo Testamento (${BibleCatalog.newTestamentBooks.size} libros)",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
        BibleCatalog.newTestamentBooks.forEach { book ->
          DropdownMenuItem(
            text = {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = book.name,
                  fontWeight = if (book.id == selectedBook.id) FontWeight.Bold else FontWeight.Normal,
                  color =
                    if (book.id == selectedBook.id) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "NT",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            },
            onClick = {
              bookExpanded = false
              onSelectBook(book.id)
            },
          )
        }
      }
    }

    // Selector de Capítulo
    Box(modifier = Modifier.weight(1f)) {
      DropdownSelectorButton(
        label = "Cap.",
        value = "$selectedChapter",
        onClick = { chapterExpanded = true },
        testTag = "bible_chapter_selector",
      )
      DropdownMenu(
        expanded = chapterExpanded,
        onDismissRequest = { chapterExpanded = false },
        modifier = Modifier.heightIn(max = 320.dp).background(MaterialTheme.colorScheme.surface),
      ) {
        (1..selectedBook.chapters).forEach { chapterNum ->
          DropdownMenuItem(
            text = {
              Text(
                text = "Capítulo $chapterNum",
                fontWeight = if (chapterNum == selectedChapter) FontWeight.Bold else FontWeight.Normal,
                color =
                  if (chapterNum == selectedChapter) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurface,
              )
            },
            onClick = {
              chapterExpanded = false
              onSelectChapter(chapterNum)
            },
          )
        }
      }
    }

    // Selector de Versículo
    Box(modifier = Modifier.weight(1f)) {
      DropdownSelectorButton(
        label = "Vers.",
        value = selectedVerse?.toString() ?: "Todos",
        onClick = { verseExpanded = true },
        testTag = "bible_verse_selector",
      )
      DropdownMenu(
        expanded = verseExpanded,
        onDismissRequest = { verseExpanded = false },
        modifier = Modifier.heightIn(max = 320.dp).background(MaterialTheme.colorScheme.surface),
      ) {
        DropdownMenuItem(
          text = {
            Text(
              text = "Todo el capítulo",
              fontWeight = if (selectedVerse == null) FontWeight.Bold else FontWeight.Normal,
            )
          },
          onClick = {
            verseExpanded = false
            onSelectVerse(null)
          },
        )
        (1..versesCount.coerceAtLeast(1)).forEach { verseNum ->
          DropdownMenuItem(
            text = {
              Text(
                text = "Versículo $verseNum",
                fontWeight = if (verseNum == selectedVerse) FontWeight.Bold else FontWeight.Normal,
                color =
                  if (verseNum == selectedVerse) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurface,
              )
            },
            onClick = {
              verseExpanded = false
              onSelectVerse(verseNum)
            },
          )
        }
      }
    }
  }
}

@Composable
private fun DropdownSelectorButton(
  label: String,
  value: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag(testTag),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector = Icons.Filled.ArrowDropDown,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun BibleSearchResultsSection(
  isSearching: Boolean,
  results: List<BibleSearchMatch>,
  query: String,
  onSelectMatch: (BibleSearchMatch) -> Unit,
  onBackToReader: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Resultados para \"$query\"",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      OutlinedButton(
        onClick = onBackToReader,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Text("Volver al lector", style = MaterialTheme.typography.labelMedium, maxLines = 1)
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when {
        isSearching -> {
          CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.Center),
          )
        }
        results.isEmpty() -> {
          Surface(
            modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text(
              text = "No se encontraron versículos con \"$query\". Intenta con otra palabra.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(20.dp),
            )
          }
        }
        else -> {
          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
          ) {
            items(
              items = results,
              key = { "${it.bookId}_${it.chapter}_${it.verse}" },
              contentType = { "search_match" },
            ) { match ->
              Card(
                onClick = { onSelectMatch(match) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  InfoBadgePill(
                    text = "${match.bookName} ${match.chapter}:${match.verse}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = match.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
