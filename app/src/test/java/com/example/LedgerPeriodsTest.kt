package com.example

import com.example.business.ArchivedLedgerRow
import com.example.business.LedgerPeriods
import org.junit.Assert.*
import org.junit.Test

class LedgerPeriodsTest {
  @Test fun archiveDatesGroupByTheActualMonthAndYear() {
    val date = LedgerPeriods.parseDate("31/12/2025")!!
    assertEquals("2025-12", LedgerPeriods.date(date, "yyyy-MM"))
    assertEquals("2025", LedgerPeriods.date(date, "yyyy"))
    assertEquals("2026-01", LedgerPeriods.date(LedgerPeriods.parseDate("2026-01-01")!!, "yyyy-MM"))
    assertNull(LedgerPeriods.parseDate("31/02/2026"))
  }

  @Test fun explicitSignsAndRecognizedDirectionsArePreserved() {
    assertEquals(1200.0, LedgerPeriods.archiveAmount(ArchivedLedgerRow(amount = "PKR 1,200", direction = "Received / Credit"))!!, .01)
    assertEquals(-200.0, LedgerPeriods.archiveAmount(ArchivedLedgerRow(amount = "200", direction = "Paid / Debit"))!!, .01)
    assertEquals(-35.0, LedgerPeriods.archiveAmount(ArchivedLedgerRow(amount = "− Rs 35"))!!, .01)
    assertNull(LedgerPeriods.archiveAmount(ArchivedLedgerRow(amount = "100", direction = "Unknown")))
    assertEquals("+ Rs 100.00", LedgerPeriods.signed(100.0, "Rs"))
    assertEquals("− Rs 100.00", LedgerPeriods.signed(-100.0, "Rs"))
  }
}
