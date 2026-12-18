package com.example

import com.example.business.AppBrand
import com.example.business.PaymentReminderCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptPresentationTest {
  @Test fun defaultIssuerAppearsOnlyInTheSharedHeading() {
    assertEquals("Customer receipt\nRs 850", AppBrand.receiptBody("${AppBrand.name}\nCustomer receipt\nRs 850"))
    assertEquals("Rs 850", AppBrand.receiptBody("Arshad Finance & Traders\r\nRs 850"))
    val reminder = PaymentReminderCopy.message("Customer", 850.0, "Rs", AppBrand.name, "", "18 Dec 2026", false)
    assertEquals(1, reminder.lineSequence().count { it == AppBrand.name })
    assertTrue(reminder.endsWith("${AppBrand.name}\n${AppBrand.contact}"))
    assertTrue(reminder.startsWith("Dear "))
  }

  @Test fun customIssuerAndPublicDocumentNumberArePreserved() {
    assertEquals("Independent Shop\nRs 850", AppBrand.receiptBody("Independent Shop\nRs 850"))
    assertEquals("Customer Bill: AF-261218-0001", AppBrand.shortReceiptReferences("Customer Bill: AF-261218-0001"))
    assertEquals("Invoice payment: AF-89ABCDEF",
      AppBrand.shortReceiptReferences("Invoice payment: AF-12345678-1234-5678-9abc-012389abcdef"))
  }
}
