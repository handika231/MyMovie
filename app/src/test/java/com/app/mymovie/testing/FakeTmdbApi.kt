package com.app.mymovie.testing

import com.app.mymovie.data.remote.TmdbApi
import com.app.mymovie.data.remote.dto.GenreListDto
import com.app.mymovie.data.remote.dto.MovieDetailDto
import com.app.mymovie.data.remote.dto.MovieDto
import com.app.mymovie.data.remote.dto.PagedDto
import com.app.mymovie.data.remote.dto.ReviewDto

class FakeTmdbApi : TmdbApi {
    val moviePages = mutableMapOf<Int, PagedDto<MovieDto>>()
    val movieFailures = mutableMapOf<Int, Throwable>()
    val reviewPages = mutableMapOf<Int, PagedDto<ReviewDto>>()
    val reviewFailures = mutableMapOf<Int, Throwable>()

    override suspend fun getGenres(): GenreListDto = GenreListDto(genres = emptyList())

    override suspend fun discoverMovies(
        genreId: Int,
        includeAdult: Boolean,
        sortBy: String,
        page: Int
    ): PagedDto<MovieDto> {
        movieFailures.remove(page)?.let { throw it }
        return moviePages[page] ?: PagedDto(page = page, results = emptyList(), totalPages = page)
    }

    override suspend fun getMovieDetail(movieId: Int, appendToResponse: String): MovieDetailDto =
        MovieDetailDto(id = movieId, title = "Movie $movieId")

    override suspend fun getReviews(movieId: Int, page: Int): PagedDto<ReviewDto> {
        reviewFailures.remove(page)?.let { throw it }
        return reviewPages[page] ?: PagedDto(page = page, results = emptyList(), totalPages = page)
    }
}

fun reviewPage(page: Int, totalPages: Int, vararg ids: String) = PagedDto(
    page = page,
    results = ids.map { ReviewDto(id = it, author = "Author $it", content = "Review $it") },
    totalPages = totalPages
)

fun movieDto(id: Int) = MovieDto(id = id, title = "Movie $id")

fun moviePage(page: Int, totalPages: Int, vararg ids: Int) =
    PagedDto(page = page, results = ids.map(::movieDto), totalPages = totalPages)
