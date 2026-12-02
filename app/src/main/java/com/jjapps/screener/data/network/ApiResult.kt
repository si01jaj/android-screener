package com.jjapps.screener.data.network

data class BasicCredentials(
    val username: String,
    val password: String,
) {
    override fun toString(): String = "BasicCredentials(username=$username, password=***)"
}

enum class NetworkErrorCode {
    HTTP_ERROR,
    NON_JSON,
    EMPTY_BODY,
    INVALID_JSON,
    OFFLINE,
    TIMEOUT,
    IO_ERROR,
}

sealed interface ApiResult<out T> {
    data class Success<T>(
        val data: T,
        val rawJson: String,
    ) : ApiResult<T>

    data object Unauthorized : ApiResult<Nothing>

    data object Forbidden : ApiResult<Nothing>

    data object NotFound : ApiResult<Nothing>

    data class NetworkError(
        val code: NetworkErrorCode,
        val httpCode: Int? = null,
        val isOffline: Boolean = false,
    ) : ApiResult<Nothing>
}
