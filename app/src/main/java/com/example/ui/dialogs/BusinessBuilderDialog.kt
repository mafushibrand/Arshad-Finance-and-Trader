package com.example.ui.dialogs

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.example.data.model.*
import com.example.ui.FinanceUiState
import com.example.util.BusinessProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessBuilderDialog(state: FinanceUiState, featuresOnly: Boolean = false,
  onSave: (BusinessProfile, BusinessFeatures, String) -> Unit, onDismiss: () -> Unit) {
  val urdu = state.appLanguage == AppLanguage.URDU
  fun text(en: String, ur: String) = if (urdu) ur else en
  var name by remember { mutableStateOf(state.businessProfile.businessName) }
  var owner by remember { mutableStateOf(state.businessProfile.ownerName) }
  var phone by remember { mutableStateOf(state.businessProfile.phone) }
  var address by remember { mutableStateOf(state.businessProfile.address) }
  var industry by remember { mutableStateOf(state.businessProfile.shopType) }
  var templateId by remember { mutableStateOf(state.businessProfile.templateId) }
  var sector by remember { mutableStateOf(state.businessProfile.sector) }
  var category by remember { mutableStateOf(state.businessProfile.category) }
  var subcategory by remember { mutableStateOf(state.businessProfile.subcategory) }
  var templateSearch by remember { mutableStateOf("") }
  var currency by remember { mutableStateOf(state.currencySymbol) }
  var features by remember { mutableStateOf(state.features) }
  var error by remember { mutableStateOf(false) }
  val context = LocalContext.current
  var logoImageUri by remember { mutableStateOf(state.businessProfile.logoImageUri) }
  var bannerImageUri by remember { mutableStateOf(state.businessProfile.bannerImageUri) }
  var brandPrimary by remember { mutableStateOf(state.businessProfile.brandPrimaryColorHex) }
  var brandAccent by remember { mutableStateOf(state.businessProfile.brandAccentColorHex) }
  val brandPalettes = listOf("Emerald" to 0xFF0B6B57L,"Royal" to 0xFF2458A6L,"Midnight" to 0xFF222B3AL,"Rose" to 0xFFB64D86L,"Coral" to 0xFFC64A55L)
  var pendingBrandImage by remember { mutableStateOf("logo") }
  val brandImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) {
      runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
      if (pendingBrandImage == "logo") logoImageUri = uri.toString() else bannerImageUri = uri.toString()
    }
  }
  androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
      Scaffold(topBar = { TopAppBar(title = { Text(if (featuresOnly) text("Enable Features", "فیچرز منتخب کریں") else text("Create Your Business", "اپنا کاروبار بنائیں")) }, navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, text("Close", "بند کریں")) } }) },
        bottomBar = { Surface { Button(onClick = {
          if (name.isBlank() || currency.isBlank()) error = true else onSave(state.businessProfile.copy(businessName = name.trim(), ownerName = owner.trim(), phone = phone.trim(), address = address.trim(), shopType = industry.trim(), templateId = templateId, sector = sector, category = category.trim(), subcategory = subcategory.trim(), logoImageUri = logoImageUri, bannerImageUri = bannerImageUri, brandPrimaryColorHex = brandPrimary, brandAccentColorHex = brandAccent), features, currency.trim())
        }, modifier = Modifier.fillMaxWidth().padding(16.dp).height(54.dp)) { Text(text("Save Business", "کاروبار محفوظ کریں")) } } }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          if (!featuresOnly) {
            Text(text("A workspace for every business", "ہر کاروبار کے لیے اپنا مرکز"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(name, { name = it }, label = { Text(text("Business / Shop name", "کاروبار / دکان کا نام")) }, modifier = Modifier.fillMaxWidth(), singleLine = true, isError = error && name.isBlank())
            OutlinedTextField(owner, { owner = it }, label = { Text(text("Owner name", "مالک کا نام")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(phone, { phone = it }, label = { Text(text("Mobile number", "موبائل نمبر")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(address, { address = it }, label = { Text(text("Address", "پتہ")) }, modifier = Modifier.fillMaxWidth())
            Text(text("Sector → Business → Category → Subcategory", "شعبہ ← کاروبار ← قسم ← ذیلی قسم"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            BusinessChoice(sector, text("Sector", "شعبہ"), com.example.business.BusinessLibrary.templates.map { it.sector }.distinct()) { sector = it }
            val availableTemplates=com.example.business.BusinessLibrary.templates.filter { it.sector == sector }
            BusinessChoice(com.example.business.BusinessLibrary.find(templateId).label(urdu),text("Business template", "کاروباری نمونہ"),availableTemplates.map { it.label(urdu) }) { label ->
              val template=availableTemplates.first { it.label(urdu)==label }
              templateId=template.id;industry=template.name;category=template.category
              features=features.copy(products=template.mode!="appointment",services=template.sector=="Services"||template.mode!="stock",purchases=template.sector!="Services")
            }
            Text(if(urdu) "متعلقہ یونٹ اور فیلڈز خود منتخب ہوں گے" else "${com.example.business.BusinessLibrary.find(templateId).unit} • ${com.example.business.BusinessLibrary.find(templateId).mode} • Relevant fields enabled automatically",style=MaterialTheme.typography.bodySmall)
            BusinessField(industry, text("Business type / custom name", "کاروبار کی قسم / اپنا نام")) { industry = it }
            BusinessField(category, text("Category", "قسم")) { category = it }
            BusinessField(subcategory, text("Subcategory", "ذیلی قسم")) { subcategory = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Rs", "USD", "AED", "GBP").forEach { value -> FilterChip(currency == value, { currency = value }, label = { Text(value) }) } }
            OutlinedTextField(currency, { currency = it }, label = { Text(text("Currency symbol", "کرنسی کا نشان")) }, modifier = Modifier.fillMaxWidth(), singleLine = true, isError = error && currency.isBlank())
          }
          Text(text("Business branding", "کاروبار کی برانڈنگ"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(text("Brand colour palette", "برانڈ کے رنگ"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
            brandPalettes.forEach { (label,hex) -> Surface(shape=CircleShape,color=Color(hex.toInt()),modifier=Modifier.size(34.dp).clickable{brandPrimary=hex}) { if(brandPrimary==hex) Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Icon(Icons.Default.Check,null,tint=Color.White)} } }
          }
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){Text(text("Accent colour", "نمایاں رنگ"));brandPalettes.forEach { (_,hex)->Surface(shape=CircleShape,color=Color(hex.toInt()),modifier=Modifier.size(26.dp).clickable{brandAccent=hex}){if(brandAccent==hex)Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Icon(Icons.Default.Check,null,tint=Color.White)}}} }
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (logoImageUri.isNotBlank()) AsyncImage(model=logoImageUri, contentDescription=text("Business logo","کاروبار کا لوگو"), contentScale=ContentScale.Crop, modifier=Modifier.size(56.dp))
            OutlinedButton(onClick={pendingBrandImage="logo";brandImagePicker.launch(arrayOf("image/*"))}) { Text(text("Upload logo","لوگو اپ لوڈ")) }
            if (logoImageUri.isNotBlank()) TextButton(onClick={logoImageUri=""}) { Text(text("Remove","ہٹائیں")) }
          }
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (bannerImageUri.isNotBlank()) AsyncImage(model=bannerImageUri, contentDescription=text("Promotional banner","تشہیری بینر"), contentScale=ContentScale.Crop, modifier=Modifier.size(width=112.dp,height=56.dp))
            OutlinedButton(onClick={pendingBrandImage="banner";brandImagePicker.launch(arrayOf("image/*"))}) { Text(text("Upload banner","بینر اپ لوڈ")) }
            if (bannerImageUri.isNotBlank()) TextButton(onClick={bannerImageUri=""}) { Text(text("Remove","ہٹائیں")) }
          }
          Text(text("Enable features", "فیچرز فعال کریں"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          FeatureSwitch(text("Products & stock", "سامان اور اسٹاک"), features.products) { features = features.copy(products = it) }
          FeatureSwitch(text("Services", "سروسز"), features.services) { features = features.copy(services = it) }
          FeatureSwitch(text("POS / billing", "فروخت اور بلنگ"), features.pos) { features = features.copy(pos = it) }
          FeatureSwitch(text("Khata", "کھاتہ"), features.khata) { features = features.copy(khata = it) }
          FeatureSwitch(text("Roznamcha / Cash Book", "روزنامچہ / کیش بک"), features.roznamcha) { features = features.copy(roznamcha = it) }
          FeatureSwitch(text("Purchases", "خریداری"), features.purchases) { features = features.copy(purchases = it) }
          FeatureSwitch(text("Expenses", "اخراجات"), features.expenses) { features = features.copy(expenses = it) }
          FeatureSwitch(text("Reports", "رپورٹس"), features.reports) { features = features.copy(reports = it) }
          FeatureSwitch(text("Online payment receipts", "آن لائن ادائیگی کی رسیدیں"), features.onlinePayments) { features = features.copy(onlinePayments = it) }
          FeatureSwitch(text("Manufacturing / recipes", "پیداوار / ریسپی"), features.manufacturing) { features = features.copy(manufacturing = it) }
          FeatureSwitch(text("Rental contracts", "کرایہ معاہدے"), features.rentals) { features = features.copy(rentals = it) }
          FeatureSwitch(text("Appointment scheduling", "اپائنٹمنٹ شیڈول"), features.appointments) { features = features.copy(appointments = it) }
          Text(text("Turning off a feature keeps its existing records safe.", "فیچر بند کرنے سے اس کا موجودہ ریکارڈ حذف نہیں ہوگا۔"), style = MaterialTheme.typography.bodySmall)
        }
      }
    }
  }
}

@Composable
private fun FeatureSwitch(label: String, checked: Boolean, changed: (Boolean) -> Unit) {
  Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
      Text(label, Modifier.weight(1f)); Switch(checked, changed)
    }
  }
}
