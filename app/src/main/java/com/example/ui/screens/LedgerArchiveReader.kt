package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.example.business.ArchivedLedger
import com.example.business.ArchivedLedgerRow
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.InputStream
import java.util.Locale
import java.time.LocalDate
import java.util.zip.ZipFile

internal data class PickedLedgerArchive(val name: String, val mime: String, val file: File)

internal object LedgerArchiveReader {
  const val XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
  val mimeTypes = arrayOf("image/*", "application/pdf", "text/csv", "text/plain", "text/tab-separated-values",
    "application/csv", "application/vnd.ms-excel", XLSX, "application/octet-stream")

  fun copy(context: Context, source: Uri): PickedLedgerArchive {
    val resolver = context.contentResolver
    val name = resolver.query(source, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
      if (it.moveToFirst()) it.getString(0) else null
    } ?: "Uploaded record"
    val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val mime = when (extension) {
      "csv" -> "text/csv"
      "tsv", "txt" -> "text/plain"
      "xlsx" -> XLSX
      "pdf" -> "application/pdf"
      "xls" -> error("Save the Excel file as .xlsx or .csv, then upload it")
      else -> resolver.getType(source).orEmpty()
    }
    require(mime in listOf(XLSX, "text/csv", "text/plain", "text/tab-separated-values", "application/csv", "application/pdf") ||
      mime.startsWith("image/")) { "Choose an image, PDF, XLSX, CSV or TSV file" }
    val folder = File(context.filesDir, "ledger-uploads").apply { mkdirs() }
    val suffix = extension.takeIf { it.matches(Regex("[a-z0-9]{1,8}")) }.orEmpty()
    val file = File.createTempFile("record-", if (suffix.isBlank()) ".data" else ".$suffix", folder)
    try {
      requireNotNull(resolver.openInputStream(source)) { "Cannot read the selected file" }.use { input ->
        file.outputStream().use { output ->
          val buffer = ByteArray(16384)
          var total = 0L
          while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= 40L * 1024 * 1024) { "The selected file is larger than 40 MB" }
            output.write(buffer, 0, count)
          }
        }
      }
      return PickedLedgerArchive(name, mime, file)
    } catch (error: Exception) {
      file.delete()
      throw error
    }
  }

  suspend fun read(context: Context, archive: PickedLedgerArchive): List<ArchivedLedgerRow> {
    val rows = when {
      archive.mime == XLSX -> workbook(archive.file)
      archive.mime.startsWith("text/") || archive.mime == "application/csv" ->
        ArchivedLedger.rows(ArchivedLedger.delimited(archive.file.readText()))
      archive.mime == "application/pdf" -> {
        val first = readStudioSamplePdf(archive.file)
        try {
          require(first.pageCount <= 40) { "This PDF has more than 40 pages. Split it into smaller PDFs or enter rows manually." }
          val rows = recognize(first.firstPage)
          rows + (1 until first.pageCount).flatMap { page ->
            val next = readStudioSamplePdf(archive.file, page).firstPage
            try { recognize(next) } finally { next.recycle() }
          }
        } finally { first.firstPage.recycle() }
      }
      archive.mime.startsWith("image/") -> {
        val bitmap = StudioReferenceImport.decode(context, Uri.fromFile(archive.file))
        try { recognize(bitmap) } finally { bitmap.recycle() }
      }
      else -> error("Unsupported archive file")
    }
    require(rows.size <= 2500) { "This file contains more than 2,500 rows. Split it into smaller files." }
    return rows
  }

  private suspend fun recognize(bitmap: Bitmap): List<ArchivedLedgerRow> {
    val lines = StudioReferenceImport.recognize(bitmap, splitColumns = true).sortedBy { it.bounds.centerY() }
    if (lines.isEmpty()) return emptyList()
    val horizontal = mutableListOf<MutableList<ReferenceText>>()
    for (line in lines) {
      val row = horizontal.lastOrNull()
      if (row != null && kotlin.math.abs(row.first().bounds.centerY() - line.bounds.centerY()) <=
        minOf(row.first().bounds.height(), line.bounds.height()) * .52f) row.add(line)
      else horizontal.add(mutableListOf(line))
    }
    val cells = horizontal.map { row ->
      row.sortedBy { it.bounds.left }.flatMap { it.text.trim().split(Regex("\\s{2,}")) }
    }
    val parsed = ArchivedLedger.rows(cells)
    if (parsed.any { it.party.isNotBlank() }) return parsed.filter { it.party.isNotBlank() || it.amount.isNotBlank() }
    fun firstLabel(pattern: String): String = lines.firstNotNullOfOrNull {
      Regex("^($pattern)\\s*[:#-]\\s*(.+)$", RegexOption.IGNORE_CASE).find(it.text.trim())?.groupValues?.get(2)
    }.orEmpty()
    val party = firstLabel("name|party|customer|supplier")
    val amount = firstLabel("amount|grand total|total")
    val date = firstLabel("date")
    if (party.isNotBlank() || amount.isNotBlank()) {
      val description = firstLabel("item|description|particulars|details|note")
      return listOf(ArchivedLedgerRow(party, description.ifBlank { lines.joinToString("\n") { it.text } }, date, amount))
    }
    return listOf(ArchivedLedgerRow(item = lines.joinToString("\n") { it.text }))
  }

  private fun workbook(file: File): List<ArchivedLedgerRow> = ZipFile(file).use { zip ->
    val shared = mutableListOf<String>()
    zip.getEntry("xl/sharedStrings.xml")?.let { entry ->
      require(entry.size in 0..16_000_000) { "Excel shared strings are too large" }
      zip.getInputStream(entry).use { input ->
        val parser = xml(input)
        var text = StringBuilder()
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
          if (parser.eventType == XmlPullParser.START_TAG && parser.name == "si") text = StringBuilder()
          if (parser.eventType == XmlPullParser.START_TAG && parser.name == "t") text.append(parser.nextText())
          if (parser.eventType == XmlPullParser.END_TAG && parser.name == "si") shared.add(text.toString())
          parser.next()
        }
      }
    }
    val date1904 = zip.getEntry("xl/workbook.xml")?.let { entry ->
      require(entry.size in 0..1_000_000) { "Excel workbook metadata is too large" }
      zip.getInputStream(entry).use { input ->
        val parser = xml(input)
        while (parser.eventType != XmlPullParser.END_DOCUMENT &&
          !(parser.eventType == XmlPullParser.START_TAG && parser.name == "workbookPr")) parser.next()
        parser.eventType != XmlPullParser.END_DOCUMENT && parser.getAttributeValue(null, "date1904") in setOf("1", "true")
      }
    } == true
    val dateOrigin = if (date1904) LocalDate.of(1904, 1, 1) else LocalDate.of(1899, 12, 30)
    val sheets = zip.entries().asSequence().filter { it.name.matches(Regex("xl/worksheets/sheet[0-9]+\\.xml")) }.toList()
    require(sheets.isNotEmpty()) { "No readable Excel worksheets were found" }
    sheets.flatMap { entry ->
      require(entry.size in 0..16_000_000) { "Excel worksheet is too large" }
      zip.getInputStream(entry).use { input -> ArchivedLedger.rows(sheet(xml(input), shared), dateOrigin) }
    }
  }

  private fun xml(input: InputStream) = Xml.newPullParser().apply {
    setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
    setInput(input, null)
  }

  private fun sheet(parser: XmlPullParser, shared: List<String>): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    var column = 0
    var type = ""
    var value = ""
    var inCell = false
    while (parser.eventType != XmlPullParser.END_DOCUMENT) {
      if (parser.eventType == XmlPullParser.START_TAG) when (parser.name) {
        "row" -> row = mutableListOf()
        "c" -> {
          val ref = parser.getAttributeValue(null, "r").orEmpty()
          column = if (ref.isBlank()) row.size else ref.takeWhile { it in 'A'..'Z' }
            .fold(0) { index, letter -> index * 26 + (letter - 'A') + 1 } - 1
          type = parser.getAttributeValue(null, "t").orEmpty()
          value = ""
          inCell = true
        }
        "v" -> if (inCell) value = parser.nextText()
        "t" -> if (inCell && type == "inlineStr") value += parser.nextText()
      }
      if (parser.eventType == XmlPullParser.END_TAG) when (parser.name) {
        "c" -> {
          if (column in 0..16383) {
            while (row.size <= column) row.add("")
            row[column] = if (type == "s") value.toIntOrNull()?.let(shared::getOrNull).orEmpty() else value
          }
          inCell = false
        }
        "row" -> if (row.any(String::isNotBlank)) {
          rows.add(row)
          require(rows.size <= 2501) { "Excel worksheet contains more than 2,500 rows" }
        }
      }
      parser.next()
    }
    return rows
  }
}
