package com.app.mymovie.presentation.genres

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.error.AppException
import com.app.mymovie.domain.model.Genre
import com.app.mymovie.domain.repository.MovieRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface GenresUiState {
    data object Loading : GenresUiState

    data class Content(val genres: List<Genre>) : GenresUiState

    data object Empty : GenresUiState

    data class Error(val error: AppError) : GenresUiState
}

class GenresViewModel(private val repository: MovieRepository) : ViewModel() {
    private val _uiState = MutableStateFlow<GenresUiState>(GenresUiState.Loading)
    val uiState: StateFlow<GenresUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() {
        load()
    }

    private fun load() {
        if (loadJob?.isActive == true) return
        _uiState.value = GenresUiState.Loading
        loadJob =
            viewModelScope.launch {
                _uiState.value =
                    try {
                        val genres = repository.getGenres()
                        if (genres.isEmpty()) GenresUiState.Empty else GenresUiState.Content(genres)
                    } catch (e: AppException) {
                        GenresUiState.Error(e.error)
                    }
            }
    }
}
