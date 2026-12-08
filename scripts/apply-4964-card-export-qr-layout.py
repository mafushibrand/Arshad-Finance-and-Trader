from pathlib import Path
import sys

root = Path(sys.argv[1])
source_path = root / "app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
source = source_path.read_text(encoding="utf-8")

spec = """internal object BusinessCardExportSpec {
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

"""
marker = "internal object BusinessCardPreviewSpec {"
if "internal object BusinessCardExportSpec" not in source:
    if marker not in source:
        raise SystemExit("BusinessCardPreviewSpec insertion point missing")
    source = source.replace(marker, spec + marker, 1)

old = '''    var by=265f
    listOf(phone,address,email,website,tagline).filter{it.isNotBlank()}.forEach { value -> layout(bc,value,mid,110f,by,width-220,urdu);by+=105;bc.drawLine(110f,by-35f,width-110f,by-35f,divider) }
    layout(bc,name,dark,110f,height-165f,width-560,urdu)'''
new = '''    layout(bc,name,dark,BusinessCardExportSpec.DETAILS_LEFT.toFloat(),205f,BusinessCardExportSpec.DETAILS_WIDTH,urdu)
    var by=BusinessCardExportSpec.DETAILS_TOP.toFloat()
    listOf(phone,address,email,website,tagline).filter{it.isNotBlank()}.forEach { value ->
      val rowHeight=layout(bc,value,mid,BusinessCardExportSpec.DETAILS_LEFT.toFloat(),by,BusinessCardExportSpec.DETAILS_WIDTH,urdu)
      by+=maxOf(62,rowHeight+22).toFloat()
      bc.drawLine(
        BusinessCardExportSpec.DETAILS_LEFT.toFloat(),by-10f,
        BusinessCardExportSpec.detailsRight().toFloat(),by-10f,divider
      )
    }'''
if old not in source:
    raise SystemExit("Business Card back-side contact text block missing")
source = source.replace(old, new, 1)

old_qr = '''      bc.drawRoundRect(RectF(width-410f,390f,width-90f,740f),18f,18f,qrFrame)
      bc.drawBitmap(qrBitmap,null,RectF(width-390f,410f,width-110f,690f),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      layout(bc,if(urdu)"رابطہ محفوظ کرنے کے لیے اسکین کریں" else "SCAN TO SAVE CONTACT",small,width-410f,755f,320,urdu)'''
new_qr = '''      val qrLeft=BusinessCardExportSpec.QR_LEFT.toFloat()
      val qrTop=BusinessCardExportSpec.QR_TOP.toFloat()
      val qrSize=BusinessCardExportSpec.QR_SIZE.toFloat()
      val qrFrameSize=BusinessCardExportSpec.QR_FRAME_SIZE.toFloat()
      bc.drawRoundRect(RectF(qrLeft,qrTop,qrLeft+qrFrameSize,qrTop+qrFrameSize+30f),18f,18f,qrFrame)
      bc.drawBitmap(qrBitmap,null,RectF(qrLeft+20f,qrTop+20f,qrLeft+20f+qrSize,qrTop+20f+qrSize),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      layout(bc,if(urdu)"رابطہ محفوظ کرنے کے لیے اسکین کریں" else "SCAN TO SAVE CONTACT",small,qrLeft,qrTop+qrFrameSize+45f,qrFrameSize.toInt(),urdu)'''
if old_qr not in source:
    raise SystemExit("Business Card QR drawing block missing")
source = source.replace(old_qr, new_qr, 1)
source_path.write_text(source, encoding="utf-8")

test_path = root / "app/src/test/java/com/example/ui/screens/BusinessCardExportLayoutTest.kt"
test_path.parent.mkdir(parents=True, exist_ok=True)
test_path.write_text("""package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessCardExportLayoutTest {
  @Test fun contactColumnDoesNotOverlapTheQrCodeArea() {
    assertEquals(285, BusinessCardExportSpec.DETAILS_TOP)
    assertEquals(1040, BusinessCardExportSpec.detailsRight())
    assertTrue(BusinessCardExportSpec.detailsClearOfQr())
    assertTrue(BusinessCardExportSpec.detailsRight() < BusinessCardExportSpec.QR_LEFT)
  }

  @Test fun qrArtworkFitsInsideTheBackCardCanvas() {
    assertEquals(280, BusinessCardExportSpec.QR_SIZE)
    assertEquals(320, BusinessCardExportSpec.QR_FRAME_SIZE)
    assertTrue(BusinessCardExportSpec.QR_LEFT + BusinessCardExportSpec.QR_FRAME_SIZE <= 1600)
  }
}
""", encoding="utf-8")
print("Separated the business-card back contact column from the QR artwork and added geometry regression tests.")
