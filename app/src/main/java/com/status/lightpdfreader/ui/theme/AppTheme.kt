package com.status.lightpdfreader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

const val DEFAULT_THEME_HUE = 201f
val PRESET_THEME_HUES = listOf(201f, 351f, 24f, 47f, 158f, 265f, 320f)

fun normalizeThemeHue(hue: Float?): Float {
    if (hue == null || !hue.isFinite()) return DEFAULT_THEME_HUE
    return ((hue % 360f) + 360f) % 360f
}

fun legacyThemeHue(key: String?): Float = when (key) {
    "coral" -> 351f
    "orange" -> 24f
    "sunflower" -> 47f
    "mint" -> 158f
    "grape" -> 265f
    else -> DEFAULT_THEME_HUE
}

enum class DarkMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): DarkMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class UserAppearance(
    val themeHue: Float = DEFAULT_THEME_HUE,
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val useDynamicColor: Boolean = false,
)

@Composable
fun LightPdfReaderTheme(
    appearance: UserAppearance,
    content: @Composable (isDark: Boolean) -> Unit,
) {
    val isDark = when (appearance.darkMode) {
        DarkMode.SYSTEM -> isSystemInDarkTheme()
        DarkMode.LIGHT -> false
        DarkMode.DARK -> true
    }
    val context = LocalContext.current
    val hue = normalizeThemeHue(appearance.themeHue)
    val lightPrimary = Color.hsv(hue, saturation = 0.78f, value = 0.62f)
    val lightContainer = Color.hsv(hue, saturation = 0.22f, value = 0.96f)
    val darkPrimary = Color.hsv(hue, saturation = 0.48f, value = 0.94f)
    val darkContainer = Color.hsv(hue, saturation = 0.68f, value = 0.34f)
    val colorScheme = if (appearance.useDynamicColor) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (isDark) {
        darkColorScheme(
            primary = darkPrimary,
            onPrimary = contentColorFor(darkPrimary),
            primaryContainer = darkContainer,
            onPrimaryContainer = contentColorFor(darkContainer),
            secondary = darkPrimary,
            onSecondary = contentColorFor(darkPrimary),
            secondaryContainer = darkContainer,
            onSecondaryContainer = contentColorFor(darkContainer),
            background = Color(0xFF111416),
            onBackground = Color(0xFFE2E2E5),
            surface = Color(0xFF111416),
            onSurface = Color(0xFFE2E2E5),
            surfaceVariant = Color(0xFF292D30),
            onSurfaceVariant = Color(0xFFC5C7CA),
            outline = Color(0xFF8F9194),
        )
    } else {
        lightColorScheme(
            primary = lightPrimary,
            onPrimary = contentColorFor(lightPrimary),
            primaryContainer = lightContainer,
            onPrimaryContainer = contentColorFor(lightContainer),
            secondary = lightPrimary,
            onSecondary = contentColorFor(lightPrimary),
            secondaryContainer = lightContainer,
            onSecondaryContainer = contentColorFor(lightContainer),
            background = Color(0xFFFFFBFF),
            onBackground = Color(0xFF1B1B1F),
            surface = Color(0xFFFFFBFF),
            onSurface = Color(0xFF1B1B1F),
            surfaceVariant = Color(0xFFECEFF1),
            onSurfaceVariant = Color(0xFF44474A),
            outline = Color(0xFF74777A),
        )
    }

    MaterialTheme(colorScheme = colorScheme) {
        content(isDark)
    }
}

fun contentColorFor(background: Color): Color =
    if (background.luminance() > 0.48f) Color(0xFF17120A) else Color.White
