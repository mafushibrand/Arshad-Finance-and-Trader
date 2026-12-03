from pathlib import Path
import sys
root=Path(sys.argv[1])

def patch(rel, old, new, label):
    p=root/rel
    s=p.read_text(encoding="utf-8")
    if old in s:
        s=s.replace(old,new,1)
    elif new not in s:
        raise SystemExit("Missing patch anchor: "+label+" ("+rel+")")
    p.write_text(s,encoding="utf-8")
    print("PATCH",label)

# One shared receipt bitmap renderer for Product, Service, Khata and Roznamcha.
p=root/"app/src/main/java/com/example/util/ThermalReceiptImage.kt"
s=p.read_text(encoding="utf-8")
bitmap_start=s.index("  fun bitmap(invoice:Invoice")
bitmap_end=s.index("\n  private fun selectedAccent",bitmap_start)
bitmap_new='''  fun bitmap(invoice:Invoice,profile:BusinessProfile,currency:String,appLanguage: AppLanguage = AppLanguage.URDU,accentColor:Int = Color.rgb(8,107,77)):Bitmap {
    return receiptBitmap("INVOICE / بل کی تفصیل", text(invoice,profile,currency,appLanguage))
  }'''
s=s[:bitmap_start]+bitmap_new+s[bitmap_end:]
start=s.index("  internal fun khataStatementImageFile(context: Context, title: String, statement: String): File {")
end=s.index("\n  fun shareKhataStatement",start)
block=s[start:end]
block=block.replace("  internal fun khataStatementImageFile(context: Context, title: String, statement: String): File {","  private fun receiptBitmap(title: String, statement: String): Bitmap {",1)
tail='''    val folder=File(context.cacheDir,"khata-whatsapp").apply { mkdirs() }
    val image=File(folder,"Khata_"+System.currentTimeMillis()+".png")
    try { image.outputStream().use { output -> check(bitmap.compress(Bitmap.CompressFormat.PNG,100,output)) { "Receipt image creation failed" } } }
    finally { bitmap.recycle() }
    return image
  }'''
if tail not in block: raise SystemExit("Khata receipt renderer file-output anchor missing")
block=block.replace(tail,"    return bitmap\n  }",1)
wrapper='''

  internal fun khataStatementImageFile(context: Context, title: String, statement: String): File {
    val bitmap = receiptBitmap(title, statement)
    val folder=File(context.cacheDir,"khata-whatsapp").apply { mkdirs() }
    val image=File(folder,"Khata_"+System.currentTimeMillis()+".png")
    try { image.outputStream().use { output -> check(bitmap.compress(Bitmap.CompressFormat.PNG,100,output)) { "Receipt image creation failed" } } }
    finally { bitmap.recycle() }
    return image
  }'''
s=s[:start]+block+wrapper+s[end:]
# Ensure total rows win over generic amount labels for invoice statements.
s=s.replace('''    val totalIndex=rows.indexOfFirst { (k,_) -> k.contains("amount",true)||k.contains("total",true)||k.contains("received",true)||k.contains("وصول")||k.contains("رقم") }''',
'''    val preferredTotalIndex=rows.indexOfFirst { (k,_) -> k.trim().startsWith("total",true)||k.contains("grand total",true)||k.contains("کل بل")||k.contains("کل رقم") }
    val totalIndex=preferredTotalIndex.takeIf { it>=0 } ?: rows.indexOfFirst { (k,_) -> k.contains("amount",true)||k.contains("received",true)||k.contains("وصول")||k.contains("رقم") }''',1)
p.write_text(s,encoding="utf-8")
print("PATCH shared receipt renderer across all transaction types")

# Reusable inclusive date-range logic (end date is inclusive through the full local day).
helper='''package com.example.business

import java.util.Calendar
import java.util.TimeZone

object DateRangeFilter {
  private fun localStartOfPickerDay(pickerUtcMillis: Long): Calendar {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = pickerUtcMillis }
    return Calendar.getInstance().apply {
      clear()
      set(Calendar.YEAR,utc.get(Calendar.YEAR))
      set(Calendar.MONTH,utc.get(Calendar.MONTH))
      set(Calendar.DAY_OF_MONTH,utc.get(Calendar.DAY_OF_MONTH))
      set(Calendar.HOUR_OF_DAY,0)
      set(Calendar.MINUTE,0)
      set(Calendar.SECOND,0)
      set(Calendar.MILLISECOND,0)
    }
  }
  fun contains(timestamp: Long, startInclusive: Long?, endDateInclusive: Long?): Boolean {
    val start = startInclusive?.let { localStartOfPickerDay(it).timeInMillis }
    val endExclusive = endDateInclusive?.let {
      localStartOfPickerDay(it).apply { add(Calendar.DAY_OF_MONTH,1) }.timeInMillis
    }
    if (start != null && timestamp < start) return false
    if (endExclusive != null && timestamp >= endExclusive) return false
    return true
  }
}
'''
(root/"app/src/main/java/com/example/business/DateRangeFilter.kt").write_text(helper,encoding="utf-8")

patch("app/src/main/java/com/example/ui/screens/PremiumBillingScreen.kt",
'''@Composable
fun BillingScreen(''',
'''@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingScreen(''',
"Opt in to Material date pickers on BillingScreen")
patch("app/src/main/java/com/example/ui/dialogs/PremiumCustomerDetailDialog.kt",
'''@Composable
fun CustomerDetailDialog(''',
'''@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailDialog(''',
"Opt in to Material date pickers on customer detail")

# Add date-range state and pickers to main Khata/Billing screen.
p=root/"app/src/main/java/com/example/ui/screens/PremiumBillingScreen.kt"
s=p.read_text(encoding="utf-8")
patch("app/src/main/java/com/example/ui/screens/PremiumBillingScreen.kt",
'''  var advanced by rememberSaveable { mutableStateOf(false) }
  if (advanced) {''',
'''  var advanced by rememberSaveable { mutableStateOf(false) }
  var rangeStartMillis by rememberSaveable { mutableStateOf<Long?>(null) }
  var rangeEndMillis by rememberSaveable { mutableStateOf<Long?>(null) }
  var showStartPicker by remember { mutableStateOf(false) }
  var showEndPicker by remember { mutableStateOf(false) }
  fun inDateRange(value: Long) = com.example.business.DateRangeFilter.contains(value,rangeStartMillis,rangeEndMillis)
  val rangeDateFormat = remember { SimpleDateFormat("dd MMM yyyy",Locale.getDefault()) }
  if (showStartPicker) {
    val picker = rememberDatePickerState(initialSelectedDateMillis=rangeStartMillis)
    DatePickerDialog(onDismissRequest={showStartPicker=false},confirmButton={TextButton(onClick={rangeStartMillis=picker.selectedDateMillis;if(rangeEndMillis!=null && rangeStartMillis!=null && rangeEndMillis!!<rangeStartMillis!!) rangeEndMillis=null;showStartPicker=false}){Text(uiState.word("Apply","لاگو کریں"))}},dismissButton={TextButton(onClick={showStartPicker=false}){Text(uiState.word("Cancel","منسوخ"))}}){DatePicker(state=picker)}
  }
  if (showEndPicker) {
    val picker = rememberDatePickerState(initialSelectedDateMillis=rangeEndMillis)
    DatePickerDialog(onDismissRequest={showEndPicker=false},confirmButton={TextButton(onClick={rangeEndMillis=picker.selectedDateMillis;if(rangeStartMillis!=null && rangeEndMillis!=null && rangeEndMillis!!<rangeStartMillis!!) rangeStartMillis=rangeEndMillis;showEndPicker=false}){Text(uiState.word("Apply","لاگو کریں"))}},dismissButton={TextButton(onClick={showEndPicker=false}){Text(uiState.word("Cancel","منسوخ"))}}){DatePicker(state=picker)}
  }
  if (advanced) {''',
"Khata date range state and date pickers")
patch("app/src/main/java/com/example/ui/screens/PremiumBillingScreen.kt",
'''    val entries=uiState.businessRecords.filter { it.kind in listOf("CUSTOMER_DEBIT","CUSTOMER_CREDIT") && it.status!="VOID" }.sortedByDescending { it.createdAt }''',
'''    val entries=uiState.businessRecords.filter { it.kind in listOf("CUSTOMER_DEBIT","CUSTOMER_CREDIT") && it.status!="VOID" && inDateRange(it.createdAt) }.sortedByDescending { it.createdAt }''',
"Filter dated customer supplier postings")
patch("app/src/main/java/com/example/ui/screens/PremiumBillingScreen.kt",
'''        if(entries.isEmpty()) item { EmptyList(uiState.word("No ledger activity yet","ابھی کھاتہ سرگرمی موجود نہیں"),uiState.word("Customer and supplier postings will appear here.","گاہک اور سپلائر کی انٹریز یہاں نظر آئیں گی۔"),Icons.Default.MenuBook) }''',
'''        item { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick={showStartPicker=true},modifier=Modifier.weight(1f)){Text(rangeStartMillis?.let{rangeDateFormat.format(Date(it))} ?: uiState.word("Start date","شروع تاریخ"),maxLines=1)}
          OutlinedButton(onClick={showEndPicker=true},modifier=Modifier.weight(1f)){Text(rangeEndMillis?.let{rangeDateFormat.format(Date(it))} ?: uiState.word("End date","آخری تاریخ"),maxLines=1)}
          if(rangeStartMillis!=null || rangeEndMillis!=null) IconButton(onClick={rangeStartMillis=null;rangeEndMillis=null}){Icon(Icons.Default.Close,uiState.word("Clear date filter","تاریخ فلٹر صاف کریں"))}
        } }
        if(entries.isEmpty()) item { EmptyList(uiState.word("No ledger activity in this date range","اس تاریخ میں کھاتہ سرگرمی نہیں"),uiState.word("Change or clear the date range to see more entries.","مزید اندراجات کے لیے تاریخ تبدیل یا صاف کریں۔"),Icons.Default.MenuBook) }''',
"Date filter controls on customer supplier activity")
patch("app/src/main/java/com/example/ui/screens/PremiumBillingScreen.kt",
'''  val bills = uiState.invoices.filter { (search.isBlank() || it.customerName.contains(search, true) || it.invoiceNumber.contains(search, true)) && (filter != 4 || it.remainingBalance > 0.0) }''',
'''  val bills = uiState.invoices.filter { inDateRange(it.dateMillis) && (search.isBlank() || it.customerName.contains(search, true) || it.invoiceNumber.contains(search, true)) && (filter != 4 || it.remainingBalance > 0.0) }''',
"Filter bill history by inclusive date range")
patch("app/src/main/java/com/example/ui/screens/PremiumBillingScreen.kt",
'''    item { SearchBox(search,uiState.word("Search customer, phone or invoice","گاہک، فون یا بل تلاش کریں")) { search=it } }''',
'''    item { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick={showStartPicker=true},modifier=Modifier.weight(1f)){Text(rangeStartMillis?.let{rangeDateFormat.format(Date(it))} ?: uiState.word("Start date","شروع تاریخ"),maxLines=1)}
      OutlinedButton(onClick={showEndPicker=true},modifier=Modifier.weight(1f)){Text(rangeEndMillis?.let{rangeDateFormat.format(Date(it))} ?: uiState.word("End date","آخری تاریخ"),maxLines=1)}
      if(rangeStartMillis!=null || rangeEndMillis!=null) IconButton(onClick={rangeStartMillis=null;rangeEndMillis=null}){Icon(Icons.Default.Close,uiState.word("Clear date filter","تاریخ فلٹر صاف کریں"))}
    } }
    item { SearchBox(search,uiState.word("Search customer, phone or invoice","گاہک، فون یا بل تلاش کریں")) { search=it } }''',
"Date filter controls on bills and khata")


# Add the same date range to individual customer/supplier ledgers and their bill lists.
p=root/"app/src/main/java/com/example/ui/dialogs/PremiumCustomerDetailDialog.kt"
s=p.read_text(encoding="utf-8")
patch("app/src/main/java/com/example/ui/dialogs/PremiumCustomerDetailDialog.kt",
'''  val ledgerEntries=businessRecords.filter { it.party==customer.id.toString() && it.kind in listOf("CUSTOMER_DEBIT","CUSTOMER_CREDIT") && it.status!="VOID" }.sortedBy { it.createdAt }
  var runningBalance=0.0
  val ledgerRows=ledgerEntries.map { entry -> runningBalance += if(entry.kind=="CUSTOMER_DEBIT") entry.amount else -entry.amount; entry to runningBalance }''',
'''  var rangeStartMillis by remember { mutableStateOf<Long?>(null) }
  var rangeEndMillis by remember { mutableStateOf<Long?>(null) }
  var showStartPicker by remember { mutableStateOf(false) }
  var showEndPicker by remember { mutableStateOf(false) }
  fun inDateRange(value:Long)=com.example.business.DateRangeFilter.contains(value,rangeStartMillis,rangeEndMillis)
  val rangeDateFormat=remember { java.text.SimpleDateFormat("dd MMM yyyy",java.util.Locale.getDefault()) }
  if(showStartPicker) {
    val picker=rememberDatePickerState(initialSelectedDateMillis=rangeStartMillis)
    DatePickerDialog(onDismissRequest={showStartPicker=false},confirmButton={TextButton(onClick={rangeStartMillis=picker.selectedDateMillis;if(rangeEndMillis!=null && rangeStartMillis!=null && rangeEndMillis!!<rangeStartMillis!!) rangeEndMillis=null;showStartPicker=false}){Text(label("Apply","لاگو کریں"))}},dismissButton={TextButton(onClick={showStartPicker=false}){Text(label("Cancel","منسوخ"))}}){DatePicker(state=picker)}
  }
  if(showEndPicker) {
    val picker=rememberDatePickerState(initialSelectedDateMillis=rangeEndMillis)
    DatePickerDialog(onDismissRequest={showEndPicker=false},confirmButton={TextButton(onClick={rangeEndMillis=picker.selectedDateMillis;if(rangeStartMillis!=null && rangeEndMillis!=null && rangeEndMillis!!<rangeStartMillis!!) rangeStartMillis=rangeEndMillis;showEndPicker=false}){Text(label("Apply","لاگو کریں"))}},dismissButton={TextButton(onClick={showEndPicker=false}){Text(label("Cancel","منسوخ"))}}){DatePicker(state=picker)}
  }
  val ledgerEntries=businessRecords.filter { it.party==customer.id.toString() && it.kind in listOf("CUSTOMER_DEBIT","CUSTOMER_CREDIT") && it.status!="VOID" }.sortedBy { it.createdAt }
  var runningBalance=0.0
  val allLedgerRows=ledgerEntries.map { entry -> runningBalance += if(entry.kind=="CUSTOMER_DEBIT") entry.amount else -entry.amount; entry to runningBalance }
  val ledgerRows=allLedgerRows.filter { inDateRange(it.first.createdAt) }''',
"Date range controls for individual customer supplier ledger")
patch("app/src/main/java/com/example/ui/dialogs/PremiumCustomerDetailDialog.kt",
'''  val bills = invoices.filter { it.customerId == customer.id }.sortedByDescending { it.dateMillis }''',
'''  val bills = invoices.filter { it.customerId == customer.id && inDateRange(it.dateMillis) }.sortedByDescending { it.dateMillis }''',
"Filter individual customer bills by date")
patch("app/src/main/java/com/example/ui/dialogs/PremiumCustomerDetailDialog.kt",
'''    if(customer.currentBalance > .000001 && customer.phone.isNotBlank()) OutlinedButton(onClick = {''',
'''    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick={showStartPicker=true},modifier=Modifier.weight(1f)){Text(rangeStartMillis?.let{rangeDateFormat.format(java.util.Date(it))} ?: label("Start date","شروع تاریخ"),maxLines=1)}
      OutlinedButton(onClick={showEndPicker=true},modifier=Modifier.weight(1f)){Text(rangeEndMillis?.let{rangeDateFormat.format(java.util.Date(it))} ?: label("End date","آخری تاریخ"),maxLines=1)}
      if(rangeStartMillis!=null || rangeEndMillis!=null) IconButton(onClick={rangeStartMillis=null;rangeEndMillis=null}){Icon(Icons.Default.Close,label("Clear date filter","تاریخ فلٹر صاف کریں"))}
    }
    if(customer.currentBalance > .000001 && customer.phone.isNotBlank()) OutlinedButton(onClick = {''',
"Show date range selectors in ledger detail")
patch("app/src/main/java/com/example/ui/dialogs/PremiumCustomerDetailDialog.kt",
'''com.example.util.BusinessUtils.generateAndSharePartyLedgerPdf(context,customer.name,isSupplier,ledgerEntries,customer.currentBalance,currencySymbol,businessProfile,urdu)''',
'''com.example.util.BusinessUtils.generateAndSharePartyLedgerPdf(context,customer.name,isSupplier,ledgerRows.map { it.first },customer.currentBalance,currencySymbol,businessProfile,urdu)''',
"Export only filtered ledger date range")

# Date-range regression tests include inclusive end-of-day and open-ended ranges.
test='''package com.example

import com.example.business.DateRangeFilter
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.*
import org.junit.Test

class DateRangeFilterTest {
  @Test fun startAndEndDatesAreInclusiveInPakistanLocalTime() {
    val old=TimeZone.getDefault()
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Karachi"))
      val pickerDay=Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(2027,0,1,0,0,0) }.timeInMillis
      val localStart=Calendar.getInstance().apply { clear(); set(2027,0,1,0,0,0) }.timeInMillis
      assertTrue(DateRangeFilter.contains(localStart,pickerDay,pickerDay))
      assertTrue(DateRangeFilter.contains(localStart+86_399_999L,pickerDay,pickerDay))
      assertFalse(DateRangeFilter.contains(localStart-1L,pickerDay,pickerDay))
      assertFalse(DateRangeFilter.contains(localStart+86_400_000L,pickerDay,pickerDay))
    } finally { TimeZone.setDefault(old) }
  }
  @Test fun eitherBoundaryCanBeOpen() {
    val old=TimeZone.getDefault()
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Karachi"))
      val pickerDay=Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(2027,0,1,0,0,0) }.timeInMillis
      val localStart=Calendar.getInstance().apply { clear(); set(2027,0,1,0,0,0) }.timeInMillis
      assertTrue(DateRangeFilter.contains(localStart,null,pickerDay))
      assertTrue(DateRangeFilter.contains(localStart,pickerDay,null))
      assertFalse(DateRangeFilter.contains(localStart-1L,pickerDay,null))
      assertFalse(DateRangeFilter.contains(localStart+86_400_000L,null,pickerDay))
    } finally { TimeZone.setDefault(old) }
  }
}
'''
(root/"app/src/test/java/com/example/DateRangeFilterTest.kt").write_text(test,encoding="utf-8")
print("PATCH date-range tests")


# Add the same Pakistan-local date range to Roznamcha cash book and party history.
patch("app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt",
'''@Composable
fun BusinessOperationsScreen(''',
'''@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessOperationsScreen(''',
"Opt in to date pickers on Roznamcha")
patch("app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt",
'''  var roznamchaPeriod by remember { mutableStateOf("TODAY") }
  var roznamchaSubTab by rememberSaveable { mutableStateOf("PARTIES") }''',
'''  var roznamchaPeriod by remember { mutableStateOf("TODAY") }
  var rangeStartMillis by remember { mutableStateOf<Long?>(null) }
  var rangeEndMillis by remember { mutableStateOf<Long?>(null) }
  var showStartPicker by remember { mutableStateOf(false) }
  var showEndPicker by remember { mutableStateOf(false) }
  fun inDateRange(value:Long)=DateRangeFilter.contains(value,rangeStartMillis,rangeEndMillis)
  val rangeDateFormat=remember { SimpleDateFormat("dd MMM yyyy",Locale.getDefault()) }
  if(showStartPicker) {
    val picker=rememberDatePickerState(initialSelectedDateMillis=rangeStartMillis)
    DatePickerDialog(onDismissRequest={showStartPicker=false},confirmButton={TextButton(onClick={rangeStartMillis=picker.selectedDateMillis;if(rangeEndMillis!=null && rangeStartMillis!=null && rangeEndMillis!!<rangeStartMillis!!) rangeEndMillis=null;showStartPicker=false}){Text(text("Apply","لاگو کریں"))}},dismissButton={TextButton(onClick={showStartPicker=false}){Text(text("Cancel","منسوخ"))}}){DatePicker(state=picker)}
  }
  if(showEndPicker) {
    val picker=rememberDatePickerState(initialSelectedDateMillis=rangeEndMillis)
    DatePickerDialog(onDismissRequest={showEndPicker=false},confirmButton={TextButton(onClick={rangeEndMillis=picker.selectedDateMillis;if(rangeStartMillis!=null && rangeEndMillis!=null && rangeEndMillis!!<rangeStartMillis!!) rangeStartMillis=rangeEndMillis;showEndPicker=false}){Text(text("Apply","لاگو کریں"))}},dismissButton={TextButton(onClick={showEndPicker=false}){Text(text("Cancel","منسوخ"))}}){DatePicker(state=picker)}
  }
  var roznamchaSubTab by rememberSaveable { mutableStateOf("PARTIES") }''',
"Roznamcha date range state and pickers")
patch("app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt",
'''      val history=ledgerAll.filter { it.recipientInfo.equals(selectedRoznamchaParty,true) || (master!=null && it.paymentMethod=="ROZNAMCHA_PARTY:${master.id}") }''',
'''      val history=ledgerAll.filter { (it.recipientInfo.equals(selectedRoznamchaParty,true) || (master!=null && it.paymentMethod=="ROZNAMCHA_PARTY:${master.id}")) && inDateRange(it.dateMillis) }''',
"Filter Roznamcha party history by date")
patch("app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt",
'''        val all = state.transactions.filter { it.category == "Roznamcha" }.sortedByDescending { it.dateMillis }''',
'''        val all = state.transactions.filter { it.category == "Roznamcha" && inDateRange(it.dateMillis) }.sortedByDescending { it.dateMillis }''',
"Filter Roznamcha cash book by date")
patch("app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt",
'''            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
              FilterChip(roznamchaPeriod=="TODAY",{roznamchaPeriod="TODAY"},label={Text(text("Today","آج"))})
              FilterChip(roznamchaPeriod=="MONTH",{roznamchaPeriod="MONTH"},label={Text(text("This month","اس ماہ"))})
              FilterChip(roznamchaPeriod=="ALL",{roznamchaPeriod="ALL"},label={Text(text("All time","تمام"))})
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {''',
'''            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
              FilterChip(roznamchaPeriod=="TODAY",{roznamchaPeriod="TODAY"},label={Text(text("Today","آج"))})
              FilterChip(roznamchaPeriod=="MONTH",{roznamchaPeriod="MONTH"},label={Text(text("This month","اس ماہ"))})
              FilterChip(roznamchaPeriod=="ALL",{roznamchaPeriod="ALL"},label={Text(text("All time","تمام"))})
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick={showStartPicker=true},modifier=Modifier.weight(1f)){Text(rangeStartMillis?.let{rangeDateFormat.format(Date(it))} ?: text("Start date","شروع تاریخ"),maxLines=1)}
              OutlinedButton(onClick={showEndPicker=true},modifier=Modifier.weight(1f)){Text(rangeEndMillis?.let{rangeDateFormat.format(Date(it))} ?: text("End date","آخری تاریخ"),maxLines=1)}
              if(rangeStartMillis!=null || rangeEndMillis!=null) IconButton(onClick={rangeStartMillis=null;rangeEndMillis=null}){Icon(Icons.Default.Close,text("Clear date filter","تاریخ فلٹر صاف کریں"))}
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {''',
"Show date range controls on Roznamcha cash book")
patch("app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt",
'''      item {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          if(due>0 && masterData.optString("phone").isNotBlank()) Button(onClick={''',
'''      item {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick={showStartPicker=true},modifier=Modifier.weight(1f)){Text(rangeStartMillis?.let{rangeDateFormat.format(Date(it))} ?: text("Start date","شروع تاریخ"),maxLines=1)}
          OutlinedButton(onClick={showEndPicker=true},modifier=Modifier.weight(1f)){Text(rangeEndMillis?.let{rangeDateFormat.format(Date(it))} ?: text("End date","آخری تاریخ"),maxLines=1)}
          if(rangeStartMillis!=null || rangeEndMillis!=null) IconButton(onClick={rangeStartMillis=null;rangeEndMillis=null}){Icon(Icons.Default.Close,text("Clear date filter","تاریخ فلٹر صاف کریں"))}
        }
      }
      item {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          if(due>0 && masterData.optString("phone").isNotBlank()) Button(onClick={''',
"Show date range controls on Roznamcha party ledger")
