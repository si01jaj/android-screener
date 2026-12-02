package com.jjapps.screener.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jjapps.screener.R
import com.jjapps.screener.data.model.CandidateItemDto
import com.jjapps.screener.data.model.ProfileDto
import com.jjapps.screener.data.storage.AppLanguage
import com.jjapps.screener.data.storage.AppThemeMode
import com.jjapps.screener.ui.components.CandidateCard
import com.jjapps.screener.ui.components.CandidateDetailSheet
import com.jjapps.screener.ui.components.CredentialsDialog
import com.jjapps.screener.ui.components.SettingsDialog
import com.jjapps.screener.ui.components.StructureGrid
import com.jjapps.screener.ui.i18n.LocalAppStrings
import com.jjapps.screener.ui.theme.LocalScreenerColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenerScreen(
    uiState: ScreenerUiState,
    onSelectTab: (ProfileTab) -> Unit,
    onSelectStructure: (String) -> Unit,
    onSelectCandidate: (CandidateItemDto, String, String) -> Unit,
    onDismissCandidate: () -> Unit = {},
    onRefreshNow: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissSettings: () -> Unit = {},
    onOpenCredentials: () -> Unit,
    onSaveCredentials: (String, String) -> Unit = { _, _ -> },
    onDismissCredentials: () -> Unit = {},
    onClearCache: () -> Unit = {},
    onLogout: () -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onConsumeSnackbar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val strings = LocalAppStrings.current

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message.resolve(strings))
            onConsumeSnackbar()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                actions = {
                    if (uiState.isRefreshing) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(end = 4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                if (uiState.refreshStatusMessage != null) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = uiState.refreshStatusMessage.resolve(strings),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    } else {
                        FilledTonalIconButton(
                            onClick = onRefreshNow,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = strings.refreshNowDescription,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    FilledTonalIconButton(
                        onClick = onOpenSettings,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = strings.settingsDescription,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (val content = uiState.contentState) {
                ContentState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.loadingMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                is ContentState.Empty -> {
                    CenteredStatusView(
                        title = strings.emptyTitle,
                        message = content.message.resolve(strings),
                        actionLabel = strings.retryLabel,
                        onAction = onRetry,
                    )
                }

                is ContentState.Error -> {
                    val actionLabel = when {
                        !uiState.hasStoredCredentials -> strings.configureCredentialsLabel
                        content.kind == ErrorKind.FORBIDDEN || content.kind == ErrorKind.NOT_FOUND -> null
                        else -> strings.retryLabel
                    }
                    val action = when {
                        !uiState.hasStoredCredentials -> onOpenCredentials
                        actionLabel != null -> onRetry
                        else -> null
                    }
                    CenteredStatusView(
                        title = when (content.kind) {
                            ErrorKind.FORBIDDEN -> strings.errorForbiddenTitle
                            ErrorKind.NOT_FOUND -> strings.errorNotFoundTitle
                            ErrorKind.OFFLINE -> strings.errorOfflineTitle
                            ErrorKind.NETWORK -> strings.errorNetworkTitle
                        },
                        message = content.message.resolve(strings),
                        actionLabel = actionLabel,
                        onAction = action,
                    )
                }

                is ContentState.Loaded -> {
                    LoadedContent(
                        content = content,
                        uiState = uiState,
                        onSelectTab = onSelectTab,
                        onSelectStructure = onSelectStructure,
                        onSelectCandidate = onSelectCandidate,
                        onRetry = onRetry,
                    )
                }
            }
        }

        val selected = uiState.selectedCandidate
        if (selected != null) {
            CandidateDetailSheet(
                selected = selected,
                onDismiss = onDismissCandidate,
            )
        }

        if (uiState.showSettingsDialog) {
            SettingsDialog(
                hasCredentials = uiState.hasStoredCredentials,
                selectedLanguage = uiState.language,
                selectedThemeMode = uiState.themeMode,
                onSelectLanguage = onSelectLanguage,
                onSelectThemeMode = onSelectThemeMode,
                onChangeCredentials = {
                    onDismissSettings()
                    onOpenCredentials()
                },
                onClearCache = {
                    onClearCache()
                    onDismissSettings()
                },
                onLogout = {
                    onLogout()
                    onDismissSettings()
                },
                onDismiss = onDismissSettings,
            )
        }

        if (uiState.showCredentialsDialog) {
            CredentialsDialog(
                errorMessage = uiState.credentialsError?.resolve(strings),
                onSave = onSaveCredentials,
                onDismiss = onDismissCredentials,
            )
        }
    }
}

@Composable
private fun LoadedContent(
    content: ContentState.Loaded,
    uiState: ScreenerUiState,
    onSelectTab: (ProfileTab) -> Unit,
    onSelectStructure: (String) -> Unit,
    onSelectCandidate: (CandidateItemDto, String, String) -> Unit,
    onRetry: () -> Unit,
) {
    val payload = content.payload
    val semanticColors = LocalScreenerColors.current
    val strings = LocalAppStrings.current

    if (payload.version > 1) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp),
            color = semanticColors.amberBannerBg,
            contentColor = semanticColors.amberBannerText,
            border = BorderStroke(1.dp, semanticColors.amberBannerBorder),
        ) {
            Text(
                text = strings.apiVersionWarningFormat(payload.version),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }

    if (content.isCached) {
        val activeAsof = uiState.activeProfile(payload)?.sesion?.asof
            ?: payload.corto?.sesion?.asof
            ?: payload.largo?.sesion?.asof
        val bannerText = content.cacheMessage?.resolve(strings) ?: if (content.isOffline) {
            strings.offlineBannerFormat(activeAsof)
        } else {
            strings.cachedBannerFormat(activeAsof)
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("offline_banner"),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRetry) {
                    Text(text = strings.retryLabel)
                }
            }
        }
    }

    val tabTitles = listOf(
        ProfileTab.CORTO to (payload.corto?.titulo ?: strings.fallbackCortoTitle),
        ProfileTab.LARGO to (payload.largo?.titulo ?: strings.fallbackLargoTitle),
    )

    SegmentedProfileTabs(
        tabs = tabTitles,
        selectedTab = uiState.selectedTab,
        onSelectTab = onSelectTab,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )

    val activeProfile = uiState.activeProfile(payload)
    if (activeProfile == null) {
        CenteredStatusView(
            title = tabTitles[uiState.selectedTab.ordinal].second,
            message = payload.detalle ?: strings.fallbackNoData,
            actionLabel = strings.retryLabel,
            onAction = onRetry,
        )
    } else {
        ProfileBody(
            profile = activeProfile,
            selectedStructureKey = uiState.selectedStructureKey(activeProfile),
            onSelectStructure = onSelectStructure,
            onSelectCandidate = onSelectCandidate,
        )
    }
}

@Composable
private fun SegmentedProfileTabs(
    tabs: List<Pair<ProfileTab, String>>,
    selectedTab: ProfileTab,
    onSelectTab: (ProfileTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEach { (tab, title) ->
                val isSelected = tab == selectedTab
                Surface(
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_${tab.name.lowercase()}")
                        .semantics {
                            selected = isSelected
                            role = Role.Tab
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    contentColor = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileBody(
    profile: ProfileDto,
    selectedStructureKey: String?,
    onSelectStructure: (String) -> Unit,
    onSelectCandidate: (CandidateItemDto, String, String) -> Unit,
) {
    val semanticColors = LocalScreenerColors.current
    val strings = LocalAppStrings.current
    val selectedStructure = profile.estructuras.firstOrNull { it.clave == selectedStructureKey }
        ?: profile.estructuras.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screener_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "session_header") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = strings.sessionHeaderFormat(
                            profile.sesion.asof,
                            profile.sesion.hourEt,
                            profile.generadoTexto,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = profile.vencimiento,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (profile.frescura.mostrarAviso) {
            item(key = "freshness_banner") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("freshness_banner"),
                    shape = RoundedCornerShape(12.dp),
                    color = semanticColors.amberBannerBg,
                    contentColor = semanticColors.amberBannerText,
                    border = BorderStroke(1.dp, semanticColors.amberBannerBorder.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(semanticColors.amberBannerBorder),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = profile.frescura.texto,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        item(key = "structure_grid") {
            StructureGrid(
                estructuras = profile.estructuras,
                selectedClave = selectedStructure?.clave,
                onSelectStructure = onSelectStructure,
            )
        }

        if (selectedStructure != null) {
            item(key = "structure_aviso_${selectedStructure.clave}") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = selectedStructure.aviso,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (selectedStructure.items.isEmpty()) {
                item(key = "structure_empty_${selectedStructure.clave}") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("structure_empty"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Text(
                            text = selectedStructure.vacio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 28.dp),
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = selectedStructure.items,
                    key = { index, item -> "${selectedStructure.clave}_${index}_${item.simbolo}" },
                ) { index, item ->
                    CandidateCard(
                        item = item,
                        index = index,
                        onClick = {
                            onSelectCandidate(item, selectedStructure.titulo, profile.pie)
                        },
                    )
                }
            }
        }

        item(key = "profile_footer") {
            Text(
                text = profile.pie,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun CenteredStatusView(
    title: String,
    message: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (actionLabel != null && onAction != null) {
                    Button(
                        onClick = onAction,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(text = actionLabel)
                    }
                }
            }
        }
    }
}
