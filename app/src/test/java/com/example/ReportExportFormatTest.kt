package com.example

import com.example.util.ReportExportFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportExportFormatTest {
  @Test fun csvKeepsUrduAndEscapesQuotesAndCommas() {
    val csv = ReportExportFormat.csv(listOf(listOf("Name", "Amount"), listOf("علی, خان", "\"125\"")))
    assertTrue(csv.startsWith("\uFEFF"))
    assertTrue(csv.contains("\"علی, خان\""))
    assertTrue(csv.contains("\"\"125\"\""))
  }

  @Test fun xlsxIsAnOpenXmlWorkbookAndKeepsUrdu() {
    val bytes=ReportExportFormat.xlsx(listOf(listOf("Name","Amount"),listOf("علی خان","1250.50")))
    val zip=java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(bytes))
    val entries=mutableMapOf<String,String>()
    while(true){val entry=zip.nextEntry?:break;entries[entry.name]=zip.readBytes().toString(Charsets.UTF_8);zip.closeEntry()}
    assertTrue(entries.containsKey("[Content_Types].xml"))
    assertTrue(entries.containsKey("xl/workbook.xml"))
    assertTrue(entries["xl/worksheets/sheet1.xml"].orEmpty().contains("علی خان"))
    assertTrue(entries["xl/worksheets/sheet1.xml"].orEmpty().contains("<v>1250.5</v>"))
  }

  @Test fun fileNamesAreSafeAndIncludeExtension() {
    val name = ReportExportFormat.fileName("Sales / Profit", "pdf")
    assertTrue(name.startsWith("Sales___Profit_"))
    assertTrue(name.endsWith(".pdf"))
  }
}
