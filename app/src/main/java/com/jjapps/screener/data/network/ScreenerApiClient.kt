package com.jjapps.screener.data.network

import com.jjapps.screener.data.model.AppPayloadDto
import com.jjapps.screener.data.model.RefreshResponseDto
import com.jjapps.screener.data.model.ScreenerJson
import com.jjapps.screener.data.model.StatusResponseDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

interface ScreenerApi {
    suspend fun fetchApp(credentials: BasicCredentials): ApiResult<AppPayloadDto>
    suspend fun triggerRefresh(credentials: BasicCredentials): ApiResult<RefreshResponseDto>
    suspend fun fetchStatus(credentials: BasicCredentials): ApiResult<StatusResponseDto>
}

class OkHttpScreenerApiClient(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val client: OkHttpClient = defaultOkHttpClient(),
) : ScreenerApi {

    private val normalizedBaseUrl = baseUrl.trimEnd('/')

    override suspend fun fetchApp(credentials: BasicCredentials): ApiResult<AppPayloadDto> {
        val request = Request.Builder()
            .url("$normalizedBaseUrl/api/app")
            .get()
            .header("Authorization", Credentials.basic(credentials.username, credentials.password, StandardCharsets.UTF_8))
            .header("Accept", "application/json")
            .build()

        return executeJson(request) { body ->
            ScreenerJson.decodeFromString<AppPayloadDto>(body)
        }
    }

    override suspend fun triggerRefresh(credentials: BasicCredentials): ApiResult<RefreshResponseDto> {
        val request = Request.Builder()
            .url("$normalizedBaseUrl/api/refresh")
            .post(ByteArray(0).toRequestBody(null))
            .header("Authorization", Credentials.basic(credentials.username, credentials.password, StandardCharsets.UTF_8))
            .header("Accept", "application/json")
            .build()

        return executeJson(request) { body ->
            ScreenerJson.decodeFromString<RefreshResponseDto>(body)
        }
    }

    override suspend fun fetchStatus(credentials: BasicCredentials): ApiResult<StatusResponseDto> {
        val request = Request.Builder()
            .url("$normalizedBaseUrl/api/status")
            .get()
            .header("Authorization", Credentials.basic(credentials.username, credentials.password, StandardCharsets.UTF_8))
            .header("Accept", "application/json")
            .build()

        return executeJson(request) { body ->
            ScreenerJson.decodeFromString<StatusResponseDto>(body)
        }
    }

    private suspend fun <T> executeJson(
        request: Request,
        decode: (String) -> T,
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    401 -> return@withContext ApiResult.Unauthorized
                    403 -> return@withContext ApiResult.Forbidden
                    404 -> return@withContext ApiResult.NotFound
                }

                if (!response.isSuccessful) {
                    return@withContext ApiResult.NetworkError(
                        code = NetworkErrorCode.HTTP_ERROR,
                        httpCode = response.code,
                        isOffline = false,
                    )
                }

                val contentType = response.header("Content-Type").orEmpty()
                if (!contentType.contains("application/json", ignoreCase = true)) {
                    return@withContext ApiResult.NetworkError(
                        code = NetworkErrorCode.NON_JSON,
                        isOffline = false,
                    )
                }

                val bodyString = response.body?.string().orEmpty()
                if (bodyString.isBlank()) {
                    return@withContext ApiResult.NetworkError(
                        code = NetworkErrorCode.EMPTY_BODY,
                        isOffline = false,
                    )
                }

                try {
                    val parsed = decode(bodyString)
                    ApiResult.Success(data = parsed, rawJson = bodyString)
                } catch (e: SerializationException) {
                    ApiResult.NetworkError(
                        code = NetworkErrorCode.INVALID_JSON,
                        isOffline = false,
                    )
                } catch (e: IllegalArgumentException) {
                    ApiResult.NetworkError(
                        code = NetworkErrorCode.INVALID_JSON,
                        isOffline = false,
                    )
                }
            }
        } catch (e: UnknownHostException) {
            ApiResult.NetworkError(
                code = NetworkErrorCode.OFFLINE,
                isOffline = true,
            )
        } catch (e: SocketTimeoutException) {
            ApiResult.NetworkError(
                code = NetworkErrorCode.TIMEOUT,
                isOffline = false,
            )
        } catch (e: IOException) {
            ApiResult.NetworkError(
                code = NetworkErrorCode.IO_ERROR,
                isOffline = true,
            )
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://screener.jj-apps.com"

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .cache(null)
            .addDebugLogging()
            .build()
    }
}
