package com.app.mymovie.di

import com.app.mymovie.data.remote.TmdbApi
import com.app.mymovie.data.repository.MovieRepositoryImpl
import com.app.mymovie.domain.repository.MovieRepository
import com.app.mymovie.domain.usecase.SelectTrailerUseCase
import com.app.mymovie.presentation.detail.MovieDetailViewModel
import com.app.mymovie.presentation.genres.GenresViewModel
import com.app.mymovie.presentation.movies.MoviesViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import retrofit2.Retrofit

val dataModule =
    module {
        single<TmdbApi> { get<Retrofit>().create(TmdbApi::class.java) }
        single<MovieRepository> { MovieRepositoryImpl(get(), get(), get(IoDispatcher)) }
        factory { SelectTrailerUseCase() }
    }

val presentationModule =
    module {
        viewModel { GenresViewModel(get()) }
        viewModel { (genreId: Int, genreName: String) ->
            MoviesViewModel(genreId, genreName, get())
        }
        viewModel { (movieId: Int) -> MovieDetailViewModel(movieId, get(), get()) }
    }
