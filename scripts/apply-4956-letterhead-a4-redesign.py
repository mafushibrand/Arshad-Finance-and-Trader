from pathlib import Path
import sys

root = Path(sys.argv[1])
path = root / "app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
source = path.read_text(encoding="utf-8")
start = source.find("  private fun shareLetterhead(")
end = source.find("  fun shareDocument(", start)
if start < 0 or end < 0:
    raise SystemExit("Could not locate the Letterhead renderer boundaries; refusing unsafe patch.")

replacement = r'''  private fun shareLetterhead(context:Context,shop:String,shopPhone:String,shopAddress:String,number:String,body:String,urdu:Boolean,theme:StudioTheme,logoUri:String,customFooter:String="",layoutStyle:String="editorial") {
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
        .setIncludePad(true).setLineSpacing(8f,1.12f).build()
      while(measured.height>footerTop.toInt()-bodyTop.toInt()-70 && bodySize>22f) {
        bodySize-=2f
        bodyPaint=paint(bodySize,0xFF28343A.toInt())
        measured=StaticLayout.Builder.obtain(body.trim(),0,body.trim().length,bodyPaint,(width-(margin*2).toInt()))
          .setAlignment(Layout.Alignment.ALIGN_NORMAL)
          .setTextDirection(if(urdu)android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL else android.text.TextDirectionHeuristics.LTR)
          .setIncludePad(true).setLineSpacing(6f,1.08f).build()
      }
      layout(c,body.trim(),bodyPaint,margin,bodyTop.toInt(),width-(margin*2).toInt(),urdu)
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
    sharePdf(context,bmp,"Business_LETTERHEAD",shop+" • "+number)
  }
'''
source = source.substring(0, start) + replacement + source.substring(end)
path.write_text(source, encoding="utf-8")
print("Replaced Letterhead export with a structured A4 stationery renderer.")
