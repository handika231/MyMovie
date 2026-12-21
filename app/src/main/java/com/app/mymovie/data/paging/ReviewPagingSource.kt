package com.app.mymovie.data.paging

import com.app.mymovie.core.error.ErrorMapper
import com.app.mymovie.data.mapper.toDomain
import com.app.mymovie.data.remote.TmdbApi
import com.app.mymovie.data.remote.dto.PagedDto
import com.app.mymovie.data.remote.dto.ReviewDto
import com.app.mymovie.domain.model.Review

class ReviewPagingSource(
    private val api: TmdbApi,
    errorMapper: ErrorMapper,
    private val movieId: Int
) : TmdbPagingSource<ReviewDto, Review>(errorMapper) {
    override suspend fun fetch(page: Int): PagedDto<ReviewDto> =
        api.getReviews(movieId = movieId, page = page)

    override fun toItem(dto: ReviewDto): Review? = dto.toDomain()

    override fun keyOf(item: Review): Any = item.id
}
