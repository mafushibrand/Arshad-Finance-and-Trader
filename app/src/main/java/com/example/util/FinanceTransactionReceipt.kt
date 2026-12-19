package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object FinanceTransactionReceipt {
  fun shareIntent(
    context: Context, tx: Transaction, currency: String, profile: BusinessProfile, urdu: Boolean
  ): Intent {
    val title = if (urdu) "لین دین کی رسید" else "Transaction receipt"
    return ThermalReceiptImage.singleTransactionReceiptIntent(context, title, content(tx, currency, profile, urdu, includeTextStamp = tx.type == TransactionType.TRANSFER), profile,
      if (tx.type == TransactionType.TRANSFER) null else ReceiptSeal.PAID)
  }

  fun content(tx: Transaction, currency: String, profile: BusinessProfile, urdu: Boolean, includeTextStamp: Boolean = true): String {
    fun label(en: String, ur: String) = if (urdu) ur else en
    val (action, status) = when (tx.type) {
      TransactionType.EXPENSE -> label("Payment", "ادائیگی") to "PAID"
      TransactionType.INCOME -> label("Cash received", "رقم وصول") to "RECEIVED"
      TransactionType.TRANSFER -> label("Account transfer", "رقم کی منتقلی") to "TRANSFERRED"
    }
    val details = buildList {
      add(tx.title)
      ReceiptDisplay.paymentMethod(tx).takeIf(String::isNotBlank)?.let { add(label("Method", "طریقہ") + ": " + it) }
      if (tx.category.isNotBlank()) add(label("Category", "زمرہ") + ": " + tx.category)
      if (tx.note.isNotBlank()) add(tx.note)
    }.filter(String::isNotBlank).joinToString("\n")
    return TransactionReceiptContent.build(
      businessName = listOf(profile.businessName, profile.phone, profile.address).filter(String::isNotBlank).joinToString("\n"),
      receiptRef = ReceiptDisplay.reference(tx),
      partyLabel = if (tx.type == TransactionType.TRANSFER) label("To account", "جس اکاؤنٹ میں") else label("Party", "فریق"),
      partyName = tx.recipientInfo.ifBlank { "—" },
      transactionLabel = label("Transaction", "لین دین"),
      transactionValue = action,
      amountLabel = label("Amount", "رقم"),
      amount = String.format(Locale.US, "%s %,.2f", currency, tx.amount),
      dateLabel = label("Date & time", "تاریخ اور وقت"),
      date = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault()).format(Date(tx.dateMillis)),
      accountLabel = label("Account", "اکاؤنٹ"),
      account = tx.accountName,
      detailsLabel = label("Details", "تفصیل"),
      details = details,
      stamp = if (includeTextStamp) status else ""
    )
  }
}
