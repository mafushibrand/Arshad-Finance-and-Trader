package com.example.business

import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.FinanceDatabase
import com.example.data.model.*
import com.example.data.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.util.UUID

@Entity(tableName = "business_records")
data class BusinessRecord(@PrimaryKey val id: String = UUID.randomUUID().toString(), val kind: String,
  val title: String, val party: String = "", val amount: Double = 0.0, val status: String = "OPEN",
  val payload: String = "{}", val createdAt: Long = System.currentTimeMillis(), val updatedAt: Long = System.currentTimeMillis(),
  val createdBy: String = "owner", val branchId: String = "main", val warehouseId: String = "main", val archived: Boolean = false)
@Entity(tableName = "stock_movements")
data class StockMovement(@PrimaryKey val id: String, val itemId: Long, val quantity: Double,
  val reason: String, val createdAt: Long, val createdBy: String = "local", val branchId: String = "main", val warehouseId: String = "main",
  @ColumnInfo(defaultValue = "''") val documentId: String = "")
@Dao
interface BusinessDao {
  @Query("SELECT * FROM business_records ORDER BY createdAt DESC") fun records(): Flow<List<BusinessRecord>>
  @Query("SELECT * FROM business_records ORDER BY createdAt DESC") suspend fun allRecords(): List<BusinessRecord>
  @Query("SELECT * FROM business_records WHERE id=:id") suspend fun record(id: String): BusinessRecord?
  @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(record: BusinessRecord)
  @Update suspend fun update(record: BusinessRecord)
  @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertRecords(records: List<BusinessRecord>)
  @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC") fun movements(): Flow<List<StockMovement>>
  @Query("SELECT * FROM stock_movements") suspend fun allMovements(): List<StockMovement>
  @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertMovements(records: List<StockMovement>)
  @Query("SELECT COALESCE(SUM(quantity),0) FROM stock_movements WHERE itemId=:id") suspend fun derivedStock(id: Long): Double
  @Query("SELECT COALESCE(SUM(quantity),0) FROM stock_movements WHERE itemId=:id AND branchId=:branch AND warehouseId=:warehouse") suspend fun locationStock(id: Long, branch: String, warehouse: String): Double
  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun context(context: StockContext)
  @Query("SELECT * FROM stock_context WHERE id=1") suspend fun context(): StockContext?
  @Query("DELETE FROM business_records") suspend fun clearRecords()
  @Query("DELETE FROM stock_movements") suspend fun clearMovements()
}
object BusinessSchema {
  fun install(db: SupportSQLiteDatabase) {
    db.execSQL("""CREATE TABLE IF NOT EXISTS business_records (id TEXT NOT NULL PRIMARY KEY, kind TEXT NOT NULL, title TEXT NOT NULL, party TEXT NOT NULL, amount REAL NOT NULL, status TEXT NOT NULL, payload TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, createdBy TEXT NOT NULL, branchId TEXT NOT NULL, warehouseId TEXT NOT NULL, archived INTEGER NOT NULL)""")
    db.execSQL("""CREATE TABLE IF NOT EXISTS stock_movements (id TEXT NOT NULL PRIMARY KEY, itemId INTEGER NOT NULL, quantity REAL NOT NULL, reason TEXT NOT NULL, createdAt INTEGER NOT NULL, createdBy TEXT NOT NULL, branchId TEXT NOT NULL, warehouseId TEXT NOT NULL)""")
    // Capture every legacy inventory write as well as new workflows, in the same SQLite transaction.
    db.execSQL("""CREATE TRIGGER IF NOT EXISTS stock_insert AFTER INSERT ON inventory_items BEGIN INSERT INTO stock_movements (id,itemId,quantity,reason,createdAt,createdBy,branchId,warehouseId) VALUES(lower(hex(randomblob(16))),NEW.id,NEW.currentStock-COALESCE((SELECT SUM(quantity) FROM stock_movements WHERE itemId=NEW.id),0),'OPENING',NEW.lastUpdatedMillis,'local','main','main'); END""")
    db.execSQL("""CREATE TRIGGER IF NOT EXISTS stock_update AFTER UPDATE OF currentStock ON inventory_items WHEN NEW.currentStock != OLD.currentStock BEGIN INSERT INTO stock_movements (id,itemId,quantity,reason,createdAt,createdBy,branchId,warehouseId) VALUES(lower(hex(randomblob(16))),NEW.id,NEW.currentStock-OLD.currentStock,'STOCK_CHANGE',NEW.lastUpdatedMillis,'local','main','main'); END""")
    db.execSQL("""CREATE TRIGGER IF NOT EXISTS stock_delete AFTER DELETE ON inventory_items BEGIN INSERT INTO stock_movements (id,itemId,quantity,reason,createdAt,createdBy,branchId,warehouseId) VALUES(lower(hex(randomblob(16))),OLD.id,-OLD.currentStock,'REMOVED',OLD.lastUpdatedMillis,'local','main','main'); END""")
  }
  val callback = object: RoomDatabase.Callback() { override fun onCreate(db: SupportSQLiteDatabase) { install(db); WorkflowSchema.install(db) } }
  val migration = object: androidx.room.migration.Migration(6,7) {
    override fun migrate(db: SupportSQLiteDatabase) {
      db.execSQL("ALTER TABLE inventory_items ADD COLUMN detailsJson TEXT NOT NULL DEFAULT '{}'")
      install(db)
      db.execSQL("INSERT INTO stock_movements SELECT lower(hex(randomblob(16))),id,currentStock,'MIGRATED_OPENING',lastUpdatedMillis,'local','main','main' FROM inventory_items")
    }
  }
}
class BusinessCore(private val db: FinanceDatabase) {
  val records = db.businessDao().records()
  val movements = db.businessDao().movements()
  private suspend fun adjustMovement(movementId: String, newQuantity: Double, reason: String, actor: String) = db.withTransaction {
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
  suspend fun saveCatalogCategory(name: String, oldName: String? = null) = db.withTransaction {
    val clean = name.trim()
    require(clean.isNotBlank()) { "Enter a category name / کیٹیگری کا نام درج کریں" }
    val dao = db.businessDao()
    val current = dao.allRecords().filter { it.kind == "CATALOG_CATEGORY" && !it.archived }
    require(current.none { it.title.equals(clean, true) && !it.title.equals(oldName ?: "", true) }) { "Category already exists / کیٹیگری پہلے موجود ہے" }
    if (oldName != null) {
      val old = current.firstOrNull { it.title.equals(oldName, true) }
      if (old != null) dao.update(old.copy(archived = true, updatedAt = System.currentTimeMillis()))
      else dao.insert(BusinessRecord(kind = "CATALOG_CATEGORY", title = oldName.trim(), payload = "{}", archived = true))
      db.financeDao().getAllInventoryItems().first().filter { it.category.equals(oldName, true) }.forEach { item ->
        db.financeDao().updateInventoryItem(item.copy(category = clean, lastUpdatedMillis = System.currentTimeMillis()))
      }
    }
    dao.insert(BusinessRecord(kind = "CATALOG_CATEGORY", title = clean, payload = "{}"))
  }
  suspend fun deleteCatalogCategory(name: String) = db.withTransaction {
    val dao = db.businessDao()
    val category = dao.allRecords().firstOrNull { it.kind == "CATALOG_CATEGORY" && !it.archived && it.title.equals(name, true) }
    if (category != null) dao.update(category.copy(archived = true, updatedAt = System.currentTimeMillis()))
    else dao.insert(BusinessRecord(kind = "CATALOG_CATEGORY", title = name.trim(), payload = "{}", archived = true))
    db.financeDao().getAllInventoryItems().first().filter { it.category.equals(name, true) }.forEach { item ->
      db.financeDao().updateInventoryItem(item.copy(category = "Uncategorized", lastUpdatedMillis = System.currentTimeMillis()))
    }
  }
  private fun validMoney(amount: Double) = require(amount.isFinite() && amount >= 0) { "Enter a valid amount / درست رقم درج کریں" }
  suspend fun create(kind: String, title: String, party: String, amount: Double, payload: String = "{}", actor: String = "owner") = db.withTransaction {
    require(kind in listOf("JOB","APPOINTMENT","PROJECT","BOM","SUPPLIER","QUOTATION","ORDER","CHALLAN","RENTAL","SUBSCRIPTION","BRANCH","WAREHOUSE"))
    require(title.isNotBlank()) { "Enter a name / نام درج کریں" }; validMoney(amount); JSONObject(payload)
    val records = db.businessDao().allRecords()
    require(records.none { !it.archived && it.kind == kind && it.title.equals(title.trim(),true) && it.party.equals(party.trim(),true) }) { "This record already exists / یہ ریکارڈ پہلے سے موجود ہے" }
    val data=JSONObject(payload)
    val record = BusinessRecord(kind=kind,title=title.trim(),party=party.trim(),amount=amount,payload=payload,createdBy=actor,branchId=data.optString("branch","main").ifBlank { "main" },warehouseId=data.optString("warehouse","main").ifBlank { "main" })
    db.businessDao().insert(record); audit("CREATE",record.id,actor); record
  }
  private suspend fun saveRoznamchaParty(name:String,type:String,phone:String,address:String,actor:String):BusinessRecord? {
    val clean=name.trim()
    if(clean.isBlank()) return null
    require(type in listOf("CLIENT","VENDOR","SUPPLIER","DEALER","OTHER"))
    val dao=db.businessDao()
    val old=dao.allRecords().firstOrNull { it.kind=="ROZNAMCHA_PARTY" && it.title.equals(clean,true) }
    val payload=JSONObject(old?.payload ?: "{}").put("type",type).put("phone",phone.trim()).put("address",address.trim())
    if(old!=null) {
      val updated=old.copy(title=clean,party=type,payload=payload.toString(),updatedAt=System.currentTimeMillis())
      dao.update(updated); return updated
    }
    val created=BusinessRecord(kind="ROZNAMCHA_PARTY",title=clean,party=type,payload=payload.toString(),createdBy=actor)
    dao.insert(created); return created
  }
  suspend fun roznamchaEntry(amount: Double, income: Boolean, dateMillis: Long, note: String, accountId: Long, actor: String, party: String = "", requestId: String = UUID.randomUUID().toString(), partyType:String="CLIENT", partyPhone:String="", partyAddress:String="") = db.withTransaction {
    validMoney(amount)
    require(amount > 0.0) { "Enter a positive amount / درست رقم درج کریں" }
    require(note.isNotBlank()) { "Enter entry description / اندراج کی تفصیل درج کریں" }
    require(requestId.isNotBlank()) { "Invalid entry request / اندراج کی درخواست درست نہیں" }
    val reference = "ROZNAMCHA/${requestId.trim()}"
    // Reuse one request ID across taps/retries; check before changing the cash balance.
    if (db.financeDao().getTransactionsByReference(reference).isNotEmpty()) return@withTransaction
    val account = db.financeDao().getAllAccountsList().firstOrNull { it.id == accountId }
      ?: error("Choose a valid cash account / درست کیش اکاؤنٹ منتخب کریں")
    val partyRecord=saveRoznamchaParty(party,partyType,partyPhone,partyAddress,actor)
    val now = System.currentTimeMillis()
    db.financeDao().changeAccountBalance(account.id, if (income) amount else -amount)
    db.financeDao().insertTransaction(Transaction(
      title = if (income) "Roznamcha • Cash In" else "Roznamcha • Cash Out",
      amount = amount,
      type = if (income) TransactionType.INCOME else TransactionType.EXPENSE,
      category = "Roznamcha",
      icon = if (income) "💰" else "🧾",
      accountName = account.name,
      dateMillis = dateMillis,
      note = note.trim(),
      recipientInfo = party.trim(),
      paymentMethod = partyRecord?.let { "ROZNAMCHA_PARTY:${it.id}" } ?: "",
      transactionRef = reference,
      updatedAt = now,
      createdBy = actor
    ))
  }
  suspend fun upsertRoznamchaPartyMaster(name: String, type: String, phone: String, address: String,
    actor: String, profilePhotoUri: String? = null) = db.withTransaction {
    require(name.isNotBlank()) { "Enter party name / پارٹی کا نام درج کریں" }
    val party = saveRoznamchaParty(name, type, phone, address, actor)
      ?: error("Party name is required / پارٹی کا نام ضروری ہے")
    if (profilePhotoUri != null) {
      val payload = JSONObject(party.payload)
      if (profilePhotoUri.isBlank()) payload.remove("profilePhotoUri") else payload.put("profilePhotoUri", profilePhotoUri)
      val updated = party.copy(payload = payload.toString())
      db.businessDao().update(updated)
      updated
    } else party
  }
  suspend fun updateRoznamchaPromise(id: String, date: Long?, email: String) = db.withTransaction {
    val dao = db.businessDao()
    val party = dao.record(id) ?: error("Party no longer exists")
    require(party.kind == "ROZNAMCHA_PARTY" && !party.archived)
    require(email.isBlank() || android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
      "Enter a valid email address / درست ای میل درج کریں"
    }
    val payload = JSONObject(PaymentPromise.write(party.payload, date)).put("email", email.trim())
    dao.update(party.copy(payload = payload.toString(), updatedAt = System.currentTimeMillis()))
  }

  suspend fun migrateLegacyRoznamchaParties(actor:String) = db.withTransaction {
    val dao=db.businessDao()
    val txs=db.financeDao().getAllTransactions().first().filter { it.category=="Roznamcha" && it.recipientInfo.isNotBlank() }
    val masters=dao.allRecords().filter { it.kind=="ROZNAMCHA_PARTY" }.toMutableList()
    txs.forEach { tx ->
      val name=tx.recipientInfo.trim()
      var master=masters.firstOrNull { it.title.equals(name,true) }
      if(master==null) {
        master=BusinessRecord(kind="ROZNAMCHA_PARTY",title=name,party="OTHER",payload=JSONObject().put("type","OTHER").put("phone","").put("address","").toString(),createdBy=actor)
        dao.insert(master);masters.add(master)
      }
      val link="ROZNAMCHA_PARTY:${master.id}"
      if(tx.paymentMethod!=link) db.financeDao().updateTransaction(tx.copy(paymentMethod=link,updatedAt=System.currentTimeMillis()))
    }
  }
  suspend fun updateRoznamchaEntry(oldId:Long,amount:Double,income:Boolean,dateMillis:Long,note:String,accountId:Long,party:String,partyType:String,partyPhone:String,partyAddress:String,actor:String) = db.withTransaction {
    validMoney(amount); require(amount>0 && note.isNotBlank())
    val dao=db.financeDao()
    val old=dao.getTransactionById(oldId) ?: error("Roznamcha entry not found / اندراج نہیں ملا")
    require(old.category=="Roznamcha")
    val accounts=dao.getAllAccountsList()
    val newAccount=accounts.firstOrNull { it.id==accountId } ?: error("Choose a valid cash account / درست اکاؤنٹ منتخب کریں")
    val oldAccount=accounts.firstOrNull { it.name==old.accountName } ?: error("Previous cash account missing / پرانا اکاؤنٹ نہیں ملا")
    val oldSigned=if(old.type==TransactionType.INCOME) old.amount else -old.amount
    val newSigned=if(income) amount else -amount
    if(oldAccount.id==newAccount.id) dao.changeAccountBalance(newAccount.id,newSigned-oldSigned)
    else { dao.changeAccountBalance(oldAccount.id,-oldSigned); dao.changeAccountBalance(newAccount.id,newSigned) }
    val master=saveRoznamchaParty(party,partyType,partyPhone,partyAddress,actor)
    dao.updateTransaction(old.copy(title=if(income)"Roznamcha • Cash In" else "Roznamcha • Cash Out",amount=amount,type=if(income)TransactionType.INCOME else TransactionType.EXPENSE,accountName=newAccount.name,dateMillis=dateMillis,note=note.trim(),recipientInfo=party.trim(),paymentMethod=master?.let { "ROZNAMCHA_PARTY:${it.id}" } ?: "",updatedAt=System.currentTimeMillis()))
    audit("ROZNAMCHA_EDIT",oldId.toString(),actor)
  }
  suspend fun addRoznamchaArchive(name:String,mime:String,path:String,size:Long,documentDate:Long,actor:String) = db.withTransaction {
    require(name.isNotBlank() && (mime=="application/pdf" || mime.startsWith("image/")))
    require(path.contains("/roznamcha-archive/") && size>=0)
    val record=BusinessRecord(kind="ROZNAMCHA_ARCHIVE",title=name.trim(),payload=JSONObject().put("mime",mime).put("path",path).put("size",size).put("documentDate",documentDate).toString(),createdAt=documentDate,updatedAt=System.currentTimeMillis(),createdBy=actor)
    db.businessDao().insert(record); record
  }
  suspend fun saveLedgerArchive(kind: String, id: String?, name: String, mime: String, path: String,
    size: Long, entries: List<ArchivedLedgerRow>, actor: String) = db.withTransaction {
    require(kind in listOf(ArchivedLedger.KHATA, ArchivedLedger.PERSONAL, ArchivedLedger.ROZNAMCHA))
    require(name.isNotBlank() && path.isNotBlank() && entries.size <= 2500)
    val dao = db.businessDao()
    val previous = id?.let { requireNotNull(dao.record(it)) { "Archived file no longer exists" } }
    require(previous == null || previous.kind == kind && !previous.archived)
    val metadata = if (previous == null) JSONObject() else JSONObject(previous.payload)
    val payload = metadata.put("mime", mime).put("path", path).put("size", size)
      .put("entries", ArchivedLedger.encode(entries)).toString()
    if (previous == null) dao.insert(BusinessRecord(kind = kind, title = name, payload = payload, createdBy = actor))
    else dao.update(previous.copy(payload = payload, updatedAt = System.currentTimeMillis()))
  }

  suspend fun changeArchivedLedgerEntry(kind: String, sourceId: String, index: Int,
    expected: ArchivedLedgerRow, replacement: ArchivedLedgerRow?) = db.withTransaction {
    val dao = db.businessDao()
    val source = requireNotNull(dao.record(sourceId)) { "Archived file no longer exists" }
    require(source.kind == kind && !source.archived)
    val entries = ArchivedLedger.entries(source).toMutableList()
    require(entries.getOrNull(index) == expected) { "This entry changed. Open the latest version and try again." }
    if (replacement == null) entries.removeAt(index) else entries[index] = replacement
    val payload = JSONObject(source.payload).put("entries", ArchivedLedger.encode(entries))
    dao.update(source.copy(payload = payload.toString(), updatedAt = System.currentTimeMillis()))
  }

  private suspend fun audit(action: String, id: String, actor: String) { db.businessDao().insert(BusinessRecord(kind="AUDIT",title=action,party=id,createdBy=actor,status="RECORDED")) }
  suspend fun complete(id: String, actor: String) = db.withTransaction {
    val record = db.businessDao().record(id) ?: error("Record no longer exists")
    require(record.kind !in listOf("AUDIT","SUPPLIER_DEBIT","SUPPLIER_CREDIT","PRODUCTION","PRODUCTION_ORDER","RENTAL_CONTRACT","RENTAL_DEPOSIT","RENTAL_DEPOSIT_APPLIED","RENTAL_DEPOSIT_REFUND","RAW_MATERIAL_ISSUE"))
    require(record.status != "COMPLETED") { "Already completed / پہلے مکمل ہو چکا ہے" }
    db.businessDao().update(record.copy(status="COMPLETED",updatedAt=System.currentTimeMillis())); audit("COMPLETE",id,actor)
  }
  // Supplier balance is derived from signed entries. Cash and payable changes are atomic.
  suspend fun supplierEntry(supplier: String, amount: Double, payment: Boolean, note: String, actor: String) = db.withTransaction {
    validMoney(amount); require(amount > 0 && supplier.isNotBlank())
    val dao = db.businessDao(); val name = supplier.trim()
    if (payment) {
      val due = dao.allRecords().filter { it.party == name }.sumOf { if(it.kind=="SUPPLIER_DEBIT") it.amount else if(it.kind=="SUPPLIER_CREDIT") -it.amount else 0.0 }
      require(amount <= due + 0.000001) { "Payment exceeds supplier balance / ادائیگی سپلائر کے بقایا سے زیادہ ہے" }
      val account = db.financeDao().getAllAccountsList().firstOrNull { it.accountType.contains("Cash",true) } ?: error("Create a cash account first / پہلے کیش اکاؤنٹ بنائیں")
      var allocation=amount
      dao.allRecords().filter {it.kind=="PURCHASE_BILL"&&it.party==name}.sortedBy {it.createdAt}.forEach {bill -> val data=JSONObject(bill.payload);val paid=data.optDouble("paid");val returnedCredits=dao.allRecords().filter {it.kind=="PURCHASE_RETURN"&&JSONObject(it.payload).optString("sourceId")==bill.id}.sumOf {JSONObject(it.payload).optDouble("dueCredit")};val part=minOf(allocation,(bill.amount-paid-returnedCredits).coerceAtLeast(0.0));if(part>0){dao.update(bill.copy(payload=data.put("paid",paid+part).toString(),updatedAt=System.currentTimeMillis()));allocation-=part}}
      db.financeDao().changeAccountBalance(account.id,-amount)
      db.financeDao().insertTransaction(Transaction(title="Supplier payment: $name",amount=amount,type=TransactionType.EXPENSE,category="Supplier payment",icon="💵",accountName=account.name,note=note,transactionRef="SUPPLIER/${UUID.randomUUID()}"))
    }
    val record=BusinessRecord(kind=if(payment) "SUPPLIER_CREDIT" else "SUPPLIER_DEBIT",title=note.ifBlank { if(payment) "Payment" else "Supplier bill / opening balance" },party=name,amount=amount,createdBy=actor,status="POSTED")
    dao.insert(record); audit("SUPPLIER_ENTRY",record.id,actor)
  }
  // Staff Book: persistent staff master, date-wise attendance and cash-backed payroll.
  suspend fun createStaffMember(name:String,role:String,phone:String,monthlySalary:Double,actor:String="owner") = db.withTransaction {
    val clean=name.trim();require(clean.isNotBlank()) { "Enter staff name / عملے کا نام درج کریں" }
    require(monthlySalary.isFinite() && monthlySalary>=0) { "Enter a valid monthly salary / ماہانہ تنخواہ درست درج کریں" }
    val dao=db.businessDao();require(dao.allRecords().none {it.kind=="STAFF_MEMBER"&&!it.archived&&(it.title.equals(clean,true)||(phone.isNotBlank()&&JSONObject(it.payload).optString("phone")==phone.trim()))}) { "Staff member already exists / عملے کا رکن پہلے سے موجود ہے" }
    val payload=JSONObject().put("phone",phone.trim()).put("monthlySalary",monthlySalary).put("active",true).toString()
    val record=BusinessRecord(kind="STAFF_MEMBER",title=clean,party=role.trim(),amount=monthlySalary,payload=payload,createdBy=actor)
    dao.insert(record);audit("STAFF_CREATED",record.id,actor);record
  }
  suspend fun markStaffAttendance(staffId:String,dateMillis:Long,status:String,note:String="",actor:String="owner") = db.withTransaction {
    require(status in listOf("PRESENT","HALF_DAY","ABSENT","LEAVE"))
    val dao=db.businessDao();val staff=dao.record(staffId) ?: error("Staff member not found / عملے کا رکن نہیں ملا")
    require(staff.kind=="STAFF_MEMBER"&&!staff.archived) { "Staff member is inactive / عملے کا رکن فعال نہیں" }
    val day=java.text.SimpleDateFormat("yyyyMMdd",java.util.Locale.US).format(java.util.Date(dateMillis))
    val duplicate=dao.allRecords().any {it.kind=="STAFF_ATTENDANCE"&&it.party==staffId&&org.json.JSONObject(it.payload).optString("day")==day}
    require(!duplicate) { "Attendance already recorded for this date / اس تاریخ کی حاضری پہلے درج ہے" }
    val record=BusinessRecord(kind="STAFF_ATTENDANCE",title=staff.title,party=staffId,amount=when(status){"PRESENT"->1.0;"HALF_DAY"->0.5;else->0.0},status=status,payload=JSONObject().put("day",day).put("dateMillis",dateMillis).put("note",note.trim()).toString(),createdBy=actor)
    dao.insert(record);audit("STAFF_ATTENDANCE",record.id,actor);record
  }
  suspend fun payStaffSalary(staffId:String,amount:Double,accountId:Long,dateMillis:Long,note:String="",actor:String="owner") = db.withTransaction {
    require(amount.isFinite()&&amount>0) { "Enter a valid payment / ادائیگی کی رقم درست درج کریں" }
    val records=db.businessDao().allRecords();val staff=records.firstOrNull {it.id==staffId&&it.kind=="STAFF_MEMBER"&&!it.archived} ?: error("Staff member not found / عملے کا رکن نہیں ملا")
    val month=java.text.SimpleDateFormat("yyyyMM",java.util.Locale.US).format(java.util.Date(dateMillis))
    val attendance=records.filter {it.kind=="STAFF_ATTENDANCE"&&it.party==staffId&&org.json.JSONObject(it.payload).optString("day").startsWith(month)}
    val earned=attendance.sumOf {it.amount}*(staff.amount/30.0)
    val paid=records.filter {it.kind=="STAFF_PAYROLL"&&it.party==staffId&&java.text.SimpleDateFormat("yyyyMM",java.util.Locale.US).format(java.util.Date(it.createdAt))==month}.sumOf {it.amount}
    require(amount<=earned-paid+0.000001) { "Payment exceeds earned salary (${(earned-paid).coerceAtLeast(0.0)}) / ادائیگی کمائی گئی تنخواہ سے زیادہ ہے" }
    val dao=db.financeDao();val account=dao.getAllAccountsList().firstOrNull {it.id==accountId} ?: error("Choose a valid cash account / درست کیش اکاؤنٹ منتخب کریں")
    require(account.balance+0.000001>=amount) { "Insufficient account balance / اکاؤنٹ میں رقم کم ہے" }
    dao.changeAccountBalance(account.id,-amount)
    dao.insertTransaction(com.example.data.model.Transaction(title="Staff salary: ${staff.title}",amount=amount,type=com.example.data.model.TransactionType.EXPENSE,category="Staff payroll",icon="👥",accountName=account.name,dateMillis=dateMillis,note=note.trim(),recipientInfo=staff.title,transactionRef="STAFF-PAYROLL/${java.util.UUID.randomUUID()}",createdBy=actor))
    val record=BusinessRecord(kind="STAFF_PAYROLL",title="Salary payment • ${staff.title}",party=staffId,amount=amount,status="PAID",payload=JSONObject().put("month",month).put("accountId",accountId).put("note",note.trim()).toString(),createdAt=dateMillis,createdBy=actor)
    db.businessDao().insert(record);audit("STAFF_PAYROLL",record.id,actor);record
  }
  suspend fun setStaffActive(staffId:String,active:Boolean,actor:String="owner") = db.withTransaction {
    val dao=db.businessDao();val staff=dao.record(staffId) ?: error("Staff member not found")
    require(staff.kind=="STAFF_MEMBER")
    dao.update(staff.copy(payload=JSONObject(staff.payload).put("active",active).toString(),archived=!active,updatedAt=System.currentTimeMillis()))
    audit(if(active)"STAFF_REACTIVATED" else "STAFF_ARCHIVED",staffId,actor)
  }
  suspend fun produce(bomId: String, outputQuantity: Double, wastage: Double, actor: String) = db.withTransaction {
    require(outputQuantity.isFinite() && outputQuantity > 0 && wastage.isFinite() && wastage >= 0) { "Enter valid output/wastage / پیداوار اور ضیاع درست درج کریں" }
    val bom=db.businessDao().record(bomId) ?: error("Select a recipe / BOM")
    require(bom.kind=="BOM")
    val data=JSONObject(bom.payload); val outputId=data.getLong("outputId"); val ingredients=data.getJSONArray("ingredients")
    val output=db.financeDao().getInventoryItemById(outputId) ?: error("Output product missing")
    val usage=mutableMapOf<Long,Double>(); val batchQuantity=outputQuantity+wastage
    for(i in 0 until ingredients.length()) { val line=ingredients.getJSONObject(i); val qty=line.getDouble("quantity")*batchQuantity; val id=line.getLong("itemId"); require(qty.isFinite() && qty > 0 && id != outputId); usage[id]=(usage[id] ?: 0.0)+qty }
    require(usage.isNotEmpty()); var cost=0.0
    usage.forEach { (id,qty) -> val item=db.financeDao().getInventoryItemById(id) ?: error("Ingredient missing"); require(item.currentStock+0.000001>=qty) { "Insufficient stock: ${item.name} / اسٹاک کم ہے" }; cost+=qty*item.costPrice }
    require(cost.isFinite())
    usage.forEach { (id,qty) -> db.financeDao().deductInventoryStock(id,qty) }
    val average = (output.currentStock*output.costPrice+cost)/(output.currentStock+outputQuantity)
    db.financeDao().updateInventoryItem(output.copy(currentStock=output.currentStock+outputQuantity,costPrice=average,lastUpdatedMillis=System.currentTimeMillis()))
    val record=BusinessRecord(kind="PRODUCTION",title=bom.title,amount=cost,payload=JSONObject().put("bomId",bomId).put("outputId",outputId).put("outputQuantity",outputQuantity).put("wastage",wastage).toString(),status="POSTED",createdBy=actor)
    db.businessDao().insert(record); audit("PRODUCE",record.id,actor)
  }
}
