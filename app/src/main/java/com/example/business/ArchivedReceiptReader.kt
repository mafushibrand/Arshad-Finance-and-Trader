package com.example.business

/** Recover labelled fields and individual item rows from OCR that wraps narrow receipt columns. */
internal object ArchivedReceiptReader {
  private val labelled = Regex(
    """^\s*(customer(?:\s+name)?|party(?:\s+name)?|supplier(?:\s+name)?|name|گاہک(?:\s+کا\s+نام)?|پارٹی|نام|date(?:\s+and\s+time)?|تاریخ|bill\s*(?:no\.?|number)|invoice\s*(?:no\.?|number)|بل\s*نمبر|total\s*bill|grand\s*total|net\s*bill|total|amount|کل\s*بل|خالص\s*بل|رقم|subtotal|discount|tax|received|due|payment(?:\s+method)?|note|description|item|details|status)\s*[:#：]\s*(.*)$""",
    RegexOption.IGNORE_CASE
  )
  private val numbered = Regex("""^\s*(\d{1,3})[.)](?:\s+(.+))?$""")
  private val currency = Regex("""(?:PKR|Rs\.?|₨|روپے)\s*([0-9][0-9,]*(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
  private val moneyOnly = Regex("""^[\d,]+(?:\.\d{1,2})?$""")
  private val time = Regex("""^(?:\|\s*)?\d{1,2}:\d{2}(?:\s*[AP]M)?$""", RegexOption.IGNORE_CASE)
  private val separator = Regex("""^[\s_─=—-]{3,}$""")
  private val paid = Regex("""^\[?\s*(PAID|DUE|وصول شدہ|بقایا)\s*]?$""", RegexOption.IGNORE_CASE)

  fun read(lines: List<String>): List<ArchivedLedgerRow> {
    val source = lines.map(String::trim).filter(String::isNotBlank)
    val fields = linkedMapOf<String, MutableList<String>>()
    val items = mutableListOf<MutableList<String>>()
    var current: MutableList<String>? = null
    var status = ""
    for (line in source) {
      val field = labelled.matchEntire(line)
      val item = numbered.matchEntire(line)
      when {
        separator.matches(line) -> current = null
        paid.matches(line) -> {
          status = line.trim('[', ']', ' ')
          current = null
        }
        field != null -> {
          val name = field.groupValues[1].lowercase().replace(Regex("\\s+"), " ")
          val value = field.groupValues[2].trim()
          current = fields.getOrPut(name) { mutableListOf() }
          if (value.isNotBlank()) current.add(value)
        }
        item != null -> {
          current = mutableListOf<String>().apply { item.groupValues[2].trim().takeIf(String::isNotBlank)?.let(::add) }
          items.add(current)
        }
        current != null -> current.add(line)
      }
    }
    fun first(vararg keys: String): List<String> = keys.firstNotNullOfOrNull(fields::get).orEmpty()
    val givenName = first("customer", "customer name", "party", "party name", "supplier", "supplier name", "name", "گاہک", "گاہک کا نام", "پارٹی", "نام")
      .takeWhile { candidate -> !candidate.matches(Regex("""^\+?[0-9() -]{8,}$""")) }
      .take(3).joinToString(" ")
    val date = first("date", "date and time", "تاریخ").let { parts ->
      listOfNotNull(parts.firstOrNull(), parts.getOrNull(1)?.takeIf(time::matches)).joinToString(" ")
        .replace(Regex("""(\d)\s*-\s*(\d)"""), "$1-$2")
    }
    val total = first("net bill", "خالص بل", "total bill", "کل بل", "grand total", "total", "amount", "رقم")
      .firstNotNullOfOrNull(::amount)
    val direction = status.ifBlank { if (source.any { it.contains("INVOICE", true) } || fields.keys.any { it.startsWith("bill") }) "Invoice" else "" }
    if (items.isNotEmpty()) return items.map { parts ->
      val lastAmount = parts.lastOrNull()?.let(::amount)
      val endsWithAmount = parts.size > 1 && lastAmount != null
      val details = (if (endsWithAmount) parts.dropLast(1) else parts).joinToString("\n")
      ArchivedLedgerRow(givenName, details, date, if (endsWithAmount) lastAmount.orEmpty() else "", direction)
    }
    val description = first("item", "description", "details", "note").take(4).joinToString("\n")
    if (givenName.isBlank() && date.isBlank() && total == null && description.isBlank()) return emptyList()
    return listOf(ArchivedLedgerRow(givenName, description, date, total.orEmpty(), direction))
  }

  private fun amount(line: String): String? {
    if (line.any { it == '×' } || line.contains(Regex("""\d\s*[xX]\s*"""))) return null
    return currency.find(line)?.groupValues?.get(1)?.replace(",", "")
      ?: line.trim().takeIf(moneyOnly::matches)?.replace(",", "")
  }
}
