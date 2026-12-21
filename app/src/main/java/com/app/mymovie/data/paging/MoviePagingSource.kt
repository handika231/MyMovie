package com.app.mymovie.data.paging

import com.app.mymovie.core.error.ErrorMapper
import com.app.mymovie.data.mapper.toDomain
import com.app.mymovie.data.remote.TmdbApi
import com.app.mymovie.data.remote.dto.MovieDto
import com.app.mymovie.data.remote.dto.PagedDto
import com.app.mymovie.domain.model.Movie

class MoviePagingSource(
    private val api: TmdbApi,
    errorMapper: ErrorMapper,
    private val genreId: Int
) : TmdbPagingSource<MovieDto, Movie>(errorMapper) {
    override suspend fun fetch(page: Int): PagedDto<MovieDto> = api.discoverMovies(
        genreId = genreId,
        includeAdult = false,
        sortBy = SORT_BY_POPULARITY,
        page = page
    )

    override fun toItem(dto: MovieDto): Movie? = dto.toDomain()

    override fun keyOf(item: Movie): Any = item.id

    private companion object {
        const val SORT_BY_POPULARITY = "popularity.desc"
    }
}
