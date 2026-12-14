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
  @Test fun contactRowsKeepRecognizableIconsBesideEachSuppliedField() {
    assertEquals(
      listOf("☎" to "03001234567", "⌖" to "Shop 12", "✉" to "hello@example.com", "↗" to "example.pk"),
      BusinessCardCopySpec.contactRows("03001234567", "Shop 12", "hello@example.com", "example.pk", "")
    )
  }

  @Test fun qrContactIncludesEmailAndWebsiteWhenProvided() {
    val payload = StudioQrPayload.create("Arshad Finance", "Arshad", "03001234567", "Lahore", "hello@example.com", "mafushi.com")
    assertTrue(payload.contains("EMAIL:hello@example.com"))
    assertTrue(payload.contains("URL:mafushi.com"))
  }

  @Test fun cardBackgroundChoicesAreAllSelectable() {
    assertEquals(listOf("geometric", "diagonal", "ornamental", "clean"), StudioCardBackgroundSpec.styles)
    StudioCardBackgroundSpec.styles.forEach { assertTrue(StudioCardBackgroundSpec.isValid(it)) }
    assertTrue(!StudioCardBackgroundSpec.isValid("unknown"))
  }

  @Test fun documentArtworkChoicesAreAvailableAndValidated() {
    assertEquals(listOf("geometric", "diagonal", "ornamental", "clean"), StudioArtworkSpec.styles)
    StudioArtworkSpec.styles.forEach { assertTrue(StudioArtworkSpec.isValid(it)) }
    assertTrue(!StudioArtworkSpec.isValid("unknown"))
  }

}
