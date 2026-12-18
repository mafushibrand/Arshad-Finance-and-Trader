package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.util.ReceiptFooter
import com.example.data.model.AppLanguage
import com.example.data.model.AppMode
import com.example.ui.FinanceUiState

@Composable
fun SettingsScreen(
  uiState: FinanceUiState,
  onOpenShopProfile: () -> Unit,
  onOpenShopAccounts: () -> Unit,
  onAddAccountClick: () -> Unit = {},
  onOpenIndustryCatalog: () -> Unit,
  onLoadDemoData: () -> Unit,
  onResetData: () -> Unit,
  onSwitchRole: () -> Unit = {},
  onOpenEmployeePermissions: () -> Unit = {},
  onOpenTrialActivation: () -> Unit = {},
  onToggleSimulateLock: () -> Unit = {},
  onSelectAppMode: (AppMode) -> Unit = {},
  onToggleLanguage: () -> Unit = {},
  onOpenPendingScreenshots: () -> Unit = {},
  onExportStock: () -> Unit = {},
  onImportStock: () -> Unit = {},
  onOpenAuthDialog: () -> Unit = {},
  onOpenClientProfile: (() -> Unit)? = null,
  onAppearance: (() -> Unit)? = null,
  onToggleFbrTaxMode: () -> Unit = {},
  onOpenFbrTaxReport: () -> Unit = {},
  onOpenModeSelection: () -> Unit = {},
  onLogout: () -> Unit = {},
  onSelectBusinessCategory: (com.example.ui.components.BusinessCategoryItem) -> Unit = {},
  onOpenBackup: () -> Unit = {},
  onOpenBusinessBuilder: () -> Unit = {},
  onOpenFeatureToggles: () -> Unit = {},
  onOpenAccounts: () -> Unit = onOpenShopAccounts,
  modifier: Modifier = Modifier
) {
  var section by rememberSaveable { mutableStateOf("") }
  val context = LocalContext.current
  val canEditFooter = uiState.userRole == com.example.data.model.UserRole.OWNER && !uiState.ownerAuthRequired
  var footer by remember { mutableStateOf(ReceiptFooter.load(context)) }
  var confirmReset by rememberSaveable { mutableStateOf(false) }
  fun w(en: String, ur: String) = uiState.word(en, ur)
  fun goBack() {
    section = when (section) { "details", "receipt-footer" -> ""; else -> "details" }
  }
  BackHandler(enabled = section.isNotEmpty(), onBack = ::goBack)

  val title = when (section) {
    "receipt-footer" -> w("Receipt footer", "رسید کا فوٹر")
    "details" -> w("Detailed settings", "تفصیلی ترتیبات")
    "tax" -> w("Tax & payment approvals", "ٹیکس اور ادائیگی کی منظوری")
    "stock" -> w("Inventory & data", "اسٹاک اور ڈیٹا")
    "access" -> w("Account & access", "اکاؤنٹ اور رسائی")
    else -> w("Settings", "ترتیبات")
  }
  val subtitle = when (section) {
    "receipt-footer" -> w("Name and contact printed on new receipts", "نئی رسیدوں پر درج نام اور رابطہ")
    "details" -> w("Tax, inventory, and account tools", "ٹیکس، اسٹاک اور اکاؤنٹ کے ٹولز")
    "tax" -> w("Sales tax and receipt approval", "سیلز ٹیکس اور رسیدوں کی منظوری")
    "stock" -> w("Catalog, imports, exports, and backups", "کیٹلاگ، درآمد، برآمد اور بیک اپ")
    "access" -> w("Workspace, staff, and sign-in", "ورک اسپیس، عملہ اور سائن اِن")
    else -> w("Business details and app preferences", "کاروباری تفصیل اور ایپ کی ترجیحات")
  }
  key(section) { PremiumPage(title, subtitle, Icons.Default.Settings,
    if (section == "receipt-footer") modifier.imePadding() else modifier) {
    if (section.isNotEmpty()) {
      item {
        TextButton(onClick = ::goBack) {
          Icon(Icons.Default.ArrowBack, null)
          Spacer(Modifier.width(8.dp))
          Text(w("Back", "واپس"))
        }
      }
    }
    when (section) {
      "receipt-footer" -> if (canEditFooter) item {
        ReceiptFooterEditor(footer, uiState.appLanguage, onSave = { name, contact ->
          footer = ReceiptFooter.save(context, name, contact)
          goBack()
        })
      }
      "" -> {
        item { SettingsSectionHeading(w("Business", "کاروبار")) }
        if (onOpenClientProfile != null) item { SettingsRow(w("Profile settings", "پروفائل کی ترتیبات"),
          w("Identity and workspace details", "شناخت اور ورک اسپیس کی تفصیل"), Icons.Default.Person, click = onOpenClientProfile) }
        item { SettingsRow(w("Business profile", "کاروبار کی تفصیل"), w("Logo, contacts and invoice branding", "لوگو، رابطہ اور بل کی برانڈنگ"), Icons.Default.Badge, click = onOpenShopProfile) }
        item { SettingsRow(w("Business Builder", "کاروباری سیٹ اپ"), w("Industry, currency and modules", "کاروبار، کرنسی اور فیچرز"), Icons.Default.Storefront, click = onOpenBusinessBuilder) }
        item { SettingsRow(w("Accounts & wallets", "اکاؤنٹس اور والٹس"), w("Balances, payments and transfers", "بیلنس، ادائیگیاں اور منتقلی"), Icons.Default.AccountBalanceWallet, click = onOpenAccounts) }
        item { SettingsSectionHeading(w("Preferences", "ترجیحات")) }
        if (canEditFooter) item {
          SettingsRow(w("Receipt footer", "رسید کا فوٹر"),
            w("Edit the name and contact shown below receipts", "رسید کے نیچے دکھایا جانے والا نام اور رابطہ تبدیل کریں"),
            Icons.Default.ReceiptLong, click = { section = "receipt-footer" })
        }
        item {
          if (onAppearance != null) SettingsRow(w("Language & theme", "زبان اور تھیم"),
            w("English, Urdu and app colors", "انگریزی، اردو اور ایپ کے رنگ"), Icons.Default.Language, click = onAppearance)
          else SettingsRow(w("Language", "زبان"), if (uiState.appLanguage == AppLanguage.URDU) "اردو" else "English",
            Icons.Default.Language, click = onToggleLanguage)
        }
        item { SettingsRow(w("Features", "فیچرز"), w("Choose the modules available to your business", "اپنے کاروبار کے لیے فیچرز منتخب کریں"), Icons.Default.ToggleOn, click = onOpenFeatureToggles) }
        item { SettingsRow(w("Detailed settings", "تفصیلی ترتیبات"), w("Tax, inventory, data and account access", "ٹیکس، اسٹاک، ڈیٹا اور اکاؤنٹ کی رسائی"), Icons.Default.Tune, click = { section = "details" }) }
      }
      "details" -> {
        item { SettingsRow(w("Tax & payment approvals", "ٹیکس اور ادائیگی کی منظوری"), w("Sales tax, statements and payment receipts", "سیلز ٹیکس، رپورٹیں اور ادائیگی کی رسیدیں"), Icons.Default.ReceiptLong, click = { section = "tax" }) }
        item { SettingsRow(w("Inventory & data", "اسٹاک اور ڈیٹا"), w("Catalog, import, export and backup", "کیٹلاگ، امپورٹ، ایکسپورٹ اور بیک اپ"), Icons.Default.Inventory, click = { section = "stock" }) }
        item { SettingsRow(w("Account & access", "اکاؤنٹ اور رسائی"), w("Staff, business mode and sign-in", "اسٹاف، کاروباری موڈ اور سائن اِن"), Icons.Default.AdminPanelSettings, click = { section = "access" }) }
        item { Text(w("App version", "ایپ ورژن") + " " + BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
      }
      "tax" -> {
        item {
          OutlinedCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              Column(Modifier.weight(1f)) {
                Text(w("Sales tax on POS", "پی او ایس پر سیلز ٹیکس"), style = MaterialTheme.typography.titleSmall)
                Text(w("Apply the rate set in your business profile", "کاروباری پروفائل میں مقررہ شرح لگائیں"), style = MaterialTheme.typography.bodySmall)
              }
              Switch(checked = uiState.isFbrTaxMode, onCheckedChange = { onToggleFbrTaxMode() })
            }
          }
        }
        item { SettingsRow(w("FBR tax statement", "ایف بی آر ٹیکس رپورٹ"), w("Review sales tax and product details", "سیلز ٹیکس اور مصنوعات کی تفصیل"), Icons.Default.ReceiptLong, click = onOpenFbrTaxReport) }
        if (uiState.features.onlinePayments) item {
          SettingsRow(w("Payment receipt approvals", "ادائیگی کی رسیدوں کی منظوری"),
            w("${uiState.pendingScreenshotInvoices.size} awaiting review", "${uiState.pendingScreenshotInvoices.size} منظوری کی منتظر"), Icons.Default.Image, click = onOpenPendingScreenshots)
        }
        item { SettingsRow(w("Customer payment details", "گاہکوں کے لیے ادائیگی کی معلومات"), w("Bank and wallet details shown on receipts", "رسیدوں پر دکھائی جانے والی بینک اور والٹ تفصیل"), Icons.Default.AccountBalance, click = onOpenShopAccounts) }
      }
      "stock" -> {
        item { SettingsSectionHeading(w("Inventory", "اسٹاک")) }
        item { SettingsRow(w("Industry catalog", "کاروباری کیٹلاگ"), w("Browse products for your industry", "اپنے کاروبار کی مصنوعات دیکھیں"), Icons.Default.Category, click = onOpenIndustryCatalog) }
        item { SettingsRow(w("Import stock", "اسٹاک امپورٹ"), w("Review an inventory file before importing", "امپورٹ سے پہلے فائل دیکھیں"), Icons.Default.FileUpload, click = onImportStock) }
        item { SettingsRow(w("Export stock", "اسٹاک ایکسپورٹ"), w("Save a copy of your inventory", "اپنے اسٹاک کی نقل محفوظ کریں"), Icons.Default.FileDownload, click = onExportStock) }
        item { SettingsSectionHeading(w("Local data", "لوکل ڈیٹا")) }
        item { SettingsRow(w("Backup & restore", "بیک اپ اور بحالی"), w("Create or restore an encrypted backup", "محفوظ بیک اپ بنائیں یا بحال کریں"), Icons.Default.Backup, click = onOpenBackup) }
        item { SettingsRow(w("Load demo data", "نمونہ ڈیٹا شامل کریں"), w("Add sample products and transactions", "نمونہ مصنوعات اور لین دین شامل کریں"), Icons.Default.Refresh, click = onLoadDemoData) }
        item { TextButton(onClick = { confirmReset = true }) { Text(w("Reset local data", "لوکل ڈیٹا حذف کریں"), color = MaterialTheme.colorScheme.error) } }
      }
      "access" -> {
        item { SettingsRow(w("Staff & permissions", "اسٹاف اور اختیارات"), w("Manage employee access", "ملازمین کی رسائی کا انتظام"), Icons.Default.AdminPanelSettings, click = onOpenEmployeePermissions) }
        item { SettingsRow(w("Switch role", "کردار تبدیل کریں"), "", Icons.Default.Person, click = onSwitchRole) }
        item { SettingsRow(w("Business mode", "کاروباری موڈ"), w("Retail, services or personal khata", "دکان، سروسز یا ذاتی کھاتہ"), Icons.Default.Storefront, click = onOpenModeSelection) }
        item { SettingsRow(w("Plans & access", "پلان اور رسائی"), "", Icons.Default.Lock, click = onOpenTrialActivation) }
        item { SettingsRow(w("Cloud account", "کلاؤڈ اکاؤنٹ"), "", Icons.Default.Cloud, click = onOpenAuthDialog) }
        item { OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text(w("Sign out", "لاگ آؤٹ")) } }
      }
    }
  } }

  if (confirmReset) AlertDialog(
    onDismissRequest = { confirmReset = false },
    title = { Text(w("Delete local business data?", "کاروبار کا لوکل ڈیٹا حذف کریں؟")) },
    text = { Text(w("This deletes local transactions, bills, accounts and inventory.", "اس عمل سے لوکل لین دین، بل، اکاؤنٹس اور اسٹاک حذف ہو جائیں گے۔")) },
    confirmButton = {
      TextButton(onClick = { confirmReset = false; onResetData() }) {
        Text(w("Delete data", "ڈیٹا حذف کریں"), color = MaterialTheme.colorScheme.error)
      }
    },
    dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(w("Cancel", "منسوخ")) } }
  )
}

@Composable
private fun SettingsSectionHeading(label: String) {
  Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
    modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun SettingsRow(title: String, subtitle: String, icon: ImageVector, click: () -> Unit) {
  Surface(
    modifier = Modifier.fillMaxWidth().clickable(onClick = click),
    color = MaterialTheme.colorScheme.surface,
    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
      verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Icon(Icons.Default.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun ReceiptFooterEditor(footer: ReceiptFooter, language: AppLanguage,
  onSave: (String, String) -> Unit) {
  fun label(en: String, ur: String) = if (language == AppLanguage.URDU) ur else en
  var name by rememberSaveable { mutableStateOf(footer.name) }
  var contact by rememberSaveable { mutableStateOf(footer.contact) }
  var error by rememberSaveable { mutableStateOf(false) }
  OutlinedCard(Modifier.fillMaxWidth()) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      OutlinedTextField(name, { if (it.length <= 90) name = it }, Modifier.fillMaxWidth().testTag("receipt_footer_name"),
        label = { Text(label("Name on receipt", "رسید پر نام")) }, singleLine = true)
      OutlinedTextField(contact, { if (it.length <= 50) contact = it }, Modifier.fillMaxWidth().testTag("receipt_footer_contact"),
        label = { Text(label("Contact (optional)", "رابطہ (اختیاری)")) }, singleLine = true)
      if (error) Text(label("Could not save the footer.", "فوٹر محفوظ نہیں ہو سکا۔"), color = MaterialTheme.colorScheme.error)
      Button(modifier = Modifier.fillMaxWidth(), enabled = name.isNotBlank(), onClick = {
        runCatching { onSave(name, contact) }.onFailure { error = true }
      }) { Text(label("Save footer", "فوٹر محفوظ کریں")) }
    }
  }
}
