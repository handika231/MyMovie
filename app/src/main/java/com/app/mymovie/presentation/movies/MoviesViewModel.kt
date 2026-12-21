package com.app.mymovie.presentation.movies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.app.mymovie.domain.model.Movie
import com.app.mymovie.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MoviesUiState(val genreName: String)

class MoviesViewModel(genreId: Int, genreName: String, repository: MovieRepository) : ViewModel() {
    val uiState: StateFlow<MoviesUiState> = MutableStateFlow(MoviesUiState(genreName)).asStateFlow()

    val movies: Flow<PagingData<Movie>> = repository.getMoviesByGenre(
        genreId
    ).cachedIn(viewModelScope)
}
