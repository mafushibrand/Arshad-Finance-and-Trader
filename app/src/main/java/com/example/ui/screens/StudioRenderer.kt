package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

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

internal object StudioRenderer {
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
  fun documentPages(bitmap: Bitmap, contentHeight: Int, safeBreaks: List<Int>): List<Bitmap> {
    val pageHeight = StudioDocumentPdfSpec.sourcePageHeight(bitmap.width)
    val filter = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    return try {
      StudioDocumentPdfSpec.pageRanges(bitmap.width, contentHeight, safeBreaks).map { (top, bottom) ->
        Bitmap.createBitmap(bitmap.width, pageHeight, Bitmap.Config.ARGB_8888).also { page ->
          Canvas(page).apply {
            drawColor(AColor.WHITE)
            drawBitmap(bitmap, Rect(0, top, bitmap.width, bottom), Rect(0, 0, bitmap.width, bottom - top), filter)
          }
        }
      }
    } finally {
      bitmap.recycle()
    }
  }

  fun writeExport(context: Context, pages: List<Bitmap>, name: String, png: Boolean, card: Boolean): ArrayList<Uri> {
    val dir = File(context.cacheDir, "business-studio").apply { mkdirs() }
    val exportName = name + "_" + java.util.UUID.randomUUID()
    val files = if (png) {
      pages.mapIndexed { index, bitmap ->
        File(dir, "${exportName}_${index + 1}.png").also { file ->
          file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        }
      }
    } else {
      val width = if (card) 252 else StudioDocumentPdfSpec.PAGE_WIDTH_POINTS
      val height = if (card) 144 else StudioDocumentPdfSpec.PAGE_HEIGHT_POINTS
      val pdf = PdfDocument()
      val file = File(dir, "$exportName.pdf")
      try {
        val filter = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        pages.forEachIndexed { index, bitmap ->
          val page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, index + 1).create())
          page.canvas.drawBitmap(bitmap, null, Rect(0, 0, width, height), filter)
          pdf.finishPage(page)
        }
        file.outputStream().use { pdf.writeTo(it) }
      } finally {
        pdf.close()
      }
      listOf(file)
    }
    return ArrayList(files.map { FileProvider.getUriForFile(context, context.packageName + ".fileprovider", it) })
  }

  fun shareExport(context: Context, uris: ArrayList<Uri>, png: Boolean, caption: String) {
    val intent = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
      type = if (png) "image/png" else "application/pdf"
      if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris.first())
      else putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
      putExtra(Intent.EXTRA_TEXT, caption)
      clipData = android.content.ClipData.newUri(context.contentResolver, caption, uris.first()).apply {
        uris.drop(1).forEach { addItem(android.content.ClipData.Item(it)) }
      }
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, null))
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

private fun renderLetterhead(context:Context,shop:String,shopPhone:String,shopAddress:String,number:String,body:String,urdu:Boolean,theme:StudioTheme,logoUri:String,customFooter:String="",layoutStyle:String="editorial",artworkStyle:String="geometric"): Bitmap {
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
    }

    // Footer is pinned to the same baseline on every design, with enough
    // contrast and padding for print and WhatsApp sharing.
    c.drawRect(0f,footerTop,width.toFloat(),height.toFloat(),pale)
    c.drawRect(0f,footerTop,width.toFloat(),footerTop+7f,accent)
    val footerLine=listOf(customFooter,shopPhone,shopAddress).filter{it.isNotBlank()}.joinToString("   •   ")

    val footerPaint=paint(22f,0xFF56636B.toInt())
    layout(c,footerLine,footerPaint,margin,footerTop+52f,width-(margin*2).toInt(),urdu)
    return bmp
  }
  fun renderDocument(context:Context,shop:String,shopPhone:String,shopAddress:String,kind:String,number:String,customer:String,customerPhone:String,customerAddress:String,lines:List<StudioLine>,advance:Double,note:String,currency:String,urdu:Boolean,themeId:String,discountAmount:Double,taxRatePercent:Double,validityDays:String,terms:String,themeOverride:StudioTheme?=null,logoUri:String="",billPaymentStatus:String="UNPAID",billDueDate:String="",letterheadFooter:String="",layoutStyle:String="editorial",artworkStyle:String="geometric"): List<Bitmap> {
    val theme=themeOverride ?: StudioThemes.get(themeId)
    if (kind == "LETTERHEAD") return listOf(renderLetterhead(context,shop,shopPhone,shopAddress,number,note,urdu,theme,logoUri,letterheadFooter,layoutStyle,artworkStyle))
    val totals=StudioDocumentMath.calculate(lines,discountAmount,taxRatePercent);val total=totals.grandTotal;val due=StudioMath.due(total,advance);val width=1200;val height=1600+lines.size*175+note.length*3+terms.length*3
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
      val descriptionHeight=layout(c,item.description,text,descriptionX+8f,y,StudioDocumentTableSpec.DESCRIPTION_WIDTH-16,urdu,maxLines=3)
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
        if(billDueDate.isNotBlank()) y+=layout(c,(if(urdu)"آخری تاریخ: " else "Due date: ")+billDueDate,muted,70f,y,width-140,urdu)
      }
    }
    }
    return documentPages(bmp, (y+100f).toInt().coerceIn(1,height), pageBreaks)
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
  fun renderBusinessCard(context:Context,name:String,owner:String,phone:String,address:String,tagline:String,email:String,website:String,logoUri:Uri?,photoUri:Uri?,urdu:Boolean,themeId:String,themeOverride:StudioTheme?=null,backgroundStyle:String="geometric"): List<Bitmap> {
    val theme=themeOverride ?: StudioThemes.get(themeId)
    val width=1600;val height=900;val bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);val c=Canvas(bmp)
    val bg=Paint(Paint.ANTI_ALIAS_FLAG).apply{shader=LinearGradient(0f,0f,width.toFloat(),height.toFloat(),intArrayOf(theme.start,theme.end),null,Shader.TileMode.CLAMP)}
    c.drawRect(0f,0f,width.toFloat(),height.toFloat(),bg)
    val panel=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.WHITE};c.drawRoundRect(RectF(40f,40f,width-40f,height-40f),44f,44f,panel)
    c.save();c.clipPath(android.graphics.Path().apply{addRoundRect(RectF(40f,40f,width-40f,height-40f),44f,44f,android.graphics.Path.Direction.CW)});drawCardArtwork(c,width,height,theme,backgroundStyle);c.restore()
    val accent=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=theme.accent};c.drawRoundRect(RectF(40f,40f,570f,height-40f),44f,44f,accent);c.drawRect(520f,40f,570f,height-40f,accent)
    val photo=image(context,photoUri)
    if (photo != null) { drawContained(c,photo,RectF(95f,145f,515f,700f)); photo.recycle() }
    val logo=image(context,logoUri)
    if (logo != null) { drawContained(c,logo,RectF(650f,110f,810f,270f)); logo.recycle() }
    val textLeft = if (logo == null) 650f else 860f
    val textWidth = (width - 80f - textLeft).toInt()
    val white=paint(48f,AColor.WHITE,true);val dark=paint(58f,theme.accent,true);val mid=paint(32f,AColor.rgb(60,78,83));val small=paint(28f,AColor.rgb(90,105,110))
    layout(c,if(owner.isBlank())name else owner,white,90f,740f,430,urdu,maxLines=2)
    val nameHeight = layout(c,name,dark,textLeft,110f,textWidth,urdu,maxLines=2)
    layout(c,tagline,mid,textLeft,125f+nameHeight,textWidth,urdu,maxLines=2)
    // Contact details use visible pictogram labels, not plain unstructured text.
    var y=380f
    listOf("☎" to phone,"⌖" to address,"✉" to email,"↗" to website).filter{it.second.isNotBlank()}.forEach { (glyph,value)->
      val iconPaint=paint(34f,theme.accent,true)
      layout(c,glyph,iconPaint,textLeft,y,52,urdu)
      layout(c,value,small,textLeft+70f,y+2f,textWidth-70,urdu,maxLines=2)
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
    return listOf(bmp, back)
  }
}
