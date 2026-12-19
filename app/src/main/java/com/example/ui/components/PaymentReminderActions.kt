package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.business.PaymentPromise
import com.example.business.PaymentReminderCopy
import com.example.util.BusinessProfile
import com.example.util.ThermalReceiptImage

@Composable
internal fun PaymentReminderActions(
  party: String, balance: Double, currency: String, profile: BusinessProfile, initialUrdu: Boolean,
  promisedDate: Long?, email: String, phone: String, supplier: Boolean = false
) {
  val context = LocalContext.current
  var open by remember { mutableStateOf(false) }
  var urdu by remember { mutableStateOf(initialUrdu) }
  val digits = phone.filter { it in '0'..'9' }
  val whatsapp = when {
    digits.startsWith("0092") -> digits.drop(2)
    digits.length == 11 && digits.startsWith("03") -> "92" + digits.drop(1)
    digits.length in 8..15 && !digits.startsWith("0") -> digits
    else -> ""
  }
  if (balance <= .000001) return
  val due = promisedDate?.let { com.example.business.PaymentPromise.isDue(it) } == true
  if (due) {
    Button(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
      Text(if (initialUrdu) "ادائیگی واجب الادا ہے • یاد دہانی بھیجیں" else "Payment due · send reminder")
    }
  } else OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
    Text(if (initialUrdu) "بقایا کی یاد دہانی" else "Outstanding payment reminder")
  }
  if (!open) return
  fun label(en: String, ur: String) = if (urdu) ur else en
  AlertDialog(
    onDismissRequest = { open = false },
    title = { Text(label("Payment reminder", "ادائیگی کی یاد دہانی")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(party)
        promisedDate?.let { Text(PaymentPromise.label(it, urdu)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(!urdu, { urdu = false }, label = { Text("English") })
          FilterChip(urdu, { urdu = true }, label = { Text("اردو") })
        }
        Text(label("Choose WhatsApp or email to send the receipt image.", "رسید کی تصویر بھیجنے کے لیے واٹس ایپ یا ای میل منتخب کریں۔"))
        if (email.isNotBlank()) Text(email)
        if (whatsapp.isNotBlank()) TextButton(onClick = {
          val issued = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US).format(java.util.Date())
          val message = PaymentReminderCopy.message(party, balance, currency, profile.businessName, profile.phone,
            issued, urdu, supplier, promisedDate, com.example.util.ReceiptFooter.load(context).text)
          val uri = Uri.parse("https://wa.me/$whatsapp").buildUpon().appendQueryParameter("text", message).build()
          runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.onFailure {
            Toast.makeText(context, label("WhatsApp could not be opened.", "واٹس ایپ نہیں کھل سکا۔"), Toast.LENGTH_SHORT).show()
          }
        }) { Text(label("Open WhatsApp message", "واٹس ایپ پیغام کھولیں")) }

      }
    },
    confirmButton = {
      TextButton(onClick = {
        ThermalReceiptImage.sharePaymentReminder(context, profile, party, balance, currency, urdu, supplier, promisedDate, email)
        open = false
      }) { Text(label("Share receipt", "رسید شیئر کریں")) }
    },
    dismissButton = { TextButton(onClick = { open = false }) { Text(label("Cancel", "منسوخ")) } }
  )
}
