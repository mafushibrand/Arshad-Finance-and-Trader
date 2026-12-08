package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioDocumentPdfGeometryTest {
  @Test fun documentPdfUsesPhysicalA4PortraitDimensions() {
    assertEquals(595, StudioDocumentPdfSpec.PAGE_WIDTH_POINTS)
    assertEquals(842, StudioDocumentPdfSpec.PAGE_HEIGHT_POINTS)
    val sourceHeight = StudioDocumentPdfSpec.sourcePageHeight(1200)
    val renderedRatio = 1200.0 / sourceHeight
    val a4Ratio = 595.0 / 842.0
    assertTrue(kotlin.math.abs(renderedRatio - a4Ratio) < 0.001)
  }

  @Test fun actualContentHeightPreventsBlankTrailingPages() {
    val ranges = StudioDocumentPdfSpec.pageRanges(1200, 1200, listOf(900))
    assertEquals(listOf(0 to 1200), ranges)
    assertEquals(1, StudioDocumentPdfSpec.pageCount(1200, 1200))
  }

  @Test fun paginationUsesSafeItemBoundariesWhenAvailable() {
    val ranges = StudioDocumentPdfSpec.pageRanges(1200, 3500, listOf(1400, 2600, 3400))
    assertEquals(listOf(0 to 1400, 1400 to 2600, 2600 to 3500), ranges)
    val maxHeight = StudioDocumentPdfSpec.sourcePageHeight(1200)
    assertTrue(ranges.all { it.second - it.first <= maxHeight })
  }

  @Test fun longDocumentsStillSplitWhenNoSafeBoundaryExists() {
    val pageHeight = StudioDocumentPdfSpec.sourcePageHeight(1200)
    val ranges = StudioDocumentPdfSpec.pageRanges(1200, pageHeight * 2 + 10, emptyList())
    assertEquals(3, ranges.size)
  }
}
