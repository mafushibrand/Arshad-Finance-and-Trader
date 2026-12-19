package com.example.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.example.data.model.Invoice
import java.util.Locale

internal enum class ReceiptSeal(val english: String, val urdu: String, val ink: Int) {
  PAID("PAID", "ادا شدہ", 0xFF176747.toInt()),
  CREDIT("UDHAR", "ادھار", 0xFFAB2639.toInt()),
  SPLIT("SPLIT", "تقسیم شدہ", 0xFFAB2639.toInt()),
  PENDING("PENDING", "زیرِ تصدیق", 0xFFAB2639.toInt());

  fun draw(canvas: Canvas, x: Float, y: Float, radius: Float, shop: String, useUrdu: Boolean) {
    val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      strokeWidth = radius * .033f
      style = Paint.Style.STROKE
    }
    canvas.drawCircle(x, y, radius, outline)
    canvas.drawCircle(x, y, radius * .88f, outline)
    fun drawLabel(value: String, size: Float, center: Float, lines: Int) {
      val width = (radius * 1.5f).toInt()
      val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        textSize = size
        typeface = Typeface.DEFAULT_BOLD
      }
      val layout = StaticLayout.Builder.obtain(value, 0, value.length, paint, width)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setIncludePad(false).setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).build()
      canvas.save()
      canvas.translate(x - width / 2f, center - layout.height / 2f)
      layout.draw(canvas)
      canvas.restore()
    }
    drawLabel(shop, radius * .22f, y - radius * .28f, 2)
    drawLabel(if (useUrdu) urdu else english, radius * .34f, y + radius * .27f, 1)
  }

  companion object {
    fun invoice(value: Invoice): ReceiptSeal = when {
      value.paymentStatus.equals("PENDING_APPROVAL", true) -> PENDING
      value.paymentMethod.startsWith("Split", true) || (value.amountPaid > 0.0 && value.remainingBalance > .000001) -> SPLIT
      value.remainingBalance > .000001 -> CREDIT
      else -> PAID
    }

    fun transaction(value: String): ReceiptSeal? = when (value.uppercase(Locale.ROOT)) {
      "DUE", "UDHAR" -> CREDIT
      "PAID", "RECEIVED" -> PAID
      "PARTIAL", "SPLIT" -> SPLIT
      else -> null
    }
  }
}
