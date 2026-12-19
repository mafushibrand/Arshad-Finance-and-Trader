package com.example.business

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Material date pickers represent calendar dates as UTC midnight. */
object PaymentPromise {
  private const val KEY = "promisedPaymentDate"
  private fun data(json: String) = runCatching { JSONObject(json) }.getOrElse { JSONObject() }

  fun read(json: String): Long? = data(json).optLong(KEY).takeIf { it > 0L }

  fun write(json: String, date: Long?): String = data(json).apply {
    if (date == null) remove(KEY) else put(KEY, date)
  }.toString()

  fun format(date: Long): String = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
  }.format(Date(date))

  fun isDue(date: Long, now: Long = System.currentTimeMillis()): Boolean {
    val local = Calendar.getInstance(TimeZone.getTimeZone("Asia/Karachi")).apply { timeInMillis = now }
    val today = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      clear()
      set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
    return date <= today
  }

  fun label(date: Long, urdu: Boolean): String =
    (if (urdu) "ادائیگی کی وعدہ شدہ تاریخ: " else "Promised payment date: ") + format(date)
}
