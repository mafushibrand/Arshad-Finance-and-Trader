package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessCardExportLayoutTest {
  @Test fun contactColumnDoesNotOverlapTheQrCodeArea() {
    assertEquals(285, BusinessCardExportSpec.DETAILS_TOP)
    assertEquals(1040, BusinessCardExportSpec.detailsRight())
    assertTrue(BusinessCardExportSpec.detailsClearOfQr())
    assertTrue(BusinessCardExportSpec.detailsRight() < BusinessCardExportSpec.QR_LEFT)
  }

  @Test fun qrArtworkFitsInsideTheBackCardCanvas() {
    assertEquals(280, BusinessCardExportSpec.QR_SIZE)
    assertEquals(320, BusinessCardExportSpec.QR_FRAME_SIZE)
    assertTrue(BusinessCardExportSpec.QR_LEFT + BusinessCardExportSpec.QR_FRAME_SIZE <= 1600)
  }
}
