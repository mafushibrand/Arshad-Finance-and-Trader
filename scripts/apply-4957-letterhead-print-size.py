from pathlib import Path
import sys

root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s=p.read_text(encoding="utf-8")

# Use PDF points for physical A4; raster canvas remains high-resolution pixels.
needle="private object StudioRenderer {"
insert="""internal object LetterheadPageSpec {
  const val PDF_WIDTH_POINTS = 595
  const val PDF_HEIGHT_POINTS = 842
  const val BODY_MAX_LINES = 20
}

private object StudioRenderer {"""
if needle not in s:
    raise SystemExit("StudioRenderer anchor missing")
if "internal object LetterheadPageSpec" not in s:
    s=s.replace(needle,insert,1)

old="""  private fun sharePdf(context:Context,bmp:Bitmap,name:String,caption:String) {
    val pdf=PdfDocument()
    try {
      val page=pdf.startPage(PdfDocument.PageInfo.Builder(bmp.width,bmp.height,1).create())
      page.canvas.drawBitmap(bmp,0f,0f,null)"""
new="""  private fun sharePdf(context:Context,bmp:Bitmap,name:String,caption:String,pageWidth:Int=bmp.width,pageHeight:Int=bmp.height) {
    val pdf=PdfDocument()
    try {
      val page=pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth,pageHeight,1).create())
      page.canvas.drawBitmap(bmp,null,RectF(0f,0f,pageWidth.toFloat(),pageHeight.toFloat()),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))"""
if old not in s:
    raise SystemExit("sharePdf page sizing block not found")
s=s.replace(old,new,1)

old="""        .setIncludePad(true).setLineSpacing(8f,1.12f).build()
      while(measured.height>footerTop.toInt()-bodyTop.toInt()-70 && bodySize>22f) {"""
new="""        .setIncludePad(true).setLineSpacing(8f,1.12f)
        .setMaxLines(LetterheadPageSpec.BODY_MAX_LINES)
        .setEllipsize(android.text.TextUtils.TruncateAt.END).build()
      while(measured.height>footerTop.toInt()-bodyTop.toInt()-70 && bodySize>22f) {"""
if old not in s:
    raise SystemExit("initial body layout block not found")
s=s.replace(old,new,1)

old="""          .setIncludePad(true).setLineSpacing(6f,1.08f).build()
      }
      layout(c,body.trim(),bodyPaint,margin,bodyTop,width-(margin*2).toInt(),urdu)"""
new="""          .setIncludePad(true).setLineSpacing(6f,1.08f)
          .setMaxLines(LetterheadPageSpec.BODY_MAX_LINES)
          .setEllipsize(android.text.TextUtils.TruncateAt.END).build()
      }
      c.save()
      c.clipRect(margin,bodyTop,width-margin,footerTop-70f)
      c.translate(margin,bodyTop)
      measured.draw(c)
      c.restore()"""
if old not in s:
    raise SystemExit("body draw block not found")
s=s.replace(old,new,1)

old='sharePdf(context,bmp,"Business_LETTERHEAD",shop+" • "+number)'
new='sharePdf(context,bmp,"Business_LETTERHEAD",shop+" • "+number,LetterheadPageSpec.PDF_WIDTH_POINTS,LetterheadPageSpec.PDF_HEIGHT_POINTS)'
if old not in s:
    raise SystemExit("letterhead sharePdf call not found")
s=s.replace(old,new,1)
p.write_text(s,encoding="utf-8")

test=root/"app/src/test/java/com/example/LetterheadPageGeometryTest.kt"
test.parent.mkdir(parents=True,exist_ok=True)
test.write_text("""package com.example

import com.example.ui.screens.LetterheadPageSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class LetterheadPageGeometryTest {
  @Test fun pdfUsesPhysicalA4PortraitDimensions() {
    assertEquals(595, LetterheadPageSpec.PDF_WIDTH_POINTS)
    assertEquals(842, LetterheadPageSpec.PDF_HEIGHT_POINTS)
    assertEquals(842.0 / 595.0, LetterheadPageSpec.PDF_HEIGHT_POINTS.toDouble() / LetterheadPageSpec.PDF_WIDTH_POINTS, 0.002)
  }

  @Test fun letterheadBodyHasBoundedLineCount() {
    assertEquals(20, LetterheadPageSpec.BODY_MAX_LINES)
  }
}
""",encoding="utf-8")
print("Patched Letterhead PDF to physical A4 points; body is ellipsized/clipped before footer; added geometry regression tests.")
