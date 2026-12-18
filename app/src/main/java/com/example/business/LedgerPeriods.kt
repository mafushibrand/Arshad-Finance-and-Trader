package com.example.business

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal object LedgerPeriods {
  private val zone = TimeZone.getTimeZone("Asia/Karachi")
  private val datePatterns = listOf("yyyy-MM-dd", "yyyy/MM/dd", "dd/MM/yyyy", "dd-MM-yyyy", "dd MMM yyyy")

  fun date(millis: Long, pattern: String = "dd MMM yyyy", urdu: Boolean = false): String =
    SimpleDateFormat(pattern, if (urdu) Locale("ur", "PK") else Locale.US).apply { timeZone = zone }.format(Date(millis))

  fun parseDate(input: String): Long? {
    val text = input.trim().map { c -> if (c.isDigit()) c.digitToInt().digitToChar() else c }.joinToString("")
    for (pattern in datePatterns) {
      val format = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false; timeZone = zone }
      val position = ParsePosition(0)
      val parsed = format.parse(text, position)
      if (parsed != null && position.index == text.length) return parsed.time
    }
    return null
  }

  fun archiveAmount(row: ArchivedLedgerRow): Double? {
    val literal = row.amount.trim()
      .replace('−', '-').replace(Regex("(?i)\\b(?:PKR|Rs)\\.?"), "").replace(Regex("[,\\s]"), "")
    val raw = literal.toDoubleOrNull()?.takeIf { it.isFinite() } ?: return null
    if (literal.startsWith("-") || literal.startsWith("+")) return raw
    return when (row.direction.trim().lowercase(Locale.ROOT)) {
      "received / credit", "received", "cash in", "income", "credit", "وصول", "آمدن", "رقم وصول" -> kotlin.math.abs(raw)
      "paid / debit", "paid", "cash out", "expense", "debit", "gave", "ادائیگی", "خرچ", "دیے" -> -kotlin.math.abs(raw)
      else -> null
    }
  }

  fun signed(amount: Double, currency: String): String {
    val sign = if (amount < -0.000001) "−" else if (amount > 0.000001) "+" else ""
    return (if (sign.isEmpty()) "" else "$sign ") + String.format(Locale.US, "%s %,.2f", currency, kotlin.math.abs(amount))
  }
}
