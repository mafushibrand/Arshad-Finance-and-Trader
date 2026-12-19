package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.model.AppLanguage
import com.example.data.model.AppMode
import com.example.ui.FinanceTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomNavBar(
  selectedTab: FinanceTab,
  onTabSelected: (FinanceTab) -> Unit,
  cartItemCount: Int = 0,
  appMode: AppMode = AppMode.BUSINESS_RETAIL,
  appLanguage: AppLanguage = AppLanguage.URDU,
  features: com.example.data.model.BusinessFeatures = com.example.data.model.BusinessFeatures(),
  modifier: Modifier = Modifier,
  onFeatureTour: (() -> Unit)? = null,
  onEditFeatureAds: (() -> Unit)? = null
) {
  val urdu = appLanguage == AppLanguage.URDU
  val personal = appMode == AppMode.PERSONAL_KHATA
  var sheet by rememberSaveable { mutableStateOf("") }
  NavigationBar(modifier = modifier, containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
    NavBarChoice(if (urdu) "خلاصہ" else "Home", Icons.Default.Home, selectedTab == FinanceTab.HOME, "nav_tab_home") {
      onTabSelected(FinanceTab.HOME)
    }
    if (!personal) {
      if (features.products || features.services) NavBarChoice(if (urdu) "کیٹلاگ" else "Catalog", Icons.Default.Inventory2,
        selectedTab == FinanceTab.STOCK || selectedTab == FinanceTab.SERVICES, "nav_catalog") { sheet = "catalog" }
      if (features.pos) NavigationBarItem(selected = selectedTab == FinanceTab.POS, onClick = { onTabSelected(FinanceTab.POS) },
        icon = { BadgedBox(badge = { if (cartItemCount > 0) Badge { Text(cartItemCount.toString()) } }) {
          Icon(Icons.Default.PointOfSale, if (urdu) "فروخت" else "POS")
        } }, label = { Text(if (urdu) "فروخت" else "POS") }, modifier = Modifier.testTag("nav_center_pos_fab"))
    } else {
      NavBarChoice(if (urdu) "اکاؤنٹس" else "Accounts", Icons.Default.AccountBalanceWallet,
        selectedTab == FinanceTab.ACCOUNTS, "nav_tab_accounts") { onTabSelected(FinanceTab.ACCOUNTS) }
    }
    if (features.khata) NavBarChoice(if (urdu) "کھاتہ" else "Khata", Icons.Default.ReceiptLong,
      selectedTab == FinanceTab.LEDGERS, "nav_tab_ledgers") { onTabSelected(FinanceTab.LEDGERS) }
    if (!personal && features.roznamcha) NavBarChoice(if (urdu) "روزنامچہ" else "Roznamcha", Icons.Default.MenuBook,
      selectedTab == FinanceTab.ROZNAMCHA, "nav_tab_roznamcha") { onTabSelected(FinanceTab.ROZNAMCHA) }
    NavBarChoice(if (urdu) "مزید" else "More", Icons.Default.MoreHoriz,
      selectedTab in listOf(FinanceTab.SETTINGS, FinanceTab.REPORTS, FinanceTab.PLANNER, FinanceTab.PURCHASES, FinanceTab.OPERATIONS, FinanceTab.HOME_SLIDERS, FinanceTab.THEME, FinanceTab.TRANSLATOR, FinanceTab.DOCUMENT_STUDIO, FinanceTab.BUSINESS_CARD_STUDIO, FinanceTab.DEVELOPER_CONSOLE) || (!personal && selectedTab == FinanceTab.ACCOUNTS),
      "nav_finance") { sheet = "finance" }
  }
  if (sheet.isNotEmpty()) {
    val isCatalog = sheet == "catalog"
    ModalBottomSheet(onDismissRequest = { sheet = "" },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
      Column(Modifier.fillMaxWidth().then(if (isCatalog) Modifier else Modifier.fillMaxHeight(.85f))
        .padding(horizontal = 24.dp, vertical = 12.dp)) {
        Text(if (sheet == "catalog") { if (urdu) "آپ کا کیٹلاگ" else "Your catalog" }
          else { if (urdu) "مزید کاروباری ٹولز" else "More tools" }, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().then(if (isCatalog) Modifier else Modifier.weight(1f))
          .verticalScroll(rememberScrollState()).testTag("more_tools_scroll")) {
        if (isCatalog) {
          if (features.products) MenuDestination("Products & stock", "پروڈکٹس اور اسٹاک", Icons.Default.Inventory2, FinanceTab.STOCK, "nav_tab_products", urdu) { sheet = ""; onTabSelected(FinanceTab.STOCK) }
          if (features.services) MenuDestination("Services", "سروسز", Icons.Default.Handyman, FinanceTab.SERVICES, "nav_tab_services", urdu) { sheet = ""; onTabSelected(FinanceTab.SERVICES) }
        } else {
          if (features.khata) MenuDestination("Sales & invoices", "فروخت اور بل", Icons.Default.ReceiptLong, FinanceTab.LEDGERS, "nav_finance_sales", urdu) { sheet = ""; onTabSelected(FinanceTab.LEDGERS) }
          if (features.purchases) MenuDestination("Purchases", "خریداری", Icons.Default.LocalShipping, FinanceTab.PURCHASES, "nav_purchases", urdu) { sheet = ""; onTabSelected(FinanceTab.PURCHASES) }
          MenuDestination("Cash & accounts", "کیش اور اکاؤنٹس", Icons.Default.AccountBalanceWallet, FinanceTab.ACCOUNTS, "nav_tab_accounts", urdu) { sheet = ""; onTabSelected(FinanceTab.ACCOUNTS) }
          if (features.reports) MenuDestination("Reports", "رپورٹس", Icons.Default.Insights, FinanceTab.REPORTS, "nav_reports", urdu) { sheet = ""; onTabSelected(FinanceTab.REPORTS) }
          MenuDestination("Bills, budgets & recurring", "بل، بجٹ اور بار بار ادائیگی", Icons.Default.EventRepeat, FinanceTab.PLANNER, "nav_planner", urdu) { sheet = ""; onTabSelected(FinanceTab.PLANNER) }
          MenuDestination("Business workspace", "کاروباری مرکز", Icons.Default.BusinessCenter, FinanceTab.OPERATIONS, "nav_operations", urdu) { sheet = ""; onTabSelected(FinanceTab.OPERATIONS) }
          if (features.roznamcha) MenuDestination("Roznamcha", "روزنامچہ", Icons.Default.MenuBook, FinanceTab.ROZNAMCHA, "nav_more_roznamcha", urdu) { sheet = ""; onTabSelected(FinanceTab.ROZNAMCHA) }
          MenuDestination("Settings", "سیٹنگز", Icons.Default.Settings, FinanceTab.SETTINGS, "nav_tab_settings", urdu) { sheet = ""; onTabSelected(FinanceTab.SETTINGS) }
          MenuDestination("App theme & colors", "ایپ تھیم اور رنگ", Icons.Default.Palette, FinanceTab.THEME, "nav_app_theme", urdu) { sheet = ""; onTabSelected(FinanceTab.THEME) }
          MenuDestination("Urdu / English translator", "اردو / انگریزی مترجم", Icons.Default.Translate, FinanceTab.TRANSLATOR, "nav_translator", urdu) { sheet = ""; onTabSelected(FinanceTab.TRANSLATOR) }
          if (onFeatureTour != null) MenuDestination("Replay feature tour", "ایپ کا تعارف دوبارہ دیکھیں",
            Icons.Default.ViewCarousel, FinanceTab.HOME, "nav_feature_tour", urdu) { sheet = ""; onFeatureTour() }
          if (onEditFeatureAds != null) MenuDestination("Edit feature tour ads", "تعارفی اشتہارات تبدیل کریں",
            Icons.Default.Edit, FinanceTab.HOME, "nav_feature_ads", urdu) { sheet = ""; onEditFeatureAds() }
          MenuDestination("Home banners & demo", "ہوم بینرز اور ڈیمو", Icons.Default.ViewCarousel, FinanceTab.HOME_SLIDERS, "nav_home_sliders", urdu) { sheet = ""; onTabSelected(FinanceTab.HOME_SLIDERS) }
          MenuDestination("Business Studio", "بزنس اسٹوڈیو", Icons.Default.ReceiptLong, FinanceTab.DOCUMENT_STUDIO, "nav_document_studio", urdu,
            studioTypesLabel(urdu)) { sheet = ""; onTabSelected(FinanceTab.DOCUMENT_STUDIO) }
          MenuDestination("Owner / Developer Console", "مالک / ڈیولپر کنسول", Icons.Default.AdminPanelSettings, FinanceTab.DEVELOPER_CONSOLE, "nav_developer_console", urdu) { sheet = ""; onTabSelected(FinanceTab.DEVELOPER_CONSOLE) }
        }
        Spacer(Modifier.height(24.dp))
        }
      }
    }
  }
}

@Composable
private fun RowScope.NavBarChoice(label: String, icon: ImageVector, selected: Boolean, tag: String, click: () -> Unit) {
  NavigationBarItem(selected = selected, onClick = click,
    icon = { Icon(icon, null) },
    label = { Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
      style = MaterialTheme.typography.labelSmall, fontSize = if (label.length >= 8) 10.sp else 11.sp) },
    modifier = Modifier.testTag(tag))
}

@Composable
private fun MenuDestination(en: String, ur: String, icon: ImageVector, tab: FinanceTab, tag: String, urdu: Boolean,
  subtitle: String = "", click: () -> Unit) {
  TextButton(onClick = click, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag)) {
    Icon(icon, null)
    Spacer(Modifier.width(14.dp))
    Column(Modifier.weight(1f)) {
      Text(if (urdu) ur else en)
      if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

internal fun studioTypesLabel(urdu: Boolean): String =
  if (urdu) "انوائس، کوٹیشن، بل، لیٹر ہیڈ اور بزنس کارڈ"
  else "Invoice, Quotation, Bills, Letterhead & Business Card"
