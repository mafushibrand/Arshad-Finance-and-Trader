package com.example.business

import com.example.data.model.InventoryItem
import com.example.data.model.Invoice

internal fun InventoryItem.regularPriceBeforeSale(): Double? =
  BusinessLibrary.details(detailsJson).optDouble("regularPriceBeforeSale").takeIf {
    it.isFinite() && it > salePrice && salePrice > 0
  }

internal fun InventoryItem.isCatalogOffer(): Boolean {
  val details = BusinessLibrary.details(detailsJson)
  return details.optBoolean("isOnSale") || details.optBoolean("saleActive") ||
    details.optBoolean("isDiscountActive") || details.optDouble("discountPercent", 0.0) > 0
}

internal data class TopSellingProduct(val item: InventoryItem, val billCount: Int)

/** Count each net sale once per product so units like pieces and kilograms never get compared. */
internal fun topSellingCatalogProducts(
  products: List<InventoryItem>, invoices: List<Invoice>, records: List<BusinessRecord>
): List<TopSellingProduct> {
  val eligible = products.filter { it.id > 0 && !it.isServiceItem() }.associateBy { it.id }
  if (eligible.isEmpty()) return emptyList()
  val returns = records.filter { it.kind == "SALES_RETURN" && !it.archived }
    .groupBy { BusinessLibrary.details(it.payload).optLong("invoiceId", -1) }
  val counts = mutableMapOf<Long, Int>()
  for (invoice in invoices) {
    if (invoice.paymentStatus.uppercase(java.util.Locale.ROOT) in
      setOf("PENDING_APPROVAL", "RETURNED", "CANCELLED", "CANCELED", "VOID")) continue
    val returnQuantities = returns[invoice.id].orEmpty().mapNotNull {
      BusinessLibrary.details(it.payload).optJSONObject("quantities")
    }
    val sold = invoice.parseItems().mapIndexedNotNull { index, line ->
      val itemId = line.itemId ?: return@mapIndexedNotNull null
      val returned = returnQuantities.sumOf { quantities ->
        quantities.optDouble(index.toString(), 0.0).takeIf { it.isFinite() && it > 0.0 } ?: 0.0
      }
      itemId.takeIf { it in eligible && !line.isService && line.quantity.isFinite() && line.quantity - returned > .000001 }
    }.toSet()
    sold.forEach { counts[it] = (counts[it] ?: 0) + 1 }
  }
  return counts.entries.sortedWith(compareByDescending<Map.Entry<Long, Int>> { it.value }.thenBy { it.key })
    .map { TopSellingProduct(eligible.getValue(it.key), it.value) }
}
