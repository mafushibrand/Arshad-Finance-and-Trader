package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

internal fun canSubmitOwnerQaPin(pin: String, confirmation: String, configured: Boolean, enrolled: Boolean = false): Boolean =
  (if (enrolled) pin.length == 5 else pin.length in 4..8) && pin.all { it in '0'..'9' } && (configured || pin == confirmation)

@Composable
internal fun OwnerQaPinScreen(urdu: Boolean, configured: Boolean, onClose: () -> Unit, onOpen: (String) -> Boolean, enrolled: Boolean = false) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  var pin by remember { mutableStateOf("") }
  var confirmation by remember { mutableStateOf("") }
  var rejected by remember { mutableStateOf(false) }
  BackHandler(onBack = onClose)
  Surface(Modifier.fillMaxSize().testTag("owner_qa_pin_screen")) {
    val maxDigits = if (enrolled) 5 else 8
    Column(Modifier.statusBarsPadding().navigationBarsPadding().imePadding()
      .verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(if (configured) w("Developer PIN", "ڈیولپر PIN") else w("Create developer PIN", "ڈیولپر PIN بنائیں"),
        style = MaterialTheme.typography.headlineMedium)
      if (enrolled) Text(w("Enter your five-digit PIN to open the business workspace.",
        "کاروباری ورک اسپیس کھولنے کے لیے اپنا پانچ ہندسوں کا PIN درج کریں۔"))
      else Text(w("Enter the PIN saved on this installation. To set a new PIN, use 4 to 8 digits.", "اسی ایپ میں محفوظ PIN درج کریں۔ نیا PIN بنانے کے لیے ۴ سے ۸ ہندسے استعمال کریں۔"))
      OutlinedTextField(pin, { pin = it.filter { digit -> digit in '0'..'9' }.take(maxDigits); rejected = false },
        Modifier.fillMaxWidth().testTag("owner_qa_pin"), label = { Text(w("PIN", "PIN")) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
      if (!configured) OutlinedTextField(confirmation, { confirmation = it.filter { digit -> digit in '0'..'9' }.take(maxDigits) },
        Modifier.fillMaxWidth().testTag("owner_qa_pin_confirmation"), label = { Text(w("Confirm PIN", "PIN دوبارہ درج کریں")) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
      if (rejected) Text(w("PIN incorrect or temporarily locked.", "PIN درست نہیں یا عارضی طور پر لاک ہے۔"), color = MaterialTheme.colorScheme.error)
      Button(onClick = { rejected = !onOpen(pin) }, enabled = canSubmitOwnerQaPin(pin, confirmation, configured, enrolled),
        modifier = Modifier.fillMaxWidth()) { Text(if (enrolled) w("Open business workspace", "کاروباری ورک اسپیس کھولیں") else w("Open owner tools", "مالک کے ٹولز کھولیں")) }
      TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(w("Back", "واپس")) }
    }
  }
}
