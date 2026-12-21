package com.app.mymovie.domain.model

data class MovieDetail(
    val id: Int,
    val title: String,
    val overview: String?,
    val backdropUrl: String?,
    val releaseYear: Int?,
    val runtimeMinutes: Int?,
    val rating: Double?,
    val genres: List<String>,
    val videos: List<Video>
)

data class Video(
    val key: String,
    val name: String?,
    val site: String,
    val type: String,
    val official: Boolean
)

data class Trailer(val youtubeKey: String, val name: String?)
