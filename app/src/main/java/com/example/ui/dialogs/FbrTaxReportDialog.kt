package com.example.ui.dialogs

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.Invoice
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ProductTaxEntry(
  val productName: String,
  val category: String,
  val quantitySold: Double,
  val unit: String,
  val totalSalesAmount: Double,
  val taxRatePercent: Double,
  val taxDeducted: Double
)

@Composable
fun FbrTaxReportDialog(
  invoices: List<Invoice>,
  shopName: String,
  ownerName: String,
  ntnNumber: String = "",
  fbrPosId: String = "",
  currencySymbol: String = "Rs",
  appLanguage: AppLanguage = AppLanguage.URDU,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val isUrdu = appLanguage == AppLanguage.URDU

  // Time boundaries for Daily, Weekly, Monthly, Yearly
  val now = System.currentTimeMillis()
  val calendar = Calendar.getInstance()

  // Start of today
  calendar.set(Calendar.HOUR_OF_DAY, 0)
  calendar.set(Calendar.MINUTE, 0)
  calendar.set(Calendar.SECOND, 0)
  calendar.set(Calendar.MILLISECOND, 0)
  val startOfToday = calendar.timeInMillis

  // Start of week (last 7 days)
  val startOfWeek = now - (7L * 24 * 60 * 60 * 1000L)

  // Start of current month
  calendar.set(Calendar.DAY_OF_MONTH, 1)
  val startOfMonth = calendar.timeInMillis

  // Start of current year
  calendar.set(Calendar.MONTH, Calendar.JANUARY)
  calendar.set(Calendar.DAY_OF_MONTH, 1)
  val startOfYear = calendar.timeInMillis

  // Compute Tax Deductions
  val dailyInvoices = invoices.filter { it.dateMillis >= startOfToday }
  val weeklyInvoices = invoices.filter { it.dateMillis >= startOfWeek }
  val monthlyInvoices = invoices.filter { it.dateMillis >= startOfMonth }
  val yearlyInvoices = invoices.filter { it.dateMillis >= startOfYear }

  fun computeTax(invList: List<Invoice>): Double = com.example.business.FbrTaxReportMath.totalRecordedTax(invList)

  val dailyTax = computeTax(dailyInvoices)
  val weeklyTax = computeTax(weeklyInvoices)
  val monthlyTax = computeTax(monthlyInvoices)
  val yearlyTax = computeTax(yearlyInvoices)
  val totalTaxCollected = computeTax(invoices)

  // Supplier input-tax credits are not reconciled by this report.
  val netTaxPayable = totalTaxCollected

  // Per-Product Tax Aggregation
  val productTaxList = remember(invoices) {
    val map = mutableMapOf<String, ProductTaxEntry>()
    for (inv in invoices) {
      val items = inv.parseItems()
      for (item in items) {
        val lineTax = com.example.business.FbrTaxReportMath.taxForItem(inv, item)
        val rate = if (item.total > 0.0) lineTax / item.total * 100.0 else 0.0
        val key = item.itemId?.takeIf { it > 0L }?.toString() ?: item.itemName
        val old = map[key]
        if (old == null) map[key] = ProductTaxEntry(item.itemName,item.category,item.quantity,item.unit,item.total,rate,lineTax)
        else {
          val sales = old.totalSalesAmount + item.total
          val tax = old.taxDeducted + lineTax
          map[key] = old.copy(quantitySold=old.quantitySold+item.quantity,totalSalesAmount=sales,
            taxRatePercent=if(sales>0.0) tax/sales*100.0 else 0.0,taxDeducted=tax)
        }
      }
    }
    map.values.toList().sortedByDescending { it.taxDeducted }
  }

  val displayDailyTax = dailyTax
  val displayWeeklyTax = weeklyTax
  val displayMonthlyTax = monthlyTax
  val displayYearlyTax = yearlyTax
  val displayPayable = totalTaxCollected

  fun shareStatement() {
    val dateFormat = SimpleDateFormat("dd-MMM-yyyy • hh:mm a", Locale.getDefault())
    val statementText = buildString {
      appendLine("================================================")
      appendLine("         FEDERAL BOARD OF REVENUE (FBR)")
      appendLine("     GOVERNMENT OF PAKISTAN - SALES TAX AUDIT")
      appendLine("================================================")
      appendLine("Shop Name   : ${shopName.ifBlank { "Arshad Finance & Traders" }}")
      appendLine("Taxpayer    : ${ownerName.ifBlank { "Muhammad Arshad" }}")
      if (ntnNumber.isNotBlank()) appendLine("NTN / STRN  : $ntnNumber")
      if (fbrPosId.isNotBlank()) appendLine("POS / Registration ID: $fbrPosId")
      appendLine("Generated On: ${dateFormat.format(Date())}")
      appendLine("------------------------------------------------")
      appendLine("PERIODICAL TAX DEDUCTIONS BREAKDOWN:")
      appendLine("• Daily Tax Deduction  (آج کا ٹیکس)  : $currencySymbol ${"%,.2f".format(displayDailyTax)}")
      appendLine("• Weekly Tax Deduction (ہفتہ وار ٹیکس) : $currencySymbol ${"%,.2f".format(displayWeeklyTax)}")
      appendLine("• Monthly Tax Deduction(ماہانہ ٹیکس)  : $currencySymbol ${"%,.2f".format(displayMonthlyTax)}")
      appendLine("• Yearly Tax Deduction (سالانہ ٹیکس)  : $currencySymbol ${"%,.2f".format(displayYearlyTax)}")
      appendLine("------------------------------------------------")
      appendLine("TAX PAYABLE AUDIT (کتنا ٹیکس پے کرنا ہے):")
      appendLine("• Recorded Sales Tax (all invoices): $currencySymbol ${"%,.2f".format(displayPayable)}")
      appendLine("• Input tax credits: Not included (supplier tax records are not reconciled here)")
      appendLine("------------------------------------------------")
      appendLine("PRODUCT-BY-PRODUCT TAX DEDUCTION BREAKDOWN:")
      productTaxList.take(15).forEachIndexed { idx, p ->
        appendLine("${idx + 1}. ${p.productName} (${p.quantitySold} ${p.unit})")
        appendLine("   Sale: $currencySymbol ${"%,.2f".format(p.totalSalesAmount)} | Recorded tax: $currencySymbol ${"%,.2f".format(p.taxDeducted)}")
      }
      appendLine("================================================")
      appendLine("Internal summary of saved invoices; not an FBR-issued filing or verification.")
      appendLine("================================================")
    }

    try {
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "FBR Tax Statement - $shopName")
        putExtra(Intent.EXTRA_TEXT, statementText)
      }
      context.startActivity(Intent.createChooser(intent, "Download / Share FBR Statement"))
    } catch (e: Exception) {
      Toast.makeText(context, "Error sharing statement: ${e.message}", Toast.LENGTH_SHORT).show()
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .clip(RoundedCornerShape(24.dp))
        .testTag("fbr_tax_report_dialog"),
      colors = CardDefaults.cardColors(containerColor = Color.White),
      elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp)
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
              modifier = Modifier.size(46.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text("🏛️", fontSize = 24.sp)
              }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = if (isUrdu) "ایف بی آر سیلز ٹیکس اسٹیٹمنٹ" else "FBR Sales Tax & Deduction Statement",
                  fontSize = 15.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(6.dp))
                Spacer(modifier = Modifier.width(2.dp))
              }
              Text(
                text = listOf(ntnNumber.takeIf { it.isNotBlank() }?.let { "NTN: $it" }, fbrPosId.takeIf { it.isNotBlank() }?.let { "POS: $it" }).filterNotNull().joinToString(" • ").ifBlank { if (isUrdu) "محفوظ شدہ بلوں کے اصل ٹیکس کا خلاصہ" else "Saved invoice tax summary" },
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }

          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
          modifier = Modifier
            .weight(1f, fill = false)
            .fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          // 1. Periodical Tax Deductions 4-Grid
          item {
            Text(
              text = if (isUrdu) "📊 ٹیکس کٹوتی کا خلاصہ (Daily, Weekly, Monthly, Yearly):" else "📊 Tax Deductions Overview:",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              // Daily
              TaxMetricBox(
                title = if (isUrdu) "روزانہ کٹوتی (Daily)" else "Daily Tax",
                amount = "$currencySymbol ${"%,.0f".format(displayDailyTax)}",
                badge = if (isUrdu) "آج" else "Today",
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
              )
              // Weekly
              TaxMetricBox(
                title = if (isUrdu) "ہفتہ وار (Weekly)" else "Weekly Tax",
                amount = "$currencySymbol ${"%,.0f".format(displayWeeklyTax)}",
                badge = if (isUrdu) "7 دن" else "7 Days",
                color = Color(0xFF7C3AED),
                modifier = Modifier.weight(1f)
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              // Monthly
              TaxMetricBox(
                title = if (isUrdu) "ماہانہ کٹوتی (Monthly)" else "Monthly Tax",
                amount = "$currencySymbol ${"%,.0f".format(displayMonthlyTax)}",
                badge = if (isUrdu) "موجودہ مہینہ" else "This Month",
                color = Color(0xFF059669),
                modifier = Modifier.weight(1f)
              )
              // Yearly
              TaxMetricBox(
                title = if (isUrdu) "سالانہ کٹوتی (Yearly)" else "Yearly Tax",
                amount = "$currencySymbol ${"%,.0f".format(displayYearlyTax)}",
                badge = if (isUrdu) "مالی سال" else "Fiscal Year",
                color = Color(0xFFD97706),
                modifier = Modifier.weight(1f)
              )
            }
          }

          // 2. Net Tax to Pay Highlight Card
          item {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column {
                    Text(
                      text = if (isUrdu) "محفوظ شدہ سیلز ٹیکس (ان پٹ کریڈٹ سے پہلے):" else "Recorded Sales Tax (before input credits):",
                      fontSize = 11.5.sp,
                      color = Color(0xFF94A3B8),
                      fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = "$currencySymbol ${"%,.2f".format(displayPayable)}",
                      fontSize = 22.sp,
                      fontWeight = FontWeight.ExtraBold,
                      color = Color(0xFF34D399)
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.2f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981))
                  ) {
                    Text(
                      text = if (isUrdu) "ریکارڈ شدہ" else "Recorded",
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      color = Color(0xFF34D399),
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = if (isUrdu)
                    "یہ رقم محفوظ شدہ سیلز بلوں سے لی گئی ہے۔ سپلائر کے ان پٹ ٹیکس کریڈٹ شامل نہیں؛ فائلنگ سے پہلے ریکارڈ ملائیں۔"
                  else
                    "Calculated from saved sales invoices only. Supplier input-tax credits are not included; reconcile records before filing.",
                  fontSize = 10.5.sp,
                  color = Color(0xFF94A3B8),
                  lineHeight = 14.sp
                )
              }
            }
          }

          // 3. Per-Product Tax Deduction Breakdown
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = if (isUrdu) "🏷️ ہر پروڈکٹ پر ٹیکس کٹوتی کی تفصیل:" else "🏷️ Per-Product Tax Deductions:",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = if (isUrdu) "محفوظ شدہ ٹیکس" else "Saved tax",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }

          if (productTaxList.isEmpty()) item {
            Text(if (isUrdu) "ابھی کسی محفوظ شدہ فروخت میں ٹیکس درج نہیں" else "No product tax recorded on saved sales yet",
              color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
          }
          items(productTaxList) { p ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.background,
              border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = p.productName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = "${p.category} • ${p.quantitySold} ${p.unit} فروخت • کل: $currencySymbol ${"%,.0f".format(p.totalSalesAmount)}",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = "+$currencySymbol ${"%,.1f".format(p.taxDeducted)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFDC2626)
                  )
                  Text(
                    text = if (isUrdu) "${"%.2f".format(p.taxRatePercent)}% محفوظ شدہ ٹیکس" else "${"%.2f".format(p.taxRatePercent)}% recorded tax",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Action Buttons: Share & Download Statement
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
          ) {
            Text(if (isUrdu) "بند کریں" else "Close", fontWeight = FontWeight.SemiBold)
          }

          Button(
            onClick = { shareStatement() },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
              .weight(1.5f)
              .height(48.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (isUrdu) "اسٹیٹمنٹ ڈاؤنلوڈ کریں 📄" else "Download Statement 📄",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TaxMetricBox(
  title: String,
  amount: String,
  badge: String,
  color: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = color.copy(alpha = 0.08f),
    border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.25f)),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = title,
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(shape = RoundedCornerShape(4.dp), color = color) {
          Text(
            text = badge,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
          )
        }
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = amount,
        fontSize = 15.sp,
        fontWeight = FontWeight.ExtraBold,
        color = color
      )
    }
  }
}
