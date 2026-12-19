package com.example.util

import com.example.business.AppBrand
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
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
      sheet.append("</sheetData><headerFooter><oddHeader>&amp;C").append(xml(AppBrand.name))
        .append("</oddHeader><oddFooter>&amp;C").append(xml(AppBrand.footer))
        .append("</oddFooter></headerFooter></worksheet>")
      entry("xl/worksheets/sheet1.xml",sheet.toString())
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
    val file = File(context.cacheDir, ReportExportFormat.fileName(title, "pdf"))
    try {
      writePdf(file, title, rows)
    } catch (_: Exception) {
      file.delete()
      Toast.makeText(context, "Could not create the PDF report.", Toast.LENGTH_LONG).show()
      return
    }
    saveAndShare(context, file, "application/pdf", title)
  }

  internal const val PDF_PAGE_WIDTH = 595
  internal const val PDF_PAGE_HEIGHT = 842

  internal fun writePdf(file: File, title: String, rows: List<List<String>>) {
    val pdf = PdfDocument()
    var activePage: PdfDocument.Page? = null
    try {
      drawReportPages(title, rows, start = { number ->
        pdf.startPage(PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, number).create())
          .also { activePage = it }.canvas
      }, finish = {
        pdf.finishPage(checkNotNull(activePage))
        activePage = null
      })
      file.outputStream().use { pdf.writeTo(it) }
    } finally {
      try { activePage?.let(pdf::finishPage) }
      finally { pdf.close() }
    }
  }

  internal fun drawReportPages(
    title: String, rows: List<List<String>>, start: (Int) -> Canvas, finish: () -> Unit
  ) {
    val pageWidth = PDF_PAGE_WIDTH
    val pageHeight = PDF_PAGE_HEIGHT
    val margin = 32f
    val contentWidth = pageWidth - margin * 2f
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF173D39.toInt()
      textSize = 19f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF64748B.toInt(); textSize = 8.5f }
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFFFFFFF.toInt()
      textSize = 8.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF24323A.toInt(); textSize = 8f }
    val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF087B68.toInt() }
    val alternateFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF1F6F5.toInt() }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFDCE5E3.toInt(); strokeWidth = 0.7f }
    val columns = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
    val columnWidth = contentWidth / columns.toFloat()
    val headers = rows.firstOrNull().orEmpty()
    val dataRows = rows.drop(1)
    var pageNumber = 0
    var canvas: Canvas? = null
    var y = 0f

    fun layoutCell(value: String, paint: Paint, maxWidth: Float, lines: Int): StaticLayout {
      val clean = value.replace('\r', ' ').replace('\n', ' ').trim()
      return StaticLayout.Builder.obtain(clean, 0, clean.length, TextPaint(paint), maxWidth.toInt().coerceAtLeast(1))
        .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setIncludePad(false)
        .setMaxLines(lines)
        .setEllipsize(TextUtils.TruncateAt.END)
        .build()
    }

    fun drawCell(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
      val saved = canvas.save()
      canvas.translate(x, y)
      layout.draw(canvas)
      canvas.restoreToCount(saved)
    }

    val titleLayout = layoutCell(title, titlePaint, contentWidth, 2)
    val headerLayouts = headers.map { layoutCell(it, headerPaint, columnWidth - 12f, 2) }

    fun drawTableHeader() {
      val c = canvas ?: return
      if (headerLayouts.isEmpty()) return
      val rowTop = y
      val height = maxOf(28f, headerLayouts.maxOf { it.height } + 12f)
      c.drawRoundRect(margin, rowTop, pageWidth - margin, rowTop + height, 5f, 5f, headerFill)
      headerLayouts.forEachIndexed { index, layout ->
        drawCell(c, layout, margin + index * columnWidth + 6f, rowTop + 6f)
      }
      y += height + 6f
    }

    fun beginPage() {
      pageNumber += 1
      val c = start(pageNumber)
      canvas = c
      c.drawColor(0xFFFFFFFF.toInt())
      DocumentBranding.heading(c, pageWidth.toFloat(), 15f, 9f)
      drawCell(c, titleLayout, margin, 22f)
      val metaY = 22f + titleLayout.height + 15f
      c.drawText(SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date()), margin, metaY, metaPaint)
      c.drawLine(margin, metaY + 11f, pageWidth - margin, metaY + 11f, borderPaint)
      y = metaY + 24f
      drawTableHeader()
    }

    fun finishPage() {
      val c = canvas ?: return
      c.drawLine(margin, pageHeight - 34f, pageWidth - margin, pageHeight - 34f, borderPaint)
      c.drawText("Page $pageNumber", margin, pageHeight - 20f, metaPaint)
      DocumentBranding.footer(c, pageWidth.toFloat(), pageHeight - 20f, 8.5f)
      finish()
      canvas = null
    }

    beginPage()
    if (dataRows.isEmpty()) {
      canvas!!.drawText("No records available for this report.", margin, y + 12f, bodyPaint)
      y += 28f
    } else {
      dataRows.forEachIndexed { rowIndex, row ->
        val cells = (0 until columns).map { row.getOrNull(it).orEmpty() }
        val layouts = cells.map { layoutCell(it, bodyPaint, columnWidth - 12f, 4) }
        val rowHeight = maxOf(24f, (layouts.maxOfOrNull { it.height } ?: 0) + 12f)
        if (y + rowHeight > pageHeight - 48f) {
          finishPage()
          beginPage()
        }
        val c = canvas!!
        if (rowIndex % 2 == 1) {
          c.drawRect(margin, y, pageWidth - margin, y + rowHeight, alternateFill)
        }
        layouts.forEachIndexed { column, layout ->
          drawCell(c, layout, margin + column * columnWidth + 6f, y + 6f)
          if (column > 0) {
            val dividerX = margin + column * columnWidth
            c.drawLine(dividerX, y, dividerX, y + rowHeight, borderPaint)
          }
        }
        y += rowHeight
        c.drawLine(margin, y, pageWidth - margin, y, borderPaint)
      }
    }
    finishPage()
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
