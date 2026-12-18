package com.example.util

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.example.business.AppBrand

internal object DocumentBranding {
  private val ink = 0xFF173B38.toInt()

  fun heading(canvas: Canvas, width: Float, baseline: Float, textSize: Float, color: Int = ink) {
    centerLine(canvas, AppBrand.name, width, baseline, textSize, color, bold = true)
  }

  fun footer(canvas: Canvas, width: Float, baseline: Float, textSize: Float, color: Int = ink) {
    centerLine(canvas, AppBrand.footer, width, baseline, textSize, color)
  }

  fun receiptFooter(canvas: Canvas, width: Float, baseline: Float, size: Float,
    footer: ReceiptFooter, color: Int = ink) {
    centerLine(canvas, footer.name, width, baseline, size, color, bold = true)
    if (footer.contact.isNotBlank()) centerLine(canvas, footer.contact, width, baseline + size + 2, size, color)
  }

  /** Fit the original artwork between branding bands without covering document content. */
  fun frame(canvas: Canvas, width: Float, height: Float, artwork: (Canvas) -> Unit) {
    val band = minOf(width * .043f, height * .07f)
    val scale = (height - 2 * band) / height
    val inset = (width - width * scale) / 2
    val saved = canvas.save()
    canvas.clipRect(inset, band, width - inset, height - band)
    canvas.translate(inset, band)
    canvas.scale(scale, scale)
    artwork(canvas)
    canvas.restoreToCount(saved)

    val background = Paint().apply { color = 0xFFF2F7F6.toInt() }
    canvas.drawRect(0f, 0f, width, band, background)
    canvas.drawRect(0f, height - band, width, height, background)
    heading(canvas, width, band * .69f, band * .51f)
    footer(canvas, width, height - band * .31f, band * .46f)
  }

  private fun centerLine(canvas: Canvas, value: String, width: Float, baseline: Float, size: Float,
    color: Int, bold: Boolean = false) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      this.color = color
      textAlign = Paint.Align.CENTER
      textSize = size
      typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }
    val available = width * .92f
    val measured = paint.measureText(value)
    if (measured > available) paint.textSize *= available / measured
    canvas.drawText(value, width / 2, baseline, paint)
  }
}
