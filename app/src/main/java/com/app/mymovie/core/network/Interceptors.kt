package com.app.mymovie.core.network

import com.app.mymovie.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response

class ApiKeyInterceptor(private val apiKey: String = BuildConfig.TMDB_API_KEY) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(chain.request().withQueryParameter(API_KEY_PARAM, apiKey))

    companion object {
        const val API_KEY_PARAM = "api_key"
    }
}

class LanguageInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(chain.request().withQueryParameter(LANGUAGE_PARAM, LANGUAGE))

    private companion object {
        const val LANGUAGE_PARAM = "language"
        const val LANGUAGE = "en-US"
    }
}

private fun okhttp3.Request.withQueryParameter(name: String, value: String): okhttp3.Request {
    val url =
        url
            .newBuilder()
            .setQueryParameter(name, value)
            .build()
    return newBuilder().url(url).build()
}
