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

@Composable
internal fun LocalDeveloperPinScreen(
  urdu: Boolean, pinConfigured: Boolean, onClose: () -> Unit, onSignIn: (String) -> Boolean
) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  var pin by remember { mutableStateOf("") }
  var rejected by remember { mutableStateOf(false) }
  BackHandler(onBack = onClose)
  Surface(Modifier.fillMaxSize().testTag("local_developer_pin_screen")) {
    Column(
      Modifier.statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(w("Local Developer testing", "مقامی ڈیولپر ٹیسٹنگ"), style = MaterialTheme.typography.headlineMedium)
      if (pinConfigured) {
        Text(w("Enter the five-digit Developer PIN already saved on this installation.",
          "اس تنصیب پر پہلے سے محفوظ پانچ ہندسوں کا ڈیولپر PIN درج کریں۔"))
        OutlinedTextField(
          pin, { value -> pin = value.filter { it in '0'..'9' }.take(5); rejected = false },
          modifier = Modifier.fillMaxWidth().testTag("local_developer_pin"),
          label = { Text("PIN") }, singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        )
        if (rejected) Text(w("Incorrect PIN or too many attempts.", "PIN درست نہیں یا کوششوں کی حد پوری ہو گئی۔"),
          color = MaterialTheme.colorScheme.error)
        Button(
          enabled = pin.length == 5, modifier = Modifier.fillMaxWidth(),
          onClick = {
            rejected = !onSignIn(pin)
            if (!rejected) pin = ""
          }
        ) { Text(w("Open business workspace", "کاروباری ورک اسپیس کھولیں")) }
      } else Text(w("This installation has no saved Developer PIN.", "اس تنصیب پر ڈیولپر PIN محفوظ نہیں ہے۔"))
      TextButton(onClick = onClose) { Text(w("Back", "واپس")) }
    }
  }
}
