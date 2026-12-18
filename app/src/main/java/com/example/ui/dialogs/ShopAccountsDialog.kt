package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InputFieldStyles
import com.example.util.BusinessProfile

@Composable
fun ShopAccountsDialog(
  currentProfile: BusinessProfile,
  onSave: (BusinessProfile) -> Unit,
  onDismiss: () -> Unit,
  urdu: Boolean = false
) {
  val context = LocalContext.current
  fun label(en: String, ur: String) = if (urdu) ur else en

  var bankName by remember { mutableStateOf(currentProfile.bankName) }
  var bankAccountTitle by remember { mutableStateOf(currentProfile.bankAccountTitle) }
  var bankAccountNumber by remember { mutableStateOf(currentProfile.bankAccountNumber) }
  var bankIban by remember { mutableStateOf(currentProfile.bankIban) }
  var jazzCashNumber by remember { mutableStateOf(currentProfile.jazzCashNumber) }
  var easyPaisaNumber by remember { mutableStateOf(currentProfile.easyPaisaNumber) }
  var sadaPayNumber by remember { mutableStateOf(currentProfile.sadaPayNumber) }
  var nayaPayNumber by remember { mutableStateOf(currentProfile.nayaPayNumber) }
  var raastId by remember { mutableStateOf(currentProfile.raastId) }

  val initialCustomSlots = remember {
    androidx.compose.runtime.mutableStateListOf<Pair<String, String>>().apply {
      if (currentProfile.customPaymentSlots.isNotBlank()) {
        currentProfile.customPaymentSlots.split(";;;").forEach { entry ->
          val parts = entry.split(":::")
          if (parts.size == 2) {
            add(Pair(parts[0], parts[1]))
          }
        }
      }
    }
  }

  FinanceFormDialog(
    onDismiss = onDismiss,
    tag = "shop_accounts_dialog",
    header = {
      // Top Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            modifier = Modifier.size(38.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.AccountBalance,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
              )
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column(Modifier.weight(1f)) {
            Text(
              text = label("Shop Payment Accounts", "دکان کے ادائیگی اکاؤنٹس"),
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = label("Bank and wallet details", "بینک اور والٹ کی تفصیلات"),
              fontSize = 11.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = label("Close", "بند کریں"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    },
    footer = {
      // Save Button
      Button(
        onClick = {
          val serializedCustom = initialCustomSlots
            .filter { it.first.isNotBlank() || it.second.isNotBlank() }
            .joinToString(";;;") { "${it.first}:::${it.second}" }

          val updated = currentProfile.copy(
            bankName = bankName,
            bankAccountTitle = bankAccountTitle,
            bankAccountNumber = bankAccountNumber,
            bankIban = bankIban,
            jazzCashNumber = jazzCashNumber,
            easyPaisaNumber = easyPaisaNumber,
            sadaPayNumber = sadaPayNumber,
            nayaPayNumber = nayaPayNumber,
            raastId = raastId,
            customPaymentSlots = serializedCustom
          )
          onSave(updated)
          Toast.makeText(context, label("Shop Payment Accounts Updated! ✓", "ادائیگی اکاؤنٹس محفوظ ہو گئے۔"), Toast.LENGTH_SHORT).show()
          onDismiss()
        },
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
      ) {
        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label("Save accounts", "اکاؤنٹس محفوظ کریں"), fontWeight = FontWeight.Bold)
      }
    }
  ) {
      Text(
        text = label("These accounts can appear on bills and receipts so customers know where to pay.", "یہ اکاؤنٹس بل اور رسید پر دکھائے جا سکتے ہیں تاکہ گاہک ادائیگی کر سکیں۔"),
        fontSize = 11.5.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Spacer(modifier = Modifier.height(8.dp))

      // 1. Mobile Wallets (JazzCash & EasyPaisa)
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Color(0xFFE11D48), modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = label("Mobile wallets", "موبائل والٹس"),
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFFE11D48),
          letterSpacing = 0.6.sp
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = jazzCashNumber,
        onValueChange = { jazzCashNumber = it },
        label = { Text(label("JazzCash Account Number", "جاز کیش کا نمبر")) },
        placeholder = { Text("e.g. 0302-7761415") },
        textStyle = InputFieldStyles.textStyle,
        colors = InputFieldStyles.colors(),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
      )

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = easyPaisaNumber,
        onValueChange = { easyPaisaNumber = it },
        label = { Text(label("Easypaisa Account Number", "ایزی پیسہ کا نمبر")) },
        placeholder = { Text("e.g. 0345-9876543") },
        textStyle = InputFieldStyles.textStyle,
        colors = InputFieldStyles.colors(),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
      )

      Spacer(modifier = Modifier.height(8.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.surface)
      Spacer(modifier = Modifier.height(8.dp))

      // 2. Bank Details
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = label("Bank account", "بینک اکاؤنٹ"),
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          letterSpacing = 0.6.sp
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = bankName,
        onValueChange = { bankName = it },
        label = { Text(label("Bank name", "بینک کا نام")) },
        placeholder = { Text("Meezan Bank Ltd / HBL / UBL") },
        textStyle = InputFieldStyles.textStyle,
        colors = InputFieldStyles.colors(),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
      )

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = bankAccountTitle,
        onValueChange = { bankAccountTitle = it },
        label = { Text(label("Account title", "اکاؤنٹ کا عنوان")) },
        
        textStyle = InputFieldStyles.textStyle,
        colors = InputFieldStyles.colors(),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
      )

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = bankAccountNumber,
        onValueChange = { bankAccountNumber = it },
        label = { Text(label("Account Number", "اکاؤنٹ نمبر")) },
        placeholder = { Text("01020304050607") },
        textStyle = InputFieldStyles.textStyle,
        colors = InputFieldStyles.colors(),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
      )

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = bankIban,
        onValueChange = { bankIban = it },
        label = { Text(label("IBAN", "بین الاقوامی بینک نمبر (IBAN)")) },
        placeholder = { Text("PK89 MEZN 0001 0203 0405 0607") },
        textStyle = InputFieldStyles.textStyle,
        colors = InputFieldStyles.colors(),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
      )

      Spacer(modifier = Modifier.height(8.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.surface)
      Spacer(modifier = Modifier.height(8.dp))

      // 3. Digital & Fintech Wallets (SadaPay, NayaPay, Raast)
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Payment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = label("SadaPay, NayaPay & Raast", "سادہ پے، نیا پے اور راست"),
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.secondary,
          letterSpacing = 0.6.sp
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = sadaPayNumber,
        onValueChange = { sadaPayNumber = it },
        label = { Text(label("SadaPay Number / IBAN", "سادہ پے نمبر یا IBAN")) },
        placeholder = { Text("0302-7761415") },
        textStyle = InputFieldStyles.textStyle,
        colors = InputFieldStyles.colors(),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
      )

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = nayaPayNumber,
        onValueChange = { nayaPayNumber = it },
        label = { Text(label("NayaPay Number / Wallet ID", "نیا پے نمبر یا والٹ آئی ڈی")) },
        placeholder = { Text("0302-7761415") },
        textStyle = InputFieldStyles.textStyle,
        colors = InputFieldStyles.colors(),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
      )

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = raastId,
        onValueChange = { raastId = it },
        label = { Text(label("Raast Instant Pay ID", "راست آئی ڈی")) },
        placeholder = { Text("03027761415") },
        textStyle = InputFieldStyles.textStyle,
        colors = InputFieldStyles.colors(),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
      )

      Spacer(modifier = Modifier.height(8.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(10.dp))

      // Unlimited Dynamic Custom Payment Slots Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = label("Additional accounts", "اضافی ادائیگی اکاؤنٹس"),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = label("Add unlimited banks, wallets, or IBAN numbers", "مزید بینک یا والٹ شامل کریں"),
            fontSize = 10.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.clickable {
            initialCustomSlots.add(Pair(label("Custom Account", "اضافی اکاؤنٹ"), ""))
          }
        ) {
          Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label("Add", "شامل کریں"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      initialCustomSlots.forEachIndexed { index, slot ->
        BoxWithConstraints(
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
          if (maxWidth < 420.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedTextField(
                value = slot.first,
                onValueChange = { newTitle -> initialCustomSlots[index] = Pair(newTitle, slot.second) },
                label = { Text(label("Account Name", "اکاؤنٹ کا نام")) },
                placeholder = { Text("e.g. HBL / JazzCash 2") },
                textStyle = InputFieldStyles.textStyle,
                colors = InputFieldStyles.colors(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                  value = slot.second,
                  onValueChange = { newVal -> initialCustomSlots[index] = Pair(slot.first, newVal) },
                  label = { Text(label("Number / IBAN", "نمبر یا IBAN")) },
                  placeholder = { Text("03001234567") },
                  textStyle = InputFieldStyles.textStyle,
                  colors = InputFieldStyles.colors(),
                  modifier = Modifier.weight(1f),
                  singleLine = true
                )
                IconButton(onClick = { initialCustomSlots.removeAt(index) }) {
                  Icon(Icons.Default.Delete, contentDescription = label("Delete", "ہٹائیں"), tint = Color(0xFFEF4444), modifier = Modifier.size(20.dp))
                }
              }
            }
          } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
              OutlinedTextField(
                value = slot.first,
                onValueChange = { newTitle -> initialCustomSlots[index] = Pair(newTitle, slot.second) },
                label = { Text(label("Account Name", "اکاؤنٹ کا نام")) },
                placeholder = { Text("e.g. HBL / JazzCash 2") },
                textStyle = InputFieldStyles.textStyle,
                colors = InputFieldStyles.colors(),
                modifier = Modifier.weight(1f),
                singleLine = true
              )
              Spacer(modifier = Modifier.width(6.dp))
              OutlinedTextField(
                value = slot.second,
                onValueChange = { newVal -> initialCustomSlots[index] = Pair(slot.first, newVal) },
                label = { Text(label("Number / IBAN", "نمبر یا IBAN")) },
                placeholder = { Text("03001234567") },
                textStyle = InputFieldStyles.textStyle,
                colors = InputFieldStyles.colors(),
                modifier = Modifier.weight(1.2f),
                singleLine = true
              )
              IconButton(onClick = { initialCustomSlots.removeAt(index) }) {
                Icon(Icons.Default.Delete, contentDescription = label("Delete", "ہٹائیں"), tint = Color(0xFFEF4444), modifier = Modifier.size(20.dp))
              }
            }
          }
        }
      }
  }
}
