package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudioReferenceRebuildTest {
  @Test fun recognizedInkIsClearedAndCoordinatesStayEditable() {
    val bitmap = Bitmap.createBitmap(240, 144, Bitmap.Config.ARGB_8888)
    try {
      bitmap.eraseColor(Color.WHITE)
      for (y in 48..59) for (x in 30..100) bitmap.setPixel(x, y, Color.BLACK)
      for (y in 0..143) for (x in 160..239) bitmap.setPixel(x, y, Color.BLUE)
      val text = StudioReferenceImport.reconstruct(bitmap, listOf(ReferenceText("Old company", Rect(28, 45, 102, 62)))).single()
      assertEquals(Color.WHITE, bitmap.getPixel(45, 52))
      assertEquals(Color.BLUE, bitmap.getPixel(220, 52))
      val page = StudioLayoutPage(StudioCanvasDocument(StudioCanvasKind.BUSINESS_CARD, StudioCanvasSide.FRONT,
        240, 144, 0xFFFFFFFFL, listOf(text)))
      val edit = StudioLayoutEdits.update(page, "", text.copy(text = "New company"), setOf("text"))
      assertEquals("New company", StudioLayoutEdits.apply(page, edit).document.elements.single().text)
    } finally {
      bitmap.recycle()
    }
  }

  @Test fun previewReducesBitmapSizeWithoutMovingArtwork() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val block = StudioElement("block", StudioElementKind.SHAPE, x = .5f, y = 0f, width = .5f, height = 1f, color = 0xFF224466L)
    val page = StudioLayoutPage(StudioCanvasDocument(StudioCanvasKind.INVOICE, StudioCanvasSide.PAGE,
      1200, 1600, 0xFFFFFFFFL, listOf(block)))
    val full = StudioLayoutDrawing.draw(context, page, false)
    val preview = StudioLayoutDrawing.draw(context, page, false, maxSide = 800)
    try {
      assertEquals(600, preview.width)
      assertEquals(800, preview.height)
      assertEquals(full.getPixel(900, 800), preview.getPixel(450, 400))
    } finally {
      full.recycle()
      preview.recycle()
    }
  }
}
