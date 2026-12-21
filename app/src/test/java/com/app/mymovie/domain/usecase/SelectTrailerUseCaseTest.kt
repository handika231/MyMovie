package com.app.mymovie.domain.usecase

import com.app.mymovie.domain.model.Trailer
import com.app.mymovie.domain.model.Video
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SelectTrailerUseCaseTest {
    private val selectTrailer = SelectTrailerUseCase()

    private fun video(
        key: String,
        type: String,
        official: Boolean = false,
        site: String = "YouTube"
    ) = Video(key = key, name = "Video $key", site = site, type = type, official = official)

    @Test
    fun `prefers an official trailer over earlier unofficial trailers and teasers`() {
        val videos =
            listOf(
                video("teaser", "Teaser", official = true),
                video("fan", "Trailer"),
                video("official", "Trailer", official = true)
            )

        assertEquals(Trailer("official", "Video official"), selectTrailer(videos))
    }

    @Test
    fun `falls back to any trailer when none is official`() {
        val videos = listOf(video("teaser", "Teaser", official = true), video("trailer", "Trailer"))

        assertEquals("trailer", selectTrailer(videos)?.youtubeKey)
    }

    @Test
    fun `falls back to a teaser when there is no trailer`() {
        val videos = listOf(video("clip", "Clip", official = true), video("teaser", "Teaser"))

        assertEquals("teaser", selectTrailer(videos)?.youtubeKey)
    }

    @Test
    fun `keeps TMDB order within the same rank`() {
        val videos =
            listOf(
                video("first", "Trailer", official = true),
                video("second", "Trailer", official = true)
            )

        assertEquals("first", selectTrailer(videos)?.youtubeKey)
    }

    @Test
    fun `ignores videos that are not on YouTube`() {
        val videos =
            listOf(
                video("vimeo", "Trailer", official = true, site = "Vimeo"),
                video("yt-teaser", "Teaser")
            )

        assertEquals("yt-teaser", selectTrailer(videos)?.youtubeKey)
    }

    @Test
    fun `returns null when there are no videos or no candidates`() {
        assertNull(selectTrailer(emptyList()))
        assertNull(selectTrailer(listOf(video("clip", "Clip"), video("bts", "Behind the Scenes"))))
    }
}
