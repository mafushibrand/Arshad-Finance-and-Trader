package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun VerifiedDeveloperTools(
  urdu: Boolean, unlocked: Boolean, onBack: () -> Unit, onVerify: () -> Unit,
  onBusiness: () -> Unit, onEditAds: () -> Unit, onRecovery: () -> Unit, onEndSession: () -> Unit,
  localDeveloper: Boolean = false
) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  BackHandler(onBack = onBack)
  Surface(Modifier.fillMaxSize()) {
    Column(Modifier.statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Text(w("Developer tools", "ڈیولپر ٹولز"), style = MaterialTheme.typography.headlineMedium)
      Button(onClick = if (unlocked) onBusiness else onVerify, modifier = Modifier.fillMaxWidth()) {
        Text(if (unlocked) w("Open business workspace", "کاروباری ورک اسپیس کھولیں")
          else if (localDeveloper) w("Enter local Developer PIN", "مقامی ڈیولپر PIN درج کریں")
          else w("Developer sign-in with Google", "Google سے ڈیولپر سائن اِن"))
      }
      if (unlocked) OutlinedButton(onClick = onEditAds, modifier = Modifier.fillMaxWidth()) {
        Text(w("Edit feature tour ads", "تعارفی اشتہارات تبدیل کریں"))
      }
      OutlinedButton(onClick = onRecovery, modifier = Modifier.fillMaxWidth()) {
        Text(w("Workspace records and backup", "موجودہ ریکارڈ اور بیک اپ"))
      }
      if (unlocked) OutlinedButton(onClick = onEndSession, modifier = Modifier.fillMaxWidth()) {
        Text(w("End developer session", "ڈیولپر سیشن ختم کریں"))
      }
      TextButton(onClick = onBack) { Text(w("Back", "واپس")) }
    }
  }
}
