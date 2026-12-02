from pathlib import Path
import sys
root=Path(sys.argv[1])

p=root/"app/src/main/java/com/example/business/BusinessCore.kt"
s=p.read_text(encoding="utf-8")
anchor="  val movements = db.businessDao().movements()\n"
block='''  private suspend fun adjustMovement(movementId: String, newQuantity: Double, reason: String, actor: String) = db.withTransaction {
    require(newQuantity.isFinite()) { "Enter a valid quantity / درست مقدار درج کریں" }
    val dao=db.businessDao()
    val old=dao.allMovements().firstOrNull { it.id==movementId } ?: error("Movement not found / اسٹاک انٹری نہیں ملی")
    require(old.reason !in listOf("EDIT_CORRECTION","REMOVE_CORRECTION")) { "A correction entry cannot be changed again / تصحیح والی انٹری دوبارہ تبدیل نہیں ہو سکتی" }
    val item=db.financeDao().getInventoryItemById(old.itemId) ?: error("Product not found / پروڈکٹ نہیں ملی")
    val priorCorrections=dao.allMovements().filter { it.documentId==old.id && it.reason in listOf("EDIT_CORRECTION","REMOVE_CORRECTION") }.sumOf { it.quantity }
    val effectiveQuantity=old.quantity+priorCorrections
    val next=item.currentStock+newQuantity-effectiveQuantity
    require(next>=-0.000001) { "Stock cannot become negative / اسٹاک منفی نہیں ہو سکتا" }
    val previous=dao.context() ?: StockContext()
    dao.context(previous.copy(reason=reason,documentId=old.id,createdBy=actor))
    try { db.financeDao().updateInventoryItem(item.copy(currentStock=next.coerceAtLeast(0.0),lastUpdatedMillis=System.currentTimeMillis())) }
    finally { dao.context(previous) }
  }
  suspend fun correctMovement(id:String,quantity:Double,actor:String="owner")=adjustMovement(id,quantity,"EDIT_CORRECTION",actor)
  suspend fun removeMovement(id:String,actor:String="owner")=adjustMovement(id,0.0,"REMOVE_CORRECTION",actor)
'''
if "private suspend fun adjustMovement(" not in s:
    if s.count(anchor)!=1: raise SystemExit("BusinessCore movement anchor mismatch")
    s=s.replace(anchor,anchor+block,1)
p.write_text(s,encoding="utf-8")

p=root/"app/src/main/java/com/example/ui/screens/PremiumInventoryScreen.kt"
s=p.read_text(encoding="utf-8")
if "import android.content.Intent" not in s:
    s=s.replace("import androidx.compose.ui.platform.LocalContext","import androidx.compose.ui.platform.LocalContext\nimport android.content.Intent",1)
ca="  onDeleteItem: (InventoryItem) -> Unit = {},\n"
cb='''  onCorrectMovement: (String,Double,(String?)->Unit)->Unit={_,_,done->done("Not available")},
  onRemoveMovement: (String,(String?)->Unit)->Unit={_,done->done("Not available")},
'''
if "onCorrectMovement:" not in s:
    if s.count(ca)!=1: raise SystemExit("InventoryScreen callback anchor mismatch")
    s=s.replace(ca,ca+cb,1)
sa="  var selectedMovement by remember { mutableStateOf<com.example.business.StockMovement?>(null) }\n"
sb='''  var editingMovement by remember { mutableStateOf<com.example.business.StockMovement?>(null) }
  var removingMovement by remember { mutableStateOf<com.example.business.StockMovement?>(null) }
  var movementQuantity by remember { mutableStateOf("") }
  var movementError by remember { mutableStateOf("") }
'''
if "var editingMovement by remember" not in s:
    if s.count(sa)!=1: raise SystemExit("Movement state anchor mismatch")
    s=s.replace(sa,sa+sb,1)
if "val context = LocalContext.current" not in s:
    la="  val isUrdu = uiState.appLanguage == AppLanguage.URDU\n"
    if s.count(la)!=1: raise SystemExit("Inventory language anchor mismatch")
    s=s.replace(la,"  val context = LocalContext.current\n"+la,1)

old='''      text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Text(productName,fontWeight=FontWeight.Bold)
        Text(uiState.word("Quantity: ${movement.quantity}","مقدار: ${movement.quantity}"))
        Text(uiState.word("Reason: ${movement.reason}","وجہ: ${movement.reason}"))
        Text(uiState.word("Date: ${SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).format(Date(movement.createdAt))}","تاریخ: ${SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale("en","PK")).format(Date(movement.createdAt))}"))
        Text(uiState.word("Recorded by: ${movement.createdBy}","درج کرنے والا: ${movement.createdBy}"))
        if(movement.documentId.isNotBlank()) Text(uiState.word("Reference: ${movement.documentId}","حوالہ: ${movement.documentId}"))
      }},confirmButton={TextButton(onClick={selectedMovement=null}){Text(uiState.word("Close","بند کریں"))}})
'''
new='''      text={Column(verticalArrangement=Arrangement.spacedBy(9.dp)) {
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
          val body="${productName}\\nQuantity: ${movement.quantity}\\nReason: ${movement.reason}\\nDate: ${SimpleDateFormat("dd MMM yyyy HH:mm",Locale("en","PK")).format(Date(movement.createdAt))}\\nReference: ${movement.documentId}"
          runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,body),uiState.word("Share movement details","اسٹاک انٹری شیئر کریں"))) }
            .onFailure { android.widget.Toast.makeText(context,it.localizedMessage ?: "Unable to share",android.widget.Toast.LENGTH_LONG).show() }
        },modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.Share,null); Spacer(Modifier.width(7.dp)); Text(uiState.word("Share details","تفصیل شیئر کریں")) }
      }},confirmButton={TextButton(onClick={selectedMovement=null;movementError=""}){Text(uiState.word("Close","بند کریں"))}})
'''
if 'uiState.word("Share details","تفصیل شیئر کریں")' not in s:
    if old not in s: raise SystemExit("Stock movement detail dialog anchor mismatch")
    s=s.replace(old,new,1)

dialogs='''  editingMovement?.let { movement ->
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

'''
marker="  if (advanced) {\n    BackHandler { advanced=false }\n"
if "removingMovement?.let" not in s:
    if s.count(marker)!=1: raise SystemExit("Movement action dialog insertion anchor mismatch")
    s=s.replace(marker,dialogs+marker,1)

old_group='''        filtered.groupBy { SimpleDateFormat("MMMM yyyy",Locale.ENGLISH).format(Date(it.createdAt)) }.forEach { (month, monthMovements) ->
          item(key="stock-month-$month") { Text(month,Modifier.fillMaxWidth().padding(top=8.dp,bottom=2.dp),style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary) }
          items(monthMovements,key={it.id}) { movement ->
'''
new_group='''        filtered.groupBy { SimpleDateFormat("yyyy",Locale.ENGLISH).format(Date(it.createdAt)) }
          .toSortedMap(compareByDescending { it }).forEach { (year, yearMovements) ->
          item(key="stock-year-$year") { Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()) { Text(year,Modifier.padding(horizontal=15.dp,vertical=10.dp),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer) } }
          yearMovements.groupBy { SimpleDateFormat("MMMM",Locale.ENGLISH).format(Date(it.createdAt)) }.forEach { (month, monthMovements) ->
          item(key="stock-month-$year-$month") { Text("$month $year",Modifier.fillMaxWidth().padding(top=8.dp,bottom=2.dp),style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary) }
          items(monthMovements,key={it.id}) { movement ->
'''
if 'key="stock-year-$year"' not in s:
    if old_group not in s: raise SystemExit("Stock movement grouping anchor mismatch")
    s=s.replace(old_group,new_group,1)
    tail='''              click={selectedMovement=movement})
          }
        }
'''
    if tail not in s: raise SystemExit("Stock movement grouping closing anchor mismatch")
    s=s.replace(tail,'''              click={selectedMovement=movement})
          }
          }
        }
''',1)
p.write_text(s,encoding="utf-8")

p=root/"app/src/main/java/com/example/MainActivity.kt"
s=p.read_text(encoding="utf-8")
old='''            onDeleteItem = { item -> viewModel.deleteInventoryItem(item) },
            onAddToCart = { item -> viewModel.addToCart(item.id, 1.0) },'''
new='''            onDeleteItem = { item -> viewModel.deleteInventoryItem(item) },
            onCorrectMovement = { id, quantity, done -> viewModel.businessAction({ correctMovement(id, quantity) }, done) },
            onRemoveMovement = { id, done -> viewModel.businessAction({ removeMovement(id) }, done) },
            onAddToCart = { item -> viewModel.addToCart(item.id, 1.0) },'''
if "onCorrectMovement = { id, quantity, done" not in s:
    if old not in s: raise SystemExit("MainActivity stock callback anchor mismatch")
    s=s.replace(old,new,1)
p.write_text(s,encoding="utf-8")

test=root/"app/src/test/java/com/example/BusinessCoreTest.kt"
t=test.read_text(encoding="utf-8")
if "correctingAndRemovingMovementKeepsStockAndAuditHistory" not in t:
    pos=t.rfind("\n}")
    if pos<0: raise SystemExit("BusinessCoreTest class end not found")
    case='''\n  @Test fun correctingAndRemovingMovementKeepsStockAndAuditHistory() = runBlocking {
    val db=db();try {
      val dao=db.financeDao();val id=dao.insertInventoryItem(InventoryItem(name="Audit stock",currentStock=10.0))
      val core=BusinessCore(db);val original=db.businessDao().allMovements().first {it.itemId==id && it.quantity==10.0}
      core.correctMovement(original.id,8.0);assertEquals(8.0,dao.getInventoryItemById(id)!!.currentStock,0.000001)
      core.correctMovement(original.id,9.0);assertEquals(9.0,dao.getInventoryItemById(id)!!.currentStock,0.000001)
      core.removeMovement(original.id);assertEquals(0.0,dao.getInventoryItemById(id)!!.currentStock,0.000001)
      val corrections=db.businessDao().allMovements().filter {it.documentId==original.id}
      assertEquals(2,corrections.count {it.reason=="EDIT_CORRECTION"})
      assertEquals(1,corrections.count {it.reason=="REMOVE_CORRECTION"})
      assertEquals(-10.0,corrections.sumOf {it.quantity},0.000001)
      assertEquals(0.0,db.businessDao().derivedStock(id),0.000001)
    } finally {db.close()}
  }
'''
    t=t[:pos]+case+t[pos:]
    test.write_text(t,encoding="utf-8")

print("Applied stock history edit/reversal, share details, year/month grouping, and regression test.")
