package com.example.ui.dialogs

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.data.model.AppLanguage
import com.example.util.BusinessProfile

@Composable
fun ShopProfileDialog(currentProfile: BusinessProfile,onSaveProfile: (BusinessProfile) -> Unit,onDismiss: () -> Unit,appLanguage: AppLanguage=AppLanguage.ENGLISH) {
  val urdu=appLanguage==AppLanguage.URDU;fun t(en:String,ur:String)=if(urdu)ur else en
  var profile by remember {mutableStateOf(currentProfile)};var error by remember {mutableStateOf("")}
  val context=LocalContext.current
  var pendingBrandImage by remember { mutableStateOf("logo") }
  val brandImagePicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if(uri!=null){runCatching{context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)};profile=if(pendingBrandImage=="logo")profile.copy(logoImageUri=uri.toString()) else profile.copy(bannerImageUri=uri.toString())}
  }
  BusinessForm(t("Business profile","کاروبار کی تفصیل"),t("Save profile","تفصیل محفوظ کریں"),onDismiss,{
    if(profile.businessName.isBlank()||profile.invoicePrefix.isBlank()||!profile.fbrTaxRatePercent.isFinite()||profile.fbrTaxRatePercent<0)error=t("Enter a business name, invoice prefix and valid tax rate","کاروبار کا نام، بل حوالہ اور درست ٹیکس شرح درج کریں")
    else {onSaveProfile(profile);onDismiss()}
  }) {
    BusinessField(profile.businessName,t("Business name","کاروبار کا نام")){profile=profile.copy(businessName=it)}
    BusinessField(profile.ownerName,t("Owner name","مالک کا نام")){profile=profile.copy(ownerName=it)}
    BusinessField(profile.phone,t("Phone","فون")){profile=profile.copy(phone=it)}
    BusinessField(profile.address,t("Address / city / country","پتہ / شہر / ملک")){profile=profile.copy(address=it)}
    BusinessField(profile.shopType,t("Business type","کاروبار کی قسم")){profile=profile.copy(shopType=it)}
    BusinessField(profile.tagline,t("Tagline","کاروباری تعارف")){profile=profile.copy(tagline=it)}
    BusinessField(profile.logoEmoji,t("Logo icon","لوگو آئیکن")){profile=profile.copy(logoEmoji=it)}
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      listOf("🏪", "🛒", "👗", "💅", "💊", "📱", "🔧").forEach { icon ->
        FilterChip(profile.logoEmoji == icon, { profile = profile.copy(logoEmoji = icon) }, label = { Text(icon) })
      }
    }
    Text(t("Visual branding","برانڈنگ اور تصاویر"),style=MaterialTheme.typography.titleLarge)
    val palette=listOf(0xFF0B6B57L,0xFF2458A6L,0xFF222B3AL,0xFFB64D86L,0xFFC64A55L)
    Text(t("Brand colours","برانڈ کے رنگ"),style=MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){palette.forEach{hex->Surface(shape=CircleShape,color=Color(hex.toInt()),modifier=Modifier.size(32.dp).clip(CircleShape).clickable{profile=profile.copy(brandPrimaryColorHex=hex)}){if(profile.brandPrimaryColorHex==hex)androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(),contentAlignment=androidx.compose.ui.Alignment.Center){Text("✓",color=Color.White)}}}}
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){palette.forEach{hex->Surface(shape=CircleShape,color=Color(hex.toInt()),modifier=Modifier.size(25.dp).clip(CircleShape).clickable{profile=profile.copy(brandAccentColorHex=hex)}){if(profile.brandAccentColorHex==hex)androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(),contentAlignment=androidx.compose.ui.Alignment.Center){Text("✓",color=Color.White)}}}}
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
      if(profile.logoImageUri.isNotBlank()) AsyncImage(model=profile.logoImageUri,contentDescription=t("Business logo","کاروبار کا لوگو"),contentScale=ContentScale.Crop,modifier=Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)))
      OutlinedButton(onClick={pendingBrandImage="logo";brandImagePicker.launch(arrayOf("image/*"))}){Text(t("Upload / change logo","لوگو اپ لوڈ / تبدیل کریں"))}
      if(profile.logoImageUri.isNotBlank()) TextButton(onClick={profile=profile.copy(logoImageUri="")}){Text(t("Remove","ہٹائیں"))}
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
      if(profile.bannerImageUri.isNotBlank()) AsyncImage(model=profile.bannerImageUri,contentDescription=t("Business banner","کاروباری بینر"),contentScale=ContentScale.Crop,modifier=Modifier.size(width=112.dp,height=58.dp).clip(RoundedCornerShape(12.dp)))
      OutlinedButton(onClick={pendingBrandImage="banner";brandImagePicker.launch(arrayOf("image/*"))}){Text(t("Upload / change banner","بینر اپ لوڈ / تبدیل کریں"))}
      if(profile.bannerImageUri.isNotBlank()) TextButton(onClick={profile=profile.copy(bannerImageUri="")}){Text(t("Remove","ہٹائیں"))}
    }
    Card(colors=CardDefaults.cardColors(containerColor=Color(profile.brandPrimaryColorHex.toInt())),shape=RoundedCornerShape(18.dp)) {
      androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        if(profile.bannerImageUri.isNotBlank()) AsyncImage(model=profile.bannerImageUri,contentDescription=t("Brand banner preview","برانڈ بینر پیش نظارہ"),contentScale=ContentScale.Crop,modifier=Modifier.fillMaxWidth().height(82.dp).clip(RoundedCornerShape(12.dp)))
        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
          if(profile.logoImageUri.isNotBlank()) AsyncImage(model=profile.logoImageUri,contentDescription=t("Brand logo preview","برانڈ لوگو پیش نظارہ"),contentScale=ContentScale.Crop,modifier=Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)))
          androidx.compose.foundation.layout.Column(Modifier.weight(1f)) { Text(profile.businessName.ifBlank{t("Your business name","آپ کے کاروبار کا نام")},color=Color.White,style=MaterialTheme.typography.titleLarge,fontWeight=androidx.compose.ui.text.font.FontWeight.Bold);Text(profile.tagline.ifBlank{t("Your business tagline","آپ کا کاروباری تعارف")},color=Color.White.copy(alpha=.88f)) }
        }
        Text(profile.phone+if(profile.address.isBlank())"" else " • "+profile.address,color=Color.White.copy(alpha=.92f),style=MaterialTheme.typography.bodySmall)
        Surface(color=Color(profile.brandAccentColorHex.toInt()),shape=RoundedCornerShape(50)) { Text(t("Brand preview","برانڈ پیش نظارہ"),modifier=Modifier.padding(horizontal=12.dp,vertical=5.dp),color=Color.White,style=MaterialTheme.typography.labelMedium) }
      }
    }
    BusinessField(profile.invoicePrefix,t("Invoice prefix","بل حوالہ")){profile=profile.copy(invoicePrefix=it)}
    BusinessField(profile.ntnNumber,t("NTN (optional)","این ٹی این (اختیاری)")){profile=profile.copy(ntnNumber=it)}
    Text(t("Payment account details","ادائیگی اکاؤنٹ کی تفصیل"),style=MaterialTheme.typography.titleLarge)
    BusinessField(profile.bankName,t("Bank","بینک")){profile=profile.copy(bankName=it)}
    BusinessField(profile.bankAccountTitle,t("Account title","اکاؤنٹ کا نام")){profile=profile.copy(bankAccountTitle=it)}
    BusinessField(profile.bankAccountNumber,t("Account number","اکاؤنٹ نمبر")){profile=profile.copy(bankAccountNumber=it)}
    BusinessField(profile.bankIban,t("IBAN","آئی بان")){profile=profile.copy(bankIban=it)}
    BusinessField(profile.jazzCashNumber,"JazzCash"){profile=profile.copy(jazzCashNumber=it)}
    BusinessField(profile.easyPaisaNumber,"EasyPaisa"){profile=profile.copy(easyPaisaNumber=it)}
    BusinessField(profile.sadaPayNumber,"SadaPay"){profile=profile.copy(sadaPayNumber=it)}
    BusinessField(profile.nayaPayNumber,"NayaPay"){profile=profile.copy(nayaPayNumber=it)}
    BusinessField(profile.raastId,"Raast"){profile=profile.copy(raastId=it)}
    BusinessField(profile.customPaymentSlots,t("Additional payment details","دیگر ادائیگی تفصیل")){profile=profile.copy(customPaymentSlots=it)}
    BusinessField(profile.fbrPosId,t("Tax / POS registration (optional)","ٹیکس / پی او ایس رجسٹریشن (اختیاری)")){profile=profile.copy(fbrPosId=it)}
    BusinessField(profile.fbrTaxRatePercent.toString(),t("Configured tax rate %","آپ کی مقرر کردہ ٹیکس شرح %"),true){profile=profile.copy(fbrTaxRatePercent=it.toDoubleOrNull() ?: Double.NaN)}
    Text(t("Set the rate applicable to your business. This app does not determine your legal tax obligations.","اپنے کاروبار کے مطابق شرح مقرر کریں۔ ایپ قانونی ٹیکس ذمہ داری مقرر نہیں کرتی۔"),style=MaterialTheme.typography.bodySmall)
    if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
  }
}
