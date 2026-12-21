package com.app.mymovie.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.app.mymovie.R
import com.app.mymovie.domain.model.Trailer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

@Composable
fun TrailerSection(
    trailer: Trailer?,
    trailerFailed: Boolean,
    onTrailerError: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            trailer == null -> InfoText(stringResource(R.string.trailer_none))
            trailerFailed -> TrailerFallback(trailer)
            else -> InlinePlayer(trailer, onTrailerError)
        }
    }
}

@Composable
private fun InfoText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun TrailerFallback(trailer: Trailer) {
    val uriHandler = LocalUriHandler.current
    InfoText(stringResource(R.string.trailer_failed))
    Button(onClick = { uriHandler.openUri(YOUTUBE_WATCH_URL + trailer.youtubeKey) }) {
        Text(stringResource(R.string.action_open_in_youtube))
    }
}

@Composable
private fun InlinePlayer(trailer: Trailer, onError: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnError by rememberUpdatedState(onError)
    val description = stringResource(
        R.string.trailer_content_description,
        trailer.name ?: trailer.youtubeKey
    )
    key(trailer.youtubeKey) {
        AndroidView(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(VIDEO_ASPECT_RATIO)
                    .semantics { contentDescription = description },
            factory = { context ->
                YouTubePlayerView(context).apply {
                    enableAutomaticInitialization = false
                    lifecycle.addObserver(this)
                    val listener =
                        object : AbstractYouTubePlayerListener() {
                            override fun onReady(youTubePlayer: YouTubePlayer) {
                                youTubePlayer.cueVideo(trailer.youtubeKey, 0f)
                            }

                            override fun onError(
                                youTubePlayer: YouTubePlayer,
                                error: PlayerConstants.PlayerError
                            ) {
                                currentOnError()
                            }
                        }
                    initialize(listener, IFramePlayerOptions.Builder(context).controls(1).build())
                }
            },
            onRelease = { view ->
                lifecycle.removeObserver(view)
                if (lifecycle.currentState != Lifecycle.State.DESTROYED) view.release()
            }
        )
    }
}

private const val VIDEO_ASPECT_RATIO = 16f / 9f
private const val YOUTUBE_WATCH_URL = "https://www.youtube.com/watch?v="
