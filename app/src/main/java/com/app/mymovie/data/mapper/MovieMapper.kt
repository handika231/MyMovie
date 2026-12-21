package com.app.mymovie.data.mapper

import com.app.mymovie.data.remote.dto.MovieDto
import com.app.mymovie.domain.model.Movie

private const val IMAGE_BASE_URL = "https://image.tmdb.org/t/p/"
private const val POSTER_SIZE = "w342"
private const val YEAR_LENGTH = 4

internal fun tmdbImageUrl(size: String, path: String?): String? =
    path?.takeIf { it.isNotBlank() }?.let { "$IMAGE_BASE_URL$size$it" }

internal fun String?.toReleaseYear(): Int? = this?.takeIf {
    it.length >= YEAR_LENGTH
}?.take(YEAR_LENGTH)?.toIntOrNull()

internal fun Double?.toRating(): Double? = this?.takeIf { it > 0.0 }

fun MovieDto.toDomain(): Movie? {
    val title = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return Movie(
        id = id,
        title = title,
        posterUrl = tmdbImageUrl(POSTER_SIZE, posterPath),
        releaseYear = releaseDate.toReleaseYear(),
        rating = voteAverage.toRating()
    )
}
