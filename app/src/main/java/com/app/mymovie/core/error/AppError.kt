package com.app.mymovie.core.error

sealed interface AppError {
    data object Offline : AppError

    data object Server : AppError

    data object InsecureConnection : AppError

    data object ConnectionFailed : AppError

    data object Unauthorized : AppError

    data object NotFound : AppError

    data object RateLimited : AppError

    data object Unexpected : AppError
}

class AppException(val error: AppError, cause: Throwable? = null) :
    Exception(error.toString(), cause)
