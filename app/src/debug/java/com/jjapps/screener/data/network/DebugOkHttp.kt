package com.jjapps.screener.data.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor

internal fun OkHttpClient.Builder.addDebugLogging(): OkHttpClient.Builder {
    val logger = HttpLoggingInterceptor().apply {
        redactHeader("Authorization")
        redactHeader("Cookie")
        level = HttpLoggingInterceptor.Level.BASIC
    }
    return addInterceptor(logger)
}
