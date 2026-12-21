package com.app.mymovie.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650A4)
val PurpleGrey40 = Color(0xFF625B71)
val Pink40 = Color(0xFF7D5260)

private val RatingStarLight = Color(0xFFF9A825)
private val RatingStarDark = Color(0xFFFFCA28)

val ColorScheme.ratingStar: Color
    get() = if (background.luminance() > HALF_LUMINANCE) RatingStarLight else RatingStarDark

private const val HALF_LUMINANCE = 0.5f
