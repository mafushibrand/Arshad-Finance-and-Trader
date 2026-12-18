package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.business.LedgerPeriods
import com.example.business.isServiceItem
import com.example.data.model.AppLanguage
import com.example.data.model.InventoryItem
import com.example.data.model.TransactionType
import com.example.ui.FinanceUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PurchasesScreen(uiState: FinanceUiState, onPurchase: (InventoryItem) -> Unit, onDocuments: (() -> Unit)? = null) {
  var search by rememberSaveable { mutableStateOf("") }
  val urdu = uiState.appLanguage == AppLanguage.URDU
  val purchases = remember(uiState.transactions) {
    uiState.transactions.filter {
      it.type == TransactionType.EXPENSE &&
        (it.transactionRef.startsWith("PURCHASE/", ignoreCase = true) || it.category.equals("Inventory / Stock", ignoreCase = true))
    }.sortedByDescending { it.dateMillis }
  }
  val products = remember(uiState.inventoryItems, search) {
    val query = search.trim()
    uiState.inventoryItems.filter {
      !it.isServiceItem() && (query.isEmpty() || it.barcode.contains(query, true) ||
        posProductName(it, true).contains(query, true) || posProductName(it, false).contains(query, true))
    }
  }
  val number = remember(urdu) {
    NumberFormat.getNumberInstance(if (urdu) Locale("ur", "PK") else Locale.US).apply { maximumFractionDigits = 6 }
  }
  PremiumPage(uiState.word("Purchases", "خریداری"),
    uiState.word("Restock products and record payments", "اسٹاک بڑھائیں اور خریداری کی ادائیگیاں درج کریں"), Icons.Default.LocalShipping) {
    if (onDocuments != null) item {
      PremiumButton(uiState.word("Orders, stock receipts & returns", "آرڈر، وصولی اور واپسی"), onDocuments)
    }
    item {
      Metric(uiState.word("Total stock purchases", "کل اسٹاک خریداری"),
        uiState.money(purchases.sumOf { it.amount }), modifier = Modifier.fillMaxWidth())
    }
    item { SearchBox(search, uiState.word("Find a product to restock", "خریداری کے لیے سامان تلاش کریں")) { search = it } }
    if (products.isEmpty()) item {
      EmptyList(uiState.word("No products to restock", "اسٹاک کے لیے کوئی سامان نہیں ملا"),
        uiState.word("Try a different name or barcode, or add products in Catalog.",
          "کوئی اور نام یا بارکوڈ تلاش کریں، یا کیٹلاگ میں سامان شامل کریں۔"), Icons.Default.Inventory2)
    }
    items(products, key = { it.id }) { item ->
      val stock = "${number.format(item.currentStock)} ${item.unit}"
      val details = listOf(stock, item.supplierName).filter(String::isNotBlank).joinToString(" • ")
      ListTile(posProductName(item, urdu), details, Icons.Default.Inventory2, uiState.money(item.costPrice), click = { onPurchase(item) }) {
        TextButton(onClick = { onPurchase(item) }) {
          Icon(Icons.Default.Add, null)
          Text(uiState.word("Add stock", "اسٹاک شامل کریں"))
        }
      }
    }
    item { Text(uiState.word("Purchase history", "خریداری کی تفصیل"), fontWeight = FontWeight.Bold) }
    if (purchases.isEmpty()) item {
      EmptyList(uiState.word("No purchases recorded", "ابھی کوئی خریداری درج نہیں"),
        uiState.word("Recorded stock payments will appear here.", "اسٹاک کی درج شدہ ادائیگیاں یہاں دکھائی دیں گی۔"),
        Icons.Default.ReceiptLong)
    }
    items(purchases, key = { it.id }) { tx ->
      val details = listOf(LedgerPeriods.date(tx.dateMillis, urdu = urdu), tx.accountName, tx.note)
        .filter(String::isNotBlank).joinToString(" • ")
      ListTile(tx.title, details, Icons.Default.ReceiptLong, LedgerPeriods.signed(-kotlin.math.abs(tx.amount), uiState.currencySymbol))
    }
  }
}
