package com.jjapps.screener

import android.content.ComponentName
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.jjapps.screener.data.model.AppPayloadDto
import com.jjapps.screener.data.model.ScreenerJson
import com.jjapps.screener.data.storage.AppLanguage
import com.jjapps.screener.data.storage.AppThemeMode
import com.jjapps.screener.ui.ContentState
import com.jjapps.screener.ui.ProfileTab
import com.jjapps.screener.ui.ScreenerScreen
import com.jjapps.screener.ui.ScreenerUiState
import com.jjapps.screener.ui.SelectedCandidate
import com.jjapps.screener.ui.theme.ScreenUsaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class ScreenerUiTest {

    private val composeRule = createComposeRule()

    private val registerActivityRule = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                val context = ApplicationProvider.getApplicationContext<Context>()
                Shadows.shadowOf(context.packageManager).addActivityIfNotPresent(
                    ComponentName(context, ComponentActivity::class.java),
                )
                base.evaluate()
            }
        }
    }

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(registerActivityRule)
        .around(composeRule)

    private fun readFixture(): AppPayloadDto {
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream("app.json"))
        val raw = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        return ScreenerJson.decodeFromString(raw)
    }

    @Composable
    private fun StatefulScreenerHost(
        initialPayload: AppPayloadDto,
        initialTab: ProfileTab = ProfileTab.LARGO,
        isCached: Boolean = false,
        isOffline: Boolean = false,
        initialLanguage: AppLanguage = AppLanguage.ES,
        initialThemeMode: AppThemeMode = AppThemeMode.DARK,
    ) {
        var uiState by remember {
            mutableStateOf(
                ScreenerUiState(
                    contentState = ContentState.Loaded(
                        payload = initialPayload,
                        isCached = isCached,
                        isOffline = isOffline,
                    ),
                    selectedTab = initialTab,
                    hasStoredCredentials = true,
                    language = initialLanguage,
                    themeMode = initialThemeMode,
                ),
            )
        }

        ScreenUsaTheme(
            themeMode = uiState.themeMode,
            language = uiState.language,
        ) {
            ScreenerScreen(
                uiState = uiState,
                onSelectTab = { tab -> uiState = uiState.copy(selectedTab = tab) },
                onSelectStructure = { clave ->
                    uiState = uiState.copy(
                        selectedStructureKeyByTab = uiState.selectedStructureKeyByTab + (uiState.selectedTab to clave),
                    )
                },
                onSelectCandidate = { item, title, pie ->
                    uiState = uiState.copy(
                        selectedCandidate = SelectedCandidate(item, title, pie),
                    )
                },
                onDismissCandidate = { uiState = uiState.copy(selectedCandidate = null) },
                onRefreshNow = {},
                onRetry = {},
                onOpenSettings = { uiState = uiState.copy(showSettingsDialog = true) },
                onDismissSettings = { uiState = uiState.copy(showSettingsDialog = false) },
                onOpenCredentials = {},
                onSelectLanguage = { lang -> uiState = uiState.copy(language = lang) },
                onSelectThemeMode = { mode -> uiState = uiState.copy(themeMode = mode) },
                onConsumeSnackbar = {},
            )
        }
    }

    @Test
    fun `largo tab renders six structure buttons with exact counts and qqq call_credit literal rows`() {
        val payload = readFixture()
        composeRule.setContent {
            StatefulScreenerHost(initialPayload = payload, initialTab = ProfileTab.LARGO)
        }

        composeRule.onNodeWithTag("structure_btn_put_credit")
            .assertIsDisplayed()
            .assertTextContains("Put credit")
            .assertTextContains("0")
        composeRule.onNodeWithTag("structure_btn_call_credit")
            .assertIsDisplayed()
            .assertTextContains("Call credit")
            .assertTextContains("2")
        composeRule.onNodeWithTag("structure_btn_long_strangle")
            .assertIsDisplayed()
            .assertTextContains("Strangle largo")
            .assertTextContains("2")
        composeRule.onNodeWithTag("structure_btn_call_debit")
            .assertIsDisplayed()
            .assertTextContains("Call débito")
            .assertTextContains("0")
        composeRule.onNodeWithTag("structure_btn_put_debit")
            .assertIsDisplayed()
            .assertTextContains("Put débito")
            .assertTextContains("2")
        composeRule.onNodeWithTag("structure_btn_calendar")
            .assertIsDisplayed()
            .assertTextContains("Calendar")
            .assertTextContains("8")

        // Default selection is first structure (put_credit, n == 0) -> vacio shown
        val largo = payload.largo!!
        composeRule.onNodeWithText(largo.estructuras[0].vacio).assertIsDisplayed()
        composeRule.onNodeWithText(largo.estructuras[0].aviso).assertIsDisplayed()

        // Tap Call credit (2) and check QQQ exact 8 literal rows
        composeRule.onNodeWithTag("structure_btn_call_credit").performClick()
        composeRule.onNodeWithText(largo.estructuras[1].aviso).assertIsDisplayed()
        composeRule.onNodeWithTag("screener_list")
            .performScrollToNode(hasTestTag("candidate_card_0"))
        listOf(
            "QQQ",
            "2027-01-15 · 45 d",
            "715,00 / 725,00",
            "19,7%",
            "1,75",
            "825 $",
            "82,3%",
            "2,74%",
            "-22,4",
        ).forEach { literal ->
            composeRule.onNode(
                hasText(literal) and hasAnyAncestor(hasTestTag("candidate_card_0")),
                useUnmergedTree = true,
            ).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `calendar renders all 8 items, amd literal strings, and opens detail sheet on tap`() {
        val payload = readFixture()
        composeRule.setContent {
            StatefulScreenerHost(initialPayload = payload, initialTab = ProfileTab.LARGO)
        }

        composeRule.onNodeWithTag("structure_btn_calendar").performClick()

        // Scroll to AMD card and verify literal strings on candidate_card_0
        composeRule.onNodeWithTag("screener_list")
            .performScrollToNode(hasTestTag("candidate_card_0"))
        composeRule.onNode(hasTestTag("candidate_card_0")).assertIsDisplayed()
        listOf(
            "AMD",
            "2026-12-18 → 2027-01-15 · 17 → 45 d",
            "460,00 ATM",
            "-13,90",
            "1.390 $",
        ).forEach { literal ->
            composeRule.onNode(
                hasText(literal) and hasAnyAncestor(hasTestTag("candidate_card_0")),
                useUnmergedTree = true,
            ).performScrollTo().assertIsDisplayed()
        }
        composeRule.onAllNodes(
            hasText("—") and hasAnyAncestor(hasTestTag("candidate_card_0")),
            useUnmergedTree = true,
        ).assertCountEquals(3)

        // Scroll to last (8th) card to confirm no truncation to 5 items
        composeRule.onNodeWithTag("screener_list")
            .performScrollToNode(hasTestTag("candidate_card_7"))
        composeRule.onNodeWithTag("candidate_card_7").assertIsDisplayed()

        // Scroll back to AMD (candidate_card_0) and open detail bottom sheet
        composeRule.onNodeWithTag("screener_list")
            .performScrollToNode(hasTestTag("candidate_card_0"))
        composeRule.onNodeWithTag("candidate_card_0").performClick()

        // Detail bottom sheet shows Vencimiento atrás, Estructura temporal, and pie
        composeRule.onNodeWithTag("detail_sheet").assertIsDisplayed()
        composeRule.onNode(
            hasText("Vencimiento atrás") and hasAnyAncestor(hasTestTag("detail_sheet")),
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText("Estructura temporal") and hasAnyAncestor(hasTestTag("detail_sheet")),
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNode(
            hasText(payload.largo!!.pie) and hasAnyAncestor(hasTestTag("detail_sheet")),
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `freshness banner visibility depends solely on mostrar_aviso and offline banner shows asof`() {
        val payload = readFixture()
        composeRule.setContent {
            StatefulScreenerHost(
                initialPayload = payload,
                initialTab = ProfileTab.LARGO,
                isCached = true,
                isOffline = true,
            )
        }

        composeRule.onNodeWithTag("freshness_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Sin conexión · datos del 2026-12-01").assertIsDisplayed()
    }

    @Test
    fun `freshness banner is absent when mostrar_aviso is false`() {
        val original = readFixture()
        val hiddenBannerPayload = original.copy(
            largo = original.largo!!.copy(
                frescura = original.largo!!.frescura.copy(mostrarAviso = false),
            ),
        )
        composeRule.setContent {
            StatefulScreenerHost(initialPayload = hiddenBannerPayload, initialTab = ProfileTab.LARGO)
        }

        composeRule.onNodeWithTag("freshness_banner").assertDoesNotExist()
    }

    @Test
    fun `bilingual ES and EN chrome switches cleanly while keeping server payload literal`() {
        val payload = readFixture()
        composeRule.setContent {
            StatefulScreenerHost(
                initialPayload = payload,
                initialTab = ProfileTab.LARGO,
                isCached = true,
                isOffline = true,
                initialLanguage = AppLanguage.ES,
                initialThemeMode = AppThemeMode.DARK,
            )
        }

        // Spanish chrome + literal payload
        composeRule.onNodeWithText("Sin conexión · datos del 2026-12-01").assertIsDisplayed()
        composeRule.onNodeWithText("Mensual largo").assertIsDisplayed()
        composeRule.onNodeWithText("Sesión cerrada · los datos son del cierre del 2026-12-01").assertIsDisplayed()

        // Open Settings in Spanish and verify controls
        composeRule.onNodeWithContentDescription("Ajustes").performClick()
        composeRule.onNodeWithTag("settings_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Idioma").assertIsDisplayed()
        composeRule.onNodeWithText("Tema").assertIsDisplayed()
        composeRule.onNodeWithText("Borrar caché local").assertIsDisplayed()

        // Switch language to English and theme to Light
        composeRule.onNodeWithTag("lang_en").performClick()
        composeRule.onNodeWithTag("theme_light").performClick()

        // Settings dialog updates to English while remaining open
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Language").assertIsDisplayed()
        composeRule.onNodeWithText("Theme").assertIsDisplayed()
        composeRule.onNodeWithText("Clear local cache").assertIsDisplayed()

        // Close Settings and verify English offline banner + untouched Spanish server texts
        composeRule.onNodeWithText("Close").performClick()
        composeRule.onNodeWithText("Offline · data from 2026-12-01").assertIsDisplayed()
        composeRule.onNodeWithText("Mensual largo").assertIsDisplayed()
        composeRule.onNodeWithText("Sesión cerrada · los datos son del cierre del 2026-12-01").assertIsDisplayed()
        composeRule.onNodeWithText("Put credit").assertIsDisplayed()
    }
}
