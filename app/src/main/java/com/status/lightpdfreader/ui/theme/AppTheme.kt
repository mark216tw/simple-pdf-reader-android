package com.status.lightpdfreader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

enum class AppThemeColor(
    val key: String,
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color,
) {
    CORAL(
        "coral", Color(0xFFC63C50), Color(0xFFFFDADD), Color(0xFF3F0712),
        Color(0xFFFFB2BC), Color(0xFF8D2636), Color(0xFFFFDADD),
    ),
    ORANGE(
        "orange", Color(0xFFB94A00), Color(0xFFFFDCC8), Color(0xFF3A1100),
        Color(0xFFFFB68A), Color(0xFF833600), Color(0xFFFFDCC8),
    ),
    SUNFLOWER(
        "sunflower", Color(0xFFF5C518), Color(0xFFFFEFB0), Color(0xFF2B2400),
        Color(0xFFE9C349), Color(0xFF5A4700), Color(0xFFFFEFB0),
    ),
    MINT(
        "mint", Color(0xFF087A55), Color(0xFFBCF1D7), Color(0xFF002116),
        Color(0xFF6FD7AD), Color(0xFF00513A), Color(0xFFBCF1D7),
    ),
    SKY(
        "sky", Color(0xFF006A9E), Color(0xFFCBE6FF), Color(0xFF001E2F),
        Color(0xFF8DCDFF), Color(0xFF004C73), Color(0xFFCBE6FF),
    ),
    GRAPE(
        "grape", Color(0xFF6F3CC3), Color(0xFFEBDDFF), Color(0xFF26005C),
        Color(0xFFD2BBFF), Color(0xFF51259D), Color(0xFFEBDDFF),
    );

    companion object {
        fun fromKey(key: String?): AppThemeColor = entries.firstOrNull { it.key == key } ?: SKY
    }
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
    val themeColor: AppThemeColor = AppThemeColor.SKY,
    val darkMode: DarkMode = DarkMode.SYSTEM,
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
    val palette = appearance.themeColor
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.darkPrimary,
            onPrimary = contentColorFor(palette.darkPrimary),
            primaryContainer = palette.darkContainer,
            onPrimaryContainer = palette.darkOnContainer,
            secondary = palette.darkPrimary,
            onSecondary = contentColorFor(palette.darkPrimary),
            secondaryContainer = palette.darkContainer,
            onSecondaryContainer = palette.darkOnContainer,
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
            primary = palette.lightPrimary,
            onPrimary = contentColorFor(palette.lightPrimary),
            primaryContainer = palette.lightContainer,
            onPrimaryContainer = palette.lightOnContainer,
            secondary = palette.lightPrimary,
            onSecondary = contentColorFor(palette.lightPrimary),
            secondaryContainer = palette.lightContainer,
            onSecondaryContainer = palette.lightOnContainer,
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
