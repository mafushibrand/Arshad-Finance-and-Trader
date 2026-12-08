package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessCardCopySpecTest {
  @Test fun cardContactLinesContainOnlySuppliedBusinessInformation() {
    assertEquals(listOf("03001234567", "Shop 12", "hello@example.com", "example.pk", "Mobile Repair"),
      BusinessCardCopySpec.contactLines("03001234567", "Shop 12", "hello@example.com", "example.pk", "Mobile Repair"))
  }

  @Test fun emptyOptionalDetailsAreOmitted() {
    assertEquals(listOf("03001234567"),
      BusinessCardCopySpec.contactLines("03001234567", "", "", "", ""))
    assertTrue(BusinessCardCopySpec.contactLines("", "", "", "", "").isEmpty())
  }
}
