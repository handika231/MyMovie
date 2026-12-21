package com.app.mymovie.core.ui

import com.app.mymovie.R
import com.app.mymovie.core.error.AppError
import org.junit.Assert.assertEquals
import org.junit.Test

class StatePageContentTest {
    @Test
    fun `offline shows the offline animation and page with Retry`() {
        val content = AppError.Offline.toStatePageContent()

        assertEquals(R.raw.anim_offline, content.animation)
        assertEquals(R.string.error_offline_title, content.title)
        assertEquals(StatePageAction.Retry, content.action)
    }

    @Test
    fun `server error shows the Error 500 page with Retry`() {
        val content = AppError.Server.toStatePageContent()

        assertEquals(R.raw.anim_server_error, content.animation)
        assertEquals(R.string.error_server_title, content.title)
        assertEquals(StatePageAction.Retry, content.action)
    }

    @Test
    fun `not found shows the empty animation with Back`() {
        val content = AppError.NotFound.toStatePageContent()

        assertEquals(R.raw.anim_empty, content.animation)
        assertEquals(R.string.error_not_found_title, content.title)
        assertEquals(StatePageAction.Back, content.action)
        assertEquals(R.string.action_back, content.action.label)
    }

    @Test
    fun `remaining errors use the generic animation, their own text and Retry`() {
        val expectedTitles =
            mapOf(
                AppError.InsecureConnection to R.string.error_insecure_title,
                AppError.ConnectionFailed to R.string.error_connection_title,
                AppError.RateLimited to R.string.error_rate_limited_title,
                AppError.Unauthorized to R.string.error_generic_title,
                AppError.Unexpected to R.string.error_generic_title
            )
        expectedTitles.forEach { (error, title) ->
            val content = error.toStatePageContent()
            assertEquals("$error animation", R.raw.anim_generic_error, content.animation)
            assertEquals("$error title", title, content.title)
            assertEquals("$error action", StatePageAction.Retry, content.action)
        }
    }

    @Test
    fun `unauthorized shows no key details`() {
        assertEquals(
            R.string.error_generic_message,
            AppError.Unauthorized.toStatePageContent().message
        )
    }
}
