package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudioReferenceAnalyzerTest {
  @Test fun portraitReferencesUsePlacementAndColor() {
    val header = reference { canvas, paint -> canvas.drawRect(0f, 0f, 80f, 36f, paint) }
    val sidebar = reference { canvas, paint -> canvas.drawRect(0f, 0f, 20f, 120f, paint) }
    try {
      val headerStyle = StudioReferenceAnalyzer.analyze(header)
      val sidebarStyle = StudioReferenceAnalyzer.analyze(sidebar)
      assertEquals("bold", headerStyle.layout)
      assertEquals("split", sidebarStyle.layout)
      assertEquals("royal", sidebarStyle.themeId)
      assertNotEquals(0, sidebarStyle.primary)
      assertNotEquals(StudioThemes.get("royal").start, sidebarStyle.primary)
    } finally {
      header.recycle()
      sidebar.recycle()
    }
  }

  private fun reference(draw: (Canvas, Paint) -> Unit): Bitmap =
    Bitmap.createBitmap(80, 120, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.WHITE)
      draw(Canvas(this), Paint().apply { color = Color.rgb(32, 108, 210) })
    }
}
