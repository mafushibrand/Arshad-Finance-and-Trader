package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.util.Locale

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
internal data class StudioReferenceStyle(
  val themeId: String,
  val layout: String,
  val artworkStyle: String,
  val primary: Int = 0,
  val accent: Int = 0,
  val letterheadLayout: String = "letter-watermark"
)
internal object StudioReferenceAnalyzer {
  fun analyze(bitmap:Bitmap):StudioReferenceStyle {
    if(bitmap.width<=0 || bitmap.height<=0) return StudioReferenceStyle("minimal","editorial","clean")
    val counts=mutableMapOf("royal" to 0,"emerald" to 0,"rose" to 0,"sunset" to 0,"midnight" to 0)
    var darkSamples=0
    var totalSamples=0
    val samples = mutableMapOf<String, Pair<Int, Int>>()
    var topInk = 0
    val footerRows = mutableMapOf<Int, Pair<Int, Int>>()
    var leftInk = 0
    var rightInk = 0
    val stepX=(bitmap.width/48).coerceAtLeast(1)
    val stepY=(bitmap.height/48).coerceAtLeast(1)
    val hsv=FloatArray(3)
    for(y in 0 until bitmap.height step stepY) for(x in 0 until bitmap.width step stepX) {
      val pixel=bitmap.getPixel(x,y)
      if(android.graphics.Color.alpha(pixel)<128) continue
      android.graphics.Color.colorToHSV(pixel,hsv)
      totalSamples++
      if(hsv[2]<0.32f) darkSamples++
      if (hsv[2] < 0.72f || hsv[1] > 0.30f) {
        if (y < bitmap.height * 0.25f) topInk++
        if (x < bitmap.width * 0.25f) leftInk++
        if (x > bitmap.width * 0.75f) rightInk++
      }
      if (y >= bitmap.height * .85f) {
        val (ink, samplesInRow) = footerRows[y] ?: (0 to 0)
        val blue = hsv[0] in 190f..260f && hsv[1] > .35f && hsv[2] < .85f
        footerRows[y] = (ink + if (blue) 1 else 0) to (samplesInRow + 1)
      }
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
      if (key != null) {
        counts[key] = counts.getValue(key) + 1
        val score = (hsv[1] * hsv[2] * 100).toInt()
        if (score > (samples[key]?.first ?: -1)) samples[key] = score to pixel
      }
    }
    val dominant=counts.maxByOrNull { it.value }?.takeIf { it.value>0 }?.key
      ?: if(totalSamples>0 && darkSamples*2>totalSamples) "midnight" else "minimal"
    val ratio=bitmap.width.toFloat()/bitmap.height.toFloat()
    val layout=when {
      leftInk > rightInk * 1.65f && leftInk > totalSamples / 14 -> "split"
      rightInk > leftInk * 1.65f && rightInk > totalSamples / 14 -> "right"
      topInk > totalSamples / 7 -> "bold"
      ratio >= 1.35f -> "split"
      darkSamples < totalSamples / 20 && samples.isEmpty() -> "minimal"
      else -> "classic"
    }
    val artwork=if(totalSamples>0 && darkSamples*2>totalSamples) "diagonal" else "clean"
    val hasBlueFooter = footerRows.values.count { (ink, count) -> ink > count * .52f } >= 2
    val letterhead = if (hasBlueFooter) "letter-blue-footer" else "letter-watermark"
    val color = samples[dominant]?.second
      ?: return StudioReferenceStyle(dominant, layout, artwork, 0xFF333333.toInt(), 0xFF666666.toInt())
    AColor.colorToHSV(color, hsv)
    hsv[2] = hsv[2].coerceAtMost(0.43f)
    val primary = AColor.HSVToColor(hsv)
    hsv[2] = 0.54f
    return StudioReferenceStyle(dominant, layout, artwork, primary, AColor.HSVToColor(hsv), letterhead)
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
internal fun studioMoney(v:Double,currency:String)=String.format(Locale.US,"%s %,.2f",currency,v)

internal data class StudioPdfReference(val uri: String, val pageCount: Int, val firstPage: Bitmap)

internal fun persistStudioSamplePdf(context: Context, uri: Uri): StudioPdfReference {
  val folder = File(context.filesDir, "studio-sample-pdfs").apply { mkdirs() }
  val target = File(folder, "reference-" + System.currentTimeMillis() + ".pdf")
  if (uri.scheme == "file") return readStudioSamplePdf(File(requireNotNull(uri.path)))
  try {
    val input = context.contentResolver.openInputStream(uri) ?: error("Unable to read selected PDF")
    input.use { source -> target.outputStream().use { sink -> source.copyTo(sink) } }
    return readStudioSamplePdf(target)
  } catch (failure: Exception) {
    target.delete()
    throw failure
  }
}

internal fun readStudioSamplePdf(target: File, pageIndex: Int = 0): StudioPdfReference {
  val descriptor = ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY)
  descriptor.use { fd ->
    PdfRenderer(fd).use { renderer ->
      require(renderer.pageCount > 0) { "The selected PDF has no pages" }
      renderer.openPage(pageIndex.coerceIn(0, renderer.pageCount - 1)).use { page ->
        val scale = 1800f / maxOf(page.width, page.height)
        val bitmap = Bitmap.createBitmap((page.width * scale).toInt().coerceAtLeast(1),(page.height * scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(AColor.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return StudioPdfReference(Uri.fromFile(target).toString(), renderer.pageCount, bitmap)
      }
    }
  }
}

internal fun persistStudioSampleImage(context:Context,uri:Uri):String {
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
