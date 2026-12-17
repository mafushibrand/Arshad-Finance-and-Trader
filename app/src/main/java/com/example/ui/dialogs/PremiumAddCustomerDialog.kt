package com.example.ui.dialogs

import androidx.compose.foundation.layout.*
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.util.UUID
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.data.model.*
import com.example.util.UrduAutoTranslator
import kotlinx.coroutines.launch


@Composable
fun AddCustomerDialog(
  editingCustomer: Customer? = null,
  totalExistingCustomersCount: Int = 0,
  isBasicTierRestricted: Boolean = false,
  onSaveCustomer: (Customer) -> Unit,
  onDismiss: () -> Unit,
  appLanguage: AppLanguage = AppLanguage.ENGLISH
) {
  val urdu = appLanguage == AppLanguage.URDU
  fun label(en: String, ur: String) = if (urdu) ur else en
  var advanced by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf("") }
  val isEditingCustomer = (editingCustomer?.id ?: 0L) > 0L
  if (advanced || (isBasicTierRestricted && !isEditingCustomer && totalExistingCustomersCount >= 5)) {
    LegacyAddCustomerDialog(editingCustomer, totalExistingCustomersCount, isBasicTierRestricted, onSaveCustomer, onDismiss); return
  }
  var name by remember { mutableStateOf(editingCustomer?.name ?: "") }
  var phone by remember { mutableStateOf(editingCustomer?.phone ?: "") }
  var address by remember { mutableStateOf(editingCustomer?.address ?: "") }
  var type by remember { mutableStateOf(editingCustomer?.customerType ?: "Regular") }
  val metadata=remember {org.json.JSONObject(editingCustomer?.detailsJson ?: "{}")}
  var email by remember { mutableStateOf(metadata.optString("email")) }
  var partyRole by remember { mutableStateOf(metadata.optString("partyRole","CUSTOMER").ifBlank { "CUSTOMER" }) }
  var opening by remember {mutableStateOf(metadata.optDouble("openingBalance",0.0).toString())}
  var credit by remember {mutableStateOf(metadata.optDouble("creditLimit",0.0).toString())}
  var cnic by remember {mutableStateOf(metadata.optString("cnic"))}
  var ntn by remember {mutableStateOf(metadata.optString("ntn"))}
  var note by remember { mutableStateOf(editingCustomer?.note ?: "") }
  var description by remember { mutableStateOf(metadata.optString("description", "")) }
  val context = LocalContext.current
  val translationScope = rememberCoroutineScope()
  var translating by remember { mutableStateOf(false) }
  var profilePhotoUri by remember { mutableStateOf(metadata.optString("profilePhotoUri", "")) }
  val originalPhotoUri=remember { metadata.optString("profilePhotoUri", "") }
  fun removeOldPhoto(uri:String){runCatching{val u=Uri.parse(uri);if(u.scheme=="file"){val f=File(u.path ?: return);val folder=File(context.filesDir,"customer-photos").canonicalFile;if(f.canonicalFile.parentFile==folder)f.delete()}}}
  fun saveCustomerPhoto(bitmap:Bitmap):String {
    val folder=File(context.filesDir,"customer-photos").apply{mkdirs()}
    val file=File(folder,"${UUID.randomUUID()}.jpg")
    file.outputStream().use { out->check(bitmap.compress(Bitmap.CompressFormat.JPEG,92,out)) }
    return Uri.fromFile(file).toString()
  }
  fun copyCustomerPhoto(uri:Uri):String {
    val folder=File(context.filesDir,"customer-photos").apply{mkdirs()}
    val file=File(folder,"${UUID.randomUUID()}.jpg")
    context.contentResolver.openInputStream(uri).use { input->requireNotNull(input){"Could not read customer photo"}.use { source->file.outputStream().use{source.copyTo(it)} } }
    return Uri.fromFile(file).toString()
  }
  val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
    if (uri != null) runCatching { copyCustomerPhoto(uri) }.onSuccess { profilePhotoUri=it }.onFailure { error=it.localizedMessage ?: label("Could not save photo","تصویر محفوظ نہیں ہوئی") }
  }
  val cameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
    if(bitmap!=null) runCatching { saveCustomerPhoto(bitmap) }.onSuccess { profilePhotoUri=it }.onFailure { error=it.localizedMessage ?: label("Camera photo could not be saved","کیمرے کی تصویر محفوظ نہیں ہوئی") }
  }
  BusinessForm(if (!isEditingCustomer) label(if(partyRole=="SUPPLIER") "Add Supplier" else "Add Customer",if(partyRole=="SUPPLIER") "نیا سپلائر شامل کریں" else "نیا گاہک شامل کریں") else label("Edit Account", "کھاتے کی ترمیم"), label(if(partyRole=="SUPPLIER") "Save Supplier" else "Save Customer",if(partyRole=="SUPPLIER") "سپلائر محفوظ کریں" else "گاہک محفوظ کریں"), onDismiss, {
    if (name.isBlank()) error = label("Enter the customer name.", "گاہک کا نام درج کریں۔")
    else if (email.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) error = label("Enter a valid email address.", "درست ای میل درج کریں۔")
    else if(opening.toDoubleOrNull()?.isFinite()!=true || credit.toDoubleOrNull()?.let {it.isFinite()&&it>=0}!=true) error=label("Enter valid opening balance and credit limit.","ابتدائی بقایا اور ادھار کی حد درست درج کریں۔")
    else if(!translating) {
      translating=true
      translationScope.launch {
        try {
          val savedName=UrduAutoTranslator.translateOrOriginal(name,urdu) { error=it }
          val savedAddress=UrduAutoTranslator.translateOrOriginal(address,urdu) { error=it }
          val savedDescription=UrduAutoTranslator.translateOrOriginal(description,urdu) { error=it }
          val savedNote=UrduAutoTranslator.translateOrOriginal(note,urdu) { error=it }
          val savedType=UrduAutoTranslator.translateOrOriginal(type,urdu) { error=it }
          metadata.put("partyRole",partyRole).put("openingBalance",opening.toDouble()).put("creditLimit",credit.toDouble()).put("cnic",cnic.trim()).put("ntn",ntn.trim()).put("profilePhotoUri",profilePhotoUri).put("description",savedDescription).put("email",email.trim())
          onSaveCustomer((editingCustomer ?: Customer(name=savedName.trim())).copy(name=savedName.trim(),phone=phone.trim(),address=savedAddress.trim(),customerType=savedType.trim(),note=savedNote.trim(),detailsJson=metadata.toString()))
          if(originalPhotoUri.isNotBlank() && originalPhotoUri!=profilePhotoUri)removeOldPhoto(originalPhotoUri)
          onDismiss()
        } catch(failure:Exception) { error=failure.message ?: label("Translation failed","ترجمہ ناکام ہو گیا") }
        finally { translating=false }
      }
    }
  }) {
    Text(label(if(partyRole=="SUPPLIER") "A complete account for every supplier" else "A clear khata for every customer",if(partyRole=="SUPPLIER") "ہر سپلائر کے لیے مکمل کھاتہ" else "ہر گاہک کے لیے صاف کھاتہ"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    if(translating) LinearProgressIndicator(Modifier.fillMaxWidth())
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
      if (profilePhotoUri.isNotBlank()) AsyncImage(model=profilePhotoUri, contentDescription=label("Customer photo", "گاہک کی تصویر"), contentScale=ContentScale.Crop, modifier=Modifier.size(72.dp))
      Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick={photoPicker.launch("image/*")}) { Text(label("Upload / change photo", "تصویر اپ لوڈ / تبدیل کریں")) }
        OutlinedButton(onClick={cameraPicker.launch(null)}) { Text(label("Take photo with camera", "موبائل کیمرے سے تصویر لیں")) }
        if (profilePhotoUri.isNotBlank()) TextButton(onClick={profilePhotoUri=""}) { Text(label("Delete photo", "تصویر حذف کریں"),color=MaterialTheme.colorScheme.error) }
      }
    }
    Text(label("Account type","کھاتے کی قسم"),style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.SemiBold)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      FilterChip(selected=partyRole=="CUSTOMER",onClick={partyRole="CUSTOMER"},label={Text(label("Customer","گاہک"))},modifier=Modifier.weight(1f))
      FilterChip(selected=partyRole=="SUPPLIER",onClick={partyRole="SUPPLIER"},label={Text(label("Supplier","سپلائر"))},modifier=Modifier.weight(1f))
    }
    BusinessField(name,label(if(partyRole=="SUPPLIER") "Supplier name" else "Customer name",if(partyRole=="SUPPLIER") "سپلائر کا نام" else "گاہک کا نام")) { name=it }
    BusinessField(phone, label("Mobile number", "موبائل نمبر")) { phone = it }
    BusinessField(address, label("Address", "پتہ")) { address = it }
    BusinessField(description,label("Customer description","گاہک کی تفصیل")){description=it}
    BusinessField(type, label("Customer type", "گاہک کی قسم")) { type = it }
    BusinessField(email, label("Email (optional)", "ای میل (اختیاری)")) { email = it }
    BusinessField(opening,label(if(partyRole=="SUPPLIER") "Opening payable (+ you owe supplier)" else "Opening balance (+ customer owes you)",if(partyRole=="SUPPLIER") "ابتدائی واجب الادا (+ آپ نے سپلائر کو دینا ہے)" else "ابتدائی بقایا (+ گاہک آپ کو ادا کرے گا)")) {opening=it}
    BusinessField(credit,label("Credit limit (0 = unlimited)","ادھار کی حد (0 = کوئی حد نہیں)")) {credit=it}
    BusinessField(cnic,label("CNIC (optional)","شناختی کارڈ (اختیاری)")) {cnic=it}
    BusinessField(ntn,label("NTN (optional)","این ٹی این (اختیاری)")) {ntn=it}
    BusinessField(note, label("Notes", "نوٹ")) { note = it }
    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
    TextButton(onClick = { advanced = true }) { Text(label("More customer tools", "گاہک کے مزید ٹولز")) }
  }
}
