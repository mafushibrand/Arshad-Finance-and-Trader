package com.example.ui.dialogs

import android.app.Activity
import android.app.KeyguardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.UserAccount

internal fun UserAccount.hasLocalIdentity(): Boolean = identityLocked ||
  mobileNumber.isNotBlank() || email.isNotBlank()

@Composable
fun AuthDialog(
  currentAccount: UserAccount,
  appLanguage: AppLanguage = AppLanguage.URDU,
  onDismiss: () -> Unit,
  onContinue: () -> Unit,
  onSignUp: () -> Unit,
  onProfile: () -> Unit,
  onSignOut: () -> Unit
) {
  val urdu = appLanguage == AppLanguage.URDU
  fun t(en: String, ur: String) = if (urdu) ur else en
  var recovery by remember { mutableStateOf(false) }
  var message by remember { mutableStateOf("") }
  val hasProfile = currentAccount.hasLocalIdentity()
  val requestUnlock = rememberLocalAccountUnlock(urdu, onContinue) { message = it }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("auth_dialog"),
    title = { Text(when {
      recovery -> t("Forgot password?", "پاس ورڈ بھول گئے؟")
      currentAccount.isLoggedIn -> t("Account settings", "اکاؤنٹ کی ترتیبات")
      else -> t("Sign in or sign up", "سائن اِن یا نیا اکاؤنٹ")
    }) },
    text = {
      Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
          recovery -> Text(t(
            "This workspace uses your phone’s screen lock and has no separate app password. To recover a forgotten screen lock, follow your phone manufacturer’s recovery instructions. Your encrypted backup can restore your records using its own password.",
            "اس ورک اسپیس کے لیے فون کا اسکرین لاک استعمال ہوتا ہے۔ ایپ کا الگ پاس ورڈ نہیں ہے۔ اسکرین لاک بھولنے پر فون بنانے والی کمپنی کی رہنمائی دیکھیں۔ محفوظ بیک اپ کو اس کے اپنے پاس ورڈ سے بحال کریں۔"
          ))
          currentAccount.isLoggedIn -> {
            OutlinedButton(onClick = onProfile, modifier = Modifier.fillMaxWidth()) {
              Text(t("Profile settings", "پروفائل کی ترتیبات"))
            }
            if (hasProfile) TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
              Text(t("Sign out", "سائن آؤٹ"))
            }
          }
          hasProfile -> {
            Text(t("Sign in to the account saved on this device with your Android screen lock.",
              "اینڈرائیڈ اسکرین لاک سے اس فون پر محفوظ اکاؤنٹ میں سائن اِن کریں۔"))
            TextButton(onClick = { recovery = true; message = "" }, modifier = Modifier.fillMaxWidth()) {
              Text(t("Forgot password?", "پاس ورڈ بھول گئے؟"))
            }
          }
          else -> Text(t("Create a local account to use this workspace. A registered account can sign in again on the same device.",
            "یہ ورک اسپیس استعمال کرنے کے لیے اسی فون پر اکاؤنٹ بنائیں۔ اسی فون پر دوبارہ سائن اِن کر سکیں گے۔"))
        }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.error)
      }
    },
    confirmButton = {
      if (!recovery && !currentAccount.isLoggedIn) {
        if (hasProfile) TextButton(onClick = requestUnlock, modifier = Modifier.testTag("auth_login_btn")) {
          Text(t("Sign in", "سائن اِن"))
        } else TextButton(onClick = onSignUp, modifier = Modifier.testTag("auth_sign_up_btn")) {
          Text(t("Sign up", "نیا اکاؤنٹ بنائیں"))
        }
      }
    },
    dismissButton = {
      TextButton(onClick = { if (recovery) recovery = false else onDismiss() }) {
        Text(if (recovery) t("Back", "واپس") else t("Close", "بند کریں"))
      }
    }
  )
}

@Composable
internal fun rememberLocalAccountUnlock(urdu: Boolean, onVerified: () -> Unit, onMessage: (String) -> Unit): () -> Unit {
  val context = LocalContext.current
  fun t(en: String, ur: String) = if (urdu) ur else en
  val latestVerified by rememberUpdatedState(onVerified)
  val latestMessage by rememberUpdatedState(onMessage)
  val unlock = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
    if (it.resultCode == Activity.RESULT_OK) latestVerified()
    else latestMessage(t("Device verification was canceled.", "فون کی تصدیق منسوخ ہو گئی۔"))
  }
  @Suppress("DEPRECATION")
  return {
    val keyguard = context.getSystemService(KeyguardManager::class.java)
    val request = keyguard?.createConfirmDeviceCredentialIntent(
      t("Sign in to your workspace", "اپنے ورک اسپیس میں سائن اِن کریں"),
      t("Confirm your phone’s screen lock.", "فون کے اسکرین لاک کی تصدیق کریں۔")
    )
    if (request == null) latestMessage(t("Set an Android screen lock before signing in.",
      "سائن اِن سے پہلے اینڈرائیڈ اسکرین لاک لگائیں۔"))
    else {
      latestMessage("")
      unlock.launch(request)
    }
  }
}
