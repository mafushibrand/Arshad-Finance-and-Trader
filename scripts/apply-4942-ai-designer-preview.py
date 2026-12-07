from pathlib import Path
import sys

root = Path(sys.argv[1])
p = root / "app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s = p.read_text(encoding="utf-8")

if "object StudioPromptEngine" not in s:
    anchor = "data class StudioLine("
    engine = '''data class StudioDesignPlan(val themeId:String,val kind:String,val layout:String,val summary:String)
object StudioPromptEngine {
  fun create(prompt:String,businessName:String):StudioDesignPlan {
    val value=(prompt+" "+businessName).lowercase()
    val kind=when {
      listOf("letterhead","stationery","لیٹر ہیڈ","لیٹرہیڈ").any{value.contains(it)} -> "LETTERHEAD"
      listOf("quotation","quote","کوٹیشن","تخمینہ").any{value.contains(it)} -> "QUOTATION"
      listOf("bill","receipt","بل","رسید").any{value.contains(it)} -> "BILL"
      else -> "INVOICE"
    }
    val theme=when {
      listOf("gold","luxury","premium","black","گولڈ","سنہری","لگژری").any{value.contains(it)} -> "midnight"
      listOf("green","organic","nature","fresh","سبز","قدرتی").any{value.contains(it)} -> "emerald"
      listOf("blue","corporate","technology","tech","موبائل","کمپیوٹر","نیلا").any{value.contains(it)} -> "royal"
      listOf("pink","beauty","salon","fashion","boutique","گلابی","بیوٹی").any{value.contains(it)} -> "rose"
      listOf("red","food","restaurant","cafe","bakery","pizza","سرخ","کھانا").any{value.contains(it)} -> "sunset"
      else -> StudioThemes.suggest(value)
    }
    val layout=when {
      listOf("minimal","simple","clean","سادہ","منیمَل").any{value.contains(it)} -> "minimal"
      listOf("bold","modern","strong","بھرپور","نمایاں").any{value.contains(it)} -> "bold"
      else -> "editorial"
    }
    val style=when(layout){"minimal"->"Minimal clean layout";"bold"->"Bold modern layout";else->"Premium editorial layout"}
    return StudioDesignPlan(theme,kind,layout,"$style • ${StudioThemes.get(theme).label} • $kind")
  }
}

'''
    if anchor not in s: raise SystemExit("StudioLine anchor missing")
    s=s.replace(anchor,engine+anchor,1)

s=s.replace('  var designPrompt by rememberSaveable { mutableStateOf("") }',
'''  var designPrompt by rememberSaveable { mutableStateOf("") }
  var aiPreviewVisible by rememberSaveable { mutableStateOf(false) }
  var aiLayout by rememberSaveable { mutableStateOf("editorial") }
  var aiDesignDescription by rememberSaveable { mutableStateOf("") }''',1)

old='''        Button(onClick={
          if(designPrompt.isNotBlank()){
            designId=StudioThemes.suggest(designPrompt+" "+profile.businessName)
            val prompt=designPrompt.lowercase()
            kind=when {"letterhead" in prompt||"لیٹر" in prompt->"LETTERHEAD";"quotation" in prompt||"کوٹیشن" in prompt->"QUOTATION";"bill" in prompt||"بل" in prompt->"BILL";else->"INVOICE"}
            if("gold" in prompt||"luxury" in prompt||"گولڈ" in prompt)designId="midnight"
          }
        },modifier=Modifier.fillMaxWidth()){Text(w("Apply prompt to editable template","پرامپٹ کے مطابق قابلِ ترمیم ٹیمپلیٹ منتخب کریں"))}
        Text(w("Uses your prompt to select and configure an editable built-in layout; no cloud AI connection is required.","آپ کے پرامپٹ سے قابلِ ترمیم موجودہ ڈیزائن منتخب ہوتا ہے؛ کلاؤڈ اے آئی کنکشن درکار نہیں۔"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)'''
new='''        Button(onClick={
          if(designPrompt.isNotBlank()){
            val plan=StudioPromptEngine.create(designPrompt,profile.businessName+" "+profile.tagline)
            designId=plan.themeId
            kind=plan.kind
            aiLayout=plan.layout
            aiDesignDescription=plan.summary
            aiPreviewVisible=true
          } else {
            Toast.makeText(context,w("Describe the design first","پہلے مطلوبہ ڈیزائن کی تفصیل لکھیں"),Toast.LENGTH_SHORT).show()
          }
        },modifier=Modifier.fillMaxWidth()){Text(w("Generate design and show preview","ڈیزائن بنائیں اور نمونہ دیکھیں"))}
        Text(w("Creates an editable on-device design plan from your prompt and displays a live preview. No cloud AI service is connected.","آپ کے پرامپٹ سے اسی ڈیوائس پر قابلِ ترمیم ڈیزائن اور فوری پیش نظارہ تیار ہوتا ہے۔ کلاؤڈ اے آئی سروس منسلک نہیں۔"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)'''
if old not in s: raise SystemExit("AI prompt button anchor missing")
s=s.replace(old,new,1)

anchor='''    OutlinedTextField(value=draftTitle,onValueChange={draftTitle=it},modifier=Modifier.fillMaxWidth(),label={Text(w("Saved design name","محفوظ ڈیزائن کا نام"))},singleLine=true)'''
preview='''    if(aiPreviewVisible) {
      StudioGeneratedPreview(
        themeId=designId,layout=aiLayout,description=aiDesignDescription,
        business=profile.businessName.ifBlank{w("Your business","آپ کا کاروبار")},
        kind=kind,number=number,customer=customer,lines=lines.toList(),
        total=total,advance=paid,due=due,currency=state.currencySymbol,urdu=urdu
      )
    }
'''
if anchor not in s: raise SystemExit("AI preview insertion anchor missing")
s=s.replace(anchor,preview+anchor,1)

anchor='''@Composable
fun BusinessCardMakerScreen'''
preview_fn='''@Composable
private fun StudioGeneratedPreview(
  themeId:String,layout:String,description:String,business:String,kind:String,number:String,
  customer:String,lines:List<StudioLine>,total:Double,advance:Double,due:Double,currency:String,urdu:Boolean
) {
  val theme=StudioThemes.get(themeId)
  val title=when(kind){"QUOTATION"->if(urdu)"کوٹیشن" else "QUOTATION";"BILL"->if(urdu)"بل" else "BILL";"LETTERHEAD"->if(urdu)"لیٹر ہیڈ" else "LETTERHEAD";else->if(urdu)"انوائس" else "INVOICE"}
  Card(Modifier.fillMaxWidth(),shape=androidx.compose.foundation.shape.RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
    Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
      Text(if(urdu)"AI ڈیزائن کا پیش نظارہ" else "Generated design preview",fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
      Text(description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.primary)
      Card(shape=androidx.compose.foundation.shape.RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=androidx.compose.ui.graphics.Color(theme.start))) {
        Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
          Text(business,color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
          Text(title,color=androidx.compose.ui.graphics.Color.White,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.ExtraBold)
          Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.85f),style=MaterialTheme.typography.bodySmall)
        }
      }
      Column(Modifier.fillMaxWidth().padding(8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text((if(urdu)"گاہک: " else "Customer: ")+customer.ifBlank{if(urdu)"گاہک کا نام" else "Customer name"},fontWeight=FontWeight.SemiBold)
        if(kind!="LETTERHEAD") {
          lines.take(3).forEachIndexed { index,line ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
              Text(line.description.ifBlank{(if(urdu)"آئٹم " else "Item ")+(index+1)},modifier=Modifier.weight(1f),maxLines=1)
              Text(studioMoney(line.total(),currency),fontWeight=FontWeight.Medium)
            }
          }
          Divider()
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(urdu)"کل رقم" else "Total");Text(studioMoney(total,currency),fontWeight=FontWeight.Bold)}
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(urdu)"ایڈوانس" else "Advance");Text(studioMoney(advance,currency))}
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(urdu)"بقایا" else "Balance due");Text(studioMoney(due,currency),fontWeight=FontWeight.Bold,color=androidx.compose.ui.graphics.Color(theme.accent))}
        } else {
          Text(if(urdu)"آپ کے کاروبار کے لیے پیشہ ورانہ لیٹر ہیڈ" else "Professional stationery preview for your business")
        }
      }
      Text(if(layout=="minimal")if(urdu)"سادہ اور صاف لے آؤٹ" else "Clean minimal layout" else if(layout=="bold")if(urdu)"نمایاں جدید لے آؤٹ" else "Bold modern layout" else if(urdu)"پریمیم ایڈیٹوریل لے آؤٹ" else "Premium editorial layout",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
fun BusinessCardMakerScreen'''
if anchor not in s: raise SystemExit("BusinessCardMaker insertion anchor missing")
s=s.replace(anchor,preview_fn,1)

p.write_text(s,encoding="utf-8")

test=root / "app/src/test/java/com/example/ui/screens/StudioThemesTest.kt"
ts=test.read_text(encoding="utf-8")
if "promptEngineGeneratesVisibleDocumentPlan" not in ts:
    ts=ts.replace(''' @Test fun premiumPaletteContainsSixUniqueThemes() {''',''' @Test fun promptEngineGeneratesVisibleDocumentPlan() {
  val gold=StudioPromptEngine.create("luxury gold quotation for construction company","")
  assertEquals("QUOTATION",gold.kind)
  assertEquals("midnight",gold.themeId)
  assertEquals("editorial",gold.layout)
  val letter=StudioPromptEngine.create("minimal Urdu letterhead","")
  assertEquals("LETTERHEAD",letter.kind)
  assertEquals("minimal",letter.layout)
 }
 @Test fun premiumPaletteContainsSixUniqueThemes() {''',1)
    test.write_text(ts,encoding="utf-8")
print("Added prompt-to-layout planner, visible generated preview card, and regression tests.")
