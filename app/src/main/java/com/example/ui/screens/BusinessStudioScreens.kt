package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.Image as ComposeImage
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.ui.FinanceUiState
import coil.compose.AsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.json.JSONArray
import org.json.JSONObject
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel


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
  fun withBranding(id:String,primaryColor:Long,accentColor:Long):StudioTheme {
    val base=get(id)
    val primary=if(primaryColor==0L)base.start else primaryColor.toInt()
    val accent=if(accentColor==0L)base.accent else accentColor.toInt()
    return base.copy(start=primary,end=accent,accent=accent)
  }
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

data class StudioDesignPlan(val themeId:String,val kind:String,val layout:String,val summary:String)

/** Extracts a restrained palette and page composition from an uploaded visual reference.
 * This is local reference analysis, not cloud/vision AI generation.
 */
internal data class StudioReferenceStyle(val themeId:String,val layout:String,val artworkStyle:String)
internal object StudioReferenceAnalyzer {
  fun analyze(bitmap:Bitmap):StudioReferenceStyle {
    if(bitmap.width<=0 || bitmap.height<=0) return StudioReferenceStyle("minimal","editorial","clean")
    val counts=mutableMapOf("royal" to 0,"emerald" to 0,"rose" to 0,"sunset" to 0,"midnight" to 0)
    var darkSamples=0
    var totalSamples=0
    val stepX=(bitmap.width/48).coerceAtLeast(1)
    val stepY=(bitmap.height/48).coerceAtLeast(1)
    val hsv=FloatArray(3)
    for(y in 0 until bitmap.height step stepY) for(x in 0 until bitmap.width step stepX) {
      val pixel=bitmap.getPixel(x,y)
      if(android.graphics.Color.alpha(pixel)<128) continue
      android.graphics.Color.colorToHSV(pixel,hsv)
      totalSamples++
      if(hsv[2]<0.32f) darkSamples++
      if(hsv[1]<0.24f) continue
      val hue=hsv[0]
      val key=when {
        hue>=190f && hue<265f -> "royal"
        hue>=75f && hue<170f -> "emerald"
        hue>=285f || hue<18f -> "rose"
        hue>=18f && hue<75f -> "sunset"
        hue>=265f && hue<285f -> "midnight"
        else -> null
      }
      if(key!=null) counts[key]=(counts[key]?:0)+1
    }
    val dominant=counts.maxByOrNull { it.value }?.takeIf { it.value>0 }?.key
      ?: if(totalSamples>0 && darkSamples*2>totalSamples) "midnight" else "minimal"
    val ratio=bitmap.width.toFloat()/bitmap.height.toFloat()
    val layout=when {
      ratio>=1.35f -> "split"
      ratio<=0.72f -> "classic"
      else -> "editorial"
    }
    val artwork=if(totalSamples>0 && darkSamples*2>totalSamples) "diagonal" else "clean"
    return StudioReferenceStyle(dominant,layout,artwork)
  }
}
object StudioPromptEngine {
  fun create(prompt:String,businessName:String):StudioDesignPlan {
    val value=(prompt+" "+businessName).lowercase(Locale.ROOT).replace("-", " ")
    val kind=when {
      listOf("business card","visiting card","name card","contact card","بزنس کارڈ","وزٹنگ کارڈ").any{value.contains(it)} -> "BUSINESS_CARD"
      listOf("letterhead","letter head","stationery","لیٹر ہیڈ","لیٹرہیڈ").any{value.contains(it)} -> "LETTERHEAD"
      listOf("quotation","quote","estimate","proposal","کوٹیشن","تخمینہ").any{value.contains(it)} -> "QUOTATION"
      listOf("bill","receipt","cash memo","بل","رسید").any{value.contains(it)} -> "BILL"
      else -> "INVOICE"
    }
    val theme=when {
      listOf("gold","luxury","premium","black","executive","گولڈ","سنہری","لگژری").any{value.contains(it)} -> "midnight"
      listOf("green","organic","nature","fresh","eco","سبز","قدرتی").any{value.contains(it)} -> "emerald"
      listOf("blue","corporate","technology","tech","mobile","computer","موبائل","کمپیوٹر","نیلا").any{value.contains(it)} -> "royal"
      listOf("pink","beauty","salon","fashion","boutique","cosmetic","گلابی","بیوٹی","سیلون").any{value.contains(it)} -> "rose"
      listOf("red","food","restaurant","cafe","bakery","pizza","سرخ","کھانا","بیکری").any{value.contains(it)} -> "sunset"
      listOf("clinic","medical","doctor","health","کلینک","میڈیکل").any{value.contains(it)} -> "emerald"
      listOf("property","real estate","construction","jewellery","jewelry","car","رئیل اسٹیٹ","تعمیرات").any{value.contains(it)} -> "midnight"
      else -> StudioThemes.suggest(value)
    }
    val layout=when {
      listOf("minimal","simple","clean","plain","سادہ","منیمَل").any{value.contains(it)} -> "minimal"
      listOf("bold","modern","strong","creative","نمایاں","جدید").any{value.contains(it)} -> "bold"
      listOf("split","two column","two-column","side by side","تقسیم").any{value.contains(it)} -> "split"
      listOf("classic","traditional","formal","روایتی").any{value.contains(it)} -> "classic"
      listOf("luxury","premium","elegant","executive","لگژری","نفیس").any{value.contains(it)} -> "luxury"
      else -> "editorial"
    }
    val style=when(layout) {
      "minimal" -> "Minimal whitespace-led composition"
      "bold" -> "Bold high-contrast composition"
      "split" -> "Split two-column business composition"
      "classic" -> "Classic formal business composition"
      "luxury" -> "Luxury premium composition"
      else -> "Editorial professional composition"
    }
    val businessType=when(theme) {
      "rose" -> "beauty, fashion and boutique"
      "royal" -> "technology and retail"
      "sunset" -> "food and hospitality"
      "emerald" -> "health and professional services"
      "midnight" -> "executive and property"
      else -> "general business"
    }
    return StudioDesignPlan(theme,kind,layout,"$style • ${StudioThemes.get(theme).label} • $businessType • $kind")
  }
}

object StudioQrPayload {
  private fun clean(value:String)=value.replace("\\","\\\\").replace(";","\\;").replace(",","\\,").replace("\r"," ").replace("\n"," ")
  fun create(name:String,owner:String,phone:String,address:String,email:String,website:String):String {
    val display=owner.ifBlank{name}
    return buildList {
      add("BEGIN:VCARD");add("VERSION:3.0");add("FN:${clean(display)}");add("ORG:${clean(name)}")
      if(phone.isNotBlank())add("TEL;TYPE=CELL:${clean(phone)}")
      if(address.isNotBlank())add("ADR;TYPE=WORK:;;${clean(address)};;;;")
      if(email.isNotBlank())add("EMAIL:${clean(email)}")
      if(website.isNotBlank())add("URL:${clean(website)}")
      add("END:VCARD")
    }.joinToString("\r\n")
  }
}

data class StudioLine(val description:String="",val quantity:String="1",val rate:String="0") {
  // Treat invalid, negative and non-finite user input as zero. A negative line
  // must never reduce the value of otherwise valid invoice items.
  fun total():Double {
    val qty=quantity.toDoubleOrNull()?.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
    val price=rate.toDoubleOrNull()?.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
    return (qty*price).takeIf { it.isFinite() } ?: 0.0
  }
}
data class StudioTotals(val subtotal:Double,val discount:Double,val taxable:Double,val tax:Double,val grandTotal:Double)
object StudioDocumentMath {
  fun calculate(lines:List<StudioLine>,discountAmount:Double,taxRatePercent:Double):StudioTotals {
    val subtotal=lines.sumOf { it.total() }.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
    val safeDiscount=discountAmount.takeIf { it.isFinite() } ?: 0.0
    val discount=safeDiscount.coerceIn(0.0,subtotal)
    val taxable=(subtotal-discount).coerceAtLeast(0.0)
    val safeTaxRate=taxRatePercent.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
    val tax=(taxable*safeTaxRate/100.0).takeIf { it.isFinite() } ?: 0.0
    val grandTotal=(taxable+tax).takeIf { it.isFinite() } ?: taxable
    return StudioTotals(subtotal,discount,taxable,tax,grandTotal)
  }
}
object StudioDocumentNumber {
  fun create(prefix:String,kind:String,stamp:String):String = (prefix.trim().ifBlank{"AF"})+"-"+kind.take(3).uppercase(Locale.US)+"-"+stamp
}
object StudioMath {
  fun total(lines:List<StudioLine>)=lines.sumOf { it.total() }
  fun due(total:Double,advance:Double)=(total-advance).coerceAtLeast(0.0)
}
object StudioBillStatus {
  fun from(total:Double,received:Double):String = when {
    total>0.0 && received>=total -> "PAID"
    received>0.0 -> "PARTIAL"
    else -> "UNPAID"
  }
}
private fun studioMoney(v:Double,currency:String)=String.format(Locale.US,"%s %,.2f",currency,v)

private data class StudioPdfReference(val uri: String, val pageCount: Int, val firstPage: Bitmap)

private fun persistStudioSamplePdf(context: Context, uri: Uri): StudioPdfReference {
  val folder = File(context.filesDir, "studio-sample-pdfs").apply { mkdirs() }
  val target = File(folder, "reference-" + System.currentTimeMillis() + ".pdf")
  val input = context.contentResolver.openInputStream(uri) ?: error("Unable to read selected PDF")
  input.use { source -> target.outputStream().use { sink -> source.copyTo(sink) } }
  val descriptor = ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY)
  descriptor.use { fd ->
    PdfRenderer(fd).use { renderer ->
      require(renderer.pageCount > 0) { "The selected PDF has no pages" }
      renderer.openPage(0).use { page ->
        val scale = minOf(1.0f, 1200f / page.width.toFloat())
        val bitmap = Bitmap.createBitmap((page.width * scale).toInt().coerceAtLeast(1),(page.height * scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(AColor.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return StudioPdfReference(Uri.fromFile(target).toString(), renderer.pageCount, bitmap)
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
private fun persistStudioSampleImage(context:Context,uri:Uri):String {
  val extension=when(context.contentResolver.getType(uri)) {
    "image/png" -> "png"
    "image/webp" -> "webp"
    else -> "jpg"
  }
  val folder=File(context.filesDir,"studio-sample-images").apply { mkdirs() }
  val target=File(folder,"sample-${System.currentTimeMillis()}.$extension")
  val input=context.contentResolver.openInputStream(uri) ?: error("Unable to read selected sample image")
  input.use { source -> target.outputStream().use { sink -> source.copyTo(sink) } }
  return Uri.fromFile(target).toString()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BusinessDocumentStudioScreen(state:FinanceUiState,onBack:()->Unit) {
  val urdu=state.appLanguage==com.example.data.model.AppLanguage.URDU
  fun w(en:String,ur:String)=if(urdu)ur else en
  val profile=state.businessProfile
  var kind by remember { mutableStateOf("INVOICE") }
  var designId by remember { mutableStateOf("emerald") }
  var number by remember { mutableStateOf(StudioDocumentNumber.create(profile.invoicePrefix,"INV",SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date()))) }
  var customer by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var advance by remember { mutableStateOf("0") }
  var note by remember { mutableStateOf("") }
  var discount by rememberSaveable { mutableStateOf("0") }
  var taxRate by rememberSaveable { mutableStateOf((if(profile.isFbrTaxEnabled)profile.fbrTaxRatePercent else 0.0).toString()) }
  var validityDays by rememberSaveable { mutableStateOf("15") }
  var quotationTerms by rememberSaveable { mutableStateOf("Prices valid for the stated period. Work starts after approval.") }
  var billDueDate by rememberSaveable { mutableStateOf("") }
  var letterheadFooter by rememberSaveable { mutableStateOf("") }
  var designPrompt by rememberSaveable { mutableStateOf("") }
  var aiPreviewVisible by rememberSaveable { mutableStateOf(false) }
  val aiPreviewRequester = remember { BringIntoViewRequester() }
  var aiLayout by rememberSaveable { mutableStateOf("editorial") }
  var aiDesignDescription by rememberSaveable { mutableStateOf("") }
  var draftTitle by rememberSaveable { mutableStateOf("") }
  var cardEmail by rememberSaveable { mutableStateOf("") }
  var cardWebsite by rememberSaveable { mutableStateOf("") }
  var cardBackgroundStyle by rememberSaveable { mutableStateOf("geometric") }
  var documentArtworkStyle by rememberSaveable { mutableStateOf("geometric") }
  val lines=remember { mutableStateListOf(StudioLine()) }
  val parsedDiscount=discount.toDoubleOrNull()?.takeIf{it.isFinite()} ?: 0.0
  val parsedTaxRate=taxRate.toDoubleOrNull()?.takeIf{it.isFinite()} ?: 0.0
  val totals=StudioDocumentMath.calculate(lines,parsedDiscount,parsedTaxRate)
  val subtotal=totals.subtotal
  val total=totals.grandTotal
  val paid=(advance.toDoubleOrNull()?:0.0).coerceAtLeast(0.0)
  val billPaymentStatus=StudioBillStatus.from(total,paid)
  val due=StudioMath.due(total,paid)
  val context= LocalContext.current
  var studioSampleImageUri by rememberSaveable { mutableStateOf("") }
  var studioSamplePdfUri by rememberSaveable { mutableStateOf("") }
  var studioSamplePdfPages by rememberSaveable { mutableIntStateOf(0) }
  var studioSamplePdfPreview by remember { mutableStateOf<Bitmap?>(null) }
  val studioSamplePdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
    if (picked == null) {
      studioSamplePdfUri = ""; studioSamplePdfPages = 0; studioSamplePdfPreview = null
    } else {
      runCatching { persistStudioSamplePdf(context, picked) }
        .onSuccess { reference ->
          studioSamplePdfUri = reference.uri; studioSamplePdfPages = reference.pageCount; studioSamplePdfPreview = reference.firstPage
          Toast.makeText(context, w("PDF reference loaded", "PDF نمونہ لوڈ ہو گیا"), Toast.LENGTH_SHORT).show()
        }
        .onFailure { Toast.makeText(context, it.localizedMessage ?: w("Could not read PDF", "PDF نہیں کھل سکی"), Toast.LENGTH_LONG).show() }
    }
  }
  val studioSampleImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
    studioSampleImageUri = if(picked==null) "" else runCatching { persistStudioSampleImage(context,picked) }.getOrElse {
      Toast.makeText(context,it.localizedMessage ?: "Could not save sample image",Toast.LENGTH_LONG).show()
      ""
    }
  }
  val studioPrefs=remember(context){context.getSharedPreferences("business_studio_saved_designs",Context.MODE_PRIVATE)}
  val savedDesigns=remember { mutableStateListOf<String>().apply { runCatching { val arr=JSONArray(studioPrefs.getString("drafts","[]"));for(i in 0 until arr.length())add(arr.getString(i)) } } }
  fun persistDesigns(){studioPrefs.edit().putString("drafts",JSONArray(savedDesigns).toString()).apply()}
  var editingDraftIndex by rememberSaveable { mutableStateOf(-1) }
  fun loadDesign(raw:String,index:Int){runCatching { val obj=JSONObject(raw);kind=obj.optString("kind","INVOICE");number=obj.optString("number",number);customer=obj.optString("customer","");phone=obj.optString("phone","");address=obj.optString("address","");advance=obj.optString("advance","0");note=obj.optString("note","");discount=obj.optString("discount","0");taxRate=obj.optString("taxRate",(if(profile.isFbrTaxEnabled)profile.fbrTaxRatePercent else 0.0).toString());validityDays=obj.optString("validityDays","15");quotationTerms=obj.optString("quotationTerms",quotationTerms);billDueDate=obj.optString("billDueDate","");letterheadFooter=obj.optString("letterheadFooter","");designId=obj.optString("theme","emerald");designPrompt=obj.optString("designPrompt","");aiLayout=obj.optString("aiLayout","editorial");aiDesignDescription=obj.optString("aiDescription","");aiPreviewVisible=aiDesignDescription.isNotBlank();studioSampleImageUri=obj.optString("sampleImageUri","");cardEmail=obj.optString("cardEmail","");cardWebsite=obj.optString("cardWebsite","");cardBackgroundStyle=obj.optString("cardBackgroundStyle","geometric");documentArtworkStyle=obj.optString("documentArtworkStyle","geometric");val savedPdfUri=obj.optString("samplePdfUri","");if(savedPdfUri.isBlank()){studioSamplePdfUri="";studioSamplePdfPages=0;studioSamplePdfPreview=null}else{runCatching{persistStudioSamplePdf(context,Uri.parse(savedPdfUri))}.onSuccess{reference->studioSamplePdfUri=reference.uri;studioSamplePdfPages=reference.pageCount;studioSamplePdfPreview=reference.firstPage}.onFailure{studioSamplePdfUri="";studioSamplePdfPages=0;studioSamplePdfPreview=null}};editingDraftIndex=index;lines.clear();val arr=obj.optJSONArray("lines")?:JSONArray();for(i in 0 until arr.length()){val line=arr.getJSONObject(i);lines.add(StudioLine(line.optString("description"),line.optString("quantity","1"),line.optString("rate","0")))}} }
  // Wait for Compose to place the newly-created preview before requesting scroll.
  // The old immediate request could run against the previous layout and leave the
  // generated card below the viewport, which looked like the Generate button did nothing.
  LaunchedEffect(aiPreviewVisible,aiDesignDescription) {
    if(aiPreviewVisible) {
      withFrameNanos { }
      aiPreviewRequester.bringIntoView()
      withFrameNanos { }
      aiPreviewRequester.bringIntoView()
    }
  }
  fun applyDesignPrompt(prompt:String) {
    if(prompt.isBlank()) { Toast.makeText(context,w("Describe the design first","پہلے مطلوبہ ڈیزائن کی تفصیل لکھیں"),Toast.LENGTH_SHORT).show(); return }
    designPrompt=prompt
    val plan=StudioPromptEngine.create(prompt,profile.businessName+" "+profile.tagline)
    val referenceBitmap=runCatching {
      if(studioSampleImageUri.isNotBlank()) BitmapFactory.decodeFile(Uri.parse(studioSampleImageUri).path)
      else studioSamplePdfPreview
    }.getOrNull()
    val referenceStyle=referenceBitmap?.let { StudioReferenceAnalyzer.analyze(it) }
    if(referenceBitmap!=null && referenceBitmap!==studioSamplePdfPreview) referenceBitmap.recycle()
    designId=referenceStyle?.themeId ?: plan.themeId
    kind=plan.kind
    number=StudioDocumentNumber.create(profile.invoicePrefix,plan.kind,SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date()))
    aiLayout=referenceStyle?.layout ?: plan.layout
    if(referenceStyle!=null) documentArtworkStyle=referenceStyle.artworkStyle
    aiDesignDescription=if(referenceStyle!=null)
      plan.summary+" • Uploaded reference palette and composition applied"
    else plan.summary
    aiPreviewVisible=true
  }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
    TextButton(onClick=onBack){Icon(Icons.Default.ArrowBack,null);Spacer(Modifier.width(6.dp));Text(w("Back to More","مزید پر واپس"))}
    Text(w("Business Document Studio","کاروباری دستاویزات"),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
    Text(w("Create invoices, quotations, bills and letterheads","انوائس، کوٹیشن، بل اور لیٹر ہیڈ بنائیں"),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      listOf("INVOICE","QUOTATION","BILL","LETTERHEAD","BUSINESS_CARD").forEach { t->FilterChip(selected=kind==t,onClick={kind=t;number=StudioDocumentNumber.create(profile.invoicePrefix,t,SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date()));aiPreviewVisible=true;aiDesignDescription=w("Selected editable ${t.replace("_"," ")} design","منتخب کردہ قابلِ ترمیم ڈیزائن")},label={Text(w(t.replace("_"," "),when(t){"INVOICE"->"انوائس";"QUOTATION"->"کوٹیشن";"LETTERHEAD"->"لیٹر ہیڈ";"BUSINESS_CARD"->"بزنس کارڈ";else->"بل"}))}) }
    }
    Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer),shape=RoundedCornerShape(16.dp)) {
      Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(when(kind) {
          "QUOTATION" -> w("QUOTATION WORKFLOW • Estimate, validity and approval terms","کوٹیشن ورک فلو • تخمینہ، مدت اور منظوری کی شرائط")
          "BILL" -> w("BILL WORKFLOW • Payment state, due date and balance","بل ورک فلو • ادائیگی کی حالت، آخری تاریخ اور بقایا")
          "LETTERHEAD" -> w("A4 LETTERHEAD WORKFLOW • Reusable stationery and footer","A4 لیٹر ہیڈ ورک فلو • دوبارہ استعمال ہونے والا اسٹیشنری ڈیزائن")
          "BUSINESS_CARD" -> w("BUSINESS CARD WORKFLOW • Front and back contact design","بزنس کارڈ ورک فلو • سامنے اور پیچھے رابطے کا ڈیزائن")
          else -> w("INVOICE WORKFLOW • Items, tax, discount and advance","انوائس ورک فلو • آئٹمز، ٹیکس، رعایت اور ایڈوانس")
        },fontWeight=FontWeight.Bold)
        Text(when(kind) {
          "QUOTATION" -> w("Prepare a price proposal; convert it to an invoice after customer approval.","قیمت کی پیشکش تیار کریں؛ منظوری کے بعد انوائس میں تبدیل کریں۔")
          "BILL" -> w("Set whether the bill is paid, partially paid or unpaid before exporting.","ایکسپورٹ سے پہلے بل کی ادائیگی مکمل، جزوی یا غیر ادا شدہ مقرر کریں۔")
          "LETTERHEAD" -> w("Create clean A4 stationery with an editable message and custom footer.","قابلِ ترمیم متن اور حسبِ ضرورت فوٹر کے ساتھ صاف A4 لیٹر ہیڈ بنائیں۔")
          "BUSINESS_CARD" -> w("Use the separate two-sided card maker to edit contact details and QR.","رابطہ تفصیل اور QR میں ترمیم کے لیے الگ دو طرفہ کارڈ میکر استعمال کریں۔")
          else -> w("Create a customer invoice with itemized pricing and tax calculations.","آئٹم وار قیمت اور ٹیکس کے حساب کے ساتھ گاہک کی انوائس بنائیں۔")
        },style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
    Text(w("Choose a premium design","پریمیم ڈیزائن منتخب کریں"),fontWeight=FontWeight.Bold)
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth()) {
      StudioThemes.all.take(3).forEach { theme -> FilterChip(selected=designId==theme.id,onClick={designId=theme.id},label={Text(w(theme.label,theme.urduLabel))}) }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth()) {
      StudioThemes.all.drop(3).forEach { theme -> FilterChip(selected=designId==theme.id,onClick={designId=theme.id},label={Text(w(theme.label,theme.urduLabel))}) }
      OutlinedButton(onClick={designId=StudioThemes.suggest(profile.businessName+" "+profile.tagline)}) { Text(w("Smart pick","اسمارٹ انتخاب")) }
    }
    if(kind!="BUSINESS_CARD") {
      Text(w("Choose background artwork","بیک گراؤنڈ آرٹ ورک منتخب کریں"),fontWeight=FontWeight.Bold)
      Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        StudioArtworkSpec.styles.forEach { style ->
          FilterChip(selected=documentArtworkStyle==style,onClick={documentArtworkStyle=style},label={Text(style.replaceFirstChar { it.uppercase() })})
        }
      }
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
    Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.secondaryContainer),shape=androidx.compose.foundation.shape.RoundedCornerShape(18.dp)) {
      Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(w("Prompt-based AI design assistant","پرامپٹ ڈیزائن اسسٹنٹ"),fontWeight=FontWeight.Bold)
        OutlinedTextField(value=designPrompt,onValueChange={designPrompt=it},modifier=Modifier.fillMaxWidth(),label={Text(w("Describe the design you want","اپنا مطلوبہ ڈیزائن بیان کریں"))},placeholder={Text(w("e.g. luxury gold quotation for a construction company","مثلاً تعمیراتی کمپنی کے لیے گولڈن کوٹیشن"))},minLines=2)
        OutlinedButton(onClick={studioSampleImagePicker.launch("image/*")},modifier=Modifier.fillMaxWidth()) {
          Icon(Icons.Default.Image,null); Spacer(Modifier.width(6.dp))
          Text(w("Upload example image (PNG/JPG/WebP)","نمونہ تصویر اپ لوڈ کریں (PNG/JPG/WebP)"))
        }
        if(studioSampleImageUri.isNotBlank()) {
          AsyncImage(model=studioSampleImageUri,contentDescription=w("Uploaded design example","اپ لوڈ کردہ ڈیزائن نمونہ"),modifier=Modifier.fillMaxWidth().height(150.dp),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
          TextButton(onClick={studioSampleImageUri=""}) { Text(w("Remove example","نمونہ ہٹائیں")) }
        }
        OutlinedButton(onClick={studioSamplePdfPicker.launch("application/pdf")},modifier=Modifier.fillMaxWidth()) {
          Text(w("Upload PDF design reference","PDF ڈیزائن نمونہ اپ لوڈ کریں"))
        }
        if(studioSamplePdfPreview != null) {
          Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
              Text(w("PDF reference • $studioSamplePdfPages pages • first page preview","PDF نمونہ • $studioSamplePdfPages صفحات • پہلے صفحے کا پیش منظر"),fontWeight=FontWeight.SemiBold)
              ComposeImage(bitmap=studioSamplePdfPreview!!.asImageBitmap(),contentDescription=w("First page of uploaded PDF","اپ لوڈ کردہ PDF کا پہلا صفحہ"),modifier=Modifier.fillMaxWidth().heightIn(max=280.dp))
              TextButton(onClick={studioSamplePdfUri="";studioSamplePdfPages=0;studioSamplePdfPreview=null}) { Text(w("Remove PDF reference","PDF نمونہ ہٹائیں")) }
            }
          }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()) {
          FilterChip(selected=false,onClick={applyDesignPrompt("Luxury gold quotation for construction company")},label={Text(w("Gold quote","گولڈ کوٹیشن"))})
          FilterChip(selected=false,onClick={applyDesignPrompt("Modern blue invoice for mobile shop")},label={Text(w("Blue invoice","بلیو انوائس"))})
        }
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()) {
          FilterChip(selected=false,onClick={applyDesignPrompt("Elegant pink business card with QR")},label={Text(w("Card + QR","کارڈ + کیو آر"))})
          FilterChip(selected=false,onClick={applyDesignPrompt("Minimal Urdu letterhead for clinic")},label={Text(w("Urdu letterhead","اردو لیٹر ہیڈ"))})
        }
        Button(onClick={applyDesignPrompt(designPrompt)},modifier=Modifier.fillMaxWidth()){Text(w("Generate design and show preview","ڈیزائن بنائیں اور نمونہ دیکھیں"))}
        Text(w("Prompt creates a visible editable layout preview on this device. Cloud AI generation is not connected yet.","پرامپٹ سے اسی ڈیوائس پر قابلِ ترمیم ڈیزائن کا پیش نظارہ بنتا ہے۔ کلاؤڈ اے آئی ابھی منسلک نہیں۔"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick={aiPreviewVisible=true;aiDesignDescription=w("Current ${kind.replace("_"," ")} • ${StudioThemes.get(designId).label}","موجودہ ڈیزائن • ${StudioThemes.get(designId).urduLabel}")},modifier=Modifier.fillMaxWidth()) { Text(w("Preview selected design","منتخب ڈیزائن کا پیش نظارہ")) }
      }
    }
    if(aiPreviewVisible) {
      Column(Modifier.bringIntoViewRequester(aiPreviewRequester)) {
      StudioGeneratedPreview(
        themeId=designId,layout=aiLayout,description=aiDesignDescription,
        business=profile.businessName.ifBlank{w("Your business","آپ کا کاروبار")},
        kind=kind,number=number,customer=customer,note=note,lines=lines.toList(),
        total=total,advance=paid,due=due,currency=state.currencySymbol,urdu=urdu,
        discount=totals.discount,tax=totals.tax,validityDays=validityDays,terms=quotationTerms,
        owner=profile.ownerName,phone=profile.phone,address=profile.address,tagline=profile.tagline,email=cardEmail,website=cardWebsite,
        logoUri=profile.logoImageUri,primaryBrandColor=profile.brandPrimaryColorHex,accentBrandColor=profile.brandAccentColorHex,
        billPaymentStatus=billPaymentStatus,billDueDate=billDueDate,letterheadFooter=letterheadFooter,cardBackgroundStyle=cardBackgroundStyle,documentArtworkStyle=documentArtworkStyle
      )
      }
    }
    OutlinedTextField(value=draftTitle,onValueChange={draftTitle=it},modifier=Modifier.fillMaxWidth(),label={Text(w("Saved design name","محفوظ ڈیزائن کا نام"))},singleLine=true)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
      OutlinedButton(onClick={
        val name=draftTitle.ifBlank{customer.ifBlank{kind+" "+number}}
        val obj=JSONObject().put("name",name).put("kind",kind).put("number",number).put("customer",customer).put("phone",phone).put("address",address).put("advance",advance).put("note",note).put("discount",discount).put("taxRate",taxRate).put("validityDays",validityDays).put("quotationTerms",quotationTerms).put("billPaymentStatus",billPaymentStatus).put("billDueDate",billDueDate).put("letterheadFooter",letterheadFooter).put("theme",designId).put("designPrompt",designPrompt).put("aiLayout",aiLayout).put("aiDescription",aiDesignDescription).put("sampleImageUri",studioSampleImageUri).put("samplePdfUri",studioSamplePdfUri) .put("cardEmail",cardEmail).put("cardWebsite",cardWebsite) .put("cardBackgroundStyle",cardBackgroundStyle).put("documentArtworkStyle",documentArtworkStyle)
        val arr=JSONArray();lines.forEach{arr.put(JSONObject().put("description",it.description).put("quantity",it.quantity).put("rate",it.rate))};obj.put("lines",arr)
        if(editingDraftIndex in savedDesigns.indices) savedDesigns[editingDraftIndex]=obj.toString() else savedDesigns.add(obj.toString());persistDesigns();draftTitle="";editingDraftIndex=-1
        Toast.makeText(context,w("Design saved on this device","ڈیزائن اس ڈیوائس میں محفوظ ہو گیا"),Toast.LENGTH_SHORT).show()
      },modifier=Modifier.weight(1f)){Text(w("Save design","ڈیزائن محفوظ کریں"))}
      TextButton(onClick={
        savedDesigns.clear()
        editingDraftIndex=-1
        persistDesigns()
      }){Text(w("Clear saved","محفوظ ڈیزائن صاف کریں"))}
    }
    if(savedDesigns.isNotEmpty()) Card { Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
      Text(w("Saved designs • tap to reopen and edit","محفوظ ڈیزائن • دوبارہ کھولنے اور ترمیم کے لیے منتخب کریں"),fontWeight=FontWeight.Bold)
      savedDesigns.forEachIndexed { index,raw -> val label=runCatching{JSONObject(raw).optString("name","Saved design")}.getOrDefault("Saved design")
        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
          TextButton(onClick={loadDesign(raw,index);draftTitle=label},modifier=Modifier.weight(1f)){Text(label)}
          TextButton(onClick={
            val copy=JSONObject(raw).put("name",label+" (Copy)").put("number",StudioDocumentNumber.create(profile.invoicePrefix,JSONObject(raw).optString("kind","INVOICE"),SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date())))
            savedDesigns.add(copy.toString());persistDesigns()
            Toast.makeText(context,w("Design duplicated","ڈیزائن کی نقل محفوظ ہو گئی"),Toast.LENGTH_SHORT).show()
          }) { Text(w("Duplicate","نقل")) }
          IconButton(onClick={
            savedDesigns.removeAt(index)
            if(editingDraftIndex==index) editingDraftIndex=-1
            else if(editingDraftIndex>index) editingDraftIndex-=1
            persistDesigns()
          }){Icon(Icons.Default.Delete,w("Delete saved design","محفوظ ڈیزائن حذف کریں"))}
        }
      }
    } }
    OutlinedTextField(value=profile.businessName,onValueChange={},readOnly=true,label={Text(w("Shop / Business name","دکان / کاروبار کا نام"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=profile.phone,onValueChange={},readOnly=true,label={Text(w("Contact number","رابطہ نمبر"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(value=profile.address,onValueChange={},readOnly=true,label={Text(w("Business address","کاروباری پتہ"))},modifier=Modifier.fillMaxWidth())
    if(kind=="BUSINESS_CARD") {
      Text(w("Choose card artwork","کارڈ کا آرٹ ورک منتخب کریں"),fontWeight=FontWeight.Bold)
      Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        StudioCardBackgroundSpec.styles.forEach { style ->
          FilterChip(selected=cardBackgroundStyle==style,onClick={cardBackgroundStyle=style},label={Text(style.replaceFirstChar { it.uppercase() })})
        }
      }
      OutlinedTextField(value=cardEmail,onValueChange={cardEmail=it},label={Text(w("Business email","کاروباری ای میل"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
      OutlinedTextField(value=cardWebsite,onValueChange={cardWebsite=it},label={Text(w("Website / social link","ویب سائٹ / سوشل لنک"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
    }
    OutlinedTextField(value=number,onValueChange={number=it},label={Text(w("Document number","دستاویز نمبر"))},modifier=Modifier.fillMaxWidth())
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") Text(w("Customer details","گاہک کی تفصیل"),fontWeight=FontWeight.Bold)
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") OutlinedTextField(value=customer,onValueChange={customer=it},label={Text(w("Customer name","گاہک کا نام"))},modifier=Modifier.fillMaxWidth())
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") OutlinedTextField(value=phone,onValueChange={phone=it},label={Text(w("Customer contact","گاہک کا رابطہ نمبر"))},modifier=Modifier.fillMaxWidth())
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") OutlinedTextField(value=address,onValueChange={address=it},label={Text(w("Customer address","گاہک کا پتہ"))},modifier=Modifier.fillMaxWidth())
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") Text(w("Items and calculations","آئٹمز اور حساب"),fontWeight=FontWeight.Bold)
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") {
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
    }
    OutlinedTextField(value=note,onValueChange={note=it},label={Text(if(kind=="LETTERHEAD")w("Letterhead message / body (optional)","لیٹر ہیڈ کا متن (اختیاری)") else w("Description / notes","تفصیل / نوٹس"))},placeholder={if(kind=="LETTERHEAD")Text(w("Write a message or leave blank for reusable stationery","متن لکھیں یا خالی چھوڑیں تاکہ خالی لیٹر ہیڈ بنے"))},modifier=Modifier.fillMaxWidth(),minLines=if(kind=="LETTERHEAD")6 else 2)
    if(kind=="LETTERHEAD") OutlinedTextField(value=letterheadFooter,onValueChange={letterheadFooter=it},label={Text(w("Custom footer text","فوٹر کا متن"))},placeholder={Text(w("Website • email • slogan • branch details","ویب سائٹ • ای میل • سلوگن • برانچ کی تفصیل"))},modifier=Modifier.fillMaxWidth(),minLines=2)
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") {
      Text(w("Pricing and tax","قیمت اور ٹیکس"),fontWeight=FontWeight.Bold)
      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value=discount,onValueChange={discount=it},label={Text(w("Discount amount","رعایت کی رقم"))},modifier=Modifier.weight(1f))
        OutlinedTextField(value=taxRate,onValueChange={taxRate=it},label={Text(w("Tax rate %","ٹیکس شرح %"))},modifier=Modifier.weight(1f))
      }
      if(kind=="QUOTATION") {
        OutlinedTextField(value=validityDays,onValueChange={validityDays=it},label={Text(w("Quotation validity (days)","کوٹیشن کی مدت (دن)"))},modifier=Modifier.fillMaxWidth())
        OutlinedTextField(value=quotationTerms,onValueChange={quotationTerms=it},label={Text(w("Terms and conditions","شرائط و ضوابط"))},modifier=Modifier.fillMaxWidth(),minLines=2)
        OutlinedButton(onClick={
          // Conversion creates a new invoice draft; keep the saved quotation intact.
          kind="INVOICE"
          number=StudioDocumentNumber.create(profile.invoicePrefix,"INVOICE",SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date()))
          editingDraftIndex=-1
          draftTitle=""
          aiDesignDescription=w("Quotation converted to a new invoice • original quotation remains saved","کوٹیشن سے نئی انوائس بن گئی • اصل کوٹیشن محفوظ رہے گی")
          aiPreviewVisible=true
        },modifier=Modifier.fillMaxWidth()) { Text(w("Convert quotation to invoice","کوٹیشن کو انوائس میں تبدیل کریں")) }
      }
      if(kind=="BILL") {
        Text(w("Payment status (calculated from amount received)","ادائیگی کی حالت (وصول شدہ رقم کے مطابق)"),fontWeight=FontWeight.SemiBold)
        Text(when(billPaymentStatus){"PAID"->w("Paid in full","مکمل ادا شدہ");"PARTIAL"->w("Partially paid","جزوی ادا شدہ");else->w("Unpaid","غیر ادا شدہ")},color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
        OutlinedTextField(value=billDueDate,onValueChange={billDueDate=it},label={Text(w("Payment due date (optional)","ادائیگی کی آخری تاریخ (اختیاری)"))},placeholder={Text("DD-MM-YYYY")},modifier=Modifier.fillMaxWidth())
      }
      OutlinedTextField(value=advance,onValueChange={advance=it},label={Text(w("Advance / amount received","ایڈوانس / وصول شدہ رقم"))},modifier=Modifier.fillMaxWidth())
    }
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) {
      Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Text(w("Document summary","دستاویز کا خلاصہ"),fontWeight=FontWeight.Bold)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Subtotal","ذیلی کل"));Text(studioMoney(subtotal,state.currencySymbol))}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Discount","رعایت"));Text("- "+studioMoney(totals.discount,state.currencySymbol))}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Tax","ٹیکس"));Text(studioMoney(totals.tax,state.currencySymbol))}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Grand total","مکمل کل"));Text(studioMoney(total,state.currencySymbol),fontWeight=FontWeight.Bold)}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Advance","ایڈوانس"));Text(studioMoney(paid,state.currencySymbol),fontWeight=FontWeight.Bold)}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Due / balance","بقایا / بیلنس"));Text(studioMoney(due,state.currencySymbol),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.error)}
      }
    }
    Button(onClick={
      if(kind=="BUSINESS_CARD") StudioRenderer.shareBusinessCard(context,profile.businessName,profile.ownerName,profile.phone,profile.address,profile.tagline,cardEmail,cardWebsite,profile.logoImageUri.takeIf{it.isNotBlank()}?.let(Uri::parse),null,urdu,designId,themeOverride=StudioThemes.withBranding(designId,profile.brandPrimaryColorHex,profile.brandAccentColorHex),backgroundStyle=cardBackgroundStyle)
      else if(number.isBlank()||(kind!="LETTERHEAD"&&lines.none { it.description.isNotBlank() })) Toast.makeText(context,w("Enter document number and at least one item","دستاویز نمبر اور کم از کم ایک آئٹم درج کریں"),Toast.LENGTH_LONG).show()
      else StudioRenderer.shareDocument(context,profile.businessName,profile.phone,profile.address,kind,number,customer,phone,address,lines.toList(),paid,note,state.currencySymbol,urdu,designId,parsedDiscount,parsedTaxRate,validityDays,quotationTerms,StudioThemes.withBranding(designId,profile.brandPrimaryColorHex,profile.brandAccentColorHex),profile.logoImageUri,billPaymentStatus,billDueDate,letterheadFooter,aiLayout,documentArtworkStyle)
    },modifier=Modifier.fillMaxWidth().height(54.dp)){Icon(Icons.Default.ReceiptLong,null);Spacer(Modifier.width(8.dp));Text(if(kind=="BUSINESS_CARD")w("Generate two-sided business card","دو طرفہ بزنس کارڈ بنائیں") else w("Generate and share document","دستاویز بنائیں اور شیئر کریں"))}
    if(kind=="BUSINESS_CARD") OutlinedButton(onClick={StudioRenderer.shareBusinessCard(context,profile.businessName,profile.ownerName,profile.phone,profile.address,profile.tagline,cardEmail,cardWebsite,profile.logoImageUri.takeIf{it.isNotBlank()}?.let(Uri::parse),null,urdu,designId,asPng=true,themeOverride=StudioThemes.withBranding(designId,profile.brandPrimaryColorHex,profile.brandAccentColorHex),backgroundStyle=cardBackgroundStyle)},modifier=Modifier.fillMaxWidth()){Text(w("Export front and back PNG","سامنے اور پیچھے کی PNG بنائیں"))}
  }
}

private fun studioPreviewQr(payload:String):Bitmap? = runCatching {
  val matrix=MultiFormatWriter().encode(payload,BarcodeFormat.QR_CODE,320,320,mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,EncodeHintType.MARGIN to 1))
  Bitmap.createBitmap(320,320,Bitmap.Config.ARGB_8888).also { bitmap ->
    for(x in 0 until 320) for(y in 0 until 320) bitmap.setPixel(x,y,if(matrix[x,y]) AColor.BLACK else AColor.WHITE)
  }
}.getOrNull()

@Composable
private fun StudioGeneratedPreview(
  themeId:String,layout:String,description:String,business:String,kind:String,number:String,
  customer:String,note:String,lines:List<StudioLine>,total:Double,advance:Double,due:Double,currency:String,urdu:Boolean,
  email:String,website:String,cardBackgroundStyle:String,documentArtworkStyle:String,discount:Double,tax:Double,validityDays:String,terms:String,owner:String,phone:String,address:String,tagline:String,
  logoUri:String,primaryBrandColor:Long,accentBrandColor:Long,
  billPaymentStatus:String,billDueDate:String,letterheadFooter:String
) {
  val theme=StudioThemes.withBranding(themeId,primaryBrandColor,accentBrandColor)
  val qrPreview=remember(business,owner,phone,address,email,website) { studioPreviewQr(StudioQrPayload.create(business,owner,phone,address,email,website)) }
  val title=when(kind){"BUSINESS_CARD"->if(urdu)"بزنس کارڈ" else "BUSINESS CARD";"QUOTATION"->if(urdu)"کوٹیشن" else "QUOTATION";"BILL"->if(urdu)"بل" else "BILL";"LETTERHEAD"->if(urdu)"لیٹر ہیڈ" else "LETTERHEAD";else->if(urdu)"انوائس" else "INVOICE"}
  Card(Modifier.fillMaxWidth(),shape=androidx.compose.foundation.shape.RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
    Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
      Text(if(urdu)"ڈیزائن کا پیش نظارہ" else "Design preview",fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
      Text(description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.primary)
      StudioCanvasEditor(kind=kind,business=business,owner=owner,phone=phone,address=address,logoUri=logoUri,qrBitmap=qrPreview,urdu=urdu)
      if(kind!="BUSINESS_CARD" && logoUri.isNotBlank()) {
        AsyncImage(model=logoUri,contentDescription=if(urdu)"کاروباری لوگو" else "Business logo",modifier=Modifier.size(52.dp),contentScale=androidx.compose.ui.layout.ContentScale.Fit)
      }
      if(kind=="BUSINESS_CARD") {
        Card(shape=androidx.compose.foundation.shape.RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=androidx.compose.ui.graphics.Color(theme.start))) {
          Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text(if(urdu)"سامنے کا رخ" else "FRONT",color=androidx.compose.ui.graphics.Color.White,style=MaterialTheme.typography.labelSmall)
            if(logoUri.isNotBlank()) AsyncImage(model=logoUri,contentDescription=if(urdu)"کاروباری لوگو" else "Business logo",modifier=Modifier.size(48.dp),contentScale=androidx.compose.ui.layout.ContentScale.Fit)
            Text(business,color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
            Text(owner.ifBlank{business},color=androidx.compose.ui.graphics.Color.White)
            Text(tagline,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f))
            Text(phone,color=androidx.compose.ui.graphics.Color.White)
          }
        }
        Card(shape=androidx.compose.foundation.shape.RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=androidx.compose.ui.graphics.Color(theme.accent))) {
          Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text(if(urdu)"پچھلا رخ • QR رابطہ" else "BACK • QR CONTACT",color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold)
            Text("☎  "+phone,color=androidx.compose.ui.graphics.Color.White)
            Text("⌖  "+address,color=androidx.compose.ui.graphics.Color.White)
            if(email.isNotBlank()) Text("✉  "+email,color=androidx.compose.ui.graphics.Color.White)
            if(website.isNotBlank()) Text("↗  "+website,color=androidx.compose.ui.graphics.Color.White)
            if(qrPreview!=null) ComposeImage(bitmap=qrPreview.asImageBitmap(),contentDescription=if(urdu)"رابطہ محفوظ کرنے کا QR کوڈ" else "Scan to save business contact",modifier=Modifier.size(116.dp))
            Text(if(urdu)"اسکین کر کے رابطہ محفوظ کریں" else "Scan to save this business contact",color=androidx.compose.ui.graphics.Color.White)
          }
        }
      } else Card(shape=androidx.compose.foundation.shape.RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=androidx.compose.ui.graphics.Color(theme.start))) {
        Column(Modifier.fillMaxWidth().padding(if(layout=="minimal")20.dp else 16.dp),verticalArrangement=Arrangement.spacedBy(if(layout=="luxury")12.dp else 6.dp)) {
          when(layout) {
            "split" -> Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
              Column(Modifier.weight(1f)) {
                Text(business,color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
                Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.8f),style=MaterialTheme.typography.bodySmall)
              }
              Text(title,color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.ExtraBold,style=MaterialTheme.typography.titleLarge)
            }
            "classic" -> {
              Text(business,color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Medium,style=MaterialTheme.typography.titleMedium)
              Divider(color=androidx.compose.ui.graphics.Color.White.copy(alpha=.6f))
              Text(title,color=androidx.compose.ui.graphics.Color.White,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
              Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.85f),style=MaterialTheme.typography.bodySmall)
            }
            "luxury" -> {
              Text("✦  "+business+"  ✦",color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
              Spacer(Modifier.height(8.dp))
              Text(title,color=androidx.compose.ui.graphics.Color.White,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.ExtraBold)
              Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),style=MaterialTheme.typography.labelMedium)
            }
            "minimal" -> {
              Text(title,color=androidx.compose.ui.graphics.Color.White,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
              Text(business,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.95f),fontWeight=FontWeight.Medium)
              Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.8f),style=MaterialTheme.typography.labelSmall)
            }
            else -> {
              Text(business,color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
              Text(title,color=androidx.compose.ui.graphics.Color.White,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.ExtraBold)
              Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.85f),style=MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
      if(kind!="BUSINESS_CARD") Column(Modifier.fillMaxWidth().padding(8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text((if(urdu)"گاہک: " else "Customer: ")+customer.ifBlank{if(urdu)"گاہک کا نام" else "Customer name"},fontWeight=FontWeight.SemiBold)
        if(kind!="LETTERHEAD") {
          lines.take(3).forEachIndexed { index,line ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
              Text(line.description.ifBlank{(if(urdu)"آئٹم " else "Item ")+(index+1)},modifier=Modifier.weight(1f),maxLines=1)
              Text(studioMoney(line.total(),currency),fontWeight=FontWeight.Medium)
            }
          }
          Divider()
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(urdu)"رعایت" else "Discount");Text(studioMoney(discount,currency))}
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(urdu)"ٹیکس" else "Tax");Text(studioMoney(tax,currency))}
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(urdu)"کل رقم" else "Grand total");Text(studioMoney(total,currency),fontWeight=FontWeight.Bold)}
          if(kind=="QUOTATION") { Text((if(urdu)"مدت: " else "Valid for: ")+validityDays+(if(urdu)" دن" else " days"));Text(terms) }
          if(kind=="BILL") {
            Text((if(urdu)"ادائیگی کی حالت: " else "Payment status: ")+when(billPaymentStatus){"PAID"->if(urdu)"ادا شدہ" else "PAID";"PARTIAL"->if(urdu)"جزوی ادا" else "PARTIALLY PAID";else->if(urdu)"غیر ادا شدہ" else "UNPAID"},fontWeight=FontWeight.Bold,color=androidx.compose.ui.graphics.Color(theme.accent))
            if(billDueDate.isNotBlank()) Text((if(urdu)"آخری تاریخ: " else "Due date: ")+billDueDate)
          }
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(urdu)"ایڈوانس" else "Advance");Text(studioMoney(advance,currency))}
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(urdu)"بقایا" else "Balance due");Text(studioMoney(due,currency),fontWeight=FontWeight.Bold,color=androidx.compose.ui.graphics.Color(theme.accent))}
        } else {
          Text(if(urdu)"آپ کے کاروبار کے لیے پیشہ ورانہ A4 لیٹر ہیڈ" else "Professional A4 stationery preview for your business")
          if(note.isNotBlank()) Text(note)
          if(letterheadFooter.isNotBlank()) Text(letterheadFooter,fontWeight=FontWeight.SemiBold,color=androidx.compose.ui.graphics.Color(theme.accent))
        }
      }
      if(kind!="BUSINESS_CARD") Text((if(urdu)"پس منظر: " else "Background: ")+documentArtworkStyle,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
      Text(if(kind=="BUSINESS_CARD") (if(urdu)"آرٹ ورک: " else "Artwork: ")+cardBackgroundStyle else if(layout=="minimal")if(urdu)"سادہ اور صاف لے آؤٹ" else "Clean minimal layout" else if(layout=="bold")if(urdu)"نمایاں جدید لے آؤٹ" else "Bold modern layout" else if(urdu)"پریمیم ایڈیٹوریل لے آؤٹ" else "Premium editorial layout",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

internal object BusinessCardCopySpec {
  fun contactLines(phone:String,address:String,email:String,website:String,tagline:String):List<String> =
    listOf(phone,address,email,website,tagline).filter { it.isNotBlank() }

  fun contactRows(phone:String,address:String,email:String,website:String,tagline:String):List<Pair<String,String>> =
    listOf("☎" to phone,"⌖" to address,"✉" to email,"↗" to website,"◆" to tagline)
      .filter { it.second.isNotBlank() }
}

internal object BusinessCardExportSpec {
  const val DETAILS_LEFT = 110
  const val DETAILS_WIDTH = 930
  const val DETAILS_TOP = 285
  const val QR_LEFT = 1190
  const val QR_TOP = 390
  const val QR_SIZE = 280
  const val QR_FRAME_SIZE = 320
  fun detailsRight() = DETAILS_LEFT + DETAILS_WIDTH
  fun detailsClearOfQr() = detailsRight() <= QR_LEFT - 80
}

internal object BusinessCardPreviewSpec {
  const val MIN_HEIGHT_DP = 142
  const val QR_SIZE_DP = 44
  const val CONTACT_MAX_LINES = 2
}

internal object StudioArtworkSpec {
  val styles = listOf("geometric", "diagonal", "ornamental", "clean")
  fun isValid(style:String) = style in styles
}

internal object StudioCardBackgroundSpec {
  val styles = listOf("geometric", "diagonal", "ornamental", "clean")
  fun isValid(style:String) = style in styles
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
    var cardDesignId by remember { mutableStateOf("midnight") }
    var cardBackgroundStyle by remember { mutableStateOf("geometric") }
    Text(w("Premium card styles","پریمیم کارڈ ڈیزائن"),fontWeight=FontWeight.Bold)
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth()) {
      StudioThemes.all.take(3).forEach { theme -> FilterChip(selected=cardDesignId==theme.id,onClick={cardDesignId=theme.id},label={Text(w(theme.label,theme.urduLabel))}) }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth()) {
      StudioThemes.all.drop(3).forEach { theme -> FilterChip(selected=cardDesignId==theme.id,onClick={cardDesignId=theme.id},label={Text(w(theme.label,theme.urduLabel))}) }
      OutlinedButton(onClick={cardDesignId=StudioThemes.suggest(name+" "+tagline)}) { Text(w("Smart pick","اسمارٹ انتخاب")) }
    }
    Text(w("Choose artwork / background","آرٹ ورک / بیک گراؤنڈ منتخب کریں"),fontWeight=FontWeight.Bold)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
      listOf("geometric" to w("Geometric","جیومیٹرک"),"diagonal" to w("Diagonal","ترچھی لائنیں"),"ornamental" to w("Ornamental","آرائشی"),"clean" to w("Clean","سادہ")).forEach { (style,label) ->
        FilterChip(selected=cardBackgroundStyle==style,onClick={cardBackgroundStyle=style},label={Text(label)})
      }
    }
    val activeCardTheme=StudioThemes.get(cardDesignId)
    val cardQrPreview=remember(name,owner,phone,address,email,website) {
      studioPreviewQr(StudioQrPayload.create(name,owner,phone,address,email,website))
    }
    // Keep the existing front/back card artwork intact. On narrow phones the
    // two previews retain a readable 240dp canvas and can be swiped horizontally
    // instead of being squeezed into half-width cards.
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
      Card(Modifier.width(240.dp).heightIn(min=BusinessCardPreviewSpec.MIN_HEIGHT_DP.dp),shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=androidx.compose.ui.graphics.Color(activeCardTheme.start))) {
        Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.SpaceBetween) {
          Text("FRONT",color=androidx.compose.ui.graphics.Color.White.copy(alpha=.75f),style=MaterialTheme.typography.labelSmall)
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
              if(photo!=null) AsyncImage(model=photo,contentDescription=w("Card photo","کارڈ کی تصویر"),modifier=Modifier.size(38.dp),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
              if(logo!=null) AsyncImage(model=logo,contentDescription=w("Business logo","کاروباری لوگو"),modifier=Modifier.size(38.dp),contentScale=androidx.compose.ui.layout.ContentScale.Fit)
              Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                Text(name.ifBlank{w("Business name","کاروبار کا نام")},color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,maxLines=1,style=MaterialTheme.typography.labelLarge)
                Text(tagline.ifBlank{w("Business tagline","کاروباری تعارف")},color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1,style=MaterialTheme.typography.labelSmall)
                Text(owner.ifBlank{w("Owner name","مالک کا نام")},color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1,style=MaterialTheme.typography.labelSmall)
                Text(phone,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1,style=MaterialTheme.typography.labelSmall)
              }
            }
        }
      }
      Card(Modifier.width(240.dp).heightIn(min=BusinessCardPreviewSpec.MIN_HEIGHT_DP.dp),shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=androidx.compose.ui.graphics.Color(0xFFF7F5F0))) {
        Row(Modifier.fillMaxSize().padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
          Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text("BACK",color=androidx.compose.ui.graphics.Color(activeCardTheme.accent),style=MaterialTheme.typography.labelSmall)
            Text(name.ifBlank{w("Business details","کاروباری تفصیل")},color=androidx.compose.ui.graphics.Color(0xFF263238),fontWeight=FontWeight.Bold,maxLines=1,style=MaterialTheme.typography.labelLarge)
            Text(address.ifBlank{w("Address","پتہ")},color=androidx.compose.ui.graphics.Color(0xFF54616A),maxLines=BusinessCardPreviewSpec.CONTACT_MAX_LINES,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
            Text(phone,color=androidx.compose.ui.graphics.Color(0xFF263238),maxLines=1,style=MaterialTheme.typography.labelSmall)
            if(email.isNotBlank()) Text(email,color=androidx.compose.ui.graphics.Color(0xFF54616A),maxLines=BusinessCardPreviewSpec.CONTACT_MAX_LINES,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
            if(website.isNotBlank()) Text(website,color=androidx.compose.ui.graphics.Color(0xFF54616A),maxLines=BusinessCardPreviewSpec.CONTACT_MAX_LINES,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
            if(tagline.isNotBlank()) Text(tagline,color=androidx.compose.ui.graphics.Color(0xFF54616A),maxLines=BusinessCardPreviewSpec.CONTACT_MAX_LINES,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
          }
          Surface(shape=RoundedCornerShape(6.dp),color=androidx.compose.ui.graphics.Color.White) {
            if(cardQrPreview!=null) ComposeImage(bitmap=cardQrPreview.asImageBitmap(),contentDescription=w("Scan to save contact","رابطہ محفوظ کرنے کے لیے اسکین کریں"),modifier=Modifier.size(BusinessCardPreviewSpec.QR_SIZE_DP.dp).padding(3.dp))
            else Text("QR",modifier=Modifier.padding(9.dp),color=androidx.compose.ui.graphics.Color(activeCardTheme.accent),fontWeight=FontWeight.Bold)
          }
        }
      }
    }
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
      else StudioRenderer.shareBusinessCard(context,name,owner,phone,address,tagline,email,website,logo,photo,urdu,cardDesignId,backgroundStyle=cardBackgroundStyle)
    },modifier=Modifier.fillMaxWidth().height(54.dp)){Icon(Icons.Default.Business,null);Spacer(Modifier.width(8.dp));Text(w("Generate two-sided PDF","دو طرفہ PDF بنائیں"))}
    OutlinedButton(onClick={
      if(name.isBlank()||phone.isBlank()) Toast.makeText(context,w("Business name and contact are required","کاروبار کا نام اور رابطہ ضروری ہیں"),Toast.LENGTH_LONG).show()
      else StudioRenderer.shareBusinessCard(context,name,owner,phone,address,tagline,email,website,logo,photo,urdu,cardDesignId,asPng=true,backgroundStyle=cardBackgroundStyle)
    },modifier=Modifier.fillMaxWidth().height(50.dp)){Text(w("Export front + back as PNG images","سامنے اور پیچھے کی PNG تصاویر بنائیں"))}
  }
}

internal object StudioDocumentBrandingSpec {
  const val HEADER_TEXT_LEFT = 70
  const val HEADER_TEXT_WIDTH = 850
  const val LOGO_LEFT = 960
  const val LOGO_TOP = 55
  const val LOGO_WIDTH = 170
  const val LOGO_HEIGHT = 170
  const val CUSTOMER_CARD_HEIGHT = 145
  fun headerTextRight() = HEADER_TEXT_LEFT + HEADER_TEXT_WIDTH
  fun logoRight() = LOGO_LEFT + LOGO_WIDTH
  fun headerTextClearsLogo() = headerTextRight() < LOGO_LEFT
}

internal object StudioDocumentTableSpec {
  const val NUMBER_WIDTH = 52
  const val DESCRIPTION_WIDTH = 408
  const val QUANTITY_WIDTH = 130
  const val RATE_WIDTH = 220
  const val TOTAL_WIDTH = 250
  const val CONTENT_WIDTH = 1060
  fun columnWidthsSum() = NUMBER_WIDTH + DESCRIPTION_WIDTH + QUANTITY_WIDTH + RATE_WIDTH + TOTAL_WIDTH
}

internal object StudioDocumentPdfSpec {
  const val PAGE_WIDTH_POINTS = 595
  const val PAGE_HEIGHT_POINTS = 842

  fun sourcePageHeight(bitmapWidth: Int): Int {
    require(bitmapWidth > 0)
    return kotlin.math.ceil(PAGE_HEIGHT_POINTS.toDouble() * bitmapWidth / PAGE_WIDTH_POINTS).toInt()
  }

  fun pageRanges(bitmapWidth: Int, contentHeight: Int, safeBreaks: List<Int>): List<Pair<Int, Int>> {
    require(contentHeight > 0)
    val maxHeight = sourcePageHeight(bitmapWidth)
    val totalHeight = contentHeight
    val ranges = mutableListOf<Pair<Int, Int>>()
    var top = 0
    while (top < totalHeight) {
      val hardBottom = minOf(totalHeight, top + maxHeight)
      val safeBottom = if (hardBottom == totalHeight) totalHeight
        else safeBreaks.filter { it > top && it <= hardBottom }.maxOrNull() ?: hardBottom
      ranges.add(top to safeBottom)
      top = safeBottom
    }
    return ranges
  }

  fun pageCount(bitmapWidth: Int, contentHeight: Int): Int =
    pageRanges(bitmapWidth, contentHeight, emptyList()).size
}

internal object LetterheadPageSpec {
  const val PDF_WIDTH_POINTS = 595
  const val PDF_HEIGHT_POINTS = 842
  const val BODY_MAX_LINES = 20
}

private object StudioRenderer {
  private fun layout(canvas:Canvas,text:String,paint:TextPaint,x:Float,y:Float,width:Int,rtl:Boolean,alignment:Layout.Alignment=Layout.Alignment.ALIGN_NORMAL,maxLines:Int=Int.MAX_VALUE):Int {
    val direction=if(rtl)android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL else android.text.TextDirectionHeuristics.LTR
    val builder=StaticLayout.Builder.obtain(text,0,text.length,paint,width).setAlignment(alignment).setTextDirection(direction).setIncludePad(true).setLineSpacing(6f,1.08f)
    if(maxLines<Int.MAX_VALUE) builder.setMaxLines(maxLines).setEllipsize(android.text.TextUtils.TruncateAt.END)
    val l=builder.build()
    canvas.save();canvas.translate(x,y);l.draw(canvas);canvas.restore();return l.height
  }
  private fun drawContained(canvas:Canvas,bitmap:Bitmap,bounds:RectF) {
    val scale=minOf(bounds.width()/bitmap.width.toFloat(),bounds.height()/bitmap.height.toFloat())
    val drawWidth=bitmap.width*scale
    val drawHeight=bitmap.height*scale
    val destination=RectF(bounds.centerX()-drawWidth/2f,bounds.centerY()-drawHeight/2f,bounds.centerX()+drawWidth/2f,bounds.centerY()+drawHeight/2f)
    canvas.drawBitmap(bitmap,null,destination,Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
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
  private fun sharePdf(context:Context,bmp:Bitmap,name:String,caption:String,pageWidth:Int=bmp.width,pageHeight:Int=bmp.height) {
    val pdf=PdfDocument()
    try {
      val page=pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth,pageHeight,1).create())
      page.canvas.drawBitmap(bmp,null,RectF(0f,0f,pageWidth.toFloat(),pageHeight.toFloat()),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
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
  private fun shareDocumentPdf(context:Context,bmp:Bitmap,name:String,caption:String,contentHeight:Int,safeBreaks:List<Int>) {
    val pdf=PdfDocument()
    try {
      val contentBottom=contentHeight.coerceIn(1,bmp.height)
      val ranges=StudioDocumentPdfSpec.pageRanges(bmp.width,contentBottom,safeBreaks)
      val filter=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
      ranges.forEachIndexed { index, range ->
        val top=range.first
        val bottom=range.second
        val sliceHeight=bottom-top
        val page=pdf.startPage(PdfDocument.PageInfo.Builder(
          StudioDocumentPdfSpec.PAGE_WIDTH_POINTS,
          StudioDocumentPdfSpec.PAGE_HEIGHT_POINTS,
          index+1
        ).create())
        val destinationHeight=StudioDocumentPdfSpec.PAGE_WIDTH_POINTS.toFloat()*sliceHeight/bmp.width
        page.canvas.drawBitmap(
          bmp,
          Rect(0,top,bmp.width,bottom),
          RectF(0f,0f,StudioDocumentPdfSpec.PAGE_WIDTH_POINTS.toFloat(),destinationHeight),
          filter
        )
        pdf.finishPage(page)
      }
      val dir=File(context.cacheDir,"business-studio").apply {mkdirs()}
      val file=File(dir,name+"_"+System.currentTimeMillis()+".pdf")
      file.outputStream().use {pdf.writeTo(it)}
      val uri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)
      val intent=Intent(Intent.ACTION_SEND).apply {
        type="application/pdf"
        putExtra(Intent.EXTRA_STREAM,uri)
        putExtra(Intent.EXTRA_TEXT,caption)
        clipData=android.content.ClipData.newUri(context.contentResolver,name,uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(Intent.createChooser(intent,"Share "+name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      Toast.makeText(context,"A4 PDF ready • "+ranges.size+" page(s)",Toast.LENGTH_SHORT).show()
    } finally {
      pdf.close()
      bmp.recycle()
    }
  }

    private fun drawDocumentArtwork(canvas:Canvas,width:Int,height:Int,theme:StudioTheme,style:String) {
    val stroke=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=theme.accent;alpha=72;this.style=Paint.Style.STROKE;strokeWidth=6f }
    val fill=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=theme.accent;alpha=30 }
    when(style) {
      "diagonal" -> { var x=-height.toFloat();while(x<width+height) { canvas.drawLine(x,0f,x+height,height.toFloat(),stroke);x+=108f } }
      "ornamental" -> { for(i in 0..4) { val inset=i*30f;canvas.drawArc(RectF(width-390f+inset,-210f+inset,width+30f-inset,210f-inset),35f,285f,false,stroke) } }
      "clean" -> { canvas.drawRect(0f,0f,width.toFloat(),12f,fill);canvas.drawRect(0f,height-12f,width.toFloat(),height.toFloat(),fill) }
      else -> {
        for(row in 0..3) for(col in 0..12) { val x=col*100f+30f;val y=row*82f+22f;if((row+col)%2==0)canvas.drawCircle(x,y,7f,fill) }
        val path=android.graphics.Path().apply { moveTo(width*.78f,0f);lineTo(width.toFloat(),0f);lineTo(width.toFloat(),height*.58f);close() }
        canvas.drawPath(path,fill)
      }
    }
  }

private fun shareLetterhead(context:Context,shop:String,shopPhone:String,shopAddress:String,number:String,body:String,urdu:Boolean,theme:StudioTheme,logoUri:String,customFooter:String="",layoutStyle:String="editorial",artworkStyle:String="geometric") {
    // A4 portrait canvas at 150 dpi. Keep the page grid independent from the
    // preview card so the exported PDF is a proper stationery page.
    val width=1240
    val height=1754
    val margin=84f
    val bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
    val c=Canvas(bmp)
    c.drawColor(AColor.WHITE)

    val accent=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=theme.accent;strokeWidth=5f }
    val primary=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=theme.start }
    val pale=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xFFF5F7F8.toInt() }
    val header=Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader=LinearGradient(0f,0f,width.toFloat(),330f,intArrayOf(theme.start,theme.end),null,Shader.TileMode.CLAMP)
    }

    // Each selected style changes the actual stationery composition.
    when(layoutStyle) {
      "minimal" -> {
        c.drawRect(0f,0f,width.toFloat(),18f,accent)
        c.drawRect(margin,72f,width-margin,78f,accent)
      }
      "split" -> {
        c.drawRect(0f,0f,390f,360f,primary)
        c.drawRect(390f,0f,width.toFloat(),360f,header)
        c.drawRect(0f,350f,width.toFloat(),360f,accent)
      }
      "classic" -> {
        c.drawRect(0f,0f,width.toFloat(),330f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xFFF8F7F2.toInt()})
        c.drawRect(margin,58f,width-margin,65f,primary)
        c.drawRect(margin,315f,width-margin,322f,accent)
      }
      "bold" -> {
        c.drawRect(0f,0f,width.toFloat(),360f,header)
        c.drawRect(0f,0f,26f,360f,accent)
      }
      "luxury" -> {
        c.drawRect(0f,0f,width.toFloat(),360f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xFF151923.toInt()})
        c.drawRect(margin,42f,width-margin,48f,accent)
        c.drawRect(margin,340f,width-margin,346f,accent)
      }
      else -> {
        c.drawRect(0f,0f,width.toFloat(),350f,header)
        c.drawRect(0f,342f,width.toFloat(),354f,accent)
      }
    }

    drawDocumentArtwork(c,width,360,theme,artworkStyle)
    val darkHeader=layoutStyle=="minimal" || layoutStyle=="classic"
    val headerText=if(darkHeader)theme.start else AColor.WHITE
    val logo=image(context,logoUri.takeIf{it.isNotBlank()}?.let(Uri::parse))
    val hasLogo=logo!=null
    val textX=if(hasLogo)286f else if(layoutStyle=="split")430f else margin
    val textWidth=(width-textX-margin).toInt().coerceAtLeast(300)

    if(logo!=null) {
      val logoBox=RectF(78f,92f,238f,252f)
      c.drawRoundRect(RectF(68f,82f,248f,262f),24f,24f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply{color=if(darkHeader)AColor.WHITE else 0x22FFFFFF})
      val scale=minOf(144f/logo.width,144f/logo.height)
      val w=logo.width*scale
      val h=logo.height*scale
      val dst=RectF(158f-w/2f,172f-h/2f,158f+w/2f,172f+h/2f)
      c.drawBitmap(logo,null,dst,Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      logo.recycle()
    }

    val businessPaint=paint(48f,headerText,true)
    val contactPaint=paint(25f,if(darkHeader)0xFF53616A.toInt() else 0xFFF0F4F5.toInt())
    val businessName=shop.ifBlank{if(urdu)"آپ کا کاروبار" else "YOUR BUSINESS"}
    val nameHeight=layout(c,businessName,businessPaint,textX,104f,textWidth,urdu)
    val contact=listOf(shopPhone,shopAddress).filter{it.isNotBlank()}.joinToString("   •   ")
    if(contact.isNotBlank()) {
      val contactY=(104f+nameHeight+24f).coerceAtLeast(205f)
      layout(c,contact,contactPaint,textX,contactY,textWidth,urdu)
    }
    if(layoutStyle=="minimal" || layoutStyle=="classic") {
      c.drawLine(margin,386f,width-margin,386f,accent)
    }

    // Reference/date metadata is deliberately small and separated from the
    // correspondence area; the document title no longer wastes the page.
    val metaPaint=paint(23f,0xFF78838A.toInt())
    val meta=(if(urdu)"حوالہ نمبر: " else "Ref: ")+number+"     "+SimpleDateFormat("dd MMM yyyy",Locale.US).apply{timeZone=TimeZone.getTimeZone("Asia/Karachi")}.format(Date())
    layout(c,meta,metaPaint,margin,414f,width-(margin*2).toInt(),urdu)
    c.drawLine(margin,472f,width-margin,472f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xFFE1E6E9.toInt();strokeWidth=2f})

    val bodyTop=520f
    val footerTop=1600f
    if(body.isNotBlank()) {
      // Measure first, then reduce the font only when needed to keep the
      // complete message inside the printable A4 writing area.
      var bodySize=35f
      var bodyPaint=paint(bodySize,0xFF28343A.toInt())
      var measured=StaticLayout.Builder.obtain(body.trim(),0,body.trim().length,bodyPaint,(width-(margin*2).toInt()))
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setTextDirection(if(urdu)android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL else android.text.TextDirectionHeuristics.LTR)
        .setIncludePad(true).setLineSpacing(8f,1.12f)
        .setMaxLines(LetterheadPageSpec.BODY_MAX_LINES)
        .setEllipsize(android.text.TextUtils.TruncateAt.END).build()
      while(measured.height>footerTop.toInt()-bodyTop.toInt()-70 && bodySize>22f) {
        bodySize-=2f
        bodyPaint=paint(bodySize,0xFF28343A.toInt())
        measured=StaticLayout.Builder.obtain(body.trim(),0,body.trim().length,bodyPaint,(width-(margin*2).toInt()))
          .setAlignment(Layout.Alignment.ALIGN_NORMAL)
          .setTextDirection(if(urdu)android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL else android.text.TextDirectionHeuristics.LTR)
          .setIncludePad(true).setLineSpacing(6f,1.08f)
          .setMaxLines(LetterheadPageSpec.BODY_MAX_LINES)
          .setEllipsize(android.text.TextUtils.TruncateAt.END).build()
      }
      c.save()
      c.clipRect(margin,bodyTop,width-margin,footerTop-70f)
      c.translate(margin,bodyTop)
      measured.draw(c)
      c.restore()
    } else {
      // A reusable blank letterhead has a generous writing area and subtle
      // guides, not an empty page with a large artificial title.
      val guide=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xFFEFF2F3.toInt();strokeWidth=2f}
      var y=650f
      while(y<footerTop-90f) { c.drawLine(margin,y,width-margin,y,guide);y+=142f }
      val hint=paint(22f,0xFFB1BAC0.toInt())
      layout(c,if(urdu)"یہاں اپنا خط یا پیغام لکھیں" else "Write your letter or message here",hint,margin,bodyTop,width-(margin*2).toInt(),urdu)
    }

    // Footer is pinned to the same baseline on every design, with enough
    // contrast and padding for print and WhatsApp sharing.
    c.drawRect(0f,footerTop,width.toFloat(),height.toFloat(),pale)
    c.drawRect(0f,footerTop,width.toFloat(),footerTop+7f,accent)
    val footerLine=listOf(customFooter,shopPhone,shopAddress).filter{it.isNotBlank()}.joinToString("   •   ")
      .ifBlank{if(urdu)"آپ کے اعتماد کا شکریہ" else "Thank you for your trust"}
    val footerPaint=paint(22f,0xFF56636B.toInt())
    layout(c,footerLine,footerPaint,margin,footerTop+52f,width-(margin*2).toInt(),urdu)
    sharePdf(context,bmp,"Business_LETTERHEAD",shop+" • "+number,LetterheadPageSpec.PDF_WIDTH_POINTS,LetterheadPageSpec.PDF_HEIGHT_POINTS)
  }
  fun shareDocument(context:Context,shop:String,shopPhone:String,shopAddress:String,kind:String,number:String,customer:String,customerPhone:String,customerAddress:String,lines:List<StudioLine>,advance:Double,note:String,currency:String,urdu:Boolean,themeId:String,discountAmount:Double,taxRatePercent:Double,validityDays:String,terms:String,themeOverride:StudioTheme?=null,logoUri:String="",billPaymentStatus:String="UNPAID",billDueDate:String="",letterheadFooter:String="",layoutStyle:String="editorial",artworkStyle:String="geometric") {
    val theme=themeOverride ?: StudioThemes.get(themeId)
    if(kind=="LETTERHEAD"){shareLetterhead(context,shop,shopPhone,shopAddress,number,note,urdu,theme,logoUri,letterheadFooter,layoutStyle,artworkStyle);return}
    val totals=StudioDocumentMath.calculate(lines,discountAmount,taxRatePercent);val total=totals.grandTotal;val due=StudioMath.due(total,advance);val width=1200;val height=1450+lines.size*150
    val bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);val c=Canvas(bmp);c.drawColor(AColor.WHITE)
    val header=Paint(Paint.ANTI_ALIAS_FLAG).apply {shader=LinearGradient(0f,0f,width.toFloat(),280f,intArrayOf(theme.start,theme.end),null,Shader.TileMode.CLAMP)}
    val white=paint(48f,AColor.WHITE,true);val brand=paint(34f,AColor.WHITE,true);val text=paint(29f,AColor.rgb(35,45,50));val muted=paint(24f,AColor.rgb(100,112,118));val bold=paint(30f,theme.accent,true)
    val title=when(kind){"QUOTATION"->if(urdu)"قیمت نامہ / QUOTATION" else "QUOTATION";"BILL"->if(urdu)"بل / BILL" else "BILL";"LETTERHEAD"->if(urdu)"لیٹر ہیڈ / LETTERHEAD" else "LETTERHEAD";else->if(urdu)"انوائس / INVOICE" else "INVOICE"}
    when(layoutStyle) {
      "minimal" -> {
        c.drawRect(0f,0f,width.toFloat(),290f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.WHITE})
        c.drawRect(70f,38f,width-70f,45f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent})
        layout(c,shop,paint(42f,theme.start,true),70f,68f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)
        layout(c,shopPhone+"   "+shopAddress,muted,70f,125f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=2)
        layout(c,title,paint(48f,theme.start,true),70f,205f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)
      }
      "split" -> {
        c.drawRect(0f,0f,width.toFloat(),290f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.WHITE})
        c.drawRect(0f,0f,340f,290f,header)
        layout(c,shop,white,42f,55f,260,urdu,maxLines=2)
        layout(c,shopPhone,brand,42f,135f,260,urdu,maxLines=1)
        layout(c,title,paint(43f,theme.start,true),390f,112f,500,urdu,maxLines=1)
        layout(c,shopAddress,muted,390f,190f,500,urdu,maxLines=2)
      }
      "classic" -> {
        c.drawRect(0f,0f,width.toFloat(),290f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.start})
        c.drawLine(70f,175f,width-70f,175f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent;strokeWidth=4f})
        layout(c,shop,white,70f,48f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)
        layout(c,shopPhone+"   "+shopAddress,brand,70f,112f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=2)
        layout(c,title,white,70f,205f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)
      }
      "luxury" -> {
        c.drawRect(0f,0f,width.toFloat(),290f,header)
        c.drawLine(70f,34f,width-70f,34f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent;strokeWidth=4f})
        c.drawLine(70f,270f,width-70f,270f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent;strokeWidth=4f})
        layout(c,"✦  "+shop+"  ✦",white,70f,55f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)
        layout(c,shopPhone+"   "+shopAddress,brand,70f,125f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=2)
        layout(c,title,paint(48f,theme.accent,true),70f,205f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)
      }
      "bold" -> {
        c.drawRect(0f,0f,width.toFloat(),290f,header)
        c.drawRect(0f,0f,24f,290f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent})
        layout(c,shop,white,70f,42f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)
        layout(c,title,paint(56f,AColor.WHITE,true),70f,120f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)
        layout(c,shopPhone+"   "+shopAddress,brand,70f,218f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=2)
      }
      else -> {
        c.drawRect(0f,0f,width.toFloat(),290f,header)
        layout(c,shop,white,70f,55f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)
        layout(c,shopPhone+"   "+shopAddress,brand,70f,125f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=2)
        layout(c,title,white,70f,205f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)
      }
    }
    drawDocumentArtwork(c,width,290,theme,artworkStyle)
    val documentLogo=image(context,logoUri.takeIf{it.isNotBlank()}?.let(Uri::parse))
    if(documentLogo!=null) {
      val left=StudioDocumentBrandingSpec.LOGO_LEFT.toFloat()
      val top=StudioDocumentBrandingSpec.LOGO_TOP.toFloat()
      val right=(StudioDocumentBrandingSpec.LOGO_LEFT+StudioDocumentBrandingSpec.LOGO_WIDTH).toFloat()
      val bottom=(StudioDocumentBrandingSpec.LOGO_TOP+StudioDocumentBrandingSpec.LOGO_HEIGHT).toFloat()
      val frame=RectF(left,top,right,bottom)
      c.drawRoundRect(frame,18f,18f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.WHITE})
      c.drawRoundRect(frame,18f,18f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xFFE1E6E9.toInt();style=Paint.Style.STROKE;strokeWidth=2f})
      drawContained(c,documentLogo,RectF(left+12f,top+12f,right-12f,bottom-12f))
      documentLogo.recycle()
    }
    var y=340f
    val pageBreaks=mutableListOf<Int>()
    layout(c,(if(urdu)"نمبر: " else "No: ")+number+"     "+SimpleDateFormat("dd MMM yyyy • hh:mm a",Locale.US).apply{timeZone=TimeZone.getTimeZone("Asia/Karachi")}.format(Date()),muted,70f,y,width-140,urdu);y+=70
    if(kind!="LETTERHEAD") {
      val cardTop=y
      val cardBottom=cardTop+StudioDocumentBrandingSpec.CUSTOMER_CARD_HEIGHT
      c.drawRoundRect(RectF(70f,cardTop,width-70f,cardBottom),16f,16f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xFFF4F7F8.toInt()})
      layout(c,if(urdu)"گاہک کی تفصیل" else "BILL TO",muted,90f,cardTop+12f,260,urdu,maxLines=1)
      layout(c,customer.ifBlank{if(urdu)"واک اِن گاہک" else "Walk-in customer"},text,90f,cardTop+43f,width-180,urdu,maxLines=1)
      val contactLine=listOf(customerPhone,customerAddress).filter{it.isNotBlank()}.joinToString("   •   ")
      if(contactLine.isNotBlank()) layout(c,contactLine,muted,90f,cardTop+86f,width-180,urdu,maxLines=1)
      y=cardBottom+24f
    }
    pageBreaks.add(y.toInt())
    val line=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.rgb(220,228,230);strokeWidth=2f}
    c.drawLine(70f,y,width-70f,y,line);y+=24
    if(kind=="LETTERHEAD") layout(c,note,text,70f,y,width-140,urdu) else {
    val tableLeft=70f
    val tableRight=width-70f
    val numberX=tableLeft
    val descriptionX=numberX+StudioDocumentTableSpec.NUMBER_WIDTH
    val quantityX=descriptionX+StudioDocumentTableSpec.DESCRIPTION_WIDTH
    val rateX=quantityX+StudioDocumentTableSpec.QUANTITY_WIDTH
    val totalX=rateX+StudioDocumentTableSpec.RATE_WIDTH
    val headerFill=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.start}
    c.drawRoundRect(RectF(tableLeft,y,tableRight,y+66f),12f,12f,headerFill)
    val headerText=paint(23f,AColor.WHITE,true)
    layout(c,"#",headerText,numberX+8f,y+17f,StudioDocumentTableSpec.NUMBER_WIDTH-16,urdu)
    layout(c,if(urdu)"تفصیل" else "Description",headerText,descriptionX+8f,y+17f,StudioDocumentTableSpec.DESCRIPTION_WIDTH-16,urdu)
    layout(c,if(urdu)"تعداد" else "Qty",headerText,quantityX+6f,y+17f,StudioDocumentTableSpec.QUANTITY_WIDTH-12,urdu,Layout.Alignment.ALIGN_OPPOSITE)
    layout(c,if(urdu)"فی قیمت" else "Unit price",headerText,rateX+6f,y+17f,StudioDocumentTableSpec.RATE_WIDTH-12,urdu,Layout.Alignment.ALIGN_OPPOSITE)
    layout(c,if(urdu)"کل قیمت" else "Total",headerText,totalX+6f,y+17f,StudioDocumentTableSpec.TOTAL_WIDTH-12,urdu,Layout.Alignment.ALIGN_OPPOSITE)
    y+=84f
    pageBreaks.add(y.toInt())
    lines.forEachIndexed { i,item ->
      val qty=item.quantity.toDoubleOrNull()?.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
      val rate=item.rate.toDoubleOrNull()?.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
      val safeLineTotal=(qty*rate).takeIf { it.isFinite() } ?: 0.0
      val numberHeight=layout(c,(i+1).toString(),text,numberX+8f,y,StudioDocumentTableSpec.NUMBER_WIDTH-16,urdu)
      val descriptionHeight=layout(c,item.description,text,descriptionX+8f,y,StudioDocumentTableSpec.DESCRIPTION_WIDTH-16,urdu)
      val quantityHeight=layout(c,qty.toString(),muted,quantityX+6f,y,StudioDocumentTableSpec.QUANTITY_WIDTH-12,urdu,Layout.Alignment.ALIGN_OPPOSITE)
      val rateHeight=layout(c,studioMoney(rate,currency),muted,rateX+6f,y,StudioDocumentTableSpec.RATE_WIDTH-12,urdu,Layout.Alignment.ALIGN_OPPOSITE)
      val totalHeight=layout(c,studioMoney(safeLineTotal,currency),bold,totalX+6f,y,StudioDocumentTableSpec.TOTAL_WIDTH-12,urdu,Layout.Alignment.ALIGN_OPPOSITE)
      val rowHeight=maxOf(54,numberHeight,descriptionHeight,quantityHeight,rateHeight,totalHeight)
      y+=rowHeight+22
      c.drawLine(tableLeft,y-12f,tableRight,y-12f,line)
      pageBreaks.add(y.toInt())
    }
    if(note.isNotBlank()&&kind!="LETTERHEAD"){val noteHeight=layout(c,note,muted,70f,y,width-140,urdu);y+=maxOf(65,noteHeight);pageBreaks.add(y.toInt())}
    if(kind!="LETTERHEAD") {
      y+=20
      layout(c,(if(urdu)"ذیلی کل: " else "Subtotal: ")+studioMoney(totals.subtotal,currency),text,70f,y,width-140,urdu);y+=52
      layout(c,(if(urdu)"رعایت: " else "Discount: ")+studioMoney(totals.discount,currency),text,70f,y,width-140,urdu);y+=52
      layout(c,(if(urdu)"ٹیکس: " else "Tax: ")+studioMoney(totals.tax,currency),text,70f,y,width-140,urdu);y+=52
      if(kind=="QUOTATION") { layout(c,(if(urdu)"مدت: " else "Valid for: ")+validityDays+(if(urdu)" دن" else " days"),muted,70f,y,width-140,urdu);y+=48;val termsHeight=layout(c,terms,muted,70f,y,width-140,urdu);y+=maxOf(85,termsHeight);pageBreaks.add(y.toInt()) }
      layout(c,(if(urdu)"کل بل: " else "Grand total: ")+studioMoney(total,currency),bold,70f,y,width-140,urdu);y+=60
      layout(c,(if(urdu)"ایڈوانس: " else "Advance: ")+studioMoney(advance,currency),text,70f,y,width-140,urdu);y+=60
      layout(c,(if(urdu)"بقایا / بیلنس: " else "Due / balance: ")+studioMoney(due,currency),bold,70f,y,width-140,urdu);y+=58
      if(kind=="BILL") {
        val statusLabel=when(billPaymentStatus){"PAID"->if(urdu)"ادا شدہ" else "PAID";"PARTIAL"->if(urdu)"جزوی ادا" else "PARTIALLY PAID";else->if(urdu)"غیر ادا شدہ" else "UNPAID"}
        layout(c,(if(urdu)"ادائیگی کی حالت: " else "Payment status: ")+statusLabel,bold,70f,y,width-140,urdu);y+=52
        if(billDueDate.isNotBlank()) layout(c,(if(urdu)"آخری تاریخ: " else "Due date: ")+billDueDate,muted,70f,y,width-140,urdu)
      }
    }
    }
    shareDocumentPdf(context,bmp,"Business_"+kind,shop+" • "+number,(y+100f).toInt().coerceIn(1,height),pageBreaks)
  }

  private fun drawCardArtwork(canvas:Canvas,width:Int,height:Int,theme:StudioTheme,backgroundStyle:String) {
    val accent=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=theme.accent;style=Paint.Style.STROKE;strokeWidth=7f;alpha=150 }
    val fill=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=theme.accent;alpha=42 }
    when(backgroundStyle) {
      "diagonal" -> {
        var x=-height.toFloat()
        while(x<width+height) { canvas.drawLine(x,0f,x+height.toFloat(),height.toFloat(),accent);x+=82f }
      }
      "ornamental" -> {
        for(i in 0..5) {
          val inset=i*34f
          canvas.drawArc(RectF(width-430f+inset,-250f+inset,width+70f-inset,250f-inset),30f,300f,false,accent)
          canvas.drawCircle(width-155f,130f,18f+i*20f,accent)
        }
      }
      "clean" -> {
        canvas.drawRect(0f,0f,width.toFloat(),18f,fill)
        canvas.drawRect(0f,height-18f,width.toFloat(),height.toFloat(),fill)
      }
      else -> {
        for(row in 0..9) for(col in 0..16) {
          val x=col*104f+30f
          val y=row*100f+20f
          canvas.drawCircle(x,y,5f,fill)
          if((row+col)%3==0) canvas.drawCircle(x,y,18f,accent)
        }
        val path=android.graphics.Path().apply { moveTo(width*.68f,0f);lineTo(width.toFloat(),0f);lineTo(width.toFloat(),height*.42f);close() }
        canvas.drawPath(path,fill)
      }
    }
  }
  fun shareBusinessCard(context:Context,name:String,owner:String,phone:String,address:String,tagline:String,email:String,website:String,logoUri:Uri?,photoUri:Uri?,urdu:Boolean,themeId:String,asPng:Boolean=false,themeOverride:StudioTheme?=null,backgroundStyle:String="geometric") {
    val theme=themeOverride ?: StudioThemes.get(themeId)
    val width=1600;val height=900;val bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);val c=Canvas(bmp)
    val bg=Paint(Paint.ANTI_ALIAS_FLAG).apply{shader=LinearGradient(0f,0f,width.toFloat(),height.toFloat(),intArrayOf(theme.start,theme.end),null,Shader.TileMode.CLAMP)}
    c.drawRect(0f,0f,width.toFloat(),height.toFloat(),bg)
    val panel=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.WHITE};c.drawRoundRect(RectF(40f,40f,width-40f,height-40f),44f,44f,panel)
    c.save();c.clipPath(android.graphics.Path().apply{addRoundRect(RectF(40f,40f,width-40f,height-40f),44f,44f,android.graphics.Path.Direction.CW)});drawCardArtwork(c,width,height,theme,backgroundStyle);c.restore()
    val accent=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent};c.drawRoundRect(RectF(40f,40f,570f,height-40f),44f,44f,accent);c.drawRect(520f,40f,570f,height-40f,accent)
    val photo=image(context,photoUri);if(photo!=null){c.drawBitmap(photo,null,RectF(95f,145f,515f,700f),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG));photo.recycle()}
    val logo=image(context,logoUri);if(logo!=null){c.drawBitmap(logo,null,RectF(650f,110f,810f,270f),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG));logo.recycle()}
    val white=paint(48f,AColor.WHITE,true);val dark=paint(58f,theme.accent,true);val mid=paint(32f,AColor.rgb(60,78,83));val small=paint(28f,AColor.rgb(90,105,110))
    layout(c,if(owner.isBlank())name else owner,white,90f,760f,430,urdu)
    layout(c,name,dark,860f,150f,650,urdu);layout(c,tagline,mid,860f,260f,650,urdu)
    // Contact details use visible pictogram labels, not plain unstructured text.
    var y=380f
    listOf("☎" to phone,"⌖" to address,"✉" to email,"↗" to website).filter{it.second.isNotBlank()}.forEach { (glyph,value)->
      val iconPaint=paint(34f,theme.accent,true)
      layout(c,glyph,iconPaint,860f,y,52,urdu)
      layout(c,value,small,930f,y+2f,570,urdu,maxLines=2)
      y+=92f
    }
    val divider=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.rgb(220,228,230);strokeWidth=2f}
    val back=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);val bc=Canvas(back)
    bc.drawRect(0f,0f,width.toFloat(),height.toFloat(),bg);bc.drawRoundRect(RectF(40f,40f,width-40f,height-40f),44f,44f,panel)
    bc.save();bc.clipPath(android.graphics.Path().apply{addRoundRect(RectF(40f,40f,width-40f,height-40f),44f,44f,android.graphics.Path.Direction.CW)});drawCardArtwork(bc,width,height,theme,backgroundStyle);bc.restore()
    bc.drawRoundRect(RectF(40f,40f,width-40f,170f),44f,44f,accent);bc.drawRect(40f,125f,width-40f,170f,accent)
    layout(bc,if(urdu)"رابطہ اور کاروباری معلومات" else "CONTACT & BUSINESS DETAILS",white,95f,75f,width-190,urdu)
    layout(bc,name,dark,BusinessCardExportSpec.DETAILS_LEFT.toFloat(),205f,BusinessCardExportSpec.DETAILS_WIDTH,urdu)
    var by=BusinessCardExportSpec.DETAILS_TOP.toFloat()
    BusinessCardCopySpec.contactRows(phone,address,email,website,tagline).forEach { (glyph,value) ->
      layout(bc,glyph,paint(34f,theme.accent,true),BusinessCardExportSpec.DETAILS_LEFT.toFloat(),by-2f,48,urdu)
      val rowHeight=layout(bc,value,mid,(BusinessCardExportSpec.DETAILS_LEFT+58).toFloat(),by,BusinessCardExportSpec.DETAILS_WIDTH-58,urdu,maxLines=2)
      by+=maxOf(68,rowHeight+26).toFloat()
      bc.drawLine(
        (BusinessCardExportSpec.DETAILS_LEFT+58).toFloat(),by-10f,
        BusinessCardExportSpec.detailsRight().toFloat(),by-10f,divider
      )
    }
    val qrPayload=StudioQrPayload.create(name,owner,phone,address,email,website)
    val qrBitmap=runCatching {
      val matrix=MultiFormatWriter().encode(qrPayload,BarcodeFormat.QR_CODE,280,280,mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,EncodeHintType.MARGIN to 1))
      Bitmap.createBitmap(280,280,Bitmap.Config.ARGB_8888).also { out -> for(x in 0 until 280)for(y in 0 until 280)out.setPixel(x,y,if(matrix[x,y])AColor.BLACK else AColor.WHITE) }
    }.getOrNull()
    if(qrBitmap!=null){
      val qrFrame=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.WHITE}
      val qrLeft=BusinessCardExportSpec.QR_LEFT.toFloat()
      val qrTop=BusinessCardExportSpec.QR_TOP.toFloat()
      val qrSize=BusinessCardExportSpec.QR_SIZE.toFloat()
      val qrFrameSize=BusinessCardExportSpec.QR_FRAME_SIZE.toFloat()
      bc.drawRoundRect(RectF(qrLeft,qrTop,qrLeft+qrFrameSize,qrTop+qrFrameSize+30f),18f,18f,qrFrame)
      bc.drawBitmap(qrBitmap,null,RectF(qrLeft+20f,qrTop+20f,qrLeft+20f+qrSize,qrTop+20f+qrSize),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      layout(bc,if(urdu)"رابطہ محفوظ کرنے کے لیے اسکین کریں" else "SCAN TO SAVE CONTACT",small,qrLeft,qrTop+qrFrameSize+45f,qrFrameSize.toInt(),urdu)
      qrBitmap.recycle()
    }
    if(asPng) {
      val dir=File(context.cacheDir,"business-studio").apply{mkdirs()}
      val stamp=System.currentTimeMillis()
      val frontFile=File(dir,"Business_Card_Front_$stamp.png")
      val backFile=File(dir,"Business_Card_Back_$stamp.png")
      try {
        frontFile.outputStream().use{check(bmp.compress(Bitmap.CompressFormat.PNG,100,it))}
        backFile.outputStream().use{check(back.compress(Bitmap.CompressFormat.PNG,100,it))}
        val frontUri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",frontFile)
        val backUri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",backFile)
        val intent=Intent(Intent.ACTION_SEND_MULTIPLE).apply {
          type="image/png";putParcelableArrayListExtra(Intent.EXTRA_STREAM,arrayListOf(frontUri,backUri))
          putExtra(Intent.EXTRA_TEXT,name+" • "+phone+" • Front and back PNG")
          clipData=android.content.ClipData.newUri(context.contentResolver,"Business Card Front",frontUri).apply{addItem(android.content.ClipData.Item(backUri))}
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent,"Share front and back PNG images").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        Toast.makeText(context,"Front and back PNG images are ready",Toast.LENGTH_SHORT).show()
      } finally {bmp.recycle();back.recycle()}
      return
    }
    val pdf=PdfDocument()
    try {
      listOf(bmp,back).forEachIndexed { index,card ->
        val page=pdf.startPage(PdfDocument.PageInfo.Builder(252,144,index+1).create())
        page.canvas.drawBitmap(card,null,RectF(0f,0f,252f,144f),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG));pdf.finishPage(page)
      }
      val dir=File(context.cacheDir,"business-studio").apply{mkdirs()};val file=File(dir,"Business_Card_Front_Back_"+System.currentTimeMillis()+".pdf")
      file.outputStream().use{pdf.writeTo(it)}
      val uri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",file)
      val intent=Intent(Intent.ACTION_SEND).apply{type="application/pdf";putExtra(Intent.EXTRA_STREAM,uri);putExtra(Intent.EXTRA_TEXT,name+" • "+phone+" • Front and back");clipData=android.content.ClipData.newUri(context.contentResolver,"Business Card",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)}
      context.startActivity(Intent.createChooser(intent,"Share two-sided business card").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      Toast.makeText(context,"Two-sided business card PDF is ready",Toast.LENGTH_SHORT).show()
    } finally {pdf.close();bmp.recycle();back.recycle()}
  }
}
