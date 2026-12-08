package com.example.business

import java.util.Calendar
import java.util.TimeZone

object DateRangeFilter {
  private fun localStartOfPickerDay(pickerUtcMillis: Long): Calendar {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = pickerUtcMillis }
    return Calendar.getInstance().apply {
      clear()
      set(Calendar.YEAR,utc.get(Calendar.YEAR))
      set(Calendar.MONTH,utc.get(Calendar.MONTH))
      set(Calendar.DAY_OF_MONTH,utc.get(Calendar.DAY_OF_MONTH))
      set(Calendar.HOUR_OF_DAY,0)
      set(Calendar.MINUTE,0)
      set(Calendar.SECOND,0)
      set(Calendar.MILLISECOND,0)
    }
  }
  fun contains(timestamp: Long, startInclusive: Long?, endDateInclusive: Long?): Boolean {
    val start = startInclusive?.let { localStartOfPickerDay(it).timeInMillis }
    val endExclusive = endDateInclusive?.let {
      localStartOfPickerDay(it).apply { add(Calendar.DAY_OF_MONTH,1) }.timeInMillis
    }
    if (start != null && timestamp < start) return false
    if (endExclusive != null && timestamp >= endExclusive) return false
    return true
  }
}
