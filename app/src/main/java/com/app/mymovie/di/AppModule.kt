package com.app.mymovie.di

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.core.qualifier.named
import org.koin.dsl.module

val IoDispatcher = named("IoDispatcher")

val appModule =
    module {
        single<CoroutineDispatcher>(IoDispatcher) { Dispatchers.IO }
    }
