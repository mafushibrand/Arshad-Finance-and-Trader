package com.example.business

internal object RoznamchaArchiveDates {
  private const val year2000Millis = 946684800000L

  /** Android document providers report milliseconds. Older archive records multiplied them by 1000. */
  fun normalize(value: Long, fallback: Long, now: Long = System.currentTimeMillis()): Long {
    val latest = now + 86_400_000L
    val corrected = when {
      value in year2000Millis..latest -> value
      value in (year2000Millis / 1000)..(latest / 1000) -> value * 1000
      value > latest && value / 1000 in year2000Millis..latest -> value / 1000
      else -> fallback
    }
    return corrected.takeIf { it in year2000Millis..latest } ?: now
  }
}
