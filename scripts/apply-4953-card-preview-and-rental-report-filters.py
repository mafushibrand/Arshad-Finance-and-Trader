from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s=p.read_text(encoding="utf-8")
old='''    val activeCardTheme=StudioThemes.get(cardDesignId)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {'''
new='''    val activeCardTheme=StudioThemes.get(cardDesignId)
    val cardQrPreview=remember(name,owner,phone,address,email,website) {
      studioPreviewQr(StudioQrPayload.create(name,owner,phone,address,email,website))
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {'''
if old in s: s=s.replace(old,new,1)
elif new not in s: raise SystemExit("Business card preview state anchor missing")
old='''          Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.SpaceBetween) {
            Text("FRONT",color=androidx.compose.ui.graphics.Color.White.copy(alpha=.75f),style=MaterialTheme.typography.labelSmall)
            Column { Text(name.ifBlank{w("Business name","کاروبار کا نام")},color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,maxLines=1);Text(owner.ifBlank{w("Owner name","مالک کا نام")},color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1);Text(phone,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1) }
          }'''
new='''          Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.SpaceBetween) {
            Text("FRONT",color=androidx.compose.ui.graphics.Color.White.copy(alpha=.75f),style=MaterialTheme.typography.labelSmall)
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
              if(photo!=null) AsyncImage(model=photo,contentDescription=w("Card photo","کارڈ کی تصویر"),modifier=Modifier.size(38.dp),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
              if(logo!=null) AsyncImage(model=logo,contentDescription=w("Business logo","کاروباری لوگو"),modifier=Modifier.size(38.dp),contentScale=androidx.compose.ui.layout.ContentScale.Fit)
              Column(Modifier.weight(1f)) { Text(name.ifBlank{w("Business name","کاروبار کا نام")},color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,maxLines=1);Text(owner.ifBlank{w("Owner name","مالک کا نام")},color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1);Text(phone,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1) }
            }
          }'''
if old in s: s=s.replace(old,new,1)
elif "if(photo!=null) AsyncImage" not in s: raise SystemExit("Business card front preview anchor missing")
old='''          Surface(shape=RoundedCornerShape(6.dp),color=androidx.compose.ui.graphics.Color.White) { Text("QR",modifier=Modifier.padding(9.dp),color=androidx.compose.ui.graphics.Color(activeCardTheme.accent),fontWeight=FontWeight.Bold) }'''
new='''          Surface(shape=RoundedCornerShape(6.dp),color=androidx.compose.ui.graphics.Color.White) {
            if(cardQrPreview!=null) ComposeImage(bitmap=cardQrPreview.asImageBitmap(),contentDescription=w("Scan to save contact","رابطہ محفوظ کرنے کے لیے اسکین کریں"),modifier=Modifier.size(58.dp).padding(3.dp))
            else Text("QR",modifier=Modifier.padding(9.dp),color=androidx.compose.ui.graphics.Color(activeCardTheme.accent),fontWeight=FontWeight.Bold)
          }'''
if old in s: s=s.replace(old,new,1)
elif "cardQrPreview.asImageBitmap()" not in s: raise SystemExit("Business card QR preview anchor missing")
p.write_text(s,encoding="utf-8")

r=root/"app/src/main/java/com/example/ui/screens/BusinessReportDetails.kt"
s=r.read_text(encoding="utf-8")
old='''"Rentals" -> listOf(listOf("Contract","Party","Date","Amount","Status"))+state.businessRecords.filter{it.kind.startsWith("RENTAL")}.map'''
new='''"Rentals" -> listOf(listOf("Contract","Party","Date","Amount","Status"))+state.businessRecords.filter{it.createdAt>=reportCutoff&&it.kind.startsWith("RENTAL")}.map'''
if old in s: s=s.replace(old,new,1)
elif new not in s: raise SystemExit("Rental report rows filter anchor missing")
old='''state.businessRecords.filter {it.kind=="RENTAL_CONTRACT"&&it.status=="ACTIVE"}.forEach'''
new='''state.businessRecords.filter {it.createdAt>=reportCutoff&&it.kind=="RENTAL_CONTRACT"&&it.status=="ACTIVE"}.forEach'''
if old in s: s=s.replace(old,new,1)
elif new not in s: raise SystemExit("Rental detail filter anchor missing")
r.write_text(s,encoding="utf-8")
print("PASS: Business Card preview now renders uploaded media and a real QR; Rental report honours the selected date range.")
