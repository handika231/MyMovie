package com.app.mymovie.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PagedDto<T>(
    val page: Int? = null,
    val results: List<T>? = null,
    @SerialName("total_pages") val totalPages: Int? = null
)

@Serializable
data class MovieDto(
    val id: Int,
    val title: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null
)
