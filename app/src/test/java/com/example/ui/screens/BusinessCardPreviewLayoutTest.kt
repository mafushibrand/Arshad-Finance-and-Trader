package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class BusinessCardPreviewLayoutTest {
  @Test fun previewKeepsMinimumHeightForAllBackSideContactFields() {
    assertEquals(142, BusinessCardPreviewSpec.MIN_HEIGHT_DP)
    assertEquals(44, BusinessCardPreviewSpec.QR_SIZE_DP)
    assertEquals(2, BusinessCardPreviewSpec.CONTACT_MAX_LINES)
  }
}
