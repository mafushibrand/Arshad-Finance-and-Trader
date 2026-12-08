package com.example.business

import androidx.room.withTransaction
import com.example.data.local.FinanceDatabase
import org.json.JSONObject

/** Separate personal journal: never creates shop invoices, changes stock or business customer balances. */
class PersonalKhataEngine(private val db: FinanceDatabase) {
  suspend fun contact(name: String, phone: String, photoUri: String = "", description: String = ""): BusinessRecord = db.withTransaction {
    require(name.trim().isNotEmpty()) { "Enter a name / نام درج کریں" }
    require(db.businessDao().allRecords().none {it.kind=="PERSONAL_CONTACT" && !it.archived && it.title.equals(name.trim(),true)}) { "Name already exists / یہ نام پہلے موجود ہے" }
    val r=BusinessRecord(kind="PERSONAL_CONTACT",title=name.trim(),payload=JSONObject().put("phone",phone.trim()).put("profilePhotoUri",photoUri).put("description",description.trim()).toString(),branchId="personal",warehouseId="personal")
    db.businessDao().insert(r); r
  }
  suspend fun updateContact(id:String,name:String,phone:String,photoUri:String,description:String) = db.withTransaction {
    require(name.trim().isNotEmpty()) { "Enter a name / نام درج کریں" }
    val dao=db.businessDao();val old=dao.record(id) ?: error("Person not found / ریکارڈ نہیں ملا")
    require(old.kind=="PERSONAL_CONTACT" && !old.archived)
    require(dao.allRecords().none {it.kind=="PERSONAL_CONTACT" && it.id!=id && !it.archived && it.title.equals(name.trim(),true)}) { "Name already exists / یہ نام پہلے موجود ہے" }
    val payload=runCatching{JSONObject(old.payload)}.getOrDefault(JSONObject())
      .put("phone",phone.trim()).put("profilePhotoUri",photoUri).put("description",description.trim())
    dao.update(old.copy(title=name.trim(),payload=payload.toString(),updatedAt=System.currentTimeMillis()))
  }
  suspend fun archiveContact(id:String) = db.withTransaction {
    val dao=db.businessDao();val old=dao.record(id) ?: error("Person not found / ریکارڈ نہیں ملا")
    require(old.kind=="PERSONAL_CONTACT")
    // Archive rather than hard-delete: the customer's historic entries remain available for audit/restore.
    dao.update(old.copy(archived=true,updatedAt=System.currentTimeMillis()))
  }
  suspend fun entry(contactId: String, amount: Double, direction: String, note: String, attachmentUri: String = "", dateMillis:Long = System.currentTimeMillis()) = db.withTransaction {
    require(amount.isFinite() && amount>0 && amount<=1e12) { "Enter a valid amount / درست رقم درج کریں" }
    require(direction in listOf("GAVE","RECEIVED"))
    val contact=db.businessDao().record(contactId) ?: error("Choose a person / نام منتخب کریں")
    require(contact.kind=="PERSONAL_CONTACT" && !contact.archived)
    val r=BusinessRecord(kind="PERSONAL_ENTRY",title=note.trim().ifBlank {direction},party=contactId,amount=amount,status="POSTED",payload=JSONObject().put("direction",direction).put("note",note.trim()).put("attachmentUri",attachmentUri).put("transactionDateMillis",dateMillis).toString(),createdAt=dateMillis,updatedAt=System.currentTimeMillis(),branchId="personal",warehouseId="personal")
    db.businessDao().insert(r)
    db.businessDao().insert(BusinessRecord(kind="AUDIT",title="PERSONAL_ENTRY",party=r.id,status="RECORDED",branchId="personal",warehouseId="personal"))
  }
  companion object {
    fun balance(records:List<BusinessRecord>,id:String):Double=records.filter {it.kind=="PERSONAL_ENTRY" && it.party==id && !it.archived}.sumOf {if(JSONObject(it.payload).optString("direction")=="GAVE")it.amount else -it.amount}
  }
}
