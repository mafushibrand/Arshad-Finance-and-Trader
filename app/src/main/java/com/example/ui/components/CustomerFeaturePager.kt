package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class FeatureSlide(
  val title: String, val urduTitle: String, val description: String, val urduDescription: String,
  val icon: ImageVector, val free: Boolean = false
)

private val slides = listOf(
  FeatureSlide("Personal Khata", "ذاتی کھاتہ", "Track money given and received, balances and receipts.",
    "دی گئی اور وصول کی گئی رقم، بقایا اور رسیدیں سنبھالیں۔", Icons.Default.MenuBook, free = true),
  FeatureSlide("Sales and stock", "فروخت اور اسٹاک", "Bill products or services, track inventory and record payments.",
    "سامان یا خدمات کے بل بنائیں، اسٹاک دیکھیں اور ادائیگیاں درج کریں۔", Icons.Default.PointOfSale),
  FeatureSlide("Khata and Roznamcha", "کھاتہ اور روزنامچہ", "Maintain customer and supplier balances, daily cash and expenses.",
    "گاہک اور سپلائر کے بقایا، روزانہ کیش اور اخراجات درج کریں۔", Icons.Default.AccountBalanceWallet),
  FeatureSlide("Reports and Business Studio", "رپورٹس اور بزنس اسٹوڈیو", "Review business results. Design invoices, quotations, bills, letterheads and cards.",
    "کاروباری رپورٹیں دیکھیں۔ انوائس، کوٹیشن، بل، لیٹر ہیڈ اور کارڈ بنائیں۔", Icons.Default.Description)
)

@Composable
internal fun CustomerFeaturePager(urdu: Boolean) {
  val pager = rememberPagerState(pageCount = { slides.size })
  val scope = rememberCoroutineScope()
  Column(Modifier.fillMaxWidth().testTag("customer_features"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    HorizontalPager(state = pager, verticalAlignment = Alignment.Top, pageSpacing = 12.dp) { index ->
      val slide = slides[index]
      val night = Color(0xFF172942)
      val accent = if (slide.free) Color(0xFF157166) else Color(0xFF4B3B78)
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = night, contentColor = Color.White)
      ) {
        Column(
          Modifier.fillMaxWidth().heightIn(min = 242.dp).background(Brush.linearGradient(listOf(night, accent))).padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = Color.White.copy(alpha = .16f), shape = RoundedCornerShape(16.dp)) {
              Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(slide.icon, null, Modifier.size(26.dp), tint = Color.White)
              }
            }
            Text(if (slide.free) { if (urdu) "ہمیشہ مفت" else "Always free" }
              else { if (urdu) "بزنس پلان" else "Business plan" }, style = MaterialTheme.typography.labelLarge)
          }
          Text(if (urdu) slide.urduTitle else slide.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          Text(if (urdu) slide.urduDescription else slide.description,
            style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = .90f))
        }
      }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      TextButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
        enabled = pager.currentPage > 0) { Text(if (urdu) "پچھلا" else "Previous") }
      Text("${pager.currentPage + 1} / ${slides.size}", style = MaterialTheme.typography.labelMedium)
      TextButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
        enabled = pager.currentPage < slides.lastIndex) { Text(if (urdu) "اگلا" else "Next") }
    }
  }
}

@Composable
internal fun CustomerFeatureTour(
  urdu: Boolean, onClose: () -> Unit, onFree: () -> Unit, onPlans: () -> Unit
) {
  BackHandler(onBack = onClose)
  Column(
    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
      .statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp).testTag("feature_tour_screen")
  ) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onClose) {
        Icon(Icons.Default.Close, if (urdu) "بند کریں" else "Close tour")
      }
      Text(if (urdu) "ارشد فنانس" else "Arshad Finance",
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Text(if (urdu) "اپنی ایپ کو جانیں" else "Explore your workspace",
        style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
      CustomerFeaturePager(urdu)
      TextButton(onClick = onPlans, modifier = Modifier.fillMaxWidth()) {
        Text(if (urdu) "پلان اور قیمتیں دیکھیں" else "Compare plans and prices")
      }
    }
    Button(onClick = onFree, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("tour_open_free_khata")) {
      Text(if (urdu) "مفت ذاتی کھاتہ کھولیں" else "Open free Personal Khata")
    }
    Spacer(Modifier.height(16.dp))
  }
}
