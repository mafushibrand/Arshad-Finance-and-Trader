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
      val chartStart=if(days==0) sales.minOfOrNull { it.dateMillis } ?: (now-7L*86400000L) else maxOf(start,now-days.toLong()*86400000L)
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
old='''Column(horizontalAlignment = Alignment.End) { Text("${item.currentStock} ${item.unit}",fontWeight=FontWeight.Bold);Text("$currencySymbol ${String.format("%,.0f",item.currentStock*item.salePrice)}",style=MaterialTheme.typography.bodySmall) }'''
new='''Column(horizontalAlignment = Alignment.End) { Text("${item.currentStock} ${item.unit}",fontWeight=FontWeight.Bold);Text(w("Sale value: ","فروخت کی مالیت: ")+"$currencySymbol ${String.format("%,.0f",item.currentStock*item.salePrice)}",style=MaterialTheme.typography.bodySmall) }'''
if old in s:s=s.replace(old,new,1)
elif 'Sale value: ' not in s:raise SystemExit("Stock preview value label anchor missing")
p.write_text(s,encoding="utf-8")
print("PASS: report chart follows selected date period; stock export preview explicitly labels per-product sale value.")
