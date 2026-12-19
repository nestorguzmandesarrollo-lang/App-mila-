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
  val selectedTranslation: BibleTranslation = BibleTranslation.DEFAULT,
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
    viewModelScope.launch {
      val savedTranslation = repository.getSavedTranslation()
      val current = _uiState.value
      _uiState.update { it.copy(selectedTranslation = savedTranslation) }
      loadChapter(
        bookId = current.selectedBookId,
        chapter = current.selectedChapter,
        targetVerse = current.selectedVerse,
        translation = savedTranslation,
      )
    }
  }

  fun selectTranslation(translation: BibleTranslation) {
    val current = _uiState.value
    if (current.selectedTranslation == translation && !current.isLoadingChapter) return
    _uiState.update { it.copy(selectedTranslation = translation) }
    viewModelScope.launch {
      repository.saveSelectedTranslation(translation)
    }
    if (current.hasSearched && current.searchQuery.trim().length >= 2) {
      executeSearch()
    }
    loadChapter(
      bookId = current.selectedBookId,
      chapter = current.selectedChapter,
      targetVerse = current.selectedVerse,
      translation = translation,
    )
  }

  fun selectBook(bookId: Int) {
    if (!BibleCatalog.isCanonicalBookId(bookId)) return
    loadChapter(bookId = bookId, chapter = 1, targetVerse = null)
  }

  fun selectChapter(chapter: Int) {
    val book = BibleCatalog.bookById(_uiState.value.selectedBookId)
    val safeChapter = chapter.coerceIn(1, book.chapters)
    loadChapter(bookId = book.id, chapter = safeChapter, targetVerse = null)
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
    val state = _uiState.value
    val query = state.searchQuery.trim()
    if (query.length < 2) return
    searchJob?.cancel()

    if (BibleCatalog.isExcludedApocryphalQuery(query)) {
      _uiState.update {
        it.copy(isSearching = false, hasSearched = true, searchResults = emptyList())
      }
      return
    }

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

    val translation = state.selectedTranslation
    searchJob =
      viewModelScope.launch {
        _uiState.update { it.copy(isSearching = true, hasSearched = true) }
        val results = repository.searchKeyword(query = query, translation = translation)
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
    if (!BibleCatalog.isCanonicalChapter(match.bookId, match.chapter)) return
    clearSearch()
    loadChapter(bookId = match.bookId, chapter = match.chapter, targetVerse = match.verse)
  }

  fun openReference(bookId: Int, chapter: Int, verse: Int? = null) {
    val canonicalBook = BibleCatalog.bookByIdOrNull(bookId) ?: return
    val safeChapter = chapter.coerceIn(1, canonicalBook.chapters)
    clearSearch()
    loadChapter(bookId = canonicalBook.id, chapter = safeChapter, targetVerse = verse)
  }

  fun retryCurrentChapter() {
    val state = _uiState.value
    loadChapter(
      bookId = state.selectedBookId,
      chapter = state.selectedChapter,
      targetVerse = state.selectedVerse,
      translation = state.selectedTranslation,
    )
  }

  private fun loadChapter(
    bookId: Int,
    chapter: Int,
    targetVerse: Int? = null,
    translation: BibleTranslation = _uiState.value.selectedTranslation,
  ) {
    val canonicalBook = BibleCatalog.bookByIdOrNull(bookId) ?: return
    val safeChapter = chapter.coerceIn(1, canonicalBook.chapters)
    chapterJob?.cancel()
    chapterJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            selectedTranslation = translation,
            selectedBookId = canonicalBook.id,
            selectedChapter = safeChapter,
            selectedVerse = targetVerse,
            isLoadingChapter = true,
            isOfflineFallback = false,
            errorMessage = null,
          )
        }
        when (val result = repository.getChapter(canonicalBook.id, safeChapter, translation)) {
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
