package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioDocumentBrandingTest {
  @Test fun headerTextHasItsOwnSpaceBesideTheLogo() {
    assertEquals(920, StudioDocumentBrandingSpec.headerTextRight())
    assertEquals(1130, StudioDocumentBrandingSpec.logoRight())
    assertTrue(StudioDocumentBrandingSpec.headerTextClearsLogo())
  }

  @Test fun customerPanelHasAStablePrintFriendlyHeight() {
    assertEquals(145, StudioDocumentBrandingSpec.CUSTOMER_CARD_HEIGHT)
  }
}
