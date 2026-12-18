package com.example.ui.screens

import com.example.business.AppBrand
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.*
import com.example.ui.components.CustomerFeatureTour
import com.example.ui.dialogs.hasLocalIdentity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
fun LoginScreen(
  userAccount: UserAccount,
  appLanguage: AppLanguage,
  onToggleLanguage: () -> Unit,
  onLoginSuccess: (mobile: String, shopName: String, ownerName: String, city: String) -> Unit,
  modifier: Modifier = Modifier,
  launchBusinessSetup: Boolean = false,
  onCancelBusinessSetup: () -> Unit = {},
  onUseFree: (() -> Unit)? = null,
  onOpenPlans: (() -> Unit)? = null,
  onDeveloperSignIn: (() -> Unit)? = null,
  onOpenDeveloperSignIn: (() -> Unit)? = null,
  onOpenAccount: (() -> Unit)? = null,
  onSaveClientProfile: ((com.example.business.ClientProfileInput) -> Boolean)? = null,
  onAppearance: (() -> Unit)? = null
) {
  val urdu = appLanguage == AppLanguage.URDU
  fun label(en: String, ur: String) = if (urdu) ur else en
  var setup by rememberSaveable { mutableStateOf(false) }
  val hasProfile = userAccount.hasLocalIdentity()
  LaunchedEffect(launchBusinessSetup) { if (launchBusinessSetup && !hasProfile) setup = true }
  fun cancelSetup() { setup = false; onCancelBusinessSetup() }
  BackHandler(enabled = setup) { cancelSetup() }
  if (!setup || hasProfile) {
    CustomerFeatureTour(
      urdu, onClose = null, onFree = onUseFree, onPlans = onOpenPlans,
      onBusiness = { if (hasProfile) onOpenAccount?.invoke() else setup = true }, onVerifyDeveloper = onOpenDeveloperSignIn,
      onDeveloperSignIn = onDeveloperSignIn, onLanguage = onToggleLanguage, onAccount = onOpenAccount, onAppearance = onAppearance,
      accountLabel = if (hasProfile) label("Sign in", "سائن اِن") else label("Sign in / Sign up", "سائن اِن / نیا اکاؤنٹ")
    )
    return
  }
  if (onSaveClientProfile != null) {
    ClientProfileForm(userAccount, urdu, onSaveClientProfile, ::cancelSetup, onboarding = true, onAppearance = onAppearance)
    return
  }
  var mobile by rememberSaveable { mutableStateOf(userAccount.mobileNumber) }
  var shop by rememberSaveable { mutableStateOf(userAccount.shopName) }
  var owner by rememberSaveable { mutableStateOf(userAccount.ownerName) }
  var city by rememberSaveable { mutableStateOf(userAccount.cityRegion) }
  Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      if (setup) TextButton(onClick = ::cancelSetup) { Text(label("Back", "واپس")) }
      else Spacer(Modifier.weight(1f))
      TextButton(onClick = onToggleLanguage) {
        Icon(Icons.Default.Language, null)
        Spacer(Modifier.width(8.dp))
        Text(if (urdu) "English" else "اردو")
      }
    }
    LazyColumn(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
      item {
        Text(AppBrand.name,
          style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
      }
      if (setup) {
        item { OutlinedTextField(shop, { shop = it }, label = { Text(label("Business name", "کاروبار کا نام")) }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(owner, { owner = it }, label = { Text(label("Owner name", "مالک کا نام")) }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(mobile, { mobile = it }, label = { Text(label("Mobile number", "موبائل نمبر")) }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(city, { city = it }, label = { Text(label("City / country", "شہر / ملک")) }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
      }
      item { Text(label("Your workspace is saved on this device.", "آپ کا کاروباری ریکارڈ اس ڈیوائس پر محفوظ ہوتا ہے۔"), style = MaterialTheme.typography.bodySmall) }
    }
    PremiumButton(if (setup) label("Create my workspace", "اپنا کاروبار بنائیں") else label("Set up my business", "اپنا کاروبار شروع کریں"), {
      if (!setup) setup = true else if (shop.isNotBlank()) onLoginSuccess(mobile.trim(), shop.trim(), owner.trim(), city.trim())
    }, enabled = !setup || shop.isNotBlank())
  }
}
