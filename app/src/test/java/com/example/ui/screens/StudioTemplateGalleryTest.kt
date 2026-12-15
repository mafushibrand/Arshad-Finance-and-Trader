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
  fun twentyVisitingCardsRenderBothEditableSidesWithSampleDetails() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val output = File("build/reports/studio-qa").apply { mkdirs() }
    val cards = StudioVisitingCards.templates
    assertEquals(20, cards.map(StudioTemplate::layout).distinct().size)
    val compositions = cards.map { template ->
      val pages = studioCardSamplePages(template, false)
      assertEquals(listOf(StudioCanvasSide.FRONT, StudioCanvasSide.BACK), pages.map { it.document.side })
      assertTrue(pages.first().document.elements.any { it.id == "business-name" && it.text == StudioCardSample.name })
      val front = pages.first().document.elements.associateBy { it.id }
      val back = pages.last().document.elements.associateBy { it.id }
      assertEquals(StudioCardSample.owner, front.getValue("owner").text)
      assertEquals(StudioCardSample.role, front.getValue("role").text)
      assertEquals(StudioCardSample.phone, front.getValue("phone").text)
      assertEquals(StudioCardSample.website, front.getValue("website").text)
      assertEquals(StudioCardSample.email, front.getValue("email").text)
      assertEquals(StudioCardSample.website, back.getValue("back-website").text)
      assertEquals(4, back.values.count { it.id.startsWith("service-") && it.kind == StudioElementKind.TEXT })
      assertTrue(back.getValue("back-name").centered)
      assertTrue(StudioCanvasDocument.fromJson(pages.last().document.toJson()).elements.first { it.id == "back-name" }.centered)
      assertTrue(pages.last().document.elements.any { it.kind == StudioElementKind.QR })
      pages.forEach { page ->
        val bitmap = StudioLayoutDrawing.draw(context, page, false, maxSide = 640)
        try {
          File(output, "visiting-${template.layout}-${page.document.side.name.lowercase()}.png").outputStream().use {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
          }
        } finally { bitmap.recycle() }
      }
      pages.map { it.document.toJson() }
    }
    assertEquals(20, compositions.distinct().size)
  }

  @Test
  fun backgroundOverridesRoundTripWithExistingEditsAndResetToOriginal() {
    val card = studioCardSamplePages(StudioVisitingCards.templates.first(), false).first()
    val title = card.document.elements.first { it.id == "business-name" }.copy(text = "Updated contact")
    val edited = StudioLayoutEdits.update(card, "", title, setOf("text"))
    val withBackground = StudioLayoutEdits.backgroundColor(edited, 0xFFDCEAFF)
    val result = StudioLayoutEdits.apply(card, StudioLayoutEdits.reflow(withBackground))
    assertEquals(0xFFDCEAFF, result.document.backgroundColor)
    assertEquals("Updated contact", result.document.elements.first { it.id == title.id }.text)
    val reset = StudioLayoutEdits.apply(card, StudioLayoutEdits.backgroundColor(withBackground, null))
    assertEquals(card.document.backgroundColor, reset.document.backgroundColor)
  }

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
        val expected = if (kind == StudioCanvasKind.BUSINESS_CARD) StudioCardSample.name else StudioCardSample.documentName
        assertTrue(page.document.elements.any { it.text == expected && it.kind == StudioElementKind.TEXT })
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
