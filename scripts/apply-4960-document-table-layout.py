from pathlib import Path
import sys

root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s=p.read_text(encoding="utf-8")

spec="""internal object StudioDocumentTableSpec {
  const val NUMBER_WIDTH = 52
  const val DESCRIPTION_WIDTH = 408
  const val QUANTITY_WIDTH = 130
  const val RATE_WIDTH = 220
  const val TOTAL_WIDTH = 250
  const val CONTENT_WIDTH = 1060
  fun columnWidthsSum() = NUMBER_WIDTH + DESCRIPTION_WIDTH + QUANTITY_WIDTH + RATE_WIDTH + TOTAL_WIDTH
}

"""
if "internal object StudioDocumentTableSpec" not in s:
    s=s.replace("internal object StudioDocumentPdfSpec {",spec+"internal object StudioDocumentPdfSpec {",1)

old_sig='''  private fun layout(canvas:Canvas,text:String,paint:TextPaint,x:Float,y:Float,width:Int,rtl:Boolean):Int {
    val direction=if(rtl)android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL else android.text.TextDirectionHeuristics.LTR
    val l=StaticLayout.Builder.obtain(text,0,text.length,paint,width).setAlignment(Layout.Alignment.ALIGN_NORMAL).setTextDirection(direction).setIncludePad(true).setLineSpacing(6f,1.08f).build()'''
new_sig='''  private fun layout(canvas:Canvas,text:String,paint:TextPaint,x:Float,y:Float,width:Int,rtl:Boolean,alignment:Layout.Alignment=Layout.Alignment.ALIGN_NORMAL):Int {
    val direction=if(rtl)android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL else android.text.TextDirectionHeuristics.LTR
    val l=StaticLayout.Builder.obtain(text,0,text.length,paint,width).setAlignment(alignment).setTextDirection(direction).setIncludePad(true).setLineSpacing(6f,1.08f).build()'''
if old_sig in s:
    s=s.replace(old_sig,new_sig,1)
elif new_sig not in s:
    raise SystemExit("Renderer layout function signature not found")

start=s.index('    layout(c,if(urdu)"#    تفصیل')
end=s.index('    if(note.isNotBlank()',start)
table="""    val tableLeft=70f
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
      val qty=item.quantity.toDoubleOrNull()?:0.0
      val rate=item.rate.toDoubleOrNull()?:0.0
      val numberHeight=layout(c,(i+1).toString(),text,numberX+8f,y,StudioDocumentTableSpec.NUMBER_WIDTH-16,urdu)
      val descriptionHeight=layout(c,item.description,text,descriptionX+8f,y,StudioDocumentTableSpec.DESCRIPTION_WIDTH-16,urdu)
      val quantityHeight=layout(c,item.quantity,muted,quantityX+6f,y,StudioDocumentTableSpec.QUANTITY_WIDTH-12,urdu,Layout.Alignment.ALIGN_OPPOSITE)
      val rateHeight=layout(c,studioMoney(rate,currency),muted,rateX+6f,y,StudioDocumentTableSpec.RATE_WIDTH-12,urdu,Layout.Alignment.ALIGN_OPPOSITE)
      val totalHeight=layout(c,studioMoney(qty*rate,currency),bold,totalX+6f,y,StudioDocumentTableSpec.TOTAL_WIDTH-12,urdu,Layout.Alignment.ALIGN_OPPOSITE)
      val rowHeight=maxOf(54,numberHeight,descriptionHeight,quantityHeight,rateHeight,totalHeight)
      y+=rowHeight+22
      c.drawLine(tableLeft,y-12f,tableRight,y-12f,line)
      pageBreaks.add(y.toInt())
    }
"""
s=s[:start]+table+s[end:]

p.write_text(s,encoding="utf-8")

test=root/"app/src/test/java/com/example/ui/screens/StudioDocumentTableLayoutTest.kt"
test.parent.mkdir(parents=True,exist_ok=True)
test.write_text("""package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class StudioDocumentTableLayoutTest {
  @Test fun itemColumnsFitThePrintableA4ContentWidth() {
    assertEquals(1060, StudioDocumentTableSpec.CONTENT_WIDTH)
    assertEquals(StudioDocumentTableSpec.CONTENT_WIDTH, StudioDocumentTableSpec.columnWidthsSum())
  }
}
""",encoding="utf-8")
print("Replaced space-padded item text with measured five-column invoice/quotation/bill table.")
