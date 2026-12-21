package com.app.mymovie.presentation.movies

import androidx.compose.runtime.Composable
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.error.AppException
import com.app.mymovie.core.ui.ThemePreviews
import com.app.mymovie.core.ui.theme.MyMovieTheme
import com.app.mymovie.domain.model.Movie
import kotlinx.coroutines.flow.flowOf

private val previewMovies =
    listOf(
        Movie(1, "Heat", null, 1995, 8.3),
        Movie(2, "Ronin", null, 1998, 7.2),
        Movie(3, "Collateral", null, 2004, null)
    )

@Composable
private fun PreviewMovies(data: List<Movie>, refresh: LoadState) {
    val loadStates =
        LoadStates(
            refresh = refresh,
            prepend = LoadState.NotLoading(true),
            append = LoadState.NotLoading(true)
        )
    MyMovieTheme {
        MoviesScreen(
            state = MoviesUiState(genreName = "Action"),
            movies = flowOf(PagingData.from(data, loadStates)).collectAsLazyPagingItems(),
            onMovieClick = {},
            onBack = {}
        )
    }
}

@ThemePreviews
@Composable
private fun MoviesScreenContentPreview() {
    PreviewMovies(previewMovies, LoadState.NotLoading(true))
}

@ThemePreviews
@Composable
private fun MoviesScreenLoadingPreview() {
    PreviewMovies(emptyList(), LoadState.Loading)
}

@ThemePreviews
@Composable
private fun MoviesScreenErrorPreview() {
    PreviewMovies(emptyList(), LoadState.Error(AppException(AppError.Server)))
}
