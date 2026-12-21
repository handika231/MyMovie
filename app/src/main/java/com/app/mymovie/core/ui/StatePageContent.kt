package com.app.mymovie.core.ui

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import com.app.mymovie.R
import com.app.mymovie.core.error.AppError

data class StatePageContent(
    @param:RawRes val animation: Int,
    @param:StringRes val title: Int,
    @param:StringRes val message: Int,
    val action: StatePageAction
)

enum class StatePageAction(@param:StringRes val label: Int) {
    Retry(R.string.action_retry),
    Back(R.string.action_back)
}

fun AppError.toStatePageContent(): StatePageContent = when (this) {
    AppError.Offline ->
        retry(R.raw.anim_offline, R.string.error_offline_title, R.string.error_offline_message)

    AppError.Server ->
        retry(
            R.raw.anim_server_error,
            R.string.error_server_title,
            R.string.error_server_message
        )

    AppError.InsecureConnection ->
        retry(
            R.raw.anim_generic_error,
            R.string.error_insecure_title,
            R.string.error_insecure_message
        )

    AppError.ConnectionFailed ->
        retry(
            R.raw.anim_generic_error,
            R.string.error_connection_title,
            R.string.error_connection_message
        )

    AppError.RateLimited ->
        retry(
            R.raw.anim_generic_error,
            R.string.error_rate_limited_title,
            R.string.error_rate_limited_message
        )

    AppError.Unauthorized, AppError.Unexpected ->
        retry(
            R.raw.anim_generic_error,
            R.string.error_generic_title,
            R.string.error_generic_message
        )

    AppError.NotFound ->
        StatePageContent(
            animation = R.raw.anim_empty,
            title = R.string.error_not_found_title,
            message = R.string.error_not_found_message,
            action = StatePageAction.Back
        )
}

private fun retry(@RawRes animation: Int, @StringRes title: Int, @StringRes message: Int) =
    StatePageContent(animation, title, message, StatePageAction.Retry)
