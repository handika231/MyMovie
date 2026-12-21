package com.app.mymovie.presentation.detail

import androidx.paging.testing.asSnapshot
import com.app.mymovie.core.error.AppError
import com.app.mymovie.domain.model.MovieDetail
import com.app.mymovie.domain.model.Review
import com.app.mymovie.domain.model.Trailer
import com.app.mymovie.domain.model.Video
import com.app.mymovie.domain.usecase.SelectTrailerUseCase
import com.app.mymovie.testing.FakeMovieRepository
import com.app.mymovie.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MovieDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeMovieRepository()

    private val detail =
        MovieDetail(
            id = 550,
            title = "Fight Club",
            overview = "An insomniac office worker...",
            backdropUrl = null,
            releaseYear = 1999,
            runtimeMinutes = 139,
            rating = 8.4,
            genres = listOf("Drama"),
            videos =
                listOf(
                    Video("teaser", "Teaser", "YouTube", "Teaser", official = true),
                    Video("trailer", "Official Trailer", "YouTube", "Trailer", official = true)
                )
        )

    private fun viewModel(movieId: Int = 550) =
        MovieDetailViewModel(movieId, repository, SelectTrailerUseCase())

    @Test
    fun `starts in Loading`() = runTest(mainDispatcherRule.dispatcher) {
        repository.details[550] = detail

        assertEquals(MovieDetailUiState.Loading, viewModel().uiState.value)
    }

    @Test
    fun `shows detail with the selected trailer when loading succeeds`() =
        runTest(mainDispatcherRule.dispatcher) {
            repository.details[550] = detail

            val viewModel = viewModel()
            advanceUntilIdle()

            assertEquals(
                MovieDetailUiState.Content(detail, Trailer("trailer", "Official Trailer")),
                viewModel.uiState.value
            )
        }

    @Test
    fun `shows no trailer when the movie has no candidate video`() =
        runTest(mainDispatcherRule.dispatcher) {
            repository.details[550] = detail.copy(videos = emptyList())

            val viewModel = viewModel()
            advanceUntilIdle()

            assertEquals(
                MovieDetailUiState.Content(detail.copy(videos = emptyList()), trailer = null),
                viewModel.uiState.value
            )
        }

    @Test
    fun `shows NotFound when the movie does not exist`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel(movieId = 404)
        advanceUntilIdle()

        assertEquals(MovieDetailUiState.Error(AppError.NotFound), viewModel.uiState.value)
    }

    @Test
    fun `retry goes through Loading and shows detail after a failure`() =
        runTest(mainDispatcherRule.dispatcher) {
            repository.detailError = AppError.Offline
            val viewModel = viewModel()
            advanceUntilIdle()
            assertEquals(MovieDetailUiState.Error(AppError.Offline), viewModel.uiState.value)
            repository.detailError = null
            repository.details[550] = detail

            viewModel.retry()
            assertEquals(MovieDetailUiState.Loading, viewModel.uiState.value)
            advanceUntilIdle()

            assertEquals(detail, (viewModel.uiState.value as MovieDetailUiState.Content).detail)
        }

    @Test
    fun `trailer error keeps the detail and marks the trailer as failed`() =
        runTest(mainDispatcherRule.dispatcher) {
            repository.details[550] = detail
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.onTrailerError()

            val state = viewModel.uiState.value as MovieDetailUiState.Content
            assertEquals(detail, state.detail)
            assertEquals(true, state.trailerFailed)
        }

    @Test
    fun `pages the reviews of this movie only`() = runTest(mainDispatcherRule.dispatcher) {
        val reviews = listOf(Review("r1", "Jane", "Great film.", 8.0, "2024-05-01"))
        repository.reviewsByMovie[550] = reviews
        repository.reviewsByMovie[551] = listOf(Review("r2", "Joe", "Other film.", null, null))

        assertEquals(reviews, viewModel(movieId = 550).reviews.asSnapshot())
    }

    @Test
    fun `reviews load even when the detail fails`() = runTest(mainDispatcherRule.dispatcher) {
        repository.detailError = AppError.Server
        repository.reviewsByMovie[550] = listOf(Review("r1", null, "Ok", null, null))
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(MovieDetailUiState.Error(AppError.Server), viewModel.uiState.value)
        assertEquals(listOf("r1"), viewModel.reviews.asSnapshot().map { it.id })
    }

    @Test
    fun `trailer error before content is loaded changes nothing`() =
        runTest(mainDispatcherRule.dispatcher) {
            repository.details[550] = detail
            val viewModel = viewModel()

            viewModel.onTrailerError()

            assertEquals(MovieDetailUiState.Loading, viewModel.uiState.value)
        }
}
