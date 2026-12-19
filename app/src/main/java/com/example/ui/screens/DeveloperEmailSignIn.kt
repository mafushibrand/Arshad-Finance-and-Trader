package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.business.DeveloperEmailAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun DeveloperEmailSignIn(
  urdu: Boolean,
  onClose: () -> Unit,
  onVerifiedSignIn: suspend (Context) -> Unit,
  configured: Boolean = DeveloperEmailAuth.configured
) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var busy by remember { mutableStateOf(false) }
  var message by remember { mutableStateOf("") }
  BackHandler(onBack = onClose)
  Surface(Modifier.fillMaxSize()) {
    Column(Modifier.statusBarsPadding().navigationBarsPadding().padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Text(w("Developer sign-in", "ڈیولپر سائن اِن"), style = MaterialTheme.typography.headlineMedium)
      Text(w("Choose an approved Google account to open the developer workspace.",
        "ڈیولپر ورک اسپیس کھولنے کے لیے منظور شدہ Google اکاؤنٹ منتخب کریں۔"))
      if (!configured) Text(w("Developer email verification is awaiting setup.",
        "ڈیولپر ای میل کی تصدیق کا سیٹ اپ باقی ہے۔"))
      Button(onClick = {
        scope.launch {
          busy = true
          message = ""
          try {
            onVerifiedSignIn(context)
          } catch (error: CancellationException) {
            throw error
          } catch (_: GetCredentialCancellationException) {
            message = w("Google sign-in was cancelled.", "Google سائن اِن منسوخ کر دیا گیا۔")
          } catch (_: DeveloperEmailAuth.Denied) {
            message = w("This Google account could not be verified for developer access.",
              "اس Google اکاؤنٹ کی ڈیولپر رسائی کے لیے تصدیق نہیں ہو سکی۔")
          } catch (_: Exception) {
            message = w("Verification is unavailable. Check your connection and try again.",
              "تصدیق دستیاب نہیں۔ اپنا انٹرنیٹ چیک کر کے دوبارہ کوشش کریں۔")
          } finally {
            busy = false
          }
        }
      }, enabled = configured && !busy, modifier = Modifier.fillMaxWidth().testTag("developer_google_sign_in")) {
        Text(w("Sign in with Google", "Google سے سائن اِن کریں"))
      }
      if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
      if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.error)
      TextButton(onClick = onClose) { Text(w("Back", "واپس")) }
    }
  }
}
