package com.example.util

import android.content.Context
import com.example.business.AppBrand
import com.example.data.local.BusinessPreferences

internal data class ReceiptFooter(
  val name: String = AppBrand.name,
  val contact: String = AppBrand.contact
) {
  val text: String get() = listOf(name, contact).filter(String::isNotBlank).joinToString("\n")

  companion object {
    private const val key = "receipt_footer"

    fun load(context: Context?): ReceiptFooter = context?.let {
      runCatching { BusinessPreferences(it).read(key, ReceiptFooter()) }.getOrDefault(ReceiptFooter())
    } ?: ReceiptFooter()

    fun save(context: Context, name: String, contact: String): ReceiptFooter {
      val footer = ReceiptFooter(name.trim(), contact.trim())
      require(footer.name.isNotBlank() && footer.name.length <= 90 && footer.contact.length <= 50)
      require(!footer.name.any(Char::isISOControl) && !footer.contact.any(Char::isISOControl))
      BusinessPreferences(context).write(key, footer)
      return footer
    }
  }
}
