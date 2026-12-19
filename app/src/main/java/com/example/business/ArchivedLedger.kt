package com.example.business

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.time.LocalDate

data class ArchivedLedgerRow(
  val party: String = "", val item: String = "", val date: String = "",
  val amount: String = "", val direction: String = ""
)

internal object ArchivedLedger {
  const val KHATA = "KHATA_UPLOAD"
  const val PERSONAL = "PERSONAL_KHATA_UPLOAD"
  const val ROZNAMCHA = "ROZNAMCHA_ARCHIVE"

  private fun key(value: String) = value.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
  private val names = setOf("name", "party", "partyname", "customer", "customername", "supplier", "suppliername", "accountname", "نام", "پارٹی", "گاہک")
  private val items = setOf("item", "items", "product", "description", "details", "note", "notes", "remarks", "particulars", "تفصیل", "آئٹم", "سامان")
  private val dates = setOf("date", "transactiondate", "entrydate", "تاریخ")
  private val amounts = setOf("amount", "total", "value", "netamount", "amountpkr", "رقم", "کل")
  private val directions = setOf("direction", "type", "transactiontype", "kind", "قسم")
  private val received = setOf("received", "credit", "cashin", "income", "وصول")
  private val paid = setOf("paid", "debit", "cashout", "expense", "ادا", "ادائیگی")

  fun rows(cells: List<List<String>>, excelDatesFrom: LocalDate? = null): List<ArchivedLedgerRow> {
    var columns = emptyList<String>()
    var lastParty = ""
    return buildList {
      for (line in cells) {
        val normalized = line.map(::key)
        if (normalized.any { it in names } && normalized.any { it in items || it in amounts || it in received || it in paid }) {
          columns = normalized
          continue
        }
        if (line.all(String::isBlank)) continue
        if (columns.isEmpty()) {
          add(ArchivedLedgerRow(item = line.filter(String::isNotBlank).joinToString(" | ")))
          continue
        }
        fun field(keys: Set<String>) = columns.indexOfFirst { it in keys }.let { line.getOrNull(it).orEmpty().trim() }
        val party = field(names)
        if (key(party) in setOf("total", "grandtotal", "subtotal", "balance", "کل")) continue
        if (party.isNotBlank()) lastParty = party
        val item = field(items)
        val rawDate = field(dates)
        val serial = rawDate.toDoubleOrNull()?.takeIf { it in 1.0..2958465.0 }?.toLong()
        val date = if (serial != null && excelDatesFrom != null) excelDatesFrom.plusDays(serial).toString() else rawDate
        val amount = field(amounts)
        val cashIn = field(received).takeUnless { it.toDoubleOrNull() == 0.0 }.orEmpty()
        val cashOut = field(paid).takeUnless { it.toDoubleOrNull() == 0.0 }.orEmpty()
        val direction = field(directions)
        if (cashIn.isNotBlank()) add(ArchivedLedgerRow(lastParty, item, date, cashIn, "Received / Credit"))
        if (cashOut.isNotBlank()) add(ArchivedLedgerRow(lastParty, item, date, cashOut, "Paid / Debit"))
        if (cashIn.isBlank() && cashOut.isBlank() && (item.isNotBlank() || amount.isNotBlank() || date.isNotBlank())) {
          add(ArchivedLedgerRow(lastParty, item, date, amount, direction))
        }
      }
    }
  }

  fun delimited(content: String): List<List<String>> {
    val text = content.removePrefix("\uFEFF")
    val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
    val delimiter = when {
      '\t' in firstLine -> '\t'
      ';' in firstLine && ',' !in firstLine -> ';'
      else -> ','
    }
    val rows = mutableListOf<List<String>>()
    val row = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var i = 0
    fun finishField() { row.add(field.toString().trim()); field.clear() }
    fun finishRow() { finishField(); rows.add(row.toList()); row.clear() }
    while (i < text.length) {
      val char = text[i++]
      when {
        char == '"' && quoted && text.getOrNull(i) == '"' -> { field.append('"'); i++ }
        char == '"' && (quoted || field.isEmpty()) -> quoted = !quoted
        !quoted && char == delimiter -> finishField()
        !quoted && (char == '\n' || char == '\r') -> {
          if (char == '\r' && text.getOrNull(i) == '\n') i++
          finishRow()
        }
        else -> field.append(char)
      }
    }
    require(!quoted) { "The CSV contains an unfinished quoted field" }
    if (row.isNotEmpty() || field.isNotEmpty()) finishRow()
    return rows
  }

  fun encode(rows: List<ArchivedLedgerRow>) = JSONArray().apply {
    for (row in rows) put(JSONObject().put("party", row.party).put("item", row.item)
      .put("date", row.date).put("amount", row.amount).put("direction", row.direction))
  }

  fun entries(record: BusinessRecord): List<ArchivedLedgerRow> = runCatching {
    val rows = JSONObject(record.payload).optJSONArray("entries") ?: return emptyList()
    (0 until rows.length()).mapNotNull {
      val row = rows.optJSONObject(it) ?: return@mapNotNull null
      ArchivedLedgerRow(row.optString("party"), row.optString("item"), row.optString("date"),
        row.optString("amount"), row.optString("direction"))
    }
  }.getOrDefault(emptyList())
}
