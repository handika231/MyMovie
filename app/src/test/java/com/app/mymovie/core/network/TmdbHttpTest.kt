package com.app.mymovie.core.network

import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.error.AppException
import com.app.mymovie.core.error.ErrorMapper
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.CertificatePinner
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class TmdbHttpTest {
    private val server = MockWebServer()

    @Before
    fun setUp() {
        server.enqueue(MockResponse.Builder().code(200).body("{}").build())
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `adds api key and language to every request`() {
        server.start()
        val client = createTmdbOkHttpClient(ApiKeyInterceptor("test-key"))

        client.get(server.url("/3/genre/movie/list?page=2").toString())

        val url = server.takeRequest().url
        assertEquals("test-key", url.queryParameter("api_key"))
        assertEquals("en-US", url.queryParameter("language"))
        assertEquals("2", url.queryParameter("page"))
    }

    @Test
    fun `logs requests at BASIC level with the api key redacted`() {
        server.start()
        val lines = mutableListOf<String>()
        val client = createTmdbOkHttpClient(ApiKeyInterceptor("test-key"), logger = { lines += it })

        client.get(server.url("/3/genre/movie/list").toString())

        assertTrue(lines.isNotEmpty())
        assertTrue(lines.all { "api_key=%E2%96%88%E2%96%88" in it })
        assertFalse(lines.any { "test-key" in it })
        assertFalse("BASIC must not log bodies", lines.any { it == "{}" })
    }

    @Test
    fun `inspector sees requests without the api key while the server receives it`() {
        server.start()
        val inspectedUrls = mutableListOf<HttpUrl>()
        val inspector =
            Interceptor { chain ->
                inspectedUrls += chain.request().url
                chain.proceed(chain.request())
            }
        val client = createTmdbOkHttpClient(ApiKeyInterceptor("test-key"), inspector = inspector)

        client.get(server.url("/3/genre/movie/list").toString())

        assertEquals(listOf(null), inspectedUrls.map { it.queryParameter("api_key") })
        assertEquals("test-key", server.takeRequest().url.queryParameter("api_key"))
    }

    @Test
    fun `matching root pin allows the request`() = runTest {
        server.start()
        val tls = TlsSetup()
        server.useHttps(tls.serverCertificates.sslSocketFactory())
        val client = tls.client(CertificatePinner.pin(tls.root.certificate))

        val code = ErrorMapper(
            ConnectivityChecker {
                true
            }
        ).call { client.get(server.url("/3/").toString()) }

        assertEquals(200, code)
    }

    @Test
    fun `wrong pin fails the request with InsecureConnection`() = runTest {
        server.start()
        val tls = TlsSetup()
        server.useHttps(tls.serverCertificates.sslSocketFactory())
        val otherRoot = HeldCertificate.Builder().certificateAuthority(0).build()
        val client = tls.client(CertificatePinner.pin(otherRoot.certificate))

        try {
            ErrorMapper(
                ConnectivityChecker {
                    true
                }
            ).call { client.get(server.url("/3/").toString()) }
            fail("Expected the pin mismatch to fail the request")
        } catch (e: AppException) {
            assertEquals(AppError.InsecureConnection, e.error)
        }
    }

    @Test
    fun `production pinner pins only the TMDB API host to Amazon Root CA 1`() {
        val apiPins = tmdbCertificatePinner.findMatchingPins(TMDB_API_HOST).map { it.toString() }

        assertTrue("sha256/++MBgDH5WGvL9Bcn5Be30cRcL0f5O+NyoXuWtQdX1aI=" in apiPins)
        assertEquals(5, apiPins.size)
        assertTrue(tmdbCertificatePinner.findMatchingPins("image.tmdb.org").isEmpty())
    }

    @Test
    fun `retrofit targets the TMDB v3 base url`() {
        val retrofit = createTmdbRetrofit(OkHttpClient())

        assertEquals("https://api.themoviedb.org/3/", retrofit.baseUrl().toString())
    }

    private fun OkHttpClient.get(url: String): Int =
        newCall(Request.Builder().url(url).build()).execute().use { it.code }

    private inner class TlsSetup {
        val root: HeldCertificate = HeldCertificate.Builder().certificateAuthority(0).build()
        private val leaf =
            HeldCertificate
                .Builder()
                .addSubjectAlternativeName(server.hostName)
                .signedBy(root)
                .build()
        val serverCertificates: HandshakeCertificates =
            HandshakeCertificates.Builder().heldCertificate(leaf, root.certificate).build()
        private val clientCertificates =
            HandshakeCertificates.Builder().addTrustedCertificate(root.certificate).build()

        fun client(pin: String): OkHttpClient {
            val pinner = CertificatePinner.Builder().add(server.hostName, pin).build()
            return createTmdbOkHttpClient(ApiKeyInterceptor("test-key"), certificatePinner = pinner)
                .newBuilder()
                .sslSocketFactory(
                    clientCertificates.sslSocketFactory(),
                    clientCertificates.trustManager
                )
                .build()
        }
    }
}
