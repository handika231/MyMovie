package com.app.mymovie.data.repository

import androidx.paging.testing.asSnapshot
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.error.AppException
import com.app.mymovie.core.error.ErrorMapper
import com.app.mymovie.core.network.ApiKeyInterceptor
import com.app.mymovie.core.network.ConnectivityChecker
import com.app.mymovie.core.network.createTmdbOkHttpClient
import com.app.mymovie.core.network.createTmdbRetrofit
import com.app.mymovie.data.remote.TmdbApi
import com.app.mymovie.domain.model.Genre
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class MovieRepositoryImplTest {
    private val server = MockWebServer()
    private var online = true

    @Before
    fun setUp() {
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun TestScope.repository(
        baseUrl: String = server.url("/3/").toString()
    ): MovieRepositoryImpl {
        val client = createTmdbOkHttpClient(ApiKeyInterceptor("test-key"))
        val api = createTmdbRetrofit(client, baseUrl).create(TmdbApi::class.java)
        return MovieRepositoryImpl(
            api = api,
            errorMapper = ErrorMapper(ConnectivityChecker { online }),
            ioDispatcher = StandardTestDispatcher(testScheduler)
        )
    }

    private fun enqueue(code: Int, body: String = "{}") =
        server.enqueue(MockResponse.Builder().code(code).body(body).build())

    private suspend fun assertGenresError(expected: AppError, repository: MovieRepositoryImpl) {
        try {
            repository.getGenres()
            fail("Expected $expected")
        } catch (e: AppException) {
            assertEquals(expected, e.error)
        }
    }

    @Test
    fun `returns genres from the genre list endpoint`() = runTest {
        enqueue(
            200,
            """{"genres":[{"id":28,"name":"Action"},{"id":35,"name":"Comedy","extra":1}]}"""
        )

        val genres = repository().getGenres()

        assertEquals(listOf(Genre(28, "Action"), Genre(35, "Comedy")), genres)
    }

    @Test
    fun `requests the correct path and query`() = runTest {
        enqueue(200, """{"genres":[]}""")

        repository().getGenres()

        val url = server.takeRequest().url
        assertEquals("/3/genre/movie/list", url.encodedPath)
        assertEquals("en-US", url.queryParameter("language"))
        assertEquals("test-key", url.queryParameter("api_key"))
    }

    @Test
    fun `loads movies for a genre from discover with the required query`() = runTest {
        enqueue(
            200,
            """{"page":1,"total_pages":1,"results":[{"id":550,"title":"Fight Club","poster_path":null}]}"""
        )

        val movies = repository().getMoviesByGenre(genreId = 28).asSnapshot()

        assertEquals(listOf(550), movies.map { it.id })
        val url = server.takeRequest().url
        assertEquals("/3/discover/movie", url.encodedPath)
        assertEquals("28", url.queryParameter("with_genres"))
        assertEquals("false", url.queryParameter("include_adult"))
        assertEquals("popularity.desc", url.queryParameter("sort_by"))
        assertEquals("1", url.queryParameter("page"))
        assertEquals("en-US", url.queryParameter("language"))
    }

    @Test
    fun `loads movie detail with videos in one request`() = runTest {
        enqueue(
            200,
            """{"id":550,"title":"Fight Club","videos":{"results":[
                    {"id":"v1","key":"abc","name":"Trailer","site":"YouTube","type":"Trailer","official":true}]}}"""
        )

        val detail = repository().getMovieDetail(550)

        assertEquals("Fight Club", detail.title)
        assertEquals(listOf("abc"), detail.videos.map { it.key })
        val url = server.takeRequest().url
        assertEquals("/3/movie/550", url.encodedPath)
        assertEquals("videos", url.queryParameter("append_to_response"))
        assertEquals("en-US", url.queryParameter("language"))
    }

    @Test
    fun `loads reviews of a movie from the reviews endpoint`() = runTest {
        enqueue(
            200,
            """{"page":1,"total_pages":1,"results":[{"id":"r1","author":"Jane","content":"Great film."}]}"""
        )

        val reviews = repository().getReviews(movieId = 550).asSnapshot()

        assertEquals(listOf("r1"), reviews.map { it.id })
        val url = server.takeRequest().url
        assertEquals("/3/movie/550/reviews", url.encodedPath)
        assertEquals("1", url.queryParameter("page"))
        assertEquals("en-US", url.queryParameter("language"))
    }

    @Test
    fun `returns NotFound when the movie does not exist`() = runTest {
        enqueue(404, """{"success":false,"status_code":34}""")
        try {
            repository().getMovieDetail(1)
            fail("Expected NotFound")
        } catch (e: AppException) {
            assertEquals(AppError.NotFound, e.error)
        }
    }

    @Test
    fun `returns Unexpected when the movie detail has no title`() = runTest {
        enqueue(200, """{"id":1}""")
        try {
            repository().getMovieDetail(1)
            fail("Expected Unexpected")
        } catch (e: AppException) {
            assertEquals(AppError.Unexpected, e.error)
        }
    }

    @Test
    fun `returns Server error when response is 500`() = runTest {
        enqueue(500)
        assertGenresError(AppError.Server, repository())
    }

    @Test
    fun `returns NotFound when response is 404`() = runTest {
        enqueue(404)
        assertGenresError(AppError.NotFound, repository())
    }

    @Test
    fun `returns RateLimited when response is 429`() = runTest {
        enqueue(429)
        assertGenresError(AppError.RateLimited, repository())
    }

    @Test
    fun `returns Unexpected when JSON is malformed`() = runTest {
        enqueue(200, """{"genres":[{"id":"not-a-number"""")
        assertGenresError(AppError.Unexpected, repository())
    }

    @Test
    fun `returns Offline when there is no connection`() = runTest {
        val unreachable = server.url("/3/").toString()
        server.close()
        online = false

        assertGenresError(AppError.Offline, repository(unreachable))
    }
}
