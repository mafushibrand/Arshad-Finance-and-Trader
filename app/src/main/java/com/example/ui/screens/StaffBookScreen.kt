package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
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
      val meta=JSONObject(staff.payload);val rows=attendance.filter {it.party==staff.id};val paid=payroll.filter {it.party==staff.id}.sumOf {it.amount};val earned=rows.sumOf {it.amount}*(staff.amount/30.0)
      Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement=Arrangement.SpaceBetween,modifier=Modifier.fillMaxWidth()) {Column(Modifier.weight(1f)){Text(staff.title,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium);Text(listOf(staff.party,meta.optString("phone")).filter{it.isNotBlank()}.joinToString(" • "),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};Text(state.money(staff.amount)+" / "+state.word("month","ماہانہ"),fontWeight=FontWeight.SemiBold)}
          Text("${state.word("Days recorded","درج حاضری")}: ${rows.size} • ${state.word("Earned","کمائی")}: ${state.money(earned)} • ${state.word("Paid","ادا شدہ")}: ${state.money(paid)} • ${state.word("Due","بقایا")}: ${state.money((earned-paid).coerceAtLeast(0.0))}",style=MaterialTheme.typography.bodySmall)
          Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) { listOf("PRESENT" to state.word("Present","حاضر"),"HALF_DAY" to state.word("Half day","آدھا دن"),"ABSENT" to state.word("Absent","غیر حاضر")).forEach {(key,label)->OutlinedButton(onClick={action({markStaffAttendance(staff.id,System.currentTimeMillis(),key)})},modifier=Modifier.weight(1f),contentPadding=PaddingValues(horizontal=4.dp)){Text(label,maxLines=1)}} }
          Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {Button(onClick={payStaff=staff;payAmount="";payNote="";payAccount=state.accounts.firstOrNull()?.id?.toString().orEmpty()},modifier=Modifier.weight(1f)){Icon(Icons.Default.Payments,null);Spacer(Modifier.width(5.dp));Text(state.word("Pay salary","تنخواہ ادا کریں"))};TextButton(onClick={action({setStaffActive(staff.id,false)})}){Text(state.word("Archive","آرکائیو"))}}
        }
      }
    }
  }
  if(addOpen) AlertDialog(onDismissRequest={addOpen=false},title={Text(state.word("Add staff member","عملے کا رکن شامل کریں"))},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(name,{name=it},label={Text(state.word("Full name","پورا نام"))});OutlinedTextField(role,{role=it},label={Text(state.word("Role / designation","عہدہ"))});OutlinedTextField(phone,{phone=it},label={Text(state.word("Phone","فون"))});OutlinedTextField(salary,{salary=it},label={Text(state.word("Monthly salary","ماہانہ تنخواہ"))})}},confirmButton={TextButton(onClick={val amount=salary.toDoubleOrNull();if(amount==null)error=state.word("Enter a valid salary","درست تنخواہ درج کریں") else action({createStaffMember(name,role,phone,amount)}){addOpen=false;name="";role="";phone="";salary=""}}){Text(state.word("Save","محفوظ کریں"))}},dismissButton={TextButton(onClick={addOpen=false}){Text(state.word("Cancel","منسوخ"))}})
  payStaff?.let {staff->AlertDialog(onDismissRequest={payStaff=null},title={Text(state.word("Pay salary","تنخواہ ادا کریں"))},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text(staff.title);OutlinedTextField(payAmount,{payAmount=it},label={Text(state.word("Payment amount","ادائیگی کی رقم"))});Text(state.word("Pay from account","ادائیگی کا اکاؤنٹ"),fontWeight=FontWeight.SemiBold);state.accounts.forEach {account->FilterChip(selected=payAccount==account.id.toString(),onClick={payAccount=account.id.toString()},label={Text("${account.name} • ${state.money(account.balance)}")})};OutlinedTextField(payNote,{payNote=it},label={Text(state.word("Note","تفصیل"))})}},confirmButton={TextButton(onClick={val amount=payAmount.toDoubleOrNull();val account=payAccount.toLongOrNull();if(amount==null||account==null)error=state.word("Enter valid amount and account ID","درست رقم اور اکاؤنٹ منتخب کریں") else action({payStaffSalary(staff.id,amount,account,System.currentTimeMillis(),payNote)}){payStaff=null}}){Text(state.word("Confirm payment","ادائیگی کی تصدیق"))}},dismissButton={TextButton(onClick={payStaff=null}){Text(state.word("Cancel","منسوخ"))}})}
}
