package com.app.mymovie.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.app.mymovie.R
import com.app.mymovie.core.error.toAppError
import com.app.mymovie.core.ui.LoadingIndicator
import com.app.mymovie.core.ui.theme.ratingStar
import com.app.mymovie.core.ui.toStatePageContent
import com.app.mymovie.domain.model.Review

fun LazyListScope.reviewsSection(reviews: LazyPagingItems<Review>) {
    item(key = "reviews_header") { ReviewsHeader() }
    val refresh = reviews.loadState.refresh
    val noMorePages = reviews.loadState.append.endOfPaginationReached
    if (reviews.itemCount == 0) {
        item(key = "reviews_state") {
            when {
                refresh is LoadState.Error ->
                    InlineError(
                        message = stringResource(
                            refresh.error.toAppError().toStatePageContent().title
                        ),
                        onRetry = reviews::retry
                    )

                refresh is LoadState.NotLoading && noMorePages ->
                    InlineText(stringResource(R.string.reviews_none))

                else -> InlineLoading()
            }
        }
        return
    }
    items(count = reviews.itemCount, key = reviews.itemKey { "review_${it.id}" }) { index ->
        reviews[index]?.let { ReviewItem(it) }
    }
    when (reviews.loadState.append) {
        is LoadState.Loading -> item(key = "reviews_append_loading") { InlineLoading() }

        is LoadState.Error ->
            item(key = "reviews_append_error") {
                InlineError(
                    message = stringResource(R.string.error_load_more_reviews),
                    onRetry = reviews::retry
                )
            }

        is LoadState.NotLoading -> Unit
    }
}

@Composable
private fun ReviewsHeader() {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_star),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.ratingStar,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = stringResource(R.string.detail_reviews),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
private fun ReviewItem(review: Review) {
    var expanded by rememberSaveable(review.id) { mutableStateOf(false) }
    var overflows by rememberSaveable(review.id) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = review.author ?: stringResource(R.string.review_anonymous),
            style = MaterialTheme.typography.titleSmall
        )
        val facts =
            listOfNotNull(
                review.rating?.let { stringResource(R.string.movie_rating, it) },
                review.createdDate
            )
        if (facts.isNotEmpty()) {
            Text(
                text = facts.joinToString(separator = " · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = review.content,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = if (expanded) Int.MAX_VALUE else COLLAPSED_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow }
        )
        if (expanded || overflows) {
            TextButton(onClick = { expanded = !expanded }) {
                Text(
                    stringResource(
                        if (expanded) R.string.action_show_less else R.string.action_show_more
                    )
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun InlineText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun InlineLoading() {
    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        LoadingIndicator()
    }
}

@Composable
private fun InlineError(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
    }
}

private const val COLLAPSED_LINES = 6
