package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

internal object StudioDocumentBrandingSpec {
  const val HEADER_TEXT_LEFT = 70
  const val HEADER_TEXT_WIDTH = 850
  const val LOGO_LEFT = 960
  const val LOGO_TOP = 55
  const val LOGO_WIDTH = 170
  const val LOGO_HEIGHT = 170
  const val CUSTOMER_CARD_HEIGHT = 145
  fun headerTextRight() = HEADER_TEXT_LEFT + HEADER_TEXT_WIDTH
  fun logoRight() = LOGO_LEFT + LOGO_WIDTH
  fun headerTextClearsLogo() = headerTextRight() < LOGO_LEFT
}

internal object StudioDocumentTableSpec {
  const val NUMBER_WIDTH = 52
  const val DESCRIPTION_WIDTH = 408
  const val QUANTITY_WIDTH = 130
  const val RATE_WIDTH = 220
  const val TOTAL_WIDTH = 250
  const val CONTENT_WIDTH = 1060
  fun columnWidthsSum() = NUMBER_WIDTH + DESCRIPTION_WIDTH + QUANTITY_WIDTH + RATE_WIDTH + TOTAL_WIDTH
}

internal object StudioDocumentPdfSpec {
  const val PAGE_WIDTH_POINTS = 595
  const val PAGE_HEIGHT_POINTS = 842

  fun sourcePageHeight(bitmapWidth: Int): Int {
    require(bitmapWidth > 0)
    return kotlin.math.ceil(PAGE_HEIGHT_POINTS.toDouble() * bitmapWidth / PAGE_WIDTH_POINTS).toInt()
  }

  fun pageRanges(bitmapWidth: Int, contentHeight: Int, safeBreaks: List<Int>): List<Pair<Int, Int>> {
    require(contentHeight > 0)
    val maxHeight = sourcePageHeight(bitmapWidth)
    val totalHeight = contentHeight
    val ranges = mutableListOf<Pair<Int, Int>>()
    var top = 0
    while (top < totalHeight) {
      val hardBottom = minOf(totalHeight, top + maxHeight)
      val safeBottom = if (hardBottom == totalHeight) totalHeight
        else safeBreaks.filter { it > top && it <= hardBottom }.maxOrNull() ?: hardBottom
      ranges.add(top to safeBottom)
      top = safeBottom
    }
    return ranges
  }

  fun pageCount(bitmapWidth: Int, contentHeight: Int): Int =
    pageRanges(bitmapWidth, contentHeight, emptyList()).size
}

internal object LetterheadPageSpec {
  const val PDF_WIDTH_POINTS = 595
  const val PDF_HEIGHT_POINTS = 842
  const val BODY_MAX_LINES = 20
}

internal object StudioRenderer {
  fun writeExport(context: Context, pages: List<Bitmap>, name: String, png: Boolean, card: Boolean): ArrayList<Uri> {
    val dir = File(context.cacheDir, "business-studio").apply { mkdirs() }
    val exportName = name + "_" + java.util.UUID.randomUUID()
    val files = if (png) {
      pages.mapIndexed { index, bitmap ->
        File(dir, "${exportName}_${index + 1}.png").also { file ->
          file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        }
      }
    } else {
      val width = if (card) 252 else StudioDocumentPdfSpec.PAGE_WIDTH_POINTS
      val height = if (card) 144 else StudioDocumentPdfSpec.PAGE_HEIGHT_POINTS
      val pdf = PdfDocument()
      val file = File(dir, "$exportName.pdf")
      try {
        val filter = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        pages.forEachIndexed { index, bitmap ->
          val page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, index + 1).create())
          page.canvas.drawBitmap(bitmap, null, Rect(0, 0, width, height), filter)
          pdf.finishPage(page)
        }
        file.outputStream().use { pdf.writeTo(it) }
      } finally {
        pdf.close()
      }
      listOf(file)
    }
    return ArrayList(files.map { FileProvider.getUriForFile(context, context.packageName + ".fileprovider", it) })
  }

  fun writeLayoutExport(context: Context, pages: List<StudioLayoutPage>, name: String, png: Boolean, card: Boolean, urdu: Boolean): ArrayList<Uri> {
    val dir = File(context.cacheDir, "business-studio").apply { mkdirs() }
    val prefix = name + "_" + java.util.UUID.randomUUID()
    val files = if (png) pages.mapIndexed { index, layout ->
      val bitmap = StudioLayoutDrawing.draw(context, layout, urdu)
      try {
        File(dir, "${prefix}_${index + 1}.png").also { file ->
          file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        }
      } finally { bitmap.recycle() }
    } else {
      val width = if (card) 252 else StudioDocumentPdfSpec.PAGE_WIDTH_POINTS
      val height = if (card) 144 else StudioDocumentPdfSpec.PAGE_HEIGHT_POINTS
      val file = File(dir, "$prefix.pdf")
      val pdf = PdfDocument()
      try {
        pages.forEachIndexed { index, layout ->
          val doc = layout.document
          val page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, index + 1).create())
          val scale = minOf(width.toFloat() / doc.pageWidth, height.toFloat() / doc.pageHeight)
          val canvas = page.canvas
          canvas.drawColor(android.graphics.Color.WHITE)
          canvas.save()
          canvas.translate((width - doc.pageWidth * scale) / 2f, (height - doc.pageHeight * scale) / 2f)
          canvas.scale(scale, scale)
          canvas.clipRect(0, 0, doc.pageWidth, doc.pageHeight)
          StudioLayoutDrawing.drawInto(context, canvas, layout, urdu)
          canvas.restore()
          pdf.finishPage(page)
        }
        file.outputStream().use { pdf.writeTo(it) }
      } finally { pdf.close() }
      listOf(file)
    }
    return ArrayList(files.map { FileProvider.getUriForFile(context, context.packageName + ".fileprovider", it) })
  }

  fun shareExport(context: Context, uris: ArrayList<Uri>, png: Boolean, caption: String) {
    val intent = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
      type = if (png) "image/png" else "application/pdf"
      if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris.first())
      else putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
      putExtra(Intent.EXTRA_TEXT, caption)
      clipData = android.content.ClipData.newUri(context.contentResolver, caption, uris.first()).apply {
        uris.drop(1).forEach { addItem(android.content.ClipData.Item(it)) }
      }
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, null))
  }
}
