package com.example.bible

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
  val isLoadingIndex: Boolean = true,
  val searchQuery: String = "",
  val totalIndexedVerses: Int = 0,
  val matchingTerms: List<ConcordanceTermItem> = emptyList(),
  val selectedTerm: ConcordanceTermItem? = null,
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
    const val PAGE_SIZE = 25
  }
}

class ConcordanceViewModel(application: Application) : AndroidViewModel(application) {
  private val bibleRepository = BibleRepository(application.applicationContext)

  private val _uiState = MutableStateFlow(ConcordanceUiState())
  val uiState: StateFlow<ConcordanceUiState> = _uiState.asStateFlow()

  @Volatile
  private var index: ConcordanceIndex? = null
  private var lastCachedChapterCount: Int = -1
  private var debounceJob: Job? = null
  private var selectionJob: Job? = null

  init {
    buildOrRefreshIndex()
  }

  fun buildOrRefreshIndex() {
    viewModelScope.launch {
      val built =
        withContext(Dispatchers.Default) {
          val cached =
            withContext(Dispatchers.IO) {
              bibleRepository.readCachedChaptersFor(BibleTranslation.RVR)
            }
          if (index != null && cached.size == lastCachedChapterCount) {
            return@withContext null
          }
          lastCachedChapterCount = cached.size
          val corpus = ConcordanceIndexBuilder.buildDefaultCorpus(cachedChapters = cached)
          ConcordanceIndexBuilder.buildIndex(corpus)
        } ?: return@launch

      index = built
      val currentQuery = _uiState.value.searchQuery
      if (currentQuery.isBlank()) {
        _uiState.update {
          it.copy(
            isLoadingIndex = false,
            totalIndexedVerses = built.verses.size,
            matchingTerms = built.terms,
          )
        }
      } else {
        _uiState.update {
          it.copy(
            isLoadingIndex = false,
            totalIndexedVerses = built.verses.size,
          )
        }
        applyQueryFilter(currentQuery, autoSelectMatch = false)
      }
    }
  }

  fun updateSearchQuery(query: String) {
    val singleWordQuery = query.replace(Regex("\\s+"), "")
    _uiState.update {
      it.copy(
        searchQuery = singleWordQuery,
        selectedTerm = null,
        verses = emptyList(),
        activeHighlightTokens = emptyList(),
      )
    }
    debounceJob?.cancel()
    if (singleWordQuery.isBlank()) {
      resetToAllTerms()
      return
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
        activeHighlightTokens = emptyList(),
        verses = emptyList(),
        visibleVerseCount = ConcordanceUiState.PAGE_SIZE,
        hasNoResults = state.searchQuery.isNotBlank() && state.matchingTerms.isEmpty(),
      )
    }
  }

  fun selectTerm(term: ConcordanceTermItem) {
    val currentIndex = index ?: return
    debounceJob?.cancel()
    selectionJob?.cancel()
    selectionJob =
      viewModelScope.launch {
        val sortedVerses =
          withContext(Dispatchers.Default) {
            ConcordanceIndexBuilder.filterVersesForExactWord(
              index = currentIndex,
              normalizedWord = term.normalizedTerm,
            )
          }
        _uiState.update {
          it.copy(
            selectedTerm = term,
            activeHighlightTokens = listOf(term.normalizedTerm),
            exactWordHighlight = true,
            verses = sortedVerses,
            visibleVerseCount = ConcordanceUiState.PAGE_SIZE,
            hasNoResults = sortedVerses.isEmpty(),
          )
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
    val result =
      withContext(Dispatchers.Default) {
        val token = ConcordanceTextUtils.extractSingleWordToken(rawQuery)
        if (token.isEmpty()) {
          return@withContext QueryFilterResult(
            terms = currentIndex.terms,
            selectedTerm = null,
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
          QueryFilterResult(
            terms = terms,
            selectedTerm = targetTerm,
            verses = sorted,
            highlightTokens = listOf(targetTerm.normalizedTerm),
            hasNoResults = sorted.isEmpty(),
          )
        } else {
          QueryFilterResult(
            terms = terms,
            selectedTerm = null,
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
        verses = result.verses,
        activeHighlightTokens = result.highlightTokens,
        exactWordHighlight = true,
        visibleVerseCount = ConcordanceUiState.PAGE_SIZE,
        hasNoResults = result.hasNoResults,
      )
    }
  }

  private data class QueryFilterResult(
    val terms: List<ConcordanceTermItem>,
    val selectedTerm: ConcordanceTermItem?,
    val verses: List<ConcordanceVerseEntry>,
    val highlightTokens: List<String>,
    val hasNoResults: Boolean,
  )
}
