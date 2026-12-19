package com.example.util

import com.example.data.model.Transaction

internal object ReceiptDisplay {
  private val uuid = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}", RegexOption.IGNORE_CASE)

  fun paymentMethod(transaction: Transaction): String {
    val method = transaction.paymentMethod.trim()
    return if (method.startsWith("ROZNAMCHA_PARTY:", ignoreCase = true) || uuid.matches(method)) "" else method
  }

  fun reference(transaction: Transaction): String {
    val reference = transaction.transactionRef.trim()
    return if (uuid.matches(reference) || reference.startsWith("ROZNAMCHA_PARTY:", ignoreCase = true) || reference.startsWith("ROZNAMCHA/", ignoreCase = true)) "" else reference
  }
}
