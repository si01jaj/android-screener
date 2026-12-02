package com.jjapps.screener.ui

import com.jjapps.screener.data.model.AppPayloadDto
import com.jjapps.screener.data.model.CandidateItemDto
import com.jjapps.screener.data.model.ProfileDto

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
        val cacheMessage: String? = null,
    ) : ContentState

    data class Empty(
        val message: String,
    ) : ContentState

    data class Error(
        val message: String,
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
    val credentialsError: String? = null,
    val showSettingsDialog: Boolean = false,
    val isRefreshing: Boolean = false,
    val refreshStatusMessage: String? = null,
    val snackbarMessage: String? = null,
    val hasStoredCredentials: Boolean = false,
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
