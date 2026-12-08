package com.example.business

import com.example.data.model.Invoice
import com.example.data.model.InvoiceItemEntry

object FbrTaxReportMath {
  fun totalRecordedTax(invoices: List<Invoice>): Double =
    invoices.sumOf { it.taxAmount.takeIf { amount -> amount.isFinite() && amount > 0.0 } ?: 0.0 }

  fun taxForItem(invoice: Invoice, item: InvoiceItemEntry): Double {
    val savedTax = invoice.taxAmount.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
    val items = invoice.parseItems()
    val base = invoice.subtotal.takeIf { it > 0.0 } ?: items.sumOf { it.total }
    return if (base > 0.0 && item.total > 0.0) savedTax * item.total / base else 0.0
  }
}
