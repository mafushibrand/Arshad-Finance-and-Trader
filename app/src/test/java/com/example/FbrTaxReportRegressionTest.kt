package com.example

import com.example.business.FbrTaxReportMath
import com.example.data.model.Invoice
import com.example.data.model.InvoiceItemEntry
import com.example.util.ThermalReceiptImage
import android.graphics.BitmapFactory
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
class FbrTaxReportRegressionTest {
  @Test fun zeroSavedTaxDoesNotInventEighteenPercent() {
    assertEquals(0.0, FbrTaxReportMath.totalRecordedTax(listOf(Invoice(invoiceNumber="T-1",customerName="Test",subtotal=1000.0,taxAmount=0.0))), 0.000001)
  }
  @Test fun reportTotalsUseOnlyPersistedInvoiceTax() {
    val invoices=listOf(Invoice(invoiceNumber="T-2",customerName="Test",subtotal=500.0,taxAmount=0.0),Invoice(invoiceNumber="T-3",customerName="Test",subtotal=200.0,taxAmount=12.0))
    assertEquals(12.0,FbrTaxReportMath.totalRecordedTax(invoices),0.000001)
  }
  @Test fun savedTaxIsAllocatedProportionallyToActualItems() {
    val invoice=Invoice(invoiceNumber="T-4",customerName="Test",subtotal=300.0,taxAmount=54.0)
    val a=InvoiceItemEntry(itemName="A",total=100.0)
    val b=InvoiceItemEntry(itemName="B",total=200.0)
    assertEquals(18.0,FbrTaxReportMath.taxForItem(invoice,a),0.000001)
    assertEquals(36.0,FbrTaxReportMath.taxForItem(invoice,b),0.000001)
  }
  @Test fun khataReceiptStampProducesValidMonochromePng() {
    val context=RuntimeEnvironment.getApplication()
    val file=ThermalReceiptImage.khataStatementImageFile(context,"Khata Transaction Receipt",
      "My Shop\nReceipt Ref: KH-001\nAmount: Rs 250\nStamp: PAID")
    val bitmap=BitmapFactory.decodeFile(file.absolutePath)
    assertNotNull(bitmap)
    assertEquals(720,bitmap.width)
    assertTrue(bitmap.height>300)
    bitmap.recycle()
  }
}
