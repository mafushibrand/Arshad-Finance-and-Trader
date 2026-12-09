package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportDateRangeSpecTest {
  @Test fun malformedLegacyReportJsonFallsBackWithoutCrashing() {
    assertEquals("main", reportJsonOrEmpty("{broken").optString("branch", "main"))
  }

  @Test fun validReportJsonKeepsItsValues() {
    assertEquals("north", reportJsonOrEmpty("""{"branch":"north"}""").optString("branch"))
  }

  @Test fun allDatesStartsAtEpochInsteadOfInheritingDashboardFilter() {
    assertEquals(0L, ReportDateRangeSpec.cutoff(20_000_000_000L, 0))
  }

  @Test fun presetRangeUsesTheRequestedNumberOfDays() {
    val now = 20_000_000_000L
    assertEquals(now - 7L * ReportDateRangeSpec.DAY_MILLIS, ReportDateRangeSpec.cutoff(now, 7))
    assertEquals(now - 30L * ReportDateRangeSpec.DAY_MILLIS, ReportDateRangeSpec.cutoff(now, 30))
  }

  @Test fun reportRowsRespectInclusiveStartBoundary() {
    val cutoff = 1_000_000L
    assertFalse(ReportDateRangeSpec.includes(cutoff - 1, cutoff))
    assertTrue(ReportDateRangeSpec.includes(cutoff, cutoff))
    assertTrue(ReportDateRangeSpec.includes(cutoff + 1, cutoff))
  }
}
