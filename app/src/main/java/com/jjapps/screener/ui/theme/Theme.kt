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

@Immutable
data class ScreenerSemanticColors(
    val amberBannerBg: Color,
    val amberBannerBorder: Color,
    val amberBannerText: Color,
    val liveTagBg: Color,
    val liveTagText: Color,
    val paperTagBg: Color,
    val paperTagText: Color,
    val creditAccent: Color,
    val debitAccent: Color,
)

private val LightSemanticColors = ScreenerSemanticColors(
    amberBannerBg = AmberBannerBgLight,
    amberBannerBorder = AmberBannerBorderLight,
    amberBannerText = AmberBannerTextLight,
    liveTagBg = LiveTagBgLight,
    liveTagText = LiveTagTextLight,
    paperTagBg = PaperTagBgLight,
    paperTagText = PaperTagTextLight,
    creditAccent = CreditAccentLight,
    debitAccent = DebitAccentLight,
)

private val DarkSemanticColors = ScreenerSemanticColors(
    amberBannerBg = AmberBannerBgDark,
    amberBannerBorder = AmberBannerBorderDark,
    amberBannerText = AmberBannerTextDark,
    liveTagBg = LiveTagBgDark,
    liveTagText = LiveTagTextDark,
    paperTagBg = PaperTagBgDark,
    paperTagText = PaperTagTextDark,
    creditAccent = CreditAccentDark,
    debitAccent = DebitAccentDark,
)

val LocalScreenerColors = staticCompositionLocalOf { LightSemanticColors }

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
fun ScreenUsaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalScreenerColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ScreenerTypography,
            content = content,
        )
    }
}
