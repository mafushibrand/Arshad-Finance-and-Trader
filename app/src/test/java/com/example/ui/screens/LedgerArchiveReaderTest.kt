package com.example.ui.screens

import androidx.test.core.app.ApplicationProvider
import com.example.business.ArchivedLedger
import com.example.business.ArchivedLedgerRow
import com.example.util.ReportExportFormat
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class LedgerArchiveReaderTest {
  @Test
  fun quotedCsvAndSeparateDebitCreditPreserveNamesAndItems() {
    val csv = "\uFEFFName,Item,Date,Debit,Credit\r\nAli,\"Case, blue\",2026-12-12,500,0\r\n,Return,2026-12-13,0,100\r\nTotal,,,500,100"
    assertEquals(listOf(
      ArchivedLedgerRow("Ali", "Case, blue", "2026-12-12", "500", "Paid / Debit"),
      ArchivedLedgerRow("Ali", "Return", "2026-12-13", "100", "Received / Credit")
    ), ArchivedLedger.rows(ArchivedLedger.delimited(csv)))
  }

  @Test
  fun xlsxReaderRecoversSeparateRowsFromTheAppExport() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val file = File.createTempFile("ledger-test-", ".xlsx", context.cacheDir)
    try {
      file.writeBytes(ReportExportFormat.xlsx(listOf(
        listOf("Name", "Item", "Date", "Amount", "Type"),
        listOf("Amina", "Order", "2026-12-15", "400", "Received"),
        listOf("Amina", "Return", "2026-12-16", "25.5", "Paid")
      )))
      assertEquals(listOf(
        ArchivedLedgerRow("Amina", "Order", "2026-12-15", "400.0", "Received"),
        ArchivedLedgerRow("Amina", "Return", "2026-12-16", "25.5", "Paid")
      ), LedgerArchiveReader.read(context, PickedLedgerArchive("ledger.xlsx", LedgerArchiveReader.XLSX, file)))
    } finally { file.delete() }
  }
}
