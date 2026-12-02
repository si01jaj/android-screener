package com.jjapps.screener

import com.jjapps.screener.data.ScreenerRepository
import com.jjapps.screener.data.model.AppPayloadDto
import com.jjapps.screener.data.model.RefreshResponseDto
import com.jjapps.screener.data.model.ScreenerJson
import com.jjapps.screener.data.model.StatusResponseDto
import com.jjapps.screener.data.network.ApiResult
import com.jjapps.screener.data.network.BasicCredentials
import com.jjapps.screener.data.network.NetworkErrorCode
import com.jjapps.screener.data.network.ScreenerApi
import com.jjapps.screener.data.storage.AppLanguage
import com.jjapps.screener.data.storage.AppThemeMode
import com.jjapps.screener.data.storage.CachedPayload
import com.jjapps.screener.data.storage.CredentialsStore
import com.jjapps.screener.data.storage.InMemoryAppPreferencesStore
import com.jjapps.screener.data.storage.PayloadCacheStore
import com.jjapps.screener.ui.ContentState
import com.jjapps.screener.ui.ErrorKind
import com.jjapps.screener.ui.ProfileTab
import com.jjapps.screener.ui.ScreenerViewModel
import com.jjapps.screener.ui.UiMessage
import com.jjapps.screener.ui.i18n.EnglishStrings
import com.jjapps.screener.ui.i18n.SpanishStrings
import com.jjapps.screener.ui.i18n.resolveAppStrings
import com.jjapps.screener.ui.resolve
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun readAppJson(): String {
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream("app.json"))
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    private fun fixturePayload(): AppPayloadDto = ScreenerJson.decodeFromString(readAppJson())

    @Test
    fun `single fetch populates both tabs and switching tabs performs no extra network call`() = runTest {
        val raw = readAppJson()
        val payload = fixturePayload()
        val api = FakeScreenerApi(
            appQueue = ArrayDeque(listOf(ApiResult.Success(payload, raw))),
        )
        val creds = FakeCredentialsStore(BasicCredentials("u", "p"))
        val cache = FakePayloadCacheStore()
        val vm = ScreenerViewModel(ScreenerRepository(api, creds, cache))

        advanceUntilIdle()
        assertEquals(1, api.fetchAppCalls)

        val state = vm.uiState.value
        val loaded = state.contentState as ContentState.Loaded
        assertEquals(ProfileTab.CORTO, state.selectedTab)
        assertEquals("Mensual corto", loaded.payload.corto?.titulo)
        assertEquals("Mensual largo", loaded.payload.largo?.titulo)

        vm.selectTab(ProfileTab.LARGO)
        advanceUntilIdle()
        assertEquals(ProfileTab.LARGO, vm.uiState.value.selectedTab)
        assertEquals(1, api.fetchAppCalls)
    }

    @Test
    fun `empty structure n == 0 preserves vacio explanation and freshness flag is driven solely by payload`() = runTest {
        val raw = readAppJson()
        val payload = fixturePayload()
        val api = FakeScreenerApi(
            appQueue = ArrayDeque(listOf(ApiResult.Success(payload, raw))),
        )
        val vm = ScreenerViewModel(
            ScreenerRepository(api, FakeCredentialsStore(BasicCredentials("u", "p")), FakePayloadCacheStore()),
        )

        advanceUntilIdle()
        vm.selectTab(ProfileTab.LARGO)
        vm.selectStructure("put_credit")

        val state = vm.uiState.value
        val loaded = state.contentState as ContentState.Loaded
        val profile = state.activeProfile(loaded.payload)!!
        val putCredit = profile.estructuras.first { it.clave == "put_credit" }

        assertEquals(0, putCredit.n)
        assertTrue(putCredit.items.isEmpty())
        assertEquals("Sin candidatos de Put credit en este barrido", putCredit.vacio)
        assertTrue(profile.frescura.mostrarAviso)
    }

    @Test
    fun `freshness banner flag false does not fall back to date comparison`() = runTest {
        val original = fixturePayload()
        val updatedLargo = original.largo!!.copy(
            frescura = original.largo!!.frescura.copy(mostrarAviso = false),
        )
        val modified = original.copy(largo = updatedLargo)
        val rawModified = ScreenerJson.encodeToString(AppPayloadDto.serializer(), modified)
        val api = FakeScreenerApi(
            appQueue = ArrayDeque(listOf(ApiResult.Success(modified, rawModified))),
        )
        val vm = ScreenerViewModel(
            ScreenerRepository(api, FakeCredentialsStore(BasicCredentials("u", "p")), FakePayloadCacheStore()),
        )

        advanceUntilIdle()
        vm.selectTab(ProfileTab.LARGO)

        val loaded = vm.uiState.value.contentState as ContentState.Loaded
        assertFalse(vm.uiState.value.activeProfile(loaded.payload)!!.frescura.mostrarAviso)
    }

    @Test
    fun `401 opens credentials dialog and saving retries`() = runTest {
        val raw = readAppJson()
        val payload = fixturePayload()
        val api = FakeScreenerApi(
            appQueue = ArrayDeque(
                listOf(
                    ApiResult.Unauthorized,
                    ApiResult.Success(payload, raw),
                ),
            ),
        )
        val creds = FakeCredentialsStore(BasicCredentials("bad", "creds"))
        val vm = ScreenerViewModel(ScreenerRepository(api, creds, FakePayloadCacheStore()))

        advanceUntilIdle()
        assertTrue(vm.uiState.value.showCredentialsDialog)
        assertNotNull(vm.uiState.value.credentialsError)

        vm.saveCredentials("alice", "good")
        advanceUntilIdle()
        assertFalse(vm.uiState.value.showCredentialsDialog)
        assertTrue(vm.uiState.value.contentState is ContentState.Loaded)
        assertEquals(2, api.fetchAppCalls)
    }

    @Test
    fun `403 and 404 surface dedicated error kinds without retry loops`() = runTest {
        val api403 = FakeScreenerApi(appQueue = ArrayDeque(listOf(ApiResult.Forbidden)))
        val vm403 = ScreenerViewModel(
            ScreenerRepository(api403, FakeCredentialsStore(BasicCredentials("u", "p")), FakePayloadCacheStore()),
        )
        advanceUntilIdle()
        assertEquals(ErrorKind.FORBIDDEN, (vm403.uiState.value.contentState as ContentState.Error).kind)
        assertEquals(1, api403.fetchAppCalls)

        val api404 = FakeScreenerApi(appQueue = ArrayDeque(listOf(ApiResult.NotFound)))
        val vm404 = ScreenerViewModel(
            ScreenerRepository(api404, FakeCredentialsStore(BasicCredentials("u", "p")), FakePayloadCacheStore()),
        )
        advanceUntilIdle()
        val err404 = vm404.uiState.value.contentState as ContentState.Error
        assertEquals(ErrorKind.NOT_FOUND, err404.kind)
        assertEquals(UiMessage.NotFound404, err404.message)
        assertTrue(err404.message.resolve(SpanishStrings).contains("Actualiza el servidor"))
        assertTrue(err404.message.resolve(EnglishStrings).contains("Update the server"))
        assertEquals(1, api404.fetchAppCalls)
    }

    @Test
    fun `200 with null largo and corto shows Empty with detalle`() = runTest {
        val emptyPayload = AppPayloadDto(
            version = 1,
            generado = "2026-12-02T05:48:03+00:00",
            largo = null,
            corto = null,
            detalle = "aún no hay barridos guardados",
        )
        val api = FakeScreenerApi(
            appQueue = ArrayDeque(listOf(ApiResult.Success(emptyPayload, "{}"))),
        )
        val vm = ScreenerViewModel(
            ScreenerRepository(api, FakeCredentialsStore(BasicCredentials("u", "p")), FakePayloadCacheStore()),
        )

        advanceUntilIdle()
        val empty = vm.uiState.value.contentState as ContentState.Empty
        assertEquals(UiMessage.Raw("aún no hay barridos guardados"), empty.message)
    }

    @Test
    fun `offline falls back to cached payload with asof, and shows error when cache is empty`() = runTest {
        val payload = fixturePayload()
        val cacheWithData = FakePayloadCacheStore(CachedPayload(payload, "2026-12-01T20:05:00Z"))
        val apiOffline = FakeScreenerApi(
            appQueue = ArrayDeque(listOf(ApiResult.NetworkError(NetworkErrorCode.OFFLINE, isOffline = true))),
        )
        val vmCached = ScreenerViewModel(
            ScreenerRepository(apiOffline, FakeCredentialsStore(BasicCredentials("u", "p")), cacheWithData),
        )

        advanceUntilIdle()
        val loaded = vmCached.uiState.value.contentState as ContentState.Loaded
        assertTrue(loaded.isCached)
        assertTrue(loaded.isOffline)
        assertEquals("2026-12-01", loaded.payload.corto?.sesion?.asof)

        val vmEmpty = ScreenerViewModel(
            ScreenerRepository(
                FakeScreenerApi(appQueue = ArrayDeque(listOf(ApiResult.NetworkError(NetworkErrorCode.OFFLINE, isOffline = true)))),
                FakeCredentialsStore(BasicCredentials("u", "p")),
                FakePayloadCacheStore(),
            ),
        )
        advanceUntilIdle()
        assertEquals(ErrorKind.OFFLINE, (vmEmpty.uiState.value.contentState as ContentState.Error).kind)
    }

    @Test
    fun `refreshNow lanzado polls status until idle and reloads app`() = runTest {
        val raw = readAppJson()
        val payload = fixturePayload()
        val api = FakeScreenerApi(
            appQueue = ArrayDeque(
                listOf(
                    ApiResult.Success(payload, raw),
                    ApiResult.Success(payload, raw),
                ),
            ),
            refreshQueue = ArrayDeque(
                listOf(ApiResult.Success(RefreshResponseDto(estado = "lanzado"), """{"estado":"lanzado"}""")),
            ),
            statusQueue = ArrayDeque(
                listOf(
                    ApiResult.Success(StatusResponseDto(estado = "en_marcha"), """{"estado":"en_marcha"}"""),
                    ApiResult.Success(StatusResponseDto(estado = "idle"), """{"estado":"idle"}"""),
                ),
            ),
        )
        val vm = ScreenerViewModel(
            repository = ScreenerRepository(api, FakeCredentialsStore(BasicCredentials("u", "p")), FakePayloadCacheStore()),
            pollIntervalMs = 3_000L,
            maxPollDurationMs = 180_000L,
        )

        advanceUntilIdle()
        assertEquals(1, api.fetchAppCalls)

        vm.refreshNow()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isRefreshing)
        assertEquals(2, api.statusCalls)
        assertEquals(2, api.fetchAppCalls)
    }

    @Test
    fun `refreshNow reciente reloads immediately and shows detalle`() = runTest {
        val raw = readAppJson()
        val payload = fixturePayload()
        val api = FakeScreenerApi(
            appQueue = ArrayDeque(
                listOf(
                    ApiResult.Success(payload, raw),
                    ApiResult.Success(payload, raw),
                ),
            ),
            refreshQueue = ArrayDeque(
                listOf(
                    ApiResult.Success(
                        RefreshResponseDto(estado = "reciente", detalle = "Dato publicado hace 2 min"),
                        "{}",
                    ),
                ),
            ),
        )
        val vm = ScreenerViewModel(
            ScreenerRepository(api, FakeCredentialsStore(BasicCredentials("u", "p")), FakePayloadCacheStore()),
        )

        advanceUntilIdle()
        vm.refreshNow()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isRefreshing)
        assertEquals(0, api.statusCalls)
        assertEquals(2, api.fetchAppCalls)
        assertEquals(UiMessage.Raw("Dato publicado hace 2 min"), vm.uiState.value.snackbarMessage)
    }

    @Test
    fun `refreshNow cerrado shows message and does not poll or reload`() = runTest {
        val raw = readAppJson()
        val payload = fixturePayload()
        val api = FakeScreenerApi(
            appQueue = ArrayDeque(listOf(ApiResult.Success(payload, raw))),
            refreshQueue = ArrayDeque(
                listOf(
                    ApiResult.Success(
                        RefreshResponseDto(estado = "cerrado", detalle = "Mercado cerrado"),
                        "{}",
                    ),
                ),
            ),
        )
        val vm = ScreenerViewModel(
            ScreenerRepository(api, FakeCredentialsStore(BasicCredentials("u", "p")), FakePayloadCacheStore()),
        )

        advanceUntilIdle()
        vm.refreshNow()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isRefreshing)
        assertEquals(0, api.statusCalls)
        assertEquals(1, api.fetchAppCalls)
        assertEquals(UiMessage.Raw("Mercado cerrado"), vm.uiState.value.snackbarMessage)
    }

    @Test
    fun `refreshNow unlocks button after 3 minute polling timeout`() = runTest {
        val raw = readAppJson()
        val payload = fixturePayload()
        val runningStatuses = ArrayDeque<ApiResult<StatusResponseDto>>().apply {
            repeat(65) {
                add(ApiResult.Success(StatusResponseDto(estado = "en_marcha"), """{"estado":"en_marcha"}"""))
            }
        }
        val api = FakeScreenerApi(
            appQueue = ArrayDeque(
                listOf(
                    ApiResult.Success(payload, raw),
                    ApiResult.Success(payload, raw),
                ),
            ),
            refreshQueue = ArrayDeque(
                listOf(ApiResult.Success(RefreshResponseDto(estado = "lanzado"), "{}")),
            ),
            statusQueue = runningStatuses,
        )
        val vm = ScreenerViewModel(
            repository = ScreenerRepository(api, FakeCredentialsStore(BasicCredentials("u", "p")), FakePayloadCacheStore()),
            pollIntervalMs = 3_000L,
            maxPollDurationMs = 180_000L,
        )

        advanceUntilIdle()
        vm.refreshNow()
        advanceTimeBy(181_000L)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isRefreshing)
        assertEquals(60, api.statusCalls)
        assertEquals(2, api.fetchAppCalls)
    }

    @Test
    fun `language and theme preferences persist via ViewModel and resolve strings`() = runTest {
        val raw = readAppJson()
        val payload = fixturePayload()
        val api = FakeScreenerApi(appQueue = ArrayDeque(listOf(ApiResult.Success(payload, raw))))
        val prefs = InMemoryAppPreferencesStore()
        val vm = ScreenerViewModel(
            repository = ScreenerRepository(api, FakeCredentialsStore(BasicCredentials("u", "p")), FakePayloadCacheStore()),
            preferencesStore = prefs,
        )

        advanceUntilIdle()
        assertEquals(AppLanguage.SYSTEM, vm.uiState.value.language)
        assertEquals(AppThemeMode.DARK, vm.uiState.value.themeMode)

        vm.setLanguage(AppLanguage.EN)
        vm.setThemeMode(AppThemeMode.LIGHT)
        advanceUntilIdle()

        assertEquals(AppLanguage.EN, vm.uiState.value.language)
        assertEquals(AppThemeMode.LIGHT, vm.uiState.value.themeMode)

        assertEquals(EnglishStrings, resolveAppStrings(AppLanguage.SYSTEM, "en"))
        assertEquals(SpanishStrings, resolveAppStrings(AppLanguage.SYSTEM, "es"))
        assertEquals(SpanishStrings, resolveAppStrings(AppLanguage.SYSTEM, "fr"))
        assertEquals(EnglishStrings, resolveAppStrings(AppLanguage.EN, "es"))
        assertEquals(SpanishStrings, resolveAppStrings(AppLanguage.ES, "en"))
    }
}

private class FakeScreenerApi(
    private val appQueue: ArrayDeque<ApiResult<AppPayloadDto>> = ArrayDeque(),
    private val refreshQueue: ArrayDeque<ApiResult<RefreshResponseDto>> = ArrayDeque(),
    private val statusQueue: ArrayDeque<ApiResult<StatusResponseDto>> = ArrayDeque(),
) : ScreenerApi {
    var fetchAppCalls = 0
    var refreshCalls = 0
    var statusCalls = 0

    override suspend fun fetchApp(credentials: BasicCredentials): ApiResult<AppPayloadDto> {
        fetchAppCalls++
        return appQueue.removeFirstOrNull() ?: ApiResult.NetworkError(NetworkErrorCode.IO_ERROR)
    }

    override suspend fun triggerRefresh(credentials: BasicCredentials): ApiResult<RefreshResponseDto> {
        refreshCalls++
        return refreshQueue.removeFirstOrNull() ?: ApiResult.NetworkError(NetworkErrorCode.IO_ERROR)
    }

    override suspend fun fetchStatus(credentials: BasicCredentials): ApiResult<StatusResponseDto> {
        statusCalls++
        return statusQueue.removeFirstOrNull() ?: ApiResult.Success(StatusResponseDto("idle"), "{}")
    }
}

private class FakeCredentialsStore(
    initial: BasicCredentials? = null,
) : CredentialsStore {
    private var current: BasicCredentials? = initial
    override fun load(): BasicCredentials? = current
    override fun save(credentials: BasicCredentials) {
        current = credentials
    }
    override fun clear() {
        current = null
    }
}

private class FakePayloadCacheStore(
    initial: CachedPayload? = null,
) : PayloadCacheStore {
    private var current: CachedPayload? = initial
    override suspend fun read(): CachedPayload? = current
    override suspend fun write(rawJson: String, fetchedAt: String) {
        current = CachedPayload(ScreenerJson.decodeFromString(rawJson), fetchedAt)
    }
    override suspend fun clear() {
        current = null
    }
}
