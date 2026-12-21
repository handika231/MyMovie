package com.app.mymovie.core.error

import com.app.mymovie.core.network.ConnectivityChecker
import java.io.IOException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import kotlin.coroutines.cancellation.CancellationException
import retrofit2.HttpException

class ErrorMapper(private val connectivityChecker: ConnectivityChecker) {
    fun map(throwable: Throwable): AppError = when {
        throwable is AppException -> throwable.error

        throwable is HttpException -> fromHttpCode(throwable.code())

        throwable.hasTlsFailure() -> AppError.InsecureConnection

        throwable is IOException ->
            if (connectivityChecker.isOnline()) AppError.ConnectionFailed else AppError.Offline

        else -> AppError.Unexpected
    }

    suspend fun <T> call(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (
        // Every failure must reach the UI as an AppError, so all exceptions are mapped here.
        @Suppress("TooGenericExceptionCaught") e: Exception
    ) {
        throw AppException(map(e), e)
    }

    private fun fromHttpCode(code: Int): AppError = when (code) {
        HTTP_UNAUTHORIZED -> AppError.Unauthorized
        HTTP_NOT_FOUND -> AppError.NotFound
        HTTP_TOO_MANY_REQUESTS -> AppError.RateLimited
        in SERVER_ERRORS -> AppError.Server
        else -> AppError.Unexpected
    }

    private fun Throwable.hasTlsFailure(): Boolean = this is SSLPeerUnverifiedException ||
        this is SSLHandshakeException ||
        suppressed.any { it.hasTlsFailure() } ||
        cause?.takeIf { it !== this }?.hasTlsFailure() == true

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_NOT_FOUND = 404
        const val HTTP_TOO_MANY_REQUESTS = 429
        val SERVER_ERRORS = 500..599
    }
}
