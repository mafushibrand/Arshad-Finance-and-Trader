package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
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
class StudioLogoArtworkTest {
  @Test fun importedLogoCanBeSeparatedTintedMovedAndRestored() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val source = File.createTempFile("reference-", ".png", context.cacheDir)
    val original = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.WHITE)
      for (y in 20 until 60) for (x in 100 until 150) setPixel(x, y, Color.BLACK)
    }
    source.outputStream().use { original.compress(Bitmap.CompressFormat.PNG, 100, it) }
    original.recycle()
    val background = StudioElement(REFERENCE_BACKGROUND, StudioElementKind.IMAGE,
      assetUri = Uri.fromFile(source).toString(), x = 0f, y = 0f, width = 1f, height = 1f)
    val page = StudioLayoutPage(StudioCanvasDocument(StudioCanvasKind.BUSINESS_CARD, StudioCanvasSide.FRONT,
      200, 100, 0xFFFFFFFFL, listOf(background)))
    val region = StudioLogoArtwork.selection().copy(x = .5f, y = .2f, width = .25f, height = .4f)
    val crop = StudioLogoArtwork.extract(context, page, region)
    try {
      val (extracted, id) = StudioLogoArtwork.apply(page, "", region, crop, "test")
      val logo = StudioLayoutEdits.apply(page, extracted).document.elements.first { it.id == id }
      assertEquals(StudioElementKind.LOGO, logo.kind)
      val tinted = StudioLayoutEdits.update(page, extracted,
        logo.copy(x = .1f, assetTint = 0xFFFF0000L), setOf("x", "assetTint"))
      val applied = StudioLayoutEdits.apply(page, tinted)
      val frame = StudioLayoutDrawing.draw(context, applied, false)
      try {
        assertEquals(Color.WHITE, frame.getPixel(120, 38))
        assertEquals(Color.RED, frame.getPixel(38, 38))
      } finally { frame.recycle() }
      val restore = StudioLayoutEdits.update(page, tinted,
        applied.document.elements.first { it.id == id }.copy(assetTint = null), setOf("assetTint"))
      val result = StudioLayoutDrawing.draw(context, StudioLayoutEdits.apply(page, restore), false)
      try { assertEquals(Color.BLACK, result.getPixel(38, 38)) } finally { result.recycle() }
      val undo = StudioEditTimeline().record("").undo(extracted)!!.first
      val restoredArtwork = StudioLayoutDrawing.draw(context, StudioLayoutEdits.apply(page, undo), false)
      try { assertEquals(Color.BLACK, restoredArtwork.getPixel(120, 38)) } finally { restoredArtwork.recycle() }
    } finally {
      source.delete()
      File(requireNotNull(Uri.parse(crop).path)).delete()
    }
  }
}
