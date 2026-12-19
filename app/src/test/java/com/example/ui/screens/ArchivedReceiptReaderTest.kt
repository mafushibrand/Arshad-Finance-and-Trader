package com.example.ui.screens

import com.example.business.ArchivedReceiptReader
import org.junit.Assert.*
import org.junit.Test

class ArchivedReceiptReaderTest {
  @Test
  fun wrappedCustomerDateAndItemsBecomeSeparateArchivedRows() {
    val rows = ArchivedReceiptReader.read("""
      INVOICE
      RECEIPT
      0302-7761415
      INVOICE DETAILS
      Bill No:
      AF-09cbc076
      Date:
      2026-12 -03
      | 07:34 AM
      Customer:
      Walk-in
      Customer
      1. Notebook
      2 pcs × Rs 120.00
      Rs 240.00
      2.
      Pen
      1 pcs × Rs 60.00
      Rs 60.00
      Subtotal: Rs 300.00
      TOTAL BILL:
      Rs 300.00
      [ PAID ]
    """.trimIndent().lines())
    assertEquals(listOf("Walk-in Customer", "Walk-in Customer"), rows.map { it.party })
    assertEquals(listOf("2026-12-03 | 07:34 AM", "2026-12-03 | 07:34 AM"), rows.map { it.date })
    assertEquals(listOf("240.00", "60.00"), rows.map { it.amount })
    assertEquals(listOf("Notebook", "Pen"), rows.map { it.item.substringBefore('\n') })
    assertTrue(rows.all { it.direction == "PAID" })
  }

  @Test
  fun unreadableTextStaysInOriginalAndDoesNotBecomeAnItem() {
    assertTrue(ArchivedReceiptReader.read(listOf("INVOICE RECEIPT", "0302-7761415")).isEmpty())
    val invoice = ArchivedReceiptReader.read(listOf("Customer: Ali", "TOTAL BILL:", "Rs 1,250.00")).single()
    assertEquals("Ali", invoice.party)
    assertEquals("1250.00", invoice.amount)
    assertEquals("", invoice.item)
  }
}
