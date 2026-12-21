package com.app.mymovie.presentation.movies

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import coil3.compose.AsyncImage
import com.app.mymovie.R
import com.app.mymovie.core.error.toAppError
import com.app.mymovie.core.ui.AppTopBar
import com.app.mymovie.core.ui.EmptyPage
import com.app.mymovie.core.ui.ErrorPage
import com.app.mymovie.core.ui.LoadingIndicator
import com.app.mymovie.core.ui.LoadingPage
import com.app.mymovie.core.ui.theme.ratingStar
import com.app.mymovie.domain.model.Movie
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun MoviesRoute(
    genreId: Int,
    genreName: String,
    onMovieClick: (Movie) -> Unit,
    onBack: () -> Unit,
    viewModel: MoviesViewModel = koinViewModel { parametersOf(genreId, genreName) }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MoviesScreen(
        state = state,
        movies = viewModel.movies.collectAsLazyPagingItems(),
        onMovieClick = onMovieClick,
        onBack = onBack
    )
}

@Composable
fun MoviesScreen(
    state: MoviesUiState,
    movies: LazyPagingItems<Movie>,
    onMovieClick: (Movie) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { AppTopBar(title = state.genreName, onBack = onBack) }
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
        val refresh = movies.loadState.refresh
        when {
            movies.itemCount > 0 -> MovieGrid(movies, onMovieClick, innerPadding)

            refresh is LoadState.Error ->
                ErrorPage(
                    error = refresh.error.toAppError(),
                    onRetry = movies::retry,
                    onBack = onBack,
                    modifier = contentModifier
                )

            refresh is LoadState.NotLoading && movies.loadState.append.endOfPaginationReached ->
                EmptyPage(
                    title = R.string.empty_movies_title,
                    message = R.string.empty_movies_message,
                    modifier = contentModifier
                )

            else -> LoadingPage(contentModifier)
        }
    }
}

@Composable
private fun MovieGrid(
    movies: LazyPagingItems<Movie>,
    onMovieClick: (Movie) -> Unit,
    innerPadding: PaddingValues
) {
    val layoutDirection = LocalLayoutDirection.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(GRID_COLUMNS),
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + GRID_SPACING,
                top = innerPadding.calculateTopPadding() + GRID_SPACING,
                end = innerPadding.calculateEndPadding(layoutDirection) + GRID_SPACING,
                bottom = innerPadding.calculateBottomPadding() + GRID_SPACING
            ),
        horizontalArrangement = Arrangement.spacedBy(GRID_SPACING),
        verticalArrangement = Arrangement.spacedBy(ROW_SPACING)
    ) {
        items(count = movies.itemCount, key = movies.itemKey { it.id }) { index ->
            movies[index]?.let { movie ->
                MovieCard(movie = movie, onClick = { onMovieClick(movie) })
            }
        }
        when (movies.loadState.append) {
            is LoadState.Loading ->
                item(key = APPEND_LOADING_KEY, span = {
                    GridItemSpan(maxLineSpan)
                }) { AppendLoading() }

            is LoadState.Error ->
                item(key = APPEND_ERROR_KEY, span = { GridItemSpan(maxLineSpan) }) {
                    AppendError(onRetry = movies::retry)
                }

            is LoadState.NotLoading -> Unit
        }
    }
}

@Composable
private fun MovieCard(movie: Movie, onClick: () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(CARD_SHAPE)
                .clickable(
                    onClickLabel = stringResource(R.string.action_open_details),
                    role = Role.Button,
                    onClick = onClick
                ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box {
            Poster(movie.posterUrl)
            movie.rating?.let {
                RatingBadge(rating = it, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
            }
        }
        Text(
            text = movie.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        movie.releaseYear?.let {
            Text(
                text = it.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
private fun Poster(url: String?) {
    val modifier =
        Modifier
            .fillMaxWidth()
            .aspectRatio(POSTER_ASPECT_RATIO)
            .clip(CARD_SHAPE)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    if (url == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_movie),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        AsyncImage(
            model = url,
            contentDescription = null,
            placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
            error = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
private fun RatingBadge(rating: Double, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.movie_rating, rating)
    Surface(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = BADGE_ALPHA),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_star),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.ratingStar,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = stringResource(R.string.movie_rating_short, rating),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun AppendLoading() {
    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        LoadingIndicator()
    }
}

@Composable
private fun AppendError(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.error_load_more_movies),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
    }
}

private const val GRID_COLUMNS = 3
private const val POSTER_ASPECT_RATIO = 2f / 3f
private const val BADGE_ALPHA = 0.85f
private val GRID_SPACING = 12.dp
private val ROW_SPACING = 16.dp
private val CARD_SHAPE = RoundedCornerShape(12.dp)
private const val APPEND_LOADING_KEY = "append_loading"
private const val APPEND_ERROR_KEY = "append_error"
