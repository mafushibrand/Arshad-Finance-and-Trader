package com.example.ui.screens

import com.example.business.LedgerPeriods
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.example.ui.components.LedgerPeriodActions
import com.example.ui.components.LedgerStatementLine
import com.example.ui.components.ledgerAmountColor
import com.example.util.ThermalReceiptImage
import android.graphics.Bitmap
import android.net.Uri
import android.content.Intent
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.FinanceUiState
import com.example.business.PersonalKhataEngine
import com.example.ui.dialogs.BusinessField
import com.example.ui.dialogs.BusinessForm

private fun saveKhataPhoto(context:android.content.Context,bitmap:Bitmap):String {
  val folder=File(context.filesDir,"personal-khata/photos").apply{mkdirs()}
  val file=File(folder,"${UUID.randomUUID()}.jpg")
  file.outputStream().use { out->check(bitmap.compress(Bitmap.CompressFormat.JPEG,92,out)) }
  return Uri.fromFile(file).toString()
}
private fun copyKhataPhoto(context:android.content.Context,uri:Uri):String {
  val folder=File(context.filesDir,"personal-khata/photos").apply{mkdirs()}
  val file=File(folder,"${UUID.randomUUID()}.jpg")
  context.contentResolver.openInputStream(uri).use { input->requireNotNull(input){"Could not read selected photo"}.use { source->file.outputStream().use{source.copyTo(it)} } }
  return Uri.fromFile(file).toString()
}
private fun removeKhataPhoto(context:android.content.Context,uri:String) {
  runCatching { val u=Uri.parse(uri);if(u.scheme=="file"){val f=File(u.path ?: return);val folder=File(context.filesDir,"personal-khata/photos").canonicalFile;if(f.canonicalFile.parentFile==folder)f.delete()} }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalKhataScreen(state:FinanceUiState,onBusiness:()->Unit,onLanguage:()->Unit,onBackup:()->Unit,
  addContact:(String,String,String,String,(String?)->Unit)->Unit,
  addEntry:(String,Double,String,String,String,Long,(String?)->Unit)->Unit,
  onTheme:()->Unit = {},
  updateContact:(String,String,String,String,String,(String?)->Unit)->Unit = {_,_,_,_,_,done->done("Update unavailable")},
  deleteContact:(String,(String?)->Unit)->Unit = {_,done->done("Delete unavailable")},
  onTranslator:()->Unit = {},
  onDeveloperConsole:()->Unit = {},
  onOpenArchive: (() -> Unit)? = null,
  onFeatureTour: (() -> Unit)? = null,
  onOpenDeveloperSignIn: (() -> Unit)? = null,
  onClientProfile: (() -> Unit)? = null,
  onAppearance: (() -> Unit)? = null) {
  var query by remember {mutableStateOf("")};var newPerson by remember {mutableStateOf(false)};var openedPersonId by remember {mutableStateOf("")}
  var selected by remember {mutableStateOf("")};var direction by remember {mutableStateOf("GAVE")}
  var name by remember {mutableStateOf("")};var phone by remember {mutableStateOf("")};var description by remember {mutableStateOf("")}
  var value by remember {mutableStateOf("")};var note by remember {mutableStateOf("")};var dateText by remember {mutableStateOf(SimpleDateFormat("yyyy-MM-dd",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(Date()))}
  var error by remember {mutableStateOf("")};var busy by remember {mutableStateOf(false)}
  var personPhoto by remember {mutableStateOf("")};var entryAttachment by remember {mutableStateOf("")}
  var editingPerson by remember {mutableStateOf("")};var deleteTarget by remember {mutableStateOf("")}
  val context=LocalContext.current
  var pendingOldPhoto by remember {mutableStateOf("")}
  fun setProfilePhoto(uri:String){if(personPhoto.isNotBlank() && personPhoto!=uri)pendingOldPhoto=personPhoto;personPhoto=uri}
  fun acceptGallery(uri:Uri?,set:(String)->Unit){if(uri!=null)runCatching{copyKhataPhoto(context,uri)}.onSuccess(set).onFailure{error=it.localizedMessage ?: "Photo could not be saved"}}
  val galleryPicker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->acceptGallery(uri){setProfilePhoto(it)}}
  val cameraPicker=rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()){bitmap->if(bitmap!=null)runCatching{saveKhataPhoto(context,bitmap)}.onSuccess{setProfilePhoto(it)}.onFailure{error=it.localizedMessage ?: "Camera photo could not be saved"}}
  val entryGallery=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->acceptGallery(uri){entryAttachment=it}}
  val entryCamera=rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()){bitmap->if(bitmap!=null)runCatching{saveKhataPhoto(context,bitmap)}.onSuccess{entryAttachment=it}.onFailure{error=it.localizedMessage ?: "Camera photo could not be saved"}}
  val contacts=state.businessRecords.filter {it.kind=="PERSONAL_CONTACT" && !it.archived}
  BackHandler(enabled=openedPersonId.isNotBlank()) { openedPersonId="" }
  fun done(e:String?){busy=false;error=e ?: "";if(e==null){if(pendingOldPhoto.isNotBlank())removeKhataPhoto(context,pendingOldPhoto);pendingOldPhoto="";newPerson=false;editingPerson="";selected="";value="";note="";name="";phone="";description="";personPhoto="";entryAttachment=""}}
  // Use the selected app-wide palette; do not override it inside Personal Khata.
  val khataScheme=MaterialTheme.colorScheme
  MaterialTheme(colorScheme=khataScheme) {
    val openedPerson=contacts.firstOrNull { it.id==openedPersonId }
    PremiumPage(modifier = Modifier.statusBarsPadding().navigationBarsPadding(), title = if(openedPerson!=null) openedPerson.title else state.word("Personal Khata • Free","ذاتی کھاتہ • مفت"), subtitle = if(openedPerson!=null) state.word("Person ledger and complete transaction history","شخص کا کھاتہ اور مکمل لین دین") else state.word("Your personal ledger stays free","آپ کا ذاتی کھاتہ ہمیشہ مفت ہے"), icon = Icons.Default.MenuBook,
      footer={if(openedPersonId.isNotBlank()) OutlinedButton(onClick={openedPersonId=""},modifier=Modifier.fillMaxWidth().padding(16.dp).heightIn(min=50.dp)){Icon(Icons.Default.ArrowBack,null);Text(state.word("Back to people","لوگوں کی فہرست پر واپس"))} else PremiumButton(state.word("Add person","نام شامل کریں"),{error="";newPerson=true;editingPerson="";pendingOldPhoto="";name="";phone="";description="";personPhoto=""},modifier=Modifier.padding(16.dp).testTag("personal_add_contact"))}) {
      item {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (onAppearance != null) {
            TextButton(onClick = onAppearance, modifier = Modifier.testTag("personal_appearance")) {
              Text(state.word("Language & theme", "زبان اور تھیم"))
            }
          } else {
            TextButton(onClick = onLanguage) { Text("English / اردو") }
            TextButton(onClick = onTheme) { Text(state.word("Theme", "تھیم")) }
          }
          TextButton(onClick = onBackup) { Text(state.word("Backup", "بیک اپ")) }
          TextButton(onClick = onTranslator) { Text(state.word("Translate", "ترجمہ")) }
          if (openedPerson == null && onClientProfile != null) {
            TextButton(onClick = onClientProfile) { Text(state.word("Account settings", "اکاؤنٹ کی ترتیبات")) }
          }
        }
      }
      if (openedPerson == null && onFeatureTour != null) item {
        OutlinedButton(onClick = onFeatureTour, modifier = Modifier.fillMaxWidth().testTag("personal_feature_tour")) {
          Icon(Icons.Default.ViewCarousel, null)
          Spacer(Modifier.width(8.dp))
          Text(state.word("Replay feature tour", "ایپ کا تعارف دوبارہ دیکھیں"))
        }
      }
      if (openedPerson == null && onOpenDeveloperSignIn != null) item {
        Button(onClick = onOpenDeveloperSignIn, modifier = Modifier.fillMaxWidth().testTag("personal_owner_qa")) {
          Text(state.word("Developer sign-in", "ڈیولپر سائن اِن"))
        }
      }
      if (onOpenArchive != null && openedPerson == null) item {
        OutlinedButton(onClick = onOpenArchive, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Default.FolderOpen, null)
          Spacer(Modifier.width(8.dp))
          Text(state.word("Uploaded history", "اپ لوڈ شدہ ریکارڈ"))
        }
      }
      if (openedPerson == null) item {Card {Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text(if(state.appMode!=com.example.data.model.AppMode.PERSONAL_KHATA && !state.subscriptionState.hasBusinessAccess)state.word("Business access expired","کاروباری رسائی ختم ہو گئی") else state.word("Need a shop?","دکان کے لیے چاہیے؟"),style=MaterialTheme.typography.titleLarge)
        Text(if(state.subscriptionState.clockBlocked)state.word("Correct your phone date to restore business access.","کاروباری رسائی کے لیے فون کی تاریخ درست کریں۔") else state.word("30 days free, then Rs. ${state.subscriptionState.monthlyPricePkr}/month or Rs. ${state.subscriptionState.yearlyPricePkr}/year. Personal Khata is free.","۳۰ دن مفت، پھر ماہانہ ${state.subscriptionState.monthlyPricePkr} روپے یا سالانہ ${state.subscriptionState.yearlyPricePkr} روپے۔ ذاتی کھاتہ مفت ہے۔"))
        Button(onClick=onBusiness,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp).testTag("personal_business_upgrade")){Text(state.word("Plans & payment / Start shop","پلان اور ادائیگی / دکان شروع کریں"))}
        TextButton(onClick=onDeveloperConsole,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Icon(Icons.Default.AdminPanelSettings,null);Text(state.word("Owner / Developer Console","مالک / ڈیولپر کنسول"))}
      }}}
      if(openedPerson!=null) {
        val ledgerEntries=state.businessRecords.filter { it.kind=="PERSONAL_ENTRY" && it.party==openedPerson.id && !it.archived }
        val given=ledgerEntries.filter { runCatching{org.json.JSONObject(it.payload).optString("direction")=="GAVE"}.getOrDefault(false) }.sumOf { it.amount }
        val received=ledgerEntries.filter { runCatching{org.json.JSONObject(it.payload).optString("direction")=="RECEIVED"}.getOrDefault(false) }.sumOf { it.amount }
        item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          Metric(state.word("Money given","دی گئی رقم"),state.money(given),MaterialTheme.colorScheme.primaryContainer,Modifier.weight(1f))
          Metric(state.word("Money received","وصول رقم"),state.money(received),MaterialTheme.colorScheme.secondaryContainer,Modifier.weight(1f))
        } }
        item { Metric(state.word("Current balance","موجودہ بقایا"),state.money(PersonalKhataEngine.balance(state.businessRecords,openedPerson.id)),MaterialTheme.colorScheme.tertiaryContainer) }
      } else item {SearchBox(query,state.word("Find a person","نام تلاش کریں")){query=it}}
      if(contacts.isEmpty())item {EmptyList(state.word("Add your first person","پہلا نام شامل کریں"),state.word("Record money given and received","دی گئی اور وصول کی گئی رقم درج کریں"),Icons.Default.PersonAdd)}
      items(contacts.filter { (openedPersonId.isBlank() || it.id==openedPersonId) && (openedPersonId.isNotBlank() || it.title.contains(query,true)) },key={it.id}) {person->
        val balance=PersonalKhataEngine.balance(state.businessRecords,person.id)
        val payload=runCatching{org.json.JSONObject(person.payload)}.getOrDefault(org.json.JSONObject())
        val avatar=payload.optString("profilePhotoUri","");val personDescription=payload.optString("description","")
        Card {Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            if(avatar.isNotBlank()) AsyncImage(model=avatar,contentDescription=state.word("Person photo","شخص کی تصویر"),contentScale=ContentScale.Crop,modifier=Modifier.size(58.dp)) else Icon(Icons.Default.AccountCircle,null,Modifier.size(58.dp),tint=MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).clickable { openedPersonId=person.id }) {Text(person.title,style=MaterialTheme.typography.titleLarge);if(payload.optString("phone").isNotBlank())Text(payload.optString("phone"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);if(openedPersonId.isBlank())Text(state.word("Open ledger →","کھاتہ کھولیں ←"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)}
            IconButton(onClick={name=person.title;phone=payload.optString("phone");description=personDescription;personPhoto=avatar;editingPerson=person.id;pendingOldPhoto="";error=""}){Icon(Icons.Default.Edit,state.word("Edit profile","پروفائل میں ترمیم"))}
            IconButton(onClick={deleteTarget=person.id}){Icon(Icons.Default.Delete,state.word("Delete person","شخص حذف کریں"),tint=MaterialTheme.colorScheme.error)}
          }
          if(personDescription.isNotBlank())Text(personDescription,color=MaterialTheme.colorScheme.onSurfaceVariant)
          Text(state.word(if(balance>=0)"To receive: " else "To pay: ",if(balance>=0)"وصول کرنا: " else "ادا کرنا: ")+state.money(kotlin.math.abs(balance)),style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
          Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Button(onClick={selected=person.id;direction="GAVE";error="";dateText=SimpleDateFormat("yyyy-MM-dd",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(Date())},modifier=Modifier.weight(1f).heightIn(min=54.dp)){Icon(Icons.Default.NorthEast,null);Text(state.word("I gave","میں نے دیے"))}
            FilledTonalButton(onClick={selected=person.id;direction="RECEIVED";error="";dateText=SimpleDateFormat("yyyy-MM-dd",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(Date())},modifier=Modifier.weight(1f).heightIn(min=54.dp)){Icon(Icons.Default.SouthWest,null);Text(state.word("I received","مجھے ملے"))}
          }
          val entries=state.businessRecords.filter {it.kind=="PERSONAL_ENTRY" && it.party==person.id && !it.archived}.sortedByDescending{it.createdAt}
          if (openedPersonId == person.id) LedgerPeriodActions(person.title, entries.map { entry ->
            val payload = runCatching { org.json.JSONObject(entry.payload) }.getOrNull()
            val amount = if (payload?.optString("direction") == "GAVE") -entry.amount else entry.amount
            LedgerStatementLine(entry.createdAt, entry.title, amount)
          }, state.businessProfile, state.currencySymbol, state.appLanguage == com.example.data.model.AppLanguage.URDU)
          if(openedPersonId==person.id) entries.groupBy{SimpleDateFormat("yyyy-MM-dd",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(Date(it.createdAt))}.forEach { (day,dayEntries)->
            Text(day,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
            dayEntries.forEach {entry->
              val ep=runCatching{org.json.JSONObject(entry.payload)}.getOrDefault(org.json.JSONObject());val gave=ep.optString("direction")=="GAVE"
              Column(Modifier.fillMaxWidth().padding(vertical=4.dp)) {
                val amount = if (gave) -entry.amount else entry.amount
                val date = LedgerPeriods.date(entry.createdAt, "dd MMM yyyy • hh:mm a", state.appLanguage == com.example.data.model.AppLanguage.URDU)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(state.word(if (gave) "Money given" else "Money received", if (gave) "دی گئی رقم" else "وصول شدہ رقم"))
                  Text(LedgerPeriods.signed(amount, state.currencySymbol), color = ledgerAmountColor(amount))
                }
                Text(date, style = MaterialTheme.typography.labelSmall)
                TextButton(onClick = {
                  val details = listOf(state.businessProfile.businessName, person.title, date, entry.title,
                    LedgerPeriods.signed(amount, state.currencySymbol)).filter(String::isNotBlank).joinToString("\n")
                  ThermalReceiptImage.shareKhataStatement(context, state.word("Khata receipt", "کھاتے کی رسید"), details, state.businessProfile)
                }) { Text(state.word("Share receipt", "رسید شیئر کریں")) }
                if(entry.title.isNotBlank())Text(entry.title,color=MaterialTheme.colorScheme.onSurfaceVariant)
                val attachment=ep.optString("attachmentUri","");if(attachment.isNotBlank())AsyncImage(model=attachment,contentDescription=state.word("Transaction attachment","لین دین کی منسلک تصویر"),contentScale=ContentScale.Fit,modifier=Modifier.fillMaxWidth().heightIn(max=160.dp))
              }
              HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
            }
          }
          else TextButton(onClick={openedPersonId=person.id},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.ReceiptLong,null);Text(state.word("View complete ledger and details","مکمل کھاتہ اور تفصیل دیکھیں"))}
        }}
      }
      if(error.isNotBlank())item {Text(error,color=MaterialTheme.colorScheme.error)}
    }
  }
  if(newPerson || editingPerson.isNotBlank()) MaterialTheme(colorScheme=khataScheme) { BusinessForm(if(editingPerson.isNotBlank())state.word("Edit person","شخص کی معلومات تبدیل کریں") else state.word("Add person","نام شامل کریں"),state.word("Save","محفوظ کریں"),{if(!busy){newPerson=false;editingPerson=""}},{if(!busy){busy=true;if(editingPerson.isNotBlank())updateContact(editingPerson,name,phone,personPhoto,description,::done) else addContact(name,phone,personPhoto,description,::done)}}) {
    if(personPhoto.isNotBlank())AsyncImage(model=personPhoto,contentDescription=state.word("Profile photo","پروفائل تصویر"),contentScale=ContentScale.Crop,modifier=Modifier.size(84.dp)) else Icon(Icons.Default.AccountCircle,null,Modifier.size(64.dp),tint=MaterialTheme.colorScheme.primary)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick={galleryPicker.launch("image/*")},modifier=Modifier.weight(1f)){Text(state.word("Upload photo","تصویر اپ لوڈ"))};OutlinedButton(onClick={cameraPicker.launch(null)},modifier=Modifier.weight(1f)){Text(state.word("Use camera","کیمرہ استعمال کریں"))}}
    if(personPhoto.isNotBlank())TextButton(onClick={pendingOldPhoto=personPhoto;personPhoto=""}){Text(state.word("Delete photo","تصویر حذف کریں"),color=MaterialTheme.colorScheme.error)}
    BusinessField(name,state.word("Name","نام")){name=it};BusinessField(phone,state.word("Phone (optional)","فون (اختیاری)")){phone=it};BusinessField(description,state.word("Customer description","گاہک کی تفصیل")){description=it}
    if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
  } }
  if(selected.isNotEmpty()) MaterialTheme(colorScheme=khataScheme) { BusinessForm(state.businessRecords.find{it.id==selected}?.title ?: "",state.word("Save entry","اندراج محفوظ کریں"),{if(!busy)selected=""},{
    if(!busy){val n=value.toDoubleOrNull();val date=runCatching{SimpleDateFormat("yyyy-MM-dd",Locale.US).apply{isLenient=false;timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi")}.parse(dateText)?.time}.getOrNull();if(n==null||!n.isFinite()||n<=0)error=state.word("Enter a valid amount","درست رقم درج کریں") else if(date==null)error=state.word("Enter date as YYYY-MM-DD","تاریخ YYYY-MM-DD میں درج کریں") else {busy=true;addEntry(selected,n,direction,note,entryAttachment,date,::done)}}
  }) {
    Text(state.word(if(direction=="GAVE")"Money I gave" else "Money I received",if(direction=="GAVE")"میں نے رقم دی" else "مجھے رقم ملی"),style=MaterialTheme.typography.titleLarge)
    BusinessField(value,state.word("Amount (Rs.)","رقم (روپے)"),true){value=it};BusinessField(note,state.word("Transaction description / note","لین دین کی تفصیل / نوٹ")){note=it};BusinessField(dateText,state.word("Date (YYYY-MM-DD)","تاریخ (سال-مہینہ-دن)")){dateText=it}
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick={entryGallery.launch("image/*")},modifier=Modifier.weight(1f)){Text(state.word("Upload attachment","فائل اپ لوڈ"))};OutlinedButton(onClick={entryCamera.launch(null)},modifier=Modifier.weight(1f)){Text(state.word("Camera","کیمرہ"))}}
    if(entryAttachment.isNotBlank()){AsyncImage(model=entryAttachment,contentDescription=state.word("Attachment preview","منسلک فائل کا پیش منظر"),contentScale=ContentScale.Fit,modifier=Modifier.fillMaxWidth().heightIn(max=160.dp));TextButton(onClick={val old=entryAttachment;entryAttachment="";removeKhataPhoto(context,old)}){Text(state.word("Delete attachment","منسلک فائل حذف کریں"))}}
    if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
  } }
  if(deleteTarget.isNotBlank()) MaterialTheme(colorScheme=khataScheme) { AlertDialog(onDismissRequest={deleteTarget=""},title={Text(state.word("Archive this person?","یہ شخص آرکائیو کریں؟"))},text={Text(state.word("The profile will be hidden, but its transaction history will be retained.","پروفائل چھپ جائے گی لیکن لین دین کی تاریخ محفوظ رہے گی۔"))},confirmButton={TextButton(onClick={val id=deleteTarget;deleteTarget="";deleteContact(id){error=it ?: ""}}){Text(state.word("Archive","آرکائیو"))}},dismissButton={TextButton(onClick={deleteTarget=""}){Text(state.word("Cancel","منسوخ"))}}) }
}
