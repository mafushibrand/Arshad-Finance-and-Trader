from pathlib import Path
import sys
root=Path(sys.argv[1])

p=root/"app/src/main/java/com/example/ui/screens/AdvancedWorkspaceScreen.kt"
s=p.read_text(encoding="utf-8")
if "import androidx.compose.ui.text.font.FontWeight" not in s:
    s=s.replace("import androidx.compose.ui.Modifier","import androidx.compose.ui.Modifier\nimport androidx.compose.ui.text.font.FontWeight",1)
old='''    else AlertDialog(onDismissRequest={selected=null},title={Text(record.title)},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("${record.party} • ${workflowStatus(state,record.status)}");Text(state.money(record.amount));val d=JSONObject(record.payload)
      if(record.kind=="PRODUCTION_ORDER"){Text("${state.word("Planned quantity","منصوبہ مقدار")}: ${d.optDouble("plannedQuantity")}");Text("${state.word("Batch","بیچ")}: ${d.optString("batch")}")}
      if(record.kind=="APPOINTMENT"&&d.has("start"))Text("${businessTime(d.getLong("start"))} → ${businessTime(d.getLong("end"))}\\n${d.optString("staff")}")
      if(record.kind=="RENTAL_CONTRACT"){Text("${state.word("Quantity / deposit","مقدار / ڈپازٹ")}: ${d.optDouble("quantity")} / ${state.money(d.optDouble("deposit"))}");Text("${state.word("Due","واپسی وقت")}: ${businessTime(d.getLong("due"))}")}
      if(owner){when {record.kind=="PRODUCTION_ORDER"&&record.status=="PLANNED"->PremiumButton(state.word("Issue raw materials","خام مال جاری کریں"),{viewModel.advancedAction({issueProduction(record.id)}){done(it)}});record.kind=="PRODUCTION_ORDER"&&record.status=="WIP"->PremiumButton(state.word("Finish production","پیداوار مکمل کریں"),{action="finish"});record.kind=="RENTAL_CONTRACT"&&record.status=="ACTIVE"->PremiumButton(state.word("Return and settle","واپسی اور تصفیہ"),{action="return"});record.kind=="APPOINTMENT"&&record.status in listOf("OPEN","BOOKED")-> {PremiumButton(state.word("Reschedule","وقت تبدیل کریں"),{action="reschedule"});PremiumButton(state.word("Create service invoice","سروس کا بل بنائیں"),{selected=null;billing=record})}}
        if(record.kind=="PRODUCTION_ORDER"&&record.status in listOf("PLANNED","WIP")||record.kind=="APPOINTMENT"&&record.status in listOf("OPEN","BOOKED"))TextButton(onClick={action="cancel"}){Text(state.word("Cancel workflow","منسوخ کریں"))}}
    }},confirmButton={TextButton(onClick={selected=null}){Text(state.word("Close","بند"))}})
'''
new='''    else BusinessForm(record.title,state.word("Close","بند کریں"),{selected=null},{selected=null}) {
      val d=JSONObject(record.payload)
      Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=androidx.compose.foundation.shape.RoundedCornerShape(20.dp),modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
          Text(workflowStatus(state,record.status),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onPrimaryContainer)
          Text(state.money(record.amount),style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer)
          if(record.party.isNotBlank()) Text(record.party,color=MaterialTheme.colorScheme.onPrimaryContainer)
        }
      }
      if(record.kind=="PRODUCTION_ORDER"){Metric(state.word("Planned quantity","منصوبہ مقدار"),d.optDouble("plannedQuantity").toString());Text(state.word("Batch / lot: ","بیچ / لاٹ: ")+d.optString("batch"))}
      if(record.kind=="APPOINTMENT"&&d.has("start")){Metric(state.word("Appointment time","اپائنٹمنٹ کا وقت"),businessTime(d.getLong("start")));Text(businessTime(d.getLong("start"))+" → "+businessTime(d.getLong("end")));Text(d.optString("staff"))}
      if(record.kind=="RENTAL_CONTRACT"){Metric(state.word("Quantity / deposit","مقدار / ڈپازٹ"),d.optDouble("quantity").toString()+" / "+state.money(d.optDouble("deposit")));Text(state.word("Due","واپسی وقت")+": "+businessTime(d.getLong("due")))}
      if(owner){
        when {
          record.kind=="PRODUCTION_ORDER"&&record.status=="PLANNED"->PremiumButton(state.word("Issue raw materials","خام مال جاری کریں"),{viewModel.advancedAction({issueProduction(record.id)}){done(it)}})
          record.kind=="PRODUCTION_ORDER"&&record.status=="WIP"->PremiumButton(state.word("Finish production","پیداوار مکمل کریں"),{action="finish"})
          record.kind=="RENTAL_CONTRACT"&&record.status=="ACTIVE"->PremiumButton(state.word("Return and settle","واپسی اور تصفیہ"),{action="return"})
          record.kind=="APPOINTMENT"&&record.status in listOf("OPEN","BOOKED")-> {PremiumButton(state.word("Reschedule","وقت تبدیل کریں"),{action="reschedule"});PremiumButton(state.word("Create service invoice","سروس کا بل بنائیں"),{selected=null;billing=record})}
        }
        if(record.kind=="PRODUCTION_ORDER"&&record.status in listOf("PLANNED","WIP")||record.kind=="APPOINTMENT"&&record.status in listOf("OPEN","BOOKED")) TextButton(onClick={action="cancel"}){Text(state.word("Cancel workflow","منسوخ کریں"))}
      }
    }
'''
if 'else BusinessForm(record.title,state.word("Close","بند کریں"),{selected=null},{selected=null}) {' not in s:
    if old not in s: raise SystemExit("AdvancedWorkspace detail popup anchor mismatch")
    s=s.replace(old,new,1)
p.write_text(s,encoding="utf-8")

p=root/"app/src/main/java/com/example/ui/screens/TradeWorkspaceScreen.kt"
s=p.read_text(encoding="utf-8")
if "import androidx.compose.ui.text.font.FontWeight" not in s:
    s=s.replace("import androidx.compose.ui.Modifier","import androidx.compose.ui.Modifier\nimport androidx.compose.ui.text.font.FontWeight",1)
old='''    } else AlertDialog(onDismissRequest={selected=null},title={Text(record.title)},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
      Text(record.party+"\\n"+record.status+"\\n"+state.money(record.amount))
      tradeLines(record.payload).forEach {line->val item=state.inventoryItems.find {it.id==line.itemId};Text((item?.name ?: "#"+line.itemId)+" • "+line.quantity+" "+(item?.unit ?: "")+" • "+state.money(line.quantity*line.price))}
      val data=JSONObject(record.payload)
      if(data.has("reason"))Text(data.optString("reason"))
      if(data.has("resolution"))Text(data.optString("resolution"))
      if(data.has("refund"))Text(state.word("Refund: ","واپسی ادائیگی: ")+state.money(data.optDouble("refund")))
      if(data.has("dueCredit"))Text(state.word("Khata adjustment: ","کھاتہ تبدیلی: ")+state.money(data.optDouble("dueCredit")))
    }},confirmButton={if(owner&&record.status=="OPEN") Column {
      if(record.kind=="COMPLAINT_RETURN") {
        TextButton(onClick={source=record;section="COMPLAINT_RETURN";selected=null;form=true}){Text(state.word("Return goods / refund","سامان واپس / رقم واپس"))}
        TextButton(onClick={viewModel.tradeAction({closeComplaint(record.id,"Resolved without refund")}){done(it)}}){Text(state.word("Resolve without refund","رقم واپسی کے بغیر حل"))}
      }
      if(record.kind=="PURCHASE_ORDER")TextButton(onClick={source=record;section="PURCHASE_BILL";selected=null;form=true}){Text(state.word("Receive goods / GRN","سامان وصول کریں"))}
      if(record.kind=="QUOTATION")TextButton(onClick={viewModel.tradeAction({convertSales(record.id,"ORDER")}){done(it)}}){Text(state.word("Convert to order","آرڈر بنائیں"))}
      if(record.kind=="ORDER")TextButton(onClick={viewModel.tradeAction({convertSales(record.id,"CHALLAN")}){done(it)}}){Text(state.word("Create delivery challan","ڈلیوری چالان بنائیں"))}
      if(record.kind in listOf("ORDER","CHALLAN"))TextButton(onClick={viewModel.tradeAction({convertSales(record.id,"INVOICE")}){done(it)}}){Text(state.word("Post invoice / Khata","بل / کھاتہ درج کریں"))}
    }},dismissButton={TextButton(onClick={selected=null}){Text(state.word("Close","بند کریں"))}})
'''
new='''    } else BusinessForm(record.title,state.word("Close","بند کریں"),{selected=null},{selected=null}) {
      val data=JSONObject(record.payload)
      Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=androidx.compose.foundation.shape.RoundedCornerShape(20.dp),modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
          Text(record.status,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onPrimaryContainer)
          Text(state.money(record.amount),style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer)
          if(record.party.isNotBlank()) Text(record.party,color=MaterialTheme.colorScheme.onPrimaryContainer)
        }
      }
      tradeLines(record.payload).forEach {line->val item=state.inventoryItems.find {it.id==line.itemId};ListTile(item?.name ?: "#"+line.itemId,(line.quantity.toString()+" "+(item?.unit ?: "")+" × "+state.money(line.price)),Icons.Default.Inventory2,trailing=state.money(line.quantity*line.price))}
      if(data.has("reason"))Text(state.word("Reason: ","وجہ: ")+data.optString("reason"))
      if(data.has("resolution"))Text(state.word("Resolution: ","حل: ")+data.optString("resolution"))
      if(data.has("refund"))Metric(state.word("Refund","واپسی ادائیگی"),state.money(data.optDouble("refund")))
      if(data.has("dueCredit"))Metric(state.word("Khata adjustment","کھاتہ تبدیلی"),state.money(data.optDouble("dueCredit")))
      if(owner&&record.status=="OPEN") {
        if(record.kind=="COMPLAINT_RETURN") {
          PremiumButton(state.word("Return goods / refund","سامان واپس / رقم واپس"),{source=record;section="COMPLAINT_RETURN";selected=null;form=true})
          OutlinedButton(onClick={viewModel.tradeAction({closeComplaint(record.id,"Resolved without refund")}){done(it)}},modifier=Modifier.fillMaxWidth()){Text(state.word("Resolve without refund","رقم واپسی کے بغیر حل"))}
        }
        if(record.kind=="PURCHASE_ORDER") PremiumButton(state.word("Receive goods / GRN","سامان وصول کریں"),{source=record;section="PURCHASE_BILL";selected=null;form=true})
        if(record.kind=="QUOTATION") PremiumButton(state.word("Convert to order","آرڈر بنائیں"),{viewModel.tradeAction({convertSales(record.id,"ORDER")}){done(it)}})
        if(record.kind=="ORDER") PremiumButton(state.word("Create delivery challan","ڈلیوری چالان بنائیں"),{viewModel.tradeAction({convertSales(record.id,"CHALLAN")}){done(it)}})
        if(record.kind in listOf("ORDER","CHALLAN")) PremiumButton(state.word("Post invoice / Khata","بل / کھاتہ درج کریں"),{viewModel.tradeAction({convertSales(record.id,"INVOICE")}){done(it)}})
      }
    }
'''
if 'ListTile(item?.name ?: "#"+line.itemId' not in s:
    if old not in s: raise SystemExit("TradeWorkspace detail popup anchor mismatch")
    s=s.replace(old,new,1)
p.write_text(s,encoding="utf-8")
print("Converted Advanced and Trade workspace detail popups into full-width bilingual detail forms.")
