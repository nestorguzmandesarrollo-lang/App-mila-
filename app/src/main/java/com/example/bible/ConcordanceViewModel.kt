package com.example.bible

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ConcordanceUiState(
  val isLoadingIndex: Boolean = false,
  val errorMessage: String? = null,
  val searchQuery: String = "",
  val totalIndexedVerses: Int = 0,
  val matchingTerms: List<ConcordanceTermItem> = emptyList(),
  val selectedTerm: ConcordanceTermItem? = null,
  val selectedDefinition: ConcordanceBiblicalDefinition? = null,
  val activeHighlightTokens: List<String> = emptyList(),
  val exactWordHighlight: Boolean = true,
  val verses: List<ConcordanceVerseEntry> = emptyList(),
  val visibleVerseCount: Int = PAGE_SIZE,
  val hasNoResults: Boolean = false,
) {
  val visibleVerses: List<ConcordanceVerseEntry>
    get() = if (verses.size <= visibleVerseCount) verses else verses.take(visibleVerseCount)

  val hasMoreVerses: Boolean
    get() = visibleVerseCount < verses.size

  val remainingVersesCount: Int
    get() = (verses.size - visibleVerseCount).coerceAtLeast(0)

  companion object {
    const val PAGE_SIZE = 30
  }
}

class ConcordanceViewModel(application: Application) : AndroidViewModel(application) {
  private val bibleRepository = BibleRepository(application.applicationContext)

  private val _uiState = MutableStateFlow(ConcordanceUiState())
  val uiState: StateFlow<ConcordanceUiState> = _uiState.asStateFlow()

  @Volatile
  private var index: ConcordanceIndex? = null
  private var indexJob: Job? = null
  private var debounceJob: Job? = null
  private var selectionJob: Job? = null

  /**
   * Carga o reutiliza de forma diferida (lazy) el índice bíblico en caché en segundo plano.
   * Nunca bloquea la pantalla principal ni recalcula el índice si ya está en memoria.
   */
  fun ensureIndexLoaded(forceRebuild: Boolean = false) {
    if (!forceRebuild && index != null && _uiState.value.errorMessage == null) {
      return
    }
    if (indexJob?.isActive == true) {
      return
    }

    indexJob =
      viewModelScope.launch {
        _uiState.update { state ->
          state.copy(
            isLoadingIndex = index == null,
            errorMessage = null,
          )
        }
        try {
          val built =
            withContext(Dispatchers.Default) {
              val cached =
                withContext(Dispatchers.IO) {
                  runCatching { bibleRepository.readCachedChaptersFor(BibleTranslation.RVR) }
                    .getOrDefault(emptyMap())
                }
              val cachedCount = cached.size
              if (!forceRebuild) {
                ConcordanceIndexCache.getIfMatches(cachedCount)?.let { existing ->
                  return@withContext existing
                }
              }
              val corpus = ConcordanceIndexBuilder.buildDefaultCorpus(cachedChapters = cached)
              ConcordanceIndexBuilder.buildIndex(corpus).also { created ->
                ConcordanceIndexCache.put(cachedCount, created)
              }
            }

          index = built
          val currentQuery = _uiState.value.searchQuery
          if (currentQuery.isBlank()) {
            _uiState.update {
              it.copy(
                isLoadingIndex = false,
                errorMessage = null,
                totalIndexedVerses = built.verses.size,
                matchingTerms = built.terms,
              )
            }
          } else {
            _uiState.update {
              it.copy(
                isLoadingIndex = false,
                errorMessage = null,
                totalIndexedVerses = built.verses.size,
              )
            }
            applyQueryFilter(currentQuery, autoSelectMatch = false)
          }
        } catch (ce: CancellationException) {
          throw ce
        } catch (_: Throwable) {
          _uiState.update {
            it.copy(
              isLoadingIndex = false,
              errorMessage = "No se pudo preparar el índice de Concordancia en este momento.",
            )
          }
        }
      }
  }

  fun buildOrRefreshIndex() {
    ensureIndexLoaded(forceRebuild = false)
  }

  fun retryIndex() {
    ConcordanceIndexCache.clear()
    index = null
    ensureIndexLoaded(forceRebuild = true)
  }

  fun updateSearchQuery(query: String) {
    val singleWordQuery = query.replace(Regex("\\s+"), "")
    _uiState.update {
      it.copy(
        searchQuery = singleWordQuery,
        selectedTerm = null,
        selectedDefinition = null,
        verses = emptyList(),
        activeHighlightTokens = emptyList(),
        errorMessage = null,
      )
    }
    debounceJob?.cancel()
    if (singleWordQuery.isBlank()) {
      resetToAllTerms()
      return
    }
    if (index == null) {
      ensureIndexLoaded()
    }
    debounceJob =
      viewModelScope.launch {
        delay(180L)
        applyQueryFilter(singleWordQuery, autoSelectMatch = false)
      }
  }

  fun submitSearch() {
    val query = _uiState.value.searchQuery
    debounceJob?.cancel()
    if (query.isBlank()) {
      resetToAllTerms()
      return
    }
    if (index == null) {
      ensureIndexLoaded()
      return
    }
    viewModelScope.launch {
      applyQueryFilter(query, autoSelectMatch = true)
    }
  }

  fun clearSearch() {
    debounceJob?.cancel()
    selectionJob?.cancel()
    resetToAllTerms()
  }

  fun clearSelectedTerm() {
    selectionJob?.cancel()
    _uiState.update { state ->
      state.copy(
        selectedTerm = null,
        selectedDefinition = null,
        activeHighlightTokens = emptyList(),
        verses = emptyList(),
        visibleVerseCount = ConcordanceUiState.PAGE_SIZE,
        hasNoResults = state.searchQuery.isNotBlank() && state.matchingTerms.isEmpty(),
      )
    }
  }

  fun selectTerm(term: ConcordanceTermItem) {
    val currentIndex = index
    if (currentIndex == null) {
      ensureIndexLoaded()
      return
    }
    debounceJob?.cancel()
    selectionJob?.cancel()
    selectionJob =
      viewModelScope.launch {
        try {
          val (sortedVerses, definition) =
            withContext(Dispatchers.Default) {
              val verses =
                ConcordanceIndexBuilder.filterVersesForExactWord(
                  index = currentIndex,
                  normalizedWord = term.normalizedTerm,
                )
              val resolved = ConcordanceDictionary.resolve(term = term, verses = verses)
              verses to resolved
            }
          _uiState.update {
            it.copy(
              selectedTerm = term,
              selectedDefinition = definition,
              activeHighlightTokens = listOf(term.normalizedTerm),
              exactWordHighlight = true,
              verses = sortedVerses,
              visibleVerseCount = ConcordanceUiState.PAGE_SIZE,
              hasNoResults = sortedVerses.isEmpty(),
              errorMessage = null,
            )
          }
        } catch (ce: CancellationException) {
          throw ce
        } catch (_: Throwable) {
          _uiState.update {
            it.copy(
              errorMessage = "Ocurrió un problema al ordenar los versículos para \"${term.displayTerm}\".",
            )
          }
        }
      }
  }

  fun loadMoreVerses() {
    _uiState.update { state ->
      if (!state.hasMoreVerses) state
      else {
        state.copy(
          visibleVerseCount =
            (state.visibleVerseCount + ConcordanceUiState.PAGE_SIZE).coerceAtMost(state.verses.size)
        )
      }
    }
  }

  private fun resetToAllTerms() {
    val allTerms = index?.terms.orEmpty()
    _uiState.update {
      it.copy(
        searchQuery = "",
        matchingTerms = allTerms,
        selectedTerm = null,
        selectedDefinition = null,
        activeHighlightTokens = emptyList(),
        exactWordHighlight = true,
        verses = emptyList(),
        visibleVerseCount = ConcordanceUiState.PAGE_SIZE,
        hasNoResults = false,
      )
    }
  }

  private suspend fun applyQueryFilter(
    rawQuery: String,
    autoSelectMatch: Boolean,
  ) {
    val currentIndex = index ?: return
    try {
      val result =
        withContext(Dispatchers.Default) {
          val token = ConcordanceTextUtils.extractSingleWordToken(rawQuery)
          if (token.isEmpty()) {
            return@withContext QueryFilterResult(
              terms = currentIndex.terms,
              selectedTerm = null,
              selectedDefinition = null,
              verses = emptyList(),
              highlightTokens = emptyList(),
              hasNoResults = false,
            )
          }

          val terms = ConcordanceIndexBuilder.searchMatchingTerms(currentIndex, token)
          val targetTerm =
            if (autoSelectMatch) {
              terms.firstOrNull { it.normalizedTerm == token } ?: terms.firstOrNull()
            } else {
              null
            }

          if (targetTerm != null) {
            val sorted =
              ConcordanceIndexBuilder.filterVersesForExactWord(
                index = currentIndex,
                normalizedWord = targetTerm.normalizedTerm,
              )
            val resolved = ConcordanceDictionary.resolve(term = targetTerm, verses = sorted)
            QueryFilterResult(
              terms = terms,
              selectedTerm = targetTerm,
              selectedDefinition = resolved,
              verses = sorted,
              highlightTokens = listOf(targetTerm.normalizedTerm),
              hasNoResults = sorted.isEmpty(),
            )
          } else {
            QueryFilterResult(
              terms = terms,
              selectedTerm = null,
              selectedDefinition = null,
              verses = emptyList(),
              highlightTokens = emptyList(),
              hasNoResults = terms.isEmpty(),
            )
          }
        }

      _uiState.update {
        it.copy(
          matchingTerms = result.terms,
          selectedTerm = result.selectedTerm,
          selectedDefinition = result.selectedDefinition,
          verses = result.verses,
          activeHighlightTokens = result.highlightTokens,
          exactWordHighlight = true,
          visibleVerseCount = ConcordanceUiState.PAGE_SIZE,
          hasNoResults = result.hasNoResults,
          errorMessage = null,
        )
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      _uiState.update {
        it.copy(
          errorMessage = "Ocurrió un error al filtrar palabras en la Concordancia.",
        )
      }
    }
  }

  private data class QueryFilterResult(
    val terms: List<ConcordanceTermItem>,
    val selectedTerm: ConcordanceTermItem?,
    val selectedDefinition: ConcordanceBiblicalDefinition?,
    val verses: List<ConcordanceVerseEntry>,
    val highlightTokens: List<String>,
    val hasNoResults: Boolean,
  )
}
