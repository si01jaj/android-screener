package com.jjapps.screener.ui

import com.jjapps.screener.data.model.AppPayloadDto
import com.jjapps.screener.data.model.CandidateItemDto
import com.jjapps.screener.data.model.ProfileDto
import com.jjapps.screener.data.storage.AppLanguage
import com.jjapps.screener.data.storage.AppThemeMode

enum class ProfileTab {
    CORTO,
    LARGO,
}

enum class ErrorKind {
    FORBIDDEN,
    NOT_FOUND,
    NETWORK,
    OFFLINE,
}

sealed interface ContentState {
    data object Loading : ContentState

    data class Loaded(
        val payload: AppPayloadDto,
        val isCached: Boolean = false,
        val isOffline: Boolean = false,
        val cacheMessage: UiMessage? = null,
    ) : ContentState

    data class Empty(
        val message: UiMessage,
    ) : ContentState

    data class Error(
        val message: UiMessage,
        val kind: ErrorKind,
    ) : ContentState
}

data class SelectedCandidate(
    val item: CandidateItemDto,
    val structureTitle: String,
    val pie: String,
)

data class ScreenerUiState(
    val contentState: ContentState = ContentState.Loading,
    val selectedTab: ProfileTab = ProfileTab.CORTO,
    val selectedStructureKeyByTab: Map<ProfileTab, String> = emptyMap(),
    val selectedCandidate: SelectedCandidate? = null,
    val showCredentialsDialog: Boolean = false,
    val credentialsError: UiMessage? = null,
    val showSettingsDialog: Boolean = false,
    val isRefreshing: Boolean = false,
    val refreshStatusMessage: UiMessage? = null,
    val snackbarMessage: UiMessage? = null,
    val hasStoredCredentials: Boolean = false,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
) {
    fun activeProfile(payload: AppPayloadDto): ProfileDto? = when (selectedTab) {
        ProfileTab.CORTO -> payload.corto
        ProfileTab.LARGO -> payload.largo
    }

    fun selectedStructureKey(profile: ProfileDto): String? {
        val chosen = selectedStructureKeyByTab[selectedTab]
        if (chosen != null && profile.estructuras.any { it.clave == chosen }) {
            return chosen
        }
        return profile.estructuras.firstOrNull()?.clave
    }
}
