package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AppThemePalettes
import com.example.ui.theme.readableThemeAccent
import com.example.ui.theme.themeContrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppThemePalettesTest {
  @Test fun namedColorPalettesAreStable() {
    listOf("default","pakistan","eid","ramadan","milad","awareness","ocean","royal","sunrise").forEach {
      assertEquals(it,AppThemePalettes.get(it).id)
    }
  }
  @Test fun invalidPaletteFallsBackToDefault() {
    assertEquals("default",AppThemePalettes.get("unknown").id)
    assertEquals("default",AppThemePalettes.get("custom:not-hex").id)
  }
  @Test fun customPaletteKeepsSelectedHex() {
    assertEquals("custom:086B4D",AppThemePalettes.get("custom:086B4D").id)
  }
  @Test fun lightCustomAccentIsReadableOnWhiteAndWarmSurfaces() {
    val surfaces = listOf(Color.White, Color(0xFFF5F7F2), Color(0xFFECE4F7))
    val result = readableThemeAccent(Color(0xFFFFF5CD), surfaces)
    surfaces.forEach { assertTrue(themeContrast(result, it) >= 4.49f) }
    assertEquals(Color(0xFF086B4D), readableThemeAccent(Color(0xFF086B4D), surfaces))
  }
}
