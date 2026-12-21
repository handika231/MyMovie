package com.app.mymovie.data.paging

import androidx.paging.PagingConfig
import androidx.paging.PagingSource.LoadResult
import androidx.paging.testing.TestPager
import com.app.mymovie.core.error.AppError
import com.app.mymovie.core.error.AppException
import com.app.mymovie.core.error.ErrorMapper
import com.app.mymovie.core.network.ConnectivityChecker
import com.app.mymovie.domain.model.Review
import com.app.mymovie.testing.FakeTmdbApi
import com.app.mymovie.testing.reviewPage
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ReviewPagingSourceTest {
    private val api = FakeTmdbApi()
    private val source =
        ReviewPagingSource(api, ErrorMapper(ConnectivityChecker { true }), movieId = 550)
    private val pager = TestPager(PagingConfig(pageSize = TmdbPagingSource.PAGE_SIZE), source)

    private fun LoadResult<Int, Review>?.ids() = (this as LoadResult.Page<Int, Review>).data.map {
        it.id
    }

    @Test
    fun `first page starts at page 1 and points to page 2`() = runTest {
        api.reviewPages[1] = reviewPage(1, totalPages = 3, "a", "b")

        val result = pager.refresh() as LoadResult.Page

        assertEquals(listOf("a", "b"), result.ids())
        assertEquals(2, result.nextKey)
    }

    @Test
    fun `middle page points to the next page and last page ends`() = runTest {
        api.reviewPages[1] = reviewPage(1, totalPages = 3, "a")
        api.reviewPages[2] = reviewPage(2, totalPages = 3, "b")
        api.reviewPages[3] = reviewPage(3, totalPages = 3, "c")
        pager.refresh()

        assertEquals(3, (pager.append() as LoadResult.Page).nextKey)
        assertNull((pager.append() as LoadResult.Page).nextKey)
    }

    @Test
    fun `movie without reviews returns an empty last page`() = runTest {
        api.reviewPages[1] = reviewPage(1, totalPages = 0)

        val result = pager.refresh() as LoadResult.Page

        assertTrue(result.data.isEmpty())
        assertNull(result.nextKey)
    }

    @Test
    fun `stops at page 500 even when TMDB reports more pages`() = runTest {
        api.reviewPages[500] = reviewPage(500, totalPages = 900, "z")

        assertNull((pager.refresh(initialKey = 500) as LoadResult.Page).nextKey)
    }

    @Test
    fun `drops reviews already loaded by this source`() = runTest {
        api.reviewPages[1] = reviewPage(1, totalPages = 2, "a", "b")
        api.reviewPages[2] = reviewPage(2, totalPages = 2, "b", "c")

        assertEquals(listOf("a", "b"), pager.refresh().ids())
        assertEquals(listOf("c"), pager.append().ids())
    }

    @Test
    fun `failure on the first page returns the mapped AppError`() = runTest {
        api.reviewFailures[1] = HttpException(Response.error<Any>(429, "".toResponseBody(null)))

        val result = pager.refresh() as LoadResult.Error

        assertEquals(AppError.RateLimited, (result.throwable as AppException).error)
    }

    @Test
    fun `retry after a failed page loads it`() = runTest {
        api.reviewPages[1] = reviewPage(1, totalPages = 2, "a")
        api.reviewPages[2] = reviewPage(2, totalPages = 2, "b")
        api.reviewFailures[2] = IOException("timeout")
        pager.refresh()

        val failed = pager.append() as LoadResult.Error
        val retried = pager.append()

        assertEquals(AppError.ConnectionFailed, (failed.throwable as AppException).error)
        assertEquals(listOf("b"), retried.ids())
    }
}
