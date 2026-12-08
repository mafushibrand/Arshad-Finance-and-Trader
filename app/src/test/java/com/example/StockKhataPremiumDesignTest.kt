package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.*
import com.example.ui.FinanceUiState
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.onRoot
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [35])
class StockKhataPremiumDesignTest {
  @get:Rule val compose = createComposeRule()

  private fun renderStock(language: AppLanguage) {
    val item = InventoryItem(id=1, name="Premium Rice", category="Grocery", currentStock=8.0, lowStockThreshold=10.0, costPrice=120.0, salePrice=180.0, unit="kg", barcode="SKU-001")
    compose.setContent {
      MyApplicationTheme {
        CompositionLocalProvider(LocalLayoutDirection provides if(language == AppLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr) {
          InventoryScreen(FinanceUiState(appLanguage=language, inventoryItems=listOf(item)), {}, {}, {}, {}, {})
        }
      }
    }
    compose.onNodeWithText(if(language == AppLanguage.URDU) "کھولیں" else "Open").performClick()
    compose.onNodeWithText(if(language == AppLanguage.URDU) "اسٹاک تجزیہ" else "Stock insights").performClick()
    compose.onNodeWithTag("premium-page-list").performScrollToIndex(6)
    compose.onNodeWithText(if(language == AppLanguage.URDU) "اسٹاک کی صورتحال اور شعبہ وار مالیت" else "Stock health & category value").assertExists()
    compose.onNodeWithTag("premium-page-list").performScrollToIndex(7)
    compose.onNodeWithText("Premium Rice").performClick()
    compose.onNodeWithText(if(language == AppLanguage.URDU) "سامان کی تفصیل" else "Product details").assertExists()
    File("build/design-previews").mkdirs()
    compose.onRoot().captureRoboImage(filePath="build/design-previews/stock-premium-${language.name}.png")
  }

  private fun renderKhata(language: AppLanguage) {
    val customer = Customer(id=1, name="Ayesha Traders", phone="03001234567", currentBalance=1250.0)
    val bill = Invoice(id=1, customerId=1, customerName="Ayesha Traders", invoiceNumber="INV-001", amountPaid=500.0, remainingBalance=1250.0)
    compose.setContent {
      MyApplicationTheme {
        CompositionLocalProvider(LocalLayoutDirection provides if(language == AppLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr) {
          BillingScreen(FinanceUiState(appLanguage=language, customers=listOf(customer), invoices=listOf(bill)), {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
      }
    }
    compose.onNodeWithText(if(language == AppLanguage.URDU) "کھاتہ کی صورتحال اور وصولی" else "Khata health & collection").assertExists()
    compose.onNodeWithText(if(language == AppLanguage.URDU) "تفصیل" else "Details").performClick()
    compose.onNodeWithText(if(language == AppLanguage.URDU) "30 دن سے زائد پرانے بقایا بل" else "Bills overdue 30+ days").assertExists()
    compose.onNodeWithText("Ayesha Traders").performClick()
    compose.onNodeWithText(if(language == AppLanguage.URDU) "گاہک کے کھاتے کی تفصیل" else "Customer account detail").assertExists()
    File("build/design-previews").mkdirs()
    compose.onRoot().captureRoboImage(filePath="build/design-previews/khata-premium-${language.name}.png")
  }

  @Test fun stockEnglish() = renderStock(AppLanguage.ENGLISH)
  @Test fun stockUrdu() = renderStock(AppLanguage.URDU)
  @Test fun khataEnglish() = renderKhata(AppLanguage.ENGLISH)
  @Test fun khataSupplierLedgerAndRemovedMoreTools() {
    val supplier=Customer(id=2,name="Premium Supplies",phone="03001112222",currentBalance=4200.0,
      detailsJson=org.json.JSONObject().put("partyRole","SUPPLIER").toString())
    compose.setContent { MyApplicationTheme {
      BillingScreen(FinanceUiState(appLanguage=AppLanguage.ENGLISH,customers=listOf(supplier)),{},{},{},{},{},{},{},{},{},{})
    } }
    compose.onNodeWithText("More Khata tools").assertDoesNotExist()
    compose.onNodeWithTag("premium-page-list").performScrollToIndex(3)
    compose.onNodeWithTag("khata_suppliers_filter").performClick()
    check(compose.onAllNodesWithText("To pay").fetchSemanticsNodes().isNotEmpty())
    compose.onNodeWithTag("premium-page-list").performScrollToIndex(7)
    compose.onNodeWithText("Premium Supplies").performClick()
    compose.onNodeWithText("Supplier account detail").assertExists()
  }

  @Test fun khataUrdu() = renderKhata(AppLanguage.URDU)
}
