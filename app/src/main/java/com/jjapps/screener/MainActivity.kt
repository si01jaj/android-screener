package com.jjapps.screener

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jjapps.screener.data.ScreenerRepository
import com.jjapps.screener.data.network.OkHttpScreenerApiClient
import com.jjapps.screener.data.storage.DataStorePayloadCacheStore
import com.jjapps.screener.data.storage.EncryptedCredentialsStore
import com.jjapps.screener.ui.ScreenerScreen
import com.jjapps.screener.ui.ScreenerViewModel
import com.jjapps.screener.ui.theme.ScreenUsaTheme

class MainActivity : ComponentActivity() {

    private val repository by lazy {
        val appCtx = applicationContext
        ScreenerRepository(
            api = OkHttpScreenerApiClient(),
            credentialsStore = EncryptedCredentialsStore(appCtx),
            cacheStore = DataStorePayloadCacheStore(appCtx),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScreenUsaTheme {
                val vm: ScreenerViewModel = viewModel(
                    factory = ScreenerViewModel.Factory(repository),
                )
                val uiState by vm.uiState.collectAsStateWithLifecycle()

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
                    onConsumeSnackbar = vm::consumeSnackbar,
                )
            }
        }
    }
}
