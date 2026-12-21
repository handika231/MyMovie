package com.app.mymovie.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.error.AppException
import com.app.mymovie.core.error.ErrorMapper
import com.app.mymovie.data.mapper.toDomain
import com.app.mymovie.data.paging.MoviePagingSource
import com.app.mymovie.data.paging.ReviewPagingSource
import com.app.mymovie.data.paging.TmdbPagingSource
import com.app.mymovie.data.remote.TmdbApi
import com.app.mymovie.domain.model.Genre
import com.app.mymovie.domain.model.Movie
import com.app.mymovie.domain.model.MovieDetail
import com.app.mymovie.domain.model.Review
import com.app.mymovie.domain.repository.MovieRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class MovieRepositoryImpl(
    private val api: TmdbApi,
    private val errorMapper: ErrorMapper,
    private val ioDispatcher: CoroutineDispatcher
) : MovieRepository {
    override suspend fun getGenres(): List<Genre> = withContext(ioDispatcher) {
        errorMapper.call { api.getGenres().toDomain() }
    }

    override fun getMoviesByGenre(genreId: Int): Flow<PagingData<Movie>> =
        Pager(config = pagingConfig, pagingSourceFactory = {
            MoviePagingSource(api, errorMapper, genreId)
        })
            .flow
            .flowOn(ioDispatcher)

    override fun getReviews(movieId: Int): Flow<PagingData<Review>> =
        Pager(config = pagingConfig, pagingSourceFactory = {
            ReviewPagingSource(api, errorMapper, movieId)
        })
            .flow
            .flowOn(ioDispatcher)

    override suspend fun getMovieDetail(movieId: Int): MovieDetail = withContext(ioDispatcher) {
        errorMapper.call {
            api.getMovieDetail(movieId, appendToResponse = APPEND_VIDEOS).toDomain()
                ?: throw AppException(AppError.Unexpected)
        }
    }

    private companion object {
        const val APPEND_VIDEOS = "videos"

        val pagingConfig =
            PagingConfig(pageSize = TmdbPagingSource.PAGE_SIZE, enablePlaceholders = false)
    }
}
