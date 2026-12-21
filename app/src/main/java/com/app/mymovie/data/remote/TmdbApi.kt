package com.app.mymovie.data.remote

import com.app.mymovie.data.remote.dto.GenreListDto
import com.app.mymovie.data.remote.dto.MovieDetailDto
import com.app.mymovie.data.remote.dto.MovieDto
import com.app.mymovie.data.remote.dto.PagedDto
import com.app.mymovie.data.remote.dto.ReviewDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApi {
    @GET("genre/movie/list")
    suspend fun getGenres(): GenreListDto

    @GET("discover/movie")
    suspend fun discoverMovies(
        @Query("with_genres") genreId: Int,
        @Query("include_adult") includeAdult: Boolean,
        @Query("sort_by") sortBy: String,
        @Query("page") page: Int
    ): PagedDto<MovieDto>

    @GET("movie/{movie_id}")
    suspend fun getMovieDetail(
        @Path("movie_id") movieId: Int,
        @Query("append_to_response") appendToResponse: String
    ): MovieDetailDto

    @GET("movie/{movie_id}/reviews")
    suspend fun getReviews(
        @Path("movie_id") movieId: Int,
        @Query("page") page: Int
    ): PagedDto<ReviewDto>
}
