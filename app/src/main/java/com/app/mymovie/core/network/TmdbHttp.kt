package com.app.mymovie.core.network

import kotlinx.serialization.json.Json
import okhttp3.CertificatePinner
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

const val TMDB_BASE_URL = "https://$TMDB_API_HOST/3/"

val tmdbJson: Json = Json { ignoreUnknownKeys = true }

fun createTmdbOkHttpClient(
    apiKeyInterceptor: ApiKeyInterceptor,
    certificatePinner: CertificatePinner = tmdbCertificatePinner,
    logger: HttpLoggingInterceptor.Logger? = null,
    inspector: Interceptor? = null
): OkHttpClient = OkHttpClient
    .Builder()
    .certificatePinner(certificatePinner)
    .apply { if (inspector != null) addInterceptor(inspector) }
    .addInterceptor(apiKeyInterceptor)
    .addInterceptor(LanguageInterceptor())
    .apply {
        if (logger != null) {
            addInterceptor(
                HttpLoggingInterceptor(logger).apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactQueryParams(ApiKeyInterceptor.API_KEY_PARAM)
                }
            )
        }
    }.build()

fun createTmdbRetrofit(
    client: OkHttpClient,
    baseUrl: String = TMDB_BASE_URL,
    json: Json = tmdbJson
): Retrofit = Retrofit
    .Builder()
    .baseUrl(baseUrl)
    .client(client)
    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
    .build()
