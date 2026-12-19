package com.example.ui.dialogs

import com.example.business.LedgerPeriods
import com.example.ui.components.LedgerPeriodActions
import com.example.ui.components.LedgerStatementLine
import com.example.ui.components.ledgerAmountColor
import android.content.Intent

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.*
import com.example.business.PaymentPromise
import com.example.ui.components.PaymentReminderActions
import com.example.util.BusinessProfile
import com.example.util.BusinessUtils
import com.example.util.ThermalReceiptImage
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailDialog(customer: Customer, invoices: List<Invoice>, businessProfile: BusinessProfile,
  currencySymbol: String = "Rs", onEditCustomer: (Customer) -> Unit = {}, onSelectInvoice: (Invoice) -> Unit = {},
  onNewBillForCustomer: (Customer) -> Unit, onDeleteCustomer: (Customer) -> Unit, onDismiss: () -> Unit,
  appLanguage: AppLanguage = AppLanguage.ENGLISH,
  businessRecords: List<com.example.business.BusinessRecord> = emptyList(),
  onReceiveCash: (Double, String, (String?) -> Unit) -> Unit = { _, _, done -> done("Receipt action unavailable") },
  onPostSupplierBill: (Double, String, (String?) -> Unit) -> Unit = { _, _, done -> done("Supplier bill action unavailable") },
  onPaySupplier: (Double, String, (String?) -> Unit) -> Unit = { _, _, done -> done("Supplier payment action unavailable") }) {
  val urdu = appLanguage == AppLanguage.URDU
  fun label(en: String, ur: String) = if (urdu) ur else en
  fun money(value: Double) = String.format(java.util.Locale.US, "%s %,.2f", currencySymbol, value)
  val context = androidx.compose.ui.platform.LocalContext.current
  val khataScheme = MaterialTheme.colorScheme
  val customerMetadata=runCatching { JSONObject(customer.detailsJson) }.getOrDefault(JSONObject())
  val isSupplier=customerMetadata.optString("partyRole","CUSTOMER")=="SUPPLIER"
  val customerDescription = customerMetadata.optString("description")
  var rangeStartMillis by remember { mutableStateOf<Long?>(null) }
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
  val ledgerRows=allLedgerRows.filter { inDateRange(it.first.createdAt) }
  fun signedLedgerAmount(entry: com.example.business.BusinessRecord): Double? =
    if (entry.kind != "CUSTOMER_CREDIT") null else if (isSupplier) -entry.amount else entry.amount
  fun shareLedgerReceipt(entry: com.example.business.BusinessRecord, balance: Double, pdf: Boolean = false) {
    val debit=entry.kind=="CUSTOMER_DEBIT"
    val date=java.text.SimpleDateFormat("dd MMM yyyy • hh:mm a",java.util.Locale("en","PK")).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(java.util.Date(entry.createdAt))
    val invoice = invoices.firstOrNull { it.customerId == customer.id &&
      it.id.toString() == runCatching { JSONObject(entry.payload).optString("invoiceId") }.getOrDefault("") }
    val detail = listOfNotNull(entry.title,
      invoice?.let { PaymentPromise.read(it.detailsJson) }?.takeIf { debit }?.let { PaymentPromise.label(it, urdu) }).joinToString("\n")
    ThermalReceiptImage.shareSingleTransactionReceipt(context=context,title=label("Khata Transaction Receipt","کھاتہ لین دین کی رسید"),businessName=businessProfile.businessName,receiptRef="KH-"+entry.id.takeLast(8).uppercase(),partyLabel=label(if(isSupplier) "Supplier" else "Customer",if(isSupplier) "سپلائر" else "گاہک"),partyName=customer.name,transactionLabel=label("Transaction","لین دین"),transactionValue=if(debit) label("Debit / payable","ادھار / واجب الادا") else label("Credit / payment received","جمع / رقم وصول"),amountLabel=label("Amount","رقم"),amount=signedLedgerAmount(entry)?.let { LedgerPeriods.signed(it, currencySymbol) } ?: money(entry.amount),dateLabel=label("Date","تاریخ"),date=date,detailsLabel=label("Details","تفصیل"),details=detail,balanceLabel=label("Running balance","مسلسل بقایا"),balance=money(balance),stamp=if(debit) "DUE" else "RECEIVED",profile=businessProfile,pdf=pdf)
  }
  var billSearch by remember { mutableStateOf("") }
  var receive by remember { mutableStateOf(false) }
  var supplierBill by remember { mutableStateOf(false) }
  var supplierPayment by remember { mutableStateOf(false) }
  var amount by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf("") }
  fun resetEntry(){amount="";note="";error="";busy=false;receive=false;supplierBill=false;supplierPayment=false}
  val allBills = invoices.filter { it.customerId == customer.id }.sortedByDescending { it.dateMillis }
  val bills = allBills.filter { inDateRange(it.dateMillis) }
  val nextDueBill = allBills.filter { it.remainingBalance > .000001 && it.paymentStatus != "PENDING_APPROVAL" }
    .mapNotNull { bill -> PaymentPromise.read(bill.detailsJson)?.let { bill to it } }.minByOrNull { it.second }
  MaterialTheme(colorScheme=khataScheme) { BusinessForm(label(if(isSupplier) "Supplier Ledger" else "Customer Khata",if(isSupplier) "سپلائر کھاتہ" else "گاہک کا کھاتہ"),if(isSupplier) label("Record purchase / payable","خریداری / واجب الادا درج کریں") else label("New Bill / Udhar","نیا بل / ادھار"),onDismiss,{if(isSupplier){amount="";note="";supplierBill=true}else onNewBillForCustomer(customer)}) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
      com.example.ui.components.PartyPhoto(com.example.ui.components.partyPhotoUri(customer.detailsJson),
        label("Account photo", "کھاتے کی تصویر"), 64.dp, label("Close", "بند کریں"),
        label("Photo unavailable", "تصویر دستیاب نہیں"))
      Spacer(Modifier.width(12.dp))
      Column(Modifier.weight(1f)) {
        Text(customer.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (customer.phone.isNotBlank()) Text(customer.phone)
      }
      FilledTonalIconButton(onClick = { onEditCustomer(customer) }) {
        Icon(Icons.Default.Edit, label("Edit account", "کھاتے کی ترمیم"))
      }
    }
    if (customerDescription.isNotBlank()) {
      Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=androidx.compose.foundation.shape.RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
          Text(label(if(isSupplier) "Supplier description" else "Customer description",if(isSupplier) "سپلائر کی تفصیل" else "گاہک کی تفصیل"),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onPrimaryContainer)
          Text(customerDescription,color=MaterialTheme.colorScheme.onPrimaryContainer)
        }
      }
    }
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
      Column(Modifier.padding(22.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
        Text(label(if(isSupplier) "Payable to supplier" else "Customer outstanding",if(isSupplier) "سپلائر کو واجب الادا" else "گاہک سے وصول طلب")); Text(money(kotlin.math.abs(customer.currentBalance)), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
      }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick={showStartPicker=true},modifier=Modifier.weight(1f)){Text(rangeStartMillis?.let{rangeDateFormat.format(java.util.Date(it))} ?: label("Start date","شروع تاریخ"),maxLines=1)}
      OutlinedButton(onClick={showEndPicker=true},modifier=Modifier.weight(1f)){Text(rangeEndMillis?.let{rangeDateFormat.format(java.util.Date(it))} ?: label("End date","آخری تاریخ"),maxLines=1)}
      if(rangeStartMillis!=null || rangeEndMillis!=null) IconButton(onClick={rangeStartMillis=null;rangeEndMillis=null}){Icon(Icons.Default.Close,label("Clear date filter","تاریخ فلٹر صاف کریں"))}
    }
    PaymentReminderActions(customer.name, customer.currentBalance, currencySymbol, businessProfile, urdu,
      nextDueBill?.takeIf { kotlin.math.abs(it.first.remainingBalance - customer.currentBalance) < .000001 }?.second,
      customerMetadata.optString("email"), customer.phone, isSupplier)
    if(isSupplier) {
      Button(onClick={amount="";note="";error="";supplierBill=true},modifier=Modifier.fillMaxWidth().height(52.dp)){Icon(Icons.Default.Add,null);Spacer(Modifier.width(8.dp));Text(label("Record purchase / new payable","خریداری / نیا واجب الادا درج کریں"))}
      OutlinedButton(onClick={amount="";note="";error="";supplierPayment=true},enabled=customer.currentBalance>0.000001,modifier=Modifier.fillMaxWidth().height(52.dp)){Icon(Icons.Default.Payments,null);Spacer(Modifier.width(8.dp));Text(label("Pay supplier","سپلائر کو ادائیگی کریں"))}
    } else Button(onClick = { receive = true }, enabled = customer.currentBalance > 0, modifier = Modifier.fillMaxWidth().height(54.dp)) { Icon(Icons.Default.Add, null); Text(label("Cash Received", "پیسے وصول ہوئے")) }
    LedgerPeriodActions(customer.name, ledgerRows.map { (entry, _) ->
      LedgerStatementLine(entry.createdAt, entry.title, signedLedgerAmount(entry), originalAmount = money(entry.amount))
    }, businessProfile, currencySymbol, urdu)
    OutlinedButton(onClick = {
      val statement=buildString { appendLine(businessProfile.businessName);appendLine(if(isSupplier) label("SUPPLIER LEDGER","سپلائر کھاتہ") else label("CUSTOMER LEDGER","گاہک کھاتہ"));appendLine(customer.name);appendLine(label("Current balance: ","موجودہ بقایا: ")+money(customer.currentBalance));ledgerRows.forEach { (entry,balance) -> appendLine(java.text.SimpleDateFormat("dd MMM yyyy HH:mm",java.util.Locale.getDefault()).format(java.util.Date(entry.createdAt))+" • "+(if(entry.kind=="CUSTOMER_DEBIT") label("Debit","ادھار") else label("Credit","وصولی"))+" • "+money(entry.amount)+" • "+label("Balance ","بقایا ")+money(balance)+if(entry.title.isBlank()) "" else " • "+entry.title) };bills.forEach { bill ->
        val billDate = rangeDateFormat.format(java.util.Date(bill.dateMillis))
        appendLine("$billDate • ${bill.invoiceNumber} • ${money(bill.netTotal())}")
        appendLine(label("Paid: ", "ادا شدہ: ") + money(bill.amountPaid) + " • " + label("Due: ", "بقایا: ") + money(bill.remainingBalance))
        if (bill.remainingBalance > .000001) PaymentPromise.read(bill.detailsJson)?.let { appendLine(PaymentPromise.label(it, urdu)) }
      } }
      ThermalReceiptImage.shareKhataStatement(context,label(if(isSupplier) "Supplier Ledger Statement" else "Customer Khata Statement",if(isSupplier) "سپلائر کے کھاتے کی تفصیل" else "گاہک کے کھاتے کی تفصیل"),statement,businessProfile)
    }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(8.dp)); Text(label("Share Statement / WhatsApp", "تفصیل شیئر کریں / واٹس ایپ")) }
    OutlinedButton(onClick={com.example.util.BusinessUtils.generateAndSharePartyLedgerPdf(context,customer.name,isSupplier,ledgerRows.map { it.first },customer.currentBalance,currencySymbol,businessProfile,urdu)},modifier=Modifier.fillMaxWidth()) {
      Icon(Icons.Default.PictureAsPdf,null);Spacer(Modifier.width(8.dp));Text(label("Export full ledger PDF","مکمل کھاتے کی PDF بنائیں"))
    }
    OutlinedButton(onClick = {
      val latestEntry = ledgerRows.lastOrNull()
      if (latestEntry != null) shareLedgerReceipt(latestEntry.first, latestEntry.second)
      else {
        val latestBill = bills.firstOrNull()
        if (latestBill != null) {
          ThermalReceiptImage.share(context, latestBill, businessProfile, currencySymbol)
        }
      }
    }, enabled = ledgerRows.isNotEmpty() || bills.isNotEmpty(), modifier = Modifier.fillMaxWidth().testTag("khata_share_receipt")) {
      Icon(Icons.Default.ReceiptLong, null); Spacer(Modifier.width(8.dp)); Text(label("Share Latest Transaction Receipt", "آخری لین دین کی رسید شیئر کریں"))
    }
    Text(label("Dated ledger • running balance","تاریخ وار کھاتہ • مسلسل بقایا"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
    if(ledgerRows.isEmpty()) Text(label("No ledger entries yet","ابھی کوئی کھاتہ اندراج موجود نہیں"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    ledgerRows.asReversed().forEach { (entry,balance) ->
      Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text(if(entry.kind=="CUSTOMER_DEBIT") label(if(isSupplier) "Purchase / Debit" else "Credit given / Debit",if(isSupplier) "خریداری / ادھار" else "ادھار دیا") else label(if(isSupplier) "Payment / Credit" else "Cash received / Credit",if(isSupplier) "ادائیگی / جمع" else "رقم وصول"),fontWeight=FontWeight.SemiBold)
            val signed = signedLedgerAmount(entry)
            Text(signed?.let { LedgerPeriods.signed(it, currencySymbol) } ?: money(entry.amount),
              fontWeight = FontWeight.Bold, color = ledgerAmountColor(signed))
          }
          Text(java.text.SimpleDateFormat("dd MMM yyyy • hh:mm a",java.util.Locale("en","PK")).format(java.util.Date(entry.createdAt)),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
          Text(entry.title,style=MaterialTheme.typography.bodySmall)
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
            Text(label("Running balance: ","مسلسل بقایا: ")+LedgerPeriods.signed(balance, currencySymbol),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelMedium)
            IconButton(onClick = { shareLedgerReceipt(entry, balance, pdf = true) }) {
              Icon(Icons.Default.PictureAsPdf, label("Share PDF receipt", "پی ڈی ایف رسید شیئر کریں"))
            }
            IconButton(onClick = { shareLedgerReceipt(entry, balance) }) {
              Icon(Icons.Default.Share, label("Share receipt image", "رسید کی تصویر شیئر کریں"))
            }
          }
        }
      }
    }
    if(!isSupplier) Text(label("Bill history (${bills.size})", "بلوں کی تفصیل (${bills.size})"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    if(!isSupplier) {
      if (bills.isEmpty()) Text(label("No bills yet", "ابھی کوئی بل نہیں"))
      BusinessField(billSearch, label("Search bill number", "بل نمبر تلاش کریں")) { billSearch = it }
      bills.filter { it.invoiceNumber.contains(billSearch, true) }.forEach { bill -> Surface(onClick = { onSelectInvoice(bill) }, shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
          Row { Text(bill.invoiceNumber, Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text(money(bill.netTotal())) }
          if (bill.remainingBalance > .000001) PaymentPromise.read(bill.detailsJson)?.let { date ->
            Text(PaymentPromise.label(date, urdu))
            if (bill.paymentStatus != "PENDING_APPROVAL" &&
              kotlin.math.abs(bill.remainingBalance - customer.currentBalance) >= .000001) {
              PaymentReminderActions(customer.name, bill.remainingBalance, currencySymbol, businessProfile, urdu,
                date, customerMetadata.optString("email"), customer.phone)
            }
          }
          Text(java.text.SimpleDateFormat("d MMM yyyy • hh:mm a", java.util.Locale("en","PK")).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(java.util.Date(bill.dateMillis)), style = MaterialTheme.typography.bodySmall)
          Text(label("Received: ", "وصول شدہ: ") + money(bill.amountPaid) + " • " + label("Due: ", "بقایہ: ") + money(bill.remainingBalance), color = MaterialTheme.colorScheme.primary)
        }
      } }
    }
    if(!isSupplier) TextButton(onClick={onEditCustomer(customer)}) { Text(label("Edit customer details","گاہک کی تفصیل تبدیل کریں")) }
  } }
  if (receive || supplierBill || supplierPayment) AlertDialog(onDismissRequest={if(!busy)resetEntry()},title={Text(label(when {supplierBill->"Record supplier purchase";supplierPayment->"Pay supplier";else->"Receive cash"},when {supplierBill->"سپلائر خریداری درج کریں";supplierPayment->"سپلائر کو ادائیگی";else->"کیش وصول کریں"}))},text = {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      BusinessField(amount,label("Amount ($currencySymbol)","رقم ($currencySymbol)"),true){amount=it}
      BusinessField(note,label(if(supplierBill) "Bill / purchase description" else "Note",if(supplierBill) "بل / خریداری کی تفصیل" else "نوٹ")){note=it}
      Text(label(when {supplierBill->"This adds to the supplier payable; cash is unchanged until you pay.";supplierPayment->"Payment is deducted from your cash account and supplier payable.";else->"Applied to oldest unpaid bills and your cash account."},when {supplierBill->"یہ سپلائر کے واجب الادا میں شامل ہوگا؛ ادائیگی تک کیش نہیں بدلے گا۔";supplierPayment->"ادائیگی کیش اکاؤنٹ اور سپلائر کے بقایا سے منہا ہوگی۔";else->"پرانے بقایا بل اور کیش اکاؤنٹ میں محفوظ ہوگا۔"}),style=MaterialTheme.typography.bodySmall)
      if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
      if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
    }
  }, confirmButton = { TextButton(onClick = {
    val entered=amount.toDoubleOrNull()
    if(entered==null || !entered.isFinite() || entered<=0) error=label("Enter a valid amount","درست رقم درج کریں")
    else {busy=true;val post:(Double,String,(String?)->Unit)->Unit=when {supplierBill->onPostSupplierBill;supplierPayment->onPaySupplier;else->onReceiveCash};post(entered,note){failure->if(failure==null)resetEntry() else {busy=false;error=failure}}}
  }, enabled = !busy) { Text(label("Save Receipt", "وصولی محفوظ کریں")) } }, dismissButton = { TextButton(onClick={if(!busy)resetEntry()},enabled=!busy){Text(label("Cancel","منسوخ"))} })
}
