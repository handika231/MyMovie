package com.app.mymovie.domain.model

data class Review(
    val id: String,
    val author: String?,
    val content: String,
    val rating: Double?,
    val createdDate: String?
)
