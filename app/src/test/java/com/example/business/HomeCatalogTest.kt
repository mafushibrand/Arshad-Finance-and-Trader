package com.example.business

import com.example.data.model.InventoryItem
import com.example.data.model.Invoice
import com.example.data.model.InvoiceItemEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class HomeCatalogTest {
  @Test fun ranksProductsByDistinctBillsAfterReturns() {
    val tea = InventoryItem(id = 1, name = "Tea")
    val flour = InventoryItem(id = 2, name = "Flour", unit = "Kg")
    val service = InventoryItem(id = 3, name = "Repair", barcode = "SRV-REPAIR")
    fun bill(id: Long, vararg items: InventoryItem, status: String = "PAID") =
      Invoice(id = id, invoiceNumber = "AF-$id", customerName = "Customer", paymentStatus = status,
        itemsJson = InvoiceItemEntry.toJsonString(items.map {
          InvoiceItemEntry(itemId = it.id, itemName = it.name, quantity = 2.0, unit = it.unit)
        }))
    val invoices = listOf(
      bill(1, tea, tea, flour, service), bill(2, tea, status = "UNPAID / UDHAR"),
      bill(3, flour), bill(4, flour, status = "PENDING_APPROVAL")
    )
    val returns = listOf(BusinessRecord(kind = "SALES_RETURN", title = "Partial return",
      payload = """{"invoiceId":1,"quantities":{"0":2,"2":2}}"""))
    assertEquals(listOf(TopSellingProduct(tea, 2), TopSellingProduct(flour, 1)),
      topSellingCatalogProducts(listOf(tea, flour, service), invoices, returns))
  }

  @Test fun offersUseExistingMetadataAndKeepTheActualSellingPrice() {
    val product = InventoryItem(name = "Tea", salePrice = 350.0)
    val offer = product.copy(detailsJson = """{"isOnSale":true,"regularPriceBeforeSale":"420"}""")
    assertFalse(product.isCatalogOffer())
    assertTrue(offer.isCatalogOffer())
    assertTrue(product.copy(detailsJson = """{"discountPercent":12}""").isCatalogOffer())
    assertEquals(420.0, offer.regularPriceBeforeSale()!!, 0.0)
    assertEquals(null, offer.copy(salePrice = 450.0).regularPriceBeforeSale())
  }
}
