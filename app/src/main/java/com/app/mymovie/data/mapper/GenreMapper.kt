package com.app.mymovie.data.mapper

import com.app.mymovie.data.remote.dto.GenreDto
import com.app.mymovie.data.remote.dto.GenreListDto
import com.app.mymovie.domain.model.Genre

fun GenreDto.toDomain(): Genre? = name?.trim()?.takeIf {
    it.isNotEmpty()
}?.let { Genre(id = id, name = it) }

fun GenreListDto.toDomain(): List<Genre> = genres.orEmpty().mapNotNull { it.toDomain() }
