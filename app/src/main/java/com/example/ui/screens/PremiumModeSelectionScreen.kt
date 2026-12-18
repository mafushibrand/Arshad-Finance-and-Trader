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
import com.example.ui.components.SubscriptionAccessCard
import com.example.ui.*
import com.example.util.MultiIndustryCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
fun ModeSelectionScreen(
  currentMode: AppMode,
  appLanguage: AppLanguage,
  onModeSelected: (AppMode) -> Unit,
  modifier: Modifier = Modifier,
  subscriptionState: SubscriptionState = SubscriptionState(),
  onOpenPlans: () -> Unit = {},
  onCategorySelected: (MultiIndustryCatalog.IndustryInfo) -> Unit = {},
  onAppearance: (() -> Unit)? = null
) {
  val urdu = appLanguage == AppLanguage.URDU
  fun label(en: String, ur: String) = if (urdu) ur else en
  var selected by rememberSaveable { mutableStateOf(currentMode) }
  var categoryId by rememberSaveable { mutableStateOf("") }
  var choosingCategory by rememberSaveable { mutableStateOf(false) }
  var search by rememberSaveable { mutableStateOf("") }
  val category = MultiIndustryCatalog.industries.firstOrNull { it.id == categoryId }
  if (choosingCategory) {
    val matches = MultiIndustryCatalog.industries.filter {
      it.name.contains(search.trim(), ignoreCase = true) || it.urduName.contains(search.trim())
    }
    AlertDialog(
      onDismissRequest = { choosingCategory = false },
      title = { Text(label("Business category", "کاروبار کی قسم")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(label("Search categories", "قسم تلاش کریں")) })
          LazyColumn(Modifier.heightIn(max = 300.dp)) {
            items(matches, key = { it.id }) { item ->
              TextButton(onClick = { categoryId = item.id; choosingCategory = false }, modifier = Modifier.fillMaxWidth()) {
                Text(label(item.name, item.urduName), modifier = Modifier.fillMaxWidth())
              }
            }
            if (matches.isEmpty()) item { Text(label("No matching category", "کوئی متعلقہ قسم نہیں ملی")) }
          }
        }
      },
      confirmButton = { TextButton(onClick = { choosingCategory = false }) { Text(label("Done", "ہو گیا")) } }
    )
  }
  Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().padding(24.dp)) {
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      if (onAppearance != null) item {
        TextButton(onClick = onAppearance) { Text(label("Language & theme", "زبان اور تھیم")) }
      }
      item { Text(label("Choose your workspace", "اپنی ورک اسپیس منتخب کریں"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
      item { SubscriptionAccessCard(subscriptionState, appLanguage, onOpenPlans, Modifier.fillMaxWidth()) }
      item { ListTile(label("Shop / Retail", "دکان / ریٹیل"), label("Products, stock & POS billing", "سامان، اسٹاک اور بلنگ"), Icons.Default.Storefront, if (selected == AppMode.BUSINESS_RETAIL) "✓" else "", Mint, { selected = AppMode.BUSINESS_RETAIL }) }
      item { ListTile(label("Services", "سروسز"), label("Salon, repair, consulting and more", "سیلون، مرمت، مشاورت اور دیگر"), Icons.Default.Handyman, if (selected == AppMode.SERVICE_BASED) "✓" else "", Color(0xFFECE8FF), { selected = AppMode.SERVICE_BASED }) }
      item { ListTile(label("Personal Khata", "ذاتی کھاتہ"), label("Cash, expenses and customer balances", "کیش، اخراجات اور بقایا حساب"), Icons.Default.ReceiptLong, if (selected == AppMode.PERSONAL_KHATA) "✓" else "", Peach, { selected = AppMode.PERSONAL_KHATA }) }
      if (selected != AppMode.PERSONAL_KHATA) item {
        OutlinedButton(onClick = { search = ""; choosingCategory = true }, modifier = Modifier.fillMaxWidth()) {
          Text(category?.let { label(it.name, it.urduName) } ?: label("Choose category (optional)", "قسم منتخب کریں (اختیاری)"))
        }
      }
    }
    PremiumButton(label("Continue", "آگے بڑھیں"), {
      if (selected != AppMode.PERSONAL_KHATA) category?.let(onCategorySelected)
      onModeSelected(selected)
    })
  }
}
