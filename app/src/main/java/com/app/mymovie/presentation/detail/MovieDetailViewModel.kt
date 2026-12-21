package com.app.mymovie.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.error.AppException
import com.app.mymovie.domain.model.MovieDetail
import com.app.mymovie.domain.model.Review
import com.app.mymovie.domain.model.Trailer
import com.app.mymovie.domain.repository.MovieRepository
import com.app.mymovie.domain.usecase.SelectTrailerUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface MovieDetailUiState {
    data object Loading : MovieDetailUiState

    data class Content(
        val detail: MovieDetail,
        val trailer: Trailer?,
        val trailerFailed: Boolean = false
    ) : MovieDetailUiState

    data class Error(val error: AppError) : MovieDetailUiState
}

class MovieDetailViewModel(
    private val movieId: Int,
    private val repository: MovieRepository,
    private val selectTrailer: SelectTrailerUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow<MovieDetailUiState>(MovieDetailUiState.Loading)
    val uiState: StateFlow<MovieDetailUiState> = _uiState.asStateFlow()

    val reviews: Flow<PagingData<Review>> = repository.getReviews(movieId).cachedIn(viewModelScope)

    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() {
        load()
    }

    fun onTrailerError() {
        _uiState.update { state ->
            if (state is MovieDetailUiState.Content) state.copy(trailerFailed = true) else state
        }
    }

    private fun load() {
        if (loadJob?.isActive == true) return
        _uiState.value = MovieDetailUiState.Loading
        loadJob =
            viewModelScope.launch {
                _uiState.value =
                    try {
                        val detail = repository.getMovieDetail(movieId)
                        MovieDetailUiState.Content(
                            detail = detail,
                            trailer = selectTrailer(detail.videos)
                        )
                    } catch (e: AppException) {
                        MovieDetailUiState.Error(e.error)
                    }
            }
    }
}
