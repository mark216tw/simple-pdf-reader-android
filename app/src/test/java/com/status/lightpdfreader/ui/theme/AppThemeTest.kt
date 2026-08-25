package com.status.lightpdfreader.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class AppThemeTest {
    @Test
    fun themeColorKeysRoundTrip() {
        AppThemeColor.entries.forEach { color ->
            assertEquals(color, AppThemeColor.fromKey(color.key))
        }
    }

    @Test
    fun unknownThemeColorFallsBackToSky() {
        assertEquals(AppThemeColor.SKY, AppThemeColor.fromKey("unknown"))
        assertEquals(AppThemeColor.SKY, AppThemeColor.fromKey(null))
    }

    @Test
    fun darkModeKeysRoundTripAndDefaultToSystem() {
        DarkMode.entries.forEach { mode ->
            assertEquals(mode, DarkMode.fromKey(mode.key))
        }
        assertEquals(DarkMode.SYSTEM, DarkMode.fromKey("unknown"))
    }

    @Test
    fun brightThemeUsesDarkSelectionText() {
        assertEquals(Color(0xFF17120A), contentColorFor(AppThemeColor.SUNFLOWER.lightPrimary))
    }

    @Test
    fun darkThemeUsesWhiteSelectionText() {
        assertEquals(Color.White, contentColorFor(AppThemeColor.SKY.lightPrimary))
    }
}
