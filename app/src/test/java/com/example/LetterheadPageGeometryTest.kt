package com.example

import com.example.ui.screens.LetterheadPageSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class LetterheadPageGeometryTest {
  @Test fun pdfUsesPhysicalA4PortraitDimensions() {
    assertEquals(595, LetterheadPageSpec.PDF_WIDTH_POINTS)
    assertEquals(842, LetterheadPageSpec.PDF_HEIGHT_POINTS)
    assertEquals(842.0 / 595.0, LetterheadPageSpec.PDF_HEIGHT_POINTS.toDouble() / LetterheadPageSpec.PDF_WIDTH_POINTS, 0.002)
  }

  @Test fun letterheadBodyHasBoundedLineCount() {
    assertEquals(20, LetterheadPageSpec.BODY_MAX_LINES)
  }
}
