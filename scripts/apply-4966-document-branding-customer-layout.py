from pathlib import Path
import sys

root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s=p.read_text(encoding="utf-8")

spec="""internal object StudioDocumentBrandingSpec {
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

"""
marker="internal object StudioDocumentTableSpec {"
if "internal object StudioDocumentBrandingSpec" not in s:
    if marker not in s: raise SystemExit("Document table spec marker missing")
    s=s.replace(marker,spec+marker,1)

old_layout="""  private fun layout(canvas:Canvas,text:String,paint:TextPaint,x:Float,y:Float,width:Int,rtl:Boolean,alignment:Layout.Alignment=Layout.Alignment.ALIGN_NORMAL):Int {
    val direction=if(rtl)android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL else android.text.TextDirectionHeuristics.LTR
    val l=StaticLayout.Builder.obtain(text,0,text.length,paint,width).setAlignment(alignment).setTextDirection(direction).setIncludePad(true).setLineSpacing(6f,1.08f).build()
    canvas.save();canvas.translate(x,y);l.draw(canvas);canvas.restore();return l.height
  }"""
new_layout="""  private fun layout(canvas:Canvas,text:String,paint:TextPaint,x:Float,y:Float,width:Int,rtl:Boolean,alignment:Layout.Alignment=Layout.Alignment.ALIGN_NORMAL,maxLines:Int=Int.MAX_VALUE):Int {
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
  }"""
if old_layout not in s: raise SystemExit("StudioRenderer layout helper missing")
s=s.replace(old_layout,new_layout,1)

# Use a reserved right-hand logo panel in every document header.
repls={
'layout(c,shop,paint(42f,theme.start,true),70f,68f,width-140,urdu)':'layout(c,shop,paint(42f,theme.start,true),70f,68f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)',
'layout(c,shopPhone+"   "+shopAddress,muted,70f,125f,width-140,urdu)':'layout(c,shopPhone+"   "+shopAddress,muted,70f,125f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=2)',
'layout(c,title,paint(48f,theme.start,true),70f,205f,width-140,urdu)':'layout(c,title,paint(48f,theme.start,true),70f,205f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)',
'layout(c,title,paint(43f,theme.start,true),390f,112f,width-440,urdu)':'layout(c,title,paint(43f,theme.start,true),390f,112f,500,urdu,maxLines=1)',
'layout(c,shopAddress,muted,390f,190f,width-440,urdu)':'layout(c,shopAddress,muted,390f,190f,500,urdu,maxLines=2)',
'layout(c,shop,white,70f,48f,width-140,urdu)':'layout(c,shop,white,70f,48f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)',
'layout(c,shopPhone+"   "+shopAddress,brand,70f,112f,width-140,urdu)':'layout(c,shopPhone+"   "+shopAddress,brand,70f,112f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=2)',
'layout(c,title,white,70f,205f,width-140,urdu)':'layout(c,title,white,70f,205f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)',
'layout(c,"✦  "+shop+"  ✦",white,70f,55f,width-140,urdu)':'layout(c,"✦  "+shop+"  ✦",white,70f,55f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)',
'layout(c,shopPhone+"   "+shopAddress,brand,70f,125f,width-140,urdu)':'layout(c,shopPhone+"   "+shopAddress,brand,70f,125f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=2)',
'layout(c,title,paint(48f,theme.accent,true),70f,205f,width-140,urdu)':'layout(c,title,paint(48f,theme.accent,true),70f,205f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)',
'layout(c,title,paint(56f,AColor.WHITE,true),70f,120f,width-140,urdu)':'layout(c,title,paint(56f,AColor.WHITE,true),70f,120f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)',
'layout(c,shopPhone+"   "+shopAddress,brand,70f,218f,width-140,urdu)':'layout(c,shopPhone+"   "+shopAddress,brand,70f,218f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=2)',
'layout(c,shop,white,70f,55f,width-140,urdu)':'layout(c,shop,white,70f,55f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)',
'layout(c,shopPhone+"   "+shopAddress,brand,70f,125f,width-140,urdu)':'layout(c,shopPhone+"   "+shopAddress,brand,70f,125f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=2)',
'layout(c,title,white,70f,205f,width-140,urdu)':'layout(c,title,white,70f,205f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)'
}
for old,new in repls.items():
    if old in s: s=s.replace(old,new)

# Keep the split panel and bold variant bounded as well.
s=s.replace("layout(c,shop,white,42f,55f,260,urdu)","layout(c,shop,white,42f,55f,260,urdu,maxLines=2)")
s=s.replace("layout(c,shopPhone,brand,42f,135f,260,urdu)","layout(c,shopPhone,brand,42f,135f,260,urdu,maxLines=1)")
s=s.replace("layout(c,shop,white,70f,42f,width-140,urdu)","layout(c,shop,white,70f,42f,StudioDocumentBrandingSpec.HEADER_TEXT_WIDTH,urdu,maxLines=1)")

needle="""    }
    var y=340f
    val pageBreaks=mutableListOf<Int>()"""
logo="""    }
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
    val pageBreaks=mutableListOf<Int>()"""
if needle not in s: raise SystemExit("Document header end marker missing")
s=s.replace(needle,logo,1)

old_customer="""    if(kind!="LETTERHEAD") { layout(c,(if(urdu)"گاہک: " else "Customer: ")+customer+"   "+customerPhone,text,70f,y,width-140,urdu);y+=55
      if(customerAddress.isNotBlank()){layout(c,customerAddress,muted,70f,y,width-140,urdu);y+=55} }
    pageBreaks.add(y.toInt())"""
new_customer="""    if(kind!="LETTERHEAD") {
      val cardTop=y
      val cardBottom=cardTop+StudioDocumentBrandingSpec.CUSTOMER_CARD_HEIGHT
      c.drawRoundRect(RectF(70f,cardTop,width-70f,cardBottom),16f,16f,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=0xFFF4F7F8.toInt()})
      layout(c,if(urdu)"گاہک کی تفصیل" else "BILL TO",muted,90f,cardTop+12f,260,urdu,maxLines=1)
      layout(c,customer.ifBlank{if(urdu)"واک اِن گاہک" else "Walk-in customer"},text,90f,cardTop+43f,width-180,urdu,maxLines=1)
      val contactLine=listOf(customerPhone,customerAddress).filter{it.isNotBlank()}.joinToString("   •   ")
      if(contactLine.isNotBlank()) layout(c,contactLine,muted,90f,cardTop+86f,width-180,urdu,maxLines=1)
      y=cardBottom+24f
    }
    pageBreaks.add(y.toInt())"""
if old_customer not in s: raise SystemExit("Document customer text block missing")
s=s.replace(old_customer,new_customer,1)

# Add logo to the live document preview, not only the Business Card preview.
needle_preview='''      if(kind=="BUSINESS_CARD") {'''
preview='''      if(kind!="BUSINESS_CARD" && logoUri.isNotBlank()) {
        AsyncImage(model=logoUri,contentDescription=if(urdu)"کاروباری لوگو" else "Business logo",modifier=Modifier.size(52.dp),contentScale=androidx.compose.ui.layout.ContentScale.Fit)
      }
      if(kind=="BUSINESS_CARD") {'''
if needle_preview not in s: raise SystemExit("Studio preview kind branch missing")
s=s.replace(needle_preview,preview,1)

p.write_text(s,encoding="utf-8")

test=root/"app/src/test/java/com/example/ui/screens/StudioDocumentBrandingTest.kt"
test.parent.mkdir(parents=True,exist_ok=True)
test.write_text("""package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioDocumentBrandingTest {
  @Test fun headerTextHasItsOwnSpaceBesideTheLogo() {
    assertEquals(920, StudioDocumentBrandingSpec.headerTextRight())
    assertEquals(1130, StudioDocumentBrandingSpec.logoRight())
    assertTrue(StudioDocumentBrandingSpec.headerTextClearsLogo())
  }

  @Test fun customerPanelHasAStablePrintFriendlyHeight() {
    assertEquals(145, StudioDocumentBrandingSpec.CUSTOMER_CARD_HEIGHT)
  }
}
""",encoding="utf-8")
print("Added brand-logo rendering, bounded customer information panel, and corresponding geometry tests to Invoice/Quotation/Bill previews and PDFs.")
