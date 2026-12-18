package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.data.model.*
import com.example.ui.*
import com.example.ui.dialogs.ThermalSlipDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONObject

internal val Cream = Color(0xFFFFFBF5)
internal val Forest = Color(0xFF166534)
internal val Mint = Color(0xFFE4F3E9)
internal val Peach = Color(0xFFFFEDD8)
internal val Ink = Color(0xFF172C24)
internal fun FinanceUiState.word(en: String, ur: String) = if (appLanguage == AppLanguage.URDU) ur else en
internal fun FinanceUiState.money(amount: Double) = String.format(Locale.US, "%s %,.2f", currencySymbol, amount)

@Composable
internal fun PremiumPage(title: String, subtitle: String, icon: ImageVector,
  modifier: Modifier = Modifier, action: String = "", onAction: () -> Unit = {},
  footer: @Composable () -> Unit = {}, body: LazyListScope.() -> Unit) {
  Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
      Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer) { Icon(icon, null, Modifier.padding(12.dp).size(24.dp), tint = MaterialTheme.colorScheme.primary) }
      Spacer(Modifier.width(12.dp))
      Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (action.isNotEmpty()) FilledTonalIconButton(onClick = onAction) { Icon(if (action.contains("export", true) || action.contains("download", true)) Icons.Default.FileDownload else Icons.Default.Add, action) }
    }
    LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("premium-page-list"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp), content = body)
    footer()
  }
}

@Composable
internal fun SearchBox(value: String, placeholder: String, changed: (String) -> Unit) {
  OutlinedTextField(value, changed, modifier = Modifier.fillMaxWidth(), singleLine = true,
    placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium) },
    leadingIcon = { Icon(Icons.Default.Search, null) }, shape = RoundedCornerShape(24.dp),
    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
      unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant))
}

@Composable
internal fun PremiumButton(text: String, click: () -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) {
  Button(onClick = click, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 54.dp),
    shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
    Icon(Icons.Default.Add, null, Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)); Text(text, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
internal fun ListTile(title: String, subtitle: String, icon: ImageVector, trailing: String = "",
  tint: Color = Color.Unspecified, click: (() -> Unit)? = null, leadingEmoji: String = "", imageUri: String = "",
  controls: @Composable RowScope.() -> Unit = {}) {
  val shape = RoundedCornerShape(20.dp)
  val border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  val container = MaterialTheme.colorScheme.surface
  val tile: @Composable () -> Unit = {
    Column(Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(14.dp), color = if (tint == Color.Unspecified) MaterialTheme.colorScheme.primaryContainer else tint) {
          if (imageUri.isNotBlank()) {
            AsyncImage(model=imageUri,contentDescription=title,contentScale=ContentScale.Crop,modifier=Modifier.size(48.dp))
          } else if (leadingEmoji.isNotBlank()) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
              Text(leadingEmoji, fontSize = 25.sp)
            }
          } else {
            Icon(icon, null, Modifier.padding(12.dp).size(24.dp), tint = MaterialTheme.colorScheme.primary)
          }
        }
        Column(Modifier.weight(1f)) {
          Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
          if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (trailing.isNotEmpty()) Text(trailing, Modifier.widthIn(max = 140.dp), fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
          textAlign = androidx.compose.ui.text.style.TextAlign.End)
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically, content = controls)
    }
  }
  if (click == null) Surface(Modifier.fillMaxWidth(), shape, container, border = border, content = tile)
  else Surface(click, Modifier.fillMaxWidth(), shape = shape, color = container, border = border, content = tile)
}

@Composable
internal fun Metric(title: String, value: String, tint: Color = Color.Unspecified, modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  val dark = colors.surface.luminance() < .35f
  val useTheme = tint == Color.Unspecified || dark
  Surface(modifier = modifier, shape = RoundedCornerShape(20.dp),
    color = if (useTheme) colors.primaryContainer else tint,
    contentColor = if (useTheme) colors.onPrimaryContainer else colors.onSurface) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(title, style = MaterialTheme.typography.labelMedium)
      Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
internal fun FilterRow(labels: List<String>, selected: Int, changed: (Int) -> Unit) {
  Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    labels.forEachIndexed { i, label -> FilterChip(selected == i, { changed(i) }, label = { Text(label) }, shape = RoundedCornerShape(14.dp)) }
  }
}

@Composable
internal fun EmptyList(title: String, hint: String, icon: ImageVector) {
  Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
    Column(Modifier.padding(vertical = 22.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Icon(icon, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
      Text(title, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
      Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
  }
}

@Composable
internal fun AdvancedButton(state: FinanceUiState, click: () -> Unit) {
  TextButton(onClick = click, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Tune, null); Spacer(Modifier.width(8.dp)); Text(state.word("More tools & detailed view", "مزید ٹولز اور تفصیلی منظر")) }
}

@Composable
private fun StockToolTile(title:String,icon:ImageVector,onClick:()->Unit,modifier:Modifier=Modifier) {
  Surface(onClick=onClick,modifier=modifier.heightIn(min=58.dp),shape=RoundedCornerShape(18.dp),
    color=MaterialTheme.colorScheme.primaryContainer.copy(alpha=.42f),
    border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
    Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
      Icon(icon,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(21.dp))
      Text(title,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onSurface,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
  }
}

@Composable
fun InventoryScreen(
  uiState: FinanceUiState,
  onAddItemClick: () -> Unit,
  onEditItemClick: (InventoryItem) -> Unit,
  onQuickAdjustClick: (InventoryItem) -> Unit,
  onDownloadStockClick: () -> Unit,
  onUploadStockClick: () -> Unit,
  onOpenIndustryCatalog: () -> Unit = {},
  onDeleteItem: (InventoryItem) -> Unit = {},
  onCorrectMovement: (String,Double,(String?)->Unit)->Unit={_,_,done->done("Not available")},
  onRemoveMovement: (String,(String?)->Unit)->Unit={_,done->done("Not available")},
  onAddToCart: (InventoryItem) -> Unit = {},
  onUpdateCartQty: (Long, Double) -> Unit = { _, _ -> },
  onClearCart: () -> Unit = {},
  onGoToPos: () -> Unit = {},
  onLoadDemoCatalog: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  var advanced by rememberSaveable { mutableStateOf(false) }
  var toolsExpanded by rememberSaveable { mutableStateOf(false) }
  var search by rememberSaveable { mutableStateOf("") }
  var filter by rememberSaveable { mutableIntStateOf(0) }
  var selectedProductId by rememberSaveable { mutableStateOf(0L) }
  var selectedMovement by remember { mutableStateOf<com.example.business.StockMovement?>(null) }
  var editingMovement by remember { mutableStateOf<com.example.business.StockMovement?>(null) }
  var removingMovement by remember { mutableStateOf<com.example.business.StockMovement?>(null) }
  var movementQuantity by remember { mutableStateOf("") }
  var movementError by remember { mutableStateOf("") }
  var categoryFilter by rememberSaveable { mutableStateOf("") }
  var sortMode by rememberSaveable { mutableIntStateOf(0) }
  var sortMenuOpen by remember { mutableStateOf(false) }
  var insightsExpanded by rememberSaveable { mutableStateOf(false) }
  var showMovementProductPicker by remember { mutableStateOf(false) }
  var movementProductSearch by rememberSaveable { mutableStateOf("") }
  val context = LocalContext.current
  val isUrdu = uiState.appLanguage == AppLanguage.URDU
  val products = uiState.inventoryItems.filter { !it.barcode.startsWith("SRV-") }
  val categoryOptions = products.map { product ->
    val detail = runCatching { JSONObject(product.detailsJson) }.getOrDefault(JSONObject())
    (if (isUrdu) detail.optString("categoryUrdu", product.category) else detail.optString("categoryEnglish", product.category)).trim()
  }.filter { it.isNotBlank() }.distinct().sorted()
  val visible = products.filter { product ->
    val detail = runCatching { JSONObject(product.detailsJson) }.getOrDefault(JSONObject())
    val localized = if (isUrdu) detail.optString("nameUrdu", detail.optString("urduName", product.name)) else detail.optString("nameEnglish", product.name)
    val localizedCategory = if (isUrdu) detail.optString("categoryUrdu", product.category) else detail.optString("categoryEnglish", product.category)
    (search.isBlank() || localized.contains(search, true) || product.name.contains(search, true) || product.barcode.contains(search, true) || localizedCategory.contains(search, true) || product.category.contains(search, true) || product.supplierName.contains(search, true)) &&
      (categoryFilter.isBlank() || localizedCategory.equals(categoryFilter, true) || product.category.equals(categoryFilter, true)) &&
      (filter == 0 || (filter == 1 && product.currentStock > 0 && product.currentStock <= product.lowStockThreshold) || (filter == 2 && product.currentStock <= 0.0))
  }
  val displayed = when (sortMode) {
    1 -> visible.sortedBy { it.name.lowercase(Locale.ROOT) }
    2 -> visible.sortedBy { it.currentStock }
    3 -> visible.sortedByDescending { it.currentStock }
    4 -> visible.sortedByDescending { it.currentStock * it.costPrice }
    else -> visible.sortedBy { it.name.lowercase(Locale.ROOT) }
  }
  val lowCount = products.count { it.currentStock > 0 && it.currentStock <= it.lowStockThreshold }
  val outCount = products.count { it.currentStock <= 0 }
  val units = products.sumOf { it.currentStock }
  val costValue = products.sumOf { it.currentStock * it.costPrice }
  val retailValue = products.sumOf { it.currentStock * it.salePrice }
  val potentialMargin = retailValue - costValue
  val selected = products.firstOrNull { it.id == selectedProductId }

  selectedMovement?.let { movement ->
    val productName=products.firstOrNull { it.id==movement.itemId }?.name ?: uiState.word("Removed product","حذف شدہ پروڈکٹ")
    AlertDialog(onDismissRequest={selectedMovement=null},
      title={Text(uiState.word("Stock movement details","اسٹاک انٹری کی تفصیل"))},
      text={Column(verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Text(productName,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
        Text(uiState.word("Quantity: ${movement.quantity}","مقدار: ${movement.quantity}"),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
        Text(uiState.word("Reason: ${movement.reason}","وجہ: ${movement.reason}"))
        Text(uiState.word("Date: ${SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).format(Date(movement.createdAt))}","تاریخ: ${SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).format(Date(movement.createdAt))}"))
        Text(uiState.word("Recorded by: ${movement.createdBy}","درج کرنے والا: ${movement.createdBy}"))
        if(movement.documentId.isNotBlank()) Text(uiState.word("Reference: ${movement.documentId}","حوالہ: ${movement.documentId}"))
        if(movementError.isNotBlank()) Text(movementError,color=MaterialTheme.colorScheme.error)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick={movementQuantity=movement.quantity.toString();movementError="";editingMovement=movement}) { Icon(Icons.Default.Edit,null); Spacer(Modifier.width(5.dp)); Text(uiState.word("Edit","ترمیم")) }
          OutlinedButton(onClick={removingMovement=movement;movementError=""}) { Icon(Icons.Default.Delete,null); Spacer(Modifier.width(5.dp)); Text(uiState.word("Remove","ہٹائیں")) }
        }
        OutlinedButton(onClick={
          val product=products.firstOrNull { it.id==movement.itemId }
val date=SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).format(Date(movement.createdAt))
val reference=movement.documentId.ifBlank { "STK-"+movement.id.takeLast(8).uppercase(Locale.ROOT) }
runCatching {
  com.example.util.ThermalReceiptImage.shareSingleTransactionReceipt(
    context=context,
    title=uiState.word("Stock Movement Receipt","اسٹاک موومنٹ رسید"),
    businessName=uiState.businessProfile.businessName,
    receiptRef=reference,
    partyLabel=uiState.word("Product","پروڈکٹ"),
    partyName=productName,
    transactionLabel=uiState.word("Movement","اسٹاک کی تبدیلی"),
    transactionValue=uiState.word(if(movement.quantity>=0) "Stock received • ${movement.reason}" else "Stock issued • ${movement.reason}",if(movement.quantity>=0) "اسٹاک موصول • ${movement.reason}" else "اسٹاک جاری • ${movement.reason}"),
    amountLabel=uiState.word("Quantity","مقدار"),
    amount=String.format(Locale.US,"%s %,.2f",product?.unit ?: "",kotlin.math.abs(movement.quantity)),
    dateLabel=uiState.word("Date & time","تاریخ اور وقت"),
    date=date,
    accountLabel=uiState.word("Recorded by","درج کرنے والا"),
    account=movement.createdBy,
    detailsLabel=uiState.word("Reference","حوالہ"),
    details=reference,
    balanceLabel=uiState.word("Current stock","موجودہ اسٹاک"),
    balance=product?.let { "${it.currentStock} ${it.unit}" } ?: "",
    stamp=if(movement.quantity>=0) "STOCK IN" else "STOCK OUT",
    profile=uiState.businessProfile
  )
}.onFailure { android.widget.Toast.makeText(context,it.localizedMessage ?: "Unable to share receipt",android.widget.Toast.LENGTH_LONG).show() }
        },modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.Share,null); Spacer(Modifier.width(7.dp)); Text(uiState.word("Share details","تفصیل شیئر کریں")) }
      }},confirmButton={TextButton(onClick={selectedMovement=null;movementError=""}){Text(uiState.word("Close","بند کریں"))}})
  }

  editingMovement?.let { movement ->
    AlertDialog(onDismissRequest={editingMovement=null},title={Text(uiState.word("Correct stock quantity","اسٹاک مقدار درست کریں"))},
      text={Column { OutlinedTextField(movementQuantity,{movementQuantity=it},singleLine=true,label={Text(uiState.word("Correct quantity","درست مقدار"))}); if(movementError.isNotBlank()) Text(movementError,color=MaterialTheme.colorScheme.error) }},
      confirmButton={TextButton(onClick={val q=movementQuantity.toDoubleOrNull();if(q==null || !q.isFinite()) movementError=uiState.word("Enter a valid number","درست نمبر درج کریں") else onCorrectMovement(movement.id,q){err->if(err==null){editingMovement=null;selectedMovement=null;movementError=""}else movementError=err}}){Text(uiState.word("Save correction","تصحیح محفوظ کریں"))}},
      dismissButton={TextButton(onClick={editingMovement=null}){Text(uiState.word("Cancel","منسوخ"))}})
  }
  removingMovement?.let { movement ->
    AlertDialog(onDismissRequest={removingMovement=null},title={Text(uiState.word("Remove this stock entry?","اسٹاک انٹری ہٹائیں؟"))},
      text={Text(uiState.word("The stock effect will be reversed. The original entry remains in audit history.","اس انٹری کا اسٹاک اثر واپس ہوگا، اصل ریکارڈ ہسٹری میں محفوظ رہے گا۔"))},
      confirmButton={TextButton(onClick={onRemoveMovement(movement.id){err->if(err==null){removingMovement=null;selectedMovement=null;movementError=""}else{movementError=err;removingMovement=null}}}){Text(uiState.word("Confirm remove","ہٹانے کی تصدیق"))}},
      dismissButton={TextButton(onClick={removingMovement=null}){Text(uiState.word("Cancel","منسوخ"))}})
  }

  if (advanced) {
    BackHandler { advanced=false }
    val movements=uiState.stockMovements.sortedByDescending { it.createdAt }
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
      if (!showMovementProductPicker) TextButton(onClick={advanced=false;showMovementProductPicker=false},modifier=Modifier.padding(horizontal=16.dp,vertical=4.dp)){Icon(Icons.Default.ArrowBack,null);Spacer(Modifier.width(8.dp));Text(uiState.word("Back to stock overview","اسٹاک خلاصے پر واپس"))}
      PremiumPage(uiState.word("Stock movement history","اسٹاک کی مکمل تاریخ"),uiState.word("Every recorded stock increase, sale, adjustment and removal","اسٹاک میں ہر اضافہ، فروخت، تبدیلی اور اخراج"),Icons.Default.Warehouse,Modifier.weight(1f),
        action=uiState.word("Add movement","اسٹاک موومنٹ شامل کریں"),onAction={showMovementProductPicker=true}) {
        item { OutlinedButton(onClick=onDownloadStockClick,modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.FileDownload,null);Spacer(Modifier.width(7.dp));Text(uiState.word("Download stock list","اسٹاک لسٹ ڈاؤن لوڈ کریں"))} }
        item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
          Metric(uiState.word("Products","پروڈکٹس"),products.size.toString(),MaterialTheme.colorScheme.primaryContainer,Modifier.weight(1f))
          Metric(uiState.word("Movements","اسٹاک انٹریز"),movements.size.toString(),MaterialTheme.colorScheme.secondaryContainer,Modifier.weight(1f))
        } }
        item { SearchBox(search,uiState.word("Search product or movement","پروڈکٹ یا اسٹاک انٹری تلاش کریں")){search=it} }
        val filtered=movements.filter { movement -> val name=products.firstOrNull { it.id==movement.itemId }?.name.orEmpty();search.isBlank() || name.contains(search,true) || movement.reason.contains(search,true) || movement.documentId.contains(search,true) }
        if(filtered.isEmpty()) item { EmptyList(uiState.word("No stock movements found","اسٹاک انٹری نہیں ملی"),uiState.word("New stock activity will be listed here.","نئی اسٹاک سرگرمی یہاں نظر آئے گی۔"),Icons.Default.History) }
        filtered.groupBy { SimpleDateFormat("yyyy",Locale.ENGLISH).format(Date(it.createdAt)) }
          .toSortedMap(compareByDescending { it }).forEach { (year, yearMovements) ->
          item(key="stock-year-$year") { Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()) { Text(year,Modifier.padding(horizontal=15.dp,vertical=10.dp),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer) } }
          yearMovements.groupBy { SimpleDateFormat("MMMM",Locale.ENGLISH).format(Date(it.createdAt)) }.forEach { (month, monthMovements) ->
          item(key="stock-month-$year-$month") { Text("$month $year",Modifier.fillMaxWidth().padding(top=8.dp,bottom=2.dp),style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary) }
          items(monthMovements,key={it.id}) { movement ->
            val product=products.firstOrNull { it.id==movement.itemId }
            val date=SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).format(Date(movement.createdAt))
            ListTile(product?.name ?: uiState.word("Removed product","حذف شدہ پروڈکٹ"),"$date • ${movement.reason} • ${movement.createdBy}",Icons.Default.Inventory2,
              (if(movement.quantity>=0) "+" else "")+String.format(Locale.US,"%.2f",movement.quantity),if(movement.quantity<0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
              click={selectedMovement=movement})
          }
          }
        }
      }
      if(showMovementProductPicker) {
        BackHandler { showMovementProductPicker=false }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
          Row(Modifier.fillMaxWidth().padding(horizontal=16.dp, vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={showMovementProductPicker=false}) { Icon(Icons.Default.ArrowBack,contentDescription=uiState.word("Back","واپس")) }
            Column(Modifier.weight(1f)) {
              Text(uiState.word("Add stock movement","اسٹاک موومنٹ شامل کریں"),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
              Text(uiState.word("Choose the product to adjust its stock","اسٹاک تبدیل کرنے کے لیے پروڈکٹ منتخب کریں"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
          if(products.isEmpty()) {
            EmptyList(uiState.word("No products available","کوئی پروڈکٹ موجود نہیں"),uiState.word("Add a product before recording a stock movement.","اسٹاک موومنٹ درج کرنے سے پہلے پروڈکٹ شامل کریں۔"),Icons.Default.Inventory2)
          } else {
            SearchBox(movementProductSearch,uiState.word("Search product or barcode","پروڈکٹ یا بارکوڈ تلاش کریں")) { movementProductSearch=it }
            val movementProducts=products.filter { product -> val detail=runCatching { JSONObject(product.detailsJson) }.getOrDefault(JSONObject()); val localizedName=if(isUrdu) detail.optString("nameUrdu",detail.optString("urduName",product.name)) else detail.optString("nameEnglish",product.name); val localizedCategory=if(isUrdu) detail.optString("categoryUrdu",product.category) else detail.optString("categoryEnglish",product.category); movementProductSearch.isBlank() || localizedName.contains(movementProductSearch,true) || product.name.contains(movementProductSearch,true) || product.barcode.contains(movementProductSearch,true) || localizedCategory.contains(movementProductSearch,true) || product.category.contains(movementProductSearch,true) }
            if(movementProducts.isEmpty()) {
              EmptyList(uiState.word("No matching products","کوئی متعلقہ پروڈکٹ نہیں"),uiState.word("Try another product name, barcode or category.","دوسرا نام، بارکوڈ یا قسم تلاش کریں۔"),Icons.Default.Search)
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(horizontal=16.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
              items(movementProducts,key={it.id}) { product ->
                Card(modifier=Modifier.fillMaxWidth().clickable { showMovementProductPicker=false;onQuickAdjustClick(product) },shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
                  Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
                    Surface(shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.primaryContainer) { Icon(Icons.Default.Inventory2,null,Modifier.padding(10.dp),tint=MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { val detail=runCatching { JSONObject(product.detailsJson) }.getOrDefault(JSONObject()); val localizedName=if(isUrdu) detail.optString("nameUrdu",detail.optString("urduName",product.name)) else detail.optString("nameEnglish",product.name); val localizedCategory=if(isUrdu) detail.optString("categoryUrdu",product.category) else detail.optString("categoryEnglish",product.category); Text(localizedName.ifBlank { product.name },fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis);Text(localizedCategory.ifBlank { product.category }+" • "+product.barcode,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
                    Column(horizontalAlignment=Alignment.End) { Text(String.format(Locale.US,"%.2f",product.currentStock),fontWeight=FontWeight.Bold);Text(product.unit,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
                    Icon(Icons.Default.ChevronRight,null,tint=MaterialTheme.colorScheme.primary)
                  }
                }
              }
            }
          }
        }
      }
    }
    return
  }

  PremiumPage(
    uiState.word("Products & stock", "پروڈکٹس اور اسٹاک"),
    uiState.word("Live stock position, product value and reorder control", "موجودہ اسٹاک، مالیت اور دوبارہ خریداری کا کنٹرول"),
    Icons.Default.Inventory2, modifier, uiState.word("Add product", "نیا سامان"), onAddItemClick,
    footer = { Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      PremiumButton(uiState.word("Add New Product", "نیا سامان شامل کریں"), onAddItemClick)
      if (uiState.cartItemCount > 0) FilledTonalButton(onClick = onGoToPos, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
        Icon(Icons.Default.ShoppingCart, null); Spacer(Modifier.width(8.dp)); Text(uiState.word("Open bill • ${uiState.cartItemCount} items", "بل کھولیں • ${uiState.cartItemCount} اشیاء"))
      }
    } }
  ) {
    item {
      Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
              Icon(Icons.Default.Warehouse, null, Modifier.padding(12.dp).size(28.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
              Text(uiState.businessProfile.businessName.ifBlank { uiState.word("Your inventory", "آپ کا اسٹاک") }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(uiState.word("Inventory control centre", "اسٹاک مینجمنٹ مرکز"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha=.78f))
            }
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface) {
              Text("${products.size} ${uiState.word("SKUs", "آئٹمز")}", modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
          }
          Text(uiState.word("Stock value at cost", "خرید قیمت کے مطابق اسٹاک"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha=.78f))
          Text(uiState.money(costValue), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
      }
    }
    item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Metric(uiState.word("Retail value", "فروخت کی مالیت"), uiState.money(retailValue), MaterialTheme.colorScheme.secondaryContainer, Modifier.weight(1f))
      Metric(uiState.word("Potential margin", "ممکنہ منافع"), uiState.money(potentialMargin), MaterialTheme.colorScheme.tertiaryContainer, Modifier.weight(1f))
    } }
    item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Metric(uiState.word("Available units", "دستیاب مقدار"), String.format(Locale.US, "%,.2f", units).trimEnd('0').trimEnd('.'), MaterialTheme.colorScheme.surfaceVariant, Modifier.weight(1f))
      Metric(uiState.word("Low / out of stock", "کم / ختم اسٹاک"), "$lowCount / $outCount", if (lowCount + outCount > 0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
    } }
    item { SearchBox(search, uiState.word("Search product, SKU, category or supplier", "سامان، کوڈ، قسم یا سپلائر تلاش کریں")) { search = it } }
    item { FilterRow(listOf(uiState.word("All products", "تمام سامان"), uiState.word("Low stock", "کم اسٹاک"), uiState.word("Out of stock", "اسٹاک ختم")), filter) { filter = it; selectedProductId = 0L } }
    if (categoryOptions.size > 1) item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(uiState.word("Shop departments", "دکان کے شعبے"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(categoryFilter.isBlank(), { categoryFilter = "" }, label = { Text(uiState.word("All categories", "تمام اقسام")) })
          categoryOptions.forEach { category -> FilterChip(categoryFilter.equals(category, true), { categoryFilter = if (categoryFilter.equals(category, true)) "" else category }, label = { Text(category) }) }
        }
      }
    }
    item {
      Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Tune, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(uiState.word("More tools & stock reports", "مزید ٹولز اور اسٹاک رپورٹس"), modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { toolsExpanded = !toolsExpanded }) { Text(if (toolsExpanded) uiState.word("Hide", "چھپائیں") else uiState.word("Open", "کھولیں")) }
          }
          if (toolsExpanded) {
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
              StockToolTile(uiState.word("Product catalogue","پروڈکٹ کیٹلاگ"),Icons.Default.Category,onOpenIndustryCatalog,Modifier.weight(1f))
              StockToolTile(uiState.word("Import stock","اسٹاک امپورٹ"),Icons.Default.FileUpload,onUploadStockClick,Modifier.weight(1f))
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
              StockToolTile(uiState.word("Export report","رپورٹ ایکسپورٹ"),Icons.Default.FileDownload,onDownloadStockClick,Modifier.weight(1f))
              Box(Modifier.weight(1f)) {
                StockToolTile(uiState.word("Sort products","سامان ترتیب دیں"),Icons.Default.Sort,{sortMenuOpen=true},Modifier.fillMaxWidth())
                DropdownMenu(expanded=sortMenuOpen,onDismissRequest={sortMenuOpen=false}) {
                  listOf(uiState.word("Name A–Z","نام کے مطابق"),uiState.word("Quantity: low first","کم مقدار پہلے"),uiState.word("Quantity: high first","زیادہ مقدار پہلے"),uiState.word("Stock value: high first","زیادہ مالیت پہلے")).forEachIndexed { index,label ->
                    DropdownMenuItem(text={Text(label)},onClick={sortMode=index;sortMenuOpen=false})
                  }
                }
              }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
              StockToolTile(uiState.word("Stock insights","اسٹاک تجزیہ"),Icons.Default.Insights,{insightsExpanded=!insightsExpanded},Modifier.weight(1f))
              StockToolTile(uiState.word("Full stock detail","مکمل اسٹاک تفصیل"),Icons.Default.Analytics,{advanced=true},Modifier.weight(1f))
            }
          }
        }
      }
    }
    if (insightsExpanded) item {
      Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(uiState.word("Stock health & category value", "اسٹاک کی صورتحال اور شعبہ وار مالیت"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Metric(uiState.word("Healthy stock", "مناسب اسٹاک"), (products.size - lowCount - outCount).coerceAtLeast(0).toString(), MaterialTheme.colorScheme.surface, Modifier.weight(1f))
            Metric(uiState.word("Reorder exposure", "دوبارہ خریداری درکار"), uiState.money(products.filter { it.currentStock <= it.lowStockThreshold }.sumOf { it.currentStock * it.costPrice }), MaterialTheme.colorScheme.surface, Modifier.weight(1f))
          }
          categoryOptions.forEach { category ->
            val group = products.filter { product ->
              val d = runCatching { JSONObject(product.detailsJson) }.getOrDefault(JSONObject())
              (if (isUrdu) d.optString("categoryUrdu", product.category) else d.optString("categoryEnglish", product.category)).equals(category, true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(Modifier.weight(1f)) { Text(category, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer); Text(uiState.word("${group.size} products • ${group.sumOf { it.currentStock }} units", "${group.size} پروڈکٹس • ${group.sumOf { it.currentStock }} یونٹ"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha=.75f)) }
              Text(uiState.money(group.sumOf { it.currentStock * it.costPrice }), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            if (category != categoryOptions.last()) HorizontalDivider(color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha=.18f))
          }
        }
      }
    }
    if (visible.isEmpty()) item {
      EmptyList(uiState.word("No products found", "کوئی سامان نہیں ملا"), uiState.word("Load sample products or add your own stock.", "نمونہ سامان لوڈ کریں یا اپنا اسٹاک شامل کریں۔"), Icons.Default.Inventory2)
      PremiumButton(uiState.word("Load sample products", "نمونہ پروڈکٹس لوڈ کریں"), onLoadDemoCatalog)
    }
    items(displayed, key = { it.id }) { product ->
      val detail = remember(product.detailsJson) { runCatching { JSONObject(product.detailsJson) }.getOrDefault(JSONObject()) }
      val localizedName = if (isUrdu) detail.optString("nameUrdu", detail.optString("urduName", product.name)) else detail.optString("nameEnglish", product.name)
      val localizedCategory = if (isUrdu) detail.optString("categoryUrdu", product.category) else detail.optString("categoryEnglish", product.category)
      val localizedSupplier = if (isUrdu) detail.optString("supplierUrdu", product.supplierName) else detail.optString("supplierEnglish", product.supplierName)
      val localizedNote = if (isUrdu) detail.optString("noteUrdu", product.note) else detail.optString("noteEnglish", product.note)
      val stockStatus = when { product.currentStock <= 0.0 -> uiState.word("Out of stock", "اسٹاک ختم"); product.currentStock <= product.lowStockThreshold -> uiState.word("Reorder soon", "جلد دوبارہ خریدیں"); else -> uiState.word("In stock", "اسٹاک موجود") }
      val statusColor = when { product.currentStock <= 0.0 -> MaterialTheme.colorScheme.error; product.currentStock <= product.lowStockThreshold -> MaterialTheme.colorScheme.tertiary; else -> MaterialTheme.colorScheme.primary }
      ListTile(localizedName.ifBlank { product.name }, "${localizedCategory.ifBlank { product.category }} • ${product.currentStock} ${product.unit} • $stockStatus", Icons.Default.Inventory2,
        uiState.money(product.salePrice), MaterialTheme.colorScheme.primaryContainer, { selectedProductId = if (selectedProductId == product.id) 0L else product.id }, leadingEmoji = detail.optString("demoImageEmoji", product.icon), imageUri = detail.optString("imageUri")) {
        TextButton(onClick = { onEditItemClick(product) }) { Text(uiState.word("Edit", "ترمیم")) }
        TextButton(onClick = { onQuickAdjustClick(product) }) { Text(uiState.word("Stock", "اسٹاک")) }
        FilledTonalIconButton(onClick = { onAddToCart(product) }, enabled = product.currentStock > 0) { Icon(Icons.Default.AddShoppingCart, uiState.word("Add to bill", "بل میں شامل کریں")) }
      }
      if (selectedProductId == product.id) {
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
          Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if(detail.optString("imageUri").isNotBlank()) {
              AsyncImage(model=detail.optString("imageUri"),contentDescription=localizedName,contentScale=ContentScale.Crop,
                modifier=Modifier.fillMaxWidth().height(156.dp).clip(RoundedCornerShape(16.dp)))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(uiState.word("Product details", "سامان کی تفصیل"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
              Surface(shape = RoundedCornerShape(50), color = statusColor.copy(alpha=.12f)) { Text(stockStatus, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = statusColor, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Metric(uiState.word("Purchase price", "خرید قیمت"), uiState.money(product.costPrice), MaterialTheme.colorScheme.surface, Modifier.weight(1f))
              Metric(uiState.word("Selling price", "فروخت قیمت"), uiState.money(product.salePrice), MaterialTheme.colorScheme.surface, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Metric(uiState.word("Current quantity", "موجود مقدار"), "${product.currentStock} ${product.unit}", MaterialTheme.colorScheme.surface, Modifier.weight(1f))
              Metric(uiState.word("Reorder level", "کم اسٹاک حد"), "${product.lowStockThreshold} ${product.unit}", MaterialTheme.colorScheme.surface, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Metric(uiState.word("Stock at cost", "خرید قیمت پر مالیت"), uiState.money(product.currentStock * product.costPrice), MaterialTheme.colorScheme.surface, Modifier.weight(1f))
              Metric(uiState.word("Stock at retail", "فروخت قیمت پر مالیت"), uiState.money(product.currentStock * product.salePrice), MaterialTheme.colorScheme.surface, Modifier.weight(1f))
            }
            val unitMargin = product.salePrice - product.costPrice
            val marginPercent = if (product.salePrice > 0.0) unitMargin / product.salePrice * 100.0 else 0.0
            Text(uiState.word("Unit margin: ${uiState.money(unitMargin)} (${String.format(Locale.US, "%.1f", marginPercent)}%)", "فی یونٹ منافع: ${uiState.money(unitMargin)} (${String.format(Locale.US, "%.1f", marginPercent)}%)"), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            if (product.barcode.isNotBlank()) Text(uiState.word("Barcode / SKU: ", "بارکوڈ / کوڈ: ") + product.barcode, style = MaterialTheme.typography.bodySmall)
            if (localizedSupplier.isNotBlank()) Text(uiState.word("Supplier: ", "سپلائر: ") + localizedSupplier, style = MaterialTheme.typography.bodySmall)
            if (detail.optString("warehouse").isNotBlank()) Text(uiState.word("Warehouse / rack: ", "گودام / ریک: ") + detail.optString("warehouse"), style = MaterialTheme.typography.bodySmall)
            if (localizedNote.isNotBlank()) Text(uiState.word("Notes: ", "نوٹ: ") + localizedNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(uiState.word("Last updated: ", "آخری تبدیلی: ") + SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(product.lastUpdatedMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(onClick = { onEditItemClick(product) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Edit, null); Spacer(Modifier.width(6.dp)); Text(uiState.word("Edit details", "تفصیل تبدیل کریں")) }
              OutlinedButton(onClick = { onQuickAdjustClick(product) }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.SwapVert, null); Spacer(Modifier.width(6.dp)); Text(uiState.word("Adjust stock", "اسٹاک تبدیل کریں")) }
            }
          }
        }
      }
    }
    item { AdvancedButton(uiState) { advanced = true } }
  }
}
