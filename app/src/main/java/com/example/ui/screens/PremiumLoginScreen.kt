package com.example.ui.screens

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
import com.example.ui.components.CustomerFeaturePager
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
  onOpenOwnerQa: (() -> Unit)? = null
) {
  val urdu = appLanguage == AppLanguage.URDU
  fun label(en: String, ur: String) = if (urdu) ur else en
  var setup by rememberSaveable { mutableStateOf(false) }
  LaunchedEffect(launchBusinessSetup) { if (launchBusinessSetup) setup = true }
  fun cancelSetup() { setup = false; onCancelBusinessSetup() }
  BackHandler(enabled = setup) { cancelSetup() }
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
        Text(label("Arshad Finance and Digital Shop Solution", "ارشد فنانس اینڈ ڈیجیٹل شاپ سلوشن"),
          style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
      }
      if (!setup) {
        item { CustomerFeaturePager(urdu) }
        if (onOpenOwnerQa != null) item {
          Button(onClick = onOpenOwnerQa, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("welcome_open_owner_qa")) {
            Text(label("Open business testing workspace", "کاروباری ٹیسٹ ورک اسپیس کھولیں"))
          }
        }
        if (onUseFree != null) item {
          OutlinedButton(onClick = onUseFree, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("welcome_free_khata")) {
            Text(label("Continue with free Personal Khata", "مفت ذاتی کھاتہ استعمال کریں"))
          }
        }
        if (onOpenPlans != null) item {
          TextButton(onClick = onOpenPlans, modifier = Modifier.fillMaxWidth().testTag("welcome_customer_plans")) {
            Text(label("Compare plans and prices", "پلان اور قیمتوں کا موازنہ"))
          }
        }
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
    if (!setup && (userAccount.mobileNumber.isNotBlank() || userAccount.ownerName.isNotBlank())) {
      TextButton(onClick = { onLoginSuccess(mobile, shop, owner, city) }, modifier = Modifier.fillMaxWidth()) {
        Text(label("Open existing workspace", "موجودہ کاروبار کھولیں"))
      }
    }
    if (onDeveloperSignIn != null && !setup) {
      TextButton(onClick = onDeveloperSignIn, modifier = Modifier.fillMaxWidth().testTag("developer_sign_in")) {
        Text(label("Developer sign-in", "ڈیولپر سائن اِن"))
      }
    }
  }
}
