package com.example.util

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Persisted, human-readable invoice sequence in Pakistan local time. */
object InvoiceNumberGenerator {
  @Synchronized fun next(context: Context, prefix: String = "AF"): String {
    val safePrefix=prefix.uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "").take(8).ifBlank { "AF" }
    val day=SimpleDateFormat("yyMMdd",Locale.US).apply { timeZone=TimeZone.getTimeZone("Asia/Karachi") }.format(Date())
    val prefs=context.getSharedPreferences("invoice_number_sequence_v1",Context.MODE_PRIVATE)
    val key="$safePrefix-$day"
    val next=prefs.getInt(key,0)+1
    check(prefs.edit().putInt(key,next).commit()) { "Invoice sequence could not be saved" }
    return "$safePrefix-$day-${next.toString().padStart(4,'0')}"
  }
}
