package com.status.lightpdfreader.ui.theme

import androidx.compose.ui.graphics.Color
import com.status.lightpdfreader.data.ReaderOrientation
import org.junit.Assert.assertEquals
import org.junit.Test

class AppThemeTest {
    @Test
    fun themeHueIsNormalized() {
        assertEquals(0f, normalizeThemeHue(360f))
        assertEquals(350f, normalizeThemeHue(-10f))
        assertEquals(DEFAULT_THEME_HUE, normalizeThemeHue(Float.NaN))
    }

    @Test
    fun legacyThemeColorsMigrateToHue() {
        assertEquals(351f, legacyThemeHue("coral"))
        assertEquals(158f, legacyThemeHue("mint"))
        assertEquals(DEFAULT_THEME_HUE, legacyThemeHue("unknown"))
        assertEquals(DEFAULT_THEME_HUE, legacyThemeHue(null))
    }

    @Test
    fun darkModeKeysRoundTripAndDefaultToSystem() {
        DarkMode.entries.forEach { mode ->
            assertEquals(mode, DarkMode.fromKey(mode.key))
        }
        assertEquals(DarkMode.SYSTEM, DarkMode.fromKey("unknown"))
    }

    @Test
    fun readerOrientationKeysRoundTripAndDefaultToSystem() {
        ReaderOrientation.entries.forEach { mode ->
            assertEquals(mode, ReaderOrientation.fromKey(mode.key))
        }
        assertEquals(ReaderOrientation.SYSTEM, ReaderOrientation.fromKey("unknown"))
    }

    @Test
    fun brightThemeUsesDarkSelectionText() {
        assertEquals(Color(0xFF17120A), contentColorFor(Color(0xFFF5C518)))
    }

    @Test
    fun darkThemeUsesWhiteSelectionText() {
        assertEquals(Color.White, contentColorFor(Color(0xFF006A9E)))
    }
}
