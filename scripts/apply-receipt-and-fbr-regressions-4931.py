
from pathlib import Path
import sys
root=Path(sys.argv[1])

def patch(rel, old, new, label):
    p=root/rel
    s=p.read_text(encoding="utf-8")
    if old in s: s=s.replace(old,new,1)
    elif new not in s: raise SystemExit("Missing patch anchor: "+label+" ("+rel+")")
    p.write_text(s,encoding="utf-8")
    print("PATCH",label)

# Reusable, testable FBR math: only tax amounts persisted on real invoices count.
helper='''package com.example.business

import com.example.data.model.Invoice
import com.example.data.model.InvoiceItemEntry

object FbrTaxReportMath {
  fun totalRecordedTax(invoices: List<Invoice>): Double =
    invoices.sumOf { it.taxAmount.takeIf { amount -> amount.isFinite() && amount > 0.0 } ?: 0.0 }

  fun taxForItem(invoice: Invoice, item: InvoiceItemEntry): Double {
    val savedTax = invoice.taxAmount.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
    val items = invoice.parseItems()
    val base = invoice.subtotal.takeIf { it > 0.0 } ?: items.sumOf { it.total }
    return if (base > 0.0 && item.total > 0.0) savedTax * item.total / base else 0.0
  }
}
'''
(root/"app/src/main/java/com/example/business/FbrTaxReportMath.kt").write_text(helper,encoding="utf-8")
patch("app/src/main/java/com/example/ui/dialogs/FbrTaxReportDialog.kt",
'''  fun computeTax(invList: List<Invoice>): Double =
    invList.sumOf { inv -> inv.taxAmount.takeIf { it.isFinite() && it > 0.0 } ?: 0.0 }''',
'''  fun computeTax(invList: List<Invoice>): Double = com.example.business.FbrTaxReportMath.totalRecordedTax(invList)''',
"FBR uses testable saved-tax calculator")
patch("app/src/main/java/com/example/ui/dialogs/FbrTaxReportDialog.kt",
'''      val savedTax = inv.taxAmount.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
      val base = inv.subtotal.takeIf { it > 0.0 } ?: items.sumOf { it.total }
      for (item in items) {
        val lineTax = if (base > 0.0 && item.total > 0.0) savedTax * item.total / base else 0.0''',
'''      for (item in items) {
        val lineTax = com.example.business.FbrTaxReportMath.taxForItem(inv, item)''',
"FBR item tax allocation")
# Remove unused estimate naming and keep report honest.
patch("app/src/main/java/com/example/ui/dialogs/FbrTaxReportDialog.kt",
'''  // Net payable calculation (Standard shop sales tax payable)
  // Input tax credit estimated at 40% of sales tax (from procurement / wholesale invoices)
  val netTaxPayable = totalTaxCollected''',
'''  // Supplier input-tax credits are not reconciled by this report.
  val netTaxPayable = totalTaxCollected''',
"FBR report calculation disclaimer")
# Never ship fake registration values as defaults or demo data.
patch("app/src/main/java/com/example/data/model/AppConfig.kt",
'''  val ntnNumber: String = "NTN-892341-PK",
  val fbrPosId: String = "POS-98421"''',
'''  val ntnNumber: String = "",
  val fbrPosId: String = ""''',
"Remove fictitious FBR identifiers")
patch("app/src/main/java/com/example/ui/FinanceViewModel.kt",
'''        ntnNumber = "NTN-892341-PK"''',
'''        ntnNumber = ""''',
"Remove demo NTN")

# Use the same configured tax rate and persistent setting in both checkout paths.
patch("app/src/main/java/com/example/ui/screens/PosCounterScreen.kt",
'''Text("FBR Sales Tax (18% GST)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text("Append simulated FBR POS token & tax", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)''',
'''Text("FBR Sales Tax (\u0024{"%.2f".format(configuredTaxRate)}%)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text("Uses the configured business tax rate", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)''',
"Remove mock FBR token copy")
patch("app/src/main/java/com/example/ui/screens/PremiumCheckout.kt",
'''  val taxRate = state.businessProfile.fbrTaxRatePercent / 100.0
  val taxAmount = if (tax) (subtotal - cut).coerceAtLeast(0.0) * taxRate else 0.0''',
'''  val configuredTaxRate = state.businessProfile.fbrTaxRatePercent.takeIf { it.isFinite() && it > 0.0 } ?: 18.0
  val taxRate = configuredTaxRate / 100.0
  val taxAmount = if (tax) (subtotal - cut).coerceAtLeast(0.0) * taxRate else 0.0''',
"Premium checkout configured tax fallback")

# Home dashboard search: one line, theme-aware, clearable, and stable width.
p=root/"app/src/main/java/com/example/ui/screens/HomeScreen.kt"
s=p.read_text(encoding="utf-8")
if "import androidx.compose.material.icons.filled.Close" not in s:
    s=s.replace("import androidx.compose.material.icons.filled.Add\n","import androidx.compose.material.icons.filled.Add\nimport androidx.compose.material.icons.filled.Close\n",1)
if "import androidx.compose.ui.text.style.TextOverflow" not in s:
    s=s.replace("import androidx.compose.ui.text.font.FontWeight\n","import androidx.compose.ui.text.font.FontWeight\nimport androidx.compose.ui.text.style.TextOverflow\n",1)
old='''        placeholder = { Text(if (isUrdu) "لین دین، گاہک یا نوٹ تلاش کریں..." else "Search transactions, notes...", fontSize = 13.sp, color = Color(0xFF94A3B8)) },
        leadingIcon = {
          Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF94A3B8))
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),'''
new='''        placeholder = { Text(if (isUrdu) "لین دین، گاہک یا نوٹ تلاش کریں..." else "Search transactions, notes...", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary) },
        trailingIcon = { if (searchQuery.isNotEmpty()) IconButton(onClick = { searchQuery = ""; onSearchQueryChanged("") }) { Icon(Icons.Default.Close, contentDescription = if (isUrdu) "تلاش صاف کریں" else "Clear search") } },
        singleLine = true,
        maxLines = 1,
        shape = RoundedCornerShape(22.dp),'''
if old in s: s=s.replace(old,new,1)
elif new not in s: raise SystemExit("Home dashboard search anchor missing")
p.write_text(s,encoding="utf-8")

# Khata ledger receipts: one button per entry, and the top receipt action is a single transaction.
p=root/"app/src/main/java/com/example/ui/dialogs/PremiumCustomerDetailDialog.kt"
s=p.read_text(encoding="utf-8")
anchor='''  val ledgerRows=ledgerEntries.map { entry -> runningBalance += if(entry.kind=="CUSTOMER_DEBIT") entry.amount else -entry.amount; entry to runningBalance }'''
helper=anchor+'''
  fun shareLedgerReceipt(entry: com.example.business.BusinessRecord, balance: Double) {
    val debit = entry.kind == "CUSTOMER_DEBIT"
    val date = java.text.SimpleDateFormat("dd MMM yyyy • hh:mm a", java.util.Locale("en","PK"))
      .apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(java.util.Date(entry.createdAt))
    val receipt = buildString {
      appendLine(businessProfile.businessName)
      appendLine(label("KHATA TRANSACTION RECEIPT", "کھاتہ لین دین کی رسید"))
      appendLine(label("Receipt Ref: ", "رسید حوالہ: ") + "KH-" + entry.id.takeLast(8).uppercase())
      appendLine(label(if(isSupplier) "Supplier: " else "Customer: ", if(isSupplier) "سپلائر: " else "گاہک: ") + customer.name)
      appendLine(label("Transaction: ", "لین دین: ") + if(debit) label("Debit / payable", "ادھار / واجب الادا") else label("Credit / payment received", "جمع / رقم وصول"))
      appendLine(label("Amount: ", "رقم: ") + money(entry.amount))
      appendLine(label("Date: ", "تاریخ: ") + date)
      if (entry.title.isNotBlank()) appendLine(label("Details: ", "تفصیل: ") + entry.title)
      appendLine(label("Running balance: ", "مسلسل بقایا: ") + money(balance))
      appendLine("Stamp: " + if(debit) "DUE" else "RECEIVED")
    }
    ThermalReceiptImage.shareKhataStatement(context, label("Khata Transaction Receipt", "کھاتہ لین دین کی رسید"), receipt)
  }'''
if anchor in s: s=s.replace(anchor,helper,1)
elif "fun shareLedgerReceipt(" not in s: raise SystemExit("Khata ledger rows anchor missing")
marker=s.index("      val latest=bills.firstOrNull()")
start=s.rfind("    OutlinedButton",0,marker)
end=s.index('\n    Text(label("Dated ledger',marker)
if start<0: raise SystemExit("Khata receipt button start missing")
new_button='''    OutlinedButton(onClick = {
      val latestEntry = ledgerRows.lastOrNull()
      if (latestEntry != null) shareLedgerReceipt(latestEntry.first, latestEntry.second)
      else {
        val latestBill = bills.firstOrNull()
        if (latestBill != null) {
          val receipt = buildString {
            appendLine(businessProfile.businessName)
            appendLine(label("KHATA BILL RECEIPT", "کھاتہ بل رسید"))
            appendLine(label("Customer: ", "گاہک: ") + customer.name)
            appendLine(label("Bill No: ", "بل نمبر: ") + latestBill.invoiceNumber)
            appendLine(label("Bill total: ", "کل بل: ") + money(latestBill.netTotal()))
            appendLine(label("Received: ", "وصول شدہ: ") + money(latestBill.amountPaid))
            appendLine(label("Bill due: ", "بل بقایا: ") + money(latestBill.remainingBalance))
            appendLine(label("Date: ", "تاریخ: ") + java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(latestBill.dateMillis)))
            appendLine("Stamp: " + if (latestBill.remainingBalance <= 0.0) "PAID" else "DUE")
          }
          ThermalReceiptImage.shareKhataStatement(context, label("Khata Bill Receipt", "کھاتہ بل رسید"), receipt)
        }
      }
    }, enabled = ledgerRows.isNotEmpty() || bills.isNotEmpty(), modifier = Modifier.fillMaxWidth().testTag("khata_share_receipt")) {
      Icon(Icons.Default.ReceiptLong, null); Spacer(Modifier.width(8.dp)); Text(label("Share Latest Transaction Receipt", "آخری لین دین کی رسید شیئر کریں"))
    }'''
s=s[:start]+new_button+s[end:]
row_old='''          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){Text(label("Running balance: ","مسلسل بقایا: ")+money(balance),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelMedium)}'''
row_new='''          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
            Text(label("Running balance: ","مسلسل بقایا: ")+money(balance),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelMedium)
            TextButton(onClick = { shareLedgerReceipt(entry, balance) }) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(4.dp)); Text(label("Receipt","رسید")) }
          }'''
if row_old in s: s=s.replace(row_old,row_new,1)
elif "shareLedgerReceipt(entry, balance)" not in s: raise SystemExit("Khata individual receipt row anchor missing")
p.write_text(s,encoding="utf-8")
print("PATCH Khata single-transaction receipts")

# Add explicit stamp to each Roznamcha transaction receipt (statement sharing remains separate).
patch("app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt",
'''appendLine(text("Account: ","اکاؤنٹ: ")+tx.accountName);if(tx.note.isNotBlank()) appendLine(text("Description: ","تفصیل: ")+tx.note)''',
'''appendLine(text("Account: ","اکاؤنٹ: ")+tx.accountName);appendLine("Stamp: "+if(incoming) "RECEIVED" else "PAID");if(tx.note.isNotBlank()) appendLine(text("Description: ","تفصیل: ")+tx.note)''',
"Roznamcha transaction stamp")

# Draw a visible neutral PAID/DUE badge on Product/Service invoice images.
patch("app/src/main/java/com/example/util/ThermalReceiptImage.kt",
'''    val bmp=Bitmap.createBitmap(720,layout.height+88,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(bmp);canvas.drawColor(Color.WHITE);val accent=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=accentColor};canvas.drawRect(0f,0f,720f,14f,Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(55,65,62) });canvas.save();canvas.translate(44f,44f);layout.draw(canvas);canvas.restore()
    return bmp''',
'''    val bmp=Bitmap.createBitmap(720,layout.height+150,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(bmp);canvas.drawColor(Color.WHITE);canvas.drawRect(0f,0f,720f,14f,Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(55,65,62) });canvas.save();canvas.translate(44f,44f);layout.draw(canvas);canvas.restore()
    val stampText=if(invoice.remainingBalance<=0.000001) "PAID / وصول شدہ" else "DUE / بقایا"
    val stampBorder=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(65,72,69); style=Paint.Style.STROKE; strokeWidth=3f }
    val stampPaint=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(55,65,62); textSize=27f; typeface=Typeface.create("sans-serif",Typeface.BOLD); textAlign=Paint.Align.CENTER }
    val stampRect=RectF(44f,layout.height+68f,360f,layout.height+126f)
    canvas.drawRoundRect(stampRect,10f,10f,stampBorder)
    canvas.drawText(stampText,stampRect.centerX(),stampRect.centerY()+9f,stampPaint)
    return bmp''',
"Product receipt stamp rendering")
# Generic Khata/Roznamcha/Service receipt renderer recognizes Stamp: rows and draws a monochrome badge.
patch("app/src/main/java/com/example/util/ThermalReceiptImage.kt",
'''      if(i==totalIndex) {
        val bg=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(239,241,240) }''',
'''      val isStamp = k.contains("stamp", true) || v.contains("PAID", true) || v.contains("RECEIVED", true) || v.contains("DUE", true)
      if (isStamp) {
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(65,72,69); style=Paint.Style.STROKE; strokeWidth=3f }
        val stampPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(55,65,62); textSize=25f; typeface=Typeface.create("sans-serif",Typeface.BOLD) }
        val rect = RectF(margin,y-10f,width-margin,y+54f)
        canvas.drawRoundRect(rect,12f,12f,border)
        val stampText = v.ifBlank { k }.uppercase(Locale.ROOT)
        val stampLayout = StaticLayout.Builder.obtain(stampText,0,stampText.length,stampPaint,width-2*margin.toInt()-28).setAlignment(Layout.Alignment.ALIGN_CENTER).setTextDirection(direction).setIncludePad(true).build()
        canvas.save(); canvas.translate(margin+14f,y-3f); stampLayout.draw(canvas); canvas.restore()
        y += 72f
      } else if(i==totalIndex) {
        val bg=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(239,241,240) }''',
"Khata/Roznamcha stamp rendering")

# Service receipts use the same monochrome image renderer rather than emoji-heavy text share.
p=root/"app/src/main/java/com/example/ui/screens/ServicesScreen.kt"
s=p.read_text(encoding="utf-8")
s=s.replace('color = if (isPaid) Color(0xFFDCFCE7) else Color(0xFFFEE2E2)','color = Color.White',1)
s=s.replace('border = androidx.compose.foundation.BorderStroke(2.dp, if (isPaid) Color(0xFF16A34A) else Color(0xFFDC2626))','border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF475569))',1)
s=s.replace('color = if (isPaid) Color(0xFF16A34A) else Color(0xFFDC2626)','color = Color(0xFF374151)',1)
s=s.replace('color = if (isPaid) Color(0xFF15803D) else Color(0xFFB91C1C)','color = Color(0xFF475569)',1)
start=s.index('            val stampText = if (isPaid)')
end=s.index('\n          },',start)
new='''            val serviceReceipt = buildString {
              appendLine(bioData.shopName)
              if (bioData.address.isNotBlank()) appendLine(bioData.address)
              if (bioData.phone.isNotBlank()) appendLine(bioData.phone)
              appendLine("SERVICE INVOICE / سروس رسید")
              appendLine("Service: " + if (isUrdu && service.urduName.isNotBlank()) service.urduName else service.name)
              appendLine("Amount: $currency ${service.effectivePrice.toInt()}")
              appendLine("Date: " + java.text.SimpleDateFormat("dd MMM yyyy • hh:mm a", java.util.Locale("en","PK")).format(java.util.Date()))
              appendLine("Stamp: " + if (isPaid) "PAID" else "DUE")
              if (!isPaid) appendLine("Outstanding: $currency ${service.effectivePrice.toInt()}")
              appendLine("Thank you / شکریہ")
            }
            com.example.util.ThermalReceiptImage.shareKhataStatement(context, if (isUrdu) "Service Receipt / سروس رسید" else "Service Receipt", serviceReceipt)'''
s=s[:start]+new+s[end:]
p.write_text(s,encoding="utf-8")
print("PATCH Service receipt image shares")

patch("app/src/main/java/com/example/ui/screens/HomeScreen.kt",
'''      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)''',
'''      .fillMaxSize()
      .testTag("home_dashboard_list")
      .background(MaterialTheme.colorScheme.background)''',
"Home dashboard list scroll test hook")

# Regression coverage for saved-tax calculations and stamped monochrome Khata receipt generation.
test='''package com.example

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
      "My Shop\\nReceipt Ref: KH-001\\nAmount: Rs 250\\nStamp: PAID")
    val bitmap=BitmapFactory.decodeFile(file.absolutePath)
    assertNotNull(bitmap)
    assertEquals(720,bitmap.width)
    assertTrue(bitmap.height>300)
    bitmap.recycle()
  }
}
'''
(root/"app/src/test/java/com/example/FbrTaxReportRegressionTest.kt").write_text(test,encoding="utf-8")
print("PATCH FBR and receipt regression tests")


# Remove the same unsupported 35% input-credit estimate from the Home dashboard.
patch("app/src/main/java/com/example/ui/screens/HomeScreen.kt",
'''  val netTaxPayable = (monthTax * 0.65).coerceAtLeast(0.0)''',
'''  val netTaxPayable = monthTax''',
"Home tax total uses recorded invoices only")
patch("app/src/main/java/com/example/ui/screens/HomeScreen.kt",
'''text = if (isUrdu) "حکومت کو قابل ادا سیلز ٹیکس (Net Tax to Pay):" else "Net Tax Payable to FBR:",''',
'''text = if (isUrdu) "محفوظ شدہ سیلز ٹیکس (ان پٹ کریڈٹ سے پہلے):" else "Recorded Sales Tax (before input credits):",''',
"Home tax label")
patch("app/src/main/java/com/example/ui/screens/PremiumCheckout.kt",
'''Text(state.word("Sales tax (${state.businessProfile.fbrTaxRatePercent}%)", "سیلز ٹیکس (${state.businessProfile.fbrTaxRatePercent}%)"), Modifier.weight(1f))''',
'''Text(state.word("Sales tax (${"%.2f".format(configuredTaxRate)}%)", "سیلز ٹیکس (${"%.2f".format(configuredTaxRate)}%)"), Modifier.weight(1f))''',
"Premium checkout displays applied tax rate")


home_test='''package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.model.AppLanguage
import com.example.ui.FinanceUiState
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
class HomeSearchRegressionTest {
  @get:Rule val compose=createComposeRule()
  @Test fun dashboardSearchCanBeEnteredAndCleared() {
    var changed="unchanged"
    compose.setContent {
      MyApplicationTheme {
        HomeScreen(FinanceUiState(appLanguage=AppLanguage.ENGLISH),{},{},{},{},
          onFilterSelected={},onSearchQueryChanged={changed=it},onTransactionClick={},onAddNewClick={})
      }
    }
    compose.onNodeWithTag("home_dashboard_list").performScrollToNode(hasTestTag("home_search_transactions"))
    val field=compose.onNodeWithTag("home_search_transactions")
    field.assertExists().performTextInput("Ali Traders")
    assertEquals("Ali Traders",changed)
    compose.onNodeWithContentDescription("Clear search").performClick()
    assertEquals("",changed)
  }
}
'''
(root/"app/src/test/java/com/example/HomeSearchRegressionTest.kt").write_text(home_test,encoding="utf-8")
print("PATCH Home search interaction regression test")
