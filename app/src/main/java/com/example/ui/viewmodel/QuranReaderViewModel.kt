package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NoorQuranApp
import com.example.data.local.QuranCatalog
import com.example.data.repository.SurahLoadResult
import com.example.model.Ayah
import com.example.model.SurahInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SurahReaderUiState {
  data object Loading : SurahReaderUiState

  data class Success(
    val surah: SurahInfo,
    val ayahs: List<Ayah>,
    val selectedAyahNumber: Int?,
    val fromCache: Boolean,
  ) : SurahReaderUiState

  data class Error(val surah: SurahInfo, val message: String) : SurahReaderUiState
}

class QuranReaderViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as NoorQuranApp
  private val repository = app.quranRepository
  private val prefsManager = app.preferencesManager

  private val _uiState = MutableStateFlow<SurahReaderUiState>(SurahReaderUiState.Loading)
  val uiState: StateFlow<SurahReaderUiState> = _uiState.asStateFlow()

  private var currentSurahLoaded: Int = -1

  fun loadSurah(surahNumber: Int, initialAyah: Int = 1) {
    if (currentSurahLoaded == surahNumber && _uiState.value is SurahReaderUiState.Success) {
      if (initialAyah > 1) {
        selectAyah(initialAyah)
      }
      return
    }
    currentSurahLoaded = surahNumber
    val surah =
      app.cloudRepository.surahs.value.firstOrNull { it.number == surahNumber }
        ?: QuranCatalog.getSurah(surahNumber)
    _uiState.value = SurahReaderUiState.Loading

    viewModelScope.launch {
      when (val result = repository.getSurahAyahs(surahNumber)) {
        is SurahLoadResult.Success -> {
          _uiState.value =
            SurahReaderUiState.Success(
              surah = surah,
              ayahs = result.ayahs,
              selectedAyahNumber = if (initialAyah > 1) initialAyah else null,
              fromCache = result.fromCache,
            )
          repository.recordReadingHistory(surahNumber, initialAyah.coerceAtLeast(1))
          prefsManager.updateLastRead(surahNumber, initialAyah.coerceAtLeast(1), incrementGoalBy = 1)
        }
        is SurahLoadResult.Error -> {
          _uiState.value = SurahReaderUiState.Error(surah, result.message)
        }
      }
    }
  }

  fun selectAyah(ayahNumber: Int) {
    val current = _uiState.value
    if (current is SurahReaderUiState.Success) {
      val nextSelection = if (current.selectedAyahNumber == ayahNumber) null else ayahNumber
      _uiState.update {
        (it as SurahReaderUiState.Success).copy(selectedAyahNumber = nextSelection)
      }
      if (nextSelection != null) {
        viewModelScope.launch {
          repository.recordReadingHistory(current.surah.number, nextSelection)
          prefsManager.updateLastRead(current.surah.number, nextSelection, incrementGoalBy = 1)
        }
      }
    }
  }

  fun toggleBookmark(ayah: Ayah, isCurrentlyBookmarked: Boolean) {
    viewModelScope.launch {
      if (isCurrentlyBookmarked) {
        repository.removeBookmark(ayah.surahNumber, ayah.ayahNumber)
      } else {
        repository.toggleBookmark(ayah)
      }
    }
  }
}
