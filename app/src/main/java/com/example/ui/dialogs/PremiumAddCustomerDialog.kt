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
  var error by remember { mutableStateOf("") }
  val isEditingCustomer = (editingCustomer?.id ?: 0L) > 0L
  if (isBasicTierRestricted && !isEditingCustomer && totalExistingCustomersCount >= 5) {
    LegacyAddCustomerDialog(editingCustomer, totalExistingCustomersCount, isBasicTierRestricted, onSaveCustomer, onDismiss); return
  }
  var name by remember { mutableStateOf(editingCustomer?.name ?: "") }
  var phone by remember { mutableStateOf(editingCustomer?.phone ?: "") }
  var address by remember { mutableStateOf(editingCustomer?.address ?: "") }
  var type by remember { mutableStateOf(editingCustomer?.customerType ?: "Regular") }
  val metadata = remember { runCatching { org.json.JSONObject(editingCustomer?.detailsJson ?: "{}") }.getOrDefault(org.json.JSONObject()) }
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
  var loadingPhoto by remember { mutableStateOf(false) }
  var profilePhotoUri by remember { mutableStateOf(metadata.optString("profilePhotoUri", "")) }
  fun saveCustomerPhoto(bitmap:Bitmap):String {
    val folder=File(context.filesDir,"customer-photos").apply{mkdirs()}
    val file=File(folder,"${UUID.randomUUID()}.jpg")
    file.outputStream().use { out->check(bitmap.compress(Bitmap.CompressFormat.JPEG,92,out)) }
    return Uri.fromFile(file).toString()
  }
  val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
    if (uri != null) translationScope.launch {
      loadingPhoto = true
      try {
        profilePhotoUri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
          com.example.ui.components.copyPartyPhoto(context, uri)
        }
        error = ""
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        error = label("Choose a photo under 20 MB.", "۲۰ ایم بی سے چھوٹی تصویر منتخب کریں۔")
      } finally {
        loadingPhoto = false
      }
    }
  }
  val cameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
    if(bitmap!=null) runCatching { saveCustomerPhoto(bitmap) }.onSuccess { profilePhotoUri=it }.onFailure { error=it.localizedMessage ?: label("Camera photo could not be saved","کیمرے کی تصویر محفوظ نہیں ہوئی") }
  }
  BusinessForm(if (!isEditingCustomer) label(if(partyRole=="SUPPLIER") "Add Supplier" else "Add Customer",if(partyRole=="SUPPLIER") "نیا سپلائر شامل کریں" else "نیا گاہک شامل کریں") else label("Edit Account", "کھاتے کی ترمیم"), label(if(partyRole=="SUPPLIER") "Save Supplier" else "Save Customer",if(partyRole=="SUPPLIER") "سپلائر محفوظ کریں" else "گاہک محفوظ کریں"), onDismiss, {
    if (loadingPhoto) error = label("Wait for the photo to finish loading.", "تصویر تیار ہونے کا انتظار کریں۔")
    else if (name.isBlank()) error = label("Enter the customer name.", "گاہک کا نام درج کریں۔")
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
          onDismiss()
        } catch(failure:Exception) { error=failure.message ?: label("Translation failed","ترجمہ ناکام ہو گیا") }
        finally { translating=false }
      }
    }
  }) {
    if (translating || loadingPhoto) LinearProgressIndicator(Modifier.fillMaxWidth())
    OutlinedCard(Modifier.fillMaxWidth(),
      colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        com.example.ui.components.PartyPhoto(profilePhotoUri, label("Account photo", "کھاتے کی تصویر"), 76.dp,
          label("Close", "بند کریں"), label("Photo unavailable", "تصویر دستیاب نہیں"))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(label("Account photo", "کھاتے کی تصویر"), style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold)
          FilledTonalButton(onClick = { photoPicker.launch("image/*") }, enabled = !loadingPhoto && !translating,
            modifier = Modifier.fillMaxWidth()) {
            Text(if (profilePhotoUri.isBlank()) label("Choose photo", "تصویر منتخب کریں")
              else label("Change photo", "تصویر تبدیل کریں"))
          }
          TextButton(onClick = { cameraPicker.launch(null) }, enabled = !loadingPhoto && !translating) {
            Text(label("Use camera", "کیمرہ استعمال کریں"))
          }
          if (profilePhotoUri.isNotBlank()) TextButton(onClick = { profilePhotoUri = "" }, enabled = !loadingPhoto && !translating) {
            Text(label("Remove photo", "تصویر ہٹائیں"), color = MaterialTheme.colorScheme.error)
          }
        }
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
  }
}
