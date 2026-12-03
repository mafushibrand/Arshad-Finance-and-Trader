
from pathlib import Path
import sys
root=Path(sys.argv[1])

def write(rel, text):
    (root/rel).write_text(text, encoding="utf-8")

# FBR report: only amounts saved on real invoices; no fabricated examples or credits.
p=root/"app/src/main/java/com/example/ui/dialogs/FbrTaxReportDialog.kt"
s=p.read_text(encoding="utf-8")
s=s.replace('  ownerName: String,\n  currencySymbol: String = "Rs",','  ownerName: String,\n  ntnNumber: String = "",\n  fbrPosId: String = "",\n  currencySymbol: String = "Rs",',1)
old='''  fun computeTax(invList: List<Invoice>): Double {
    return invList.sumOf { inv ->
      if (inv.taxAmount > 0) inv.taxAmount else inv.subtotal * 0.18
    }
  }'''
new='''  fun computeTax(invList: List<Invoice>): Double =
    invList.sumOf { inv -> inv.taxAmount.takeIf { it.isFinite() && it > 0.0 } ?: 0.0 }'''
if old not in s and new not in s: raise SystemExit("FBR computeTax anchor missing")
s=s.replace(old,new,1)
credit_old = '''  val estimatedInputTax = totalTaxCollected * 0.35
  val netTaxPayable = (totalTaxCollected - estimatedInputTax).coerceAtLeast(0.0)'''
credit_new = '''  val netTaxPayable = totalTaxCollected'''
if credit_old in s: s = s.replace(credit_old, credit_new, 1)
elif credit_new not in s: raise SystemExit("FBR input credit calculation anchor missing")
start=s.index("  val productTaxList = remember(invoices) {")
end=s.index("  val displayDailyTax",start)
s=s[:start]+'''  val productTaxList = remember(invoices) {
    val map = mutableMapOf<String, ProductTaxEntry>()
    for (inv in invoices) {
      val items = inv.parseItems()
      val savedTax = inv.taxAmount.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
      val base = inv.subtotal.takeIf { it > 0.0 } ?: items.sumOf { it.total }
      for (item in items) {
        val lineTax = if (base > 0.0 && item.total > 0.0) savedTax * item.total / base else 0.0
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
''' + s[end:]
# The replacement above consumes the original display values up to shareStatement.
start=s.index("  val displayDailyTax")
end=s.index("\n  fun shareStatement()",start)
s=s[:start]+'''  val displayDailyTax = dailyTax
  val displayWeeklyTax = weeklyTax
  val displayMonthlyTax = monthlyTax
  val displayYearlyTax = yearlyTax
  val displayPayable = totalTaxCollected
''' + s[end:]
s=s.replace('''      appendLine("NTN / STRN  : NTN-892341-PK")
      appendLine("POS ID      : POS-98421 (Tier-1 Retailer)")''','''      if (ntnNumber.isNotBlank()) appendLine("NTN / STRN  : $ntnNumber")
      if (fbrPosId.isNotBlank()) appendLine("POS / Registration ID: $fbrPosId")''',1)
s=s.replace('''      appendLine("• Total Sales Tax Collected   : $currencySymbol ${"%,.2f".format(displayMonthlyTax)}")
      appendLine("• Less Input Tax Credit (35%) : $currencySymbol ${"%,.2f".format(displayMonthlyTax * 0.35)}")
      appendLine(">>> NET SALES TAX PAYABLE TO FBR: $currencySymbol ${"%,.2f".format(displayPayable)} <<<")''','''      appendLine("• Recorded Sales Tax (all invoices): $currencySymbol ${"%,.2f".format(displayPayable)}")
      appendLine("• Input tax credits: Not included (supplier tax records are not reconciled here)")''',1)
s=s.replace('''        appendLine("   Sale: $currencySymbol ${"%,.0f".format(p.totalSalesAmount)} | GST 18%: $currencySymbol ${"%,.2f".format(p.taxDeducted)}")''','''        appendLine("   Sale: $currencySymbol ${"%,.2f".format(p.totalSalesAmount)} | Recorded tax: $currencySymbol ${"%,.2f".format(p.taxDeducted)}")''',1)
s=s.replace('''      appendLine("FBR QR / Verification Code: FBR-STMT-2026-98421")
      appendLine("Digital Audit Status      : COMPLIANT & VERIFIED")''','''      appendLine("Internal summary of saved invoices; not an FBR-issued filing or verification.")''',1)
s=s.replace('''                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))''','''                Spacer(modifier = Modifier.width(2.dp))''',1)
s=s.replace('''                text = "NTN: 892341-PK • POS-98421 Tier-1",''','''                text = listOf(ntnNumber.takeIf { it.isNotBlank() }?.let { "NTN: $it" }, fbrPosId.takeIf { it.isNotBlank() }?.let { "POS: $it" }).filterNotNull().joinToString(" • ").ifBlank { if (isUrdu) "محفوظ شدہ بلوں کے اصل ٹیکس کا خلاصہ" else "Saved invoice tax summary" },''',1)
s=s.replace('''text = if (isUrdu) "دکان کے ذمہ قابل ادا ٹیکس (Net Tax to Pay):" else "Net Tax Payable to FBR:",''','''text = if (isUrdu) "محفوظ شدہ سیلز ٹیکس (ان پٹ کریڈٹ سے پہلے):" else "Recorded Sales Tax (before input credits):",''',1)
s=s.replace('''text = if (isUrdu) "ٹیکس ادائیگیاں کلیئر" else "Compliant",''','''text = if (isUrdu) "ریکارڈ شدہ" else "Recorded",''',1)
s=s.replace('''                  text = if (isUrdu)
                    "فارمولا: کل سیلز ٹیکس کٹوتی منہا 35% ان پٹ کریڈٹ۔ یہ رقم آپ کے FBR چالان فارم کے مطابق ہے۔"
                  else
                    "Formula: Output Sales Tax minus 35% Input Tax Adjustment. Ready for monthly e-filing.",''','''                  text = if (isUrdu)
                    "یہ رقم محفوظ شدہ سیلز بلوں سے لی گئی ہے۔ سپلائر کے ان پٹ ٹیکس کریڈٹ شامل نہیں؛ فائلنگ سے پہلے ریکارڈ ملائیں۔"
                  else
                    "Calculated from saved sales invoices only. Supplier input-tax credits are not included; reconcile records before filing.",''',1)
s=s.replace('''text = "GST: 18%",''','''text = if (isUrdu) "محفوظ شدہ ٹیکس" else "Saved tax",''',1)
s=s.replace('''text = if (isUrdu) "18% ٹیکس کٹوتی" else "18% GST Deducted",''','''text = if (isUrdu) "${"%.2f".format(p.taxRatePercent)}% محفوظ شدہ ٹیکس" else "${"%.2f".format(p.taxRatePercent)}% recorded tax",''',1)
s=s.replace('''          items(productTaxList) { p ->''','''          if (productTaxList.isEmpty()) item {
            Text(if (isUrdu) "ابھی کسی محفوظ شدہ فروخت میں ٹیکس درج نہیں" else "No product tax recorded on saved sales yet",
              color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
          }
          items(productTaxList) { p ->''',1)
if "1250.0" in s or "NTN-892341-PK" in s or "FBR-STMT-2026" in s or "0.35" in s:
    raise SystemExit("FBR fabricated fallback remains")
p.write_text(s,encoding="utf-8")

# Persisted FBR mode and configured tax rate on legacy POS checkout.
p=root/"app/src/main/java/com/example/ui/screens/PosCounterScreen.kt"
s=p.read_text(encoding="utf-8")
s=s.replace('''      businessProfile = uiState.businessProfile,
      onConfirmSale =''','''      businessProfile = uiState.businessProfile,
      fbrTaxModeEnabled = uiState.isFbrTaxMode,
      onConfirmSale =''',1)
s=s.replace('''  businessProfile: com.example.util.BusinessProfile,
  onConfirmSale:''','''  businessProfile: com.example.util.BusinessProfile,
  fbrTaxModeEnabled: Boolean = false,
  onConfirmSale:''',1)
s=s.replace('''  var isFbrTaxMode by remember { mutableStateOf(false) }''','''  var isFbrTaxMode by remember { mutableStateOf(fbrTaxModeEnabled || businessProfile.isFbrTaxEnabled) }''',1)
s=s.replace('''  val fbrTax = if (isFbrTaxMode) taxableAmount * 0.18 else 0.0''','''  val configuredTaxRate = businessProfile.fbrTaxRatePercent.takeIf { it.isFinite() && it > 0.0 } ?: 18.0
  val fbrTax = if (isFbrTaxMode) taxableAmount * configuredTaxRate / 100.0 else 0.0''',1)
s=s.replace('''            val fbrToken = if (isFbrTaxMode) "FBR-${(100000000000L..999999999999L).random()}" else ""
''','',1)
s=s.replace('''              note = if (fbrToken.isNotBlank()) "FBR POS Token: $fbrToken" else "Counter POS Sale",''','''              note = if (isFbrTaxMode) "Counter POS Sale • recorded tax rate ${"%.2f".format(configuredTaxRate)}%" else "Counter POS Sale",''',1)
s=s.replace('''Text("FBR Sales Tax (18%):",''','''Text("FBR Sales Tax (${"%.2f".format(configuredTaxRate)}%):",''',1)
p.write_text(s,encoding="utf-8")

p=root/"app/src/main/java/com/example/ui/screens/SettingsScreen.kt"
s=p.read_text(encoding="utf-8")
s=s.replace('if (uiState.isFbrTaxMode) "ON: Calculates FBR Tax with 12-digit mock verification token" else "OFF: Standard non-tax receipt mode"',
            'if (uiState.isFbrTaxMode) "ON: Applies configured sales-tax rate to POS sales" else "OFF: Standard non-tax receipt mode"',1)
p.write_text(s,encoding="utf-8")

p=root/"app/src/main/java/com/example/MainActivity.kt"
s=p.read_text(encoding="utf-8")
s=s.replace('''        ownerName = uiState.userAccount.ownerName,
        currencySymbol = uiState.currencySymbol,''','''        ownerName = uiState.userAccount.ownerName,
        ntnNumber = uiState.businessProfile.ntnNumber,
        fbrPosId = uiState.businessProfile.fbrPosId,
        currencySymbol = uiState.currencySymbol,''',1)
p.write_text(s,encoding="utf-8")

print("Applied FBR tax calculation/report and POS persistence fixes.")
