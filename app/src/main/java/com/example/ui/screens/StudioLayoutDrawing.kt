package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.util.DocumentBranding
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

internal const val STUDIO_BACKGROUND_IMAGE = "studio-background-image"

/** The editor, PNG and PDF all use the same page drawing. */
internal object StudioLayoutDrawing {
  fun draw(context: Context, page: StudioLayoutPage, urdu: Boolean, maxSide: Int = Int.MAX_VALUE, branded: Boolean = true): Bitmap {
    val doc = page.document
    val scale = minOf(1f, maxSide.toFloat() / maxOf(doc.pageWidth, doc.pageHeight))
    val bitmap = Bitmap.createBitmap((doc.pageWidth * scale).toInt().coerceAtLeast(1), (doc.pageHeight * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(scale, scale)
    if (branded) drawBranded(context, canvas, page, urdu) else drawInto(context, canvas, page, urdu)
    return bitmap
  }

  fun drawOnPrintPage(
    context: Context, canvas: Canvas, page: StudioLayoutPage, urdu: Boolean, width: Int, height: Int
  ) {
    val doc = page.document
    val scale = minOf(width.toFloat() / doc.pageWidth, height.toFloat() / doc.pageHeight)
    canvas.drawColor(Color.WHITE)
    val saved = canvas.save()
    canvas.translate((width - doc.pageWidth * scale) / 2f, (height - doc.pageHeight * scale) / 2f)
    canvas.scale(scale, scale)
    canvas.clipRect(0, 0, doc.pageWidth, doc.pageHeight)
    drawBranded(context, canvas, page, urdu)
    canvas.restoreToCount(saved)
  }

  private fun drawBranded(context: Context, canvas: Canvas, page: StudioLayoutPage, urdu: Boolean) {
    canvas.drawColor(Color.WHITE)
    val doc = page.document
    DocumentBranding.frame(canvas, doc.pageWidth.toFloat(), doc.pageHeight.toFloat()) {
      drawInto(context, it, page, urdu)
    }
  }

  fun drawInto(context: Context, canvas: Canvas, page: StudioLayoutPage, urdu: Boolean) {
    val doc = page.document
    canvas.drawColor(doc.backgroundColor.toInt())
    val artworkErasers = doc.elements.filter { it.visible && it.id.startsWith("eraser-") }
    doc.elements.filter { it.visible && !it.id.startsWith("eraser-") }.sortedBy { it.zIndex }.forEach { item ->
      val width = doc.pageWidth * item.width
      val height = doc.pageHeight * item.height
      val saved = canvas.save()
      if (item.id == REFERENCE_BACKGROUND) artworkErasers.forEach { eraser ->
        val left = doc.pageWidth * eraser.x
        val top = doc.pageHeight * eraser.y
        val right = left + doc.pageWidth * eraser.width
        val bottom = top + doc.pageHeight * eraser.height
        val path = android.graphics.Path().apply {
          addRect(left, top, right, bottom, android.graphics.Path.Direction.CW)
          transform(android.graphics.Matrix().apply { setRotate(eraser.rotation, (left + right) / 2f, (top + bottom) / 2f) })
        }
        @Suppress("DEPRECATION")
        canvas.clipPath(path, android.graphics.Region.Op.DIFFERENCE)
      }
      canvas.translate(doc.pageWidth * item.x, doc.pageHeight * item.y)
      canvas.rotate(item.rotation, width / 2f, height / 2f)
      canvas.clipRect(0f, 0f, width, height)
      when (item.kind) {
        StudioElementKind.SHAPE -> shape(canvas, item.text, width, height, item.color.toInt())
        StudioElementKind.LOGO, StudioElementKind.IMAGE -> image(context, canvas, item.assetUri, width, height, item.assetTint, item.id == STUDIO_BACKGROUND_IMAGE)
        StudioElementKind.QR -> qr(canvas, item.text, width, height)
        StudioElementKind.TABLE -> table(canvas, page.rows, width, height, item.color.toInt(), doc.pageWidth, urdu)
        else -> {
          val font = font(item.fontSize, doc.pageWidth, item.color.toInt(), item.bold)
          val fitted = fit(item.text, font, width.toInt().coerceAtLeast(1), height.toInt(), urdu, item.centered,
            item.textAnchor, item.contactValue)
          if (item.contactValue) canvas.translate(0f, ((height - fitted.height) / 2f).coerceAtLeast(0f))
          fitted.draw(canvas)
        }
      }
      canvas.restoreToCount(saved)
    }
  }

  private fun shape(canvas: Canvas, form: String, width: Float, height: Float, color: Int) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    when (form) {
      "ellipse" -> canvas.drawOval(0f, 0f, width, height, paint)
      "card-medallion" -> {
        paint.shader = android.graphics.LinearGradient(0f, 0f, width, height, intArrayOf(
          blendCardColor(color, Color.WHITE, .36f), color, blendCardColor(color, Color.BLACK, .26f)
        ), null, android.graphics.Shader.TileMode.CLAMP)
        canvas.drawOval(0f, 0f, width, height, paint)
      }
      "card-network" -> {
        for (row in 0..19) for (column in 0..23) {
          val x = (column + .5f) / 24f
          val y = (row + .5f) / 20f
          val distance = (x - .56f) * (x - .56f) + (y - .51f) * (y - .51f)
          if (distance < .21f && (column + row * 3) % 7 != 0) {
            paint.alpha = (Color.alpha(color) * (1f - distance * 3f)).toInt()
            canvas.drawCircle(x * width, y * height, width * .009f, paint)
          }
        }
      }
      "card-lock", "card-phone", "card-web", "card-email", "card-shield", "card-gear", "card-speed", "card-support", "card-pin", "card-sparkle" ->
        cardIcon(canvas, form, width, height, paint)
      "rounded" -> canvas.drawRoundRect(0f, 0f, width, height, height * .25f, height * .25f, paint)
      "triangle-left", "triangle-right", "chevron-left", "chevron-right", "wave-left", "wave-right", "wave-bottom" -> {
        val mirrored = form.endsWith("-right") && !form.startsWith("chevron") || form == "chevron-left"
        val saved = canvas.save()
        if (mirrored) {
          canvas.translate(width, 0f)
          canvas.scale(-1f, 1f)
        }
        val path = Path().apply {
          when {
            form.startsWith("triangle") -> { moveTo(0f, 0f); lineTo(width, height); lineTo(0f, height) }
            form.startsWith("chevron") -> { moveTo(0f, 0f); lineTo(width * .52f, 0f); lineTo(width, height / 2); lineTo(width * .52f, height); lineTo(0f, height) }
            form == "wave-bottom" -> {
              moveTo(0f, height); lineTo(0f, height * .5f)
              cubicTo(width * .36f, -height * .75f, width * .60f, height * 1.12f, width, 0f)
              lineTo(width, height)
            }
            else -> {
              moveTo(0f, 0f); lineTo(width, 0f)
              cubicTo(width * .16f, height * .24f, width * 1.15f, height * .65f, width * .69f, height)
              lineTo(0f, height)
            }
          }
          close()
        }
        canvas.drawPath(path, paint)
        canvas.restoreToCount(saved)
      }
      else -> canvas.drawColor(color)
    }
  }

  private fun blendCardColor(a: Int, b: Int, fraction: Float): Int {
    fun mix(x: Int, y: Int) = (x + (y - x) * fraction).toInt()
    return Color.rgb(mix(Color.red(a), Color.red(b)), mix(Color.green(a), Color.green(b)),
      mix(Color.blue(a), Color.blue(b)))
  }

  private fun cardIcon(canvas: Canvas, form: String, width: Float, height: Float, paint: Paint) {
    val saved = canvas.save()
    val size = minOf(width, height)
    canvas.translate((width - size) / 2f, (height - size) / 2f)
    canvas.scale(size / 24f, size / 24f)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1.55f
    paint.strokeCap = Paint.Cap.ROUND
    paint.strokeJoin = Paint.Join.ROUND
    fun path(block: Path.() -> Unit) = canvas.drawPath(Path().apply(block), paint)
    when (form) {
      "card-lock" -> {
        canvas.drawRoundRect(4f, 2f, 20f, 22f, 3f, 3f, paint)
        canvas.drawLine(10f, 5f, 14f, 5f, paint)
        canvas.drawRoundRect(8f, 11f, 16f, 17f, 1f, 1f, paint)
        canvas.drawArc(9f, 6.5f, 15f, 13f, 180f, 180f, false, paint)
        canvas.drawLine(12f, 13.5f, 12f, 15f, paint)
      }
      "card-phone" -> path {
        moveTo(7f, 4f); lineTo(10f, 7f); lineTo(8f, 10f)
        quadTo(10f, 14f, 14f, 16f); lineTo(17f, 14f); lineTo(20f, 17f)
        quadTo(19f, 21f, 15f, 20f); quadTo(6f, 16f, 4f, 8f); quadTo(4f, 5f, 7f, 4f); close()
      }
      "card-web" -> {
        canvas.drawCircle(12f, 12f, 9f, paint)
        canvas.drawOval(8f, 3f, 16f, 21f, paint)
        canvas.drawLine(3.5f, 12f, 20.5f, 12f, paint)
        canvas.drawLine(5.5f, 7.5f, 18.5f, 7.5f, paint)
        canvas.drawLine(5.5f, 16.5f, 18.5f, 16.5f, paint)
      }
      "card-pin" -> {
        path { moveTo(12f, 22f); cubicTo(9f, 18f, 5f, 14f, 5f, 9f); arcTo(5f, 2f, 19f, 16f, 180f, 180f, false); cubicTo(19f, 14f, 15f, 18f, 12f, 22f); close() }
        canvas.drawCircle(12f, 9f, 2.4f, paint)
      }
      "card-sparkle" -> path {
        moveTo(12f, 2f); quadTo(13f, 10f, 22f, 12f); quadTo(13f, 14f, 12f, 22f)
        quadTo(10f, 14f, 2f, 12f); quadTo(10f, 10f, 12f, 2f); close()
      }
      "card-email" -> {
        canvas.drawRoundRect(3f, 5.5f, 21f, 18.5f, 1.5f, 1.5f, paint)
        path { moveTo(4f, 7f); lineTo(12f, 13f); lineTo(20f, 7f) }
      }
      "card-shield" -> {
        path { moveTo(12f, 3f); lineTo(20f, 6f); quadTo(20f, 17f, 12f, 21f); quadTo(4f, 17f, 4f, 6f); close() }
        path { moveTo(8f, 12f); lineTo(11f, 15f); lineTo(16f, 9f) }
      }
      "card-gear" -> {
        canvas.drawCircle(12f, 12f, 4f, paint)
        for (spoke in 0..7) {
          canvas.save()
          canvas.rotate(spoke * 45f, 12f, 12f)
          path { moveTo(9.5f, 5.8f); lineTo(10.5f, 3f); lineTo(13.5f, 3f); lineTo(14.5f, 5.8f) }
          canvas.restore()
        }
      }
      "card-speed" -> {
        canvas.drawArc(3f, 4f, 21f, 22f, 180f, 180f, false, paint)
        canvas.drawLine(12f, 14f, 17f, 8f, paint)
        canvas.drawLine(12f, 5f, 12f, 7f, paint)
        canvas.drawLine(5f, 11f, 7f, 12f, paint)
        canvas.drawLine(17f, 12f, 19f, 11f, paint)
      }
      else -> {
        canvas.drawArc(4f, 3f, 20f, 20f, 180f, 180f, false, paint)
        canvas.drawRoundRect(3.5f, 11f, 7f, 17f, 1f, 1f, paint)
        canvas.drawRoundRect(17f, 11f, 20.5f, 17f, 1f, 1f, paint)
        path { moveTo(20f, 17f); quadTo(19f, 21f, 13f, 21f); lineTo(11f, 21f) }
      }
    }
    canvas.restoreToCount(saved)
  }

  fun paginateText(text: String, pageWidth: Int, width: Float, height: Float, size: Float, urdu: Boolean): List<String> {
    if (text.isBlank()) return listOf("")
    val measured = layout(text, font(size, pageWidth, Color.BLACK, false), (pageWidth * width).toInt(), urdu)
    val limit = (pageWidth * (1754f / 1240f) * height).toInt() - 12
    val pages = mutableListOf<String>()
    var first = 0
    while (first < measured.lineCount) {
      val top = measured.getLineTop(first)
      var end = first + 1
      while (end < measured.lineCount && measured.getLineBottom(end) - top <= limit) end++
      pages.add(text.substring(measured.getLineStart(first), measured.getLineStart(end)).trimEnd())
      first = end
    }
    return pages
  }

  private fun font(size: Float, pageWidth: Int, color: Int, bold: Boolean) =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = size * pageWidth / 420f
      this.color = color
      typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

  private fun layout(text: String, font: TextPaint, width: Int, urdu: Boolean, centered: Boolean = false,
    anchor: StudioTextAnchor = StudioTextAnchor.NATURAL, singleLine: Boolean = false,
    ellipsize: Boolean = false): StaticLayout {
    val value = if (singleLine) text.replace('\n', ' ').replace('\r', ' ') else text
    val ltrValue = singleLine && value.none { char ->
      Character.getDirectionality(char) == Character.DIRECTIONALITY_RIGHT_TO_LEFT ||
        Character.getDirectionality(char) == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC
    }
    val direction = when {
      ltrValue || anchor == StudioTextAnchor.LEFT -> TextDirectionHeuristics.LTR
      anchor == StudioTextAnchor.RIGHT -> TextDirectionHeuristics.RTL
      urdu -> TextDirectionHeuristics.FIRSTSTRONG_RTL
      else -> TextDirectionHeuristics.FIRSTSTRONG_LTR
    }
    val alignment = when {
      centered -> Layout.Alignment.ALIGN_CENTER
      ltrValue && anchor == StudioTextAnchor.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
      else -> Layout.Alignment.ALIGN_NORMAL
    }
    return StaticLayout.Builder.obtain(value, 0, value.length, font, width.coerceAtLeast(1))
      .setAlignment(alignment).setTextDirection(direction).setIncludePad(!singleLine)
      .setLineSpacing(0f, if (singleLine) 1f else 1.12f)
      .apply {
        if (singleLine && ellipsize) {
          setMaxLines(1)
          setEllipsize(android.text.TextUtils.TruncateAt.END)
        }
      }.build()
  }

  private fun fit(text: String, font: TextPaint, width: Int, height: Int, urdu: Boolean, centered: Boolean = false,
    anchor: StudioTextAnchor = StudioTextAnchor.NATURAL, singleLine: Boolean = false): StaticLayout {
    val minimum = font.textSize * if (singleLine) .48f else .60f
    var result = layout(text, font, width, urdu, centered, anchor, singleLine)
    while ((result.height > height || singleLine && result.lineCount > 1) && font.textSize > minimum) {
      font.textSize *= .9f
      result = layout(text, font, width, urdu, centered, anchor, singleLine)
    }
    return if (singleLine && result.lineCount > 1) layout(text, font, width, urdu, centered, anchor, true, true) else result
  }

  private fun image(context: Context, canvas: Canvas, uri: String, width: Float, height: Float, tint: Long?, cover: Boolean) {
    val source = Uri.parse(uri)
    val bitmap = runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
      var sample = 1
      while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
      context.contentResolver.openInputStream(source)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
      }
    }.getOrNull() ?: return
    try {
      val scale = if (cover) maxOf(width / bitmap.width, height / bitmap.height)
        else minOf(width / bitmap.width, height / bitmap.height)
      val x = (width - bitmap.width * scale) / 2
      val y = (height - bitmap.height * scale) / 2
      val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        if (tint != null) colorFilter = logoTint(tint.toInt())
      }
      canvas.drawBitmap(bitmap, null, RectF(x, y, width - x, height - y), paint)
    } finally {
      bitmap.recycle()
    }
  }

  private fun logoTint(color: Int): ColorMatrixColorFilter {
    // Map dark ink to the selected color, keeping white highlights and source alpha.
    fun shade(component: Int): FloatArray {
      val strength = (255 - component) / 255f
      return floatArrayOf(.2126f * strength, .7152f * strength, .0722f * strength, 0f, component.toFloat())
    }
    return ColorMatrixColorFilter(shade(Color.red(color)) + shade(Color.green(color)) + shade(Color.blue(color)) +
      floatArrayOf(0f, 0f, 0f, 1f, 0f))
  }

  private fun qr(canvas: Canvas, value: String, width: Float, height: Float) {
    val matrix = runCatching {
      QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, 1, 1, mapOf(EncodeHintType.MARGIN to 4))
    }.getOrNull() ?: return
    val scale = (minOf(width, height) / matrix.width).toInt().coerceAtLeast(1)
    val left = ((width - matrix.width * scale) / 2f).toInt()
    val top = ((height - matrix.height * scale) / 2f).toInt()
    val paint = Paint().apply { color = Color.WHITE }
    canvas.drawRect(left.toFloat(), top.toFloat(), (left + matrix.width * scale).toFloat(),
      (top + matrix.height * scale).toFloat(), paint)
    paint.color = Color.BLACK
    for (y in 0 until matrix.height) for (x in 0 until matrix.width) if (matrix[x, y]) {
      val px = left + x * scale
      val py = top + y * scale
      canvas.drawRect(px.toFloat(), py.toFloat(), (px + scale).toFloat(), (py + scale).toFloat(), paint)
    }
  }

  private fun table(canvas: Canvas, rows: List<List<String>>, width: Float, height: Float, accent: Int, pageWidth: Int, urdu: Boolean) {
    val ratios = listOf(.46f, .12f, .20f, .22f)
    val rowHeight = height / rows.size.coerceAtLeast(1)
    val padding = width * .012f
    val paint = Paint()
    rows.forEachIndexed { index, row ->
      val top = index * rowHeight
      paint.color = if (index == 0) accent else if (index % 2 == 0) 0xFFF1F5F9.toInt() else Color.WHITE
      canvas.drawRect(0f, top, width, top + rowHeight, paint)
      var offset = 0f
      row.take(ratios.size).forEachIndexed { column, value ->
        val colWidth = ratios[column] * width
        val x = if (urdu) width - offset - colWidth else offset
        val font = font(if (column == 0) 10f else 9f, pageWidth,
          if (index == 0 && Color.luminance(accent) < .35f) Color.WHITE else 0xFF142335.toInt(), index == 0)
        val layout = fit(value, font, (colWidth - padding * 2).toInt().coerceAtLeast(1), (rowHeight - padding).toInt(), urdu,
          centered = column == 1, anchor = if (column in 2..3) StudioTextAnchor.RIGHT
            else if (urdu) StudioTextAnchor.RIGHT else StudioTextAnchor.LEFT,
          singleLine = column > 0)
        val saved = canvas.save()
        canvas.clipRect(x, top, x + colWidth, top + rowHeight)
        canvas.translate(x + padding, top + ((rowHeight - layout.height) / 2).coerceAtLeast(0f))
        layout.draw(canvas)
        canvas.restoreToCount(saved)
        offset += colWidth
      }
    }
  }
}
