package com.app.mymovie.core.ui

import android.content.res.Configuration
import android.provider.Settings
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.app.mymovie.R
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.ui.theme.MyMovieTheme

@Composable
fun ErrorPage(
    error: AppError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = onRetry
) {
    val content = error.toStatePageContent()
    StatePage(
        animation = content.animation,
        title = content.title,
        message = content.message,
        actionLabel = content.action.label,
        onAction =
            when (content.action) {
                StatePageAction.Retry -> onRetry
                StatePageAction.Back -> onBack
            },
        modifier = modifier
    )
}

@Composable
fun EmptyPage(@StringRes title: Int, @StringRes message: Int, modifier: Modifier = Modifier) {
    StatePage(
        animation = R.raw.anim_empty,
        title = title,
        message = message,
        actionLabel = null,
        onAction = {},
        modifier = modifier
    )
}

@Composable
fun LoadingPage(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        LoadingIndicator()
    }
}

@Composable
fun LoadingIndicator(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.loading)
    CircularProgressIndicator(modifier = modifier.semantics { contentDescription = description })
}

@Composable
private fun StatePage(
    @RawRes animation: Int,
    @StringRes title: Int,
    @StringRes message: Int,
    @StringRes actionLabel: Int?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        StateAnimation(animation)
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(message),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null) {
            Button(onClick = onAction) {
                Text(text = stringResource(actionLabel))
            }
        }
    }
}

@Composable
private fun StateAnimation(@RawRes animation: Int) {
    val context = LocalContext.current
    val animationsEnabled =
        remember(context) {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) !=
                0f
        }
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(animation))
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        isPlaying = animationsEnabled,
        ignoreSystemAnimatorScale = true
    )
    LottieAnimation(
        composition = composition,
        progress = { if (animationsEnabled) progress else STILL_FRAME_PROGRESS },
        modifier = Modifier.size(200.dp)
    )
}

private const val STILL_FRAME_PROGRESS = 0.5f

@Preview(name = "Error 500 light")
@Preview(name = "Error 500 dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ErrorPagePreview() {
    MyMovieTheme {
        Surface { ErrorPage(error = AppError.Server, onRetry = {}) }
    }
}
