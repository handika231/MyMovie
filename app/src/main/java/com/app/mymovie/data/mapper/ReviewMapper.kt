package com.app.mymovie.data.mapper

import com.app.mymovie.data.remote.dto.ReviewDto
import com.app.mymovie.domain.model.Review

private val ISO_DATE = Regex("""^\d{4}-\d{2}-\d{2}""")

fun ReviewDto.toDomain(): Review? {
    val content = content?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return Review(
        id = id,
        author =
            author?.trim()?.takeIf { it.isNotEmpty() }
                ?: authorDetails?.username?.trim()?.takeIf { it.isNotEmpty() },
        content = content,
        rating = authorDetails?.rating.toRating(),
        createdDate = createdAt?.let { ISO_DATE.find(it)?.value }
    )
}
