from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s=p.read_text(encoding="utf-8")

palette = r'''
data class StudioTheme(val id:String,val label:String,val urduLabel:String,val start:Int,val end:Int,val accent:Int)
object StudioThemes {
  val all=listOf(
    StudioTheme("emerald","Emerald Luxe","ایمرلڈ لکژری",0xFF073B3B.toInt(),0xFF159A80.toInt(),0xFF087B68.toInt()),
    StudioTheme("midnight","Midnight Gold","مڈنائٹ گولڈ",0xFF111827.toInt(),0xFF3D315B.toInt(),0xFFD6A84B.toInt()),
    StudioTheme("royal","Royal Blue","رائل بلیو",0xFF123B78.toInt(),0xFF3986C8.toInt(),0xFF2463A6.toInt()),
    StudioTheme("sunset","Sunset Coral","سن سیٹ کورل",0xFF8A2942.toInt(),0xFFE56A45.toInt(),0xFFC64A55.toInt()),
    StudioTheme("minimal","Ivory Minimal","آئیوری منیمل",0xFF374151.toInt(),0xFF64748B.toInt(),0xFF475569.toInt()),
    StudioTheme("rose","Rose Boutique","روز بوتیک",0xFF7A285C.toInt(),0xFFE18AB4.toInt(),0xFFB64D86.toInt())
  )
  fun get(id:String)=all.firstOrNull{it.id==id}?:all.first()
  fun suggest(text:String):String {
    val v=text.lowercase()
    return when {
      listOf("beauty","salon","makeup","cosmetic","boutique","fashion","بیوٹی","سیلون","کپڑے").any{v.contains(it)} -> "rose"
      listOf("mobile","computer","tech","electronics","software","موبائل","کمپیوٹر").any{v.contains(it)} -> "royal"
      listOf("restaurant","food","cafe","bakery","pizza","کھانا","بیکری").any{v.contains(it)} -> "sunset"
      listOf("real estate","property","car","jewellery","jewelry","رئیل اسٹیٹ","گاڑی").any{v.contains(it)} -> "midnight"
      listOf("clinic","medical","service","consult","کلینک","سروس").any{v.contains(it)} -> "emerald"
      else -> "minimal"
    }
  }
}
'''
if "object StudioThemes" not in s:
  s=s.replace("data class StudioLine(",palette+"\ndata class StudioLine(",1)

# Document editor theme picker and smart style helper
anchor='''    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      listOf("INVOICE","QUOTATION","BILL").forEach { t->FilterChip(selected=kind==t,onClick={kind=t;number="AF-"+t.take(3)+"-"+SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date())},label={Text(w(t.replace("_"," "),when(t){"INVOICE"->"انوائس";"QUOTATION"->"کوٹیشن";else->"بل"}))}) }
    }'''
replacement=anchor+'''
    var designId by remember { mutableStateOf("emerald") }
    Text(w("Choose a premium design","پریمیم ڈیزائن منتخب کریں"),fontWeight=FontWeight.Bold)
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth()) {
      StudioThemes.all.take(3).forEach { theme -> FilterChip(selected=designId==theme.id,onClick={designId=theme.id},label={Text(w(theme.label,theme.urduLabel))}) }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth()) {
      StudioThemes.all.drop(3).forEach { theme -> FilterChip(selected=designId==theme.id,onClick={designId=theme.id},label={Text(w(theme.label,theme.urduLabel))}) }
      OutlinedButton(onClick={designId=StudioThemes.suggest(profile.businessName+" "+profile.tagline)}) { Text(w("Smart pick","اسمارٹ انتخاب")) }
    }'''
if anchor in s: s=s.replace(anchor,replacement,1)
elif "Choose a premium design" not in s: raise SystemExit("Invoice style picker anchor missing")
s=s.replace("lines.toList(),paid,note,state.currencySymbol,urdu)","lines.toList(),paid,note,state.currencySymbol,urdu,designId)",1)

# Business card style picker and Smart recommendation
anchor='''    Text(w("Create a polished Urdu or English business card","اردو یا انگریزی میں خوبصورت کاروباری کارڈ بنائیں"),color=MaterialTheme.colorScheme.onSurfaceVariant)'''
replacement=anchor+'''
    var cardDesignId by remember { mutableStateOf("midnight") }
    Text(w("Premium card styles","پریمیم کارڈ ڈیزائن"),fontWeight=FontWeight.Bold)
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth()) {
      StudioThemes.all.take(3).forEach { theme -> FilterChip(selected=cardDesignId==theme.id,onClick={cardDesignId=theme.id},label={Text(w(theme.label,theme.urduLabel))}) }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth()) {
      StudioThemes.all.drop(3).forEach { theme -> FilterChip(selected=cardDesignId==theme.id,onClick={cardDesignId=theme.id},label={Text(w(theme.label,theme.urduLabel))}) }
      OutlinedButton(onClick={cardDesignId=StudioThemes.suggest(name+" "+tagline)}) { Text(w("Smart pick","اسمارٹ انتخاب")) }
    }'''
if anchor in s:s=s.replace(anchor,replacement,1)
elif "Premium card styles" not in s:raise SystemExit("Business card style picker anchor missing")
s=s.replace("StudioRenderer.shareBusinessCard(context,name,owner,phone,address,tagline,email,website,logo,photo,urdu)","StudioRenderer.shareBusinessCard(context,name,owner,phone,address,tagline,email,website,logo,photo,urdu,cardDesignId)",1)

# Renderer method signatures and palette-driven colors
s=s.replace("lines:List<StudioLine>,advance:Double,note:String,currency:String,urdu:Boolean) {","lines:List<StudioLine>,advance:Double,note:String,currency:String,urdu:Boolean,themeId:String) {",1)
s=s.replace('''    val total=StudioMath.total(lines);val due=StudioMath.due(total,advance);val width=1200;val height=1000+lines.size*150
    val bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);val c=Canvas(bmp);c.drawColor(AColor.WHITE)
    val header=Paint(Paint.ANTI_ALIAS_FLAG).apply {shader=LinearGradient(0f,0f,width.toFloat(),280f,intArrayOf(AColor.rgb(8,70,82),AColor.rgb(18,132,111)),null,Shader.TileMode.CLAMP)}''','''    val total=StudioMath.total(lines);val due=StudioMath.due(total,advance);val width=1200;val height=1000+lines.size*150
    val theme=StudioThemes.get(themeId)
    val bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);val c=Canvas(bmp);c.drawColor(AColor.WHITE)
    val header=Paint(Paint.ANTI_ALIAS_FLAG).apply {shader=LinearGradient(0f,0f,width.toFloat(),280f,intArrayOf(theme.start,theme.end),null,Shader.TileMode.CLAMP)}''',1)
s=s.replace('''    val white=paint(48f,AColor.WHITE,true);val brand=paint(34f,AColor.WHITE,true);val text=paint(29f,AColor.rgb(35,45,50));val muted=paint(24f,AColor.rgb(100,112,118));val bold=paint(30f,AColor.rgb(28,43,48),true)''','''    val white=paint(48f,AColor.WHITE,true);val brand=paint(34f,AColor.WHITE,true);val text=paint(29f,AColor.rgb(35,45,50));val muted=paint(24f,AColor.rgb(100,112,118));val bold=paint(30f,theme.accent,true)''',1)
s=s.replace("fun shareBusinessCard(context:Context,name:String,owner:String,phone:String,address:String,tagline:String,email:String,website:String,logoUri:Uri?,photoUri:Uri?,urdu:Boolean) {","fun shareBusinessCard(context:Context,name:String,owner:String,phone:String,address:String,tagline:String,email:String,website:String,logoUri:Uri?,photoUri:Uri?,urdu:Boolean,themeId:String) {",1)
s=s.replace('''    val width=1600;val height=900;val bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);val c=Canvas(bmp)
    val bg=Paint(Paint.ANTI_ALIAS_FLAG).apply{shader=LinearGradient(0f,0f,width.toFloat(),height.toFloat(),intArrayOf(AColor.rgb(8,66,85),AColor.rgb(20,139,113)),null,Shader.TileMode.CLAMP)}''','''    val theme=StudioThemes.get(themeId)
    val width=1600;val height=900;val bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);val c=Canvas(bmp)
    val bg=Paint(Paint.ANTI_ALIAS_FLAG).apply{shader=LinearGradient(0f,0f,width.toFloat(),height.toFloat(),intArrayOf(theme.start,theme.end),null,Shader.TileMode.CLAMP)}''',1)
s=s.replace("val accent=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.rgb(9,92,94)}","val accent=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent}",1)
s=s.replace('''    val white=paint(48f,AColor.WHITE,true);val dark=paint(58f,AColor.rgb(12,65,75),true);val mid=paint(32f,AColor.rgb(60,78,83));val small=paint(28f,AColor.rgb(90,105,110))''','''    val white=paint(48f,AColor.WHITE,true);val dark=paint(58f,theme.accent,true);val mid=paint(32f,AColor.rgb(60,78,83));val small=paint(28f,AColor.rgb(90,105,110))''',1)
# Export business documents as real PDF pages (print-ready), while business cards remain shareable PNG artwork.
if "private fun sharePdf(" not in s:
  s=s.replace("import android.graphics.BitmapFactory","import android.graphics.BitmapFactory\\nimport android.graphics.pdf.PdfDocument",1)
  anchor="""  fun shareDocument(context:Context,shop:String,shopPhone:String,shopAddress:String,kind:String,number:String,customer:String,customerPhone:String,customerAddress:String,lines:List<StudioLine>,advance:Double,note:String,currency:String,urdu:Boolean,themeId:String) {"""
  helper="""  private fun sharePdf(context:Context,bmp:Bitmap,name:String,caption:String) {
    val pdf=PdfDocument()
    try {
      val page=pdf.startPage(PdfDocument.PageInfo.Builder(bmp.width,bmp.height,1).create())
      page.canvas.drawBitmap(bmp,0f,0f,null)
      pdf.finishPage(page)
      val dir=File(context.cacheDir,"business-studio").apply {mkdirs()}
      val file=File(dir,name+"_"+System.currentTimeMillis()+".pdf")
      file.outputStream().use { pdf.writeTo(it) }
      val uri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)
      val intent=Intent(Intent.ACTION_SEND).apply {type="application/pdf";putExtra(Intent.EXTRA_STREAM,uri);putExtra(Intent.EXTRA_TEXT,caption);clipData=android.content.ClipData.newUri(context.contentResolver,name,uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)}
      context.startActivity(Intent.createChooser(intent,"Share "+name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      Toast.makeText(context,"Print-ready PDF is ready to share",Toast.LENGTH_SHORT).show()
    } finally { pdf.close();bmp.recycle() }
  }
"""
  if anchor not in s: raise SystemExit("Document renderer insertion point missing")
  s=s.replace(anchor,helper+anchor,1)
  old_call='''    share(context,bmp,"Business_"+kind,shop+" • "+number)'''
  new_call='''    sharePdf(context,bmp,"Business_"+kind,shop+" • "+number)'''
  if old_call not in s: raise SystemExit("Document PNG share call missing")
  s=s.replace(old_call,new_call,1)
p.write_text(s,encoding="utf-8")
test=root/"app/src/test/java/com/example/ui/screens/StudioThemesTest.kt"
test.parent.mkdir(parents=True,exist_ok=True)
test.write_text("""package com.example.ui.screens
import org.junit.Assert.*
import org.junit.Test
class StudioThemesTest {
 @Test fun categorySmartPickSuggestsDistinctStyles() {
  assertEquals("royal",StudioThemes.suggest("Mobile and Computer Shop"))
  assertEquals("rose",StudioThemes.suggest("Beauty Salon"))
  assertEquals("sunset",StudioThemes.suggest("Pizza Restaurant"))
 }
 @Test fun premiumPaletteContainsSixUniqueThemes() {
  assertEquals(6,StudioThemes.all.size)
  assertEquals(6,StudioThemes.all.map { it.id }.distinct().size)
 }
}
""",encoding="utf-8")
print("PASS: Added six premium colour themes, category Smart Pick and PDF export for business documents.")
