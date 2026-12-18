package com.example

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.AppLanguage
import com.example.data.model.BusinessFeatures
import com.example.data.model.InventoryItem
import com.example.data.model.ServiceItem
import com.example.ui.FinanceTab
import com.example.ui.FinanceUiState
import com.example.ui.components.BottomNavBar
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.util.BusinessReportExport
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [35])
class WorkspaceUiQaTest {
  @get:Rule val compose = createComposeRule()

  private fun screenshot(name: String) {
    val directory = File("build/reports/studio-qa").apply { mkdirs() }
    compose.onRoot().captureRoboImage(filePath = File(directory, "workspace-qa-$name.png").absolutePath)
  }

  @Test fun posWithImportedMetadataSupportsSearchAndDoesNotCrash() {
    val products = listOf(
      InventoryItem(id = 1, name = "Legacy item", salePrice = 250.0, currentStock = 4.0, detailsJson = ""),
      InventoryItem(id = 2, name = "Repair kit", salePrice = 780.0, currentStock = 4.0,
        detailsJson = """{"nameUrdu":"مرمت کٹ","nameEnglish":"Tool kit"}""")
    )
    val chosen = mutableListOf<Long>()
    compose.setContent {
      MyApplicationTheme {
        PosCounterScreen(FinanceUiState(appLanguage = AppLanguage.ENGLISH, inventoryItems = products),
          onCompleteSale = { _, _, _, _ -> }, onAddNewProduct = {},
          onAddToCart = { product, _ -> chosen += product.id })
      }
    }
    compose.onNodeWithText("Legacy item").assertIsDisplayed().performClick()
    assertEquals(listOf(1L), chosen)
    val search = compose.onNode(hasSetTextAction())
    search.performTextInput("مرمت")
    compose.onNodeWithText("Tool kit").assertIsDisplayed()
    compose.onNodeWithText("Legacy item").assertDoesNotExist()
    search.performTextClearance()
    screenshot("pos")
  }

  @Test fun homeSearchFindsServicesAndShowsAnEmptyState() {
    val service = ServiceItem(id = 10, name = "Phone repair", urduName = "موبائل مرمت",
      businessCategory = "Repairs", serviceType = "Repair", price = 850.0)
    val opened = mutableStateOf(false)
    compose.setContent {
      MyApplicationTheme {
        BusinessHomeScreen(FinanceUiState(appLanguage = AppLanguage.ENGLISH, services = listOf(service)),
          onSendClick = {}, onReceiveClick = {}, onStockClick = {}, onBillsClick = {},
          onFilterSelected = {}, onSearchQueryChanged = {}, onTransactionClick = {}, onAddNewClick = {},
          onServicesClick = { opened.value = true })
      }
    }
    val field = compose.onNodeWithTag("home_catalog_search")
    field.performTextInput("موبائل مرمت")
    compose.onNodeWithText("Phone repair").assertIsDisplayed().performClick()
    compose.runOnIdle { assertEquals(true, opened.value) }
    field.performTextClearance()
    field.performTextInput("unmatched qa item")
    compose.onNodeWithText("No matches found").assertIsDisplayed()
    screenshot("home-search")
  }

  @Test fun reportPreviewKeepsPagingAndExpandedRowsWithAnInternalDateFilter() {
    val inventory = (1..12).map { InventoryItem(id = it.toLong(), name = "QA stock $it", costPrice = 20.0, currentStock = 16.0) }
    compose.setContent {
      MyApplicationTheme {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
          BusinessReportDetails(FinanceUiState(appLanguage = AppLanguage.ENGLISH, inventoryItems = inventory))
        }
      }
    }
    compose.onNodeWithText("QA stock 12").assertDoesNotExist()
    compose.onNodeWithTag("report_show_more").performScrollTo().performClick()
    compose.onNodeWithText("QA stock 12").performScrollTo().assertIsDisplayed().performClick()
    compose.onNodeWithText("Stock value").assertExists()
    screenshot("report-preview")
  }

  @Test fun moreToolsHidesDisabledModulesAndKeepsStudioReachable() {
    val selected = mutableStateOf(FinanceTab.HOME)
    compose.setContent {
      MyApplicationTheme {
        BottomNavBar(selected.value, { selected.value = it }, appLanguage = AppLanguage.ENGLISH,
          features = BusinessFeatures(khata = false, purchases = false, reports = false))
      }
    }
    compose.onNodeWithTag("nav_finance").performClick()
    compose.onNodeWithTag("nav_finance_sales").assertDoesNotExist()
    compose.onNodeWithTag("nav_purchases").assertDoesNotExist()
    compose.onNodeWithTag("nav_reports").assertDoesNotExist()
    compose.onNodeWithTag("nav_document_studio").performScrollTo().assertIsDisplayed().performClick()
    compose.runOnIdle { assertEquals(FinanceTab.DOCUMENT_STUDIO, selected.value) }
  }

  @Test fun bilingualReportOpensAndPaginates() {
    val pdf = File.createTempFile("bilingual-qa", ".pdf")
    try {
      val rows = listOf(listOf("تاریخ", "Reference / تفصیل", "رقم")) + (1..65).map { index ->
        listOf("18 Dec 2026", "ادائیگی $index • Bill AF-261218-$index", "Rs 1,250.00")
      }
      BusinessReportExport.writePdf(pdf, "کاروباری رپورٹ • Business report", rows)
      PdfRenderer(ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY)).use { renderer ->
        assertTrue(renderer.pageCount > 1)
        renderer.openPage(0).use { page ->
          val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
          try {
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            val dir = File("build/reports/studio-qa").apply { mkdirs() }
            File(dir, "workspace-qa-bilingual-report.png").outputStream().use {
              assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
          } finally { bitmap.recycle() }
        }
      }
    } finally { pdf.delete() }
  }

  @Test fun urduPurchasesAndSettingsRenderOnTheSelectedPalette() {
    val selected = mutableStateOf(FinanceTab.PURCHASES)
    val product = InventoryItem(id = 1, name = "QA purchase")
    val state = FinanceUiState(appLanguage = AppLanguage.URDU, inventoryItems = listOf(product))
    compose.setContent {
      MyApplicationTheme(themeId = "default") {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          when (selected.value) {
            FinanceTab.PURCHASES -> PurchasesScreen(state, onPurchase = {})
            else -> SettingsScreen(state, onOpenShopProfile = {}, onOpenShopAccounts = {},
              onOpenIndustryCatalog = {}, onLoadDemoData = {}, onResetData = {}, onOpenTrialActivation = {},
              onAppearance = {})
          }
        }
      }
    }
    compose.onNodeWithText("خریداری").assertIsDisplayed()
    compose.onNodeWithTag("premium-page-list").performScrollToNode(hasText("ابھی کوئی خریداری درج نہیں"))
    compose.onNodeWithText("ابھی کوئی خریداری درج نہیں").assertIsDisplayed()
    screenshot("purchases-urdu")
    compose.runOnIdle { selected.value = FinanceTab.SETTINGS }
    compose.onNodeWithTag("premium-page-list").performScrollToNode(hasText("زبان اور تھیم"))
    compose.onNodeWithText("زبان اور تھیم").assertIsDisplayed()
    screenshot("settings-urdu")
  }
}
