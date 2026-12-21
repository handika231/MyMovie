package com.app.mymovie.data.mapper

import com.app.mymovie.data.remote.dto.AuthorDetailsDto
import com.app.mymovie.data.remote.dto.ReviewDto
import com.app.mymovie.domain.model.Review
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewMapperTest {
    @Test
    fun `maps author, trimmed content, rating and creation date`() {
        val dto =
            ReviewDto(
                id = "r1",
                author = "Jane",
                content = "  Great film.  ",
                createdAt = "2024-05-01T10:15:30.000Z",
                authorDetails = AuthorDetailsDto(username = "jane99", rating = 8.0)
            )

        assertEquals(Review("r1", "Jane", "Great film.", 8.0, "2024-05-01"), dto.toDomain())
    }

    @Test
    fun `falls back to the username when the author name is blank`() {
        val dto =
            ReviewDto(
                id = "r1",
                author = " ",
                content = "Ok",
                authorDetails = AuthorDetailsDto(username = "jane99")
            )

        assertEquals("jane99", dto.toDomain()?.author)
    }

    @Test
    fun `null fields become null`() {
        assertEquals(
            Review("r1", null, "Ok", null, null),
            ReviewDto(id = "r1", content = "Ok").toDomain()
        )
    }

    @Test
    fun `malformed date and zero rating become null`() {
        val review =
            ReviewDto(
                id = "r1",
                content = "Ok",
                createdAt = "May 2024",
                authorDetails = AuthorDetailsDto(rating = 0.0)
            )
                .toDomain()

        assertNull(review?.createdDate)
        assertNull(review?.rating)
    }

    @Test
    fun `drops a review with no text`() {
        assertNull(ReviewDto(id = "r1", content = null).toDomain())
        assertNull(ReviewDto(id = "r2", content = "   ").toDomain())
    }
}
