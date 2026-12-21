package com.app.mymovie.data.paging

import androidx.paging.PagingConfig
import androidx.paging.PagingSource.LoadResult
import androidx.paging.testing.TestPager
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.error.AppException
import com.app.mymovie.core.error.ErrorMapper
import com.app.mymovie.core.network.ConnectivityChecker
import com.app.mymovie.domain.model.Movie
import com.app.mymovie.testing.FakeTmdbApi
import com.app.mymovie.testing.moviePage
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class MoviePagingSourceTest {
    private val api = FakeTmdbApi()
    private val source =
        MoviePagingSource(api, ErrorMapper(ConnectivityChecker { false }), genreId = 28)
    private val pager = TestPager(PagingConfig(pageSize = TmdbPagingSource.PAGE_SIZE), source)

    private fun LoadResult<Int, Movie>?.ids() = (this as LoadResult.Page<Int, Movie>).data.map {
        it.id
    }

    @Test
    fun `first page starts at page 1 and points to page 2`() = runTest {
        api.moviePages[1] = moviePage(1, totalPages = 3, 1, 2)

        val result = pager.refresh() as LoadResult.Page

        assertEquals(listOf(1, 2), result.ids())
        assertNull(result.prevKey)
        assertEquals(2, result.nextKey)
    }

    @Test
    fun `middle page points to the next page`() = runTest {
        api.moviePages[1] = moviePage(1, totalPages = 3, 1)
        api.moviePages[2] = moviePage(2, totalPages = 3, 2)
        pager.refresh()

        val result = pager.append() as LoadResult.Page

        assertEquals(listOf(2), result.ids())
        assertEquals(3, result.nextKey)
    }

    @Test
    fun `last page has no next key`() = runTest {
        api.moviePages[1] = moviePage(1, totalPages = 2, 1)
        api.moviePages[2] = moviePage(2, totalPages = 2, 2)
        pager.refresh()

        val result = pager.append() as LoadResult.Page

        assertNull(result.nextKey)
    }

    @Test
    fun `empty results end pagination even when total pages says more`() = runTest {
        api.moviePages[1] = moviePage(1, totalPages = 10)

        val result = pager.refresh() as LoadResult.Page

        assertTrue(result.data.isEmpty())
        assertNull(result.nextKey)
    }

    @Test
    fun `stops at page 500 even when TMDB reports more pages`() = runTest {
        api.moviePages[499] = moviePage(499, totalPages = 1000, 1)
        api.moviePages[500] = moviePage(500, totalPages = 1000, 2)

        assertEquals(500, (pager.refresh(initialKey = 499) as LoadResult.Page).nextKey)
        assertNull((pager.append() as LoadResult.Page).nextKey)
    }

    @Test
    fun `drops movies already loaded by an earlier page or the same page`() = runTest {
        api.moviePages[1] = moviePage(1, totalPages = 2, 1, 2, 2)
        api.moviePages[2] = moviePage(2, totalPages = 2, 2, 3, 1)

        assertEquals(listOf(1, 2), pager.refresh().ids())
        assertEquals(listOf(3), pager.append().ids())
    }

    @Test
    fun `failure returns an error carrying the mapped AppError`() = runTest {
        api.movieFailures[1] = HttpException(Response.error<Any>(500, "".toResponseBody(null)))

        val result = pager.refresh() as LoadResult.Error

        assertEquals(AppError.Server, (result.throwable as AppException).error)
    }

    @Test
    fun `retry after a failed page loads it and keeps its movies`() = runTest {
        api.moviePages[1] = moviePage(1, totalPages = 2, 1)
        api.moviePages[2] = moviePage(2, totalPages = 2, 2, 3)
        api.movieFailures[2] = IOException("no network")
        pager.refresh()

        val failed = pager.append() as LoadResult.Error
        val retried = pager.append()

        assertEquals(AppError.Offline, (failed.throwable as AppException).error)
        assertEquals(listOf(2, 3), retried.ids())
    }

    @Test
    fun `refresh restarts at page 1`() = runTest {
        api.moviePages[1] = moviePage(1, totalPages = 3, 1)
        api.moviePages[2] = moviePage(2, totalPages = 3, 2)
        pager.refresh()
        pager.append()

        assertNull(source.getRefreshKey(pager.getPagingState(0)))
    }
}
