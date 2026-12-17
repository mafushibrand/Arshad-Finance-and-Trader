package com.example.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.business.PaymentPromise

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PaymentPromiseField(date: Long?, urdu: Boolean, onChange: (Long?) -> Unit) {
  var picking by remember { mutableStateOf(false) }
  Row(Modifier.fillMaxWidth()) {
    OutlinedButton(onClick = { picking = true }, modifier = Modifier.weight(1f)) {
      Text(date?.let { PaymentPromise.label(it, urdu) }
        ?: if (urdu) "ادائیگی کی وعدہ شدہ تاریخ" else "Set promised payment date")
    }
    if (date != null) TextButton(onClick = { onChange(null) }) {
      Text(if (urdu) "ہٹائیں" else "Clear")
    }
  }
  if (picking) {
    val state = rememberDatePickerState(initialSelectedDateMillis = date)
    DatePickerDialog(
      onDismissRequest = { picking = false },
      confirmButton = {
        TextButton(enabled = state.selectedDateMillis != null, onClick = {
          onChange(state.selectedDateMillis)
          picking = false
        }) { Text(if (urdu) "منتخب کریں" else "Apply") }
      },
      dismissButton = { TextButton(onClick = { picking = false }) { Text(if (urdu) "منسوخ" else "Cancel") } }
    ) { DatePicker(state) }
  }
}
