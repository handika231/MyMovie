package com.app.mymovie.presentation.detail

import androidx.compose.runtime.Composable
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.ui.ThemePreviews
import com.app.mymovie.core.ui.theme.MyMovieTheme
import com.app.mymovie.domain.model.MovieDetail
import com.app.mymovie.domain.model.Review
import kotlinx.coroutines.flow.flowOf

private val previewDetail =
    MovieDetail(
        id = 550,
        title = "Fight Club",
        overview = "An insomniac office worker and a soap salesman form an underground fight club.",
        backdropUrl = null,
        releaseYear = 1999,
        runtimeMinutes = 139,
        rating = 8.4,
        genres = listOf("Drama", "Thriller"),
        videos = emptyList()
    )

private val previewReviews =
    listOf(
        Review(
            "r1",
            "Jane",
            "The first rule is you do not talk about it. A sharp, funny film.",
            8.0,
            "2024-05-01"
        ),
        Review("r2", null, "Not for me.", null, null)
    )

@Composable
private fun PreviewDetail(state: MovieDetailUiState) {
    val loaded = LoadState.NotLoading(endOfPaginationReached = true)
    val reviews = PagingData.from(
        previewReviews,
        LoadStates(refresh = loaded, prepend = loaded, append = loaded)
    )
    MyMovieTheme {
        MovieDetailScreen(
            state = state,
            reviews = flowOf(reviews).collectAsLazyPagingItems(),
            onRetry = {},
            onBack = {},
            onTrailerError = {}
        )
    }
}

@ThemePreviews
@Composable
private fun MovieDetailContentPreview() {
    PreviewDetail(MovieDetailUiState.Content(previewDetail, trailer = null))
}

@ThemePreviews
@Composable
private fun MovieDetailLoadingPreview() {
    PreviewDetail(MovieDetailUiState.Loading)
}

@ThemePreviews
@Composable
private fun MovieDetailErrorPreview() {
    PreviewDetail(MovieDetailUiState.Error(AppError.NotFound))
}
