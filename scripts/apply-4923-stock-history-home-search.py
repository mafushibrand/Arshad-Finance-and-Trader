from pathlib import Path
import sys
root = Path(sys.argv[1])

# Stock movement history: month/year grouping and openable detail cards.
p = root / "app/src/main/java/com/example/ui/screens/PremiumInventoryScreen.kt"
s = p.read_text(encoding="utf-8")
anchor = '  var selectedProductId by rememberSaveable { mutableStateOf(0L) }\n'
addition = anchor + '  var selectedMovement by remember { mutableStateOf<com.example.business.StockMovement?>(null) }\n'
if "var selectedMovement by remember" not in s:
    if s.count(anchor) != 1: raise SystemExit("Stock history state anchor mismatch")
    s = s.replace(anchor, addition, 1)
old = """        val filtered=movements.filter { movement -> val name=products.firstOrNull { it.id==movement.itemId }?.name.orEmpty();search.isBlank() || name.contains(search,true) || movement.reason.contains(search,true) || movement.documentId.contains(search,true) }
        if(filtered.isEmpty()) item { EmptyList(uiState.word("No stock movements found","اسٹاک انٹری نہیں ملی"),uiState.word("New stock activity will be listed here.","نئی اسٹاک سرگرمی یہاں نظر آئے گی۔"),Icons.Default.History) }
        items(filtered,key={it.id}) { movement ->
          val product=products.firstOrNull { it.id==movement.itemId }
          val date=SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).format(Date(movement.createdAt))
          ListTile(product?.name ?: uiState.word("Removed product","حذف شدہ پروڈکٹ"),"$date • ${movement.reason} • ${movement.createdBy}",Icons.Default.Inventory2,
            (if(movement.quantity>=0) "+" else "")+String.format(Locale.US,"%.2f",movement.quantity),if(movement.quantity<0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer)
        }
"""
new = """        val filtered=movements.filter { movement -> val name=products.firstOrNull { it.id==movement.itemId }?.name.orEmpty();search.isBlank() || name.contains(search,true) || movement.reason.contains(search,true) || movement.documentId.contains(search,true) }
        if(filtered.isEmpty()) item { EmptyList(uiState.word("No stock movements found","اسٹاک انٹری نہیں ملی"),uiState.word("New stock activity will be listed here.","نئی اسٹاک سرگرمی یہاں نظر آئے گی۔"),Icons.Default.History) }
        filtered.groupBy { SimpleDateFormat("MMMM yyyy",Locale.ENGLISH).format(Date(it.createdAt)) }.forEach { (month, monthMovements) ->
          item(key="stock-month-$month") { Text(month,Modifier.fillMaxWidth().padding(top=8.dp,bottom=2.dp),style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary) }
          items(monthMovements,key={it.id}) { movement ->
            val product=products.firstOrNull { it.id==movement.itemId }
            val date=SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).format(Date(movement.createdAt))
            ListTile(product?.name ?: uiState.word("Removed product","حذف شدہ پروڈکٹ"),"$date • ${movement.reason} • ${movement.createdBy}",Icons.Default.Inventory2,
              (if(movement.quantity>=0) "+" else "")+String.format(Locale.US,"%.2f",movement.quantity),if(movement.quantity<0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
              click={selectedMovement=movement})
          }
        }
"""
if old in s:
    s = s.replace(old, new, 1)
elif 'filtered.groupBy { SimpleDateFormat("MMMM yyyy"' not in s:
    raise SystemExit("Stock movement list anchor mismatch")
dialog_anchor = """  if (advanced) {
    BackHandler { advanced=false }
"""
dialog = """  selectedMovement?.let { movement ->
    val productName=products.firstOrNull { it.id==movement.itemId }?.name ?: uiState.word("Removed product","حذف شدہ پروڈکٹ")
    AlertDialog(onDismissRequest={selectedMovement=null},
      title={Text(uiState.word("Stock movement details","اسٹاک انٹری کی تفصیل"))},
      text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Text(productName,fontWeight=FontWeight.Bold)
        Text(uiState.word("Quantity: ${movement.quantity}","مقدار: ${movement.quantity}"))
        Text(uiState.word("Reason: ${movement.reason}","وجہ: ${movement.reason}"))
        Text(uiState.word("Date: ${SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).format(Date(movement.createdAt))}","تاریخ: ${SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).format(Date(movement.createdAt))}"))
        Text(uiState.word("Recorded by: ${movement.createdBy}","درج کرنے والا: ${movement.createdBy}"))
        if(movement.documentId.isNotBlank()) Text(uiState.word("Reference: ${movement.documentId}","حوالہ: ${movement.documentId}"))
      }},confirmButton={TextButton(onClick={selectedMovement=null}){Text(uiState.word("Close","بند کریں"))}})
  }

  if (advanced) {
    BackHandler { advanced=false }
"""
if "Stock movement details" not in s:
    if s.count(dialog_anchor) != 1: raise SystemExit("Stock detail dialog insertion anchor mismatch")
    s = s.replace(dialog_anchor, dialog, 1)
p.write_text(s, encoding="utf-8")

# Verify the Home search stays single-line; fail CI if a future regression reintroduces wrapping.
p = root / "app/src/main/java/com/example/ui/screens/HomeScreen.kt"
s = p.read_text(encoding="utf-8")
tag = 'testTag("home_search_transactions")'
pos = s.find(tag)
if pos < 0: raise SystemExit("Home search field tag missing")
field = s[max(0, pos-1800):pos]
if "singleLine = true" not in field:
    raise SystemExit("Home search must remain single-line")
print("Applied stock movement month grouping, openable detail dialog, and verified single-line Home search.")
