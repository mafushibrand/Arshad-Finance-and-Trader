package com.example.business

/** Product identity shown separately from the business issuing a document. */
internal object AppBrand {
  const val name = "Arshad Finance and Digital Business Solution"
  const val developer = "Developed by Muhammad Arshad"
  const val contact = "+92 302 7761415"
  const val footer = "$developer  •  $contact"

  private val internalInvoiceReference = Regex(
    """(?i)\b(AF-)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}([0-9a-f]{8})\b"""
  )

  fun distinctIssuer(value: String): String =
    workspaceName(value).takeUnless { it.equals(name, ignoreCase = true) }.orEmpty()

  fun receiptBody(value: String): String {
    val trimmed = value.trim()
    val firstLine = trimmed.lineSequence().firstOrNull().orEmpty()
    return if (firstLine.isNotBlank() && distinctIssuer(firstLine).isEmpty())
      trimmed.substringAfter('\n', "").trimStart()
    else trimmed
  }

  fun shortReceiptReferences(value: String): String =
    internalInvoiceReference.replace(value) { match -> match.groupValues[1] + match.groupValues[2].uppercase(java.util.Locale.ROOT) }

  fun workspaceName(value: String): String = when (value.trim().lowercase(java.util.Locale.ROOT)) {
    "", "arshad finance & traders", "arshad finance and traders", "arshad finance and trader",
    "arshad finance and digital shop solution" -> name
    else -> value.trim()
  }
}
