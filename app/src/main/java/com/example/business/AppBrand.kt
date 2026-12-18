package com.example.business

/** Product identity shown separately from the business issuing a document. */
internal object AppBrand {
  const val name = "Arshad Finance and Digital Business Solution"
  const val developer = "Developed by Muhammad Arshad"
  const val contact = "+92 302 7761415"
  const val footer = "$developer  •  $contact"

  fun workspaceName(value: String): String = when (value.trim().lowercase(java.util.Locale.ROOT)) {
    "", "arshad finance & traders", "arshad finance and traders", "arshad finance and trader",
    "arshad finance and digital shop solution" -> name
    else -> value.trim()
  }
}
