package com.app.mymovie.data.mapper

import com.app.mymovie.data.remote.dto.MovieDetailDto
import com.app.mymovie.data.remote.dto.VideoDto
import com.app.mymovie.domain.model.MovieDetail
import com.app.mymovie.domain.model.Video

private const val BACKDROP_SIZE = "w780"

fun MovieDetailDto.toDomain(): MovieDetail? {
    val title = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return MovieDetail(
        id = id,
        title = title,
        overview = overview?.trim()?.takeIf { it.isNotEmpty() },
        backdropUrl = tmdbImageUrl(BACKDROP_SIZE, backdropPath),
        releaseYear = releaseDate.toReleaseYear(),
        runtimeMinutes = runtime?.takeIf { it > 0 },
        rating = voteAverage.toRating(),
        genres = genres.orEmpty().mapNotNull { it.toDomain()?.name },
        videos = videos?.results.orEmpty().mapNotNull { it.toDomain() }
    )
}

fun VideoDto.toDomain(): Video? {
    val key = key?.takeIf { it.isNotBlank() }
    if (key == null || site == null || type == null) return null
    return Video(
        key = key,
        name = name?.takeIf { it.isNotBlank() },
        site = site,
        type = type,
        official = official == true
    )
}
