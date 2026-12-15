package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.*
import com.example.business.*
import com.example.data.model.*
import com.example.util.UrduAutoTranslator
import com.example.util.ThermalReceiptImage
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.dialogs.*
import org.json.JSONObject
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BusinessOperationsScreen(state: FinanceUiState, viewModel: FinanceViewModel, startSection: String? = null, onAddAccount: () -> Unit = {}) {
  val area by viewModel.operationsArea.collectAsState()
  if(area=="commerce") { TradeWorkspaceScreen(state,viewModel,{viewModel.operationsArea.value="hub"});return }
  if(area=="advanced") { AdvancedWorkspaceScreen(state,viewModel,{viewModel.operationsArea.value="hub"});return }
  val urdu=state.appLanguage==AppLanguage.URDU
  val receiptContext=LocalContext.current
  val archiveScope = rememberCoroutineScope()
  var preparingZip by remember { mutableStateOf(false) }
  fun text(en: String, ur: String)=if(urdu) ur else en
  val sections=linkedMapOf("ROZNAMCHA" to text("Roznamcha","روزنامچہ"),"JOB" to text("Jobs","جاب کارڈ"),"APPOINTMENT" to text("Appointments","اپائنٹمنٹ"),"BOM" to text("Recipes / BOM","ریسپی / بی او ایم"),"PRODUCTION" to text("Production","پیداوار"),"SUPPLIER" to text("Suppliers","سپلائر"),"STAFF" to text("Staff Book","اسٹاف بک"),"MOVEMENTS" to text("Stock history","اسٹاک تاریخ"),"QUOTATION" to text("Quotations","کوٹیشن"),"ORDER" to text("Orders","آرڈر"),"CHALLAN" to text("Challans","چالان"),"PROJECT" to text("Projects","پروجیکٹ"),"RENTAL" to text("Rentals","کرایہ"),"SUBSCRIPTION" to text("Recurring dues","ماہانہ واجبات"),"BRANCH" to text("Branches","برانچ"),"WAREHOUSE" to text("Warehouses","گودام"),"AUDIT" to text("Audit log","آڈٹ لاگ"),"UNITS" to text("Units","یونٹ"),"DEMO" to text("Demo workspaces","ڈیمو کاروبار")).filterKeys {when(it){"BOM","PRODUCTION"->state.features.manufacturing;"RENTAL"->state.features.rentals;"APPOINTMENT"->state.features.appointments;else->true}}.filterKeys { if (startSection == "ROZNAMCHA") it == "ROZNAMCHA" else it !in listOf("ROZNAMCHA","DEMO") }
  var section by remember(startSection) { mutableStateOf(startSection ?: "JOB") }
  LaunchedEffect(startSection, sections.keys) {
    if (startSection != null && startSection in sections) section = startSection
    else if(section !in sections)section="JOB"
  }
  var query by remember { mutableStateOf("") }
  var form by remember { mutableStateOf(false) }
  var billing by remember {mutableStateOf<BusinessRecord?>(null)}
  var selected by remember { mutableStateOf<BusinessRecord?>(null) }
  var editingRoznamcha by remember { mutableStateOf<Transaction?>(null) }
  var deletingRoznamcha by remember { mutableStateOf<Transaction?>(null) }
  var message by remember { mutableStateOf("") }
  var roznamchaPeriod by remember { mutableStateOf("TODAY") }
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
  var roznamchaSubTab by rememberSaveable { mutableStateOf("PARTIES") }
  var selectedRoznamchaParty by remember { mutableStateOf("") }
  var showPartyManager by remember { mutableStateOf(false) }
  var showPartyAdd by remember { mutableStateOf(false) }
  var partyManagerQuery by remember { mutableStateOf("") }
  var editingParty by remember { mutableStateOf<BusinessRecord?>(null) }
  var partyNameInput by remember { mutableStateOf("") }
  var partyTypeInput by remember { mutableStateOf("CLIENT") }
  var partyPhoneInput by remember { mutableStateOf("") }
  var partyAddressInput by remember { mutableStateOf("") }
  val actor=state.userRole.name.lowercase()
  val writable=state.userRole==UserRole.OWNER
  var legacyPartyMigrationStarted by remember { mutableStateOf(false) }
  LaunchedEffect(startSection,writable) {
    if(startSection=="ROZNAMCHA" && writable && !legacyPartyMigrationStarted) {
      legacyPartyMigrationStarted=true
      viewModel.businessAction({ migrateLegacyRoznamchaParties(actor) }) { error -> if(error!=null) message=error }
    }
  }
  var archiveMessage by remember { mutableStateOf("") }
  var pendingArchiveId by remember { mutableStateOf("") }
  var pendingArchiveZip by remember { mutableStateOf("") }
  val archiveDownload=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { target ->
    if(target!=null) runCatching {
      val record=state.businessRecords.firstOrNull { it.id==pendingArchiveId } ?: error("Archive record not found")
      val path=JSONObject(record.payload).optString("path")
      receiptContext.contentResolver.openOutputStream(target)?.use { out -> FileInputStream(File(path)).use { it.copyTo(out) } } ?: error("Cannot write destination")
    }.onSuccess { archiveMessage=text("File downloaded successfully","فائل ڈاؤن لوڈ ہو گئی") }.onFailure { archiveMessage=it.message ?: "Download failed" }
    pendingArchiveId=""
  }
  val archiveZipDownload=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { target ->
    if(target!=null) runCatching { receiptContext.contentResolver.openOutputStream(target)?.use { out -> FileInputStream(File(pendingArchiveZip)).use { it.copyTo(out) } } ?: error("Cannot write destination") }
      .onSuccess { archiveMessage=text("Archive ZIP downloaded","آرکائیو ZIP ڈاؤن لوڈ ہو گئی") }.onFailure { archiveMessage=it.message ?: "ZIP export failed" }
    pendingArchiveZip=""
  }
  val archivePicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
    var imported=0
    uris.forEach { uri -> runCatching {
      val mime=receiptContext.contentResolver.getType(uri) ?: "application/octet-stream"
      require(mime=="application/pdf" || mime.startsWith("image/")) { "Only image and PDF documents are supported" }
      var name="document-${UUID.randomUUID()}"
      var modified=System.currentTimeMillis()
      receiptContext.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE,DocumentsContract.Document.COLUMN_LAST_MODIFIED),null,null,null)?.use { c ->
        if(c.moveToFirst()) {
          val ni=c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if(ni>=0) name=c.getString(ni) ?: name
          val mi=c.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED); if(mi>=0 && !c.isNull(mi)) modified=RoznamchaArchiveDates.normalize(c.getLong(mi), modified)
        }
      }
      val folder=File(receiptContext.filesDir,"roznamcha-archive").apply { mkdirs() }
      val ext=name.substringAfterLast('.',if(mime=="application/pdf")"pdf" else "img").take(12)
      val dest=File(folder,"${UUID.randomUUID()}.$ext")
      receiptContext.contentResolver.openInputStream(uri).use { input -> requireNotNull(input){"Cannot read selected file"}.use { source -> dest.outputStream().use { source.copyTo(it) } } }
      viewModel.businessAction({ addRoznamchaArchive(name,mime,dest.absolutePath,dest.length(),modified,actor) }) { error ->
        if(error==null) { imported++; archiveMessage=text("Imported $imported document(s)","دستاویزات درآمد ہوئیں: $imported") } else { dest.delete(); archiveMessage=error }
      }
    }.onFailure { archiveMessage=it.message ?: "Import failed" } }
    if(uris.isEmpty()) archiveMessage=text("No files selected","کوئی فائل منتخب نہیں ہوئی")
  }
  fun result(error: String?) { message=error ?: text("Saved successfully","محفوظ ہو گیا"); if(error==null) {form=false;selected=null} }
  if(section=="STAFF") { StaffBookScreen(state,viewModel){section="JOB"}; return }
  PremiumPage(if(startSection=="ROZNAMCHA" && selectedRoznamchaParty.isNotBlank()) text("Party Ledger","پارٹی کھاتہ") else if(startSection=="ROZNAMCHA") text("Roznamcha","روزنامچہ") else text("Business workspace","کاروباری مرکز"),
    if(startSection=="ROZNAMCHA" && selectedRoznamchaParty.isNotBlank()) text("Complete transaction history","مکمل لین دین کی تفصیل") else if(startSection=="ROZNAMCHA") text("Cash Book & Party Accounts","کیش بک اور پارٹی کھاتے") else BusinessLibrary.find(state.businessProfile.templateId).label(urdu),
    if(startSection=="ROZNAMCHA") Icons.Default.MenuBook else Icons.Default.BusinessCenter,
    footer={
      if(startSection=="ROZNAMCHA" && selectedRoznamchaParty.isNotBlank()) {
        Button(onClick={selectedRoznamchaParty="";query=""},modifier=Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=8.dp).heightIn(min=52.dp)) { Icon(Icons.Default.ArrowBack,null); Spacer(Modifier.width(8.dp)); Text(text("Back to Roznamcha","روزنامچہ پر واپس جائیں")) }
      } else if(startSection=="ROZNAMCHA" && section=="ROZNAMCHA" && roznamchaSubTab=="PARTIES" && writable) {
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
          OutlinedButton(onClick={showPartyManager=true;partyManagerQuery=""},modifier=Modifier.weight(1f).heightIn(min=52.dp)) { Icon(Icons.Default.PersonAdd,null); Spacer(Modifier.width(6.dp)); Text(text("Add Party","پارٹی شامل کریں")) }
          Button(onClick={form=true},modifier=Modifier.weight(1f).heightIn(min=52.dp)) { Icon(Icons.Default.Add,null); Spacer(Modifier.width(6.dp)); Text(text("Add Entry","نیا اندراج")) }
        }
      } else if(writable && section !in listOf("ROZNAMCHA","MOVEMENTS","AUDIT","UNITS","DEMO")) PremiumButton(if(section=="PRODUCTION") text("Record production","پیداوار درج کریں") else text("Add ${sections[section]}","نیا ریکارڈ شامل کریں"),{form=true})
    }) {
    if(startSection=="ROZNAMCHA" && selectedRoznamchaParty.isNotBlank()) {
      val ledgerAll=state.transactions.filter { it.category=="Roznamcha" }.sortedBy { it.dateMillis }
      val master=state.businessRecords.firstOrNull { it.kind=="ROZNAMCHA_PARTY" && it.title.equals(selectedRoznamchaParty,true) }
      val masterData=runCatching { JSONObject(master?.payload ?: "{}") }.getOrDefault(JSONObject())
      val history=ledgerAll.filter { (it.recipientInfo.equals(selectedRoznamchaParty,true) || (master!=null && it.paymentMethod=="ROZNAMCHA_PARTY:${master.id}")) && inDateRange(it.dateMillis) }
      val received=history.filter { it.type==TransactionType.INCOME }.sumOf { it.amount }
      val paid=history.filter { it.type==TransactionType.EXPENSE }.sumOf { it.amount }
      val isClient=masterData.optString("type").equals("CLIENT",true)
      val due=if(isClient) paid-received else received-paid
      val dateFormat=SimpleDateFormat("dd MMM yyyy",Locale("en","PK")).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }
      val timeFormat=SimpleDateFormat("hh:mm a",Locale("en","PK")).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }
      item {
        Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primary)) {
          Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
            Text(selectedRoznamchaParty,color=MaterialTheme.colorScheme.onPrimary,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(listOf(masterData.optString("type"),masterData.optString("phone"),masterData.optString("address")).filter { it.isNotBlank() }.joinToString("  •  "),color=MaterialTheme.colorScheme.onPrimary.copy(alpha=.82f),style=MaterialTheme.typography.bodySmall)
            Text("${history.size} ${text("transactions","لین دین")}",color=MaterialTheme.colorScheme.onPrimary.copy(alpha=.82f),style=MaterialTheme.typography.labelMedium)
          }
        }
      }
      item {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          Card(Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) { Column(Modifier.padding(horizontal=9.dp,vertical=10.dp)) { Text(text("Cash In","وصولی"),color=MaterialTheme.colorScheme.onPrimaryContainer,style=MaterialTheme.typography.labelMedium); Text(state.money(received),color=MaterialTheme.colorScheme.onPrimaryContainer,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleSmall,maxLines=1,softWrap=false,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis) } }
          Card(Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.secondaryContainer)) { Column(Modifier.padding(12.dp)) { Text(text("Cash Out","ادائیگی"),color=MaterialTheme.colorScheme.onSecondaryContainer,style=MaterialTheme.typography.labelMedium); Text(state.money(paid),color=MaterialTheme.colorScheme.onSecondaryContainer,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleSmall,maxLines=1,softWrap=false,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis) } }
          Card(Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=if(due>0) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer)) { Column(Modifier.padding(12.dp)) { Text(if(due>0) text("Pending","بقایا") else text("Clear","صاف"),color=if(due>0) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,style=MaterialTheme.typography.labelMedium); Text(state.money(kotlin.math.abs(due)),color=if(due>0) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleSmall,maxLines=1,softWrap=false,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis) } }
        }
      }
      item {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick={showStartPicker=true},modifier=Modifier.weight(1f)){Text(rangeStartMillis?.let{rangeDateFormat.format(Date(it))} ?: text("Start date","شروع تاریخ"),maxLines=1)}
          OutlinedButton(onClick={showEndPicker=true},modifier=Modifier.weight(1f)){Text(rangeEndMillis?.let{rangeDateFormat.format(Date(it))} ?: text("End date","آخری تاریخ"),maxLines=1)}
          if(rangeStartMillis!=null || rangeEndMillis!=null) IconButton(onClick={rangeStartMillis=null;rangeEndMillis=null}){Icon(Icons.Default.Close,text("Clear date filter","تاریخ فلٹر صاف کریں"))}
        }
      }
      item {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          if(due>0 && masterData.optString("phone").isNotBlank()) Button(onClick={
            ThermalReceiptImage.sharePaymentReminder(receiptContext,state.businessProfile,selectedRoznamchaParty,kotlin.math.abs(due),state.currencySymbol,state.appLanguage==com.example.data.model.AppLanguage.URDU,false)
          },modifier=Modifier.weight(1f)) { Icon(Icons.Default.NotificationsActive,null); Spacer(Modifier.width(5.dp)); Text(text("Reminder","یاد دہانی")) }
          OutlinedButton(onClick={
            val statement=buildString { appendLine(state.businessProfile.businessName);appendLine(text("PARTY LEDGER STATEMENT","پارٹی کھاتہ اسٹیٹمنٹ"));appendLine(text("Party: ","پارٹی: ")+selectedRoznamchaParty);appendLine(text("Phone: ","فون: ")+masterData.optString("phone"));appendLine(text("Cash In: ","نقد وصولی: ")+state.money(received));appendLine(text("Cash Out: ","نقد ادائیگی: ")+state.money(paid));appendLine(text("Pending: ","بقایا: ")+state.money(kotlin.math.abs(due)));history.forEach { tx -> appendLine(dateFormat.format(Date(tx.dateMillis))+" "+timeFormat.format(Date(tx.dateMillis))+" • "+(if(tx.type==TransactionType.INCOME) text("Cash In","وصولی") else text("Cash Out","ادائیگی"))+" • "+state.money(tx.amount)+if(tx.note.isBlank()) "" else " • "+tx.note) }; }
            ThermalReceiptImage.shareKhataStatement(receiptContext,text("Party Ledger Statement","پارٹی کھاتہ اسٹیٹمنٹ"),statement,state.businessProfile)
          },modifier=Modifier.weight(1f)) { Icon(Icons.Default.ReceiptLong,null); Spacer(Modifier.width(5.dp)); Text(text("Share Statement","اسٹیٹمنٹ شیئر")) }
        }
      }
      if(history.isEmpty()) item { EmptyList(text("No transactions yet","ابھی کوئی لین دین نہیں"),text("Entries for this party will appear here.","اس پارٹی کے اندراجات یہاں نظر آئیں گے۔"),Icons.Default.ReceiptLong) }
      items(history.sortedByDescending { it.dateMillis },key={"ledger-${it.id}"}) { tx ->
        val incoming=tx.type==TransactionType.INCOME
        val stamp=SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(Date(tx.dateMillis))
        Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
          Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
              Column(Modifier.weight(1f)) { Text(if(incoming) text("CASH IN • RECEIVED","نقد وصولی") else text("CASH OUT • PAID","نقد ادائیگی"),fontWeight=FontWeight.Bold,color=if(incoming) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary);Text(stamp,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
              Text((if(incoming) "+ " else "− ")+state.money(tx.amount),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=if(incoming) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary)
            }
            Text(text("Account: ","اکاؤنٹ: ")+tx.accountName,style=MaterialTheme.typography.bodySmall)
            if(tx.note.isNotBlank()) Text(tx.note,style=MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
              TextButton(onClick={editingRoznamcha=tx}) { Icon(Icons.Default.Edit,null);Text(text("Edit","ترمیم")) }
              TextButton(onClick={
                val receiptRef="RZ-"+SimpleDateFormat("yyMMdd",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(Date(tx.dateMillis))+"-"+tx.id.toString().padStart(4,'0')
                ThermalReceiptImage.shareSingleTransactionReceipt(context=receiptContext,title=text("Roznamcha Receipt","روزنامچہ رسید"),businessName=state.businessProfile.businessName,receiptRef=receiptRef,partyLabel=text("Party","پارٹی"),partyName=selectedRoznamchaParty,transactionLabel=text("Entry","اندراج"),transactionValue=if(incoming) text("Cash received","نقد وصولی") else text("Cash paid","نقد ادائیگی"),amountLabel=text("Amount","رقم"),amount=state.money(tx.amount),dateLabel=text("Date & time","تاریخ اور وقت"),date=stamp,accountLabel=text("Account","اکاؤنٹ"),account=tx.accountName,detailsLabel=text("Description","تفصیل"),details=tx.note,stamp=if(incoming) "RECEIVED" else "PAID",profile=state.businessProfile)
              }) { Icon(Icons.Default.Share,null);Text(text("Receipt","رسید")) }
              IconButton(onClick={deletingRoznamcha=tx}) { Icon(Icons.Default.Delete,text("Delete","حذف"),tint=MaterialTheme.colorScheme.error) }
            }
          }
        }
      }
    } else {
    if(startSection!="ROZNAMCHA") {
      item { PremiumButton(text("Sales, purchases, returns & warehouses","فروخت، خریداری، واپسی اور گودام"),{viewModel.openCommerce()}) }
      item { PremiumButton(text("Production WIP, rentals & appointments","پیداوار، کرایہ اور اپائنٹمنٹ"),{viewModel.operationsArea.value="advanced"}) }
    }
    if(startSection=="ROZNAMCHA") item {
      Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Card(onClick={roznamchaSubTab="PARTIES"},modifier=Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=if(roznamchaSubTab=="PARTIES") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)) {
          Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=15.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) { Icon(Icons.Default.MenuBook,null,tint=if(roznamchaSubTab=="PARTIES") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.width(7.dp));Text(text("Cash Book","کیش بک"),fontWeight=FontWeight.SemiBold,color=if(roznamchaSubTab=="PARTIES") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Card(onClick={roznamchaSubTab="RECORDS"},modifier=Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=if(roznamchaSubTab=="RECORDS") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)) {
          Row(Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=15.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) { Icon(Icons.Default.FolderOpen,null,tint=if(roznamchaSubTab=="RECORDS") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.width(6.dp));Text(text("Upload & Download","اپ لوڈ اور ڈاؤن لوڈ"),fontWeight=FontWeight.SemiBold,color=if(roznamchaSubTab=="RECORDS") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant) }
        }
      }
    }
    if(startSection!="ROZNAMCHA") item { Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) { sections.forEach { (key,label) -> FilterChip(section==key,{section=key;query=""},label={Text(label)}) } } }
    if(startSection!="ROZNAMCHA" || section=="ROZNAMCHA") item { SearchBox(query,if(section=="ROZNAMCHA" && roznamchaSubTab=="RECORDS") text("Search uploaded records","اپ لوڈ شدہ ریکارڈ تلاش کریں") else if(section=="ROZNAMCHA") text("Search party name or details","پارٹی کا نام یا تفصیل تلاش کریں") else text("Search records","ریکارڈ تلاش کریں")){query=it} }
    if(message.isNotBlank()) item { Text(message,color=MaterialTheme.colorScheme.primary) }
    if(!writable) item { Text(text("Owner access is required to change business records.","کاروباری ریکارڈ تبدیل کرنے کے لیے مالک کی رسائی ضروری ہے۔")) }
    when(section) {
      "ROZNAMCHA" -> {
        if(roznamchaSubTab=="RECORDS") {

        val archives = state.businessRecords.filter { it.kind == "ROZNAMCHA_ARCHIVE" && !it.archived }
          .sortedByDescending { RoznamchaArchiveDates.normalize(it.createdAt, it.updatedAt) }
        val visibleArchives=archives.filter { query.isBlank() || it.title.contains(query,true) || runCatching { JSONObject(it.payload).optString("mime").contains(query,true) }.getOrDefault(false) }
        item {
          Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(text("Upload & Download Records","ریکارڈ اپ لوڈ اور ڈاؤن لوڈ"),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
            Text(text("Images and PDFs", "تصاویر اور PDF فائلیں"), style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)) {
              if (writable) Button(onClick = { archivePicker.launch(arrayOf("image/*", "application/pdf")) }) {
                Icon(Icons.Default.UploadFile, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(text("Upload files", "فائلیں اپ لوڈ کریں"))
              }
              OutlinedButton(onClick = {
                preparingZip = true
                archiveScope.launch {
                  try {
                    val zip = withContext(Dispatchers.IO) {
                      val folder = File(receiptContext.cacheDir, "roznamcha-export").apply { mkdirs() }
                      val file = File.createTempFile("Roznamcha-", ".zip", folder)
                      try {
                        ZipOutputStream(file.outputStream().buffered()).use { output ->
                          val names = mutableSetOf<String>()
                          archives.forEach { record ->
                            val payload = JSONObject(record.payload)
                            val saved = File(payload.optString("path"))
                            if (saved.isFile) {
                              val base = record.title.substringAfterLast('/').substringAfterLast('\\').ifBlank { "record" }
                              var name = base
                              var suffix = 2
                              while (!names.add(name)) {
                                val extension = base.substringAfterLast('.', "")
                                val stem = if (extension.isEmpty()) base else base.removeSuffix(".$extension")
                                name = "$stem (${suffix++})" + if (extension.isEmpty()) "" else ".$extension"
                              }
                              output.putNextEntry(ZipEntry(name))
                              saved.inputStream().buffered().use { it.copyTo(output) }
                              output.closeEntry()
                            }
                          }
                          check(names.isNotEmpty()) { "Saved files are missing" }
                        }
                        file
                      } catch (error: Exception) {
                        file.delete()
                        throw error
                      }
                    }
                    pendingArchiveZip = zip.absolutePath
                    archiveZipDownload.launch("ArshadFinance-Roznamcha-Archive.zip")
                  } catch (error: kotlinx.coroutines.CancellationException) {
                    throw error
                  } catch (error: Exception) {
                    archiveMessage = error.message ?: text("Archive export failed", "آرکائیو ایکسپورٹ ناکام")
                  } finally {
                    preparingZip = false
                  }
                }
              }, enabled = archives.isNotEmpty() && !preparingZip) {
                Icon(Icons.Default.Download, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (preparingZip) text("Preparing ZIP…", "ZIP تیار ہو رہی ہے…") else text("Download all ZIP", "تمام ZIP ڈاؤن لوڈ"))
              }
            }
            Text(text("${visibleArchives.size} of ${archives.size} files", "${archives.size} میں سے ${visibleArchives.size} فائلیں"),
              style = MaterialTheme.typography.labelMedium)
            if(archiveMessage.isNotBlank()) Text(archiveMessage,color=MaterialTheme.colorScheme.primary)
          }
        }
        if(visibleArchives.isEmpty()) item { EmptyList(text("No uploaded records yet","ابھی کوئی ریکارڈ اپ لوڈ نہیں ہوا"),text("Upload images or PDFs and they will appear in this list.","تصاویر یا PDF اپ لوڈ کریں، وہ اسی فہرست میں نظر آئیں گی۔"),Icons.Default.FolderOpen) }
        items(visibleArchives,key={"archive-${it.id}"}) { record ->
          val d=JSONObject(record.payload)
          Card(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
              Column(Modifier.weight(1f)) {
                Text(record.title, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val kind = if (d.optString("mime") == "application/pdf") "PDF" else text("Image", "تصویر")
                val size = android.text.format.Formatter.formatShortFileSize(receiptContext, d.optLong("size"))
                val date = RoznamchaArchiveDates.normalize(record.createdAt, record.updatedAt)
                Text("$kind • $size", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(SimpleDateFormat("dd MMM yyyy, h:mm a", Locale("en", "PK")).apply {
                  timeZone = TimeZone.getTimeZone("Asia/Karachi")
                }.format(Date(date)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Row {
                IconButton(onClick={runCatching {
                  val path=d.optString("path");require(File(path).isFile){"Saved file is missing"}
                  val uri=FileProvider.getUriForFile(receiptContext,receiptContext.packageName+".fileprovider",File(path))
                  val view=Intent(Intent.ACTION_VIEW).setDataAndType(uri,d.optString("mime","application/octet-stream")).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                  receiptContext.startActivity(Intent.createChooser(view,text("Open record","ریکارڈ کھولیں")))
                }.onFailure { archiveMessage=it.message ?: "Cannot open file" } }) { Icon(Icons.Default.Visibility,text("Open","کھولیں")) }
                IconButton(onClick={pendingArchiveId=record.id;archiveDownload.launch(record.title)}) { Icon(Icons.Default.Download,text("Download","ڈاؤن لوڈ")) }
              }
            }
          }
        }

        } else {
        val all = state.transactions.filter { it.category == "Roznamcha" && inDateRange(it.dateMillis) }.sortedByDescending { it.dateMillis }
        val today = SimpleDateFormat("yyyyMMdd",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(Date())
        val month = SimpleDateFormat("yyyyMM",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(Date())
        val rows = all.filter { tx ->
          val date=Date(tx.dateMillis)
          when(roznamchaPeriod) {
            "TODAY" -> SimpleDateFormat("yyyyMMdd",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(date)==today
            "MONTH" -> SimpleDateFormat("yyyyMM",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(date)==month
            else -> true
          }
        }
        val cashIn=rows.filter { it.type==TransactionType.INCOME }.sumOf { it.amount }
        val cashOut=rows.filter { it.type==TransactionType.EXPENSE }.sumOf { it.amount }
        val partyMasters=state.businessRecords.filter { it.kind=="ROZNAMCHA_PARTY" && !it.archived }
        val partyById=partyMasters.associateBy { it.id }
        item {
          Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(text("Cash overview","نقدی خلاصہ"),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
              FilterChip(roznamchaPeriod=="TODAY",{roznamchaPeriod="TODAY"},label={Text(text("Today","آج"))})
              FilterChip(roznamchaPeriod=="MONTH",{roznamchaPeriod="MONTH"},label={Text(text("This month","اس ماہ"))})
              FilterChip(roznamchaPeriod=="ALL",{roznamchaPeriod="ALL"},label={Text(text("All time","تمام"))})
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick={showStartPicker=true},modifier=Modifier.weight(1f)){Text(rangeStartMillis?.let{rangeDateFormat.format(Date(it))} ?: text("Start date","شروع تاریخ"),maxLines=1)}
              OutlinedButton(onClick={showEndPicker=true},modifier=Modifier.weight(1f)){Text(rangeEndMillis?.let{rangeDateFormat.format(Date(it))} ?: text("End date","آخری تاریخ"),maxLines=1)}
              if(rangeStartMillis!=null || rangeEndMillis!=null) IconButton(onClick={rangeStartMillis=null;rangeEndMillis=null}){Icon(Icons.Default.Close,text("Clear date filter","تاریخ فلٹر صاف کریں"))}
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
              Card(Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) { Column(Modifier.padding(horizontal=9.dp,vertical=10.dp)) { Text(text("Cash In","وصولی"),color=MaterialTheme.colorScheme.onPrimaryContainer,style=MaterialTheme.typography.labelMedium,maxLines=1,softWrap=false);Text(state.money(cashIn),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer,style=MaterialTheme.typography.titleSmall,maxLines=1,softWrap=false,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis) } }
              Card(Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.secondaryContainer)) { Column(Modifier.padding(13.dp)) { Text(text("Cash Out","ادائیگی"),color=MaterialTheme.colorScheme.onSecondaryContainer,style=MaterialTheme.typography.labelMedium,maxLines=1,softWrap=false);Text(state.money(cashOut),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSecondaryContainer,style=MaterialTheme.typography.titleSmall,maxLines=1,softWrap=false,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis) } }
              val pendingTotal=partyMasters.sumOf { master -> val history=all.filter { it.paymentMethod=="ROZNAMCHA_PARTY:${master.id}" || (it.paymentMethod.isBlank() && it.recipientInfo.equals(master.title,true)) };val d=runCatching{JSONObject(master.payload)}.getOrDefault(JSONObject());val inc=history.filter{it.type==TransactionType.INCOME}.sumOf{it.amount};val out=history.filter{it.type==TransactionType.EXPENSE}.sumOf{it.amount};maxOf(0.0,if(d.optString("type").equals("CLIENT",true)) out-inc else inc-out) }
              Card(Modifier.weight(1f),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.tertiaryContainer)) { Column(Modifier.padding(13.dp)) { Text(text("Pending","بقایا"),color=MaterialTheme.colorScheme.onTertiaryContainer,style=MaterialTheme.typography.labelMedium,maxLines=1,softWrap=false);Text(state.money(pendingTotal),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onTertiaryContainer,style=MaterialTheme.typography.titleSmall,maxLines=1,softWrap=false,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis) } }
            }
            Text(text("Party accounts","پارٹیوں کے کھاتے"),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
          }
        }
        if(selectedRoznamchaParty.isBlank()) {
          val visibleParties=partyMasters.filter { master ->
            val d=runCatching { JSONObject(master.payload) }.getOrDefault(JSONObject())
            query.isBlank() || master.title.contains(query,true) || master.party.contains(query,true) || d.optString("phone").contains(query,true)
          }.sortedBy { it.title.lowercase(Locale.ROOT) }
          if(visibleParties.isEmpty()) item { EmptyList(text("No parties yet","ابھی کوئی پارٹی موجود نہیں"),text("Add a Client, Vendor, Supplier or Dealer in Party Master","پارٹی ماسٹر میں کلائنٹ، وینڈر، سپلائر یا ڈیلر شامل کریں"),Icons.Default.People) }
          items(visibleParties,key={"party-${it.id}"}) { master ->
            val d=runCatching { JSONObject(master.payload) }.getOrDefault(JSONObject())
            val history=all.filter { it.paymentMethod=="ROZNAMCHA_PARTY:${master.id}" || (it.paymentMethod.isBlank() && it.recipientInfo.equals(master.title,true)) }
            val cashInParty=history.filter { it.type==TransactionType.INCOME }.sumOf { it.amount }
            val cashOutParty=history.filter { it.type==TransactionType.EXPENSE }.sumOf { it.amount }
            val due=if(d.optString("type").uppercase(Locale.ROOT)=="CLIENT") cashOutParty-cashInParty else cashInParty-cashOutParty
            Card(onClick={selectedRoznamchaParty=master.title;query=""},modifier=Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
              Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Surface(shape=androidx.compose.foundation.shape.CircleShape,color=MaterialTheme.colorScheme.secondaryContainer,modifier=Modifier.size(44.dp)) { Box(contentAlignment=androidx.compose.ui.Alignment.Center) { Icon(Icons.Default.Person,null,tint=MaterialTheme.colorScheme.onSecondaryContainer) } }
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) { Text(master.title,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis);Text(listOf(d.optString("type"),d.optString("phone")).filter { it.isNotBlank() }.joinToString(" • "),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);Text("${history.size} ${text("transactions","لین دین")}",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
                Column(horizontalAlignment=androidx.compose.ui.Alignment.End) { Text(if(due>0) text("Pending","بقایا") else text("Balance","بیلنس"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(state.money(kotlin.math.abs(due)),fontWeight=FontWeight.Bold,color=if(due>0) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary);Icon(Icons.Default.ChevronRight,null,tint=MaterialTheme.colorScheme.onSurfaceVariant) }
              }
            }
          }
        }
        }
      }
      "MOVEMENTS" -> {
        item { Text(text("Every stock change is captured automatically. Quantities use base units.","ہر اسٹاک تبدیلی خود درج ہوتی ہے۔ مقدار بنیادی یونٹ میں ہے۔")) }
        items(state.stockMovements.filter { movement -> query.isBlank() || state.inventoryItems.find {it.id==movement.itemId}?.name?.contains(query,true)==true }.take(500),key={it.id}) { m ->
          val item=state.inventoryItems.find {it.id==m.itemId}
          ListTile(item?.name ?: "#${m.itemId}","${m.reason} • ${SimpleDateFormat("dd MMM HH:mm",Locale.getDefault()).format(Date(m.createdAt))}",Icons.Default.SwapVert, controls={ Text("${if(m.quantity>0) "+" else ""}${m.quantity} ${item?.unit ?: ""}") })
        }
      }
      "UNITS" -> {
        item { UnitCalculator(urdu) }
        BusinessLibrary.units.forEach { (group,units) -> item { Metric(group,units.filter {it.contains(query,true)}.joinToString(" • ")) } }
      }
      "DEMO" -> {
        item { Text(text("Load category examples. Existing records are kept; only missing sample items are added.","کاروباری نمونے شامل کریں۔ موجودہ ریکارڈ محفوظ رہیں گے اور صرف غیر موجود نمونے شامل ہوں گے۔")) }
        items(BusinessLibrary.templates, key = { it.id }) { template ->
          val sampleDescription = if (template.sector == "Services")
            text("Sample services, rates and job examples", "نمونہ سروسز، نرخ اور کام کی مثالیں")
          else
            text("Sample products, stock and category fields", "نمونہ مصنوعات، اسٹاک اور کاروباری تفصیلات")
          ListTile(
            template.label(urdu), sampleDescription, Icons.Default.Science,
            click = {
              if (writable) selected = BusinessRecord(
                id = template.id, kind = "DEMO", title = template.label(urdu)
              )
            }
          )
        }
      }
      "SUPPLIER" -> {
        val suppliers=state.businessRecords.filter { it.kind=="SUPPLIER" && !it.archived && it.title.contains(query,true) }
        if(suppliers.isEmpty()) item { EmptyList(text("No suppliers yet","ابھی کوئی سپلائر نہیں"),text("Add a supplier to start a ledger","کھاتہ شروع کرنے کے لیے سپلائر شامل کریں"),Icons.Default.LocalShipping) }
        items(suppliers,key={it.id}) { supplier ->
          val due=state.businessRecords.filter {it.party==supplier.title}.sumOf {if(it.kind=="SUPPLIER_DEBIT")it.amount else if(it.kind=="SUPPLIER_CREDIT")-it.amount else 0.0}
          ListTile(supplier.title,supplier.party,Icons.Default.LocalShipping,click={selected=supplier},controls={Text(state.money(due),fontWeight=FontWeight.Bold)})
        }
      }
      else -> {
        val rows=state.businessRecords.filter {it.kind==section && !it.archived && (it.title.contains(query,true)||it.party.contains(query,true))}
        if(rows.isEmpty()) item { EmptyList(text("No records yet","ابھی کوئی ریکارڈ نہیں"),text("Add your first record","پہلا ریکارڈ شامل کریں"),Icons.Default.Description) }
        items(rows,key={it.id}) { record -> ListTile(record.title,"${record.party} • ${record.status}",Icons.Default.Description,click={selected=record},controls={if(record.amount>0)Text(state.money(record.amount))}) }
      }
    }
    }
  }
  if(showPartyManager) AlertDialog(onDismissRequest={showPartyManager=false},title={Text(text("Party Master","پارٹیوں کی فہرست"))},text={
    Column(Modifier.fillMaxWidth().heightIn(max=480.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
      SearchBox(partyManagerQuery,text("Search party name, type or phone","نام، قسم یا فون تلاش کریں")){partyManagerQuery=it}
      Button(onClick={editingParty=null;partyNameInput="";partyTypeInput="CLIENT";partyPhoneInput="";partyAddressInput="";showPartyAdd=true},modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.PersonAdd,null);Text(text("Add party","پارٹی شامل کریں")) }
      val masters=state.businessRecords.filter { it.kind=="ROZNAMCHA_PARTY" && !it.archived }.filter { r -> val d=runCatching{JSONObject(r.payload)}.getOrDefault(JSONObject());partyManagerQuery.isBlank() || r.title.contains(partyManagerQuery,true) || r.party.contains(partyManagerQuery,true) || d.optString("phone").contains(partyManagerQuery,true) }.sortedBy { it.title.lowercase(Locale.ROOT) }
      Text("${masters.size} "+text("parties","پارٹیاں"),style=MaterialTheme.typography.labelMedium)
      LazyColumn(Modifier.fillMaxWidth().heightIn(max=360.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        items(masters,key={it.id}) { r ->
          val d=runCatching{JSONObject(r.payload)}.getOrDefault(JSONObject())
          Card(Modifier.fillMaxWidth()) { Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(r.title,fontWeight=FontWeight.SemiBold);Text(listOf(r.party,d.optString("phone"),d.optString("address")).filter{it.isNotBlank()}.joinToString(" • "),style=MaterialTheme.typography.bodySmall) }
            IconButton(onClick={selectedRoznamchaParty=r.title;showPartyManager=false;query=""}) { Icon(Icons.Default.History,text("Open ledger","کھاتہ کھولیں")) }
            IconButton(onClick={editingParty=r;partyNameInput=r.title;partyTypeInput=r.party.ifBlank{"CLIENT"};partyPhoneInput=d.optString("phone");partyAddressInput=d.optString("address");showPartyAdd=true}) { Icon(Icons.Default.Edit,text("Edit party","پارٹی تبدیل کریں")) }
          } }
        }
      }
      if(masters.isEmpty()) Text(text("No parties found. Add your first party.","کوئی پارٹی نہیں ملی۔ پہلی پارٹی شامل کریں۔"))
    }
  },confirmButton={TextButton(onClick={showPartyManager=false}){Text(text("Close","بند کریں"))}})
  if(showPartyAdd) AlertDialog(onDismissRequest={showPartyAdd=false},title={Text(if(editingParty==null)text("Add party","پارٹی شامل کریں") else text("Edit party details","پارٹی کی تفصیل تبدیل کریں"))},text={
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(partyNameInput,{partyNameInput=it},modifier=Modifier.fillMaxWidth(),singleLine=true,enabled=editingParty==null,label={Text(text("Party name","پارٹی کا نام"))})
      Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) { listOf("CLIENT" to text("Client","کلائنٹ"),"VENDOR" to text("Vendor","وینڈر"),"SUPPLIER" to text("Supplier","سپلائر"),"DEALER" to text("Dealer","ڈیلر"),"OTHER" to text("Other","دیگر")).forEach { (key,label) -> FilterChip(partyTypeInput==key,{partyTypeInput=key},label={Text(label)}) } }
      OutlinedTextField(partyPhoneInput,{partyPhoneInput=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text(text("Phone","فون"))})
      OutlinedTextField(partyAddressInput,{partyAddressInput=it},modifier=Modifier.fillMaxWidth(),label={Text(text("Address / details","پتہ / تفصیل"))})
    }
  },confirmButton={TextButton(onClick={
    viewModel.businessAction({upsertRoznamchaPartyMaster(partyNameInput,partyTypeInput,partyPhoneInput,partyAddressInput,actor)}) { error ->
      if(error==null){showPartyAdd=false;showPartyManager=true;message=text("Party saved","پارٹی محفوظ ہو گئی")} else message=error
    }
  }){Text(text("Save","محفوظ کریں"))}},dismissButton={TextButton(onClick={showPartyAdd=false}){Text(text("Cancel","منسوخ"))}})
  if(form && writable && section=="ROZNAMCHA") RoznamchaEntryForm(state,null,{form=false},onAddAccount) { amount,income,date,note,accountId,party,partyType,phone,address,requestId ->
    viewModel.businessAction({roznamchaEntry(amount,income,date,note,accountId,actor,party,requestId,partyType,phone,address)}) {result(it)}
  }
  editingRoznamcha?.let { tx -> RoznamchaEntryForm(state,tx,{editingRoznamcha=null},onAddAccount) { amount,income,date,note,accountId,party,partyType,phone,address,requestId ->
    viewModel.businessAction({updateRoznamchaEntry(tx.id,amount,income,date,note,accountId,party,partyType,phone,address,actor)}) { error -> if(error==null) editingRoznamcha=null else message=error }
  } }
  deletingRoznamcha?.let { tx -> AlertDialog(onDismissRequest={deletingRoznamcha=null},title={Text(text("Delete cash entry?","نقد اندراج حذف کریں؟"))},text={Text(text("The cash account balance will be adjusted. The entry will be removed.","کیش اکاؤنٹ کا بیلنس درست کر کے اندراج حذف کر دیا جائے گا۔"))},confirmButton={TextButton(onClick={viewModel.deleteTransaction(tx);deletingRoznamcha=null}){Text(text("Delete","حذف کریں"),color=MaterialTheme.colorScheme.error)}},dismissButton={TextButton(onClick={deletingRoznamcha=null}){Text(text("Cancel","منسوخ"))}}) }
  if(form && writable && section!="ROZNAMCHA") OperationForm(section,state,onDismiss={form=false},save={title,party,amount,payload ->
    viewModel.businessAction({create(section,title,party,amount,payload,actor)}) {result(it)}
  },produce={id,qty,waste -> viewModel.businessAction({produce(id,qty,waste,actor)}) {result(it)}})
  billing?.let {work->WorkBillingForm(work,state,{billing=null}){customer,parts,labour,period->viewModel.tradeAction({billWork(work.id,customer,parts,labour,period,actor)}){error->result(error);if(error==null)billing=null}}}
  selected?.let { record ->
    when(record.kind) {
      "DEMO" -> AlertDialog(onDismissRequest={selected=null},title={Text(text("Load demo?","ڈیمو شامل کریں؟"))},text={Text(record.title)},confirmButton={TextButton(onClick={viewModel.seedTemplateDemo(record.id) {result(it)}}){Text(text("Load","شامل کریں"))}},dismissButton={TextButton(onClick={selected=null}){Text(text("Cancel","منسوخ"))}})
      "SUPPLIER" -> SupplierStatement(record,state,onDismiss={selected=null},post={amount,payment,note -> viewModel.businessAction({supplierEntry(record.title,amount,payment,note,actor)}) {result(it)}})
      else -> AlertDialog(onDismissRequest={selected=null},title={Text(record.title)},text={Column { Text("${record.party}\n${record.status}\n${state.money(record.amount)}"); val data=JSONObject(record.payload)
        listOf("schedule" to text("Schedule","شیڈول"),"technician" to text("Staff / device / site","عملہ / ڈیوائس / سائٹ"),"notes" to text("Notes","نوٹ"),"outputQuantity" to text("Output quantity","پیداوار مقدار"),"wastage" to text("Wastage","ضیاع")).forEach { (key,label) -> val value=data.optString(key);if(value.isNotBlank())Text("$label: $value") }
        if(record.kind=="BOM") { val rows=data.optJSONArray("ingredients");if(rows!=null)for(i in 0 until rows.length()){val line=rows.getJSONObject(i);Text("${state.inventoryItems.find {it.id==line.optLong("itemId")}?.name ?: ""}: ${line.optDouble("quantity")}")} } }},confirmButton={if(writable&&record.kind in listOf("JOB","APPOINTMENT","PROJECT","SUBSCRIPTION")&&record.status !in listOf("INVOICED","CANCELLED")) TextButton(onClick={selected=null;billing=record}){Text(text("Create invoice / dues","بل / واجبات بنائیں"))} else if(writable && record.kind !in listOf("AUDIT","PRODUCTION") && record.status!="COMPLETED") TextButton(onClick={viewModel.businessAction({complete(record.id,actor)}) {result(it)}}){Text(text("Mark complete","مکمل کریں"))}},dismissButton={TextButton(onClick={selected=null}){Text(text("Close","بند"))}})
    }
  }
}

@Composable
private fun UnitCalculator(urdu: Boolean) {
  var qty by remember {mutableStateOf("1")}; var factor by remember {mutableStateOf("24")}
  var result by remember {mutableStateOf("")}
  Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
    Text(if(urdu) "یونٹ تبدیلی کیلکولیٹر" else "Unit conversion calculator",style=MaterialTheme.typography.titleMedium)
    BusinessField(qty,if(urdu) "خرید مقدار" else "Purchase quantity",true){qty=it}
    BusinessField(factor,if(urdu) "ایک یونٹ کی بنیادی مقدار" else "Base quantity per unit",true){factor=it}
    Button(onClick={result=runCatching {BusinessLibrary.convert(qty,factor).stripTrailingZeros().toPlainString()}.getOrElse{it.message ?: "Invalid"}}){Text(if(urdu) "تبدیل کریں" else "Convert")}; if(result.isNotBlank()) Text(result)
  }
}

@Composable
private fun OperationForm(kind: String,state: FinanceUiState,onDismiss: () -> Unit,save: (String,String,Double,String) -> Unit,produce: (String,Double,Double) -> Unit) {
  val urdu=state.appLanguage==AppLanguage.URDU; fun t(en:String,ur:String)=if(urdu)ur else en
  var title by remember {mutableStateOf("")}; var party by remember {mutableStateOf("")}; var amount by remember {mutableStateOf("0")}; var error by remember {mutableStateOf("")}
  var notes by remember {mutableStateOf("")}; var schedule by remember {mutableStateOf("")}; var technician by remember {mutableStateOf("")}
  var outputId by remember {mutableStateOf(state.inventoryItems.firstOrNull()?.id ?: 0L)}
  var ingredientId by remember {mutableStateOf(state.inventoryItems.firstOrNull {it.id!=outputId}?.id ?: 0L)}
  var ingredientQty by remember {mutableStateOf("1")}; var ingredients by remember {mutableStateOf(listOf<Pair<Long,Double>>())}
  var bomId by remember {mutableStateOf(state.businessRecords.firstOrNull {it.kind=="BOM"}?.id ?: "")}; var outputQty by remember {mutableStateOf("1")}; var waste by remember {mutableStateOf("0")}
  var branch by remember {mutableStateOf("main")}; var warehouse by remember {mutableStateOf("main")}
  BusinessForm(t("New business record","نیا کاروباری ریکارڈ"),t("Save record","ریکارڈ محفوظ کریں"),onDismiss,{
    val money=amount.toDoubleOrNull(); val qty=outputQty.toDoubleOrNull(); val loss=waste.toDoubleOrNull()
    if(kind=="PRODUCTION") { if(bomId.isBlank()||qty==null||!qty.isFinite()||qty<=0||loss==null||!loss.isFinite()||loss<0) error=t("Select a recipe and valid output/wastage","ریسپی، پیداوار اور ضیاع درست درج کریں") else produce(bomId,qty,loss) }
    else if(title.isBlank()||money==null||!money.isFinite()||money<0) error=t("Enter a title and valid amount","نام اور درست رقم درج کریں")
    else if(kind=="BOM" && (outputId==0L||ingredients.isEmpty())) error=t("Select output and add ingredients","پیداوار اور اجزاء منتخب کریں")
    else { val data=JSONObject().put("notes",notes).put("schedule",schedule).put("technician",technician).put("branch",branch).put("warehouse",warehouse)
      if(kind=="BOM") data.put("outputId",outputId).put("ingredients",JSONArray().apply {ingredients.forEach {put(JSONObject().put("itemId",it.first).put("quantity",it.second))}})
      save(title,party,money,data.toString()) }
  }) {
    if(kind=="PRODUCTION") {
      val boms=state.businessRecords.filter {it.kind=="BOM"}
      BusinessChoice(boms.find {it.id==bomId}?.title ?: "",t("Recipe / BOM","ریسپی"),boms.map {it.title}) {name -> bomId=boms.first {it.title==name}.id}
      BusinessField(outputQty,t("Finished output quantity","تیار پیداوار مقدار"),true){outputQty=it}
      BusinessField(waste,t("Wastage in output units","پیداوار یونٹ میں ضیاع"),true){waste=it}
      Text(t("Ingredients are consumed for output + wastage. Posting is atomic; insufficient stock rejects the whole operation.","اجزاء پیداوار اور ضیاع کے حساب سے کم ہوں گے۔ اسٹاک کم ہونے پر پوری کارروائی محفوظ نہیں ہوگی۔"))
    } else {
      BusinessField(title,t("Name / reference","نام / حوالہ")){title=it}
      BusinessField(party,t(if(kind=="SUPPLIER")"Contact / phone" else "Customer / client", "گاہک / رابطہ")){party=it}
      if(kind!="BOM") BusinessField(amount,t("Amount / estimate","رقم / تخمینہ"),true){amount=it}
      if(kind in listOf("JOB","APPOINTMENT","PROJECT","RENTAL","SUBSCRIPTION")) {
        BusinessField(schedule,t("Date / due date / schedule","تاریخ / آخری تاریخ / شیڈول")){schedule=it}
        BusinessField(technician,t("Technician / staff / vehicle / site","ٹیکنیشن / عملہ / گاڑی / سائٹ")){technician=it}
      }
      if(kind=="BOM") {
        val products=state.inventoryItems
        BusinessChoice(products.find {it.id==outputId}?.name ?: "",t("Finished output item","تیار سامان"),products.map {it.name}) {name -> outputId=products.first {it.name==name}.id}
        BusinessChoice(products.find {it.id==ingredientId}?.name ?: "",t("Ingredient / raw material","جزو / خام مال"),products.filter {it.id!=outputId}.map {it.name}) {name -> ingredientId=products.first {it.name==name}.id}
        BusinessField(ingredientQty,t("Base quantity per 1 output unit","ایک پیداوار یونٹ کے لیے بنیادی مقدار"),true){ingredientQty=it}
        Button(onClick={val q=ingredientQty.toDoubleOrNull(); if(q!=null&&q.isFinite()&&q>0&&ingredientId!=0L&&ingredientId!=outputId) ingredients=ingredients+(ingredientId to q) else error=t("Invalid ingredient quantity","جزو کی مقدار درست نہیں")}) {Text(t("Add ingredient","جزو شامل کریں"))}
        ingredients.forEachIndexed {index,line -> TextButton(onClick={ingredients=ingredients.filterIndexed {i,_->i!=index}}){Text("${products.find {it.id==line.first}?.name}: ${line.second} ×   ${t("Remove","حذف")}")} }
      }
      BusinessField(branch,t("Branch identifier","برانچ شناخت")){branch=it}
      BusinessField(warehouse,t("Warehouse identifier","گودام شناخت")){warehouse=it}
      BusinessField(notes,t("Notes / details","نوٹ / تفصیل")){notes=it}
    }
    if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
  }
}

@Composable
private fun SupplierStatement(supplier: BusinessRecord,state: FinanceUiState,onDismiss: () -> Unit,post: (Double,Boolean,String) -> Unit) {
  val urdu=state.appLanguage==AppLanguage.URDU; fun t(en:String,ur:String)=if(urdu)ur else en
  var amount by remember {mutableStateOf("")}; var note by remember {mutableStateOf("")}; var payment by remember {mutableStateOf(false)}; var error by remember {mutableStateOf("")}
  val entries=state.businessRecords.filter {it.party==supplier.title && it.kind in listOf("SUPPLIER_DEBIT","SUPPLIER_CREDIT")}
  val balance=entries.sumOf {if(it.kind=="SUPPLIER_DEBIT")it.amount else -it.amount}
  BusinessForm(supplier.title,t("Post entry","اندراج محفوظ کریں"),onDismiss,{
    val value=amount.toDoubleOrNull(); if(value==null||!value.isFinite()||value<=0)error=t("Enter a valid amount","درست رقم درج کریں") else if(state.userRole!=UserRole.OWNER)error=t("Owner access required","مالک کی رسائی ضروری ہے") else post(value,payment,note)
  }) {
    Metric(t("Supplier payable","سپلائر کا بقایا"),state.money(balance))
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(!payment,{payment=false},label={Text(t("Bill / opening","بل / ابتدائی بقایا"))}); FilterChip(payment,{payment=true},label={Text(t("Pay cash","کیش ادائیگی"))})}
    BusinessField(amount,t("Amount","رقم"),true){amount=it}; BusinessField(note,t("Reference / note","حوالہ / نوٹ")){note=it}
    if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
    entries.forEach {Text("${it.title} • ${if(it.kind=="SUPPLIER_CREDIT") "−" else "+"}${state.money(it.amount)}")}
  }
}

          
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun RoznamchaEntryForm(state:FinanceUiState,initial:Transaction?=null,dismiss:()->Unit,onAddAccount:()->Unit={},save:(Double,Boolean,Long,String,Long,String,String,String,String,String)->Unit) {
  val urdu=state.appLanguage==AppLanguage.URDU
  fun t(en:String,ur:String)=if(urdu)ur else en
  var incoming by remember(initial?.id) { mutableStateOf(initial?.type!=TransactionType.EXPENSE) }
  var amount by remember(initial?.id) { mutableStateOf(initial?.amount?.toString() ?: "") }
  var party by remember(initial?.id) { mutableStateOf(initial?.recipientInfo ?: "") }
  val initialParty=state.businessRecords.firstOrNull { it.kind=="ROZNAMCHA_PARTY" && it.title.equals(initial?.recipientInfo ?: "",true) }
  val initialPartyData=remember(initial?.id,state.businessRecords) { runCatching { JSONObject(initialParty?.payload ?: "{}") }.getOrDefault(JSONObject()) }
  var partyType by remember(initial?.id) { mutableStateOf(initialPartyData.optString("type","CLIENT")) }
  var partyPhone by remember(initial?.id) { mutableStateOf(initialPartyData.optString("phone")) }
  var partyAddress by remember(initial?.id) { mutableStateOf(initialPartyData.optString("address")) }
  var note by remember(initial?.id) { mutableStateOf(initial?.note ?: "") }
  var dateText by remember(initial?.id) { mutableStateOf(SimpleDateFormat("yyyy-MM-dd",Locale.US).apply { timeZone=TimeZone.getTimeZone("Asia/Karachi") }.format(Date(initial?.dateMillis ?: System.currentTimeMillis()))) }
  var timeText by remember(initial?.id) { mutableStateOf(SimpleDateFormat("HH:mm",Locale.US).apply { timeZone=TimeZone.getTimeZone("Asia/Karachi") }.format(Date(initial?.dateMillis ?: System.currentTimeMillis()))) }
  var accountId by remember(initial?.id) { mutableStateOf(state.accounts.firstOrNull { it.name==initial?.accountName }?.id ?: state.accounts.firstOrNull()?.id ?: 0L) }
  var error by remember { mutableStateOf("") }
  val requestId by remember(initial?.id) { mutableStateOf(UUID.randomUUID().toString()) }
  var translating by remember { mutableStateOf(false) }
  val translationScope=rememberCoroutineScope()
  BusinessForm(if(initial==null)t("Roznamcha entry","روزنامچہ اندراج") else t("Edit Roznamcha entry","روزنامچہ اندراج تبدیل کریں"),t("Save entry","اندراج محفوظ کریں"),dismiss,{
    val value=amount.toDoubleOrNull()
    val date=runCatching { SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).apply { isLenient=false; timeZone=TimeZone.getTimeZone("Asia/Karachi") }.parse("$dateText $timeText")?.time }.getOrNull()
    when {
      value==null || !value.isFinite() || value<=0 -> error=t("Enter a valid amount","درست رقم درج کریں")
      note.isBlank() -> error=t("Add a description for this entry","اس اندراج کی تفصیل لکھیں")
      date==null -> error=t("Enter date as YYYY-MM-DD and time as HH:mm","تاریخ YYYY-MM-DD اور وقت HH:mm میں درج کریں")
      accountId<=0 -> error=t("Create or select a cash account first","پہلے کیش اکاؤنٹ بنائیں یا منتخب کریں")
      else -> if(!translating) {
        translating=true
        translationScope.launch {
          try {
            val savedParty=UrduAutoTranslator.translateOrOriginal(party.trim(),urdu) { error=it }
            val savedNote=UrduAutoTranslator.translateOrOriginal(note.trim(),urdu) { error=it }
            val savedAddress=UrduAutoTranslator.translateOrOriginal(partyAddress.trim(),urdu) { error=it }
            save(value,incoming,date,savedNote,accountId,savedParty,partyType,partyPhone,savedAddress,requestId)
          } finally { translating=false }
        }
      }
    }
  }) {
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      FilterChip(incoming,{incoming=true},label={Text(t("Cash In / وصولی","نقد آمدن / وصولی"))})
      FilterChip(!incoming,{incoming=false},label={Text(t("Cash Out / ادائیگی","نقد خرچ / ادائیگی"))})
    }
    BusinessField(amount,t("Amount (Rs.)","رقم (روپے)"),true){amount=it}
    val knownParties=remember(state.businessRecords) { state.businessRecords.asSequence().filter { it.kind=="ROZNAMCHA_PARTY" && !it.archived }.sortedBy { it.title.lowercase(Locale.ROOT) }.toList() }
    val partyMatches=if(party.isBlank()) emptyList() else knownParties.filter { it.title.contains(party,true) && !it.title.equals(party,true) }.take(8)
    var showPartyMatches by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded=showPartyMatches && partyMatches.isNotEmpty(),onExpandedChange={showPartyMatches=it}) {
      OutlinedTextField(value=party,onValueChange={party=it;showPartyMatches=true},modifier=Modifier.fillMaxWidth().menuAnchor(),singleLine=true,
        label={Text(t("Client / Vendor / Supplier","کلائنٹ / وینڈر / سپلائر"))},placeholder={Text(t("Search or add a party name","نام تلاش کریں یا نیا نام لکھیں"))},
        trailingIcon={ExposedDropdownMenuDefaults.TrailingIcon(expanded=showPartyMatches && partyMatches.isNotEmpty())})
      ExposedDropdownMenu(expanded=showPartyMatches && partyMatches.isNotEmpty(),onDismissRequest={showPartyMatches=false}) {
        partyMatches.forEach { match -> DropdownMenuItem(text={Column { Text(match.title,fontWeight=FontWeight.SemiBold); Text(listOf(match.party,JSONObject(match.payload).optString("phone")).filter { it.isNotBlank() }.joinToString(" • "),style=MaterialTheme.typography.bodySmall) }},onClick={
          party=match.title;partyType=match.party.ifBlank { "CLIENT" };val d=JSONObject(match.payload);partyPhone=d.optString("phone");partyAddress=d.optString("address");showPartyMatches=false
        }) }
      }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
      listOf("CLIENT" to t("Client","کلائنٹ"),"VENDOR" to t("Vendor","وینڈر"),"SUPPLIER" to t("Supplier","سپلائر"),"DEALER" to t("Dealer","ڈیلر"),"OTHER" to t("Other","دیگر")).forEach { (key,label) -> FilterChip(partyType==key,{partyType=key},label={Text(label)}) }
    }
    BusinessField(partyPhone,t("Party contact number","پارٹی کا رابطہ نمبر")){partyPhone=it}
    BusinessField(partyAddress,t("Party address / details","پارٹی کا پتہ / تفصیل")){partyAddress=it}
    BusinessField(note,t("Description / detail","تفصیل / وضاحت")){note=it}
    BusinessField(dateText,t("Entry date (YYYY-MM-DD)","اندراج کی تاریخ (سال-مہینہ-دن)")){dateText=it}
    BusinessField(timeText,t("Entry time (24-hour HH:mm)","اندراج کا وقت (24 گھنٹے HH:mm)")){timeText=it}
    BusinessChoice(state.accounts.find { it.id==accountId }?.name ?: t("Select account","اکاؤنٹ منتخب کریں"),t("Cash / bank account","کیش / بینک اکاؤنٹ"),state.accounts.map { it.name }) { name -> accountId=state.accounts.first { it.name==name }.id }
    TextButton(onClick=onAddAccount,modifier=Modifier.fillMaxWidth().heightIn(min=44.dp)) { Icon(Icons.Default.Add,null); Spacer(Modifier.width(6.dp)); Text(t("Add Bank / JazzCash / Easypaisa account","بینک / جازکیش / ایزی پیسہ اکاؤنٹ شامل کریں")) }
    if(translating) LinearProgressIndicator(Modifier.fillMaxWidth())
    if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
  }
}
