from pathlib import Path
import sys

root = Path(sys.argv[1])
source_path = root / "app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
source = source_path.read_text(encoding="utf-8")

start = source.index("internal object StudioDocumentPdfSpec {")
end = source.index("internal object LetterheadPageSpec {", start)
spec = """internal object StudioDocumentPdfSpec {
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

"""
source = source[:start] + spec + source[end:]

helper_start = source.index("  private fun shareDocumentPdf(")
helper_end = source.index("  private fun shareLetterhead(", helper_start)
helper = """  private fun shareDocumentPdf(context:Context,bmp:Bitmap,name:String,caption:String,contentHeight:Int,safeBreaks:List<Int>) {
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

"""
source = source[:helper_start] + helper + source[helper_end:]

if "val pageBreaks=mutableListOf<Int>()" not in source:
    source = source.replace("    var y=340f\n", "    var y=340f\n    val pageBreaks=mutableListOf<Int>()\n", 1)
else:
    print("pageBreaks list already present")

source = source.replace(
    "    val line=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.rgb(220,228,230);strokeWidth=2f}",
    "    pageBreaks.add(y.toInt())\n    val line=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=AColor.rgb(220,228,230);strokeWidth=2f}",
    1
)

source = source.replace(
    "layout(c,if(urdu)\"#    تفصیل                       تعداد        فی قیمت         کل قیمت\" else \"#    Description                    Qty          Unit price       Total\",bold,70f,y,width-140,urdu);y+=58",
    "layout(c,if(urdu)\"#    تفصیل                       تعداد        فی قیمت         کل قیمت\" else \"#    Description                    Qty          Unit price       Total\",bold,70f,y,width-140,urdu);y+=58;pageBreaks.add(y.toInt())",
    1
)

old_rows = """      layout(c,(i+1).toString()+".  "+item.description,text,70f,y,width-140,urdu);y+=42
      layout(c,"       "+item.quantity+"                    "+studioMoney(rate,currency)+"             "+studioMoney(qty*rate,currency),muted,70f,y,width-140,urdu);y+=48
      c.drawLine(70f,y,width-70f,y,line);y+=18"""
new_rows = """      val descriptionHeight=layout(c,(i+1).toString()+".  "+item.description,text,70f,y,width-140,urdu)
      y+=maxOf(42,descriptionHeight)
      val detailHeight=layout(c,"       "+item.quantity+"                    "+studioMoney(rate,currency)+"             "+studioMoney(qty*rate,currency),muted,70f,y,width-140,urdu)
      y+=maxOf(48,detailHeight)
      c.drawLine(70f,y,width-70f,y,line);y+=18
      pageBreaks.add(y.toInt())"""
if old_rows not in source:
    if "val descriptionHeight=layout(c,(i+1).toString()" not in source:
        raise SystemExit("Could not locate item-row layout for safe pagination")
else:
    source = source.replace(old_rows,new_rows,1)

old_note='if(note.isNotBlank()&&kind!="LETTERHEAD"){layout(c,note,muted,70f,y,width-140,urdu);y+=65}'
new_note='if(note.isNotBlank()&&kind!="LETTERHEAD"){val noteHeight=layout(c,note,muted,70f,y,width-140,urdu);y+=maxOf(65,noteHeight);pageBreaks.add(y.toInt())}'
source = source.replace(old_note,new_note,1)

old_terms='if(kind=="QUOTATION") { layout(c,(if(urdu)"مدت: " else "Valid for: ")+validityDays+(if(urdu)" دن" else " days"),muted,70f,y,width-140,urdu);y+=48;layout(c,terms,muted,70f,y,width-140,urdu);y+=85 }'
new_terms='if(kind=="QUOTATION") { layout(c,(if(urdu)"مدت: " else "Valid for: ")+validityDays+(if(urdu)" دن" else " days"),muted,70f,y,width-140,urdu);y+=48;val termsHeight=layout(c,terms,muted,70f,y,width-140,urdu);y+=maxOf(85,termsHeight);pageBreaks.add(y.toInt()) }'
source = source.replace(old_terms,new_terms,1)

old_call='    shareDocumentPdf(context,bmp,"Business_"+kind,shop+" • "+number)'
new_call='    shareDocumentPdf(context,bmp,"Business_"+kind,shop+" • "+number,(y+100f).toInt().coerceIn(1,height),pageBreaks)'
if old_call in source:
    source=source.replace(old_call,new_call,1)
elif new_call not in source:
    raise SystemExit("Could not locate final document PDF call")

source_path.write_text(source,encoding="utf-8")

test_path = root / "app/src/test/java/com/example/ui/screens/StudioDocumentPdfGeometryTest.kt"
test_path.write_text("""package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioDocumentPdfGeometryTest {
  @Test fun documentPdfUsesPhysicalA4PortraitDimensions() {
    assertEquals(595, StudioDocumentPdfSpec.PAGE_WIDTH_POINTS)
    assertEquals(842, StudioDocumentPdfSpec.PAGE_HEIGHT_POINTS)
    val sourceHeight = StudioDocumentPdfSpec.sourcePageHeight(1200)
    val renderedRatio = 1200.0 / sourceHeight
    val a4Ratio = 595.0 / 842.0
    assertTrue(kotlin.math.abs(renderedRatio - a4Ratio) < 0.001)
  }

  @Test fun actualContentHeightPreventsBlankTrailingPages() {
    val ranges = StudioDocumentPdfSpec.pageRanges(1200, 1200, listOf(900))
    assertEquals(listOf(0 to 1200), ranges)
    assertEquals(1, StudioDocumentPdfSpec.pageCount(1200, 1200))
  }

  @Test fun paginationUsesSafeItemBoundariesWhenAvailable() {
    val ranges = StudioDocumentPdfSpec.pageRanges(1200, 3500, listOf(1400, 2600, 3400))
    assertEquals(listOf(0 to 1400, 1400 to 2600, 2600 to 3500), ranges)
    val maxHeight = StudioDocumentPdfSpec.sourcePageHeight(1200)
    assertTrue(ranges.all { it.second - it.first <= maxHeight })
  }

  @Test fun longDocumentsStillSplitWhenNoSafeBoundaryExists() {
    val pageHeight = StudioDocumentPdfSpec.sourcePageHeight(1200)
    val ranges = StudioDocumentPdfSpec.pageRanges(1200, pageHeight * 2 + 10, emptyList())
    assertEquals(3, ranges.size)
  }
}
""",encoding="utf-8")
print("Applied content-trimmed A4 pagination with row-safe page breaks and four geometry regression tests.")
