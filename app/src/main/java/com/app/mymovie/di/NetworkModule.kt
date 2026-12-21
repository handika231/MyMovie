package com.app.mymovie.di

import com.app.mymovie.BuildConfig
import com.app.mymovie.core.error.ErrorMapper
import com.app.mymovie.core.network.AndroidConnectivityChecker
import com.app.mymovie.core.network.ApiKeyInterceptor
import com.app.mymovie.core.network.ConnectivityChecker
import com.app.mymovie.core.network.createTmdbOkHttpClient
import com.app.mymovie.core.network.createTmdbRetrofit
import com.chuckerteam.chucker.api.ChuckerInterceptor
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val networkModule =
    module {
        single<ConnectivityChecker> { AndroidConnectivityChecker(androidContext()) }
        single { ErrorMapper(get()) }
        single {
            createTmdbOkHttpClient(
                apiKeyInterceptor = ApiKeyInterceptor(),
                logger = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Logger.DEFAULT else null,
                inspector = ChuckerInterceptor.Builder(androidContext()).build()
            )
        }
        single { createTmdbRetrofit(get()) }
    }
