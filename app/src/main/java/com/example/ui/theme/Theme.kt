package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.i18n.AppColorPalette
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.AppThemeMode
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings

@Composable
fun NabatatiTheme(
    appLanguage: AppLanguage = AppLanguage.EGYPTIAN_ARABIC,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    colorPalette: AppColorPalette = AppColorPalette.NATURE_GREEN,
    dynamicPlantAccent: Color? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val rawScheme = remember(colorPalette, useDark, dynamicPlantAccent) {
        buildNabatatiColorScheme(
            palette = colorPalette,
            darkTheme = useDark,
            dynamicPlantAccent = dynamicPlantAccent
        )
    }
    val animatedPrimary by animateColorAsState(
        targetValue = rawScheme.primary,
        animationSpec = tween(250),
        label = "themePrimary"
    )
    val animatedContainer by animateColorAsState(
        targetValue = rawScheme.primaryContainer,
        animationSpec = tween(250),
        label = "themePrimaryContainer"
    )
    val colorScheme: ColorScheme = rawScheme.copy(
        primary = animatedPrimary,
        primaryContainer = animatedContainer
    )
    val strings = remember(appLanguage) { AppStrings.forLanguage(appLanguage) }
    val layoutDirection = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides appLanguage,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NabatatiTypography,
            content = content
        )
    }
}
