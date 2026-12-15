package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudioTemplateGalleryTest {
  @Test
  fun newStylesUseDistinctShapesAndRetainEditableFieldsForEveryDocument() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val output = File("build/reports/studio-qa").apply { mkdirs() }
    val styles = studioTemplates.filter { it.layout in listOf("frame", "blocks", "signature") }
    for (kind in StudioCanvasKind.entries) {
      val pages = styles.map { studioTemplateSample(kind, it, false) }
      assertEquals(3, pages.map { page ->
        page.document.elements.filter { it.kind == StudioElementKind.SHAPE }
          .map { listOf(it.x, it.y, it.width, it.height) }
      }.distinct().size)
      for ((index, page) in pages.withIndex()) {
        assertEquals(kind, page.document.kind)
        assertTrue(page.document.elements.any { it.text == "Aster & Co." && it.kind == StudioElementKind.TEXT })
        assertEquals(kind !in listOf(StudioCanvasKind.BUSINESS_CARD, StudioCanvasKind.LETTERHEAD), page.rows.isNotEmpty())
        val image = StudioLayoutDrawing.draw(context, page, false, maxSide = 760)
        try {
          File(output, "gallery-${kind.name.lowercase()}-${styles[index].layout}.png").outputStream().use {
            assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it))
          }
        } finally {
          image.recycle()
        }
      }
    }
  }
}
