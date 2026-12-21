package com.app.mymovie.domain.usecase

import com.app.mymovie.domain.model.Trailer
import com.app.mymovie.domain.model.Video

class SelectTrailerUseCase {
    operator fun invoke(videos: List<Video>): Trailer? {
        val youtube = videos.filter { it.site == SITE_YOUTUBE }
        val chosen =
            youtube.firstOrNull { it.type == TYPE_TRAILER && it.official }
                ?: youtube.firstOrNull { it.type == TYPE_TRAILER }
                ?: youtube.firstOrNull { it.type == TYPE_TEASER }
        return chosen?.let { Trailer(youtubeKey = it.key, name = it.name) }
    }

    private companion object {
        const val SITE_YOUTUBE = "YouTube"
        const val TYPE_TRAILER = "Trailer"
        const val TYPE_TEASER = "Teaser"
    }
}
