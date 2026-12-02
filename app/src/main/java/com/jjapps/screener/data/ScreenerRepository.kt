package com.jjapps.screener.data

import com.jjapps.screener.data.model.AppPayloadDto
import com.jjapps.screener.data.model.RefreshResponseDto
import com.jjapps.screener.data.model.StatusResponseDto
import com.jjapps.screener.data.network.ApiResult
import com.jjapps.screener.data.network.BasicCredentials
import com.jjapps.screener.data.network.NetworkErrorCode
import com.jjapps.screener.data.network.ScreenerApi
import com.jjapps.screener.data.storage.CachedPayload
import com.jjapps.screener.data.storage.CredentialsStore
import com.jjapps.screener.data.storage.PayloadCacheStore
import java.time.Instant

sealed interface LoadOutcome {
    data class Live(val payload: AppPayloadDto) : LoadOutcome
    data class CachedFallback(
        val cached: CachedPayload,
        val error: ApiResult.NetworkError,
    ) : LoadOutcome

    data object MissingCredentials : LoadOutcome
    data object Unauthorized : LoadOutcome
    data object Forbidden : LoadOutcome
    data object NotFound : LoadOutcome
    data class Error(
        val code: NetworkErrorCode,
        val httpCode: Int? = null,
        val isOffline: Boolean = false,
    ) : LoadOutcome
}

class ScreenerRepository(
    private val api: ScreenerApi,
    private val credentialsStore: CredentialsStore,
    private val cacheStore: PayloadCacheStore,
    private val nowIsoProvider: () -> String = { Instant.now().toString() },
) {
    fun hasCredentials(): Boolean = credentialsStore.hasCredentials()

    fun saveCredentials(username: String, password: String) {
        credentialsStore.save(BasicCredentials(username = username, password = password))
    }

    suspend fun clearCache() {
        cacheStore.clear()
    }

    suspend fun logout() {
        credentialsStore.clear()
        cacheStore.clear()
    }

    suspend fun loadApp(): LoadOutcome {
        val credentials = credentialsStore.load() ?: return LoadOutcome.MissingCredentials

        return when (val result = api.fetchApp(credentials)) {
            is ApiResult.Success -> {
                if (result.data.largo != null || result.data.corto != null) {
                    cacheStore.write(result.rawJson, nowIsoProvider())
                }
                LoadOutcome.Live(result.data)
            }

            ApiResult.Unauthorized -> LoadOutcome.Unauthorized
            ApiResult.Forbidden -> LoadOutcome.Forbidden
            ApiResult.NotFound -> LoadOutcome.NotFound
            is ApiResult.NetworkError -> {
                val cached = cacheStore.read()
                if (cached != null && (cached.payload.largo != null || cached.payload.corto != null)) {
                    LoadOutcome.CachedFallback(
                        cached = cached,
                        error = result,
                    )
                } else {
                    LoadOutcome.Error(
                        code = result.code,
                        httpCode = result.httpCode,
                        isOffline = result.isOffline,
                    )
                }
            }
        }
    }

    suspend fun triggerRefresh(): ApiResult<RefreshResponseDto> {
        val credentials = credentialsStore.load() ?: return ApiResult.Unauthorized
        return api.triggerRefresh(credentials)
    }

    suspend fun fetchStatus(): ApiResult<StatusResponseDto> {
        val credentials = credentialsStore.load() ?: return ApiResult.Unauthorized
        return api.fetchStatus(credentials)
    }
}
