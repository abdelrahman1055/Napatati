package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.i18n.AppColorPalette

// Semantic status colors shared across themes
val OverdueRed = Color(0xFFC62828)
val OverdueContainer = Color(0xFFFFEBEE)
val OnOverdueContainer = Color(0xFF7F1D1D)

val DueTodayAmber = Color(0xFFD85A00)
val DueTodayContainer = Color(0xFFFFF1E4)
val OnDueTodayContainer = Color(0xFF5D2600)

val DarkOverdueRed = Color(0xFFFF8A80)
val DarkOverdueContainer = Color(0xFF4A1818)
val DarkOnOverdueContainer = Color(0xFFFFDAD6)

// Base default Nature Green tokens preserved for compatibility
val PrimaryGreen = Color(0xFF1F6E43)
val OnPrimary = Color(0xFFFFFFFF)
val PrimaryContainer = Color(0xFFCDEFD8)
val OnPrimaryContainer = Color(0xFF072916)

private data class PaletteColors(
    val lightPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightSecondary: Color,
    val lightSecondaryContainer: Color,
    val lightOnSecondaryContainer: Color,
    val lightTertiary: Color,
    val lightTertiaryContainer: Color,
    val lightBackground: Color,
    val lightSurfaceVariant: Color,
    val lightOutline: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkSecondaryContainer: Color,
    val darkTertiary: Color,
    val darkTertiaryContainer: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkSurfaceVariant: Color,
    val darkOutline: Color
)

private fun tokensFor(palette: AppColorPalette): PaletteColors = when (palette) {
    AppColorPalette.NATURE_GREEN -> PaletteColors(
        lightPrimary = Color(0xFF1F6E43),
        lightPrimaryContainer = Color(0xFFCDEFD8),
        lightOnPrimaryContainer = Color(0xFF072916),
        lightSecondary = Color(0xFF496A56),
        lightSecondaryContainer = Color(0xFFDCECE1),
        lightOnSecondaryContainer = Color(0xFF13291C),
        lightTertiary = Color(0xFF167B9C),
        lightTertiaryContainer = Color(0xFFD1EFF9),
        lightBackground = Color(0xFFF5FAF5),
        lightSurfaceVariant = Color(0xFFE7F1E8),
        lightOutline = Color(0xFFC8D9CB),
        darkPrimary = Color(0xFF7ADBA2),
        darkOnPrimary = Color(0xFF00391D),
        darkPrimaryContainer = Color(0xFF0F522F),
        darkOnPrimaryContainer = Color(0xFFCDEFD8),
        darkSecondary = Color(0xFFB5CCB9),
        darkSecondaryContainer = Color(0xFF324C3C),
        darkTertiary = Color(0xFF7FD0ED),
        darkTertiaryContainer = Color(0xFF0E4D64),
        darkBackground = Color(0xFF0F1712),
        darkSurface = Color(0xFF17221B),
        darkSurfaceVariant = Color(0xFF233228),
        darkOutline = Color(0xFF3E5245)
    )

    AppColorPalette.OCEAN_BLUE -> PaletteColors(
        lightPrimary = Color(0xFF0D698B),
        lightPrimaryContainer = Color(0xFFCBEBF8),
        lightOnPrimaryContainer = Color(0xFF062533),
        lightSecondary = Color(0xFF3F6474),
        lightSecondaryContainer = Color(0xFFD9EAF2),
        lightOnSecondaryContainer = Color(0xFF0F2630),
        lightTertiary = Color(0xFF2B7A67),
        lightTertiaryContainer = Color(0xFFCFEFE6),
        lightBackground = Color(0xFFF4F9FC),
        lightSurfaceVariant = Color(0xFFE4F0F6),
        lightOutline = Color(0xFFC1D6E1),
        darkPrimary = Color(0xFF7DD2F3),
        darkOnPrimary = Color(0xFF003547),
        darkPrimaryContainer = Color(0xFF0B4F69),
        darkOnPrimaryContainer = Color(0xFFCBEBF8),
        darkSecondary = Color(0xFFAAC8D6),
        darkSecondaryContainer = Color(0xFF294653),
        darkTertiary = Color(0xFF81DBC3),
        darkTertiaryContainer = Color(0xFF175143),
        darkBackground = Color(0xFF0D1519),
        darkSurface = Color(0xFF152026),
        darkSurfaceVariant = Color(0xFF1F2F37),
        darkOutline = Color(0xFF3A4E59)
    )

    AppColorPalette.ROYAL_PURPLE -> PaletteColors(
        lightPrimary = Color(0xFF6A3EA1),
        lightPrimaryContainer = Color(0xFFEADCFD),
        lightOnPrimaryContainer = Color(0xFF250B47),
        lightSecondary = Color(0xFF625673),
        lightSecondaryContainer = Color(0xFFE9E0F6),
        lightOnSecondaryContainer = Color(0xFF211730),
        lightTertiary = Color(0xFF287D6B),
        lightTertiaryContainer = Color(0xFFCFEFE7),
        lightBackground = Color(0xFFF9F6FC),
        lightSurfaceVariant = Color(0xFFEFE9F7),
        lightOutline = Color(0xFFD5C8E3),
        darkPrimary = Color(0xFFD1B3FF),
        darkOnPrimary = Color(0xFF3A166A),
        darkPrimaryContainer = Color(0xFF522D83),
        darkOnPrimaryContainer = Color(0xFFEADCFD),
        darkSecondary = Color(0xFFC9BCDC),
        darkSecondaryContainer = Color(0xFF423654),
        darkTertiary = Color(0xFF83DBC7),
        darkTertiaryContainer = Color(0xFF185346),
        darkBackground = Color(0xFF131019),
        darkSurface = Color(0xFF1D1826),
        darkSurfaceVariant = Color(0xFF2B2437),
        darkOutline = Color(0xFF493E5A)
    )

    AppColorPalette.SUNSET_ORANGE -> PaletteColors(
        lightPrimary = Color(0xFFC6511A),
        lightPrimaryContainer = Color(0xFFFFDEC9),
        lightOnPrimaryContainer = Color(0xFF431602),
        lightSecondary = Color(0xFF795744),
        lightSecondaryContainer = Color(0xFFF7E2D5),
        lightOnSecondaryContainer = Color(0xFF2C170B),
        lightTertiary = Color(0xFF2C7850),
        lightTertiaryContainer = Color(0xFFCFEFD9),
        lightBackground = Color(0xFFFFF8F3),
        lightSurfaceVariant = Color(0xFFF9ECE3),
        lightOutline = Color(0xFFE3C8B6),
        darkPrimary = Color(0xFFFFB68F),
        darkOnPrimary = Color(0xFF5B1F00),
        darkPrimaryContainer = Color(0xFF8E360A),
        darkOnPrimaryContainer = Color(0xFFFFDEC9),
        darkSecondary = Color(0xFFE2BEAA),
        darkSecondaryContainer = Color(0xFF52382A),
        darkTertiary = Color(0xFF86DBA9),
        darkTertiaryContainer = Color(0xFF185233),
        darkBackground = Color(0xFF18120E),
        darkSurface = Color(0xFF231A15),
        darkSurfaceVariant = Color(0xFF33261F),
        darkOutline = Color(0xFF564237)
    )

    AppColorPalette.BLOSSOM_PINK -> PaletteColors(
        lightPrimary = Color(0xFFB8326A),
        lightPrimaryContainer = Color(0xFFFFD8E6),
        lightOnPrimaryContainer = Color(0xFF420621),
        lightSecondary = Color(0xFF755562),
        lightSecondaryContainer = Color(0xFFF6DFE8),
        lightOnSecondaryContainer = Color(0xFF2C151F),
        lightTertiary = Color(0xFF2C7B63),
        lightTertiaryContainer = Color(0xFFCFF0E4),
        lightBackground = Color(0xFFFFF7FA),
        lightSurfaceVariant = Color(0xFFF9EAF0),
        lightOutline = Color(0xFFE2C3D0),
        darkPrimary = Color(0xFFFFB0CE),
        darkOnPrimary = Color(0xFF600B32),
        darkPrimaryContainer = Color(0xFF8E2150),
        darkOnPrimaryContainer = Color(0xFFFFD8E6),
        darkSecondary = Color(0xFFE0BAC9),
        darkSecondaryContainer = Color(0xFF513542),
        darkTertiary = Color(0xFF85DCB9),
        darkTertiaryContainer = Color(0xFF19533F),
        darkBackground = Color(0xFF191015),
        darkSurface = Color(0xFF24171E),
        darkSurfaceVariant = Color(0xFF34232C),
        darkOutline = Color(0xFF573E4B)
    )

    AppColorPalette.CALM_GRAY -> PaletteColors(
        lightPrimary = Color(0xFF4E5D52),
        lightPrimaryContainer = Color(0xFFDCE4DE),
        lightOnPrimaryContainer = Color(0xFF141C16),
        lightSecondary = Color(0xFF5D6660),
        lightSecondaryContainer = Color(0xFFE5EAE7),
        lightOnSecondaryContainer = Color(0xFF1B211D),
        lightTertiary = Color(0xFF346E85),
        lightTertiaryContainer = Color(0xFFD2E8F2),
        lightBackground = Color(0xFFF7F8F7),
        lightSurfaceVariant = Color(0xFFECEFEE),
        lightOutline = Color(0xFFCFD6D1),
        darkPrimary = Color(0xFFB5C4B9),
        darkOnPrimary = Color(0xFF1F2B23),
        darkPrimaryContainer = Color(0xFF38463C),
        darkOnPrimaryContainer = Color(0xFFDCE4DE),
        darkSecondary = Color(0xFFBCC4BF),
        darkSecondaryContainer = Color(0xFF3C433E),
        darkTertiary = Color(0xFF8BC4DC),
        darkTertiaryContainer = Color(0xFF1D495C),
        darkBackground = Color(0xFF121413),
        darkSurface = Color(0xFF1A1D1B),
        darkSurfaceVariant = Color(0xFF262A28),
        darkOutline = Color(0xFF424844)
    )
}

fun buildNabatatiColorScheme(
    palette: AppColorPalette,
    darkTheme: Boolean,
    dynamicPlantAccent: Color? = null
): ColorScheme {
    val t = tokensFor(palette)
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = t.darkPrimary,
            onPrimary = t.darkOnPrimary,
            primaryContainer = t.darkPrimaryContainer,
            onPrimaryContainer = t.darkOnPrimaryContainer,
            secondary = t.darkSecondary,
            onSecondary = t.darkOnPrimary,
            secondaryContainer = t.darkSecondaryContainer,
            onSecondaryContainer = t.darkOnPrimaryContainer,
            tertiary = t.darkTertiary,
            onTertiary = t.darkOnPrimary,
            tertiaryContainer = t.darkTertiaryContainer,
            onTertiaryContainer = Color(0xFFE6F4FA),
            background = t.darkBackground,
            onBackground = Color(0xFFE5ECE7),
            surface = t.darkSurface,
            onSurface = Color(0xFFE5ECE7),
            surfaceVariant = t.darkSurfaceVariant,
            onSurfaceVariant = Color(0xFFB8C4BC),
            outline = t.darkOutline,
            error = DarkOverdueRed,
            onError = t.darkOnPrimary,
            errorContainer = DarkOverdueContainer,
            onErrorContainer = DarkOnOverdueContainer
        )
    } else {
        lightColorScheme(
            primary = t.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = t.lightPrimaryContainer,
            onPrimaryContainer = t.lightOnPrimaryContainer,
            secondary = t.lightSecondary,
            onSecondary = Color.White,
            secondaryContainer = t.lightSecondaryContainer,
            onSecondaryContainer = t.lightOnSecondaryContainer,
            tertiary = t.lightTertiary,
            onTertiary = Color.White,
            tertiaryContainer = t.lightTertiaryContainer,
            onTertiaryContainer = Color(0xFF062632),
            background = t.lightBackground,
            onBackground = Color(0xFF17201A),
            surface = Color.White,
            onSurface = Color(0xFF17201A),
            surfaceVariant = t.lightSurfaceVariant,
            onSurfaceVariant = Color(0xFF445147),
            outline = t.lightOutline,
            error = OverdueRed,
            onError = Color.White,
            errorContainer = OverdueContainer,
            onErrorContainer = OnOverdueContainer
        )
    }

    if (dynamicPlantAccent == null) return scheme

    return if (darkTheme) {
        val softAccent = lerp(dynamicPlantAccent, Color.White, 0.42f)
        scheme.copy(
            primary = softAccent,
            primaryContainer = lerp(dynamicPlantAccent, Color.Black, 0.55f),
            secondary = lerp(scheme.secondary, softAccent, 0.3f)
        )
    } else {
        val balancedAccent = lerp(dynamicPlantAccent, scheme.primary, 0.25f)
        scheme.copy(
            primary = balancedAccent,
            primaryContainer = lerp(balancedAccent, Color.White, 0.80f),
            onPrimaryContainer = lerp(balancedAccent, Color.Black, 0.65f),
            secondary = lerp(balancedAccent, scheme.secondary, 0.45f)
        )
    }
}
