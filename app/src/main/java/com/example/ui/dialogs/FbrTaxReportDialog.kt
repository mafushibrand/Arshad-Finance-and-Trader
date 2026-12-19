package com.example.ui.dialogs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.business.AppBrand
import com.example.business.FbrTaxReportMath
import com.example.data.model.AppLanguage
import com.example.data.model.Invoice
import com.example.util.BusinessReportExport
import java.util.Calendar
import java.util.Locale

private data class RecordedProductTax(
  val name: String, val quantity: Double, val unit: String, val sales: Double, val tax: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FbrTaxReportDialog(
  invoices: List<Invoice>, shopName: String, ownerName: String, ntnNumber: String = "", fbrPosId: String = "",
  currencySymbol: String = "Rs", appLanguage: AppLanguage = AppLanguage.URDU, onDismiss: () -> Unit
) {
  val context = LocalContext.current
  fun w(en: String, ur: String) = if (appLanguage == AppLanguage.URDU) ur else en
  fun money(amount: Double) = String.format(Locale.US, "%s %,.2f", currencySymbol, amount)
  var period by rememberSaveable { mutableIntStateOf(0) }
  val labels = listOf(w("All dates", "تمام تاریخیں"), w("Today", "آج"), w("Last 7 days", "گزشتہ ۷ دن"), w("This month", "رواں ماہ"), w("Calendar year", "کیلنڈر سال"))
  val now = remember { System.currentTimeMillis() }
  val range = remember(period, now) {
    val day = Calendar.getInstance().apply {
      timeInMillis = now
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    when (period) {
      1 -> day.timeInMillis
      2 -> day.apply { add(Calendar.DAY_OF_MONTH, -6) }.timeInMillis
      3 -> day.apply { set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
      4 -> day.apply { set(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
      else -> 0L
    }..now
  }
  val selected = remember(invoices, range) { invoices.filter { it.dateMillis in range } }
  val products = remember(selected) {
    val grouped = linkedMapOf<Pair<String, String>, RecordedProductTax>()
    for (invoice in selected) for (item in invoice.parseItems()) {
      val key = (item.itemId?.takeIf { it > 0L }?.toString() ?: item.itemName) to item.unit
      val old = grouped[key]
      val tax = FbrTaxReportMath.taxForItem(invoice, item)
      grouped[key] = RecordedProductTax(item.itemName, item.quantity + (old?.quantity ?: 0.0),
        item.unit, item.total + (old?.sales ?: 0.0), tax + (old?.tax ?: 0.0))
    }
    grouped.values.sortedByDescending { it.tax }
  }
  val totalTax = FbrTaxReportMath.totalRecordedTax(selected)
  val summaryTitle = w("Recorded sales tax", "محفوظ شدہ سیلز ٹیکس")
  val exportTitle = listOf(AppBrand.distinctIssuer(shopName), summaryTitle, labels[period]).filter(String::isNotBlank).joinToString(" • ")
  val productLabel = w("Product", "پروڈکٹ")
  val qtyLabel = w("Quantity", "تعداد")
  val salesLabel = w("Recorded sales", "درج شدہ فروخت")
  val export = listOf(listOf(productLabel, qtyLabel, w("Unit", "اکائی"), salesLabel, summaryTitle)) +
    products.map { listOf(it.name, it.quantity.toString(), it.unit, it.sales.toString(), it.tax.toString()) } +
    listOf(listOf(w("Invoice total tax", "انوائسز کا کل ٹیکس"), "", "", "", totalTax.toString()))
  val registration = listOf(ownerName, ntnNumber.takeIf(String::isNotBlank)?.let { "NTN $it" }.orEmpty(),
    fbrPosId.takeIf(String::isNotBlank)?.let { "POS $it" }.orEmpty()).filter(String::isNotBlank).joinToString(" • ")

  Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
    Scaffold(Modifier.fillMaxSize().testTag("fbr_tax_report_dialog"),
      topBar = {
        TopAppBar(title = { Text(w("Sales tax report", "سیلز ٹیکس رپورٹ")) },
          navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, w("Close", "بند کریں")) } })
      },
      bottomBar = {
        Surface(tonalElevation = 2.dp) {
          Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { BusinessReportExport.exportPdf(context, exportTitle, export) },
              modifier = Modifier.weight(1f)) { Text(w("Share PDF", "PDF شیئر کریں")) }
            OutlinedButton(onClick = { BusinessReportExport.exportXlsx(context, exportTitle, export) },
              modifier = Modifier.weight(1f)) { Text(w("Share Excel", "Excel شیئر کریں")) }
          }
        }
      }
    ) { padding ->
      LazyColumn(Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
          if (shopName.isNotBlank()) Text(shopName, style = MaterialTheme.typography.titleMedium)
          if (registration.isNotBlank()) Text(registration, style = MaterialTheme.typography.bodySmall)
          Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            labels.forEachIndexed { index, label -> FilterChip(period == index, { period = index }, label = { Text(label) }) }
          }
        }
        item {
          Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(summaryTitle, style = MaterialTheme.typography.titleSmall)
              Text(money(totalTax), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
              Text(w("${selected.size} saved invoices • ${labels[period]}", "${selected.size} محفوظ انوائسز • ${labels[period]}"))
              Text(w("Supplier input credits are excluded from this internal summary.",
                "اس اندرونی خلاصے میں سپلائر کے ان پٹ ٹیکس کریڈٹس شامل نہیں۔"), style = MaterialTheme.typography.bodySmall)
            }
          }
        }
        item { Text(w("Tax by product", "پروڈکٹ کے لحاظ سے ٹیکس"), style = MaterialTheme.typography.titleMedium) }
        if (products.isEmpty()) item { Text(w("No invoice lines for this period.", "اس مدت میں کوئی انوائس لائن موجود نہیں۔")) }
        items(products) { item ->
          OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${item.quantity} ${item.unit}\n$salesLabel ${money(item.sales)}", Modifier.weight(1f),
                  style = MaterialTheme.typography.bodySmall)
                Text(money(item.tax), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }
    }
  }
}
