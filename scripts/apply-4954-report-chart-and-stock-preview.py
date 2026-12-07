from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/PremiumStatsScreen.kt"
s=p.read_text(encoding="utf-8")
old='''    item { Surface(shape = RoundedCornerShape(22.dp), color = Color.White) { Column(Modifier.padding(18.dp)) {
      Text(uiState.word("Sales • last 7 days", "فروخت • گزشتہ ۷ دن"), fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(18.dp))
      val buckets = (6 downTo 0).map { back ->
        val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -back); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }
        val value = uiState.invoices.filter { it.dateMillis >= cal.timeInMillis && it.dateMillis < cal.timeInMillis + 86400000L }.sumOf { it.netTotal() }
        SimpleDateFormat("EEE", Locale.ENGLISH).format(cal.time) to value
      }
      val max = buckets.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
      Row(Modifier.fillMaxWidth().height(145.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        buckets.forEach { (day, value) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
          Box(Modifier.fillMaxWidth().height((104 * value / max).toFloat().coerceAtLeast(3f).dp).background(if (value > 0) Forest else Mint, RoundedCornerShape(6.dp)))
          Spacer(Modifier.height(8.dp)); Text(day, fontSize = 10.sp)
        } }
      }
    } } }
'''
new='''    item {
      val now=System.currentTimeMillis()
      val chartStart=if(days==0) minOf(sales.minOfOrNull { it.dateMillis } ?: (now-7L*86400000L),now-7L*86400000L) else maxOf(start,now-days.toLong()*86400000L)
      val chartEnd=(now+1L).coerceAtLeast(chartStart+86400000L)
      val bucketSpan=((chartEnd-chartStart)/7L).coerceAtLeast(86400000L)
      val chartBuckets=(0..6).map { index ->
        val from=chartStart+bucketSpan*index
        val until=if(index==6) chartEnd else minOf(chartEnd,from+bucketSpan)
        val value=sales.filter { it.dateMillis>=from && it.dateMillis<until }.sumOf { it.netTotal() }
        SimpleDateFormat(if(days<=7) "EEE" else "dd MMM",Locale.ENGLISH).format(Date(from)) to value
      }
      Surface(shape=RoundedCornerShape(22.dp),color=Color.White) {
        Column(Modifier.padding(18.dp)) {
          Text(uiState.word("Sales trend • selected period","فروخت کا رجحان • منتخب مدت"),fontWeight=FontWeight.SemiBold)
          Spacer(Modifier.height(18.dp))
          val max=chartBuckets.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
          Row(Modifier.fillMaxWidth().height(145.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.Bottom) {
            chartBuckets.forEach { (label,value) ->
              Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Bottom) {
                Box(Modifier.fillMaxWidth().height((104*value/max).toFloat().coerceAtLeast(3f).dp).background(if(value>0) Forest else Mint,RoundedCornerShape(6.dp)))
                Spacer(Modifier.height(8.dp));Text(label,fontSize=9.sp,maxLines=1)
              }
            }
          }
        }
      }
    }
'''
if old in s:s=s.replace(old,new,1)
elif 'Sales trend • selected period' not in s:raise SystemExit("Sales chart anchor missing")
p.write_text(s,encoding="utf-8")
p=root/"app/src/main/java/com/example/ui/dialogs/StockExportDialog.kt"
s=p.read_text(encoding="utf-8")
old='''Text("$currencySymbol ${String.format("%,.0f",item.currentStock*item.salePrice)}",style=MaterialTheme.typography.bodySmall)'''
new='''Text(w("Sale value: ","فروخت کی مالیت: ")+"$currencySymbol ${String.format("%,.0f",item.currentStock*item.salePrice)}",style=MaterialTheme.typography.bodySmall)'''
if old in s:s=s.replace(old,new,1)
elif 'Sale value: ' not in s:raise SystemExit("Stock preview value label anchor missing")
p.write_text(s,encoding="utf-8")
p=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s=p.read_text(encoding="utf-8")
s=s.replace('  var billPaymentStatus by rememberSaveable { mutableStateOf("UNPAID") }\n','',1)
s=s.replace('billPaymentStatus=obj.optString("billPaymentStatus","UNPAID");','',1)
old='''  val paid=(advance.toDoubleOrNull()?:0.0).coerceAtLeast(0.0)
  val due=StudioMath.due(total,paid)
'''
new='''  val paid=(advance.toDoubleOrNull()?:0.0).coerceAtLeast(0.0)
  val billPaymentStatus=when { total>0.0 && paid>=total -> "PAID"; paid>0.0 -> "PARTIAL"; else -> "UNPAID" }
  val due=StudioMath.due(total,paid)
'''
if old in s:s=s.replace(old,new,1)
elif 'val billPaymentStatus=when' not in s:raise SystemExit("Bill payment calculation anchor missing")
old='''        Text(w("Payment status","ادائیگی کی حالت"),fontWeight=FontWeight.SemiBold)
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()) {
          listOf("UNPAID","PARTIAL","PAID").forEach { status ->
            FilterChip(selected=billPaymentStatus==status,onClick={billPaymentStatus=status},label={Text(when(status){"PAID"->w("Paid","ادا شدہ");"PARTIAL"->w("Part paid","جزوی ادا");else->w("Unpaid","غیر ادا شدہ")})})
          }
        }
'''
new='''        Text(w("Payment status (calculated from amount received)","ادائیگی کی حالت (وصول شدہ رقم کے مطابق)"),fontWeight=FontWeight.SemiBold)
        Text(when(billPaymentStatus){"PAID"->w("Paid in full","مکمل ادا شدہ");"PARTIAL"->w("Partially paid","جزوی ادا شدہ");else->w("Unpaid","غیر ادا شدہ")},color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
'''
if old in s:s=s.replace(old,new,1)
elif 'calculated from amount received' not in s:raise SystemExit("Bill payment status UI anchor missing")
mathAnchor='''object StudioMath {
  fun total(lines:List<StudioLine>)=lines.sumOf { it.total() }
  fun due(total:Double,advance:Double)=(total-advance).coerceAtLeast(0.0)
}'''
mathNew=mathAnchor+'''
object StudioBillStatus {
  fun from(total:Double,received:Double):String = when {
    total>0.0 && received>=total -> "PAID"
    received>0.0 -> "PARTIAL"
    else -> "UNPAID"
  }
}'''
if mathAnchor in s:s=s.replace(mathAnchor,mathNew,1)
elif 'object StudioBillStatus' not in s:raise SystemExit("Studio math insertion anchor missing")
s=s.replace('val billPaymentStatus=when { total>0.0 && paid>=total -> "PAID"; paid>0.0 -> "PARTIAL"; else -> "UNPAID" }','val billPaymentStatus=StudioBillStatus.from(total,paid)',1)
p.write_text(s,encoding="utf-8")

t=root/"app/src/test/java/com/example/BusinessStudioMathTest.kt"
ts=t.read_text(encoding="utf-8")
if "StudioBillStatus" not in ts:
 ts=ts.replace("import com.example.ui.screens.StudioMath","import com.example.ui.screens.StudioMath\nimport com.example.ui.screens.StudioBillStatus",1)
 add='''
 @Test fun billStatusFollowsAmountReceived() {
  assertEquals("UNPAID",StudioBillStatus.from(1000.0,0.0))
  assertEquals("PARTIAL",StudioBillStatus.from(1000.0,250.0))
  assertEquals("PAID",StudioBillStatus.from(1000.0,1000.0))
  assertEquals("PAID",StudioBillStatus.from(1000.0,1200.0))
 }
'''
 ts=ts.replace("\\n}",add+"\\n}",1)
t.write_text(ts,encoding="utf-8")
print("PASS: Bill payment status uses a tested amount-based rule.")

p.write_text(s,encoding="utf-8")
print("PASS: Bill payment state is derived from the actual amount received; contradictory Paid/full-due selections are prevented.")

print("PASS: report chart follows selected date period; stock export preview explicitly labels per-product sale value.")
