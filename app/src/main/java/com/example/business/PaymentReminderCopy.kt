package com.example.business

import java.util.Locale

object PaymentReminderCopy {
  fun message(partyName: String, amount: Double, currency: String, businessName: String,
    businessPhone: String, date: String, isUrdu: Boolean, isSupplier: Boolean = false,
    promisedDate: Long? = null, footer: String = "${AppBrand.name}\n${AppBrand.contact}"): String {
    fun label(en: String, ur: String) = if (isUrdu) ur else en
    val formatted = String.format(Locale.US, "%s %,.2f", currency, amount)
    val name = partyName.ifBlank { label("customer", "صارف") }
    return buildString {
      appendLine(label("Dear $name,", "محترم $name، السلام علیکم۔"))
      appendLine()
      appendLine(if (isSupplier)
        label("Our records show that we owe you $formatted.", "ہمارے ریکارڈ کے مطابق ہمیں آپ کو $formatted ادا کرنا ہے۔")
      else label("Our records show an outstanding balance of $formatted on your account.",
        "ہمارے ریکارڈ کے مطابق آپ کے کھاتے میں $formatted واجب الادا ہے۔"))
      promisedDate?.let { appendLine(PaymentPromise.label(it, isUrdu)) }
      appendLine(instructions(isUrdu, isSupplier, promisedDate != null))
      appendLine()
      AppBrand.distinctIssuer(businessName).takeIf(String::isNotBlank)?.let { appendLine(it) }
      if (businessPhone.isNotBlank()) appendLine(label("Contact: $businessPhone", "رابطہ: $businessPhone"))
      appendLine(label("Issued: $date", "جاری ہونے کی تاریخ: $date"))
      appendLine()
      append(footer)
    }
  }

  internal fun instructions(urdu: Boolean, supplier: Boolean, hasPromise: Boolean): String = when {
    supplier && urdu -> "براہِ کرم واجب الادا رقم کی تصدیق فرمائیں۔"
    supplier -> "Please confirm the outstanding amount."
    urdu && hasPromise -> "براہِ کرم طے شدہ تاریخ تک بقایا ادا کریں۔ اگر ادائیگی ہو چکی ہے تو شکریہ۔"
    hasPromise -> "Please pay the balance by the agreed date. If you have already paid, thank you."
    urdu -> "براہِ کرم بقایا ادا کریں یا ادائیگی کی تاریخ بتائیں۔ اگر ادائیگی ہو چکی ہے تو شکریہ۔"
    else -> "Please settle the balance or contact us to arrange a payment date. If you have already paid, thank you."
  }
}
