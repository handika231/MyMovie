package com.app.mymovie.core.error

import com.app.mymovie.core.network.ConnectivityChecker
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ErrorMapperTest {
    private val online = ErrorMapper { true }
    private val offline = ErrorMapper { false }

    private fun http(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody(null)))

    @Test
    fun `returns Offline when request fails without network`() {
        assertEquals(AppError.Offline, offline.map(IOException("no route")))
    }

    @Test
    fun `returns ConnectionFailed when request times out while online`() {
        assertEquals(AppError.ConnectionFailed, online.map(SocketTimeoutException()))
        assertEquals(AppError.ConnectionFailed, online.map(IOException("reset")))
    }

    @Test
    fun `returns Server error for every 5xx status`() {
        listOf(500, 503, 599).forEach { code ->
            assertEquals("HTTP $code", AppError.Server, online.map(http(code)))
        }
    }

    @Test
    fun `returns InsecureConnection for pin mismatch and handshake failure even when offline`() {
        listOf(online, offline).forEach { mapper ->
            assertEquals(AppError.InsecureConnection, mapper.map(SSLPeerUnverifiedException("pin")))
            assertEquals(
                AppError.InsecureConnection,
                mapper.map(SSLHandshakeException("handshake"))
            )
        }
    }

    @Test
    fun `returns InsecureConnection when a pin mismatch is suppressed by a later route failure`() {
        val lastRouteFailure =
            ConnectException("refused").apply { addSuppressed(SSLPeerUnverifiedException("pin")) }

        assertEquals(AppError.InsecureConnection, offline.map(lastRouteFailure))
        assertEquals(
            AppError.InsecureConnection,
            online.map(IOException(SSLHandshakeException("handshake")))
        )
    }

    @Test
    fun `returns Unauthorized when response is 401`() {
        assertEquals(AppError.Unauthorized, online.map(http(401)))
    }

    @Test
    fun `returns NotFound when response is 404`() {
        assertEquals(AppError.NotFound, online.map(http(404)))
    }

    @Test
    fun `returns RateLimited when response is 429`() {
        assertEquals(AppError.RateLimited, online.map(http(429)))
    }

    @Test
    fun `returns Unexpected for parsing failures, other statuses and unknown exceptions`() {
        assertEquals(AppError.Unexpected, online.map(SerializationException("bad json")))
        assertEquals(AppError.Unexpected, online.map(http(418)))
        assertEquals(AppError.Unexpected, online.map(http(600)))
        assertEquals(AppError.Unexpected, online.map(IllegalStateException()))
    }

    @Test
    fun `keeps the error carried by an AppException`() {
        assertEquals(AppError.NotFound, online.map(AppException(AppError.NotFound)))
    }

    @Test
    fun `paging errors resolve to their AppError, anything else is Unexpected`() {
        assertEquals(AppError.Offline, AppException(AppError.Offline).toAppError())
        assertEquals(AppError.Unexpected, IllegalStateException().toAppError())
    }

    @Test
    fun `call returns the block result on success`() = runTest {
        assertEquals(42, online.call { 42 })
    }

    @Test
    fun `call wraps failures in AppException with the mapped error`() = runTest {
        val cause = http(500)
        try {
            online.call { throw cause }
            fail("Expected AppException")
        } catch (e: AppException) {
            assertEquals(AppError.Server, e.error)
            assertSame(cause, e.cause)
        }
    }

    @Test
    fun `call rethrows CancellationException unchanged`() = runTest {
        val cancellation = CancellationException("cancelled")
        try {
            online.call { throw cancellation }
            fail("Expected CancellationException")
        } catch (e: CancellationException) {
            assertSame(cancellation, e)
        }
    }
}
