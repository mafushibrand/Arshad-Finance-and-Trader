package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import kotlin.math.ceil
import kotlin.math.floor

internal object StudioLogoArtwork {
  const val SELECTION_ID = "logo-crop-selection"

  fun selection(): StudioElement = StudioElement(SELECTION_ID, StudioElementKind.SHAPE,
    x = .57f, y = .23f, width = .34f, height = .52f)

  fun extract(context: Context, page: StudioLayoutPage, region: StudioElement): String {
    val artwork = page.document.elements.first { it.id == REFERENCE_BACKGROUND && it.visible }
    val backdrop = page.copy(document = page.document.copy(backgroundColor = 0L, elements = listOf(artwork)))
    val bitmap = StudioLayoutDrawing.draw(context, backdrop, urdu = false, maxSide = 1800)
    try {
      val frame = region.normalized()
      val x = floor(frame.x * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
      val y = floor(frame.y * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
      val right = ceil((frame.x + frame.width) * bitmap.width).toInt().coerceIn(x + 1, bitmap.width)
      val bottom = ceil((frame.y + frame.height) * bitmap.height).toInt().coerceIn(y + 1, bitmap.height)
      val crop = Bitmap.createBitmap(bitmap, x, y, right - x, bottom - y)
      try {
        val file = File.createTempFile("logo-", ".png", File(context.filesDir, "studio-sample-images").apply { mkdirs() })
        try {
          file.outputStream().use { check(crop.compress(Bitmap.CompressFormat.PNG, 100, it)) }
          return Uri.fromFile(file).toString()
        } catch (error: Exception) {
          file.delete()
          throw error
        }
      } finally {
        if (crop !== bitmap) crop.recycle()
      }
    } finally {
      bitmap.recycle()
    }
  }

  fun apply(sheet: StudioLayoutPage, edits: String, region: StudioElement, assetUri: String, id: String): Pair<String, String> {
    val top = StudioLayoutEdits.apply(sheet, edits).document.elements.maxOfOrNull { it.zIndex } ?: 0
    val erase = region.copy(id = "eraser-logo-$id", zIndex = top + 1)
    val logo = region.copy(id = "logo-$id", kind = StudioElementKind.LOGO, assetUri = assetUri, zIndex = top + 2)
    val masked = StudioLayoutEdits.update(sheet, edits, erase, emptySet())
    return StudioLayoutEdits.update(sheet, masked, logo, emptySet()) to logo.id
  }
}
