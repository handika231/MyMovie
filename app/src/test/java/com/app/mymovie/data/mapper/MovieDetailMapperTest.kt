package com.app.mymovie.data.mapper

import com.app.mymovie.data.remote.dto.GenreDto
import com.app.mymovie.data.remote.dto.MovieDetailDto
import com.app.mymovie.data.remote.dto.VideoDto
import com.app.mymovie.data.remote.dto.VideoListDto
import com.app.mymovie.domain.model.MovieDetail
import com.app.mymovie.domain.model.Video
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MovieDetailMapperTest {
    @Test
    fun `maps all fields with a w780 backdrop`() {
        val dto =
            MovieDetailDto(
                id = 550,
                title = "Fight Club",
                overview = " An insomniac office worker... ",
                backdropPath = "/backdrop.jpg",
                releaseDate = "1999-10-15",
                runtime = 139,
                voteAverage = 8.4,
                genres = listOf(GenreDto(18, "Drama"), GenreDto(0, null)),
                videos =
                    VideoListDto(
                        listOf(
                            VideoDto(
                                "v1",
                                key = "abc",
                                name = "Trailer",
                                site = "YouTube",
                                type = "Trailer",
                                official = true
                            )
                        )
                    )
            )

        assertEquals(
            MovieDetail(
                id = 550,
                title = "Fight Club",
                overview = "An insomniac office worker...",
                backdropUrl = "https://image.tmdb.org/t/p/w780/backdrop.jpg",
                releaseYear = 1999,
                runtimeMinutes = 139,
                rating = 8.4,
                genres = listOf("Drama"),
                videos = listOf(Video("abc", "Trailer", "YouTube", "Trailer", official = true))
            ),
            dto.toDomain()
        )
    }

    @Test
    fun `null fields become null or empty lists`() {
        val detail = MovieDetailDto(id = 1, title = "Untitled").toDomain()

        assertEquals(
            MovieDetail(1, "Untitled", null, null, null, null, null, emptyList(), emptyList()),
            detail
        )
    }

    @Test
    fun `blank overview, zero runtime and empty video list become absent`() {
        val detail =
            MovieDetailDto(
                id = 1,
                title = "A",
                overview = "  ",
                runtime = 0,
                videos = VideoListDto(results = emptyList())
            )
                .toDomain()

        assertNull(detail?.overview)
        assertNull(detail?.runtimeMinutes)
        assertEquals(emptyList<Video>(), detail?.videos)
    }

    @Test
    fun `returns null when the title is missing`() {
        assertNull(MovieDetailDto(id = 1, title = null).toDomain())
    }

    @Test
    fun `drops videos without key, site or type and keeps unnamed or unflagged ones`() {
        val videos =
            listOf(
                VideoDto("1", key = null, site = "YouTube", type = "Trailer"),
                VideoDto("2", key = "k2", site = null, type = "Trailer"),
                VideoDto("3", key = "k3", site = "YouTube", type = null),
                VideoDto(
                    "4",
                    key = "k4",
                    name = null,
                    site = "YouTube",
                    type = "Teaser",
                    official = null
                )
            )

        assertEquals(
            listOf(Video("k4", null, "YouTube", "Teaser", official = false)),
            MovieDetailDto(id = 1, title = "A", videos = VideoListDto(videos)).toDomain()?.videos
        )
    }
}
