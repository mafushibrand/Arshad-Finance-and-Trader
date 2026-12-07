from pathlib import Path
import sys

root = Path(sys.argv[1])
p = root / "app/src/main/java/com/example/ui/screens/BusinessReportDetails.kt"
s = p.read_text(encoding="utf-8")

old = '''  var section by remember {mutableStateOf("Stock")}
  val reports='''
new = '''  var section by remember {mutableStateOf("Stock")}
  var reportRangeDays by remember {mutableIntStateOf(0)}
  val reportCutoff = if (reportRangeDays == 0) start else maxOf(start, System.currentTimeMillis() - reportRangeDays.toLong() * 86400000L)
  val reportSales = sales.filter { reportRangeDays == 0 || it.dateMillis >= reportCutoff }
  val reports='''
if old not in s:
    if "var reportRangeDays by remember" not in s:
        raise SystemExit("Detailed report state anchor missing")
else:
    s = s.replace(old, new, 1)

old = '''      reports.forEach { (key,label) -> FilterChip(selected=section==key,onClick={section=key},label={Text(label,maxLines=1)}) }
    }
    when(section) {'''
new = '''      reports.forEach { (key,label) -> FilterChip(selected=section==key,onClick={section=key},label={Text(label,maxLines=1)}) }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
      listOf(0 to state.word("All dates","تمام تاریخیں"),7 to state.word("7 days","7 دن"),30 to state.word("30 days","30 دن"),90 to state.word("90 days","90 دن")).forEach { (days,label) ->
        FilterChip(selected=reportRangeDays==days,onClick={reportRangeDays=days},label={Text(label,maxLines=1)})
      }
    }
    when(section) {'''
if old not in s:
    if "reportRangeDays==days" not in s:
        raise SystemExit("Detailed report date filter insertion anchor missing")
else:
    s = s.replace(old, new, 1)

# Scope replacements to the report body, leaving the function parameter intact.
head, body = s.split('  when(section) {', 1)
body = body.replace('sales.groupBy', 'reportSales.groupBy')
body = body.replace('sales.sumOf', 'reportSales.sumOf')
body = body.replace('sales.flatMap', 'reportSales.flatMap')
body = body.replace('state.invoices.filter {it.remainingBalance>0 &&', 'state.invoices.filter {(reportRangeDays == 0 || it.dateMillis >= reportCutoff) && it.remainingBalance>0 &&')
body = body.replace('it.createdAt>=start', 'it.createdAt>=reportCutoff')
s = head + '  when(section) {' + body

if "reportRangeDays==days" not in s or "reportSales" not in s:
    raise SystemExit("Date filter verification failed")
p.write_text(s, encoding="utf-8")
print("Added All/7/30/90-day filters to detailed reports and scoped invoice/record totals to the selected window.")
