package com.jjapps.screener

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jjapps.screener.data.ScreenerRepository
import com.jjapps.screener.data.network.OkHttpScreenerApiClient
import com.jjapps.screener.data.storage.DataStoreAppPreferencesStore
import com.jjapps.screener.data.storage.DataStorePayloadCacheStore
import com.jjapps.screener.data.storage.EncryptedCredentialsStore
import com.jjapps.screener.ui.ScreenerScreen
import com.jjapps.screener.ui.ScreenerViewModel
import com.jjapps.screener.ui.theme.ScreenUsaTheme
import com.jjapps.screener.ui.theme.isThemeDark

class MainActivity : ComponentActivity() {

    private val repository by lazy {
        val appCtx = applicationContext
        ScreenerRepository(
            api = OkHttpScreenerApiClient(),
            credentialsStore = EncryptedCredentialsStore(appCtx),
            cacheStore = DataStorePayloadCacheStore(appCtx),
        )
    }

    private val preferencesStore by lazy {
        DataStoreAppPreferencesStore(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val vm: ScreenerViewModel = viewModel(
                factory = ScreenerViewModel.Factory(
                    repository = repository,
                    preferencesStore = preferencesStore,
                ),
            )
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            val darkTheme = isThemeDark(uiState.themeMode)

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            ScreenUsaTheme(
                themeMode = uiState.themeMode,
                language = uiState.language,
            ) {
                ScreenerScreen(
                    uiState = uiState,
                    onSelectTab = vm::selectTab,
                    onSelectStructure = vm::selectStructure,
                    onSelectCandidate = vm::selectCandidate,
                    onDismissCandidate = vm::dismissCandidate,
                    onRefreshNow = vm::refreshNow,
                    onRetry = vm::retry,
                    onOpenSettings = vm::openSettings,
                    onDismissSettings = vm::dismissSettings,
                    onOpenCredentials = vm::openCredentials,
                    onSaveCredentials = vm::saveCredentials,
                    onDismissCredentials = vm::dismissCredentials,
                    onClearCache = vm::clearCache,
                    onLogout = vm::logout,
                    onSelectLanguage = vm::setLanguage,
                    onSelectThemeMode = vm::setThemeMode,
                    onConsumeSnackbar = vm::consumeSnackbar,
                )
            }
        }
    }
}
