package com.app.mymovie.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import com.app.mymovie.presentation.about.AboutScreen
import com.app.mymovie.presentation.detail.MovieDetailRoute
import com.app.mymovie.presentation.genres.GenresRoute
import com.app.mymovie.presentation.movies.MoviesRoute

@Composable
fun AppNavDisplay(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(AppRoute.Genres)
    val goBack: () -> Unit = { backStack.removeLastOrNull() }
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = goBack,
        transitionSpec = { slide(SlideDirection.Start) },
        popTransitionSpec = { slide(SlideDirection.End) },
        predictivePopTransitionSpec = { slide(SlideDirection.End) },
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
        entryProvider =
            entryProvider {
                entry<AppRoute.Genres> {
                    GenresRoute(
                        onGenreClick = { genre ->
                            backStack.add(AppRoute.Movies(genre.id, genre.name))
                        },
                        onAboutClick = { backStack.add(AppRoute.About) }
                    )
                }
                entry<AppRoute.Movies> { route ->
                    MoviesRoute(
                        genreId = route.genreId,
                        genreName = route.genreName,
                        onMovieClick = { movie -> backStack.add(AppRoute.MovieDetail(movie.id)) },
                        onBack = goBack
                    )
                }
                entry<AppRoute.MovieDetail> { route ->
                    MovieDetailRoute(movieId = route.movieId, onBack = goBack)
                }
                entry<AppRoute.About> {
                    AboutScreen(onBack = goBack)
                }
            }
    )
}

private fun <T : Any> AnimatedContentTransitionScope<Scene<T>>.slide(
    direction: SlideDirection
): ContentTransform = slideIntoContainer(direction, tween(NAV_TRANSITION_MILLIS)) togetherWith
    slideOutOfContainer(direction, tween(NAV_TRANSITION_MILLIS))

private const val NAV_TRANSITION_MILLIS = 300
