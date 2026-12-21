package com.app.mymovie.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class GenreListDto(val genres: List<GenreDto>? = null)

@Serializable
data class GenreDto(val id: Int, val name: String? = null)
