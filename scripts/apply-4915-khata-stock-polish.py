from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/PremiumBillingScreen.kt"
s=p.read_text(encoding="utf-8")
if "import org.json.JSONObject" not in s: s=s.replace("import java.util.Locale\n","import java.util.Locale\nimport org.json.JSONObject\n",1)
s=s.replace("  var toolsExpanded by rememberSaveable { mutableStateOf(false) }\n","",1)
start=s.find('    item {\n      Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {',s.find("Khata health & collection"))
end=s.find('    item { SearchBox(search, uiState.word("Search customer, phone or invoice", "گاہک، فون یا بل تلاش کریں")) { search = it } }',start)
if start<0 or end<0: raise SystemExit("Khata More tools card anchor missing")
s=s[:start]+s[end:]
old='''  var selectedCustomerId by rememberSaveable { mutableStateOf(0L) }
  var insightsExpanded by rememberSaveable { mutableStateOf(false) }
  val receivableTotal = uiState.customers.sumOf { it.currentBalance.coerceAtLeast(0.0) }
  val advanceTotal = uiState.customers.sumOf { (-it.currentBalance).coerceAtLeast(0.0) }
'''
new='''  var selectedCustomerId by rememberSaveable { mutableStateOf(0L) }
  var partyFilter by rememberSaveable { mutableIntStateOf(0) }
  var insightsExpanded by rememberSaveable { mutableStateOf(false) }
  fun isSupplier(party: Customer): Boolean = runCatching { JSONObject(party.detailsJson).optString("partyRole","CUSTOMER")=="SUPPLIER" }.getOrDefault(false)
  val customerRecords=uiState.customers.filterNot(::isSupplier)
  val supplierRecords=uiState.customers.filter(::isSupplier)
  val receivableTotal=customerRecords.sumOf { it.currentBalance.coerceAtLeast(0.0) }
  val advanceTotal=customerRecords.sumOf { (-it.currentBalance).coerceAtLeast(0.0) }
  val supplierPayable=supplierRecords.sumOf { it.currentBalance.coerceAtLeast(0.0) }
  val supplierAdvance=supplierRecords.sumOf { (-it.currentBalance).coerceAtLeast(0.0) }
'''
if old not in s: raise SystemExit("Khata supplier state anchor missing")
s=s.replace(old,new,1)
old='''  val customers = uiState.customers.filter { search.isBlank() || it.name.contains(search, true) || it.phone.contains(search, true) }
    .let { list -> when(filter) { 1 -> list.filter { it.currentBalance > .000001 }; 2 -> list.filter { it.currentBalance < -.000001 }; else -> list } }
    .sortedByDescending { kotlin.math.abs(it.currentBalance) }
'''
new='''  val customers = uiState.customers.filter { isSupplier(it)==(partyFilter==1) }
    .filter { search.isBlank() || it.name.contains(search,true) || it.phone.contains(search,true) }
    .let { list -> when(filter) { 1 -> list.filter { it.currentBalance > .000001 }; 2 -> list.filter { it.currentBalance < -.000001 }; else -> list } }
    .sortedByDescending { kotlin.math.abs(it.currentBalance) }
'''
if old not in s: raise SystemExit("Khata supplier list anchor missing")
s=s.replace(old,new,1)
anchor='''    item { SearchBox(search, uiState.word("Search customer, phone or invoice", "گاہک، فون یا بل تلاش کریں")) { search = it } }
'''
insert='''    item {
      Card(shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),
        border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(6.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
          FilterChip(selected=partyFilter==0,onClick={partyFilter=0;filter=0;search="";selectedCustomerId=0L},
            label={Text(uiState.word("Customers","گاہک"))},modifier=Modifier.weight(1f))
          FilterChip(selected=partyFilter==1,onClick={partyFilter=1;filter=0;search="";selectedCustomerId=0L},
            label={Text(uiState.word("Suppliers","سپلائرز"))},modifier=Modifier.weight(1f).testTag("khata_suppliers_filter"))
        }
      }
    }
    if(partyFilter==1) item {
      Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Metric(uiState.word("Payables","واجب الادا"),uiState.money(supplierPayable),MaterialTheme.colorScheme.errorContainer,Modifier.weight(1f))
        Metric(uiState.word("Supplier advances","سپلائر ایڈوانس"),uiState.money(supplierAdvance),MaterialTheme.colorScheme.secondaryContainer,Modifier.weight(1f))
      }
    }
    item { SearchBox(search,uiState.word("Search customer, phone or invoice","گاہک، فون یا بل تلاش کریں")) { search=it } }
'''
if anchor not in s: raise SystemExit("Khata supplier switch anchor missing")
s=s.replace(anchor,insert,1)
s=s.replace('''Metric(uiState.word("To collect", "وصول طلب"), uiState.money(uiState.totalActiveUdhar), MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
      Metric(uiState.word("Customers", "گاہک"), uiState.customers.size.toString(), modifier = Modifier.weight(1f))''',
'''Metric(uiState.word(if(partyFilter==1) "To pay" else "To collect",if(partyFilter==1) "ادا کرنا ہے" else "وصول طلب"),
        uiState.money(if(partyFilter==1) supplierPayable else receivableTotal),MaterialTheme.colorScheme.primaryContainer,Modifier.weight(1f))
      Metric(uiState.word(if(partyFilter==1) "Suppliers" else "Customers",if(partyFilter==1) "سپلائرز" else "گاہک"),
        (if(partyFilter==1) supplierRecords else customerRecords).size.toString(),modifier=Modifier.weight(1f))''',1)
s=s.replace('''Metric(uiState.word("Collected", "وصول شدہ"), uiState.money(uiState.invoices.sumOf { it.amountPaid }), MaterialTheme.colorScheme.secondaryContainer, Modifier.weight(1f))''',
'''Metric(uiState.word(if(partyFilter==1) "Supplier advances" else "Collected",if(partyFilter==1) "سپلائر ایڈوانس" else "وصول شدہ"),
        uiState.money(if(partyFilter==1) supplierAdvance else uiState.invoices.sumOf { it.amountPaid }),MaterialTheme.colorScheme.secondaryContainer,Modifier.weight(1f))''',1)
s=s.replace('''Metric(uiState.word("Due bills", "بقایا بل"), uiState.invoices.count { it.remainingBalance > .000001 }.toString(), MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))''',
'''Metric(uiState.word(if(partyFilter==1) "Supplier accounts" else "Due bills",if(partyFilter==1) "سپلائر کھاتے" else "بقایا بل"),
        (if(partyFilter==1) supplierRecords.count { it.currentBalance > .000001 } else uiState.invoices.count { it.remainingBalance > .000001 }).toString(),MaterialTheme.colorScheme.primaryContainer,Modifier.weight(1f))''',1)
s=s.replace('''Metric(uiState.word("Receivable", "وصول طلب"), uiState.money(receivableTotal), MaterialTheme.colorScheme.surface, Modifier.weight(1f))
            Metric(uiState.word("Customer advances", "گاہک ایڈوانس"), uiState.money(advanceTotal), MaterialTheme.colorScheme.surface, Modifier.weight(1f))''',
'''Metric(uiState.word(if(partyFilter==1) "Payables" else "Receivable",if(partyFilter==1) "واجب الادا" else "وصول طلب"),
              uiState.money(if(partyFilter==1) supplierPayable else receivableTotal),MaterialTheme.colorScheme.surface,Modifier.weight(1f))
            Metric(uiState.word(if(partyFilter==1) "Supplier advances" else "Customer advances",if(partyFilter==1) "سپلائر ایڈوانس" else "گاہک ایڈوانس"),
              uiState.money(if(partyFilter==1) supplierAdvance else advanceTotal),MaterialTheme.colorScheme.surface,Modifier.weight(1f))''',1)
s=s.replace('''    item { FilterRow(listOf(uiState.word("All customers", "تمام گاہک"), uiState.word("To collect", "وصول طلب"), uiState.word("Advance", "ایڈوانس"), uiState.word("All bills", "تمام بل"), uiState.word("Due bills", "بقایا بل")), filter) { filter = it } }''',
'''    item { FilterRow(if(partyFilter==1) listOf(uiState.word("All suppliers","تمام سپلائرز"),uiState.word("To pay","ادا کرنا ہے"),uiState.word("Advance","ایڈوانس"))
      else listOf(uiState.word("All customers","تمام گاہک"),uiState.word("To collect","وصول طلب"),uiState.word("Advance","ایڈوانس"),uiState.word("All bills","تمام بل"),uiState.word("Due bills","بقایا بل")),filter) { filter=it } }''',1)
s=s.replace('''        val balanceLabel=when { customer.currentBalance > .000001 -> uiState.word("To collect","وصول طلب"); customer.currentBalance < -.000001 -> uiState.word("Advance","ایڈوانس"); else -> uiState.word("Clear","حساب صاف") }''',
'''        val balanceLabel=when { customer.currentBalance > .000001 -> uiState.word(if(isSupplier(customer)) "To pay" else "To collect",if(isSupplier(customer)) "ادا کرنا ہے" else "وصول طلب"); customer.currentBalance < -.000001 -> uiState.word("Advance","ایڈوانس"); else -> uiState.word("Clear","حساب صاف") }''',1)
s=s.replace('''Text(uiState.word("Customer account detail", "گاہک کے کھاتے کی تفصیل"), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))''',
'''Text(uiState.word(if(isSupplier(customer)) "Supplier account detail" else "Customer account detail",if(isSupplier(customer)) "سپلائر کے کھاتے کی تفصیل" else "گاہک کے کھاتے کی تفصیل"),fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))''',1)
s=s.replace('''Text(uiState.word("Ledger & receive", "کھاتہ اور وصولی"))''',
'''Text(uiState.word(if(isSupplier(customer)) "Open supplier ledger" else "Ledger & receive",if(isSupplier(customer)) "سپلائر کھاتہ کھولیں" else "کھاتہ اور وصولی"))''',1)
s=s.replace('PremiumPage(uiState.word("Khata & customers", "کھاتہ اور گاہک"), uiState.word("Clear balances. Better relationships.", "صاف حساب، بہتر تعلقات"), Icons.Default.ReceiptLong,',
'PremiumPage(uiState.word(if(partyFilter==1) "Khata & suppliers" else "Khata & customers",if(partyFilter==1) "کھاتہ اور سپلائرز" else "کھاتہ اور گاہک"),uiState.word(if(partyFilter==1) "Supplier balances. Better purchasing control." else "Clear balances. Better relationships.",if(partyFilter==1) "سپلائر بقایا، بہتر خریداری کنٹرول" else "صاف حساب، بہتر تعلقات"),Icons.Default.ReceiptLong,',1)
s=s.replace('modifier, uiState.word("Add customer", "نیا گاہک"), onOpenAddCustomer,',
'modifier,uiState.word(if(partyFilter==1) "Add supplier" else "Add customer",if(partyFilter==1) "نیا سپلائر" else "نیا گاہک"),onOpenAddCustomer,',1)
s=s.replace('PremiumButton(uiState.word("New customer", "نیا گاہک"), onOpenAddCustomer, modifier = Modifier.weight(1f))',
'PremiumButton(uiState.word(if(partyFilter==1) "New supplier" else "New customer",if(partyFilter==1) "نیا سپلائر" else "نیا گاہک"),onOpenAddCustomer,modifier=Modifier.weight(1f))',1)
p.write_text(s,encoding="utf-8")

p=root/"app/src/main/java/com/example/ui/dialogs/PremiumAddCustomerDialog.kt"
s=p.read_text(encoding="utf-8")
anchor='  val metadata=remember {org.json.JSONObject(editingCustomer?.detailsJson ?: "{}")}\n'
if anchor not in s: raise SystemExit("Customer metadata anchor missing")
if "var partyRole by remember" not in s: s=s.replace(anchor,anchor+'  var partyRole by remember { mutableStateOf(metadata.optString("partyRole","CUSTOMER").ifBlank { "CUSTOMER" }) }\n',1)
s=s.replace('metadata.put("openingBalance",opening.toDouble())','metadata.put("partyRole",partyRole).put("openingBalance",opening.toDouble())',1)
anchor='    BusinessField(name, label("Customer name", "گاہک کا نام")) { name = it }\n'
insert='''    Text(label("Account type","کھاتے کی قسم"),style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.SemiBold)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      FilterChip(selected=partyRole=="CUSTOMER",onClick={partyRole="CUSTOMER"},label={Text(label("Customer","گاہک"))},modifier=Modifier.weight(1f))
      FilterChip(selected=partyRole=="SUPPLIER",onClick={partyRole="SUPPLIER"},label={Text(label("Supplier","سپلائر"))},modifier=Modifier.weight(1f))
    }
    BusinessField(name,label(if(partyRole=="SUPPLIER") "Supplier name" else "Customer name",if(partyRole=="SUPPLIER") "سپلائر کا نام" else "گاہک کا نام")) { name=it }
'''
if anchor not in s: raise SystemExit("Customer name field anchor missing")
s=s.replace(anchor,insert,1)
p.write_text(s,encoding="utf-8")

p=root/"app/src/main/java/com/example/ui/screens/PremiumInventoryScreen.kt"
s=p.read_text(encoding="utf-8")
if "private fun StockToolTile(" not in s:
    s=s.replace("import androidx.compose.foundation.background\n","import androidx.compose.foundation.background\nimport androidx.compose.ui.draw.clip\n",1)
    anchor="@Composable\nfun InventoryScreen("
    tile='''@Composable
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
fun InventoryScreen('''
    if anchor not in s: raise SystemExit("Stock tile insertion anchor missing")
    s=s.replace(anchor,tile,1)
    old='''            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick = onOpenIndustryCatalog, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Category, null); Spacer(Modifier.width(4.dp)); Text(uiState.word("Product catalogue", "پروڈکٹ کیٹلاگ")) }
              OutlinedButton(onClick = onUploadStockClick, modifier = Modifier.weight(1f)) { Icon(Icons.Default.FileUpload, null); Spacer(Modifier.width(4.dp)); Text(uiState.word("Import stock", "اسٹاک امپورٹ")) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick = onDownloadStockClick, modifier = Modifier.weight(1f)) { Icon(Icons.Default.FileDownload, null); Spacer(Modifier.width(4.dp)); Text(uiState.word("Export report", "رپورٹ ایکسپورٹ")) }
              Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { sortMenuOpen = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Sort, null); Spacer(Modifier.width(4.dp)); Text(uiState.word("Sort products", "سامان ترتیب دیں"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                  listOf(uiState.word("Name A–Z", "نام کے مطابق"), uiState.word("Quantity: low first", "کم مقدار پہلے"), uiState.word("Quantity: high first", "زیادہ مقدار پہلے"), uiState.word("Stock value: high first", "زیادہ مالیت پہلے")).forEachIndexed { index, label ->
                    DropdownMenuItem(text = { Text(label) }, onClick = { sortMode = index; sortMenuOpen = false })
                  }
                }
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick = { insightsExpanded = !insightsExpanded }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Insights, null); Spacer(Modifier.width(4.dp)); Text(uiState.word("Stock insights", "اسٹاک تجزیہ")) }
              OutlinedButton(onClick = { advanced = true }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Analytics, null); Spacer(Modifier.width(4.dp)); Text(uiState.word("Full stock detail", "مکمل اسٹاک تفصیل")) }
            }
'''
    new='''            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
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
'''
    if old not in s: raise SystemExit("Stock tools grid anchor missing")
    s=s.replace(old,new,1)
    detail='''            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(uiState.word("Product details", "سامان کی تفصیل"),'''
    detail_new='''            if(detail.optString("imageUri").isNotBlank()) {
              AsyncImage(model=detail.optString("imageUri"),contentDescription=localizedName,contentScale=ContentScale.Crop,
                modifier=Modifier.fillMaxWidth().height(156.dp).clip(RoundedCornerShape(16.dp)))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(uiState.word("Product details", "سامان کی تفصیل"),'''
    if detail not in s: raise SystemExit("Stock product detail image anchor missing")
    s=s.replace(detail,detail_new,1)
    p.write_text(s,encoding="utf-8")

p=root/"app/src/test/java/com/example/StockKhataPremiumDesignTest.kt"
s=p.read_text(encoding="utf-8")
if "import androidx.compose.ui.test.onAllNodesWithText" not in s:
    s=s.replace("import androidx.compose.ui.test.onNodeWithText\n","import androidx.compose.ui.test.onNodeWithText\nimport androidx.compose.ui.test.onAllNodesWithText\n",1)
anchor='  @Test fun khataUrdu() = renderKhata(AppLanguage.URDU)\n'
if "khataSupplierLedgerAndRemovedMoreTools" not in s:
    test='''  @Test fun khataSupplierLedgerAndRemovedMoreTools() {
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

'''
    if anchor not in s: raise SystemExit("Khata supplier regression test anchor missing")
    s=s.replace(anchor,test+anchor,1)
    p.write_text(s,encoding="utf-8")

# The insights panel is a later lazy-list item after the redesigned taller tool tiles.
p=root/"app/src/test/java/com/example/StockKhataPremiumDesignTest.kt"
s=p.read_text(encoding="utf-8")
old='    compose.onNodeWithText(if(language == AppLanguage.URDU) "اسٹاک تجزیہ" else "Stock insights").performClick()\n'
new=old+'    compose.onNodeWithTag("premium-page-list").performScrollToIndex(6)\n'
if old not in s: raise SystemExit("Stock insights scroll test anchor missing")
s=s.replace(old,new,1)
p.write_text(s,encoding="utf-8")

print("Khata supplier ledger, More Khata tools removal, premium Stock tools and product detail imagery applied.")
