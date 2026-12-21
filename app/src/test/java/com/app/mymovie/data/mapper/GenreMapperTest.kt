package com.app.mymovie.data.mapper

import com.app.mymovie.data.remote.dto.GenreDto
import com.app.mymovie.data.remote.dto.GenreListDto
import com.app.mymovie.domain.model.Genre
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GenreMapperTest {
    @Test
    fun `maps id and trimmed name`() {
        assertEquals(Genre(28, "Action"), GenreDto(id = 28, name = " Action ").toDomain())
    }

    @Test
    fun `drops a genre with a null or blank name`() {
        assertNull(GenreDto(id = 1, name = null).toDomain())
        assertNull(GenreDto(id = 2, name = "  ").toDomain())
    }

    @Test
    fun `returns an empty list when genres are null or empty`() {
        assertEquals(emptyList<Genre>(), GenreListDto(genres = null).toDomain())
        assertEquals(emptyList<Genre>(), GenreListDto(genres = emptyList()).toDomain())
    }

    @Test
    fun `keeps server order and skips unusable entries`() {
        val dto =
            GenreListDto(
                genres = listOf(GenreDto(28, "Action"), GenreDto(0, null), GenreDto(35, "Comedy"))
            )

        assertEquals(listOf(Genre(28, "Action"), Genre(35, "Comedy")), dto.toDomain())
    }
}
