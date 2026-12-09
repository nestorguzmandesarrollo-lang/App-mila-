package com.example.bible

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BibleUiState(
  val selectedBookId: Int = 19, // Salmos
  val selectedChapter: Int = 23, // Salmos 23 por defecto
  val selectedVerse: Int? = null,
  val verses: List<BibleVerse> = emptyList(),
  val isLoadingChapter: Boolean = true,
  val isOfflineFallback: Boolean = false,
  val errorMessage: String? = null,
  val fontSizeSp: Float = 17f,
  val searchQuery: String = "",
  val isSearching: Boolean = false,
  val searchResults: List<BibleSearchMatch> = emptyList(),
  val hasSearched: Boolean = false,
) {
  val selectedBook: BibleBook
    get() = BibleCatalog.bookById(selectedBookId)

  val hasPreviousChapter: Boolean
    get() = BibleCatalog.previousChapter(selectedBookId, selectedChapter) != null

  val hasNextChapter: Boolean
    get() = BibleCatalog.nextChapter(selectedBookId, selectedChapter) != null
}

class BibleViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = BibleRepository(application.applicationContext)

  private val _uiState = MutableStateFlow(BibleUiState())
  val uiState: StateFlow<BibleUiState> = _uiState.asStateFlow()

  private var chapterJob: Job? = null
  private var searchJob: Job? = null

  init {
    loadChapter(bookId = _uiState.value.selectedBookId, chapter = _uiState.value.selectedChapter)
  }

  fun selectBook(bookId: Int) {
    loadChapter(bookId = bookId, chapter = 1, targetVerse = null)
  }

  fun selectChapter(chapter: Int) {
    loadChapter(bookId = _uiState.value.selectedBookId, chapter = chapter, targetVerse = null)
  }

  fun selectVerse(verseNumber: Int?) {
    _uiState.update { it.copy(selectedVerse = verseNumber) }
  }

  fun previousChapter() {
    val prev = BibleCatalog.previousChapter(_uiState.value.selectedBookId, _uiState.value.selectedChapter)
      ?: return
    loadChapter(bookId = prev.first, chapter = prev.second, targetVerse = null)
  }

  fun nextChapter() {
    val next = BibleCatalog.nextChapter(_uiState.value.selectedBookId, _uiState.value.selectedChapter)
      ?: return
    loadChapter(bookId = next.first, chapter = next.second, targetVerse = null)
  }

  fun increaseFontSize() {
    _uiState.update { state ->
      state.copy(fontSizeSp = (state.fontSizeSp + 2f).coerceAtMost(26f))
    }
  }

  fun decreaseFontSize() {
    _uiState.update { state ->
      state.copy(fontSizeSp = (state.fontSizeSp - 2f).coerceAtLeast(13f))
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update {
      if (query.isBlank()) {
        it.copy(searchQuery = "", searchResults = emptyList(), hasSearched = false, isSearching = false)
      } else {
        it.copy(searchQuery = query)
      }
    }
  }

  fun executeSearch() {
    val query = _uiState.value.searchQuery.trim()
    if (query.length < 2) return
    searchJob?.cancel()

    val reference = BibleCatalog.parseReference(query)
    if (reference != null) {
      // Coincide con uno de los 66 libros o con una cita exacta (ej. "genesis", "Salmos 23", "Juan 3:16")
      openReference(
        bookId = reference.book.id,
        chapter = reference.chapter ?: 1,
        verse = reference.verse,
      )
      return
    }

    searchJob =
      viewModelScope.launch {
        _uiState.update { it.copy(isSearching = true, hasSearched = true) }
        val results = repository.searchKeyword(query)
        _uiState.update { it.copy(isSearching = false, searchResults = results) }
      }
  }

  fun clearSearch() {
    searchJob?.cancel()
    _uiState.update {
      it.copy(searchQuery = "", isSearching = false, searchResults = emptyList(), hasSearched = false)
    }
  }

  fun openSearchResult(match: BibleSearchMatch) {
    clearSearch()
    loadChapter(bookId = match.bookId, chapter = match.chapter, targetVerse = match.verse)
  }

  fun openReference(bookId: Int, chapter: Int, verse: Int? = null) {
    clearSearch()
    loadChapter(bookId = bookId, chapter = chapter, targetVerse = verse)
  }

  fun retryCurrentChapter() {
    val state = _uiState.value
    loadChapter(state.selectedBookId, state.selectedChapter, state.selectedVerse)
  }

  private fun loadChapter(bookId: Int, chapter: Int, targetVerse: Int? = null) {
    chapterJob?.cancel()
    chapterJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            selectedBookId = bookId,
            selectedChapter = chapter,
            selectedVerse = targetVerse,
            isLoadingChapter = true,
            isOfflineFallback = false,
            errorMessage = null,
          )
        }
        when (val result = repository.getChapter(bookId, chapter)) {
          is BibleChapterResult.Success -> {
            _uiState.update {
              it.copy(
                verses = result.verses,
                isLoadingChapter = false,
                isOfflineFallback = result.isOfflineFallback,
                errorMessage = null,
              )
            }
          }
          is BibleChapterResult.Error -> {
            _uiState.update {
              it.copy(
                verses = emptyList(),
                isLoadingChapter = false,
                errorMessage = result.message,
              )
            }
          }
        }
      }
  }
}
