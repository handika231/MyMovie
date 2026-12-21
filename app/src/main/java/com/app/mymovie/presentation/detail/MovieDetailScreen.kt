package com.app.mymovie.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import com.app.mymovie.R
import com.app.mymovie.core.ui.AppTopBar
import com.app.mymovie.core.ui.ErrorPage
import com.app.mymovie.core.ui.LoadingPage
import com.app.mymovie.domain.model.MovieDetail
import com.app.mymovie.domain.model.Review
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun MovieDetailRoute(
    movieId: Int,
    onBack: () -> Unit,
    viewModel: MovieDetailViewModel = koinViewModel { parametersOf(movieId) }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MovieDetailScreen(
        state = state,
        reviews = viewModel.reviews.collectAsLazyPagingItems(),
        onRetry = viewModel::retry,
        onBack = onBack,
        onTrailerError = viewModel::onTrailerError
    )
}

@Composable
fun MovieDetailScreen(
    state: MovieDetailUiState,
    reviews: LazyPagingItems<Review>,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onTrailerError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title =
        (state as? MovieDetailUiState.Content)?.detail?.title
            ?: stringResource(R.string.title_movie_detail)
    Scaffold(
        modifier = modifier,
        topBar = { AppTopBar(title = title, onBack = onBack) }
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
        when (state) {
            MovieDetailUiState.Loading -> LoadingPage(contentModifier)

            is MovieDetailUiState.Error ->
                ErrorPage(
                    error = state.error,
                    onRetry = onRetry,
                    onBack = onBack,
                    modifier = contentModifier
                )

            is MovieDetailUiState.Content -> DetailContent(
                state,
                reviews,
                onTrailerError,
                innerPadding
            )
        }
    }
}

@Composable
private fun DetailContent(
    state: MovieDetailUiState.Content,
    reviews: LazyPagingItems<Review>,
    onTrailerError: () -> Unit,
    contentPadding: PaddingValues
) {
    val detail = state.detail
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "header") { Header(detail) }
        item(key = "overview") {
            Section(title = stringResource(R.string.detail_overview)) {
                Text(
                    text = detail.overview ?: stringResource(R.string.detail_no_overview),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        item(key = "trailer") {
            Section(title = stringResource(R.string.detail_trailer)) {
                TrailerSection(
                    trailer = state.trailer,
                    trailerFailed = state.trailerFailed,
                    onTrailerError = onTrailerError
                )
            }
        }
        reviewsSection(reviews)
    }
}

@Composable
private fun Header(detail: MovieDetail) {
    Column {
        Backdrop(detail.backdropUrl)
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = detail.title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )
            val facts =
                listOfNotNull(
                    detail.releaseYear?.toString(),
                    detail.runtimeMinutes?.let { stringResource(R.string.detail_runtime, it) },
                    detail.rating?.let { stringResource(R.string.movie_rating, it) }
                )
            if (facts.isNotEmpty()) {
                SecondaryText(facts.joinToString(separator = " · "))
            }
            if (detail.genres.isNotEmpty()) {
                SecondaryText(detail.genres.joinToString(separator = ", "))
            }
        }
    }
}

@Composable
private fun Backdrop(url: String?) {
    val modifier =
        Modifier
            .fillMaxWidth()
            .aspectRatio(BACKDROP_ASPECT_RATIO)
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
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
        content()
    }
}

@Composable
private fun SecondaryText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private const val BACKDROP_ASPECT_RATIO = 16f / 9f
