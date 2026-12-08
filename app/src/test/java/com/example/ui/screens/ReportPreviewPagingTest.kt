package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class ReportPreviewPagingTest {
  @Test fun initialPreviewShowsFirstThirtyRecords() {
    assertEquals(30, ReportPreviewPaging.visibleCount(250, ReportPreviewPaging.PAGE_SIZE))
  }

  @Test fun nextPageAddsThirtyAndStopsAtTotal() {
    assertEquals(60, ReportPreviewPaging.nextVisibleCount(30, 250))
    assertEquals(250, ReportPreviewPaging.nextVisibleCount(240, 250))
    assertEquals(250, ReportPreviewPaging.nextVisibleCount(250, 250))
  }

  @Test fun visibleCountNeverExceedsAvailableRows() {
    assertEquals(12, ReportPreviewPaging.visibleCount(12, 30))
    assertEquals(0, ReportPreviewPaging.visibleCount(0, 30))
  }
}
