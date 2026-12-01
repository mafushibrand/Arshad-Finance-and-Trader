from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/StaffBookScreen.kt"
s=p.read_text(encoding="utf-8")
op=root/"app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt"
ops=op.read_text(encoding="utf-8")
bad='if(section=="STAFF") { StaffBookScreen(state,viewModel){section="JOB"}; return }'+chr(92)+'n  PremiumPage'
good='if(section=="STAFF") { StaffBookScreen(state,viewModel){section="JOB"}; return }'+chr(10)+'  PremiumPage'
if bad in ops:
    ops=ops.replace(bad,good,1)
    op.write_text(ops,encoding="utf-8")
if "import androidx.compose.foundation.lazy.items" not in s:s=s.replace("import androidx.compose.foundation.layout.*\n","import androidx.compose.foundation.layout.*\nimport androidx.compose.foundation.lazy.items\n",1)
s=s.replace('val meta=JSONObject(staff.payload);val rows=attendance.filter {it.party==staff.id};val paid=payroll.filter {it.party==staff.id}.sumOf {it.amount}',
'val meta=JSONObject(staff.payload);val rows=attendance.filter {it.party==staff.id};val paid=payroll.filter {it.party==staff.id}.sumOf {it.amount};val earned=rows.sumOf {it.amount}*(staff.amount/30.0)')
s=s.replace('Text("${state.word("Days recorded","درج حاضری")}: ${rows.size} • ${state.word("Paid","ادا شدہ")}: ${state.money(paid)}",style=MaterialTheme.typography.bodySmall)',
'Text("${state.word("Days recorded","درج حاضری")}: ${rows.size} • ${state.word("Earned","کمائی")}: ${state.money(earned)} • ${state.word("Paid","ادا شدہ")}: ${state.money(paid)} • ${state.word("Due","بقایا")}: ${state.money((earned-paid).coerceAtLeast(0.0))}",style=MaterialTheme.typography.bodySmall)')
s=s.replace('OutlinedTextField(payAccount,{payAccount=it},label={Text(state.word("Cash / bank account ID","کیش / بینک اکاؤنٹ ID"))});OutlinedTextField(payNote,{payNote=it},label={Text(state.word("Note","تفصیل"))})',
'Text(state.word("Pay from account","ادائیگی کا اکاؤنٹ"),fontWeight=FontWeight.SemiBold);state.accounts.forEach {account->FilterChip(selected=payAccount==account.id.toString(),onClick={payAccount=account.id.toString()},label={Text("${account.name} • ${state.money(account.balance)}")})};OutlinedTextField(payNote,{payNote=it},label={Text(state.word("Note","تفصیل"))})')
p.write_text(s,encoding="utf-8")
print("Improved payroll due visibility and account selection.")
