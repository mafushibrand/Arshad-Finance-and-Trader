package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun StudioContactEditor(
  starting: StudioContactBlock, startingIcons: Boolean, urdu: Boolean,
  onDismiss: () -> Unit, onApply: (StudioContactBlock, Boolean) -> Unit
) {
  fun label(english: String, translated: String) = if (urdu) translated else english
  var email by rememberSaveable { mutableStateOf(starting.email) }
  var website by rememberSaveable { mutableStateOf(starting.website) }
  var phone by rememberSaveable { mutableStateOf(starting.phone) }
  var address by rememberSaveable { mutableStateOf(starting.address) }
  var icons by rememberSaveable { mutableStateOf(startingIcons) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(label("Business contacts", "کاروباری رابطے")) },
    text = {
      Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), singleLine = true,
          label = { Text(label("Email", "ای میل")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        OutlinedTextField(website, { website = it }, Modifier.fillMaxWidth(), singleLine = true,
          label = { Text(label("Website", "ویب سائٹ")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
        OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), singleLine = true,
          label = { Text(label("Phone", "فون")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
        OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), singleLine = true,
          label = { Text(label("Address", "پتہ")) })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(label("Show contact icons", "رابطے کے آئیکنز دکھائیں"), modifier = Modifier.weight(1f))
          Switch(checked = icons, onCheckedChange = { icons = it })
        }
        TextButton(onClick = {
          if (email.isBlank()) email = StudioCardSample.email
          if (website.isBlank()) website = StudioCardSample.website
          if (phone.isBlank()) phone = StudioCardSample.phone
          if (address.isBlank()) address = StudioCardSample.address
        }) { Text(label("Fill empty fields with sample contacts", "خالی خانوں میں نمونہ رابطے شامل کریں")) }
      }
    },
    confirmButton = { TextButton(onClick = {
      onApply(StudioContactBlock(phone.trim(), email.trim(), website.trim(), address.trim()), icons)
    }) { Text(label("Apply", "لگائیں")) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(label("Cancel", "منسوخ")) } }
  )
}
