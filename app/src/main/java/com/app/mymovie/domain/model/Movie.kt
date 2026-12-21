package com.app.mymovie.domain.model

data class Movie(
    val id: Int,
    val title: String,
    val posterUrl: String?,
    val releaseYear: Int?,
    val rating: Double?
)
