package com.jjapps.screener.data.network

import okhttp3.OkHttpClient

internal fun OkHttpClient.Builder.addDebugLogging(): OkHttpClient.Builder = this
