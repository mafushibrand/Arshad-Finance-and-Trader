package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class StudioDocumentTableLayoutTest {
  @Test fun itemColumnsFitThePrintableA4ContentWidth() {
    assertEquals(1060, StudioDocumentTableSpec.CONTENT_WIDTH)
    assertEquals(StudioDocumentTableSpec.CONTENT_WIDTH, StudioDocumentTableSpec.columnWidthsSum())
  }
}
