package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.*
import com.example.ui.dialogs.ThermalSlipDialog
import com.example.util.BusinessReportExport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
  uiState: FinanceUiState,
  onTransactionClick: (Transaction) -> Unit,
  modifier: Modifier = Modifier
) {
  var advanced by rememberSaveable { mutableStateOf(false) }
  if (advanced) {
    BackHandler { advanced = false }
    Column(modifier.fillMaxSize().background(Cream)) {
      TextButton(onClick = { advanced = false }, modifier = Modifier.padding(horizontal = 16.dp)) { Icon(Icons.Default.ArrowBack, null); Spacer(Modifier.width(8.dp)); Text(uiState.word("Back to overview", "خلاصے پر واپس")) }
      LegacyStatsScreen(uiState = uiState, onTransactionClick = onTransactionClick, modifier = Modifier.weight(1f))
    }
    return
  }
  val context = LocalContext.current
  var periodIndex by rememberSaveable { mutableIntStateOf(0) }
  val periods = listOf(0, 7, 30, 90)
  val days = periods[periodIndex.coerceIn(periods.indices)]
  val periodLabels = listOf(uiState.word("All time", "شروع سے"), uiState.word("7 days", "۷ دن"), uiState.word("30 days", "۳۰ دن"), uiState.word("90 days", "۹۰ دن"))
  val now = System.currentTimeMillis()
  var customStart by rememberSaveable { mutableStateOf<Long?>(null) }
  var customEnd by rememberSaveable { mutableStateOf<Long?>(null) }
  var dateDialog by remember { mutableStateOf(false) }
  val custom = customStart?.let { first -> customEnd?.let { last -> ReportDateRangeSpec.calendarRange(first, last) } }
  val period = custom ?: ReportDateRangeSpec.cutoff(now, days)..now
  val start = period.first
  val sales = uiState.invoices.filter { it.dateMillis in period }
  val transactions = uiState.transactions.filter { it.dateMillis in period }
  if (dateDialog) {
    val range = rememberDateRangePickerState(initialSelectedStartDateMillis = customStart, initialSelectedEndDateMillis = customEnd)
    DatePickerDialog(onDismissRequest = { dateDialog = false }, confirmButton = {
      TextButton(onClick = {
        customStart = range.selectedStartDateMillis
        customEnd = range.selectedEndDateMillis
        dateDialog = false
      }, enabled = range.selectedStartDateMillis != null && range.selectedEndDateMillis != null) {
        Text(uiState.word("Apply", "لگائیں"))
      }
    }, dismissButton = {
      TextButton(onClick = { dateDialog = false }) { Text(uiState.word("Cancel", "منسوخ")) }
    }) { DateRangePicker(state = range, modifier = Modifier.heightIn(max = 500.dp)) }
  }
  val income = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
  val expense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
  PremiumPage(uiState.word("Reports", "حساب اور رپورٹس"), uiState.businessProfile.businessName, Icons.Default.Insights, modifier) {
    item {
      FilterRow(periodLabels + uiState.word("Custom", "مخصوص"), if (custom == null) periodIndex else periodLabels.size) {
        if (it == periodLabels.size) dateDialog = true else {
          customStart = null
          customEnd = null
          periodIndex = it
        }
      }
      if (custom != null) {
        val format = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        Text("${format.format(Date(period.first))} – ${format.format(Date(period.last))}", style = MaterialTheme.typography.bodySmall)
      }
    }
    item {
      val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      val reportRows = buildList {
        add(listOf("Type", "Date", "Reference / Description", "Amount", "Customer / Account", "Status"))
        sales.forEach { invoice -> add(listOf("Sale", dateFormat.format(Date(invoice.dateMillis)), invoice.invoiceNumber, invoice.netTotal().toString(), invoice.customerName, invoice.paymentStatus)) }
        transactions.forEach { tx -> add(listOf(tx.type.name, dateFormat.format(Date(tx.dateMillis)), tx.title, tx.amount.toString(), tx.accountName, tx.category)) }
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { BusinessReportExport.exportPdf(context, "${uiState.businessProfile.businessName} Business Report", reportRows) }, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.PictureAsPdf, null); Spacer(Modifier.width(6.dp)); Text(uiState.word("PDF report", "پی ڈی ایف رپورٹ"))
        }
        OutlinedButton(onClick = { BusinessReportExport.exportXlsx(context, "${uiState.businessProfile.businessName} Business Report", reportRows) }, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.TableChart, null); Spacer(Modifier.width(6.dp)); Text(uiState.word("Excel (.xlsx)", "ایکسل (.xlsx)"))
        }
      }
      Text(uiState.word("Exports include the selected date range, sales, receipts and expenses.", "ایکسپورٹ میں منتخب مدت کی فروخت، وصولیاں اور اخراجات شامل ہیں۔"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Metric(uiState.word("Net sales", "خالص فروخت"), uiState.money(sales.sumOf { it.netTotal() }), Mint, Modifier.weight(1f))
      Metric(uiState.word("Receipts", "وصول شدہ"), uiState.money(income), Color(0xFFE7F2FC), Modifier.weight(1f))
    } }
    item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Metric(uiState.word("Expenses", "اخراجات"), uiState.money(expense), Color(0xFFFFE7E5), Modifier.weight(1f))
      Metric(uiState.word("Net cash flow", "کیش کا خالص بہاؤ"), uiState.money(income - expense), Peach, Modifier.weight(1f))
    } }
    item {
      val chartStart=if(custom != null) start else if(days==0) minOf(sales.minOfOrNull { it.dateMillis } ?: (now-7L*86400000L),now-7L*86400000L) else maxOf(start,now-days.toLong()*86400000L)
      val chartEnd=(period.last+1L).coerceAtLeast(chartStart+1L)
      val bucketSpan=((chartEnd-chartStart+6L)/7L).coerceAtLeast(1L)
      val chartBuckets=(0..6).map { index ->
        val from=chartStart+bucketSpan*index
        val until=if(index==6) chartEnd else minOf(chartEnd,from+bucketSpan)
        val value=sales.filter { it.dateMillis>=from && it.dateMillis<until }.sumOf { it.netTotal() }
        SimpleDateFormat(if(days<=7) "EEE" else "dd MMM",Locale.ENGLISH).format(Date(from)) to value
      }
      Surface(shape=RoundedCornerShape(22.dp),color=MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(18.dp)) {
          Text(uiState.word("Sales trend • selected period","فروخت کا رجحان • منتخب مدت"),fontWeight=FontWeight.SemiBold)
          Spacer(Modifier.height(18.dp))
          val max=chartBuckets.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
          Row(Modifier.fillMaxWidth().height(145.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.Bottom) {
            chartBuckets.forEach { (label,value) ->
              Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Bottom) {
                Box(Modifier.fillMaxWidth().height((104*value/max).toFloat().coerceAtLeast(3f).dp).background(if(value>0) Forest else Mint,RoundedCornerShape(6.dp)))
                Spacer(Modifier.height(8.dp));Text(label,fontSize=9.sp,maxLines=1)
              }
            }
          }
        }
      }
    }
    item { ListTile(uiState.word("Outstanding khata", "کھاتے کی بقایا رقم"), uiState.word("Customer receivables", "گاہکوں سے وصول طلب"), Icons.Default.PeopleAlt, uiState.money(uiState.totalActiveUdhar), Peach) }
    item { BusinessReportDetails(uiState, period) }
    item { Text(uiState.word("Recent transactions", "حالیہ لین دین"), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp)) }
    items(transactions.take(30), key = { it.id }) { tx -> ListTile(tx.title, "${tx.category} • ${tx.accountName}", if (tx.type == TransactionType.EXPENSE) Icons.Default.NorthEast else Icons.Default.SouthWest, uiState.money(tx.amount), click = { onTransactionClick(tx) }) }
    item { AdvancedButton(uiState) { advanced = true } }
  }
}
