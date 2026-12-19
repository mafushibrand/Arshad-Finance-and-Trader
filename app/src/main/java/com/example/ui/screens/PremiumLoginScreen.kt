package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.business.AppBrand
import com.example.business.ClientProfileInput
import com.example.data.model.AppLanguage
import com.example.data.model.AppMode
import com.example.data.model.UserAccount
import com.example.ui.components.CustomerFeatureTour
import com.example.ui.dialogs.hasLocalIdentity
import com.example.ui.dialogs.rememberLocalAccountUnlock
import com.example.util.MultiIndustryCatalog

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
  onSaveClientProfile: ((ClientProfileInput) -> Boolean)? = null,
  onAppearance: (() -> Unit)? = null,
  onVerifiedSignIn: (() -> Unit)? = null,
  onCreateWorkspace: ((ClientProfileInput, AppMode, MultiIndustryCatalog.IndustryInfo?) -> Boolean)? = null
) {
  val urdu = appLanguage == AppLanguage.URDU
  fun label(en: String, ur: String) = if (urdu) ur else en
  val hasProfile = userAccount.hasLocalIdentity()
  var page by rememberSaveable { mutableStateOf("entry") }
  var message by rememberSaveable { mutableStateOf("") }
  var workspace by rememberSaveable { mutableStateOf(AppMode.BUSINESS_RETAIL) }
  var categoryId by rememberSaveable { mutableStateOf("") }
  val category = MultiIndustryCatalog.industries.firstOrNull { it.id == categoryId }
  fun goHome() {
    page = "entry"
    message = ""
    onCancelBusinessSetup()
  }
  LaunchedEffect(launchBusinessSetup) {
    if (launchBusinessSetup && !hasProfile) page = "tour"
  }
  val unlock = rememberLocalAccountUnlock(urdu, onVerifiedSignIn ?: {
    onLoginSuccess(userAccount.mobileNumber, userAccount.shopName, userAccount.ownerName, userAccount.cityRegion)
  }) { message = it }
  BackHandler(enabled = page != "entry") { goHome() }

  if (page == "tour") {
    CustomerFeatureTour(urdu, onClose = ::goHome, onFree = null, onPlans = onOpenPlans,
      onBusiness = { page = "registration" }, onLanguage = onToggleLanguage, onAppearance = onAppearance,
      businessLabel = label("Continue to registration", "رجسٹریشن کے لیے آگے بڑھیں"))
    return
  }
  if (page == "registration" && !hasProfile) {
    ClientProfileForm(userAccount, urdu, onSave = { profile ->
      when {
        onCreateWorkspace != null -> onCreateWorkspace(profile, workspace, category.takeUnless { workspace == AppMode.PERSONAL_KHATA })
        onSaveClientProfile != null -> onSaveClientProfile(profile)
        else -> {
          onLoginSuccess(profile.mobile.trim(), profile.shop.trim(), profile.name.trim(), profile.city.trim())
          true
        }
      }
    }, onCancel = ::goHome, onboarding = true, onAppearance = onAppearance, workspacePicker = {
      if (onCreateWorkspace != null) {
        Text(label("Choose your workspace", "ورک اسپیس منتخب کریں"), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth().testTag("registration_modes"), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(
            AppMode.BUSINESS_RETAIL to label("Shop", "دکان"),
            AppMode.SERVICE_BASED to label("Services", "خدمات"),
            AppMode.PERSONAL_KHATA to label("Khata", "کھاتہ")
          ).forEach { (mode, title) ->
            FilterChip(workspace == mode, { workspace = mode }, label = { Text(title) }, modifier = Modifier.weight(1f))
          }
        }
        if (workspace != AppMode.PERSONAL_KHATA) {
          WorkspaceCategory(category, urdu) { categoryId = it }
        }
      }
    })
    return
  }

  Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()
    .navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp).testTag("account_entry"),
    verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
      TextButton(onClick = onToggleLanguage) { Text(if (urdu) "English" else "اردو") }
      if (onAppearance != null) IconButton(onClick = onAppearance) {
        Icon(Icons.Default.Palette, label("Language and theme", "زبان اور تھیم"))
      }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
      .background(Brush.linearGradient(listOf(Color(0xFF0E473E), Color(0xFF202C50)))).padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Surface(color = Color.White.copy(alpha = .16f), shape = RoundedCornerShape(14.dp)) {
        Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
          Icon(Icons.Default.Storefront, null, tint = Color.White)
        }
      }
      Text(if (page == "recovery") label("Forgot password?", "پاس ورڈ بھول گئے؟")
        else label("Welcome to Arshad Finance", "ارشد فنانس میں خوش آمدید"),
        color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
      Text(AppBrand.name, color = Color(0xFFDBEAE5), style = MaterialTheme.typography.bodyMedium)
    }
    if (page == "recovery") {
      Text(label("Sign-in uses your Android screen lock. If you forgot that lock, use your phone manufacturer’s recovery instructions.",
        "سائن اِن کے لیے اینڈرائیڈ اسکرین لاک استعمال ہوتا ہے۔ لاک بھولنے پر فون بنانے والی کمپنی کی رہنمائی دیکھیں۔"))
      Text(label("An encrypted workspace backup can restore records using its backup password.",
        "محفوظ ورک اسپیس بیک اپ کو اس کے بیک اپ پاس ورڈ سے بحال کیا جا سکتا ہے۔"), style = MaterialTheme.typography.bodyMedium)
      OutlinedButton(onClick = ::goHome, modifier = Modifier.fillMaxWidth()) { Text(label("Back to account", "اکاؤنٹ پر واپس جائیں")) }
    } else {
      Button(onClick = {
        if (hasProfile) unlock()
        else message = label("There is no account on this phone. Choose Sign up to create one.",
          "اس فون پر اکاؤنٹ موجود نہیں۔ بنانے کے لیے نیا اکاؤنٹ منتخب کریں۔")
      }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("welcome_sign_in")) {
        Text(label("Sign in", "سائن اِن"))
      }
      OutlinedButton(onClick = {
        if (hasProfile) message = label("This phone already has an account. Sign in to open it.",
          "اس فون پر پہلے سے اکاؤنٹ موجود ہے۔ اسے کھولنے کے لیے سائن اِن کریں۔")
        else { message = ""; page = "tour" }
      }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("welcome_sign_up")) {
        Text(label("Sign up", "نیا اکاؤنٹ بنائیں"))
      }
      TextButton(onClick = { page = "recovery"; message = "" }, modifier = Modifier.fillMaxWidth().testTag("welcome_recovery")) {
        Text(label("Forgot password?", "پاس ورڈ بھول گئے؟"))
      }
      if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
      val alternatives = listOf(
        label("Free Personal Khata", "مفت ذاتی کھاتہ") to onUseFree,
        label("Plans & pricing", "پلان اور قیمتیں") to onOpenPlans,
        label("Developer sign-in", "ڈیولپر سائن اِن") to (onOpenDeveloperSignIn ?: onDeveloperSignIn)
      )
      alternatives.forEach { (title, action) ->
        if (action != null) TextButton(onClick = action, modifier = Modifier.fillMaxWidth()) { Text(title) }
      }
    }
  }
}

@Composable
private fun WorkspaceCategory(
  category: MultiIndustryCatalog.IndustryInfo?, urdu: Boolean, onChoose: (String) -> Unit
) {
  fun label(en: String, ur: String) = if (urdu) ur else en
  var expanded by rememberSaveable { mutableStateOf(false) }
  var query by rememberSaveable { mutableStateOf("") }
  OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
    Text(category?.let { label(it.name, it.urduName) } ?: label("Business category (optional)", "کاروبار کی قسم (اختیاری)"))
  }
  if (!expanded) return
  OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
    label = { Text(label("Find a business category", "کاروبار کی قسم تلاش کریں")) })
  val matches = MultiIndustryCatalog.industries.filter {
    it.name.contains(query.trim(), ignoreCase = true) || it.urduName.contains(query.trim())
  }.take(6)
  if (matches.isEmpty()) Text(label("No matching category", "کوئی متعلقہ قسم نہیں ملی"))
  matches.forEach { match ->
    TextButton(onClick = { onChoose(match.id); query = ""; expanded = false }) {
      Text(label(match.name, match.urduName))
    }
  }
}
