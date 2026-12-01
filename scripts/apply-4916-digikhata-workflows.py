from pathlib import Path
import sys
root=Path(sys.argv[1])

p=root/'app/src/main/java/com/example/business/BusinessCore.kt'
s=p.read_text(encoding='utf-8')
anchor='  suspend fun produce(bomId: String, outputQuantity: Double, wastage: Double, actor: String) = db.withTransaction {'
if 'suspend fun createStaffMember(' not in s:
    block='''  // Staff Book: persistent staff master, date-wise attendance and cash-backed payroll.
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
'''
    if anchor not in s: raise SystemExit('BusinessCore insertion anchor missing')
    s=s.replace(anchor,block+anchor,1);p.write_text(s,encoding='utf-8')

screen='''package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StaffBookScreen(state:FinanceUiState,viewModel:FinanceViewModel,onBack:()->Unit={}) {
  val active=state.businessRecords.filter {it.kind=="STAFF_MEMBER"&&!it.archived}.sortedBy {it.title.lowercase(Locale.ROOT)}
  val month=SimpleDateFormat("yyyyMM",Locale.US).format(Date())
  val attendance=state.businessRecords.filter {it.kind=="STAFF_ATTENDANCE"&&JSONObject(it.payload).optString("day").startsWith(month)}
  val payroll=state.businessRecords.filter {it.kind=="STAFF_PAYROLL"&&JSONObject(it.payload).optString("month")==month}
  var addOpen by remember {mutableStateOf(false)};var name by remember {mutableStateOf("")};var role by remember {mutableStateOf("")};var phone by remember {mutableStateOf("")};var salary by remember {mutableStateOf("")};var error by remember {mutableStateOf("")};var notice by remember {mutableStateOf("")}
  var payStaff by remember {mutableStateOf<com.example.business.BusinessRecord?>(null)};var payAmount by remember {mutableStateOf("")};var payAccount by remember {mutableStateOf("")};var payNote by remember {mutableStateOf("")}
  fun action(block:suspend com.example.business.BusinessCore.()->Unit,onDone:()->Unit={}) { viewModel.businessAction(block){problem->if(problem==null){notice=state.word("Saved successfully","محفوظ ہو گیا");error="";onDone()}else error=problem} }
  PremiumPage(state.word("Staff Book","اسٹاف بک"),state.word("Staff profiles, daily attendance and salary payments","عملے کی تفصیل، روزانہ حاضری اور تنخواہ کی ادائیگی"),Icons.Default.Groups,footer={PremiumButton(state.word("Add staff member","عملے کا نیا رکن"),{addOpen=true})}) {
    item {TextButton(onClick=onBack){Icon(Icons.Default.ArrowBack,null);Spacer(Modifier.width(6.dp));Text(state.word("Back to business workspace","کاروباری مرکز واپس"))}}
    item {Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Metric(state.word("Active staff","فعال عملہ"),active.size.toString(),modifier=Modifier.weight(1f));Metric(state.word("Attendance this month","اس ماہ حاضری"),attendance.size.toString(),modifier=Modifier.weight(1f));Metric(state.word("Salary paid","ادا شدہ تنخواہ"),state.money(payroll.sumOf {it.amount}),modifier=Modifier.weight(1f))}}
    if(error.isNotBlank()) item {Text(error,color=MaterialTheme.colorScheme.error)}
    if(notice.isNotBlank()) item {Text(notice,color=MaterialTheme.colorScheme.primary)}
    if(active.isEmpty()) item {EmptyList(state.word("No staff members yet","ابھی عملے کا کوئی رکن نہیں"),state.word("Add your first employee to start attendance and payroll","حاضری اور تنخواہ کے لیے پہلا ملازم شامل کریں"),Icons.Default.Groups)}
    items(active,key={"staff-${it.id}"}) {staff->
      val meta=JSONObject(staff.payload);val rows=attendance.filter {it.party==staff.id};val paid=payroll.filter {it.party==staff.id}.sumOf {it.amount}
      Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement=Arrangement.SpaceBetween,modifier=Modifier.fillMaxWidth()) {Column(Modifier.weight(1f)){Text(staff.title,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium);Text(listOf(staff.party,meta.optString("phone")).filter{it.isNotBlank()}.joinToString(" • "),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};Text(state.money(staff.amount)+" / "+state.word("month","ماہانہ"),fontWeight=FontWeight.SemiBold)}
          Text("${state.word("Days recorded","درج حاضری")}: ${rows.size} • ${state.word("Paid","ادا شدہ")}: ${state.money(paid)}",style=MaterialTheme.typography.bodySmall)
          Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) { listOf("PRESENT" to state.word("Present","حاضر"),"HALF_DAY" to state.word("Half day","آدھا دن"),"ABSENT" to state.word("Absent","غیر حاضر")).forEach {(key,label)->OutlinedButton(onClick={action({markStaffAttendance(staff.id,System.currentTimeMillis(),key)})},modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=4.dp)){Text(label,maxLines=1)}} }
          Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {Button(onClick={payStaff=staff;payAmount="";payNote="";payAccount=state.accounts.firstOrNull()?.id?.toString().orEmpty()},modifier=Modifier.weight(1f)){Icon(Icons.Default.Payments,null);Spacer(Modifier.width(5.dp));Text(state.word("Pay salary","تنخواہ ادا کریں"))};TextButton(onClick={action({setStaffActive(staff.id,false)})}){Text(state.word("Archive","آرکائیو"))}}
        }
      }
    }
  }
  if(addOpen) AlertDialog(onDismissRequest={addOpen=false},title={Text(state.word("Add staff member","عملے کا رکن شامل کریں"))},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(name,{name=it},label={Text(state.word("Full name","پورا نام"))});OutlinedTextField(role,{role=it},label={Text(state.word("Role / designation","عہدہ"))});OutlinedTextField(phone,{phone=it},label={Text(state.word("Phone","فون"))});OutlinedTextField(salary,{salary=it},label={Text(state.word("Monthly salary","ماہانہ تنخواہ"))})}},confirmButton={TextButton(onClick={val amount=salary.toDoubleOrNull();if(amount==null)error=state.word("Enter a valid salary","درست تنخواہ درج کریں") else action({createStaffMember(name,role,phone,amount)}){addOpen=false;name="";role="";phone="";salary=""}}){Text(state.word("Save","محفوظ کریں"))}},dismissButton={TextButton(onClick={addOpen=false}){Text(state.word("Cancel","منسوخ"))}})
  payStaff?.let {staff->AlertDialog(onDismissRequest={payStaff=null},title={Text(state.word("Pay salary","تنخواہ ادا کریں"))},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text(staff.title);OutlinedTextField(payAmount,{payAmount=it},label={Text(state.word("Payment amount","ادائیگی کی رقم"))});OutlinedTextField(payAccount,{payAccount=it},label={Text(state.word("Cash / bank account ID","کیش / بینک اکاؤنٹ ID"))});OutlinedTextField(payNote,{payNote=it},label={Text(state.word("Note","تفصیل"))})}},confirmButton={TextButton(onClick={val amount=payAmount.toDoubleOrNull();val account=payAccount.toLongOrNull();if(amount==null||account==null)error=state.word("Enter valid amount and account ID","درست رقم اور اکاؤنٹ منتخب کریں") else action({payStaffSalary(staff.id,amount,account,System.currentTimeMillis(),payNote)}){payStaff=null}}){Text(state.word("Confirm payment","ادائیگی کی تصدیق"))}},dismissButton={TextButton(onClick={payStaff=null}){Text(state.word("Cancel","منسوخ"))}})}
}
'''
sp=root/'app/src/main/java/com/example/ui/screens/StaffBookScreen.kt'
if not sp.exists(): sp.write_text(screen,encoding='utf-8')

p=root/'app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt';s=p.read_text(encoding='utf-8')
if '"STAFF" to text("Staff Book"' not in s:s=s.replace('"SUPPLIER" to text("Suppliers","سپلائر"),','"SUPPLIER" to text("Suppliers","سپلائر"),"STAFF" to text("Staff Book","اسٹاف بک"),',1)
if 'if(section=="STAFF") { StaffBookScreen(state,viewModel){section="JOB"}; return }' not in s:
  anchor='  PremiumPage(if(startSection=="ROZNAMCHA"'
  if anchor not in s:raise SystemExit('BusinessOperations PremiumPage anchor missing')
  s=s.replace(anchor,'  if(section=="STAFF") { StaffBookScreen(state,viewModel){section="JOB"}; return }\\n'+anchor,1)
p.write_text(s,encoding='utf-8')

test='''package com.example
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.business.*
import com.example.data.local.FinanceDatabase
import com.example.data.model.Account
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date
import java.util.Locale
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
class StaffBookWorkflowTest {
 private val context:Context=ApplicationProvider.getApplicationContext()
 private fun db()=Room.inMemoryDatabaseBuilder(context,FinanceDatabase::class.java).addCallback(BusinessSchema.callback).build()
 @Test fun staffAttendanceAndPayrollPersistAndPostCashAtomically()=runBlocking {
  val db=db();try {
   val dao=db.financeDao();val account=dao.insertAccount(Account(name="Cash",accountType="Cash",balance=5000.0,accountNumber="STAFF-CASH"));val core=BusinessCore(db)
   val staff=core.createStaffMember("Ali","Cashier","03001234567",30000.0)
   val date=java.util.Calendar.getInstance().apply {set(java.util.Calendar.DAY_OF_MONTH,15);set(java.util.Calendar.HOUR_OF_DAY,12);set(java.util.Calendar.MINUTE,0);set(java.util.Calendar.SECOND,0);set(java.util.Calendar.MILLISECOND,0)}.timeInMillis
   core.markStaffAttendance(staff.id,date,"PRESENT");core.markStaffAttendance(staff.id,date+86400000,"HALF_DAY")
   assertTrue(runCatching {core.markStaffAttendance(staff.id,date,"PRESENT")}.isFailure)
   core.payStaffSalary(staff.id,1500.0,account,date,"Half-month advance")
   assertEquals(3500.0,dao.getAllAccountsList().single().balance,0.000001)
   assertEquals(1,dao.getTransactionCount());assertEquals(1,db.businessDao().allRecords().count {it.kind=="STAFF_PAYROLL"})
   assertTrue(runCatching {core.payStaffSalary(staff.id,1000.0,account,date,"Overpayment")}.isFailure)
   assertEquals(3500.0,dao.getAllAccountsList().single().balance,0.000001)
  } finally {db.close()}
 }
}
'''
tp=root/'app/src/test/java/com/example/StaffBookWorkflowTest.kt'
if not tp.exists():tp.write_text(test,encoding='utf-8')
print('Added persistent Staff Book, daily attendance and cash-backed payroll with regression coverage.')
