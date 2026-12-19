package com.example.ui.dialogs

import com.example.business.PaymentPromise
import com.example.ui.components.PaymentPromiseField
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.TextButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Customer
import com.example.data.model.InventoryItem
import com.example.data.model.Invoice
import com.example.data.model.InvoiceItemEntry
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IceBlueContainer
import com.example.ui.theme.IceBlueContainerLight
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InputFieldStyles
import com.example.business.isServiceItem
import com.example.business.saleFactor
import com.example.util.InvoiceNumberGenerator
import com.example.util.BusinessProfile
import com.example.util.InvoicePrintExportUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegacyAddEditInvoiceDialog(
  businessProfile: BusinessProfile,
  customers: List<Customer>,
  inventoryItems: List<InventoryItem>,
  editingInvoice: Invoice? = null,
  initialCustomer: Customer? = null,
  currencySymbol: String = "Rs",
  onOpenShopProfile: () -> Unit = {},
  onSaveInvoice: (Invoice, List<InvoiceItemEntry>, Boolean, (Invoice?) -> Unit) -> Unit,
  onAddNewProductToInventory: ((InventoryItem) -> Unit)? = null,
  onDismiss: () -> Unit,
  appLanguage: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.ENGLISH,
  onUpdateShopProfile: ((BusinessProfile) -> Unit)? = null
) {
  val context = LocalContext.current
  val isEditing = editingInvoice != null
  fun t(en: String, ur: String) = if (appLanguage == com.example.data.model.AppLanguage.URDU) ur else en
  var shopDraft by remember { mutableStateOf<BusinessProfile?>(null) }
  var stockQuery by remember { mutableStateOf("") }
  var customerQuery by remember { mutableStateOf("") }
  val matchingStock = remember(inventoryItems, stockQuery) {
    val query = stockQuery.trim()
    inventoryItems.filter { it.name.contains(query, true) || it.barcode.contains(query, true) || it.category.contains(query, true) }.take(7)
  }
  val matchingCustomers = remember(customers, customerQuery) {
    val query = customerQuery.trim()
    customers.filter { it.name.contains(query, true) || it.phone.contains(query, true) }.take(7)
  }
  var savingInvoice by remember { mutableStateOf(false) }
  val dateNow = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault()).format(Date())

  // Customer details
  var customerName by remember { mutableStateOf(editingInvoice?.customerName ?: initialCustomer?.name ?: "") }
  var customerPhone by remember { mutableStateOf(editingInvoice?.customerPhone ?: initialCustomer?.phone ?: "") }
  var customerAddress by remember { mutableStateOf(editingInvoice?.customerAddress ?: initialCustomer?.address ?: "") }
  var selectedCustomerId by remember { mutableStateOf(editingInvoice?.customerId ?: initialCustomer?.id ?: 0L) }

  // Invoice Items
  val billItems = remember {
    mutableStateListOf<InvoiceItemEntry>().apply {
      if (editingInvoice != null) {
        addAll(editingInvoice.parseItems())
      }
    }
  }

  // New / Editing Item addition fields
  var newItemName by remember { mutableStateOf("") }
  var newItemRateStr by remember { mutableStateOf("") }
  var newItemQtyStr by remember { mutableStateOf("1") }
  var newItemUnit by remember { mutableStateOf("Piece") }
  var newItemCategory by remember { mutableStateOf("General") }
  var selectedInventoryItem by remember { mutableStateOf<InventoryItem?>(null) }
  var showAddItemSection by remember { mutableStateOf(true) }
  var saveAsNewProductToInventory by remember { mutableStateOf(false) }
  var newProductCostPriceStr by remember { mutableStateOf("") }
  var newProductInitialStockStr by remember { mutableStateOf("10") }

  // Financial calculations
  var discountStr by remember { mutableStateOf(if (editingInvoice != null && editingInvoice.discountAmount > 0) editingInvoice.discountAmount.toString() else "0") }
  var extraChargesStr by remember { mutableStateOf(if (editingInvoice != null && editingInvoice.deliveryOrLabour > 0) editingInvoice.deliveryOrLabour.toString() else "0") }
  var paidAmountStr by remember { mutableStateOf(if (editingInvoice != null) editingInvoice.amountPaid.toString() else "") }
  var paymentMethod by remember { mutableStateOf(editingInvoice?.paymentMethod ?: "Cash") }
  var syncWithInventory by remember { mutableStateOf(editingInvoice?.syncWithInventory ?: true) }
  var note by remember { mutableStateOf(editingInvoice?.note ?: "") }
  var promisedDate by remember(editingInvoice?.id) { mutableStateOf(editingInvoice?.let { PaymentPromise.read(it.detailsJson) }) }

  val subtotal = billItems.sumOf { it.total }
  val discount = discountStr.toDoubleOrNull() ?: 0.0
  val extra = extraChargesStr.toDoubleOrNull() ?: 0.0
  var taxRate by remember(editingInvoice?.id) {
    mutableStateOf(if (editingInvoice != null && editingInvoice.subtotal > 0)
      (editingInvoice.taxAmount / editingInvoice.subtotal * 100).toString()
      else if (businessProfile.isFbrTaxEnabled) businessProfile.fbrTaxRatePercent.toString() else "0")
  }
  val tax = subtotal * (taxRate.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 } ?: 0.0) / 100
  val grandTotal = (subtotal - discount + extra + tax).coerceAtLeast(0.0)

  // Auto-fill paid amount initially to grand total for new bill, or user entered
  var isPaidManuallyEdited by remember { mutableStateOf(editingInvoice != null) }
  val amountPaid = if (isPaidManuallyEdited) {
    paidAmountStr.toDoubleOrNull() ?: 0.0
  } else {
    grandTotal
  }
  val remainingBalance = (grandTotal - amountPaid).coerceAtLeast(0.0)
  val paymentStatus = if (remainingBalance <= 0.0) "Paid" else if (amountPaid > 0) "Partial" else "Unpaid"

  val paymentMethods = listOf("Cash", "EasyPaisa", "JazzCash", "Bank", "Card", "Raast", "Udhar")

  fun buildInvoiceObject(): Invoice {
    val invoiceNumber = editingInvoice?.invoiceNumber ?: InvoiceNumberGenerator.next(context, businessProfile.invoicePrefix)
    return Invoice(
      id = editingInvoice?.id ?: 0L,
      invoiceNumber = invoiceNumber,
      customerId = selectedCustomerId,
      customerName = customerName.trim().ifBlank { "Walk-in" },
      customerPhone = customerPhone.trim(),
      customerAddress = customerAddress.trim(),
      dateMillis = editingInvoice?.dateMillis ?: System.currentTimeMillis(),
      itemsJson = InvoiceItemEntry.toJsonString(billItems),
      subtotal = subtotal,
      discountAmount = discount,
      taxAmount = tax,
      deliveryOrLabour = extra,
      grandTotal = grandTotal,
      amountPaid = amountPaid,
      remainingBalance = remainingBalance,
      paymentStatus = paymentStatus,
      paymentMethod = paymentMethod,
      businessName = businessProfile.businessName,
      businessPhone = businessProfile.phone,
      businessAddress = businessProfile.address,
      businessLogoEmoji = businessProfile.logoEmoji,
      shopType = businessProfile.shopType,
      note = note.trim(),
      syncWithInventory = syncWithInventory,
      detailsJson = PaymentPromise.write(editingInvoice?.detailsJson ?: "{}", promisedDate.takeIf { remainingBalance > 0.0 || isEditing })
    )
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth(0.96f)
        .clip(RoundedCornerShape(24.dp))
        .testTag("add_edit_invoice_dialog"),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp)
      ) {
        // 1. Top Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center
            ) {
              Text(text = businessProfile.logoEmoji.ifBlank { "🧾" }, fontSize = 22.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = if (isEditing) t("Edit bill", "بل تبدیل کریں") + " #${editingInvoice!!.invoiceNumber}" else t("New customer bill", "گاہک کا نیا بل"),
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
              )
              Text(
                text = dateNow,
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.5.sp)
              )
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        Surface(
          onClick = {
            if (onUpdateShopProfile == null) onOpenShopProfile()
            else shopDraft = if (shopDraft == null) businessProfile else null
          },
          modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("invoice_shop_details"),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
          Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp).heightIn(min = 36.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Storefront, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
              Text(businessProfile.businessName, maxLines = 2, style = MaterialTheme.typography.titleSmall)
              if (businessProfile.phone.isNotBlank()) Text(businessProfile.phone, maxLines = 1,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.Edit, t("Edit shop details", "دکان کی تفصیل تبدیل کریں"), Modifier.size(19.dp))
          }
        }

        // Scrollable Body
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
        ) {
          shopDraft?.let { shop ->
            item("inline-shop-profile") {
              OutlinedCard(Modifier.fillMaxWidth().testTag("invoice_inline_shop_details")) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  BusinessField(shop.businessName, t("Shop name", "دکان کا نام")) { shopDraft = shop.copy(businessName = it) }
                  BusinessField(shop.phone, t("Shop phone", "دکان کا فون")) { shopDraft = shop.copy(phone = it) }
                  BusinessField(shop.address, t("Shop address", "دکان کا پتہ")) { shopDraft = shop.copy(address = it) }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { shopDraft = null }) { Text(t("Cancel", "منسوخ")) }
                    Button(enabled = shop.businessName.isNotBlank(), onClick = {
                      onUpdateShopProfile?.invoke(shop.copy(businessName = shop.businessName.trim(),
                        phone = shop.phone.trim(), address = shop.address.trim()))
                      shopDraft = null
                    }) { Text(t("Save shop details", "دکان کی تفصیل محفوظ کریں")) }
                  }
                }
              }
              Spacer(Modifier.height(10.dp))
            }
          }
          // Customer Selector Section
          item {
            Text(
              text = t("Customer details", "گاہک کی تفصیل"),
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
            )
            Spacer(modifier = Modifier.height(4.dp))

            if (customers.isNotEmpty()) {
              OutlinedTextField(customerQuery, { customerQuery = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(t("Find a customer in Khata", "کھاتے میں گاہک تلاش کریں")) })
              if (customerQuery.isNotBlank()) {
                if (matchingCustomers.isEmpty()) Text(t("No matching customer", "کوئی گاہک نہیں ملا"))
                matchingCustomers.forEach { customer ->
                  DropdownMenuItem(
                    text = { Text(listOf(customer.name, customer.phone).filter(String::isNotBlank).joinToString(" · ")) },
                    onClick = {
                      selectedCustomerId = customer.id
                      customerName = customer.name
                      customerPhone = customer.phone
                      customerAddress = customer.address
                      customerQuery = ""
                    }
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
            }

            // Customer Name & Phone Input
            Row(modifier = Modifier.fillMaxWidth()) {
              OutlinedTextField(
                value = customerName,
                onValueChange = {
                  customerName = it
                  if (selectedCustomerId > 0L) selectedCustomerId = 0L
                },
                label = { Text(t("Customer name", "گاہک کا نام")) },
                placeholder = { Text(t("Full name", "پورا نام")) },
                textStyle = InputFieldStyles.textStyle,
                colors = InputFieldStyles.colors(),
                modifier = Modifier
                  .weight(1.1f)
                  .testTag("invoice_customer_name"),
                singleLine = true
              )
              Spacer(modifier = Modifier.width(8.dp))
              OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it },
                label = { Text(t("Phone / WhatsApp", "فون / واٹس ایپ")) },
                placeholder = { Text("0300-1234567") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                textStyle = InputFieldStyles.textStyle,
                colors = InputFieldStyles.colors(),
                modifier = Modifier
                  .weight(0.9f)
                  .testTag("invoice_customer_phone"),
                singleLine = true
              )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
              value = customerAddress,
              onValueChange = { customerAddress = it },
              label = { Text(t("Address or city (optional)", "پتہ یا شہر (اختیاری)")) },
              placeholder = { Text(t("City or market", "شہر یا مارکیٹ")) },
              textStyle = InputFieldStyles.textStyle,
              colors = InputFieldStyles.colors(),
              modifier = Modifier.fillMaxWidth(),
              singleLine = true
            )

            Spacer(modifier = Modifier.height(14.dp))
          }

          // 2. Items & Services Section
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = t("Items and services (${billItems.size})", "اشیا اور خدمات (${billItems.size})"),
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
              )
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.clickable { showAddItemSection = !showAddItemSection }
              ) {
                Text(
                  text = if (showAddItemSection) t("Hide item form", "آئٹم فارم چھپائیں") else "▼ + Add Item / Service",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
          }

          // Add / Edit Item Box
          if (showAddItemSection) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  if (inventoryItems.isNotEmpty()) {
                    OutlinedTextField(stockQuery, { stockQuery = it },
                      modifier = Modifier.fillMaxWidth().testTag("invoice_stock_search"), singleLine = true,
                      label = { Text(t("Find a product or service", "مصنوعات یا خدمت تلاش کریں")) },
                      placeholder = { Text(t("Name, category or barcode", "نام، زمرہ یا بارکوڈ")) })
                    if (stockQuery.isNotBlank()) {
                      if (matchingStock.isEmpty()) Text(t("No matching item", "کوئی آئٹم نہیں ملا"))
                      matchingStock.forEach { product ->
                        DropdownMenuItem(
                          text = { Text("${product.name} · $currencySymbol ${"%,.2f".format(Locale.US, product.salePrice)}") },
                          onClick = {
                            selectedInventoryItem = product
                            newItemName = product.name
                            newItemRateStr = product.salePrice.toString()
                            newItemUnit = product.unit
                            newItemCategory = product.category
                            stockQuery = ""
                          }
                        )
                      }
                    }
                    Spacer(Modifier.height(8.dp))
                  }

                  // Item Name (can be typed manually)
                  OutlinedTextField(
                    value = newItemName,
                    onValueChange = {
                      newItemName = it
                      if (selectedInventoryItem != null && selectedInventoryItem?.name != it) {
                        selectedInventoryItem = null
                      }
                    },
                    label = { Text(t("Item or service", "آئٹم یا خدمت")) },
                    placeholder = { Text(t("Enter or search by name", "نام درج کریں یا تلاش کریں")) },
                    textStyle = InputFieldStyles.textStyle,
                    colors = InputFieldStyles.colors(),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("invoice_item_name_input"),
                    singleLine = true
                  )

                  Spacer(modifier = Modifier.height(8.dp))

                  // Qty, Unit, Rate
                  Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                      value = newItemQtyStr,
                      onValueChange = { newItemQtyStr = it },
                      label = { Text(t("Quantity", "مقدار")) },
                      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                      textStyle = InputFieldStyles.textStyle,
                      colors = InputFieldStyles.colors(),
                      modifier = Modifier.weight(0.8f),
                      singleLine = true
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    OutlinedTextField(
                      value = newItemUnit,
                      onValueChange = { newItemUnit = it },
                      label = { Text(t("Unit", "اکائی")) },
                      placeholder = { Text("Piece/Kg") },
                      textStyle = InputFieldStyles.textStyle,
                      colors = InputFieldStyles.colors(),
                      modifier = Modifier.weight(0.9f),
                      singleLine = true
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    OutlinedTextField(
                      value = newItemRateStr,
                      onValueChange = { newItemRateStr = it },
                      label = { Text(t("Rate ($currencySymbol)", "نرخ ($currencySymbol)")) },
                      placeholder = { Text("500") },
                      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                      textStyle = InputFieldStyles.textStyle,
                      colors = InputFieldStyles.colors(),
                      modifier = Modifier.weight(1.3f),
                      singleLine = true
                    )
                  }

                  // Quick Weight & Quantity Fraction Selector (Daal, Sugar, Karyana, Meat, Medicines, Fast Food)
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = t("Quick quantities", "فوری مقدار"),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    listOf(
                      Triple("0.25", "Kg", "0.25 Kg (پاؤ)"),
                      Triple("0.5", "Kg", "0.5 Kg (آدھا کلو)"),
                      Triple("0.75", "Kg", "0.75 Kg (پونا کلو)"),
                      Triple("1", "Kg", "1 Kg (کلو)"),
                      Triple("2", "Kg", "2 Kg"),
                      Triple("5", "Kg", "5 Kg"),
                      Triple("1", "Piece", "1 Pc"),
                      Triple("1", "Box", "1 Box (ڈبہ)"),
                      Triple("10", "Tablet", "10 Tab (پتہ)"),
                      Triple("12", "Dozen", "1 Dozen (درجن)")
                    ).forEach { (q, u, lbl) ->
                      Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (newItemQtyStr == q && newItemUnit == u) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (newItemQtyStr == q && newItemUnit == u) MaterialTheme.colorScheme.primary else Color(0xFFCBD5E1)),
                        modifier = Modifier.clickable {
                          newItemQtyStr = q
                          newItemUnit = u
                        }
                      ) {
                        Text(
                          text = t(lbl.substringBefore(" ("), lbl.substringAfter(" (").trimEnd(')')),
                          fontSize = 10.5.sp,
                          fontWeight = FontWeight.Bold,
                          color = if (newItemQtyStr == q && newItemUnit == u) Color.White else MaterialTheme.colorScheme.onSurface,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                      }
                    }
                  }

                  // Option to save as new product in shop inventory
                  if (selectedInventoryItem == null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (saveAsNewProductToInventory) Color(0xFFECFDF5) else Color.Transparent)
                        .clickable { saveAsNewProductToInventory = !saveAsNewProductToInventory }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Checkbox(
                        checked = saveAsNewProductToInventory,
                        onCheckedChange = { saveAsNewProductToInventory = it },
                        colors = CheckboxDefaults.colors(checkedColor = Color(0xFF059669))
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = t("Add to shop stock", "دکان کے اسٹاک میں شامل کریں"),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (saveAsNewProductToInventory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                      )
                    }

                    if (saveAsNewProductToInventory) {
                      Spacer(modifier = Modifier.height(4.dp))
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                        OutlinedTextField(
                          value = newProductCostPriceStr,
                          onValueChange = { newProductCostPriceStr = it },
                          label = { Text(t("Cost ($currencySymbol)", "لاگت ($currencySymbol)")) },
                          placeholder = { Text("0") },
                          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                          textStyle = InputFieldStyles.textStyle,
                          colors = InputFieldStyles.colors(),
                          modifier = Modifier.weight(1f),
                          singleLine = true
                        )
                        OutlinedTextField(
                          value = newProductInitialStockStr,
                          onValueChange = { newProductInitialStockStr = it },
                          label = { Text(t("Opening stock", "ابتدائی اسٹاک")) },
                          placeholder = { Text("10") },
                          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                          textStyle = InputFieldStyles.textStyle,
                          colors = InputFieldStyles.colors(),
                          modifier = Modifier.weight(1f),
                          singleLine = true
                        )
                      }
                    }
                  }

                  Spacer(modifier = Modifier.height(10.dp))

                  Button(
                    onClick = {
                      if (newItemName.isBlank()) {
                        Toast.makeText(context, "Please enter item or service name", Toast.LENGTH_SHORT).show()
                        return@Button
                      }
                      val qty = newItemQtyStr.toDoubleOrNull()
                      val rate = newItemRateStr.toDoubleOrNull()
                      if (qty == null || !qty.isFinite() || qty <= 0 || rate == null || !rate.isFinite() || rate < 0) {
                        Toast.makeText(context, t("Enter a valid quantity and price.", "درست مقدار اور قیمت درج کریں۔"), Toast.LENGTH_SHORT).show()
                        return@Button
                      }

                      val stockItem = selectedInventoryItem
                      val isService = stockItem?.isServiceItem() ?: newItemUnit.equals("Service", ignoreCase = true)
                      val saleFactor = stockItem?.saleFactor() ?: 1.0

                      // If save to inventory is checked, persist to shop database
                      if (saveAsNewProductToInventory && selectedInventoryItem == null) {
                        val cost = newProductCostPriceStr.toDoubleOrNull() ?: (rate * 0.75)
                        val initialStock = (newProductInitialStockStr.toDoubleOrNull() ?: 10.0).coerceAtLeast(qty)
                        val newInv = InventoryItem(
                          id = 0L,
                          name = newItemName.trim(),
                          costPrice = cost,
                          salePrice = rate,
                          currentStock = initialStock,
                          unit = newItemUnit.trim().ifBlank { "Piece" },
                          category = newItemCategory.ifBlank { "General" },
                          icon = "📦",
                          lowStockThreshold = 3.0,
                          note = "Added via Arshad Finance Billing"
                        )
                        onAddNewProductToInventory?.invoke(newInv)
                        Toast.makeText(context, "Product saved to shop stock! ✓", Toast.LENGTH_SHORT).show()
                      }

                      billItems.add(
                        InvoiceItemEntry(
                          itemId = selectedInventoryItem?.id,
                          itemName = newItemName.trim(),
                          category = newItemCategory,
                          quantity = qty * saleFactor,
                          unit = stockItem?.unit ?: newItemUnit.trim().ifBlank { "Piece" },
                          unitPrice = rate / saleFactor,
                          total = qty * rate,
                          isService = isService
                        )
                      )

                      // Clear fields for next item
                      newItemName = ""
                      newItemRateStr = ""
                      newItemQtyStr = "1"
                      newProductCostPriceStr = ""
                      newProductInitialStockStr = "10"
                      saveAsNewProductToInventory = false
                      selectedInventoryItem = null
                      newItemUnit = "Piece"
                      newItemCategory = "General"
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("invoice_add_item_btn")
                  ) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t("Add to bill", "بل میں شامل کریں"), fontWeight = FontWeight.Bold)
                  }
                }
              }
              Spacer(modifier = Modifier.height(12.dp))
            }
          }

          // Added Items List with Edit & Delete Options
          if (billItems.isEmpty()) {
            item {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                  .padding(20.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = t("Add an item or service to this bill.", "اس بل میں کوئی آئٹم یا خدمت شامل کریں۔"),
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                  textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
              }
              Spacer(modifier = Modifier.height(12.dp))
            }
          } else {
            itemsIndexed(billItems) { index, item ->
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 3.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                      modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(IceBlueContainerLight),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(text = "${index + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepNavyText)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                      Text(item.itemName, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                      val qStr = if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else item.quantity.toString()
                      Text(
                        "$qStr ${item.unit} × $currencySymbol ${item.unitPrice.toInt()} = $currencySymbol ${"%,.0f".format(item.total)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }

                  // Edit & Delete Item Buttons
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    // Edit Item Button
                    IconButton(
                      onClick = {
                        // Load item back to input box
                        newItemName = item.itemName
                        newItemQtyStr = if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else item.quantity.toString()
                        newItemUnit = item.unit
                        newItemRateStr = item.unitPrice.toInt().toString()
                        newItemCategory = item.category
                        billItems.removeAt(index)
                        showAddItemSection = true
                        Toast.makeText(context, "Item loaded for editing", Toast.LENGTH_SHORT).show()
                      },
                      modifier = Modifier.size(32.dp)
                    ) {
                      Icon(Icons.Default.Edit, contentDescription = "Edit Item", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }

                    // Delete Item Button
                    IconButton(
                      onClick = { billItems.removeAt(index) },
                      modifier = Modifier.size(32.dp)
                    ) {
                      Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ExpenseRed, modifier = Modifier.size(16.dp))
                    }
                  }
                }
              }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
          }

          // 3. Totals, Discount, Extra, Paid Amount
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
              border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                // Subtotal
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(t("Subtotal", "ذیلی کل"), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    "$currencySymbol ${"%,.0f".format(subtotal)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Discount & Delivery/Extra
                BusinessField(taxRate, t("Tax rate %", "ٹیکس کی شرح %"), true) { taxRate = it }
                Row(modifier = Modifier.fillMaxWidth()) {
                  OutlinedTextField(
                    value = discountStr,
                    onValueChange = { discountStr = it },
                    label = { Text(t("Discount ($currencySymbol)", "رعایت ($currencySymbol)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = InputFieldStyles.textStyle,
                    colors = InputFieldStyles.colors(),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  OutlinedTextField(
                    value = extraChargesStr,
                    onValueChange = { extraChargesStr = it },
                    label = { Text(t("Delivery or extras ($currencySymbol)", "ترسیل یا اضافی خرچ ($currencySymbol)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = InputFieldStyles.textStyle,
                    colors = InputFieldStyles.colors(),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                  )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Spacer(modifier = Modifier.height(10.dp))

                // Grand Total Highlight
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                  border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFC7D2FE)),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(t("Bill total", "بل کی کل رقم"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF1E1B4B))
                    Text(
                      "$currencySymbol ${"%,.0f".format(grandTotal)}",
                      fontWeight = FontWeight.Bold,
                      fontSize = 17.sp,
                      color = MaterialTheme.colorScheme.primary
                    )
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Amount Paid & Udhar / Balance
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                  OutlinedTextField(
                    value = if (isPaidManuallyEdited) paidAmountStr else grandTotal.toInt().toString(),
                    onValueChange = {
                      isPaidManuallyEdited = true
                      paidAmountStr = it
                    },
                    label = { Text(t("Amount paid", "وصول شدہ رقم")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = InputFieldStyles.boldTextStyle,
                    colors = InputFieldStyles.colors(),
                    modifier = Modifier
                      .weight(1.1f)
                      .testTag("invoice_paid_amount"),
                    singleLine = true
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(
                    modifier = Modifier.weight(0.9f),
                    horizontalAlignment = Alignment.End
                  ) {
                    Text(t("Amount due", "بقایا رقم"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                      text = "$currencySymbol ${"%,.0f".format(remainingBalance)}",
                      fontWeight = FontWeight.Bold,
                      fontSize = 15.sp,
                      color = if (remainingBalance > 0) ExpenseRed else IncomeGreen
                    )
                  }
                }

                // Quick Payment Buttons
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (remainingBalance <= 0) Color(0xFFDCFCE7) else Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF86EFAC)),
                    modifier = Modifier
                      .weight(1f)
                      .clickable {
                        isPaidManuallyEdited = true
                        paidAmountStr = grandTotal.toInt().toString()
                      }
                  ) {
                    Text(t("Paid in full", "مکمل ادائیگی"), modifier = Modifier.padding(vertical = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IncomeGreen)
                  }

                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (amountPaid == 0.0) Color(0xFFFEE2E2) else Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    modifier = Modifier
                      .weight(1f)
                      .clickable {
                        isPaidManuallyEdited = true
                        paidAmountStr = "0"
                      }
                  ) {
                    Text(t("On credit", "ادھار"), modifier = Modifier.padding(vertical = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ExpenseRed)
                  }

                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier
                      .weight(1f)
                      .clickable {
                        isPaidManuallyEdited = true
                        paidAmountStr = (grandTotal / 2).toInt().toString()
                      }
                  ) {
                    Text(t("Half paid", "نصف ادائیگی"), modifier = Modifier.padding(vertical = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Payment Method Selector
                Text(t("Payment method", "ادائیگی کا طریقہ"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  paymentMethods.forEach { method ->
                    val isSelected = paymentMethod == method
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                      border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFFCBD5E1)),
                      modifier = Modifier
                        .weight(1f)
                        .clickable { paymentMethod = method }
                    ) {
                      Text(
                        method,
                        modifier = Modifier.padding(vertical = 6.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                      )
                    }
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (remainingBalance > 0.0) {
                  PaymentPromiseField(promisedDate, appLanguage == com.example.data.model.AppLanguage.URDU) { promisedDate = it }
                }

                // Sync with Inventory Checkbox
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { syncWithInventory = !syncWithInventory }
                ) {
                  Checkbox(
                    checked = syncWithInventory,
                    onCheckedChange = { syncWithInventory = it },
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                  )
                  Text(t("Deduct sold items from stock", "فروخت شدہ اشیا اسٹاک سے کم کریں"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                  value = note,
                  onValueChange = { note = it },
                  label = { Text(t("Note (optional)", "نوٹ (اختیاری)")) },
                  placeholder = { Text(t("Add any instructions", "ضروری ہدایات شامل کریں")) },
                  textStyle = InputFieldStyles.textStyle,
                  colors = InputFieldStyles.colors(),
                  modifier = Modifier.fillMaxWidth(),
                  singleLine = true
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        fun saveAndShare(afterSave: (Invoice) -> Unit = {}) {
          if (savingInvoice) return
          val requiresCustomer = remainingBalance > 0 && customerName.isBlank()
          if (requiresCustomer || billItems.isEmpty()) {
            val message = if (requiresCustomer) t("Enter the customer name for a credit bill.", "ادھار بل کے لیے گاہک کا نام درج کریں۔")
              else t("Add at least one item to the bill.", "بل میں کم از کم ایک آئٹم شامل کریں۔")
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            return
          }
          val financialInputs = listOf(discountStr, extraChargesStr, taxRate) +
            if (isPaidManuallyEdited) listOf(paidAmountStr) else emptyList()
          if (amountPaid > grandTotal || discount > subtotal || financialInputs.any { input ->
            input.isNotBlank() && input.toDoubleOrNull()?.let { it.isFinite() && it >= 0 } != true
          }) {
            Toast.makeText(context, t("Check the amounts and tax rate.", "رقوم اور ٹیکس کی شرح چیک کریں۔"), Toast.LENGTH_SHORT).show()
            return
          }
          savingInvoice = true
          onSaveInvoice(buildInvoiceObject(), billItems.toList(), syncWithInventory) { saved ->
            savingInvoice = false
            if (saved != null) {
              afterSave(saved)
              onDismiss()
            }
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(enabled = !savingInvoice, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp), onClick = {
              saveAndShare { com.example.util.ThermalReceiptImage.share(context, it, businessProfile, currencySymbol) }
            }) { Text("WhatsApp", maxLines = 1) }
            OutlinedButton(enabled = !savingInvoice, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp), onClick = {
              saveAndShare { InvoicePrintExportUtils.generateAndShareInvoicePdf(context, it, businessProfile, currencySymbol) }
            }) { Text("PDF", maxLines = 1) }
            OutlinedButton(enabled = !savingInvoice, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp), onClick = {
              saveAndShare { InvoicePrintExportUtils.generateAndShareInvoiceImage(context, it, businessProfile, currencySymbol) }
            }) { Text(t("Image", "تصویر"), maxLines = 1) }
          }
          Button(enabled = !savingInvoice, modifier = Modifier.fillMaxWidth(), onClick = { saveAndShare() }) {
            Text(if (savingInvoice) t("Saving…", "محفوظ ہو رہا ہے…") else if (isEditing) t("Update bill", "بل اپڈیٹ کریں") else t("Save bill", "بل محفوظ کریں"))
          }
        }
      }
    }
  }
}
