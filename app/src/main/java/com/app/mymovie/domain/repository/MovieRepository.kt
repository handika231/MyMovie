package com.app.mymovie.domain.repository

import androidx.paging.PagingData
import com.app.mymovie.domain.model.Genre
import com.app.mymovie.domain.model.Movie
import com.app.mymovie.domain.model.MovieDetail
import com.app.mymovie.domain.model.Review
import kotlinx.coroutines.flow.Flow

interface MovieRepository {
    suspend fun getGenres(): List<Genre>

    fun getMoviesByGenre(genreId: Int): Flow<PagingData<Movie>>

    suspend fun getMovieDetail(movieId: Int): MovieDetail

    fun getReviews(movieId: Int): Flow<PagingData<Review>>
}
