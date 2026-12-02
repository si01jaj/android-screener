package com.jjapps.screener.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import com.jjapps.screener.data.storage.AppLanguage
import com.jjapps.screener.data.storage.AppThemeMode
import com.jjapps.screener.ui.i18n.LocalAppStrings
import com.jjapps.screener.ui.i18n.resolveAppStrings

@Immutable
data class ScreenerSemanticColors(
    val amberBannerBg: Color,
    val amberBannerBorder: Color,
    val amberBannerText: Color,
    val liveTagBg: Color,
    val liveTagText: Color,
    val liveTagBorder: Color,
    val paperTagBg: Color,
    val paperTagText: Color,
    val paperTagBorder: Color,
    val creditAccent: Color,
    val debitAccent: Color,
)

private val LightSemanticColors = ScreenerSemanticColors(
    amberBannerBg = AmberBannerBgLight,
    amberBannerBorder = AmberBannerBorderLight,
    amberBannerText = AmberBannerTextLight,
    liveTagBg = LiveTagBgLight,
    liveTagText = LiveTagTextLight,
    liveTagBorder = LiveTagBorderLight,
    paperTagBg = PaperTagBgLight,
    paperTagText = PaperTagTextLight,
    paperTagBorder = PaperTagBorderLight,
    creditAccent = CreditAccentLight,
    debitAccent = DebitAccentLight,
)

private val DarkSemanticColors = ScreenerSemanticColors(
    amberBannerBg = AmberBannerBgDark,
    amberBannerBorder = AmberBannerBorderDark,
    amberBannerText = AmberBannerTextDark,
    liveTagBg = LiveTagBgDark,
    liveTagText = LiveTagTextDark,
    liveTagBorder = LiveTagBorderDark,
    paperTagBg = PaperTagBgDark,
    paperTagText = PaperTagTextDark,
    paperTagBorder = PaperTagBorderDark,
    creditAccent = CreditAccentDark,
    debitAccent = DebitAccentDark,
)

val LocalScreenerColors = staticCompositionLocalOf { DarkSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

@Composable
fun isThemeDark(themeMode: AppThemeMode): Boolean = when (themeMode) {
    AppThemeMode.DARK -> true
    AppThemeMode.LIGHT -> false
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun ScreenUsaTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    language: AppLanguage = AppLanguage.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = isThemeDark(themeMode)
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    val systemLang = LocalConfiguration.current.locales[0]?.language ?: "es"
    val strings = resolveAppStrings(language = language, systemLocaleLanguage = systemLang)

    CompositionLocalProvider(
        LocalScreenerColors provides semanticColors,
        LocalAppStrings provides strings,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ScreenerTypography,
            content = content,
        )
    }
}
