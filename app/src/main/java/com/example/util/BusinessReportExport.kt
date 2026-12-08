package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExportFormat {
  fun csv(rows: List<List<String>>): String = "\uFEFF" + rows.joinToString("\r\n") { row ->
    row.joinToString(",") { value -> "\"${value.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ")}\"" }
  }

  fun xlsx(rows: List<List<String>>): ByteArray {
    val output=java.io.ByteArrayOutputStream()
    fun xml(value:String)=value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;")
    fun column(index:Int):String { var n=index+1;var out="";while(n>0){val r=(n-1)%26;out=('A'.code+r).toChar()+out;n=(n-1)/26};return out }
    java.util.zip.ZipOutputStream(output).use { zip ->
      fun entry(name:String,value:String){zip.putNextEntry(java.util.zip.ZipEntry(name));zip.write(value.toByteArray(Charsets.UTF_8));zip.closeEntry()}
      entry("[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>""")
      entry("_rels/.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
      entry("xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Report" sheetId="1" r:id="rId1"/></sheets></workbook>""")
      entry("xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>""")
      entry("xl/styles.xml", """<?xml version="1.0" encoding="UTF-8"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="1"><font><sz val="11"/><name val="Aptos"/></font></fonts><fills count="1"><fill><patternFill patternType="none"/></fill></fills><borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>""")
      val sheet=StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>")
      rows.forEachIndexed { rowIndex,row ->
        val rowNumber=rowIndex+1;sheet.append("<row r=\"").append(rowNumber).append("\">")
        row.forEachIndexed { columnIndex,value ->
          val ref=column(columnIndex)+rowNumber
          val numeric=value.toDoubleOrNull()?.takeIf{it.isFinite()}
          if(numeric!=null && value.trim().matches(Regex("-?(0|[1-9][0-9]*)(\\.[0-9]+)?"))) sheet.append("<c r=\"").append(ref).append("\"><v>").append(numeric).append("</v></c>")
          else sheet.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(xml(value)).append("</t></is></c>")
        }
        sheet.append("</row>")
      }
      sheet.append("</sheetData></worksheet>");entry("xl/worksheets/sheet1.xml",sheet.toString())
    }
    return output.toByteArray()
  }

  fun fileName(prefix: String, extension: String): String {
    val safe = prefix.replace(Regex("[^A-Za-z0-9_-]"), "_").trim('_').ifBlank { "Business_Report" }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    return "${safe}_$stamp.$extension"
  }
}

object BusinessReportExport {
  fun exportCsv(context: Context, title: String, rows: List<List<String>>) {
    val file = File(context.cacheDir, ReportExportFormat.fileName(title, "csv"))
    file.writeText(ReportExportFormat.csv(rows), Charsets.UTF_8)
    saveAndShare(context, file, "text/csv", title)
  }

  fun exportXlsx(context: Context, title: String, rows: List<List<String>>) {
    val file=File(context.cacheDir,ReportExportFormat.fileName(title,"xlsx"))
    file.writeBytes(ReportExportFormat.xlsx(rows))
    saveAndShare(context,file,"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",title)
  }

  fun exportPdf(context: Context, title: String, rows: List<List<String>>) {
    val pdf = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 38f
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF173D39.toInt(); textSize = 20f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF087B68.toInt(); textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF24323A.toInt(); textSize = 9f }
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE2E8F0.toInt(); strokeWidth = 1f }
    var pageNumber = 0
    var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, ++pageNumber).create())
    var canvas = page.canvas
    var y = 52f
    canvas.drawText(title, margin, y, titlePaint); y += 23f
    canvas.drawText(SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date()), margin, y, bodyPaint); y += 25f
    rows.forEachIndexed { index, row ->
      if (y > pageHeight - 48f) {
        pdf.finishPage(page)
        page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, ++pageNumber).create())
        canvas = page.canvas
        y = 48f
      }
      val paint = if (index == 0) headerPaint else bodyPaint
      val text = row.joinToString("   •   ")
      val maxChars = 105
      text.chunked(maxChars).forEach { part ->
        canvas.drawText(part, margin, y, paint)
        y += if (index == 0) 19f else 16f
      }
      canvas.drawLine(margin, y - 5f, pageWidth - margin, y - 5f, linePaint)
      y += 4f
    }
    pdf.finishPage(page)
    val file = File(context.cacheDir, ReportExportFormat.fileName(title, "pdf"))
    file.outputStream().use { pdf.writeTo(it) }
    pdf.close()
    saveAndShare(context, file, "application/pdf", title)
  }

  private fun saveAndShare(context: Context, source: File, mime: String, title: String) {
    try {
      val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
          put(MediaStore.Downloads.DISPLAY_NAME, source.name)
          put(MediaStore.Downloads.MIME_TYPE, mime)
          put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Arshad Finance/Reports")
          put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val saved = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("Could not create report in Downloads")
        try {
          resolver.openOutputStream(saved, "w")?.use { out -> source.inputStream().use { it.copyTo(out) } } ?: error("Could not write report")
          resolver.update(saved, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
          saved
        } catch (error: Exception) { resolver.delete(saved, null, null); throw error }
      } else FileProvider.getUriForFile(context, context.packageName + ".fileprovider", source)
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, title)
        clipData = android.content.ClipData.newUri(context.contentResolver, title, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(Intent.createChooser(intent, "Share $title").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Toast.makeText(context, "Saved to Downloads/Arshad Finance/Reports", Toast.LENGTH_LONG).show()
    } catch (error: Exception) {
      Toast.makeText(context, error.message ?: "Report export failed", Toast.LENGTH_LONG).show()
    }
  }
}
