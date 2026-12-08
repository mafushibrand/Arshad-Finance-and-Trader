package com.example

import com.example.business.DateRangeFilter
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.*
import org.junit.Test

class DateRangeFilterTest {
  @Test fun startAndEndDatesAreInclusiveInPakistanLocalTime() {
    val old=TimeZone.getDefault()
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Karachi"))
      val pickerDay=Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(2027,0,1,0,0,0) }.timeInMillis
      val localStart=Calendar.getInstance().apply { clear(); set(2027,0,1,0,0,0) }.timeInMillis
      assertTrue(DateRangeFilter.contains(localStart,pickerDay,pickerDay))
      assertTrue(DateRangeFilter.contains(localStart+86_399_999L,pickerDay,pickerDay))
      assertFalse(DateRangeFilter.contains(localStart-1L,pickerDay,pickerDay))
      assertFalse(DateRangeFilter.contains(localStart+86_400_000L,pickerDay,pickerDay))
    } finally { TimeZone.setDefault(old) }
  }
  @Test fun eitherBoundaryCanBeOpen() {
    val old=TimeZone.getDefault()
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Karachi"))
      val pickerDay=Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(2027,0,1,0,0,0) }.timeInMillis
      val localStart=Calendar.getInstance().apply { clear(); set(2027,0,1,0,0,0) }.timeInMillis
      assertTrue(DateRangeFilter.contains(localStart,null,pickerDay))
      assertTrue(DateRangeFilter.contains(localStart,pickerDay,null))
      assertFalse(DateRangeFilter.contains(localStart-1L,pickerDay,null))
      assertFalse(DateRangeFilter.contains(localStart+86_400_000L,null,pickerDay))
    } finally { TimeZone.setDefault(old) }
  }
}
