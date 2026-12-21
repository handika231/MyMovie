package com.app.mymovie.testing

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.testing.asPagingSourceFactory
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.error.AppException
import com.app.mymovie.domain.model.Genre
import com.app.mymovie.domain.model.Movie
import com.app.mymovie.domain.model.MovieDetail
import com.app.mymovie.domain.model.Review
import com.app.mymovie.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow

class FakeMovieRepository : MovieRepository {
    var genres: List<Genre> = emptyList()
    var genresError: AppError? = null
    val moviesByGenre = mutableMapOf<Int, List<Movie>>()

    var moviesError: AppError? = null
    var moviesErrorFromPage = 1
    val details = mutableMapOf<Int, MovieDetail>()
    var detailError: AppError? = null
    val reviewsByMovie = mutableMapOf<Int, List<Review>>()

    override suspend fun getGenres(): List<Genre> {
        genresError?.let { throw AppException(it) }
        return genres
    }

    override fun getMoviesByGenre(genreId: Int): Flow<PagingData<Movie>> {
        val movies = moviesByGenre[genreId].orEmpty()
        val config = PagingConfig(pageSize = PAGE_SIZE, prefetchDistance = PREFETCH_DISTANCE)
        return Pager(config) { MoviePages(movies) }.flow
    }

    override suspend fun getMovieDetail(movieId: Int): MovieDetail {
        detailError?.let { throw AppException(it) }
        return details[movieId] ?: throw AppException(AppError.NotFound)
    }

    override fun getReviews(movieId: Int): Flow<PagingData<Review>> {
        val sourceFactory = reviewsByMovie[movieId].orEmpty().asPagingSourceFactory()
        return Pager(PagingConfig(pageSize = PAGE_SIZE), pagingSourceFactory = sourceFactory).flow
    }

    private inner class MoviePages(private val movies: List<Movie>) : PagingSource<Int, Movie>() {
        override fun getRefreshKey(state: PagingState<Int, Movie>): Int? = null

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Movie> {
            val page = params.key ?: 1
            val error = moviesError
            if (error != null && page >= moviesErrorFromPage) {
                return LoadResult.Error(AppException(error))
            }
            return LoadResult.Page(
                data = movies.drop((page - 1) * PAGE_SIZE).take(PAGE_SIZE),
                prevKey = null,
                nextKey = if (page * PAGE_SIZE < movies.size) page + 1 else null
            )
        }
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val PREFETCH_DISTANCE = 1
    }
}
