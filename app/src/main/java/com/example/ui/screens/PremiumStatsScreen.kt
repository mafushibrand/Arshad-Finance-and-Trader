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
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
  val now = remember { System.currentTimeMillis() }
  var customStart by rememberSaveable { mutableStateOf<Long?>(null) }
  var customEnd by rememberSaveable { mutableStateOf<Long?>(null) }
  var dateDialog by remember { mutableStateOf(false) }
  val custom = customStart?.let { first -> customEnd?.let { last -> ReportDateRangeSpec.calendarRange(first, last, java.util.TimeZone.getTimeZone("Asia/Karachi")) } }
  val period = custom ?: ReportDateRangeSpec.cutoff(now, days)..now
  val start = period.first
  val sales = uiState.invoices.filter { it.dateMillis in period }
  val transactions = remember(uiState.transactions, period) {
    uiState.transactions.filter { it.dateMillis in period }.sortedByDescending { it.dateMillis }
  }
  val urdu = uiState.appLanguage == AppLanguage.URDU
  val issuer = com.example.business.AppBrand.distinctIssuer(uiState.businessProfile.businessName)
  val reportTitle = listOf(issuer, uiState.word("Business report", "کاروباری رپورٹ")).filter(String::isNotBlank).joinToString(" · ")
  fun transactionType(tx: Transaction) = when (tx.type) {
    TransactionType.INCOME -> uiState.word("Receipt", "وصولی")
    TransactionType.EXPENSE -> uiState.word("Expense", "خرچ")
    TransactionType.TRANSFER -> uiState.word("Transfer", "منتقلی")
  }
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
        val from = com.example.business.LedgerPeriods.date(period.first, urdu = urdu)
        val to = com.example.business.LedgerPeriods.date(period.last, urdu = urdu)
        Text("$from – $to", style = MaterialTheme.typography.bodySmall)
      }
    }
    item {
      val reportRows = buildList {
        add(listOf(uiState.word("Type", "قسم"), uiState.word("Date", "تاریخ"),
          uiState.word("Reference / description", "حوالہ / تفصیل"), uiState.word("Amount", "رقم"),
          uiState.word("Customer / account", "گاہک / اکاؤنٹ"), uiState.word("Status", "حالت")))
        sales.forEach { invoice ->
          add(listOf(uiState.word("Sale", "فروخت"), com.example.business.LedgerPeriods.date(invoice.dateMillis, "yyyy-MM-dd"),
            invoice.invoiceNumber, invoice.netTotal().toString(), invoice.customerName, workflowStatus(uiState, invoice.paymentStatus)))
        }
        transactions.forEach { tx ->
          add(listOf(transactionType(tx), com.example.business.LedgerPeriods.date(tx.dateMillis, "yyyy-MM-dd"),
            tx.title, tx.amount.toString(), tx.accountName, tx.category))
        }
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { BusinessReportExport.exportPdf(context, reportTitle, reportRows) }, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.PictureAsPdf, null); Spacer(Modifier.width(6.dp)); Text(uiState.word("PDF report", "پی ڈی ایف رپورٹ"))
        }
        OutlinedButton(onClick = { BusinessReportExport.exportXlsx(context, reportTitle, reportRows) }, modifier = Modifier.weight(1f)) {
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
        com.example.business.LedgerPeriods.date(from, if (period.last - chartStart < 7L * ReportDateRangeSpec.DAY_MILLIS) "EEE" else "dd MMM", urdu) to value
      }
      Surface(shape=RoundedCornerShape(22.dp),color=MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(18.dp)) {
          Text(uiState.word("Sales trend • selected period","فروخت کا رجحان • منتخب مدت"),fontWeight=FontWeight.SemiBold)
          Spacer(Modifier.height(18.dp))
          val max=chartBuckets.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
          Row(Modifier.fillMaxWidth().height(145.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.Bottom) {
            chartBuckets.forEach { (label,value) ->
              Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Bottom) {
                Box(Modifier.fillMaxWidth().height((104*value/max).toFloat().coerceAtLeast(3f).dp).background(if (value > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,RoundedCornerShape(6.dp)))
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
    if (transactions.isEmpty()) item {
      EmptyList(uiState.word("No transactions in this period", "اس مدت میں کوئی لین دین نہیں"),
        uiState.word("Select a different date range to see other records.", "دوسرے ریکارڈ دیکھنے کے لیے تاریخ کی حد بدلیں۔"),
        Icons.Default.ReceiptLong)
    }
    items(transactions.take(30), key = { it.id }) { tx ->
      val amount = when (tx.type) {
        TransactionType.INCOME -> com.example.business.LedgerPeriods.signed(kotlin.math.abs(tx.amount), uiState.currencySymbol)
        TransactionType.EXPENSE -> com.example.business.LedgerPeriods.signed(-kotlin.math.abs(tx.amount), uiState.currencySymbol)
        TransactionType.TRANSFER -> uiState.money(tx.amount)
      }
      val icon = when (tx.type) {
        TransactionType.INCOME -> Icons.Default.SouthWest
        TransactionType.EXPENSE -> Icons.Default.NorthEast
        TransactionType.TRANSFER -> Icons.Default.SwapHoriz
      }
      val details = listOf(com.example.business.LedgerPeriods.date(tx.dateMillis, urdu = urdu), transactionType(tx), tx.accountName)
        .filter(String::isNotBlank).joinToString(" • ")
      ListTile(tx.title, details, icon, amount, click = { onTransactionClick(tx) })
    }
    item { AdvancedButton(uiState) { advanced = true } }
  }
}
