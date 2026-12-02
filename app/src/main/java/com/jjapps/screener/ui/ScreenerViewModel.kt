package com.jjapps.screener.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jjapps.screener.data.LoadOutcome
import com.jjapps.screener.data.ScreenerRepository
import com.jjapps.screener.data.model.AppPayloadDto
import com.jjapps.screener.data.model.CandidateItemDto
import com.jjapps.screener.data.network.ApiResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ScreenerViewModel(
    private val repository: ScreenerRepository,
    private val pollIntervalMs: Long = DEFAULT_POLL_INTERVAL_MS,
    private val maxPollDurationMs: Long = DEFAULT_MAX_POLL_DURATION_MS,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ScreenerUiState(
            hasStoredCredentials = repository.hasCredentials(),
        ),
    )
    val uiState: StateFlow<ScreenerUiState> = _uiState.asStateFlow()

    init {
        loadApp()
    }

    fun loadApp() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    contentState = if (it.contentState is ContentState.Loaded) {
                        it.contentState
                    } else {
                        ContentState.Loading
                    },
                    hasStoredCredentials = repository.hasCredentials(),
                )
            }
            applyOutcome(repository.loadApp())
        }
    }

    fun retry() {
        loadApp()
    }

    fun selectTab(tab: ProfileTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectStructure(clave: String) {
        _uiState.update { state ->
            state.copy(
                selectedStructureKeyByTab = state.selectedStructureKeyByTab + (state.selectedTab to clave),
            )
        }
    }

    fun selectCandidate(item: CandidateItemDto, structureTitle: String, pie: String) {
        _uiState.update {
            it.copy(
                selectedCandidate = SelectedCandidate(
                    item = item,
                    structureTitle = structureTitle,
                    pie = pie,
                ),
            )
        }
    }

    fun dismissCandidate() {
        _uiState.update { it.copy(selectedCandidate = null) }
    }

    fun openSettings() {
        _uiState.update { it.copy(showSettingsDialog = true) }
    }

    fun dismissSettings() {
        _uiState.update { it.copy(showSettingsDialog = false) }
    }

    fun openCredentials() {
        _uiState.update {
            it.copy(
                showCredentialsDialog = true,
                credentialsError = null,
            )
        }
    }

    fun dismissCredentials() {
        _uiState.update {
            it.copy(
                showCredentialsDialog = false,
                credentialsError = null,
            )
        }
    }

    fun saveCredentials(username: String, password: String) {
        repository.saveCredentials(username, password)
        _uiState.update {
            it.copy(
                showCredentialsDialog = false,
                credentialsError = null,
                hasStoredCredentials = true,
            )
        }
        loadApp()
    }

    fun clearCache() {
        viewModelScope.launch {
            repository.clearCache()
            _uiState.update { it.copy(snackbarMessage = "Caché local borrada") }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiState.update {
                it.copy(
                    contentState = ContentState.Error(
                        message = "Sesión cerrada. Introduce tus credenciales para continuar.",
                        kind = ErrorKind.NETWORK,
                    ),
                    selectedCandidate = null,
                    showCredentialsDialog = true,
                    credentialsError = null,
                    hasStoredCredentials = false,
                )
            }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun refreshNow() {
        if (_uiState.value.isRefreshing) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRefreshing = true,
                    refreshStatusMessage = "Actualizando...",
                )
            }
            try {
                when (val refreshResult = repository.triggerRefresh()) {
                    ApiResult.Unauthorized -> {
                        _uiState.update {
                            it.copy(
                                showCredentialsDialog = true,
                                credentialsError = "Credenciales inválidas o caducadas.",
                            )
                        }
                    }

                    ApiResult.Forbidden -> {
                        _uiState.update {
                            it.copy(snackbarMessage = "Credenciales válidas sin permiso para actualizar (403).")
                        }
                    }

                    ApiResult.NotFound -> {
                        _uiState.update {
                            it.copy(snackbarMessage = "Ruta de actualización no disponible (404). Actualiza el servidor.")
                        }
                    }

                    is ApiResult.NetworkError -> {
                        _uiState.update { it.copy(snackbarMessage = refreshResult.message) }
                    }

                    is ApiResult.Success -> {
                        val info = refreshResult.data
                        val statusMsg = info.detalle ?: info.mensaje
                        when (info.estado.lowercase()) {
                            "lanzado", "en_marcha" -> {
                                _uiState.update { it.copy(refreshStatusMessage = "Barrido en marcha...") }
                                pollUntilFinishedOrTimeout()
                                applyOutcome(repository.loadApp())
                            }

                            "reciente" -> {
                                applyOutcome(repository.loadApp())
                                if (!statusMsg.isNullOrBlank()) {
                                    _uiState.update { it.copy(snackbarMessage = statusMsg) }
                                }
                            }

                            "cerrado" -> {
                                _uiState.update {
                                    it.copy(
                                        snackbarMessage = statusMsg ?: "Mercado cerrado fuera de sesión USA.",
                                    )
                                }
                            }

                            else -> {
                                applyOutcome(repository.loadApp())
                                if (!statusMsg.isNullOrBlank()) {
                                    _uiState.update { it.copy(snackbarMessage = statusMsg) }
                                }
                            }
                        }
                    }
                }
            } finally {
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        refreshStatusMessage = null,
                    )
                }
            }
        }
    }

    private suspend fun pollUntilFinishedOrTimeout() {
        var elapsedMs = 0L
        while (elapsedMs < maxPollDurationMs) {
            delay(pollIntervalMs)
            elapsedMs += pollIntervalMs

            when (val statusResult = repository.fetchStatus()) {
                is ApiResult.Success -> {
                    val status = statusResult.data
                    val state = status.estado.lowercase()
                    if (state !in ACTIVE_POLL_STATES) {
                        if (!status.error.isNullOrBlank()) {
                            _uiState.update { it.copy(snackbarMessage = status.error) }
                        }
                        return
                    }
                }

                ApiResult.Unauthorized -> {
                    _uiState.update {
                        it.copy(
                            showCredentialsDialog = true,
                            credentialsError = "Credenciales inválidas o caducadas.",
                        )
                    }
                    return
                }

                ApiResult.Forbidden, ApiResult.NotFound -> return
                is ApiResult.NetworkError -> {
                    // Keep polling until maxPollDurationMs in case of transient hiccup
                }
            }
        }
        _uiState.update {
            it.copy(snackbarMessage = "El barrido sigue en curso tras 3 minutos. Pulsa de nuevo más tarde.")
        }
    }

    private fun applyOutcome(outcome: LoadOutcome) {
        when (outcome) {
            is LoadOutcome.Live -> {
                _uiState.update { state ->
                    state.copy(
                        contentState = toLoadedOrEmpty(outcome.payload, isCached = false, isOffline = false, cacheMessage = null),
                        hasStoredCredentials = repository.hasCredentials(),
                    )
                }
            }

            is LoadOutcome.CachedFallback -> {
                _uiState.update { state ->
                    state.copy(
                        contentState = toLoadedOrEmpty(
                            payload = outcome.cached.payload,
                            isCached = true,
                            isOffline = outcome.isOffline,
                            cacheMessage = null,
                        ),
                        hasStoredCredentials = repository.hasCredentials(),
                    )
                }
            }

            LoadOutcome.MissingCredentials -> {
                _uiState.update { state ->
                    state.copy(
                        contentState = ContentState.Error(
                            message = "Configura tus credenciales para cargar el screener.",
                            kind = ErrorKind.NETWORK,
                        ),
                        showCredentialsDialog = true,
                        credentialsError = null,
                        hasStoredCredentials = false,
                    )
                }
            }

            LoadOutcome.Unauthorized -> {
                _uiState.update { state ->
                    state.copy(
                        contentState = if (state.contentState is ContentState.Loaded) {
                            state.contentState
                        } else {
                            ContentState.Error(
                                message = "Credenciales incorrectas (401).",
                                kind = ErrorKind.NETWORK,
                            )
                        },
                        showCredentialsDialog = true,
                        credentialsError = "Usuario o contraseña incorrectos (401).",
                    )
                }
            }

            LoadOutcome.Forbidden -> {
                _uiState.update { state ->
                    state.copy(
                        contentState = ContentState.Error(
                            message = "Credenciales válidas sin permiso para este recurso (403).",
                            kind = ErrorKind.FORBIDDEN,
                        ),
                    )
                }
            }

            LoadOutcome.NotFound -> {
                _uiState.update { state ->
                    state.copy(
                        contentState = ContentState.Error(
                            message = "Ruta /api/app no encontrada (404). Actualiza el servidor.",
                            kind = ErrorKind.NOT_FOUND,
                        ),
                    )
                }
            }

            is LoadOutcome.Error -> {
                _uiState.update { state ->
                    state.copy(
                        contentState = ContentState.Error(
                            message = outcome.message,
                            kind = if (outcome.isOffline) ErrorKind.OFFLINE else ErrorKind.NETWORK,
                        ),
                    )
                }
            }
        }
    }

    private fun toLoadedOrEmpty(
        payload: AppPayloadDto,
        isCached: Boolean,
        isOffline: Boolean,
        cacheMessage: String?,
    ): ContentState {
        return if (payload.largo == null && payload.corto == null) {
            ContentState.Empty(payload.detalle ?: "Aún no hay barridos guardados")
        } else {
            ContentState.Loaded(
                payload = payload,
                isCached = isCached,
                isOffline = isOffline,
                cacheMessage = cacheMessage,
            )
        }
    }

    class Factory(
        private val repository: ScreenerRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScreenerViewModel(repository = repository) as T
        }
    }

    companion object {
        const val DEFAULT_POLL_INTERVAL_MS = 3_000L
        const val DEFAULT_MAX_POLL_DURATION_MS = 180_000L
        private val ACTIVE_POLL_STATES = setOf("en_marcha", "running", "lanzado")
    }
}
