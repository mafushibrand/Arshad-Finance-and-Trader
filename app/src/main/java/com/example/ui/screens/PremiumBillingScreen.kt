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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONObject


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingScreen(
  uiState: FinanceUiState,
  onOpenAddInvoice: () -> Unit,
  onOpenEditInvoice: (Invoice) -> Unit,
  onSelectInvoice: (Invoice) -> Unit,
  onOpenAddCustomer: () -> Unit,
  onEditCustomer: (Customer) -> Unit,
  onSelectCustomer: (Customer) -> Unit,
  onOpenEditProfile: () -> Unit,
  onOpenShopProfile: () -> Unit,
  onOpenIndustryCatalog: () -> Unit,
  onDeleteInvoice: (Invoice) -> Unit,
  onOpenAddProduct: () -> Unit = {},
  onOpenAddSupplier: () -> Unit = onOpenAddCustomer,
  modifier: Modifier = Modifier,
  onOpenArchive: (() -> Unit)? = null
) {
  var advanced by rememberSaveable { mutableStateOf(false) }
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
  if (advanced) {
    BackHandler { advanced=false }
    val entries=uiState.businessRecords.filter { it.kind in listOf("CUSTOMER_DEBIT","CUSTOMER_CREDIT") && it.status!="VOID" && inDateRange(it.createdAt) }.sortedByDescending { it.createdAt }
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
      TextButton(onClick={advanced=false},modifier=Modifier.padding(horizontal=16.dp)){Icon(Icons.Default.ArrowBack,null);Spacer(Modifier.width(8.dp));Text(uiState.word("Back to Khata","کھاتہ پر واپس"))}
      PremiumPage(uiState.word("Khata activity & statements","کھاتہ سرگرمیاں اور اسٹیٹمنٹ"),uiState.word("Dated customer and supplier ledger postings","گاہک اور سپلائر کی تاریخ وار کھاتہ انٹریز"),Icons.Default.MenuBook,Modifier.weight(1f)) {
        item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          val suppliers=uiState.customers.filter { runCatching { JSONObject(it.detailsJson).optString("partyRole")=="SUPPLIER" }.getOrDefault(false) }
          val customers=uiState.customers.size-suppliers.size
          Metric(uiState.word("Customers","گاہک"),customers.toString(),MaterialTheme.colorScheme.primaryContainer,Modifier.weight(1f))
          Metric(uiState.word("Suppliers","سپلائرز"),suppliers.size.toString(),MaterialTheme.colorScheme.secondaryContainer,Modifier.weight(1f))
        } }
        item { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick={showStartPicker=true},modifier=Modifier.weight(1f)){Text(rangeStartMillis?.let{rangeDateFormat.format(Date(it))} ?: uiState.word("Start date","شروع تاریخ"),maxLines=1)}
          OutlinedButton(onClick={showEndPicker=true},modifier=Modifier.weight(1f)){Text(rangeEndMillis?.let{rangeDateFormat.format(Date(it))} ?: uiState.word("End date","آخری تاریخ"),maxLines=1)}
          if(rangeStartMillis!=null || rangeEndMillis!=null) IconButton(onClick={rangeStartMillis=null;rangeEndMillis=null}){Icon(Icons.Default.Close,uiState.word("Clear date filter","تاریخ فلٹر صاف کریں"))}
        } }
        if(entries.isEmpty()) item { EmptyList(uiState.word("No ledger activity in this date range","اس تاریخ میں کھاتہ سرگرمی نہیں"),uiState.word("Change or clear the date range to see more entries.","مزید اندراجات کے لیے تاریخ تبدیل یا صاف کریں۔"),Icons.Default.MenuBook) }
        items(entries,key={it.id}) { entry ->
          val party=uiState.customers.firstOrNull { it.id.toString()==entry.party }
          val supplier=party?.let { runCatching { JSONObject(it.detailsJson).optString("partyRole")=="SUPPLIER" }.getOrDefault(false) } ?: false
          val date=SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).format(Date(entry.createdAt))
          ListTile(party?.name ?: uiState.word("Archived account","آرکائیو کھاتہ"),"$date • ${entry.title}",if(supplier) Icons.Default.LocalShipping else Icons.Default.Person,
            (if(entry.kind=="CUSTOMER_DEBIT") "+ " else "− ")+uiState.money(entry.amount),if(entry.kind=="CUSTOMER_DEBIT") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
            click={if(party!=null) onSelectCustomer(party)})
        }
      }
    }
    return
  }
  var search by rememberSaveable { mutableStateOf("") }
  var filter by rememberSaveable { mutableIntStateOf(0) }
  var selectedCustomerId by rememberSaveable { mutableStateOf(0L) }
  var partyFilter by rememberSaveable { mutableIntStateOf(0) }
  var insightsExpanded by rememberSaveable { mutableStateOf(false) }
  fun isSupplier(party: Customer): Boolean = runCatching { JSONObject(party.detailsJson).optString("partyRole","CUSTOMER")=="SUPPLIER" }.getOrDefault(false)
  val customerRecords=uiState.customers.filterNot(::isSupplier)
  val supplierRecords=uiState.customers.filter(::isSupplier)
  val receivableTotal=customerRecords.sumOf { it.currentBalance.coerceAtLeast(0.0) }
  val advanceTotal=customerRecords.sumOf { (-it.currentBalance).coerceAtLeast(0.0) }
  val supplierPayable=supplierRecords.sumOf { it.currentBalance.coerceAtLeast(0.0) }
  val supplierAdvance=supplierRecords.sumOf { (-it.currentBalance).coerceAtLeast(0.0) }
  val overdueBills = uiState.invoices.count { it.remainingBalance > .000001 && System.currentTimeMillis() - it.dateMillis >= 30L * 24L * 60L * 60L * 1000L }
  val customers = uiState.customers.filter { isSupplier(it)==(partyFilter==1) }
    .filter { search.isBlank() || it.name.contains(search,true) || it.phone.contains(search,true) }
    .let { list -> when(filter) { 1 -> list.filter { it.currentBalance > .000001 }; 2 -> list.filter { it.currentBalance < -.000001 }; else -> list } }
    .sortedByDescending { kotlin.math.abs(it.currentBalance) }
  val bills = uiState.invoices.filter { inDateRange(it.dateMillis) && (search.isBlank() || it.customerName.contains(search, true) || it.invoiceNumber.contains(search, true)) && (filter != 4 || it.remainingBalance > 0.0) }
  PremiumPage(uiState.word(if(partyFilter==1) "Khata & suppliers" else "Khata & customers",if(partyFilter==1) "کھاتہ اور سپلائرز" else "کھاتہ اور گاہک"),uiState.word(if (partyFilter == 1) "Supplier balances and payments" else "Customer balances and receipts", if (partyFilter == 1) "سپلائر کے بقایا جات اور ادائیگیاں" else "گاہک کے بقایا جات اور رسیدیں"),Icons.Default.ReceiptLong,
    modifier,uiState.word(if(partyFilter==1) "Add supplier" else "Add customer",if(partyFilter==1) "نیا سپلائر" else "نیا گاہک"),if(partyFilter==1) onOpenAddSupplier else onOpenAddCustomer,
    footer = { Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      PremiumButton(uiState.word(if(partyFilter==1) "New supplier" else "New customer",if(partyFilter==1) "نیا سپلائر" else "نیا گاہک"),if(partyFilter==1) onOpenAddSupplier else onOpenAddCustomer,modifier=Modifier.weight(1f))
      PremiumButton(uiState.word("New bill", "نیا بل"), onOpenAddInvoice, modifier = Modifier.weight(1f))
    } }) {
    if (onOpenArchive != null) item {
      OutlinedButton(onClick = onOpenArchive, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.FolderOpen, null)
        Spacer(Modifier.width(8.dp))
        Text(uiState.word("Uploaded history", "اپ لوڈ شدہ ریکارڈ"))
      }
    }
    item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Metric(uiState.word(if(partyFilter==1) "To pay" else "To collect",if(partyFilter==1) "ادا کرنا ہے" else "وصول طلب"),
        uiState.money(if(partyFilter==1) supplierPayable else receivableTotal),MaterialTheme.colorScheme.primaryContainer,Modifier.weight(1f))
      Metric(uiState.word(if(partyFilter==1) "Suppliers" else "Customers",if(partyFilter==1) "سپلائرز" else "گاہک"),
        (if(partyFilter==1) supplierRecords else customerRecords).size.toString(),modifier=Modifier.weight(1f))
    } }
    item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Metric(uiState.word(if(partyFilter==1) "Supplier advances" else "Collected",if(partyFilter==1) "سپلائر ایڈوانس" else "وصول شدہ"),
        uiState.money(if(partyFilter==1) supplierAdvance else uiState.invoices.sumOf { it.amountPaid }),MaterialTheme.colorScheme.secondaryContainer,Modifier.weight(1f))
      Metric(uiState.word(if(partyFilter==1) "Supplier accounts" else "Due bills",if(partyFilter==1) "سپلائر کھاتے" else "بقایا بل"),
        (if(partyFilter==1) supplierRecords.count { it.currentBalance > .000001 } else uiState.invoices.count { it.remainingBalance > .000001 }).toString(),MaterialTheme.colorScheme.primaryContainer,Modifier.weight(1f))
    } }
    item {
      Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AccountBalanceWallet, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(8.dp))
            Text(uiState.word("Khata health & collection", "کھاتہ کی صورتحال اور وصولی"), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onTertiaryContainer)
            TextButton(onClick = { insightsExpanded = !insightsExpanded }) { Text(if (insightsExpanded) uiState.word("Hide", "چھپائیں") else uiState.word("Details", "تفصیل"), color = MaterialTheme.colorScheme.onTertiaryContainer) }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Metric(uiState.word(if(partyFilter==1) "Payables" else "Receivable",if(partyFilter==1) "واجب الادا" else "وصول طلب"),
              uiState.money(if(partyFilter==1) supplierPayable else receivableTotal),MaterialTheme.colorScheme.surface,Modifier.weight(1f))
            Metric(uiState.word(if(partyFilter==1) "Supplier advances" else "Customer advances",if(partyFilter==1) "سپلائر ایڈوانس" else "گاہک ایڈوانس"),
              uiState.money(if(partyFilter==1) supplierAdvance else advanceTotal),MaterialTheme.colorScheme.surface,Modifier.weight(1f))
          }
          if (insightsExpanded) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(uiState.word("Bills overdue 30+ days", "30 دن سے زائد پرانے بقایا بل"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
              Text(overdueBills.toString(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(uiState.word("Total invoice value", "کل بلوں کی مالیت"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
              Text(uiState.money(uiState.invoices.sumOf { it.netTotal() }), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(uiState.word("Total outstanding", "کل بقایا"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
              Text(uiState.money(uiState.invoices.sumOf { it.remainingBalance }), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
          }
        }
      }
    }
    item {
      Card(shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),
        border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(6.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
          FilterChip(selected=partyFilter==0,onClick={partyFilter=0;filter=0;search="";selectedCustomerId=0L},
            label={Text(uiState.word("Customers","گاہک"))},modifier=Modifier.weight(1f))
          FilterChip(selected=partyFilter==1,onClick={partyFilter=1;filter=0;search="";selectedCustomerId=0L},
            label={Text(uiState.word("Suppliers","سپلائرز"))},modifier=Modifier.weight(1f).testTag("khata_suppliers_filter"))
        }
      }
    }
    if(partyFilter==1) item {
      Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Metric(uiState.word("Payables","واجب الادا"),uiState.money(supplierPayable),MaterialTheme.colorScheme.errorContainer,Modifier.weight(1f))
        Metric(uiState.word("Supplier advances","سپلائر ایڈوانس"),uiState.money(supplierAdvance),MaterialTheme.colorScheme.secondaryContainer,Modifier.weight(1f))
      }
    }
    item { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick={showStartPicker=true},modifier=Modifier.weight(1f)){Text(rangeStartMillis?.let{rangeDateFormat.format(Date(it))} ?: uiState.word("Start date","شروع تاریخ"),maxLines=1)}
      OutlinedButton(onClick={showEndPicker=true},modifier=Modifier.weight(1f)){Text(rangeEndMillis?.let{rangeDateFormat.format(Date(it))} ?: uiState.word("End date","آخری تاریخ"),maxLines=1)}
      if(rangeStartMillis!=null || rangeEndMillis!=null) IconButton(onClick={rangeStartMillis=null;rangeEndMillis=null}){Icon(Icons.Default.Close,uiState.word("Clear date filter","تاریخ فلٹر صاف کریں"))}
    } }
    item { SearchBox(search,uiState.word("Search customer, phone or invoice","گاہک، فون یا بل تلاش کریں")) { search=it } }
    item { FilterRow(if(partyFilter==1) listOf(uiState.word("All suppliers","تمام سپلائرز"),uiState.word("To pay","ادا کرنا ہے"),uiState.word("Advance","ایڈوانس"))
      else listOf(uiState.word("All customers","تمام گاہک"),uiState.word("To collect","وصول طلب"),uiState.word("Advance","ایڈوانس"),uiState.word("All bills","تمام بل"),uiState.word("Due bills","بقایا بل")),filter) { filter=it } }
    if (filter in 0..2) {
      if (customers.isEmpty()) item { EmptyList(uiState.word("Your khata starts here", "آپ کا کھاتہ یہاں سے شروع ہوتا ہے"), uiState.word("Add a customer to track their balance.", "حساب رکھنے کے لیے نیا گاہک شامل کریں۔"), Icons.Default.PeopleAlt) }
      items(customers, key = { it.id }) { customer ->
        val balanceLabel=when { customer.currentBalance > .000001 -> uiState.word(if(isSupplier(customer)) "To pay" else "To collect",if(isSupplier(customer)) "ادا کرنا ہے" else "وصول طلب"); customer.currentBalance < -.000001 -> uiState.word("Advance","ایڈوانس"); else -> uiState.word("Clear","حساب صاف") }
        ListTile(customer.name, customer.phone.ifBlank { customer.customerType } + " • " + balanceLabel, Icons.Default.Person, uiState.money(kotlin.math.abs(customer.currentBalance)), MaterialTheme.colorScheme.primaryContainer, { selectedCustomerId = if (selectedCustomerId == customer.id) 0L else customer.id }, imageUri = com.example.ui.components.partyPhotoUri(customer.detailsJson)) {
        TextButton(onClick = { onEditCustomer(customer) }) { Text(uiState.word("Edit", "ترمیم")) }
        TextButton(onClick = { onSelectCustomer(customer) }) { Text(uiState.word("Open ledger", "کھاتہ کھولیں")) }
      }
      if (selectedCustomerId == customer.id) {
        val customerBills = uiState.invoices.filter { it.customerId == customer.id }
        val billed = customerBills.sumOf { it.netTotal() }
        val paid = customerBills.sumOf { it.amountPaid }
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
          Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(uiState.word(if(isSupplier(customer)) "Supplier account detail" else "Customer account detail",if(isSupplier(customer)) "سپلائر کے کھاتے کی تفصیل" else "گاہک کے کھاتے کی تفصیل"),fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
              Text(uiState.money(kotlin.math.abs(customer.currentBalance)), fontWeight = FontWeight.ExtraBold, color = if (customer.currentBalance > .000001) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Metric(uiState.word("Total billed", "کل بلنگ"), uiState.money(billed), MaterialTheme.colorScheme.surface, Modifier.weight(1f))
              Metric(uiState.word("Paid", "وصول شدہ"), uiState.money(paid), MaterialTheme.colorScheme.surface, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Metric(uiState.word("Open bills", "بقایا بل"), customerBills.count { it.remainingBalance > .000001 }.toString(), MaterialTheme.colorScheme.surface, Modifier.weight(1f))
              Metric(uiState.word("Transactions", "لین دین"), customerBills.size.toString(), MaterialTheme.colorScheme.surface, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick = { onEditCustomer(customer) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Edit, null); Spacer(Modifier.width(5.dp)); Text(uiState.word("Edit profile", "پروفائل تبدیل کریں")) }
              Button(onClick = { onSelectCustomer(customer) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.AccountBalance, null); Spacer(Modifier.width(5.dp)); Text(uiState.word(if(isSupplier(customer)) "Open supplier ledger" else "Ledger & receive",if(isSupplier(customer)) "سپلائر کھاتہ کھولیں" else "کھاتہ اور وصولی")) }
            }
          }
        }
      }
      }
    } else {
      if (bills.isEmpty()) item { EmptyList(uiState.word("No bills found", "کوئی بل نہیں ملا"), uiState.word("Saved bills will appear here.", "محفوظ بل یہاں نظر آئیں گے۔"), Icons.Default.ReceiptLong) }
      items(bills, key = { it.id }) { bill -> ListTile(bill.customerName, "${bill.invoiceNumber} • ${SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(Date(bill.dateMillis))}", Icons.Default.ReceiptLong, uiState.money(bill.netTotal()), click = { onSelectInvoice(bill) }) {
        Text(if (bill.paymentStatus == "PENDING_APPROVAL") uiState.word("Receipt awaiting review", "رسید کی منظوری باقی") else uiState.word("Due: ", "بقایہ: ") + uiState.money(bill.remainingBalance), color = if (bill.remainingBalance > 0) Color(0xFFAF4C26) else Forest, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        if(uiState.userRole==UserRole.OWNER) TextButton(enabled = bill.paymentStatus !in listOf("RETURNED","PARTIAL_RETURN"),onClick = { onOpenEditInvoice(bill) }) { Text(uiState.word("Edit", "ترمیم")) }
      } }
    }
    item { AdvancedButton(uiState) { advanced = true } }
  }
}
