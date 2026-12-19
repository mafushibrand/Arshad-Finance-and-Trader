package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.example.util.BusinessReportExport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.unit.dp
import com.example.ui.FinanceUiState
import com.example.business.isServiceItem
import com.example.business.netInvoiceLines
import org.json.JSONObject

internal fun reportJsonOrEmpty(raw: String): JSONObject =
  runCatching { JSONObject(raw) }.getOrElse { JSONObject() }

internal object ReportPreviewPaging {
  const val PAGE_SIZE = 8
  fun visibleCount(total: Int, requested: Int): Int = requested.coerceIn(0, total)
  fun nextVisibleCount(current: Int, total: Int): Int = minOf(total, current + PAGE_SIZE)
}

internal object ReportDateRangeSpec {
  const val DAY_MILLIS = 86_400_000L
  fun cutoff(now: Long, days: Int): Long =
    if (days <= 0) 0L else (now - days.toLong() * DAY_MILLIS).coerceAtLeast(0L)
  fun includes(timestamp: Long, cutoff: Long): Boolean = timestamp >= cutoff
  fun calendarRange(startUtc: Long, endUtc: Long, zone: java.util.TimeZone = java.util.TimeZone.getDefault()): LongRange {
    fun localDay(utcMillis: Long, addDays: Int): Long {
      val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
      return java.util.Calendar.getInstance(zone).apply {
        clear()
        set(utc.get(java.util.Calendar.YEAR), utc.get(java.util.Calendar.MONTH), utc.get(java.util.Calendar.DAY_OF_MONTH))
        add(java.util.Calendar.DAY_OF_MONTH, addDays)
      }.timeInMillis
    }
    return localDay(startUtc, 0) until localDay(endUtc, 1)
  }
}

@Composable
internal fun BusinessReportDetails(state:FinanceUiState, dashboardRange: LongRange? = null) {
  var section by remember {mutableStateOf("Stock")}
  var standaloneDays by remember { mutableIntStateOf(0) }
  val now = remember { System.currentTimeMillis() }
  val period = dashboardRange ?: ReportDateRangeSpec.cutoff(now, standaloneDays)..now
  fun inRange(timestamp: Long): Boolean = timestamp in period
  fun appointmentDate(record: com.example.business.BusinessRecord): Long =
    reportJsonOrEmpty(record.payload).optLong("start", record.createdAt)
  val reportSales = remember(state.invoices, period) { state.invoices.filter { inRange(it.dateMillis) } }
  val linesByItem = remember(section, reportSales, state.businessRecords, state.inventoryItems) {
    if (section != "Items" && section != "Profit") emptyMap()
    else {
      val costs = state.inventoryItems.associate { it.id to it.costPrice }
      reportSales.flatMap { invoice ->
        netInvoiceLines(invoice, state.businessRecords) { costs[it] ?: 0.0 }
      }.groupBy { it.line.itemId }
    }
  }
  val cost = if (section == "Profit") linesByItem.values.sumOf { rows -> rows.sumOf { it.cost } } else 0.0
  val grossMargin = reportSales.sumOf { invoice ->
    val net = invoice.netTotal()
    net - if (invoice.grandTotal > 0) invoice.taxAmount * net / invoice.grandTotal else 0.0
  } - cost
  val context=LocalContext.current
  var visibleRowCount by remember(section,period.first,period.last) { mutableIntStateOf(ReportPreviewPaging.PAGE_SIZE) }
  val reportRows=when(section) {
    "Stock" -> listOf(listOf("Product","Category","Quantity","Unit","Cost price","Stock value","Low stock at"))+state.inventoryItems.filter{!it.isServiceItem()}.map{listOf(it.name,it.category,it.currentStock.toString(),it.unit,it.costPrice.toString(),(it.currentStock*it.costPrice).toString(),it.lowStockThreshold.toString())}
    "Aging" -> listOf(listOf("Customer","Invoice","Date","Age days","Outstanding"))+state.invoices.filter{it.remainingBalance>0&&inRange(it.dateMillis)}.map{inv->listOf(inv.customerName,inv.invoiceNumber,SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date(inv.dateMillis)),((System.currentTimeMillis()-inv.dateMillis)/86400000L).coerceAtLeast(0).toString(),inv.remainingBalance.toString())}
    "Suppliers" -> listOf(listOf("Type","Reference","Party","Date","Amount","Status"))+state.businessRecords.filter{inRange(it.createdAt)&&it.kind in listOf("PURCHASE_BILL","PURCHASE_RETURN","SUPPLIER_DEBIT","SUPPLIER_CREDIT")}.map{listOf(it.kind,it.title,it.party,SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date(it.createdAt)),it.amount.toString(),it.status)}
    "Branches" -> listOf(listOf("Branch","Invoices","Net sales"))+reportSales.groupBy{reportJsonOrEmpty(it.detailsJson).optString("branch","main")}.map{(name,rows)->listOf(name,rows.size.toString(),rows.sumOf{it.netTotal()}.toString())}
    "Production" -> listOf(listOf("Production","Party","Date","Amount","Status"))+state.businessRecords.filter{inRange(it.createdAt)&&it.kind in listOf("PRODUCTION","PRODUCTION_ORDER")}.map{listOf(it.title,it.party,SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date(it.createdAt)),it.amount.toString(),it.status)}
    "Rentals" -> listOf(listOf("Contract","Party","Date","Amount","Status"))+state.businessRecords.filter{inRange(it.createdAt)&&it.kind.startsWith("RENTAL")}.map{listOf(it.title,it.party,SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date(it.createdAt)),it.amount.toString(),it.status)}
    "Appointments" -> listOf(listOf("Appointment","Party","Date","Staff","Status"))+state.businessRecords.filter{it.kind=="APPOINTMENT"&&inRange(appointmentDate(it))}.map{r->val d=reportJsonOrEmpty(r.payload);listOf(r.title,r.party,SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).format(Date(d.optLong("start",r.createdAt))),d.optString("staff"),r.status)}
    "Services" -> listOf(listOf("Service","Customer","Date","Amount"))+state.businessRecords.filter{it.kind in listOf("JOB_BILLING","DUES_POSTING")&&inRange(it.createdAt)}.map{listOf(it.title,it.party,SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date(it.createdAt)),it.amount.toString())}
    "Profit" -> listOf(listOf("Metric", "Amount"), listOf("Net sales", reportSales.sumOf { it.netTotal() }.toString()),
      listOf("Estimated cost", cost.toString()), listOf("Estimated gross margin", grossMargin.toString()))
    "Items" -> listOf(listOf("Product", "Invoice lines", "Net revenue")) + state.inventoryItems.map { item ->
      val rows = linesByItem[item.id].orEmpty()
      listOf(item.name, rows.size.toString(), rows.sumOf { it.revenue }.toString())
    }
    "Tax" -> listOf(listOf("Invoice","Date","Tax amount","Net total"))+reportSales.map{listOf(it.invoiceNumber,SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date(it.dateMillis)),(if(it.grandTotal>0)it.taxAmount*it.netTotal()/it.grandTotal else 0.0).toString(),it.netTotal().toString())}
    else -> listOf(listOf("Report","No rows"))
  }
  val reports=linkedMapOf("Stock" to state.word("Stock valuation / alerts","اسٹاک قیمت / الرٹ"),"Aging" to state.word("Receivable aging","وصولیوں کی مدت"),"Suppliers" to state.word("Purchase / supplier summary","خرید / سپلائر خلاصہ"),"Branches" to state.word("Branch sales","برانچ فروخت"),"Production" to state.word("Production / wastage","پیداوار / ضیاع"),"Rentals" to state.word("Rental deposits / outstanding assets","کرایہ ڈپازٹ / جاری سامان"),"Appointments" to state.word("Appointment schedule","اپائنٹمنٹ شیڈول"),"Services" to state.word("Service billing","سروس بل"),"Profit" to state.word("Estimated gross margin","تخمینی مجموعی منافع"),"Items" to state.word("Item sales / movement","سامان فروخت / حرکت"),"Tax" to state.word("Tax summary","ٹیکس خلاصہ"))
  Card(shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
  Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
    Surface(
      modifier=Modifier.fillMaxWidth(),
      shape=RoundedCornerShape(17.dp),
      color=MaterialTheme.colorScheme.primaryContainer
    ) {
      Row(
        Modifier.fillMaxWidth().padding(14.dp),
        verticalAlignment=Alignment.CenterVertically
      ) {
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
          Text(state.word("Detailed business reports","تفصیلی کاروباری رپورٹس"),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
          Text(reports[section].orEmpty(),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
      reports.forEach { (key,label) -> FilterChip(selected=section==key,onClick={section=key},label={Text(label,maxLines=1)}) }
    }
    if (dashboardRange == null && section != "Stock") Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
      listOf(0 to state.word("All dates","تمام تاریخیں"),7 to state.word("7 days","7 دن"),30 to state.word("30 days","30 دن"),90 to state.word("90 days","90 دن")).forEach { (days,label) ->
        FilterChip(selected=standaloneDays==days,onClick={standaloneDays=days},label={Text(label,maxLines=1)})
      }
    }
    val issuer = com.example.business.AppBrand.distinctIssuer(state.businessProfile.businessName)
    val sectionLabel = reports.getValue(section)
    val reportTitle = listOf(issuer, sectionLabel).filter(String::isNotBlank).joinToString(" · ")
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick={BusinessReportExport.exportPdf(context,reportTitle,reportRows)},modifier=Modifier.weight(1f)){Text(state.word("Share PDF","PDF شیئر کریں"))}
      OutlinedButton(onClick={BusinessReportExport.exportXlsx(context,reportTitle,reportRows)},modifier=Modifier.weight(1f)){Text(state.word("Share Excel","Excel شیئر کریں"))}
    }
    if (section == "Stock") Text(state.word("Current inventory snapshot","موجودہ اسٹاک کی صورت حال"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    when(section) {
      "Stock" -> {
        Metric(state.word("Current stock valuation (average cost)","موجودہ اسٹاک قیمت (اوسط لاگت)"),state.money(state.inventoryItems.filter {!it.isServiceItem()}.sumOf {it.currentStock*it.costPrice}))
        val low = state.inventoryItems.count { it.currentStock <= it.lowStockThreshold && !it.isServiceItem() }
        if (low > 0) Text(state.word("$low products at or below the stock threshold", "$low پروڈکٹس کم اسٹاک کی حد پر ہیں"))
        val today=java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.US).apply {timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi")}.format(java.util.Date())
        val expired = state.inventoryItems.count { reportJsonOrEmpty(it.detailsJson).optString("expiry").let { date -> date.isNotBlank() && date <= today } }
        if (expired > 0) Text(state.word("$expired items expired or expiring today", "$expired آئٹمز کی میعاد ختم ہو چکی ہے یا آج ختم ہوگی"))
      }
      "Aging" -> {
        Text(state.word("Age is measured from invoice date; opening balances are shown separately.","مدت بل کی تاریخ سے ہے؛ ابتدائی بقایا الگ دکھایا گیا ہے۔"))
        val now=System.currentTimeMillis();val groups=listOf(0L to 30L,31L to 60L,61L to 90L,91L to Long.MAX_VALUE)
        groups.forEach {(low,high)->val total=state.invoices.filter {inRange(it.dateMillis) && it.remainingBalance>0 && ((now-it.dateMillis)/86400000).coerceAtLeast(0) in low..high}.sumOf {it.remainingBalance};Metric(if(high==Long.MAX_VALUE)"90+ "+state.word("days","دن") else "$low–$high "+state.word("days","دن"),state.money(total))}
        val opening=state.customers.sumOf {it.currentBalance}-state.invoices.sumOf {it.remainingBalance}
        Metric(state.word("Opening / non-invoice balance","ابتدائی / بل کے علاوہ بقایا"),state.money(opening))
      }
      "Suppliers" -> {
        val purchase=state.businessRecords.filter {inRange(it.createdAt)}
        Metric(state.word("Net purchase bills","خالص خرید بل"),state.money(purchase.filter {it.kind=="PURCHASE_BILL"}.sumOf {it.amount}-purchase.filter {it.kind=="PURCHASE_RETURN"}.sumOf {it.amount}))
        state.businessRecords.filter {it.kind=="SUPPLIER"&&!it.archived}.forEach {supplier->val due=state.businessRecords.filter {it.party==supplier.title}.sumOf {if(it.kind=="SUPPLIER_DEBIT")it.amount else if(it.kind=="SUPPLIER_CREDIT")-it.amount else 0.0};Metric(supplier.title,state.money(due))}
      }
      "Branches" -> reportSales.groupBy {reportJsonOrEmpty(it.detailsJson).optString("branch","main")}.forEach {(name,rows)->Metric(name,state.money(rows.sumOf {it.netTotal()}))}
      "Production" -> {
        Metric(state.word("Current WIP cost","زیر تیاری مال لاگت"),state.money(state.businessRecords.filter {it.kind=="PRODUCTION_ORDER"&&it.status=="WIP"}.sumOf {it.amount}))
        val rows=state.businessRecords.filter {it.kind=="PRODUCTION"&&inRange(it.createdAt)}
        Metric(state.word("Recorded production cost","درج پیداوار لاگت"),state.money(rows.sumOf {it.amount}))
        rows.groupBy {it.title}.forEach {(title,group)->val output=group.sumOf {reportJsonOrEmpty(it.payload).optDouble("outputQuantity")};val waste=group.sumOf {reportJsonOrEmpty(it.payload).optDouble("wastage")};Text(title+" • "+state.word("Output ","پیداوار ")+output+" • "+state.word("Wastage ","ضیاع ")+waste)}
      }
      "Rentals" -> {
        Metric(state.word("Refundable deposits held","قابل واپسی ڈپازٹ"),state.money(state.businessRecords.sumOf {when(it.kind){"RENTAL_DEPOSIT"->it.amount;"RENTAL_DEPOSIT_APPLIED","RENTAL_DEPOSIT_REFUND"->-it.amount;else->0.0}}))
        state.businessRecords.filter {inRange(it.createdAt)&&it.kind=="RENTAL_CONTRACT"&&it.status=="ACTIVE"}.forEach {r->val d=reportJsonOrEmpty(r.payload);Text(r.title+" • "+r.party+" • "+d.optDouble("quantity")+" • "+businessTime(d.optLong("due")))}
      }
      "Appointments" -> state.businessRecords.filter {it.kind=="APPOINTMENT"&&inRange(appointmentDate(it))&&reportJsonOrEmpty(it.payload).has("start")}.sortedBy {reportJsonOrEmpty(it.payload).optLong("start")}.forEach {r->val d=reportJsonOrEmpty(r.payload);Text(businessTime(d.optLong("start"))+" • "+r.title+" • "+d.optString("staff")+" • "+workflowStatus(state,r.status))}
      "Services" -> state.businessRecords.filter {it.kind in listOf("JOB_BILLING","DUES_POSTING")&&inRange(it.createdAt)}.forEach {Metric(it.title+" • "+it.party,state.money(it.amount))}
      "Profit" -> {
        Metric(state.word("Estimated gross margin","تخمینی مجموعی منافع"),state.money(grossMargin))
        Text(state.word("New invoices keep sale-time costs; older invoices use current costs. Service labour costs are excluded.","نئے بل میں فروخت وقت کی لاگت محفوظ ہے؛ پرانے بل میں موجودہ لاگت۔ سروس کی محنت لاگت شامل نہیں۔"))
      }
      "Items" -> {
        state.inventoryItems.sortedByDescending { linesByItem[it.id].orEmpty().size }.forEach { item ->
          val rows = linesByItem[item.id].orEmpty()
          Text(state.word("${item.name} • ${rows.size} invoice lines • ${state.money(rows.sumOf { it.revenue })}",
            "${item.name} • ${rows.size} بل کی لائنیں • ${state.money(rows.sumOf { it.revenue })}"))
        }
      }
      "Tax" -> {
        Metric(state.word("Net invoice tax","خالص بل ٹیکس"),state.money(reportSales.sumOf {if(it.grandTotal>0)it.taxAmount*it.netTotal()/it.grandTotal else 0.0}))
        Text(state.word("Uses your configured invoice rates; this is an operational summary.","یہ آپ کی مقرر کردہ بل شرحوں کا کاروباری خلاصہ ہے۔"))
      }
    }

    // A real on-screen data preview: the old screen calculated rows for export
    // but showed only a few summary metrics, leaving users unable to inspect
    // what they were about to download.
    val previewHeaders = reportRows.firstOrNull().orEmpty()
    val previewRows = reportRows.drop(1)
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
      Column(
        Modifier.fillMaxWidth().padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text(
            state.word("Report data preview", "رپورٹ ڈیٹا کا پیش منظر"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            state.word("${previewRows.size} records", "${previewRows.size} ریکارڈ"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
          )
        }
        if (previewRows.isEmpty()) {
          Text(
            state.word("No records are available for this report and date range.", "اس رپورٹ اور منتخب مدت کے لیے کوئی ریکارڈ موجود نہیں۔"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          var expandedRow by remember(section, period.first, period.last) { mutableIntStateOf(-1) }
          previewRows.take(ReportPreviewPaging.visibleCount(previewRows.size,visibleRowCount)).forEachIndexed { index, row ->
            Surface(
              onClick = { expandedRow = if (expandedRow == index) -1 else index },
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(13.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)
            ) {
              Column(
                Modifier.fillMaxWidth().padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
              ) {
                Text(
                  row.firstOrNull().orEmpty().ifBlank { "${index + 1}" },
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold
                )
                if (expandedRow != index) {
                  val cells = if (section == "Stock") listOf(row.getOrNull(1), row.getOrNull(2), row.getOrNull(3))
                    else row.drop(1).take(2)
                  val summary = cells.filterNotNull().filter(String::isNotBlank).joinToString("  •  ")
                  if (summary.isNotBlank()) Text(summary, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
                if (expandedRow == index) row.drop(1).forEachIndexed { cellIndex, value ->
                  if (value.isNotBlank()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Text(
                        previewHeaders.getOrNull(cellIndex + 1).orEmpty(),
                        modifier = Modifier.weight(0.9f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                      Text(
                        value,
                        modifier = Modifier.weight(1.1f),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                }
              }
            }
          }
          if (previewRows.size > visibleRowCount) {
            OutlinedButton(
              onClick={visibleRowCount=ReportPreviewPaging.nextVisibleCount(visibleRowCount,previewRows.size)},
              modifier=Modifier.fillMaxWidth().testTag("report_show_more")
            ) {
              Text(state.word("Show next records","مزید ریکارڈ دکھائیں")+" • "+minOf(ReportPreviewPaging.PAGE_SIZE,previewRows.size-visibleRowCount))
            }
          } else if (previewRows.size > ReportPreviewPaging.PAGE_SIZE) {
            Text(
              state.word("All ${previewRows.size} records are visible. PDF and Excel exports include the same filtered data.", "تمام ${previewRows.size} ریکارڈ دکھائے جا چکے ہیں۔ PDF اور Excel میں بھی یہی فلٹر شدہ ڈیٹا شامل ہے۔"),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
  }
}
