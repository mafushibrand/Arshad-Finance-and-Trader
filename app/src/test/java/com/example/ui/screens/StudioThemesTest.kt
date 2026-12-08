package com.example.ui.screens
import org.junit.Assert.*
import org.junit.Test
class StudioThemesTest {
 @Test fun categorySmartPickSuggestsDistinctStyles() {
  assertEquals("royal",StudioThemes.suggest("Mobile and Computer Shop"))
  assertEquals("rose",StudioThemes.suggest("Beauty Salon"))
  assertEquals("sunset",StudioThemes.suggest("Pizza Restaurant"))
 }
 @Test fun documentNumberUsesBusinessInvoicePrefix() {
  assertEquals("SHOP-INV-261207-1300",StudioDocumentNumber.create("SHOP","INVOICE","261207-1300"))
  assertEquals("AF-QUO-261207-1300",StudioDocumentNumber.create("","QUOTATION","261207-1300"))
 }
 @Test fun promptEngineGeneratesVisibleDocumentPlan() {
  val gold=StudioPromptEngine.create("luxury gold quotation for construction company","")
  assertEquals("QUOTATION",gold.kind)
  assertEquals("midnight",gold.themeId)
  assertEquals("luxury",gold.layout)
  val letter=StudioPromptEngine.create("minimal Urdu letterhead","")
  assertEquals("LETTERHEAD",letter.kind)
  assertEquals("minimal",letter.layout)
 }
 @Test fun businessCardPromptSelectsTwoSidedCardWorkflow() {
  val plan=StudioPromptEngine.create("modern luxury business card with QR for mobile shop","")
  assertEquals("BUSINESS_CARD",plan.kind)
  assertEquals("midnight",plan.themeId)
 }
 @Test fun documentTotalsApplyDiscountBeforeTaxAndClampDiscount() {
  val lines=listOf(StudioLine("Item","2","100"))
  val totals=StudioDocumentMath.calculate(lines,50.0,10.0)
  assertEquals(200.0,totals.subtotal,0.001)
  assertEquals(50.0,totals.discount,0.001)
  assertEquals(150.0,totals.taxable,0.001)
  assertEquals(15.0,totals.tax,0.001)
  assertEquals(165.0,totals.grandTotal,0.001)
  assertEquals(200.0,StudioDocumentMath.calculate(lines,500.0,0.0).discount,0.001)
 }
 @Test fun businessCardQrContainsVCardContactFields() {
  val payload=StudioQrPayload.create("Arshad Traders","Arshad","03001234567","Lahore","shop@example.com","https://example.com")
  assertTrue(payload.startsWith("BEGIN:VCARD"))
  assertTrue(payload.contains("FN:Arshad"))
  assertTrue(payload.contains("TEL;TYPE=CELL:03001234567"))
  assertTrue(payload.contains("ADR;TYPE=WORK"))
  assertTrue(payload.contains("EMAIL:shop@example.com"))
  assertTrue(payload.endsWith("END:VCARD"))
 }

 @Test fun businessProfileBrandColoursOverrideStudioExportPalette() {
  val branded=StudioThemes.withBranding("emerald",0xFF123456L,0xFFABCDEF)
  assertEquals(0xFF123456.toInt(),branded.start)
  assertEquals(0xFFABCDEF.toInt(),branded.end)
  assertEquals(0xFFABCDEF.toInt(),branded.accent)
 }
 @Test fun premiumPaletteContainsSixUniqueThemes() {
  assertEquals(6,StudioThemes.all.size)
  assertEquals(6,StudioThemes.all.map { it.id }.distinct().size)
 }
 @Test fun everySupportedPromptProducesRenderablePreviewContent() {
  val prompts=listOf(
    "luxury gold quotation for construction company",
    "modern blue invoice for mobile shop",
    "professional business bill",
    "minimal Urdu letterhead for clinic",
    "elegant business card with QR"
  )
  prompts.forEach { prompt ->
    val plan=StudioPromptEngine.create(prompt,"Arshad Finance")
    assertTrue("Empty preview for: $prompt",plan.summary.isNotBlank())
    assertTrue("Preview omits document kind for: $prompt",plan.summary.contains(plan.kind))
    assertTrue("Missing theme for: $prompt",plan.themeId.isNotBlank())
    assertTrue("Missing layout for: $prompt",plan.layout.isNotBlank())
  }
 }

}
