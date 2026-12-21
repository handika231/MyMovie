package com.app.mymovie.presentation.genres

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.mymovie.R
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.ui.AppTopBar
import com.app.mymovie.core.ui.EmptyPage
import com.app.mymovie.core.ui.ErrorPage
import com.app.mymovie.core.ui.LoadingPage
import com.app.mymovie.core.ui.ThemePreviews
import com.app.mymovie.core.ui.theme.MyMovieTheme
import com.app.mymovie.domain.model.Genre
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GenresRoute(
    onGenreClick: (Genre) -> Unit,
    onAboutClick: () -> Unit,
    viewModel: GenresViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GenresScreen(
        state = state,
        onRetry = viewModel::retry,
        onGenreClick = onGenreClick,
        onAboutClick = onAboutClick
    )
}

@Composable
fun GenresScreen(
    state: GenresUiState,
    onRetry: () -> Unit,
    onGenreClick: (Genre) -> Unit,
    onAboutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.title_genres),
                actions = {
                    IconButton(onClick = onAboutClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_info),
                            contentDescription = stringResource(R.string.title_about)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
        when (state) {
            GenresUiState.Loading -> LoadingPage(contentModifier)

            GenresUiState.Empty ->
                EmptyPage(
                    title = R.string.empty_genres_title,
                    message = R.string.empty_genres_message,
                    modifier = contentModifier
                )

            is GenresUiState.Error -> ErrorPage(
                error = state.error,
                onRetry = onRetry,
                modifier = contentModifier
            )

            is GenresUiState.Content -> GenreList(state.genres, onGenreClick, contentModifier)
        }
    }
}

@Composable
private fun GenreList(
    genres: List<Genre>,
    onGenreClick: (Genre) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier) {
        items(genres, key = { it.id }) { genre ->
            ListItem(
                modifier =
                    Modifier.clickable(
                        onClickLabel = stringResource(R.string.action_show_movies),
                        role = Role.Button,
                        onClick = { onGenreClick(genre) }
                    )
            ) {
                Text(genre.name)
            }
            HorizontalDivider()
        }
    }
}

@ThemePreviews
@Composable
private fun GenresScreenContentPreview() {
    MyMovieTheme {
        GenresScreen(
            state = GenresUiState.Content(
                listOf(Genre(28, "Action"), Genre(35, "Comedy"), Genre(18, "Drama"))
            ),
            onRetry = {},
            onGenreClick = {},
            onAboutClick = {}
        )
    }
}

@ThemePreviews
@Composable
private fun GenresScreenLoadingPreview() {
    MyMovieTheme {
        GenresScreen(state = GenresUiState.Loading, onRetry = {
        }, onGenreClick = {}, onAboutClick = {})
    }
}

@ThemePreviews
@Composable
private fun GenresScreenErrorPreview() {
    MyMovieTheme {
        GenresScreen(
            state = GenresUiState.Error(AppError.Offline),
            onRetry = {},
            onGenreClick = {},
            onAboutClick = {}
        )
    }
}
