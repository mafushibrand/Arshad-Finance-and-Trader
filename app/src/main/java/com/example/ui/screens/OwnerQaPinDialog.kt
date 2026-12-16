package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
internal fun OwnerQaPinDialog(urdu: Boolean, configured: Boolean, onClose: () -> Unit, onOpen: (String) -> Boolean) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  var pin by remember { mutableStateOf("") }
  var confirmation by remember { mutableStateOf("") }
  var rejected by remember { mutableStateOf(false) }
  AlertDialog(
    onDismissRequest = onClose,
    title = { Text(if (configured) w("Developer PIN", "ڈیولپر PIN") else w("Create developer PIN", "ڈیولپر PIN بنائیں")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(w("Use 4 to 8 digits for this QA installation.", "اس QA ایپ کے لیے ۴ سے ۸ ہندسے استعمال کریں۔"))
        OutlinedTextField(pin, { pin = it.filter { digit -> digit in '0'..'9' }.take(8); rejected = false },
          Modifier.fillMaxWidth().testTag("owner_qa_pin"), label = { Text(w("PIN", "PIN")) }, singleLine = true,
          visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
        if (!configured) OutlinedTextField(confirmation, { confirmation = it.filter { digit -> digit in '0'..'9' }.take(8) },
          Modifier.fillMaxWidth().testTag("owner_qa_pin_confirmation"), label = { Text(w("Confirm PIN", "PIN دوبارہ درج کریں")) }, singleLine = true,
          visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
        if (rejected) Text(w("PIN incorrect or temporarily locked.", "PIN درست نہیں یا عارضی طور پر لاک ہے۔"), color = MaterialTheme.colorScheme.error)
      }
    },
    confirmButton = {
      TextButton(onClick = { rejected = !onOpen(pin) }, enabled = pin.length >= 4 && (configured || pin == confirmation)) {
        Text(w("Open test workspace", "ٹیسٹ ورک اسپیس کھولیں"))
      }
    },
    dismissButton = { TextButton(onClick = onClose) { Text(w("Cancel", "منسوخ کریں")) } }
  )
}
