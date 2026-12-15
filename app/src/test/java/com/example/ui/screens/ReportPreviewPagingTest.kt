package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class ReportPreviewPagingTest {
  @Test fun initialPreviewShowsEightRecords() {
    assertEquals(8, ReportPreviewPaging.visibleCount(250, ReportPreviewPaging.PAGE_SIZE))
  }

  @Test fun nextPageAddsEightAndStopsAtTotal() {
    assertEquals(16, ReportPreviewPaging.nextVisibleCount(8, 250))
    assertEquals(250, ReportPreviewPaging.nextVisibleCount(245, 250))
    assertEquals(250, ReportPreviewPaging.nextVisibleCount(250, 250))
  }

  @Test fun visibleCountNeverExceedsAvailableRows() {
    assertEquals(12, ReportPreviewPaging.visibleCount(12, 30))
    assertEquals(0, ReportPreviewPaging.visibleCount(0, 30))
  }
}
