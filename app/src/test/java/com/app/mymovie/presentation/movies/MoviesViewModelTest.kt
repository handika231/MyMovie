package com.app.mymovie.presentation.movies

import androidx.paging.LoadState
import androidx.paging.testing.ErrorRecovery
import androidx.paging.testing.asSnapshot
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.error.toAppError
import com.app.mymovie.domain.model.Movie
import com.app.mymovie.testing.FakeMovieRepository
import com.app.mymovie.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MoviesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeMovieRepository()
    private val action =
        listOf(Movie(1, "Heat", null, 1995, 8.3), Movie(2, "Ronin", null, 1998, 7.2))

    private val twoPages = (1..25).map { Movie(it, "Movie $it", null, 2000, 7.0) }

    @Test
    fun `exposes the genre name as the screen title`() {
        val viewModel = MoviesViewModel(genreId = 28, genreName = "Action", repository = repository)

        assertEquals(MoviesUiState(genreName = "Action"), viewModel.uiState.value)
    }

    @Test
    fun `pages movies of the selected genre only`() = runTest(mainDispatcherRule.dispatcher) {
        repository.moviesByGenre[28] = action
        repository.moviesByGenre[35] = listOf(Movie(3, "Airplane!", null, 1980, 7.7))

        val viewModel =
            MoviesViewModel(genreId = 28, genreName = "Action", repository = repository)

        assertEquals(action, viewModel.movies.asSnapshot())
    }

    @Test
    fun `first load failure exposes the AppError and no movies`() =
        runTest(mainDispatcherRule.dispatcher) {
            repository.moviesByGenre[28] = action
            repository.moviesError = AppError.Server
            var refreshError: AppError? = null

            val snapshot = viewModel().movies.asSnapshot(
                onError = { states ->
                    refreshError = (states.refresh as? LoadState.Error)?.error?.toAppError()
                    ErrorRecovery.RETURN_CURRENT_SNAPSHOT
                }
            )

            assertEquals(AppError.Server, refreshError)
            assertEquals(emptyList<Movie>(), snapshot)
        }

    @Test
    fun `retry after a first load failure shows the movies`() =
        runTest(mainDispatcherRule.dispatcher) {
            repository.moviesByGenre[28] = action
            repository.moviesError = AppError.Offline
            var failures = 0

            val snapshot = viewModel().movies.asSnapshot(
                onError = {
                    failures++
                    repository.moviesError = null
                    ErrorRecovery.RETRY
                }
            )

            assertEquals(1, failures)
            assertEquals(action, snapshot)
        }

    @Test
    fun `next page failure keeps loaded movies and exposes the append error`() =
        runTest(mainDispatcherRule.dispatcher) {
            repository.moviesByGenre[28] = twoPages
            repository.moviesError = AppError.Offline
            repository.moviesErrorFromPage = 2
            var appendError: AppError? = null
            var refresh: LoadState? = null

            val snapshot = viewModel().movies.asSnapshot(
                onError = { states ->
                    appendError = (states.append as? LoadState.Error)?.error?.toAppError()
                    refresh = states.refresh
                    ErrorRecovery.RETURN_CURRENT_SNAPSHOT
                }
            ) { scrollTo(index = PAGE_SIZE - 1) }

            assertEquals(AppError.Offline, appendError)
            assertTrue(refresh is LoadState.NotLoading)
            assertEquals(twoPages.take(PAGE_SIZE), snapshot)
        }

    @Test
    fun `retry after a next page failure appends the remaining movies`() =
        runTest(mainDispatcherRule.dispatcher) {
            repository.moviesByGenre[28] = twoPages
            repository.moviesError = AppError.Server
            repository.moviesErrorFromPage = 2
            var failures = 0

            val snapshot = viewModel().movies.asSnapshot(
                onError = {
                    failures++
                    repository.moviesError = null
                    ErrorRecovery.RETRY
                }
            ) { scrollTo(index = PAGE_SIZE - 1) }

            assertEquals(1, failures)
            assertEquals(twoPages, snapshot)
        }

    private fun viewModel() =
        MoviesViewModel(genreId = 28, genreName = "Action", repository = repository)

    @Test
    fun `pages nothing when the genre has no movies`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel =
            MoviesViewModel(genreId = 99, genreName = "Documentary", repository = repository)

        assertEquals(emptyList<Movie>(), viewModel.movies.asSnapshot())
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}
