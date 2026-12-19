package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.business.ClientProfileInput
import com.example.data.model.UserAccount

@Composable
internal fun ClientProfileForm(
  account: UserAccount, urdu: Boolean, onSave: (ClientProfileInput) -> Boolean, onCancel: () -> Unit,
  onboarding: Boolean = false, onAppearance: (() -> Unit)? = null,
  workspacePicker: (@Composable () -> Unit)? = null
) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  var name by remember(account) { mutableStateOf(account.ownerName) }
  var mobile by remember(account) { mutableStateOf(account.mobileNumber) }
  var email by remember(account) { mutableStateOf(account.email) }
  var cnic by remember { mutableStateOf("") }
  var shop by remember(account) { mutableStateOf(account.shopName) }
  var city by remember(account) { mutableStateOf(account.cityRegion) }
  var invalid by remember { mutableStateOf(false) }
  val locked = account.identityLocked
  Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp)
    .testTag("client_profile_form"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    if (onAppearance != null) TextButton(onClick = onAppearance) {
      Text(w("Language & theme", "زبان اور تھیم"))
    }
    Text(if (onboarding) w("Create your account", "اپنا اکاؤنٹ بنائیں") else w("Profile settings", "پروفائل کی ترتیبات"),
      style = MaterialTheme.typography.headlineMedium)
    workspacePicker?.invoke()
    if (onboarding) Text(w("This account is saved on this device. Use your Android screen lock to sign in again.",
      "اکاؤنٹ اسی فون پر محفوظ ہوتا ہے۔ دوبارہ سائن اِن کے لیے اینڈرائیڈ اسکرین لاک استعمال کریں۔"))
    Text(if (locked) w("Name, mobile, email and CNIC are locked.", "نام، موبائل، ای میل اور شناختی کارڈ محفوظ ہیں اور تبدیل نہیں ہو سکتے۔")
      else w("Name, mobile, email and CNIC will be locked after saving. CNIC is optional. Only its last four digits are saved.",
        "محفوظ کرنے کے بعد نام، موبائل، ای میل اور شناختی کارڈ تبدیل نہیں ہو سکتے۔ شناختی کارڈ اختیاری ہے اور صرف آخری چار ہندسے محفوظ ہوتے ہیں۔"))
    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), readOnly = locked || account.ownerName.isNotBlank(),
      label = { Text(w("Full name", "پورا نام")) }, singleLine = true)
    OutlinedTextField(mobile, { mobile = it }, Modifier.fillMaxWidth(), readOnly = locked || account.mobileNumber.isNotBlank(),
      label = { Text(w("Mobile", "موبائل")) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), readOnly = locked || account.email.isNotBlank(),
      label = { Text(w("Email", "ای میل")) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
    OutlinedTextField(if (locked) account.cnicLastFour.takeIf(String::isNotBlank)?.let { "•••••••••$it" }.orEmpty() else cnic,
      { cnic = it.filter { ch -> ch.isDigit() || ch == '-' }.take(15) }, Modifier.fillMaxWidth(), readOnly = locked,
      label = { Text(w("CNIC (optional)", "شناختی کارڈ (اختیاری)")) }, singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
    OutlinedTextField(shop, { shop = it }, Modifier.fillMaxWidth(), label = { Text(w("Business name", "کاروباری نام")) }, singleLine = true)
    OutlinedTextField(city, { city = it }, Modifier.fillMaxWidth(), label = { Text(w("City / region", "شہر / علاقہ")) }, singleLine = true)
    if (invalid) Text(w("Enter a valid name, mobile, email and business name. If entered, CNIC needs 13 digits.",
      "درست نام، موبائل، ای میل اور کاروباری نام درج کریں۔ شناختی کارڈ درج ہو تو ۱۳ ہندسے ضروری ہیں۔"), color = MaterialTheme.colorScheme.error)
    Button(onClick = { invalid = !onSave(ClientProfileInput(shop, city, name, mobile, email, cnic)) },
      modifier = Modifier.fillMaxWidth()) { Text(if (onboarding && workspacePicker != null) w("Create workspace", "ورک اسپیس بنائیں") else if (onboarding) w("Save and choose workspace", "محفوظ کریں اور ورک اسپیس منتخب کریں") else w("Save profile", "پروفائل محفوظ کریں")) }
    TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text(w("Back", "واپس")) }
  }
}
