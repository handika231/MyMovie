package com.app.mymovie.data.mapper

import com.app.mymovie.data.remote.dto.MovieDto
import com.app.mymovie.domain.model.Movie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MovieMapperTest {
    @Test
    fun `maps all fields and builds a w342 poster url`() {
        val dto =
            MovieDto(
                id = 550,
                title = " Fight Club ",
                posterPath = "/poster.jpg",
                releaseDate = "1999-10-15",
                voteAverage = 8.4
            )

        assertEquals(
            Movie(550, "Fight Club", "https://image.tmdb.org/t/p/w342/poster.jpg", 1999, 8.4),
            dto.toDomain()
        )
    }

    @Test
    fun `missing optional fields become null so no image request is sent`() {
        val movie = MovieDto(id = 1, title = "Untitled draft").toDomain()

        assertEquals(Movie(1, "Untitled draft", null, null, null), movie)
    }

    @Test
    fun `blank poster path, malformed date and unrated movie become null`() {
        val movie = MovieDto(
            id = 1,
            title = "A",
            posterPath = " ",
            releaseDate = "20",
            voteAverage = 0.0
        ).toDomain()

        assertNull(movie?.posterUrl)
        assertNull(movie?.releaseYear)
        assertNull(movie?.rating)
    }

    @Test
    fun `drops a movie with a null or blank title`() {
        assertNull(MovieDto(id = 1, title = null).toDomain())
        assertNull(MovieDto(id = 2, title = "   ").toDomain())
    }
}
