package com.example

import com.example.ui.theme.AppThemePalettes
import org.junit.Assert.assertEquals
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
}
