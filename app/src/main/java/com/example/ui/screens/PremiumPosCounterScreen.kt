package com.example.ui.screens

import com.example.business.BusinessLibrary
import com.example.business.LedgerPeriods
import com.example.ui.components.LedgerPeriodActions
import com.example.ui.components.LedgerStatementLine
import com.example.business.isServiceItem
import com.example.business.saleUnit
import com.example.ui.components.studioTypesLabel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.*
import com.example.ui.dialogs.ThermalSlipDialog
import com.example.ui.dialogs.InvoiceDetailDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
fun PosCounterScreen(
  uiState: FinanceUiState,
  onCompleteSale: (Invoice, List<InvoiceItemEntry>, Boolean, (Invoice?) -> Unit) -> Unit,
  onAddNewProduct: () -> Unit,
  onAddToCart: (InventoryItem, Double) -> Unit = { _, _ -> },
  onUpdateCartQty: (Long, Double) -> Unit = { _, _ -> },
  onClearCart: () -> Unit = {},
  modifier: Modifier = Modifier,
  onHoldCart: ((String,(String?)->Unit)->Unit)? = null,
  onResumeCart: ((String,(String?)->Unit)->Unit)? = null,
  onOpenStock: () -> Unit = {},
  onOpenReports: () -> Unit = {},
  onOpenAccounts: () -> Unit = {},
  onOpenSettings: () -> Unit = {},
  onOpenStudio: (() -> Unit)? = null
) {
  var advanced by rememberSaveable { mutableStateOf(false) }
  var showClassic by rememberSaveable { mutableStateOf(false) }
  if (advanced) {
    BackHandler { if(showClassic) showClassic=false else advanced = false }
    if(showClassic) {
      Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TextButton(onClick = { showClassic=false }, modifier = Modifier.padding(horizontal = 16.dp)) { Icon(Icons.Default.ArrowBack, null); Spacer(Modifier.width(8.dp)); Text(uiState.word("Back to POS workspace", "پی او ایس ورک اسپیس پر واپس")) }
        LegacyPosCounterScreen(uiState = uiState, onCompleteSale = onCompleteSale, onAddNewProduct = onAddNewProduct, onAddToCart = onAddToCart, onUpdateCartQty = onUpdateCartQty, onClearCart = onClearCart, modifier = Modifier.weight(1f))
      }
    } else {
      PosToolsDashboard(uiState, onBack={advanced=false}, onAddProduct=onAddNewProduct, onClassic={showClassic=true}, onOpenStock=onOpenStock, onOpenReports=onOpenReports, onOpenAccounts=onOpenAccounts, onOpenSettings=onOpenSettings, onResumeCart=onResumeCart, onOpenStudio=onOpenStudio)
    }
    return
  }
  var search by rememberSaveable { mutableStateOf("") }
  var editingQty by remember { mutableStateOf<Pair<Long,String>?>(null) }
  var draftMessage by remember {mutableStateOf("")}
  var draftName by remember {mutableStateOf("")}
  var holdDialog by remember {mutableStateOf(false)}
  var checkout by remember { mutableStateOf(false) }
  var saving by remember { mutableStateOf(false) }
  var checkoutFailed by remember { mutableStateOf(false) }
  var saved by remember { mutableStateOf<Invoice?>(null) }
  var tab by rememberSaveable { mutableIntStateOf(0) }
  val urdu = uiState.appLanguage == AppLanguage.URDU
  val catalog = remember(uiState.posCatalogItems, uiState.cartItems, search, tab) {
    val query = search.trim()
    uiState.posCatalogItems.filter { item ->
      val matchesSearch = query.isEmpty() || item.name.contains(query, true) ||
        item.barcode.contains(query, true) || item.category.contains(query, true) ||
        posProductName(item, true).contains(query, true) || posProductName(item, false).contains(query, true)
      matchesSearch && (tab != 1 || item.id in uiState.cartItems)
    }
  }
  val hasCart = uiState.cartItemCount > 0
  val noMatch = search.isNotBlank()
  PremiumPage(uiState.word("New Sale", "نئی فروخت"), uiState.word("Add items, review and complete your bill", "سامان شامل کریں اور بل مکمل کریں"), Icons.Default.PointOfSale,
    modifier, uiState.word("Add product", "نیا سامان"), onAddNewProduct,
    footer = { Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp, shadowElevation = 3.dp) { Column(Modifier.padding(16.dp)) {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(uiState.word("Total amount", "کل رقم"), fontWeight = FontWeight.SemiBold); Text(uiState.money(uiState.cartSubtotal), fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary) }
      if (checkoutFailed) Text(uiState.word("The sale could not be saved. Your bill is still open.", "فروخت محفوظ نہیں ہو سکی۔ آپ کا بل ابھی موجود ہے۔"),
        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      Spacer(Modifier.height(10.dp))
      Button(onClick = { checkoutFailed = false; checkout = true }, enabled = uiState.cartItemCount > 0 && !saving, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("pos_checkout_button"), shape = RoundedCornerShape(18.dp)) {
        Icon(Icons.Default.CheckCircleOutline, null); Spacer(Modifier.width(10.dp)); Text(if (saving) uiState.word("Saving…", "محفوظ ہو رہا ہے…") else uiState.word("Complete Sale • ${uiState.cartItemCount} items", "فروخت مکمل کریں • ${uiState.cartItemCount} اشیاء"))
      }
    } } }) {
    item { SearchBox(search, uiState.word("Search product or barcode…", "سامان یا بارکوڈ تلاش کریں…")) { search = it } }
    if(onHoldCart!=null && uiState.cartItems.isNotEmpty()) item { TextButton(onClick={holdDialog=true}) {Text(uiState.word("Hold bill", "بل محفوظ رکھیں"))} }
    if(draftMessage.isNotBlank()) item {Text(draftMessage)}
    if(onResumeCart!=null) items(uiState.businessRecords.filter {it.kind=="POS_DRAFT"&&it.status=="OPEN"},key={it.id}) {draft-> ListTile(draft.title,uiState.word("Held bill • resume at current prices", "محفوظ بل • موجودہ قیمت پر کھولیں"),Icons.Default.PauseCircle,click={onResumeCart(draft.id){draftMessage=it ?: uiState.word("Bill resumed", "بل کھول دیا گیا")}}) }
    item { FilterRow(listOf(uiState.word("Products", "سامان"), uiState.word("Your bill", "آپ کا بل")), tab) { tab = it } }
    if (catalog.isEmpty()) item {
      val title = when {
        noMatch -> uiState.word("No matching items", "کوئی متعلقہ سامان نہیں ملا")
        tab == 1 -> uiState.word("Your bill is empty", "آپ کا بل خالی ہے")
        else -> uiState.word("No items yet", "ابھی کوئی سامان نہیں")
      }
      val hint = when {
        noMatch -> uiState.word("Try a different product name or barcode.", "کوئی اور نام یا بارکوڈ تلاش کریں۔")
        tab == 1 -> uiState.word("Choose products to add them to this bill.", "بل میں شامل کرنے کے لیے سامان منتخب کریں۔")
        else -> uiState.word("Add products or services from your catalog.", "کیٹلاگ سے سامان یا سروس شامل کریں۔")
      }
      EmptyList(title, hint, Icons.Default.ShoppingBasket)
    }
    items(catalog, key = { it.id }) { product ->
      val qty = uiState.cartItems[product.id] ?: 0.0
      ListTile(posProductName(product, urdu), if (product.isServiceItem()) uiState.word("Service", "سروس") else "${product.currentStock} ${product.unit} • ${product.category}", Icons.Default.ShoppingBasket, uiState.money(product.salePrice), click = { if (product.currentStock > 0 || product.isServiceItem()) onAddToCart(product, 1.0) }) {
        if (qty > 0) {
          IconButton(onClick = { onUpdateCartQty(product.id, qty - 1.0) }) { Icon(Icons.Default.RemoveCircleOutline, uiState.word("Reduce quantity", "مقدار کم کریں")) }
          TextButton(onClick={editingQty=product.id to qty.toString()}) { Text("$qty ${product.saleUnit()}", fontWeight = FontWeight.Bold) }
          IconButton(onClick = { onUpdateCartQty(product.id, qty + 1.0) }) { Icon(Icons.Default.AddCircleOutline, uiState.word("Increase quantity", "مقدار بڑھائیں")) }
          Text(uiState.money(product.salePrice * qty), fontWeight = FontWeight.SemiBold)
        } else TextButton(onClick = { onAddToCart(product, 1.0) }, enabled = product.currentStock > 0 || product.isServiceItem()) { Icon(Icons.Default.Add, null); Text(uiState.word("Add", "شامل کریں")) }
      }
    }
    if (hasCart) item { TextButton(onClick = onClearCart, modifier = Modifier.fillMaxWidth()) { Text(uiState.word("Clear bill", "بل خالی کریں")) } }
    item { AdvancedButton(uiState) { advanced = true } }
  }
  if(holdDialog) AlertDialog(onDismissRequest={holdDialog=false},title={Text(uiState.word("Hold bill","بل محفوظ رکھیں"))},text={com.example.ui.dialogs.BusinessField(draftName,uiState.word("Bill name / customer","بل نام / گاہک")){draftName=it}},confirmButton={TextButton(onClick={onHoldCart?.invoke(draftName){draftMessage=it ?: uiState.word("Bill held","بل محفوظ ہے");if(it==null)holdDialog=false}}){Text(uiState.word("Hold","محفوظ"))}},dismissButton={TextButton(onClick={holdDialog=false}){Text(uiState.word("Cancel","منسوخ"))}})
  editingQty?.let { (id,value) -> AlertDialog(onDismissRequest={editingQty=null},title={Text(uiState.word("Quantity / weight", "مقدار / وزن"))},text={com.example.ui.dialogs.BusinessField(value,uiState.word("Decimal quantities allowed","اعشاریہ مقدار درج کر سکتے ہیں"),true){editingQty=id to it}},confirmButton={TextButton(onClick={val q=value.toDoubleOrNull(); if(q!=null&&q.isFinite()&&q>=0){onUpdateCartQty(id,q);editingQty=null}}){Text(uiState.word("Apply","محفوظ"))}},dismissButton={TextButton(onClick={editingQty=null}){Text(uiState.word("Cancel","منسوخ"))}}) }
  if (checkout) PremiumCheckout(uiState,
    { invoice, entries, sync -> checkout = false; saving = true; onCompleteSale(invoice, entries, sync) { result -> saving = false; if (result != null) { onClearCart(); saved = result } else checkoutFailed = true } }, { checkout = false })
  saved?.let { ThermalSlipDialog(it, uiState.businessProfile, uiState.currencySymbol, { saved = null },
    appLanguage = uiState.appLanguage) }
}


internal fun posProductName(product: InventoryItem, urdu: Boolean): String {
  val details = BusinessLibrary.details(product.detailsJson)
  return if (urdu) {
    details.optString("nameUrdu").ifBlank { details.optString("urduName") }.ifBlank { product.name }
  } else {
    details.optString("nameEnglish").ifBlank { product.name }
  }
}


@Composable
private fun PosToolsDashboard(
  state: FinanceUiState,
  onBack: () -> Unit,
  onAddProduct: () -> Unit,
  onClassic: () -> Unit,
  onOpenStock: () -> Unit,
  onOpenReports: () -> Unit,
  onOpenAccounts: () -> Unit,
  onOpenSettings: () -> Unit,
  onResumeCart: ((String,(String?)->Unit)->Unit)? = null,
  onOpenStudio: (() -> Unit)? = null
) {
  var tab by rememberSaveable { mutableIntStateOf(0) }
  var selectedInvoice by remember { mutableStateOf<Invoice?>(null) }
  var resumeMessage by remember { mutableStateOf("") }
  Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
      IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,null)}
      Column(Modifier.weight(1f)){Text(state.word("POS workspace","پی او ایس ورک اسپیس"),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold);Text(state.word("Tools, sales insights and detailed views","ٹولز، فروخت کی معلومات اور تفصیلی منظر"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
    }
    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      FilterChip(selected=tab==0,onClick={tab=0},label={Text(state.word("More Tools","مزید ٹولز"))})
      FilterChip(selected=tab==1,onClick={tab=1},label={Text(state.word("Details Views","تفصیلی منظر"))})
    }
    Column(Modifier.weight(1f).fillMaxWidth().testTag("pos_more_tools_scroll").verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
      if(tab==0) {
        Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer),shape=RoundedCornerShape(24.dp)) {
          Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text(state.word("Sales performance","فروخت کی کارکردگی"),fontWeight=FontWeight.SemiBold)
            Text(state.money(state.invoices.filter{it.dateMillis>=System.currentTimeMillis()-30L*86400000L}.sumOf{it.netTotal()}),style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
            Text(state.word("Last 30 days • ${state.invoices.size} total invoices","گزشتہ ۳۰ دن • کل ${state.invoices.size} انوائسز"),style=MaterialTheme.typography.bodySmall)
          }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
          Metric(state.word("Products","پروڈکٹس"),state.inventoryItems.size.toString(),MaterialTheme.colorScheme.secondaryContainer,Modifier.weight(1f))
          Metric(state.word("Customers","گاہک"),state.customers.size.toString(),MaterialTheme.colorScheme.tertiaryContainer,Modifier.weight(1f))
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
          Metric(state.word("Held bills","محفوظ بل"),state.businessRecords.count{it.kind=="POS_DRAFT"&&it.status=="OPEN"}.toString(),MaterialTheme.colorScheme.surfaceVariant,Modifier.weight(1f))
          Metric(state.word("Cart items","کارٹ آئٹمز"),state.cartItemCount.toString(),MaterialTheme.colorScheme.primaryContainer,Modifier.weight(1f))
        }
        Text(state.word("Quick actions","فوری کام"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
        if (onOpenStudio != null) PosToolAction(state.word("Business Studio", "بزنس اسٹوڈیو"),
          studioTypesLabel(state.appLanguage == AppLanguage.URDU), Icons.Default.ReceiptLong, onOpenStudio)
        PosToolAction(state.word("Add product / service","پروڈکٹ / سروس شامل کریں"),state.word("Create or update your sales catalogue","اپنا سیلز کیٹلاگ بنائیں یا اپ ڈیٹ کریں"),Icons.Default.AddBox,onAddProduct)
        PosToolAction(state.word("Stock & inventory","اسٹاک اور انوینٹری"),state.word("Check stock, movement history and valuation","اسٹاک، موومنٹ ہسٹری اور مالیت دیکھیں"),Icons.Default.Inventory2,onOpenStock)
        PosToolAction(state.word("Business reports","کاروباری رپورٹس"),state.word("Review sales, expenses and performance","فروخت، اخراجات اور کارکردگی دیکھیں"),Icons.Default.Insights,onOpenReports)
        PosToolAction(state.word("Cash & accounts","کیش اور اکاؤنٹس"),state.word("Review balances and record transfers","بیلنس دیکھیں اور رقم منتقل کریں"),Icons.Default.AccountBalanceWallet,onOpenAccounts)
        PosToolAction(state.word("Settings & branding","سیٹنگز اور برانڈنگ"),state.word("Business profile, logo and preferences","کاروباری پروفائل، لوگو اور ترجیحات"),Icons.Default.Settings,onOpenSettings)
        OutlinedButton(onClick=onClassic,modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.PointOfSale,null);Spacer(Modifier.width(7.dp));Text(state.word("Open detailed checkout","تفصیلی بلنگ کھولیں"))}
      } else {
        Text(state.word("Current bill details","موجودہ بل کی تفصیل"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
        if(state.cartItems.isEmpty()) EmptyList(state.word("Cart is empty","کارٹ خالی ہے"),state.word("Add products to start a sale.","فروخت شروع کرنے کے لیے پروڈکٹس شامل کریں۔"),Icons.Default.ShoppingCart)
        state.cartItems.forEach { (id,qty) -> val product=state.posCatalogItems.firstOrNull{it.id==id};if(product!=null) ListTile(product.name,"$qty ${product.unit}",Icons.Default.Inventory2,state.money(product.salePrice*qty)) }
        Metric(state.word("Current bill total","موجودہ بل کا ٹوٹل"),state.money(state.cartSubtotal))
        Text(state.word("Recent completed sales","حالیہ مکمل فروخت"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
        val urdu = state.appLanguage == AppLanguage.URDU
        LedgerPeriodActions(state.word("POS collections", "پی او ایس وصولی"), state.invoices.map { invoice ->
          LedgerStatementLine(invoice.dateMillis, "${invoice.customerName} · ${invoice.invoiceNumber}",
            invoice.amountPaid.takeUnless { invoice.paymentStatus.equals("PENDING_APPROVAL", true) })
        }, state.businessProfile, state.currencySymbol, urdu)
        if(state.invoices.isEmpty()) EmptyList(state.word("No completed sales yet","ابھی کوئی مکمل فروخت نہیں"),state.word("Completed POS invoices will appear here.","مکمل پی او ایس انوائس یہاں نظر آئیں گی۔"),Icons.Default.ReceiptLong)
        state.invoices.sortedByDescending{it.dateMillis}.take(20).forEach { invoice ->
          ListTile(invoice.invoiceNumber, listOf(invoice.customerName, LedgerPeriods.date(invoice.dateMillis, urdu = urdu),
            state.word("Total", "کل") + " " + state.money(invoice.netTotal())).joinToString(" • "),
            Icons.Default.ReceiptLong, LedgerPeriods.signed(invoice.amountPaid, state.currencySymbol), click = { selectedInvoice = invoice })
        }
        Text(state.word("Held bills","محفوظ بل"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
        if(resumeMessage.isNotBlank()) Text(resumeMessage,color=MaterialTheme.colorScheme.primary)
        state.businessRecords.filter{it.kind=="POS_DRAFT"&&it.status=="OPEN"}.take(20).forEach { draft -> ListTile(draft.title,state.word("Tap to resume this held bill","اس محفوظ بل کو دوبارہ کھولنے کے لیے دبائیں"),Icons.Default.PauseCircle,click={onResumeCart?.invoke(draft.id){resumeMessage=it ?: state.word("Bill resumed","بل دوبارہ کھول دیا گیا")}}) }
      }
    }
  }
  selectedInvoice?.let { invoice ->
    InvoiceDetailDialog(invoice=invoice,businessProfile=state.businessProfile,currencySymbol=state.currencySymbol,
      onEditInvoice={},onDeleteInvoice={},onDismiss={selectedInvoice=null},canEdit=false)
  }
}

@Composable
private fun PosToolAction(title:String,subtitle:String,icon:ImageVector,onClick:()->Unit) {
  Surface(onClick=onClick,shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surface,border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
    Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
      Surface(shape=RoundedCornerShape(13.dp),color=MaterialTheme.colorScheme.primaryContainer){Box(Modifier.size(42.dp),contentAlignment=Alignment.Center){Icon(icon,null,tint=MaterialTheme.colorScheme.primary)}}
      Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.SemiBold);Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
      Icon(Icons.Default.ChevronRight,null,tint=MaterialTheme.colorScheme.primary)
    }
  }
}
