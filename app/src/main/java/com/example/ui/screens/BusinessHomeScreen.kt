package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.business.BusinessLibrary
import com.example.business.isServiceItem
import com.example.business.isCatalogOffer
import com.example.business.regularPriceBeforeSale
import com.example.business.topSellingCatalogProducts
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.*
import com.example.ui.FinanceUiState
import com.example.ui.components.HomePromoBannerSlider
import com.example.ui.components.HomeExperiencePrefs
import org.json.JSONObject
import java.util.Locale

private val StoreGreen = Color(0xFF086B43)
private val StoreMint = Color(0xFFEAF6EE)

@Composable
fun BusinessHomeScreen(
  uiState: FinanceUiState,
  onSendClick: () -> Unit,
  onReceiveClick: () -> Unit,
  onStockClick: () -> Unit,
  onBillsClick: () -> Unit,
  onBillingClick: () -> Unit = {},
  onServicesClick: () -> Unit = {},
  onFilterSelected: (com.example.ui.FilterCategory) -> Unit,
  onSearchQueryChanged: (String) -> Unit,
  onTransactionClick: (Transaction) -> Unit,
  onAddNewClick: () -> Unit,
  onOpenFbrTaxReport: () -> Unit = {},
  onOpenTrialLock: () -> Unit = {},
  onSelectBusinessCategory: (com.example.ui.components.BusinessCategoryItem) -> Unit = {},
  modifier: Modifier = Modifier,
  onPosClick: () -> Unit = {},
  onReportsClick: () -> Unit = {},
  onBusinessSetup: () -> Unit = {},
  onAddToCart: (Long) -> Unit = {},
  onAddProduct: () -> Unit = {},
  onSaveCategory: (String, String?) -> Unit = { _, _ -> },
  onDeleteCategory: (String) -> Unit = {},
  onLoadDemoCatalog: () -> Unit = {}
) {
  val urdu = uiState.appLanguage == AppLanguage.URDU
  val demoProductsEnabled = HomeExperiencePrefs.enabled(LocalContext.current, HomeExperiencePrefs.DEMO_ENABLED, true)
  fun t(en: String, ur: String) = if (urdu) ur else en
  var query by rememberSaveable { mutableStateOf("") }
  var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
  var manageCategories by remember { mutableStateOf(false) }
  var editingCategory by remember { mutableStateOf<String?>(null) }
  var categoryName by remember { mutableStateOf("") }
  var showCategoryEditor by remember { mutableStateOf(false) }
  var categoryToRemove by remember { mutableStateOf<String?>(null) }
  val hidden = uiState.businessRecords.filter { it.kind == "CATALOG_CATEGORY" && it.archived }.map { it.title.lowercase(Locale.ROOT) }.toSet()
  val savedCategories = uiState.businessRecords.filter { it.kind == "CATALOG_CATEGORY" && !it.archived }.map { it.title }
  val mainDepartments = listOf(
    "Grocery", "Fresh & Frozen", "Snacks & Beverages", "Personal Care",
    "Household", "Baby Care", "Electronics", "Clothing",
    "Home & Kitchen", "Stationery & Toys"
  )
  val categories = (mainDepartments + savedCategories + uiState.inventoryItems.map { it.category.trim() }.filter { it.isNotBlank() })
    .distinctBy { it.lowercase(Locale.ROOT) }.filterNot { it.lowercase(Locale.ROOT) in hidden }.sortedBy { it.lowercase(Locale.ROOT) }
  val products = remember(uiState.inventoryItems) {
    uiState.inventoryItems.filter { it.salePrice > 0.0 && !it.isServiceItem() &&
      !BusinessLibrary.details(it.detailsJson).optBoolean("archived") }
  }
  val term = query.trim()
  val filtered = remember(products, term) {
    products.filter { item ->
      if (term.isEmpty()) !item.category.equals("Uncategorized", true) else {
        val details = BusinessLibrary.details(item.detailsJson)
        listOf(item.name, item.category, item.barcode, details.optString("brand"), details.optString("nameEnglish"),
          details.optString("nameUrdu"), details.optString("urduName")).any { it.contains(term, ignoreCase = true) }
      }
    }
  }
  val serviceResults = remember(uiState.services, uiState.features.services, term) {
    if (!uiState.features.services || term.isEmpty()) emptyList()
    else uiState.services.filter { service ->
      listOf(service.name, service.urduName, service.businessCategory, service.description, service.serviceType)
        .any { it.contains(term, ignoreCase = true) }
    }
  }
  val offers = remember(products) { products.filter(InventoryItem::isCatalogOffer) }
  val bestSellers = remember(products, uiState.invoices, uiState.businessRecords) {
    topSellingCatalogProducts(products, uiState.invoices, uiState.businessRecords)
  }
  val displayProducts = remember(products, filtered, selectedCategory) {
    val category = selectedCategory
    if (category == null) filtered else products.filter { categoryMatchesDepartment(it.category, category) }
  }

  if (selectedCategory != null) BackHandler { selectedCategory = null }

  LazyColumn(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)) {
    item {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          Column(Modifier.weight(1f)) {
            Text(t("Shop by category", "کیٹیگری کے مطابق خریداری"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(uiState.businessProfile.businessName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          FilledTonalIconButton(onClick = onBusinessSetup) { Icon(Icons.Default.Tune, t("Customize shop", "دکان کی ترتیب")) }
        }
      }
      item {
        OutlinedTextField(value = query, onValueChange = { query = it; if (it.isNotBlank()) selectedCategory = null }, modifier = Modifier.fillMaxWidth().testTag("home_catalog_search"),
          singleLine = true, maxLines = 1, shape = RoundedCornerShape(24.dp), placeholder = { Text(t("Search products, brands or services...", "مصنوعات، برانڈ یا سروس تلاش کریں..."), maxLines = 1, overflow = TextOverflow.Ellipsis) },
          leadingIcon = { Icon(Icons.Default.Search, null) }, trailingIcon = { if(query.isNotEmpty()) IconButton(onClick={query=""}) { Icon(Icons.Default.Close,t("Clear search","تلاش صاف کریں")) } })
      }
      if (term.isBlank() && selectedCategory == null) item {
        HomePromoBannerSlider(appMode = uiState.appMode, isUrdu = urdu, onPosClick = onPosClick,
          onProductsClick = onStockClick, onServicesClick = onServicesClick, onKhataClick = onBillingClick,
          bannerImageUri = uiState.businessProfile.bannerImageUri)
      }
      if (term.isBlank()) item {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          Text(t("Categories", "کیٹیگریز"), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
          TextButton(onClick = { manageCategories = true }) { Text(t("Category settings", "کیٹیگری سیٹنگز")) }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text(t("All", "تمام")) })
          categories.forEach { category ->
            FilterChip(selected = selectedCategory == category, onClick = { selectedCategory = category },
              label = { Text(categoryLabel(category, urdu), maxLines = 1) })
          }
        }
      }
      if (uiState.features.products && term.isBlank() && selectedCategory == null) {
        item(key = "top-selling") {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(t("Top sellers", "سب سے زیادہ فروخت"), style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold, modifier = Modifier.testTag("home_top_sellers"))
            Text(t("Ranked by number of bills after returns", "واپسی کے بعد بلوں کی تعداد کے مطابق"),
              style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (bestSellers.isEmpty()) Text(t("Top sellers appear after your first sale.", "پہلی فروخت کے بعد مصنوعات یہاں دکھائی دیں گی۔"),
              style = MaterialTheme.typography.bodyMedium)
            else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              bestSellers.take(10).forEach { sale ->
                StoreProductCard(sale.item, uiState.currencySymbol, urdu, { onAddToCart(sale.item.id) }, Modifier.width(160.dp))
              }
            }
          }
        }
        item(key = "catalog-offers") {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(t("On sale", "رعایتی اشیا"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
              modifier = Modifier.testTag("home_on_sale"))
            if (offers.isEmpty()) Text(t("Mark products as on sale in Edit product.", "سامان کی ترمیم میں رعایت فعال کریں۔"),
              style = MaterialTheme.typography.bodyMedium)
            else LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(offers, key = { it.id }) { item ->
                StoreProductCard(item, uiState.currencySymbol, urdu, { onAddToCart(item.id) }, Modifier.width(160.dp))
              }
            }
          }
        }
      }
      if (demoProductsEnabled && filtered.isNotEmpty() && term.isBlank() && selectedCategory == null) item {
        OutlinedButton(onClick = onLoadDemoCatalog, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Default.Storefront, null)
          Spacer(Modifier.width(8.dp))
          Text(t("Load sample products for all categories", "تمام کیٹیگریز کے نمونہ پروڈکٹس لوڈ کریں"))
        }
      }
      if (term.isNotEmpty()) {
        if (filtered.isEmpty() && serviceResults.isEmpty()) item {
          EmptyList(t("No matches found", "کوئی نتیجہ نہیں ملا"),
            t("Try another name, brand or barcode.", "کوئی اور نام، برانڈ یا بارکوڈ تلاش کریں۔"), Icons.Default.Search)
        }
        items(filtered, key = { "search-product-${it.id}" }) { product ->
          StoreProductCard(product, uiState.currencySymbol, urdu, { onAddToCart(product.id) },
            Modifier.fillMaxWidth(), detailed = true)
        }
        items(serviceResults, key = { "search-service-${it.id}" }) { service ->
          ListTile(if (urdu) service.urduName.ifBlank { service.name } else service.name,
            t("Open service catalog", "سروس کیٹلاگ کھولیں"), Icons.Default.Handyman,
            uiState.money(service.effectivePrice), click = onServicesClick)
        }
      } else if (selectedCategory != null) {
        if (displayProducts.isEmpty()) item {
          Text(t("No products in this category yet.", "اس کیٹیگری میں ابھی پروڈکٹس موجود نہیں۔"),
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(displayProducts, key = { "category-product-${it.id}" }) { product ->
          StoreProductCard(product, uiState.currencySymbol, urdu, { onAddToCart(product.id) }, Modifier.fillMaxWidth(), detailed = true)
        }
      } else if (filtered.isEmpty()) {
        item {
          Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(t("Your catalogue is ready to customize", "آپ کا کیٹلاگ ترتیب دینے کے لیے تیار ہے"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(t("Add your own products, categories, prices, stock and HD photos. They will appear here automatically.", "اپنی مصنوعات، کیٹیگریز، قیمتیں، اسٹاک اور HD تصاویر شامل کریں۔ وہ خود بخود یہاں نظر آئیں گی۔"), style = MaterialTheme.typography.bodyMedium)
              if (demoProductsEnabled) Button(onClick = onLoadDemoCatalog, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Storefront, null); Spacer(Modifier.width(6.dp)); Text(t("Load sample products", "نمونہ پروڈکٹس لوڈ کریں")) }
              OutlinedButton(onClick = onAddProduct, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text(t("Add your own product", "اپنی پروڈکٹ شامل کریں")) }
            }
          }
        }
      } else {
        val grouped = filtered.groupBy { it.category }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
        grouped.forEach { (category, itemsInCategory) ->
          item(key = "category-$category") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(categoryLabel(category, urdu), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                TextButton(onClick = { selectedCategory = category }) { Text(t("See All →", "سب دیکھیں ←")) }
              }
              Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsInCategory.take(8).forEach { product -> StoreProductCard(product, uiState.currencySymbol, urdu, { onAddToCart(product.id) }, Modifier.width(154.dp)) }
              }
            }
          }
        }
      }
  }

  if (manageCategories) AlertDialog(onDismissRequest = { manageCategories = false },
    title = { Text(t("Manage categories", "کیٹیگریز کی ترتیب")) },
    text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Button(onClick = { editingCategory = null; categoryName = ""; showCategoryEditor = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Text(t("Add category", "کیٹیگری شامل کریں")) }
      categories.forEach { name -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f))
        IconButton(onClick = { editingCategory = name; categoryName = name; showCategoryEditor = true }) { Icon(Icons.Default.Edit, t("Edit", "ترمیم")) }
        IconButton(onClick = { categoryToRemove = name }) { Icon(Icons.Default.Delete, t("Delete", "حذف"), tint = MaterialTheme.colorScheme.error) }
      } }
    } }, confirmButton = { TextButton(onClick = { manageCategories = false }) { Text(t("Done", "مکمل")) } })

  categoryToRemove?.let { name ->
    AlertDialog(onDismissRequest = { categoryToRemove = null },
      title = { Text(t("Remove category?", "کیٹیگری ہٹائیں؟")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(name, fontWeight = FontWeight.SemiBold)
          Text(t("Products in this category will move to Uncategorized.", "اس کیٹیگری کی مصنوعات غیر درجہ بند فہرست میں منتقل ہو جائیں گی۔"))
        }
      },
      confirmButton = { TextButton(onClick = { onDeleteCategory(name); categoryToRemove = null }) {
        Text(t("Remove category", "کیٹیگری ہٹائیں"), color = MaterialTheme.colorScheme.error)
      } },
      dismissButton = { TextButton(onClick = { categoryToRemove = null }) { Text(t("Cancel", "منسوخ کریں")) } })
  }

  if (showCategoryEditor) AlertDialog(onDismissRequest = { showCategoryEditor = false },
    title = { Text(if (editingCategory == null) t("Add category", "کیٹیگری شامل کریں") else t("Edit category", "کیٹیگری تبدیل کریں")) },
    text = { OutlinedTextField(value = categoryName, onValueChange = { categoryName = it }, singleLine = true, label = { Text(t("Category name", "کیٹیگری کا نام")) }) },
    confirmButton = { TextButton(onClick = { if (categoryName.isNotBlank()) { onSaveCategory(categoryName.trim(), editingCategory); showCategoryEditor = false } }) { Text(t("Save", "محفوظ کریں")) } },
    dismissButton = { TextButton(onClick = { showCategoryEditor = false }) { Text(t("Cancel", "منسوخ")) } })
}

private fun categoryMatchesDepartment(productCategory: String, selected: String): Boolean {
  if (productCategory.equals(selected, true)) return true
  val c = productCategory.lowercase(Locale.ROOT)
  val d = selected.lowercase(Locale.ROOT)
  val aliases = mapOf(
    "grocery" to listOf("grocery", "kiryana", "grain", "rice", "pulses", "oil", "ghee", "spice", "dairy", "dry fruit"),
    "fresh & frozen" to listOf("fruit", "vegetable", "meat", "seafood", "frozen", "bakery", "cake"),
    "snacks & beverages" to listOf("snack", "beverage", "drink", "noodle", "chocolate"),
    "personal care" to listOf("personal care", "beauty", "skincare", "cosmetic", "hair", "perfume"),
    "household" to listOf("household", "clean", "detergent", "tissue", "disposable"),
    "baby care" to listOf("baby", "diaper", "maternity"),
    "electronics" to listOf("electronic", "computer", "appliance", "accessor"),
    "clothing" to listOf("clothing", "garment", "fashion", "footwear", "shoe", "bag"),
    "home & kitchen" to listOf("home", "kitchen", "crockery", "furniture", "glassware"),
    "stationery & toys" to listOf("stationery", "toy", "book", "game", "pet", "medical", "medicine")
  )
  return aliases[d]?.any { it in c } == true
}

@Composable
private fun StoreProductCard(item: InventoryItem, currency: String, urdu: Boolean, onAdd: () -> Unit, modifier: Modifier = Modifier, detailed: Boolean = false) {
  val details = remember(item.detailsJson) { runCatching { JSONObject(item.detailsJson) }.getOrDefault(JSONObject()) }
  val photo = details.optString("imageUri").takeIf { it.isNotBlank() }
  val demoPhoto = demoProductImage(item)
  val rawName = item.name.removePrefix(item.icon).trim()
  val englishTitle = rawName.substringBefore(" / ").ifBlank { rawName }
  val urduTitle = details.optString("nameUrdu").ifBlank { rawName.substringAfter(" / ", englishTitle) }
  val title = if (urdu) urduTitle else englishTitle
  Card(modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(2.dp)) {
    Column(Modifier.padding(if (detailed) 14.dp else 9.dp), verticalArrangement = Arrangement.spacedBy(if (detailed) 10.dp else 5.dp)) {
      val isOnSale = item.isCatalogOffer()
      Box { if(photo!=null||demoPhoto!=null)AsyncImage(model=photo?:demoPhoto,contentDescription=title,contentScale=ContentScale.Crop,modifier=Modifier.fillMaxWidth().height(if(detailed)228.dp else 132.dp).clip(RoundedCornerShape(12.dp))) else Box(Modifier.fillMaxWidth().height(if(detailed)228.dp else 132.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Text(item.icon,fontSize=42.sp)}
      if(isOnSale)Surface(Modifier.align(Alignment.TopEnd).padding(7.dp),shape=RoundedCornerShape(50),color=MaterialTheme.colorScheme.primary){Text(if(urdu)"سیل" else "SALE",Modifier.padding(horizontal=10.dp,vertical=5.dp),color=Color.White,fontWeight=FontWeight.ExtraBold)} }
      Text(title, style = if (detailed) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = if (detailed) 3 else 2, overflow = TextOverflow.Ellipsis)
      if (isOnSale) item.regularPriceBeforeSale()?.let { previous ->
        Text(String.format(Locale.US, "%s %,.2f", currency, previous), color = MaterialTheme.colorScheme.onSurfaceVariant,
          textDecoration = TextDecoration.LineThrough, style = MaterialTheme.typography.labelSmall)
      }
      Text(String.format(Locale.US, "%s %,.2f / %s", currency, item.salePrice, item.unit), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.bodyMedium)
      Text(String.format(Locale.US, if (urdu) "اسٹاک: %s %s" else "Stock: %s %s", item.currentStock, item.unit), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Button(onClick = onAdd, enabled = item.currentStock > 0, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp)) {
        Icon(Icons.Default.AddShoppingCart, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(5.dp)); Text(if (urdu) "کارٹ میں شامل" else "Add to Cart", maxLines = 1)
      }
    }
  }
}

private fun demoProductImage(item: InventoryItem): Int? {
  val text = "${item.name} ${item.category}".lowercase(Locale.ROOT)
  return when {
    "tomato" in text || "ٹماٹر" in text -> com.example.R.drawable.af_demo_tomatoes
    "onion" in text || "پیاز" in text -> com.example.R.drawable.af_demo_onions
    "chicken" in text || "meat" in text || "beef" in text || "گوشت" in text -> com.example.R.drawable.af_demo_chicken
    "banana" in text || "fruit" in text || "سیب" in text || "کیلے" in text -> com.example.R.drawable.af_demo_bananas
    "bakery" in text || "bread" in text || "cake" in text || "بیکری" in text -> com.example.R.drawable.af_demo_bakery
    "dry fruit" in text || "almond" in text || "pistachio" in text || "بادام" in text -> com.example.R.drawable.af_demo_dryfruits
    "spice" in text || "masala" in text || "مرچ" in text || "ہلدی" in text -> com.example.R.drawable.af_demo_spices
    "snack" in text || "beverage" in text || "biscuit" in text || "chips" in text || "چپس" in text -> com.example.R.drawable.af_demo_snacks
    "personal care" in text || "beauty" in text || "shampoo" in text || "soap" in text || "face wash" in text -> com.example.R.drawable.af_demo_personalcare
    "household" in text || "detergent" in text || "tissue" in text || "dishwash" in text -> com.example.R.drawable.af_demo_household
    "baby" in text || "diaper" in text || "بچوں" in text || "ڈائپر" in text -> com.example.R.drawable.af_demo_babycare
    "electronics" in text || "charger" in text || "earbud" in text || "bulb" in text || "mobile" in text || "computer" in text || "laptop" in text -> com.example.R.drawable.af_demo_electronics
    "clothing" in text || "garment" in text || "fashion" in text || "shirt" in text || "jeans" in text || "کپڑے" in text -> com.example.R.drawable.af_demo_fashion
    "home & kitchen" in text || "kitchen" in text || "cookware" in text || "dinner set" in text -> com.example.R.drawable.af_demo_kitchen
    "stationery" in text || "toy" in text || "notebook" in text || "pen pack" in text || "اسٹیشنری" in text -> com.example.R.drawable.af_demo_stationery
    "vegetable" in text || "سبزی" in text -> com.example.R.drawable.af_demo_tomatoes
    "onion" in text || "پیاز" in text -> com.example.R.drawable.af_demo_onions
    "chicken" in text || "meat" in text || "beef" in text || "گوشت" in text -> com.example.R.drawable.af_demo_chicken
    "banana" in text || "fruit" in text || "سیب" in text || "کیلے" in text -> com.example.R.drawable.af_demo_bananas
    "bakery" in text || "bread" in text || "cake" in text || "بیکری" in text -> com.example.R.drawable.af_demo_bakery
    "dry fruit" in text || "almond" in text || "pistachio" in text || "بادام" in text -> com.example.R.drawable.af_demo_dryfruits
    "spice" in text || "masala" in text || "مرچ" in text || "ہلدی" in text -> com.example.R.drawable.af_demo_spices
    "garment" in text || "cloth" in text || "fashion" in text || "clothing" in text -> com.example.R.drawable.af_demo_fashion
    "mobile" in text || "electronic" in text || "computer" in text || "laptop" in text -> com.example.R.drawable.af_demo_electronics
    "grocery" in text || "karyana" in text || "general" in text -> com.example.R.drawable.af_demo_grocery
    else -> null
  }
}

private fun categoryLabel(name: String, urdu: Boolean): String {
  if (!urdu) return name
  return when (name.lowercase(Locale.ROOT)) {
    "grocery" -> "کریانہ"; "fresh & frozen" -> "تازہ اور منجمد اشیاء"; "snacks & beverages" -> "سنیکس اور مشروبات"
    "personal care" -> "ذاتی نگہداشت"; "baby care" -> "بچوں کی اشیاء"; "electronics" -> "الیکٹرانکس"
    "home & kitchen" -> "گھر اور کچن"; "stationery & toys" -> "اسٹیشنری اور کھلونے"; "household" -> "گھریلو اشیاء"; "bakery" -> "بیکری"; "cakes" -> "کیک"
    "fruit" -> "پھل"; "vegetables" -> "سبزیاں"; "meat" -> "گوشت"; "seafood" -> "سمندری خوراک"
    "dry fruits" -> "خشک میوہ جات"; "spices" -> "مصالحہ جات"; "dairy" -> "ڈیری"
    "beverages" -> "مشروبات"; "snacks" -> "سنیکس"; "beauty" -> "بیوٹی"; "skincare" -> "جلد کی دیکھ بھال"
    "clothing" -> "کپڑے"; "footwear" -> "جوتے"
    "computers" -> "کمپیوٹر"; "accessories" -> "لوازمات"; "uncategorized" -> "غیر درجہ بند"
    else -> name
  }
}

private fun categoryEmoji(name: String): String = when {
  name.contains("grocery", true) || name.contains("general", true) -> "🛒"
  name.contains("fresh", true) || name.contains("frozen", true) -> "🥬"
  name.contains("snacks", true) || name.contains("beverage", true) -> "🥤"
  name.contains("personal", true) -> "🧴"
  name.contains("baby", true) -> "🍼"
  name.contains("home", true) || name.contains("kitchen", true) -> "🍽️"
  name.contains("stationery", true) || name.contains("toy", true) -> "🧸"
  name.contains("bakery", true) || name.contains("cake", true) -> "🥐"
  name.contains("fruit", true) -> "🍎"
  name.contains("veget", true) -> "🥦"
  name.contains("meat", true) || name.contains("chicken", true) || name.contains("beef", true) -> "🥩"
  name.contains("dry", true) || name.contains("nut", true) -> "🥜"
  name.contains("spice", true) || name.contains("masala", true) -> "🌶️"
  name.contains("cloth", true) || name.contains("fashion", true) || name.contains("garment", true) -> "👕"
  name.contains("mobile", true) || name.contains("electronic", true) || name.contains("computer", true) -> "📱"
  name.contains("beauty", true) || name.contains("cosmetic", true) -> "💄"
  name.contains("service", true) -> "🛠️"
  else -> "📦"
}
