from pathlib import Path
import sys

root = Path(sys.argv[1])
source_path = root / "app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
source = source_path.read_text(encoding="utf-8")

marker = "internal object StudioDocumentPdfSpec {"
if marker not in source:
    source = source.replace(
        "internal object LetterheadPageSpec {",
        """internal object StudioDocumentPdfSpec {
  const val PAGE_WIDTH_POINTS = 595
  const val PAGE_HEIGHT_POINTS = 842

  fun sourcePageHeight(bitmapWidth: Int): Int {
    require(bitmapWidth > 0)
    return kotlin.math.ceil(PAGE_HEIGHT_POINTS.toDouble() * bitmapWidth / PAGE_WIDTH_POINTS).toInt()
  }

  fun pageCount(bitmapWidth: Int, bitmapHeight: Int): Int {
    require(bitmapHeight > 0)
    return kotlin.math.ceil(bitmapHeight.toDouble() / sourcePageHeight(bitmapWidth)).toInt()
  }
}

internal object LetterheadPageSpec {""",
        1
    )

if "import android.graphics.Rect\n" not in source:
    source = source.replace("import android.graphics.RectF\n", "import android.graphics.Rect\nimport android.graphics.RectF\n", 1)

helper_marker = "  private fun shareLetterhead("
if "private fun shareDocumentPdf(" not in source:
    helper = """  private fun shareDocumentPdf(context:Context,bmp:Bitmap,name:String,caption:String) {
    val pdf=PdfDocument()
    try {
      val sourcePageHeight=StudioDocumentPdfSpec.sourcePageHeight(bmp.width)
      val pageCount=StudioDocumentPdfSpec.pageCount(bmp.width,bmp.height)
      val filter=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
      for(index in 0 until pageCount) {
        val top=index*sourcePageHeight
        val bottom=minOf(bmp.height,top+sourcePageHeight)
        val sliceHeight=bottom-top
        val page=pdf.startPage(PdfDocument.PageInfo.Builder(
          StudioDocumentPdfSpec.PAGE_WIDTH_POINTS,
          StudioDocumentPdfSpec.PAGE_HEIGHT_POINTS,
          index+1
        ).create())
        val destinationHeight=StudioDocumentPdfSpec.PAGE_HEIGHT_POINTS.toFloat()*sliceHeight/sourcePageHeight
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
      Toast.makeText(context,"A4 PDF ready • "+pageCount+" page(s)",Toast.LENGTH_SHORT).show()
    } finally {
      pdf.close()
      bmp.recycle()
    }
  }

"""
    if helper_marker not in source:
        raise SystemExit("Could not locate StudioRenderer insertion point")
    source=source.replace(helper_marker,helper+helper_marker,1)

old='sharePdf(context,bmp,"Business_"+kind,shop+" • "+number)'
new='shareDocumentPdf(context,bmp,"Business_"+kind,shop+" • "+number)'
if old in source:
    source=source.replace(old,new,1)
elif new not in source:
    raise SystemExit("Could not locate document PDF export call")

source_path.write_text(source,encoding="utf-8")
test_path=root/"app/src/test/java/com/example/ui/screens/StudioDocumentPdfGeometryTest.kt"
test_path.parent.mkdir(parents=True,exist_ok=True)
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

  @Test fun longDocumentsAreSplitAcrossA4PagesInsteadOfOneOversizedPage() {
    val width = 1200
    val pageHeight = StudioDocumentPdfSpec.sourcePageHeight(width)
    assertEquals(1, StudioDocumentPdfSpec.pageCount(width, pageHeight))
    assertEquals(2, StudioDocumentPdfSpec.pageCount(width, pageHeight + 1))
    assertEquals(3, StudioDocumentPdfSpec.pageCount(width, pageHeight * 2 + 1))
  }
}
""",encoding="utf-8")
print("Patched document PDF export to paginated physical A4 and added geometry tests.")
