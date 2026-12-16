package com.example.ui.components

import androidx.compose.foundation.layout.*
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
      val colors = MaterialTheme.colorScheme
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = if (slide.free) colors.tertiaryContainer else colors.primaryContainer)
      ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 187.dp).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(slide.icon, null, Modifier.size(28.dp))
            Text(if (slide.free) { if (urdu) "ہمیشہ مفت" else "Always free" }
              else { if (urdu) "بزنس پلان" else "Business plan" }, style = MaterialTheme.typography.labelLarge)
          }
          Text(if (urdu) slide.urduTitle else slide.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          Text(if (urdu) slide.urduDescription else slide.description, style = MaterialTheme.typography.bodyMedium)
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
