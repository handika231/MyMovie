package com.app.mymovie.presentation.genres

import com.app.mymovie.core.error.AppError
import com.app.mymovie.domain.model.Genre
import com.app.mymovie.testing.FakeMovieRepository
import com.app.mymovie.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GenresViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeMovieRepository()
    private val genres = listOf(Genre(28, "Action"), Genre(35, "Comedy"))

    @Test
    fun `starts in Loading`() = runTest(mainDispatcherRule.dispatcher) {
        repository.genres = genres

        val viewModel = GenresViewModel(repository)

        assertEquals(GenresUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `shows genres when loading succeeds`() = runTest(mainDispatcherRule.dispatcher) {
        repository.genres = genres

        val viewModel = GenresViewModel(repository)
        advanceUntilIdle()

        assertEquals(GenresUiState.Content(genres), viewModel.uiState.value)
    }

    @Test
    fun `shows Empty when there are no genres`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = GenresViewModel(repository)
        advanceUntilIdle()

        assertEquals(GenresUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `shows the error when loading fails`() = runTest(mainDispatcherRule.dispatcher) {
        repository.genresError = AppError.Offline

        val viewModel = GenresViewModel(repository)
        advanceUntilIdle()

        assertEquals(GenresUiState.Error(AppError.Offline), viewModel.uiState.value)
    }

    @Test
    fun `retry goes through Loading and shows genres after a failure`() =
        runTest(mainDispatcherRule.dispatcher) {
            repository.genresError = AppError.Server
            val viewModel = GenresViewModel(repository)
            advanceUntilIdle()
            repository.genresError = null
            repository.genres = genres

            viewModel.retry()
            assertEquals(GenresUiState.Loading, viewModel.uiState.value)
            advanceUntilIdle()

            assertEquals(GenresUiState.Content(genres), viewModel.uiState.value)
        }
}
