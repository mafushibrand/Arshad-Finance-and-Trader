package com.example.ui.dialogs

import androidx.compose.runtime.Composable
import com.example.data.model.AppLanguage
import com.example.data.model.Customer
import com.example.data.model.InventoryItem
import com.example.data.model.Invoice
import com.example.data.model.InvoiceItemEntry
import com.example.util.BusinessProfile

@Composable
fun AddEditInvoiceDialog(
  businessProfile: BusinessProfile, customers: List<Customer>, inventoryItems: List<InventoryItem>,
  editingInvoice: Invoice? = null, initialCustomer: Customer? = null, currencySymbol: String = "Rs",
  onOpenShopProfile: () -> Unit = {},
  onSaveInvoice: (Invoice, List<InvoiceItemEntry>, Boolean, (Invoice?) -> Unit) -> Unit,
  onAddNewProductToInventory: ((InventoryItem) -> Unit)? = null,
  onDismiss: () -> Unit, appLanguage: AppLanguage = AppLanguage.ENGLISH,
  onUpdateShopProfile: ((BusinessProfile) -> Unit)? = null
) {
  LegacyAddEditInvoiceDialog(businessProfile, customers, inventoryItems, editingInvoice, initialCustomer,
    currencySymbol, onOpenShopProfile, onSaveInvoice, onAddNewProductToInventory, onDismiss, appLanguage,
    onUpdateShopProfile)
}
