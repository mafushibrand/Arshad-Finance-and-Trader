package com.example

import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.util.ReceiptDisplay
import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptDisplayTest {
  @Test fun hidesRoznamchaInternalReferencesButKeepsCustomerReferences() {
    val tx = Transaction(title = "Cash out", amount = 250.0, type = TransactionType.EXPENSE,
      category = "Roznamcha", icon = "", accountName = "Cash",
      paymentMethod = "ROZNAMCHA_PARTY:123", transactionRef = "ROZNAMCHA/11307319-c5f9-4fb2-befe-1868ef3c518f")
    assertEquals("", ReceiptDisplay.paymentMethod(tx))
    assertEquals("", ReceiptDisplay.reference(tx))
    assertEquals("BANK-123456", ReceiptDisplay.reference(tx.copy(transactionRef = "BANK-123456")))
  }
}
