package com.app.mymovie.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

sealed interface AppRoute : NavKey {
    @Serializable
    data object Genres : AppRoute

    @Serializable
    data class Movies(val genreId: Int, val genreName: String) : AppRoute

    @Serializable
    data class MovieDetail(val movieId: Int) : AppRoute

    @Serializable
    data object About : AppRoute
}
