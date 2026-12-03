from pathlib import Path
import sys
root=Path(sys.argv[1])
screen=r'''package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.ui.FinanceUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class StudioLine(val description:String="",val quantity:String="1",val rate:String="0") {
  fun total()=(quantity.toDoubleOrNull()?:0.0)*(rate.toDoubleOrNull()?:0.0)
}
object StudioMath {
  fun total(lines:List<StudioLine>)=lines.sumOf { it.total() }
  fun due(total:Double,advance:Double)=(total-advance).coerceAtLeast(0.0)
}
private fun studioMoney(v:Double,currency:String)=String.format(Locale.US,"%s %,.2f",currency,v)

@Composable
fun BusinessDocumentStudioScreen(state:FinanceUiState,onBack:()->Unit) {
  val urdu=state.appLanguage==com.example.data.model.AppLanguage.URDU
  fun w(en:String,ur:String)=if(urdu)ur else en
  val profile=state.businessProfile
  var kind by remember { mutableStateOf("INVOICE") }
  var number by remember { mutableStateOf("AF-INV-"+SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date())) }
  var customer by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var advance by remember { mutableStateOf("0") }
  var note by remember { mutableStateOf("") }
  val lines=remember { mutableStateListOf(StudioLine()) }
  val total=StudioMath.total(lines)
  val paid=advance.toDoubleOrNull()?:0.0
  val due=StudioMath.due(total,paid)
  val context= LocalContext.current
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
    TextButton(onClick=onBack){Icon(Icons.Default.ArrowBack,null);Spacer(Modifier.width(6.dp));Text(w("Back to More","مزید پر واپس"))}
    Text(w("Business Document Studio","کاروباری دستاویزات"),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
    Text(w("Create professional invoices, quotations and bills","پروفیشنل انوائس، کوٹیشن اور بل بنائیں"),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      listOf("INVOICE","QUOTATION","BILL").forEach { t->FilterChip(selected=kind==t,onClick={kind=t;number="AF-"+t.take(3)+"-"+SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date())},label={Text(w(t.replace("_"," "),when(t){"INVOICE"->"انوائس";"QUOTATION"->"کوٹیشن";else->"بل"}))}) }
    }
    OutlinedTextField(value=profile.businessName,onValueChange={},readOnly=true,label={Text(w("Shop / Business name","دکان / کاروبار کا نام"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=profile.phone,onValueChange={},readOnly=true,label={Text(w("Contact number","رابطہ نمبر"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=profile.address,onValueChange={},readOnly=true,label={Text(w("Business address","کاروباری پتہ"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=number,onValueChange={number=it},label={Text(w("Document number","دستاویز نمبر"))},modifier=Modifier.fillMaxWidth())
    Text(w("Customer details","گاہک کی تفصیل"),fontWeight=FontWeight.Bold)
    OutlinedTextField(value=customer,onValueChange={customer=it},label={Text(w("Customer name","گاہک کا نام"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=phone,onValueChange={phone=it},label={Text(w("Customer contact","گاہک کا رابطہ نمبر"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=address,onValueChange={address=it},label={Text(w("Customer address","گاہک کا پتہ"))},modifier=Modifier.fillMaxWidth())
    Text(w("Items and calculations","آئٹمز اور حساب"),fontWeight=FontWeight.Bold)
    lines.forEachIndexed { index,line ->
      Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text(w("Item","آئٹم")+" "+(index+1),fontWeight=FontWeight.SemiBold)
            IconButton(onClick={if(lines.size>1)lines.removeAt(index)}){Icon(Icons.Default.Delete,w("Remove item","آئٹم حذف کریں"))}
          }
          OutlinedTextField(value=line.description,onValueChange={lines[index]=line.copy(description=it)},label={Text(w("Description","تفصیل"))},modifier=Modifier.fillMaxWidth())
          Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value=line.quantity,onValueChange={lines[index]=line.copy(quantity=it)},label={Text(w("Quantity","تعداد"))},modifier=Modifier.weight(1f))
            OutlinedTextField(value=line.rate,onValueChange={lines[index]=line.copy(rate=it)},label={Text(w("Price / unit","فی عدد قیمت"))},modifier=Modifier.weight(1f))
          }
          Text(w("Line total: ","لائن کا ٹوٹل: ")+studioMoney(line.total(),state.currencySymbol),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
        }
      }
    }
    OutlinedButton(onClick={lines.add(StudioLine())},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Add,null);Text(w("Add next item","اگلا آئٹم شامل کریں"))}
    OutlinedTextField(value=note,onValueChange={note=it},label={Text(w("Description / notes","تفصیل / نوٹس"))},modifier=Modifier.fillMaxWidth(),minLines=2)
    OutlinedTextField(value=advance,onValueChange={advance=it},label={Text(w("Advance received","ایڈوانس وصول شدہ"))},modifier=Modifier.fillMaxWidth())
    Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) {
      Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Text(w("Document summary","دستاویز کا خلاصہ"),fontWeight=FontWeight.Bold)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Total bill","کل بل"));Text(studioMoney(total,state.currencySymbol),fontWeight=FontWeight.Bold)}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Advance","ایڈوانس"));Text(studioMoney(paid,state.currencySymbol),fontWeight=FontWeight.Bold)}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Due / balance","بقایا / بیلنس"));Text(studioMoney(due,state.currencySymbol),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.error)}
      }
    }
    Button(onClick={
      if(number.isBlank()||lines.none { it.description.isNotBlank() }) Toast.makeText(context,w("Enter document number and at least one item","دستاویز نمبر اور کم از کم ایک آئٹم درج کریں"),Toast.LENGTH_LONG).show()
      else StudioRenderer.shareDocument(context,profile.businessName,profile.phone,profile.address,kind,number,customer,phone,address,lines.toList(),paid,note,state.currencySymbol,urdu)
    },modifier=Modifier.fillMaxWidth().height(54.dp)){Icon(Icons.Default.ReceiptLong,null);Spacer(Modifier.width(8.dp));Text(w("Generate and share document","دستاویز بنائیں اور شیئر کریں"))}
  }
}

@Composable
fun BusinessCardMakerScreen(state:FinanceUiState,onBack:()->Unit) {
  val urdu=state.appLanguage==com.example.data.model.AppLanguage.URDU
  fun w(en:String,ur:String)=if(urdu)ur else en
  val p=state.businessProfile
  var name by remember { mutableStateOf(p.businessName) }
  var owner by remember { mutableStateOf(p.ownerName) }
  var phone by remember { mutableStateOf(p.phone) }
  var address by remember { mutableStateOf(p.address) }
  var tagline by remember { mutableStateOf(p.tagline) }
  var email by remember { mutableStateOf("") }
  var website by remember { mutableStateOf("") }
  var logo by remember { mutableStateOf<Uri?>(p.logoImageUri.takeIf { it.isNotBlank() }?.let(Uri::parse)) }
  var photo by remember { mutableStateOf<Uri?>(null) }
  val context=LocalContext.current
  val logoPicker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){logo=it}
  val photoPicker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){photo=it}
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
    TextButton(onClick=onBack){Icon(Icons.Default.ArrowBack,null);Spacer(Modifier.width(6.dp));Text(w("Back to More","مزید پر واپس"))}
    Text(w("Business Card Maker","بزنس کارڈ میکر"),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
    Text(w("Create a polished Urdu or English business card","اردو یا انگریزی میں خوبصورت کاروباری کارڈ بنائیں"),color=MaterialTheme.colorScheme.onSurfaceVariant)
    OutlinedTextField(value=name,onValueChange={name=it},label={Text(w("Business name","کاروبار کا نام"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=owner,onValueChange={owner=it},label={Text(w("Owner / person name","مالک / فرد کا نام"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=phone,onValueChange={phone=it},label={Text(w("Contact number","رابطہ نمبر"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=address,onValueChange={address=it},label={Text(w("Address","پتہ"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=tagline,onValueChange={tagline=it},label={Text(w("Business description / tagline","کاروباری تعارف"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=email,onValueChange={email=it},label={Text(w("Email","ای میل"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=website,onValueChange={website=it},label={Text(w("Website / social link","ویب سائٹ / سوشل لنک"))},modifier=Modifier.fillMaxWidth())
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick={logoPicker.launch("image/*")},modifier=Modifier.weight(1f)){Icon(Icons.Default.Image,null);Text(w(if(logo==null)"Upload logo" else "Change logo",if(logo==null)"لوگو اپ لوڈ" else "لوگو تبدیل"))}
      OutlinedButton(onClick={photoPicker.launch("image/*")},modifier=Modifier.weight(1f)){Icon(Icons.Default.Image,null);Text(w(if(photo==null)"Upload photo" else "Change photo",if(photo==null)"تصویر اپ لوڈ" else "تصویر تبدیل"))}
    }
    Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) {
      Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Text(name,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
        Text(tagline)
        Text(phone);Text(address)
        if(owner.isNotBlank())Text(owner)
        if(email.isNotBlank())Text(email)
        if(website.isNotBlank())Text(website)
        Text(w("Logo: ","لوگو: ")+(if(logo!=null)"Selected" else "Not selected")+" • "+w("Photo: ","تصویر: ")+(if(photo!=null)"Selected" else "Not selected"),style=MaterialTheme.typography.labelSmall)
      }
    }
    Button(onClick={
      if(name.isBlank()||phone.isBlank()) Toast.makeText(context,w("Business name and contact are required","کاروبار کا نام اور رابطہ ضروری ہیں"),Toast.LENGTH_LONG).show()
      else StudioRenderer.shareBusinessCard(context,name,owner,phone,address,tagline,email,website,logo,photo,urdu)
    },modifier=Modifier.fillMaxWidth().height(54.dp)){Icon(Icons.Default.Business,null);Spacer(Modifier.width(8.dp));Text(w("Generate and share business card","بزنس کارڈ بنائیں اور شیئر کریں"))}
  }
}

private object StudioRenderer {
  private fun layout(canvas:Canvas,text:String,paint:TextPaint,x:Float,y:Float,width:Int,rtl:Boolean):Int {
    val direction=if(rtl)android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL else android.text.TextDirectionHeuristics.LTR
    val l=StaticLayout.Builder.obtain(text,0,text.length,paint,width).setAlignment(Layout.Alignment.ALIGN_NORMAL).setTextDirection(direction).setIncludePad(true).setLineSpacing(6f,1.08f).build()
    canvas.save();canvas.translate(x,y);l.draw(canvas);canvas.restore();return l.height
  }
  private fun paint(size:Float,color:Int,bold:Boolean=false)=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize=size;this.color=color;typeface=Typeface.create("sans-serif",if(bold)Typeface.BOLD else Typeface.NORMAL) }
  private fun image(context:Context,uri:Uri?):Bitmap?=if(uri==null)null else runCatching { context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
  private fun share(context:Context,bmp:Bitmap,name:String,caption:String) {
    val dir=File(context.cacheDir,"business-studio").apply {mkdirs()};val file=File(dir,name+"_"+System.currentTimeMillis()+".png")
    try {file.outputStream().use {check(bmp.compress(Bitmap.CompressFormat.PNG,100,it))}} finally {bmp.recycle()}
    val uri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)
    val intent=Intent(Intent.ACTION_SEND).apply {type="image/png";putExtra(Intent.EXTRA_STREAM,uri);putExtra(Intent.EXTRA_TEXT,caption);clipData=android.content.ClipData.newUri(context.contentResolver,name,uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)}
    context.startActivity(Intent.createChooser(intent,"Share "+name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    Toast.makeText(context,"Image ready to share",Toast.LENGTH_SHORT).show()
  }
  fun shareDocument(context:Context,shop:String,shopPhone:String,shopAddress:String,kind:String,number:String,customer:String,customerPhone:String,customerAddress:String,lines:List<StudioLine>,advance:Double,note:String,currency:String,urdu:Boolean) {
    val total=StudioMath.total(lines);val due=StudioMath.due(total,advance);val width=1200;val height=1000+lines.size*150
    val bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);val c=Canvas(bmp);c.drawColor(AColor.WHITE)
    val header=Paint(Paint.ANTI_ALIAS_FLAG).apply {shader=LinearGradient(0f,0f,width.toFloat(),280f,intArrayOf(AColor.rgb(8,70,82),AColor.rgb(18,132,111)),null,Shader.TileMode.CLAMP)}
    c.drawRect(0f,0f,width.toFloat(),290f,header)
    val white=paint(48f,AColor.WHITE,true);val brand=paint(34f,AColor.WHITE,true);val text=paint(29f,AColor.rgb(35,45,50));val muted=paint(24f,AColor.rgb(100,112,118));val bold=paint(30f,AColor.rgb(28,43,48),true)
    layout(c,shop,white,70f,55f,width-140,urdu);layout(c,shopPhone+"   "+shopAddress,brand,70f,125f,width-140,urdu)
    val title=when(kind){"QUOTATION"->if(urdu)"قیمت نامہ / QUOTATION" else "QUOTATION";"BILL"->if(urdu)"بل / BILL" else "BILL";else->if(urdu)"انوائس / INVOICE" else "INVOICE"}
    layout(c,title,white,70f,205f,width-140,urdu)
    var y=340f
    layout(c,(if(urdu)"نمبر: " else "No: ")+number+"     "+SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale.US).apply{timeZone=TimeZone.getTimeZone("Asia/Karachi")}.format(Date()),muted,70f,y,width-140,urdu);y+=70
    layout(c,(if(urdu)"گاہک: " else "Customer: ")+customer+"   "+customerPhone,text,70f,y,width-140,urdu);y+=55
    if(customerAddress.isNotBlank()){layout(c,customerAddress,muted,70f,y,width-140,urdu);y+=55}
    val line=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.rgb(220,228,230);strokeWidth=2f}
    c.drawLine(70f,y,width-70f,y,line);y+=24
    layout(c,if(urdu)"#    تفصیل                       تعداد        فی قیمت         کل قیمت" else "#    Description                    Qty          Unit price       Total",bold,70f,y,width-140,urdu);y+=58
    lines.forEachIndexed { i,item ->
      val qty=item.quantity.toDoubleOrNull()?:0.0;val rate=item.rate.toDoubleOrNull()?:0.0
      layout(c,(i+1).toString()+".  "+item.description,text,70f,y,width-140,urdu);y+=42
      layout(c,"       "+item.quantity+"                    "+studioMoney(rate,currency)+"             "+studioMoney(qty*rate,currency),muted,70f,y,width-140,urdu);y+=48
      c.drawLine(70f,y,width-70f,y,line);y+=18
    }
    if(note.isNotBlank()){layout(c,note,muted,70f,y,width-140,urdu);y+=65}
    y+=20
    layout(c,(if(urdu)"کل بل: " else "Total bill: ")+studioMoney(total,currency),bold,70f,y,width-140,urdu);y+=60
    layout(c,(if(urdu)"ایڈوانس: " else "Advance: ")+studioMoney(advance,currency),text,70f,y,width-140,urdu);y+=60
    layout(c,(if(urdu)"بقایا / بیلنس: " else "Due / balance: ")+studioMoney(due,currency),bold,70f,y,width-140,urdu)
    share(context,bmp,"Business_"+kind,shop+" • "+number)
  }
  fun shareBusinessCard(context:Context,name:String,owner:String,phone:String,address:String,tagline:String,email:String,website:String,logoUri:Uri?,photoUri:Uri?,urdu:Boolean) {
    val width=1600;val height=900;val bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);val c=Canvas(bmp)
    val bg=Paint(Paint.ANTI_ALIAS_FLAG).apply{shader=LinearGradient(0f,0f,width.toFloat(),height.toFloat(),intArrayOf(AColor.rgb(8,66,85),AColor.rgb(20,139,113)),null,Shader.TileMode.CLAMP)}
    c.drawRect(0f,0f,width.toFloat(),height.toFloat(),bg)
    val panel=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.WHITE};c.drawRoundRect(RectF(40f,40f,width-40f,height-40f),44f,44f,panel)
    val accent=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.rgb(9,92,94)};c.drawRoundRect(RectF(40f,40f,570f,height-40f),44f,44f,accent);c.drawRect(520f,40f,570f,height-40f,accent)
    val photo=image(context,photoUri);if(photo!=null){c.drawBitmap(photo,null,RectF(95f,145f,515f,700f),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG));photo.recycle()}
    val logo=image(context,logoUri);if(logo!=null){c.drawBitmap(logo,null,RectF(650f,110f,810f,270f),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG));logo.recycle()}
    val white=paint(48f,AColor.WHITE,true);val dark=paint(58f,AColor.rgb(12,65,75),true);val mid=paint(32f,AColor.rgb(60,78,83));val small=paint(28f,AColor.rgb(90,105,110))
    layout(c,if(owner.isBlank())name else owner,white,90f,760f,430,urdu)
    layout(c,name,dark,860f,150f,650,urdu);layout(c,tagline,mid,860f,260f,650,urdu)
    var y=390f
    listOf(phone,address,email,website).filter{it.isNotBlank()}.forEach { v->layout(c,v,small,860f,y,650,urdu);y+=75}
    layout(c,if(urdu)"آپ کے اعتماد کا شکریہ" else "Thank you for your trust",mid,860f,760f,650,urdu)
    share(context,bmp,"Business_Card",name+" • "+phone)
  }
}
'''
p=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
p.parent.mkdir(parents=True,exist_ok=True);p.write_text(screen,encoding="utf-8")
# Route tabs into the new screens.
p=root/"app/src/main/java/com/example/ui/FinanceViewModel.kt";s=p.read_text(encoding="utf-8")
s=s.replace("  TRANSLATOR;","  TRANSLATOR,\\n  DOCUMENT_STUDIO,\\n  BUSINESS_CARD_STUDIO;",1)
p.write_text(s,encoding="utf-8")
p=root/"app/src/main/java/com/example/ui/components/BottomNavBar.kt";s=p.read_text(encoding="utf-8")
anchor='''          MenuDestination("Home sliders & demo", "ہوم سلائیڈرز اور ڈیمو", Icons.Default.ViewCarousel, FinanceTab.HOME_SLIDERS, "nav_home_sliders", urdu) { sheet = ""; onTabSelected(FinanceTab.HOME_SLIDERS) }'''
extra=anchor+'''
          MenuDestination("Invoice, Quotation & Bill", "انوائس، کوٹیشن اور بل", Icons.Default.ReceiptLong, FinanceTab.DOCUMENT_STUDIO, "nav_document_studio", urdu) { sheet = ""; onTabSelected(FinanceTab.DOCUMENT_STUDIO) }
          MenuDestination("Business Card Maker", "بزنس کارڈ میکر", Icons.Default.Business, FinanceTab.BUSINESS_CARD_STUDIO, "nav_business_card_studio", urdu) { sheet = ""; onTabSelected(FinanceTab.BUSINESS_CARD_STUDIO) }'''
if anchor not in s:raise SystemExit("More menu anchor missing")
if "nav_document_studio" not in s:s=s.replace(anchor,extra,1)
s=s.replace("FinanceTab.HOME_SLIDERS, FinanceTab.THEME, FinanceTab.TRANSLATOR) || (!personal", "FinanceTab.HOME_SLIDERS, FinanceTab.THEME, FinanceTab.TRANSLATOR, FinanceTab.DOCUMENT_STUDIO, FinanceTab.BUSINESS_CARD_STUDIO) || (!personal",1)
p.write_text(s,encoding="utf-8")
p=root/"app/src/main/java/com/example/MainActivity.kt";s=p.read_text(encoding="utf-8")
anchor='''        FinanceTab.HOME_SLIDERS -> { com.example.ui.screens.HomeSliderManagerScreen(uiState) }'''
extra=anchor+'''
        FinanceTab.DOCUMENT_STUDIO -> { com.example.ui.screens.BusinessDocumentStudioScreen(uiState) { viewModel.selectTab(FinanceTab.HOME) } }
        FinanceTab.BUSINESS_CARD_STUDIO -> { com.example.ui.screens.BusinessCardMakerScreen(uiState) { viewModel.selectTab(FinanceTab.HOME) } }'''
if anchor not in s:raise SystemExit("MainActivity route anchor missing")
if "FinanceTab.DOCUMENT_STUDIO ->" not in s:s=s.replace(anchor,extra,1)
p.write_text(s,encoding="utf-8")
test="""package com.example
import com.example.ui.screens.StudioLine
import com.example.ui.screens.StudioMath
import org.junit.Assert.*
import org.junit.Test
class BusinessStudioMathTest {
 @Test fun lineTotalsAndAdvanceDueAreCalculated() {
  val total=StudioMath.total(listOf(StudioLine("Rice","2","150"),StudioLine("Oil","3","400")))
  assertEquals(1500.0,total,0.001);assertEquals(1000.0,StudioMath.due(total,500.0),0.001)
 }
 @Test fun advanceCannotMakeDueNegative() { assertEquals(0.0,StudioMath.due(1200.0,1500.0),0.001) }
}
"""
p=root/"app/src/test/java/com/example/BusinessStudioMathTest.kt";p.parent.mkdir(parents=True,exist_ok=True);p.write_text(test,encoding="utf-8")
print("PASS: Added Invoice/Quotation/Bill studio, editable item rows and calculations, business-card maker with logo/photo pickers.")
