package com.app.mymovie.core.error

fun Throwable.toAppError(): AppError = (this as? AppException)?.error ?: AppError.Unexpected
