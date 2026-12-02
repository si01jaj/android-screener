package com.jjapps.screener.ui

import com.jjapps.screener.data.network.ApiResult
import com.jjapps.screener.data.network.NetworkErrorCode
import com.jjapps.screener.ui.i18n.AppStrings

sealed interface UiMessage {
    data class Raw(val text: String) : UiMessage
    data object MissingCredentials : UiMessage
    data object LoggedOut : UiMessage
    data object InvalidCredentials401 : UiMessage
    data object InvalidOrExpiredCredentials : UiMessage
    data object Forbidden403 : UiMessage
    data object ForbiddenRefresh403 : UiMessage
    data object NotFound404 : UiMessage
    data object NotFoundRefresh404 : UiMessage
    data object EmptySweepsFallback : UiMessage
    data object CacheCleared : UiMessage
    data object MarketClosedFallback : UiMessage
    data object RefreshPollingTimeout : UiMessage
    data object Refreshing : UiMessage
    data object SweepInProgress : UiMessage
    data class HttpServerError(val statusCode: Int) : UiMessage
    data object NonJsonResponse : UiMessage
    data object EmptyServerResponse : UiMessage
    data object InvalidJsonResponse : UiMessage
    data object NoConnection : UiMessage
    data object ConnectionTimeout : UiMessage
    data object NetworkFailure : UiMessage
}

fun ApiResult.NetworkError.toUiMessage(): UiMessage = when (code) {
    NetworkErrorCode.HTTP_ERROR -> UiMessage.HttpServerError(httpCode ?: 500)
    NetworkErrorCode.NON_JSON -> UiMessage.NonJsonResponse
    NetworkErrorCode.EMPTY_BODY -> UiMessage.EmptyServerResponse
    NetworkErrorCode.INVALID_JSON -> UiMessage.InvalidJsonResponse
    NetworkErrorCode.OFFLINE -> UiMessage.NoConnection
    NetworkErrorCode.TIMEOUT -> UiMessage.ConnectionTimeout
    NetworkErrorCode.IO_ERROR -> UiMessage.NetworkFailure
}

fun UiMessage.resolve(strings: AppStrings): String = when (this) {
    is UiMessage.Raw -> text
    UiMessage.MissingCredentials -> strings.missingCredentialsMessage
    UiMessage.LoggedOut -> strings.loggedOutMessage
    UiMessage.InvalidCredentials401 -> strings.invalidCredentials401Message
    UiMessage.InvalidOrExpiredCredentials -> strings.invalidOrExpiredCredentialsMessage
    UiMessage.Forbidden403 -> strings.forbidden403Message
    UiMessage.ForbiddenRefresh403 -> strings.forbiddenRefresh403Message
    UiMessage.NotFound404 -> strings.notFound404Message
    UiMessage.NotFoundRefresh404 -> strings.notFoundRefresh404Message
    UiMessage.EmptySweepsFallback -> strings.emptySweepsFallback
    UiMessage.CacheCleared -> strings.cacheClearedMessage
    UiMessage.MarketClosedFallback -> strings.marketClosedFallback
    UiMessage.RefreshPollingTimeout -> strings.refreshPollingTimeoutMessage
    UiMessage.Refreshing -> strings.refreshingStatus
    UiMessage.SweepInProgress -> strings.sweepInProgressStatus
    is UiMessage.HttpServerError -> strings.httpServerErrorFormat(statusCode)
    UiMessage.NonJsonResponse -> strings.nonJsonResponseMessage
    UiMessage.EmptyServerResponse -> strings.emptyServerResponseMessage
    UiMessage.InvalidJsonResponse -> strings.invalidJsonResponseMessage
    UiMessage.NoConnection -> strings.noConnectionMessage
    UiMessage.ConnectionTimeout -> strings.connectionTimeoutMessage
    UiMessage.NetworkFailure -> strings.networkFailureMessage
}
