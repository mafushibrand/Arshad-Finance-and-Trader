package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.Context
import java.io.File
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudioReferenceAnalyzerTest {
  @Before
  @After
  fun clearFileProviderPaths() {
    // Robolectric creates a different cache directory for each test, with the same provider authority.
    val cache = ReflectionHelpers.getStaticField<MutableMap<*, *>>(FileProvider::class.java, "sCache")
    synchronized(cache) { cache.clear() }
  }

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

  @Test fun letterheadReferenceChoosesACompositionFromTheFooter() {
    val watermark = reference { canvas, paint ->
      canvas.drawRect(8f, 8f, 17f, 14f, paint)
      canvas.drawRect(0f, 117f, 80f, 120f, Paint().apply { color = Color.DKGRAY })
    }
    val blueFooter = reference { canvas, paint ->
      canvas.drawRect(8f, 8f, 17f, 14f, paint)
      canvas.drawRect(0f, 109f, 80f, 120f, paint)
    }
    try {
      assertEquals("letter-watermark", StudioReferenceAnalyzer.analyze(watermark).letterheadLayout)
      assertEquals("letter-blue-footer", StudioReferenceAnalyzer.analyze(blueFooter).letterheadLayout)
    } finally {
      watermark.recycle()
      blueFooter.recycle()
    }
  }

  @Test fun bilingualStudioKeepsEditableContactsInPreviewAndExports() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val output = File("build/reports/studio-qa").apply { mkdirs() }
    val cardTemplate = StudioVisitingCards.templates.first { it.layout == "growth-signal" }
    val letterheads = studioDocumentTemplates(StudioCanvasKind.LETTERHEAD).filter {
      it.layout in setOf("letter-watermark", "letter-blue-footer")
    }
    assertEquals(2, letterheads.size)
    val printKinds = listOf(StudioCanvasKind.INVOICE, StudioCanvasKind.QUOTATION, StudioCanvasKind.BILL)
    for (urdu in listOf(false, true)) {
      val letterSamples = letterheads.map { it.layout to listOf(studioTemplateSample(StudioCanvasKind.LETTERHEAD, it, urdu)) }
      val printSamples = printKinds.map { it.name.lowercase() to listOf(studioTemplateSample(it, studioDocumentTemplates(it).first(), urdu)) }
      val cardPages = studioCardSamplePages(cardTemplate, urdu)
      val language = if (urdu) "ur" else "en"
      assertEquals(if (urdu) "ترقی کے ماہر" else "Growth Strategist",
        cardPages.first().document.elements.first { it.id == "role" }.text)
      for ((name, pages) in letterSamples + printSamples + listOf("visiting" to cardPages)) {
        val card = name == "visiting"
        val first = pages.first()
        val elements = StudioCanvasDocument.fromJson(first.document.toJson()).elements.associateBy { it.id }
        val prefix = if (card) "" else "issuer-"
        val email = elements.getValue(prefix + "email")
        val website = elements.getValue(if (card) "website" else "issuer-web")
        val emailIcon = elements.getValue(prefix + "email-icon")
        val websiteIcon = elements.getValue(if (card) "website-icon" else "issuer-web-icon")
        assertEquals(StudioCardSample.email, email.text)
        assertEquals(StudioCardSample.website, website.text)
        assertEquals(if (urdu) StudioTextAnchor.RIGHT else StudioTextAnchor.LEFT, email.textAnchor)
        assertTrue(email.contactValue)
        assertEquals("card-email", emailIcon.text)
        assertEquals("card-web", websiteIcon.text)
        assertTrue("Contact rows should not overlap", email.y + email.height <= website.y)
        assertTrue("Icon centered within email row", emailIcon.y >= email.y && emailIcon.y + emailIcon.height <= email.y + email.height)
        assertTrue(if (urdu) email.x + email.width <= emailIcon.x else emailIcon.x + emailIcon.width <= email.x)
        val pngs = StudioRenderer.writeLayoutExport(context, pages, "QA", png = true, card = card, urdu = urdu)
        assertEquals(pages.size, pngs.size)
        pages.forEachIndexed { index, page ->
          val preview = StudioLayoutDrawing.draw(context, page, urdu)
          val exported = context.contentResolver.openInputStream(pngs[index])!!.use { BitmapFactory.decodeStream(it) }
          val printPage = Bitmap.createBitmap(preview.width, preview.height, Bitmap.Config.ARGB_8888)
          try {
            assertTrue("$name $language PNG page ${index + 1}", preview.sameAs(exported))
            StudioLayoutDrawing.drawOnPrintPage(context, Canvas(printPage), page, urdu, printPage.width, printPage.height)
            assertTrue("$name $language print drawing page ${index + 1}", preview.sameAs(printPage))
            val proof = File(output, "bilingual-$language-$name-${index + 1}.png")
            proof.outputStream().use { assertTrue(preview.compress(Bitmap.CompressFormat.PNG, 100, it)) }
          } finally {
            printPage.recycle()
            exported.recycle()
            preview.recycle()
          }
        }

      }
    }
  }

  @Test fun longLetterheadKeepsAllLinesAcrossA4Pages() {
    val body = (1..65).joinToString("\n") { "Line $it of the letter" }
    val pages = StudioLayouts.document(content(StudioCanvasKind.LETTERHEAD, body), StudioThemes.get("royal"), "editorial")
    assertTrue(pages.size >= 3)
    assertTrue(pages.all { it.document.pageWidth == 1240 && it.document.pageHeight == 1754 })
    assertEquals(body.lines(), pages.flatMap { page -> page.document.elements.first { it.id == "body" }.text.lines() })
  }

  @Test fun movesReachTheWrittenPngWithoutDetachingLiveBusinessFields() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val theme = StudioThemes.get("royal")
    fun card(name: String) = StudioLayouts.cards(name, "M. Arshad", "0300 1234567", "Retail & services",
      "", "", "Arshad Finance", theme, "right", false).first()
    val before = card("Original")
    val original = before.document.elements.first { it.id == "business-name" }
    val moved = original.moveBy(.025f, .06f)
    val edit = StudioLayoutEdits.update(before, "", moved, setOf("x", "y"))
    val applied = StudioLayoutEdits.apply(card("Updated"), edit)
    val name = applied.document.elements.first { it.id == original.id }
    assertEquals(moved.y, name.y, .0001f)
    assertEquals("Updated", name.text)
    val bitmap = StudioLayoutDrawing.draw(context, applied, false)
    try {
      val png = StudioRenderer.writeExport(context, listOf(bitmap), "StudioTest", png = true, card = true).single()
      val decoded = context.contentResolver.openInputStream(png)?.use { BitmapFactory.decodeStream(it) }
      try { assertTrue(bitmap.sameAs(decoded)) } finally { decoded?.recycle() }
    } finally { bitmap.recycle() }
  }

  @Test fun renderReviewSamplesFromTheShippingRenderer() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val output = File("build/reports/studio-qa").apply { mkdirs() }
    val theme = StudioThemes.get("royal")
    val cards = StudioLayouts.cards("ارشد فنانس اینڈ سروس سینٹر", "محمد ارشد",
      "0300 1234567\nhello@example.com\nLahore, Pakistan", "Wholesale & retail management",
      "", "", "Arshad Finance", theme, "right", false)
    val kinds = listOf(StudioCanvasKind.INVOICE to "editorial", StudioCanvasKind.QUOTATION to "bold",
      StudioCanvasKind.BILL to "minimal", StudioCanvasKind.LETTERHEAD to "right")
    val samples = cards.mapIndexed { index, page -> (if (index == 0) "card-front" else "card-back") to page } +
      kinds.map { (kind, style) ->
        val note = if (kind == StudioCanvasKind.LETTERHEAD) "Dear Customer,\n\nThank you for your recent enquiry. We look forward to working with you." else "Please reference this document when contacting us."
        kind.name.lowercase() to StudioLayouts.document(content(kind, note), theme, style).first()
      }
    for ((name, page) in samples) {
      val image = StudioLayoutDrawing.draw(context, page, false)
      try {
        File(output, "$name.png").outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
      } finally { image.recycle() }
    }
  }

  private fun content(kind: StudioCanvasKind, body: String): StudioDocumentContent {
    val items = listOf(StudioLine("Monthly service and stock support", "2", "3400"),
      StudioLine("Printed catalog", "3", "400"))
    val totals = StudioDocumentMath.calculate(items, 100.0, 5.0)
    return StudioDocumentContent(kind, "Arshad Finance", "0300 1234567 • Lahore, Pakistan", "", "AF-2026-001",
      "14 Dec 2026", "Customer\nSample Traders\nLahore, Pakistan", items, totals, 3000.0,
      StudioMath.due(totals.grandTotal, 3000.0), "14 days", body, "hello@example.com", "Rs", false)
  }

  private fun reference(draw: (Canvas, Paint) -> Unit): Bitmap =
    Bitmap.createBitmap(80, 120, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.WHITE)
      draw(Canvas(this), Paint().apply { color = Color.rgb(32, 108, 210) })
    }
}
