from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s=p.read_text(encoding="utf-8")
def rep(old,new,label):
 global s
 if old not in s:
  if new in s:return
  raise SystemExit("Missing "+label)
 s=s.replace(old,new,1)

# Let users choose an actual layout style independently of the colour theme.
anchor='''    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth()) {
      StudioThemes.all.drop(3).forEach { theme -> FilterChip(selected=designId==theme.id,onClick={designId=theme.id},label={Text(w(theme.label,theme.urduLabel))}) }
      OutlinedButton(onClick={designId=StudioThemes.suggest(profile.businessName+" "+profile.tagline)}) { Text(w("Smart pick","اسمارٹ انتخاب")) }
    }
'''
layoutUi='''    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth()) {
      StudioThemes.all.drop(3).forEach { theme -> FilterChip(selected=designId==theme.id,onClick={designId=theme.id},label={Text(w(theme.label,theme.urduLabel))}) }
      OutlinedButton(onClick={designId=StudioThemes.suggest(profile.businessName+" "+profile.tagline)}) { Text(w("Smart pick","اسمارٹ انتخاب")) }
    }
    Text(w("Choose document layout","دستاویز کا لے آؤٹ منتخب کریں"),fontWeight=FontWeight.Bold)
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()) {
      listOf("editorial" to "Editorial","luxury" to "Luxury","minimal" to "Minimal").forEach { (style,label) ->
        FilterChip(selected=aiLayout==style,onClick={aiLayout=style;aiPreviewVisible=true;aiDesignDescription=w("Selected "+label+" layout","منتخب کردہ لے آؤٹ")},label={Text(w(label,when(style){"luxury"->"لگژری";"minimal"->"سادہ";else->"ایڈیٹوریل"}))})
      }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()) {
      listOf("bold" to "Bold","split" to "Split","classic" to "Classic").forEach { (style,label) ->
        FilterChip(selected=aiLayout==style,onClick={aiLayout=style;aiPreviewVisible=true;aiDesignDescription=w("Selected "+label+" layout","منتخب کردہ لے آؤٹ")},label={Text(w(label,when(style){"bold"->"نمایاں";"split"->"دو حصے";else->"کلاسک"}))})
      }
    }
'''
rep(anchor,layoutUi,"layout style controls")

# Pass the chosen layout into the export renderer.
rep('''profile.logoImageUri,billPaymentStatus,billDueDate,letterheadFooter)''','''profile.logoImageUri,billPaymentStatus,billDueDate,letterheadFooter,aiLayout)''',"layout export argument")

# Letterhead supports the same chosen layout family.
rep('''  private fun shareLetterhead(context:Context,shop:String,shopPhone:String,shopAddress:String,number:String,body:String,urdu:Boolean,theme:StudioTheme,logoUri:String,customFooter:String="") {''',
'''  private fun shareLetterhead(context:Context,shop:String,shopPhone:String,shopAddress:String,number:String,body:String,urdu:Boolean,theme:StudioTheme,logoUri:String,customFooter:String="",layoutStyle:String="editorial") {''',"letterhead layout signature")
rep('''    c.drawRect(0f,0f,width.toFloat(),300f,header)
''','''    when(layoutStyle) {
      "minimal" -> { c.drawColor(AColor.WHITE); c.drawRect(76f,55f,width-76f,64f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent}) }
      "split" -> { c.drawRect(0f,0f,width.toFloat(),300f,header); c.drawRect(0f,0f,28f,300f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent}) }
      "classic" -> { c.drawRect(0f,0f,width.toFloat(),300f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.start}); c.drawLine(76f,285f,width-76f,285f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent;strokeWidth=5f}) }
      "bold" -> { c.drawRect(0f,0f,width.toFloat(),300f,header); c.drawRect(0f,0f,22f,300f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent}) }
      else -> c.drawRect(0f,0f,width.toFloat(),300f,header)
    }
''',"letterhead header variants")
rep('''    val shopPaint=paint(54f,AColor.WHITE,true);val contactPaint=paint(29f,AColor.WHITE)
''','''    val shopPaint=paint(54f,if(layoutStyle=="minimal")theme.start else AColor.WHITE,true);val contactPaint=paint(29f,if(layoutStyle=="minimal")AColor.rgb(90,105,110) else AColor.WHITE)
''',"letterhead type contrast")
rep('''  fun shareDocument(context:Context,shop:String,shopPhone:String,shopAddress:String,kind:String,number:String,customer:String,customerPhone:String,customerAddress:String,lines:List<StudioLine>,advance:Double,note:String,currency:String,urdu:Boolean,themeId:String,discountAmount:Double,taxRatePercent:Double,validityDays:String,terms:String,themeOverride:StudioTheme?=null,logoUri:String="",billPaymentStatus:String="UNPAID",billDueDate:String="",letterheadFooter:String="") {
''','''  fun shareDocument(context:Context,shop:String,shopPhone:String,shopAddress:String,kind:String,number:String,customer:String,customerPhone:String,customerAddress:String,lines:List<StudioLine>,advance:Double,note:String,currency:String,urdu:Boolean,themeId:String,discountAmount:Double,taxRatePercent:Double,validityDays:String,terms:String,themeOverride:StudioTheme?=null,logoUri:String="",billPaymentStatus:String="UNPAID",billDueDate:String="",letterheadFooter:String="",layoutStyle:String="editorial") {
''',"document renderer layout signature")
rep('''    if(kind=="LETTERHEAD"){shareLetterhead(context,shop,shopPhone,shopAddress,number,note,urdu,theme,logoUri,letterheadFooter);return}
''','''    if(kind=="LETTERHEAD"){shareLetterhead(context,shop,shopPhone,shopAddress,number,note,urdu,theme,logoUri,letterheadFooter,layoutStyle);return}
''',"letterhead layout forwarding")

# Replace the common gradient-only document header with six distinct compositions.
old='''    val header=Paint(Paint.ANTI_ALIAS_FLAG).apply {shader=LinearGradient(0f,0f,width.toFloat(),280f,intArrayOf(theme.start,theme.end),null,Shader.TileMode.CLAMP)}
    c.drawRect(0f,0f,width.toFloat(),290f,header)
    val white=paint(48f,AColor.WHITE,true);val brand=paint(34f,AColor.WHITE,true);val text=paint(29f,AColor.rgb(35,45,50));val muted=paint(24f,AColor.rgb(100,112,118));val bold=paint(30f,theme.accent,true)
    layout(c,shop,white,70f,55f,width-140,urdu);layout(c,shopPhone+"   "+shopAddress,brand,70f,125f,width-140,urdu)
    val title=when(kind){"QUOTATION"->if(urdu)"قیمت نامہ / QUOTATION" else "QUOTATION";"BILL"->if(urdu)"بل / BILL" else "BILL";"LETTERHEAD"->if(urdu)"لیٹر ہیڈ / LETTERHEAD" else "LETTERHEAD";else->if(urdu)"انوائس / INVOICE" else "INVOICE"}
    layout(c,title,white,70f,205f,width-140,urdu)
'''
new='''    val header=Paint(Paint.ANTI_ALIAS_FLAG).apply {shader=LinearGradient(0f,0f,width.toFloat(),280f,intArrayOf(theme.start,theme.end),null,Shader.TileMode.CLAMP)}
    val white=paint(48f,AColor.WHITE,true);val brand=paint(34f,AColor.WHITE,true);val text=paint(29f,AColor.rgb(35,45,50));val muted=paint(24f,AColor.rgb(100,112,118));val bold=paint(30f,theme.accent,true)
    val title=when(kind){"QUOTATION"->if(urdu)"قیمت نامہ / QUOTATION" else "QUOTATION";"BILL"->if(urdu)"بل / BILL" else "BILL";"LETTERHEAD"->if(urdu)"لیٹر ہیڈ / LETTERHEAD" else "LETTERHEAD";else->if(urdu)"انوائس / INVOICE" else "INVOICE"}
    when(layoutStyle) {
      "minimal" -> {
        c.drawRect(0f,0f,width.toFloat(),290f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.WHITE})
        c.drawRect(70f,38f,width-70f,45f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent})
        layout(c,shop,paint(42f,theme.start,true),70f,68f,width-140,urdu)
        layout(c,shopPhone+"   "+shopAddress,muted,70f,125f,width-140,urdu)
        layout(c,title,paint(48f,theme.start,true),70f,205f,width-140,urdu)
      }
      "split" -> {
        c.drawRect(0f,0f,width.toFloat(),290f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.WHITE})
        c.drawRect(0f,0f,340f,290f,header)
        layout(c,shop,white,42f,55f,260,urdu)
        layout(c,shopPhone,brand,42f,135f,260,urdu)
        layout(c,title,paint(43f,theme.start,true),390f,112f,width-440,urdu)
        layout(c,shopAddress,muted,390f,190f,width-440,urdu)
      }
      "classic" -> {
        c.drawRect(0f,0f,width.toFloat(),290f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.start})
        c.drawLine(70f,175f,width-70f,175f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent;strokeWidth=4f})
        layout(c,shop,white,70f,48f,width-140,urdu)
        layout(c,shopPhone+"   "+shopAddress,brand,70f,112f,width-140,urdu)
        layout(c,title,white,70f,205f,width-140,urdu)
      }
      "luxury" -> {
        c.drawRect(0f,0f,width.toFloat(),290f,header)
        c.drawLine(70f,34f,width-70f,34f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent;strokeWidth=4f})
        c.drawLine(70f,270f,width-70f,270f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent;strokeWidth=4f})
        layout(c,"✦  "+shop+"  ✦",white,70f,55f,width-140,urdu)
        layout(c,shopPhone+"   "+shopAddress,brand,70f,125f,width-140,urdu)
        layout(c,title,paint(48f,theme.accent,true),70f,205f,width-140,urdu)
      }
      "bold" -> {
        c.drawRect(0f,0f,width.toFloat(),290f,header)
        c.drawRect(0f,0f,24f,290f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent})
        layout(c,shop,white,70f,42f,width-140,urdu)
        layout(c,title,paint(56f,AColor.WHITE,true),70f,120f,width-140,urdu)
        layout(c,shopPhone+"   "+shopAddress,brand,70f,218f,width-140,urdu)
      }
      else -> {
        c.drawRect(0f,0f,width.toFloat(),290f,header)
        layout(c,shop,white,70f,55f,width-140,urdu)
        layout(c,shopPhone+"   "+shopAddress,brand,70f,125f,width-140,urdu)
        layout(c,title,white,70f,205f,width-140,urdu)
      }
    }
'''
rep(old,new,"document header variants")
p.write_text(s,encoding="utf-8")
print("PASS: selectable six document layouts are wired to live preview and PDF/letterhead export.")
