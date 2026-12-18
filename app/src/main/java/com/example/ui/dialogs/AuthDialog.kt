package com.example.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.UserAccount

@Composable
fun AuthDialog(
  currentAccount: UserAccount,
  appLanguage: AppLanguage = AppLanguage.URDU,
  onDismiss: () -> Unit,
  onContinue: () -> Unit,
  onProfile: () -> Unit,
  onRecovery: () -> Unit
) {
  val urdu = appLanguage == AppLanguage.URDU
  fun t(en: String, ur: String) = if (urdu) ur else en
  var recovery by remember { mutableStateOf(false) }
  val hasProfile = currentAccount.identityLocked || currentAccount.mobileNumber.isNotBlank()
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("auth_dialog"),
    title = { Text(if (recovery) t("Account recovery", "اکاؤنٹ کی بحالی") else t("Account and access", "اکاؤنٹ اور رسائی")) },
    text = {
      Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (recovery) {
          Text(t("Your workspace is stored on this device. Restore an encrypted backup to recover saved records.",
            "ورک اسپیس اسی ڈیوائس میں محفوظ ہے۔ محفوظ ریکارڈ واپس لانے کے لیے پاس ورڈ والی بیک اپ فائل بحال کریں۔"))
          OutlinedButton(onClick = onRecovery, modifier = Modifier.fillMaxWidth()) {
            Text(t("Backup and restore", "بیک اپ اور بحالی"))
          }
          Text(t("Online password recovery requires a connected account service.", "آن لائن پاس ورڈ کی بحالی کے لیے اکاؤنٹ سروس کا منسلک ہونا ضروری ہے۔"),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          if (hasProfile) {
            Text(currentAccount.ownerName.ifBlank { currentAccount.shopName }, style = MaterialTheme.typography.titleMedium)
            if (currentAccount.mobileNumber.isNotBlank()) Text(currentAccount.mobileNumber, style = MaterialTheme.typography.bodySmall)
            if (currentAccount.email.isNotBlank()) Text(currentAccount.email, style = MaterialTheme.typography.bodySmall)
          }
          OutlinedButton(onClick = onProfile, modifier = Modifier.fillMaxWidth()) {
            Text(if (hasProfile) t("Complete or view profile", "پروفائل مکمل کریں یا دیکھیں") else t("Create a profile", "نئی پروفائل بنائیں"))
          }
          TextButton(onClick = { recovery = true }, modifier = Modifier.fillMaxWidth()) {
            Text(t("Forgot password or need help?", "پاس ورڈ بھول گئے یا مدد چاہیے؟"))
          }
        }
      }
    },
    confirmButton = {
      if (!recovery && hasProfile) TextButton(onClick = onContinue, modifier = Modifier.testTag("auth_login_btn")) {
        Text(t("Sign in on this device", "اسی ڈیوائس پر سائن اِن کریں"))
      }
    },
    dismissButton = {
      TextButton(onClick = { if (recovery) recovery = false else onDismiss() }) {
        Text(if (recovery) t("Back", "واپس") else t("Close", "بند کریں"))
      }
    }
  )
}
