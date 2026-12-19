package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudioRevisionTest {
  private val baseText = StudioElement("title", StudioElementKind.TEXT, "Invoice",
    x = .1f, y = .1f, width = .45f, height = .2f, color = 0xFF102040L)
  private val doc = StudioCanvasDocument(StudioCanvasKind.INVOICE, StudioCanvasSide.PAGE, 200, 300,
    0xFFFFFFFFL, listOf(baseText))
  private val page = StudioLayoutPage(doc)

  @Test fun erasingAndRecoloringCanBeUndoneOrRestored() {
    val tinted = StudioLayoutEdits.update(page, "", baseText.copy(color = 0xFF112233L), setOf("color"))
    val erased = StudioLayoutEdits.update(page, tinted, baseText.copy(visible = false), setOf("visible"))
    val undo = StudioEditTimeline().record("").record(tinted).undo(erased)!!
    assertTrue(StudioLayoutEdits.apply(page, undo.first).document.elements.single().visible)
    assertEquals(erased, undo.second.redo(undo.first)!!.first)
    val restore = StudioLayoutEdits.restoreColor(page, tinted, baseText)
    assertEquals(baseText.color, StudioLayoutEdits.apply(page, restore).document.elements.single().color)
  }

  @Test fun oldImportedRecordsAreKeptAsIndependentVersions() {
    val old = JSONObject().put("name", "Scanned quotation")
      .put("rebuiltReferences", JSONObject().put("QUOTATION-import-0", "design-123.json"))
    val latest = StudioSavedRevisions.save(JSONObject().put("name", "Revised quotation"), old.toString(), 20L)
    val next = StudioSavedRevisions.save(JSONObject().put("name", "Final quotation"), latest.toString(), 30L)
    val history = StudioSavedRevisions.revisions(next.toString()).map(::JSONObject)
    assertEquals(listOf("Revised quotation", "Scanned quotation"), history.map { it.getString("name") })
    assertEquals("design-123.json", history.last().getJSONObject("rebuiltReferences").getString("QUOTATION-import-0"))
    assertFalse(history.first().has("revisions"))
  }

  @Test fun artworkEraserKeepsOtherPixelsAndCanBeRestored() {
    val app = ApplicationProvider.getApplicationContext<Context>()
    val file = File.createTempFile("artwork-", ".png", app.cacheDir)
    val source = Bitmap.createBitmap(200, 300, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
    file.outputStream().use { source.compress(Bitmap.CompressFormat.PNG, 100, it) }
    source.recycle()
    val artwork = StudioElement(REFERENCE_BACKGROUND, StudioElementKind.IMAGE, assetUri = Uri.fromFile(file).toString(),
      x = 0f, y = 0f, width = 1f, height = 1f)
    val eraser = StudioElement("eraser-test", StudioElementKind.SHAPE, x = .1f, y = .1f, width = .4f, height = .3f)
    val original = StudioLayoutPage(doc.copy(elements = listOf(artwork, eraser)))
    val cut = StudioLayoutDrawing.draw(app, original, false, branded = false)
    val restored = StudioLayoutDrawing.draw(app, original.copy(document = original.document.update(eraser.copy(visible = false))), false, branded = false)
    try {
      assertEquals(Color.WHITE, cut.getPixel(35, 52))
      assertEquals(Color.BLUE, cut.getPixel(190, 290))
      assertEquals(Color.BLUE, restored.getPixel(35, 52))
    } finally {
      cut.recycle()
      restored.recycle()
      file.delete()
    }
  }
}
