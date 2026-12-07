from pathlib import Path
import sys

root = Path(sys.argv[1])
p = root / "app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s = p.read_text(encoding="utf-8")

anchor = '''  fun loadDesign(raw:String,index:Int){runCatching { val obj=JSONObject(raw);kind=obj.optString("kind","INVOICE");number=obj.optString("number",number);customer=obj.optString("customer","");phone=obj.optString("phone","");address=obj.optString("address","");advance=obj.optString("advance","0");note=obj.optString("note","");discount=obj.optString("discount","0");taxRate=obj.optString("taxRate",(if(profile.isFbrTaxEnabled)profile.fbrTaxRatePercent else 0.0).toString());validityDays=obj.optString("validityDays","15");quotationTerms=obj.optString("quotationTerms",quotationTerms);designId=obj.optString("theme","emerald");designPrompt=obj.optString("designPrompt","");aiLayout=obj.optString("aiLayout","editorial");aiDesignDescription=obj.optString("aiDescription","");aiPreviewVisible=aiDesignDescription.isNotBlank();editingDraftIndex=index;lines.clear();val arr=obj.optJSONArray("lines")?:JSONArray();for(i in 0 until arr.length()){val line=arr.getJSONObject(i);lines.add(StudioLine(line.optString("description"),line.optString("quantity","1"),line.optString("rate","0")))}} }'''
helper = anchor + '''
  fun applyDesignPrompt(prompt:String) {
    if(prompt.isBlank()) { Toast.makeText(context,w("Describe the design first","پہلے مطلوبہ ڈیزائن کی تفصیل لکھیں"),Toast.LENGTH_SHORT).show(); return }
    designPrompt=prompt
    val plan=StudioPromptEngine.create(prompt,profile.businessName+" "+profile.tagline)
    designId=plan.themeId;kind=plan.kind;aiLayout=plan.layout;aiDesignDescription=plan.summary;aiPreviewVisible=true
  }'''
if "fun applyDesignPrompt(prompt:String)" not in s:
    if anchor not in s: raise SystemExit("Business Studio loadDesign anchor missing")
    s=s.replace(anchor, helper, 1)

samples = [
    ('onClick={designPrompt="Luxury gold quotation for construction company"}', 'onClick={applyDesignPrompt("Luxury gold quotation for construction company")}'),
    ('onClick={designPrompt="Modern blue invoice for mobile shop"}', 'onClick={applyDesignPrompt("Modern blue invoice for mobile shop")}'),
    ('onClick={designPrompt="Elegant pink business card with QR"}', 'onClick={applyDesignPrompt("Elegant pink business card with QR")}'),
    ('onClick={designPrompt="Minimal Urdu letterhead for clinic"}', 'onClick={applyDesignPrompt("Minimal Urdu letterhead for clinic")}'),
]
for old,new in samples:
    if old in s: s=s.replace(old,new,1)
    elif new not in s: raise SystemExit("AI prompt sample anchor missing: "+old)

old_button = '''        Button(onClick={
          if(designPrompt.isNotBlank()){
            val plan=StudioPromptEngine.create(designPrompt,profile.businessName+" "+profile.tagline)
            designId=plan.themeId
            kind=plan.kind
            aiLayout=plan.layout
            aiDesignDescription=plan.summary
            aiPreviewVisible=true
          } else {
            Toast.makeText(context,w("Describe the design first","پہلے مطلوبہ ڈیزائن کی تفصیل لکھیں"),Toast.LENGTH_SHORT).show()
          }
        },modifier=Modifier.fillMaxWidth()){Text(w("Generate design and show preview","ڈیزائن بنائیں اور نمونہ دیکھیں"))}'''
new_button = '''        Button(onClick={applyDesignPrompt(designPrompt)},modifier=Modifier.fillMaxWidth()){Text(w("Generate design and show preview","ڈیزائن بنائیں اور نمونہ دیکھیں"))}'''
if old_button in s: s=s.replace(old_button,new_button,1)
elif 'Button(onClick={applyDesignPrompt(designPrompt)}' not in s: raise SystemExit("AI generate button anchor missing")

q_anchor = '''        OutlinedTextField(value=quotationTerms,onValueChange={quotationTerms=it},label={Text(w("Terms and conditions","شرائط و ضوابط"))},modifier=Modifier.fillMaxWidth(),minLines=2)'''
q_button = q_anchor + '''
        OutlinedButton(onClick={
          kind="INVOICE"
          number=StudioDocumentNumber.create(profile.invoicePrefix,"INVOICE",SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date()))
          aiDesignDescription=w("Quotation converted to invoice • review details before sharing","کوٹیشن انوائس میں تبدیل ہو گئی • شیئر کرنے سے پہلے تفصیل دیکھ لیں")
          aiPreviewVisible=true
        },modifier=Modifier.fillMaxWidth()) { Text(w("Convert quotation to invoice","کوٹیشن کو انوائس میں تبدیل کریں")) }'''
if "Convert quotation to invoice" not in s:
    if q_anchor not in s: raise SystemExit("Quotation terms anchor missing")
    s=s.replace(q_anchor,q_button,1)

old_row = '''        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){TextButton(onClick={loadDesign(raw,index);draftTitle=label},modifier=Modifier.weight(1f)){Text(label)};IconButton(onClick={savedDesigns.removeAt(index);persistDesigns()}){Icon(Icons.Default.Delete,w("Delete saved design","محفوظ ڈیزائن حذف کریں"))}}'''
new_row = '''        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){TextButton(onClick={loadDesign(raw,index);draftTitle=label},modifier=Modifier.weight(1f)){Text(label)};TextButton(onClick={
          val copy=JSONObject(raw).put("name",label+" (Copy)").put("number",StudioDocumentNumber.create(profile.invoicePrefix,JSONObject(raw).optString("kind","INVOICE"),SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date())))
          savedDesigns.add(copy.toString());persistDesigns()
          Toast.makeText(context,w("Design duplicated","ڈیزائن کی نقل محفوظ ہو گئی"),Toast.LENGTH_SHORT).show()
        }) { Text(w("Duplicate","نقل")) };IconButton(onClick={savedDesigns.removeAt(index);persistDesigns()}){Icon(Icons.Default.Delete,w("Delete saved design","محفوظ ڈیزائن حذف کریں"))}}'''
if 'w("Duplicate","نقل")' not in s:
    if old_row not in s: raise SystemExit("Saved design row anchor missing")
    s=s.replace(old_row,new_row,1)

p.write_text(s, encoding="utf-8")
print("PASS: one-tap prompt preview, quotation-to-invoice conversion, and saved-design duplication added.")


# Make the generated result visible immediately. Business Studio is a long,
# vertically scrolling screen; without bringIntoView the preview could be
# created below the current viewport and appear to the user as "no result".
screen = root / "app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
ui = screen.read_text(encoding="utf-8")
imports = [
    "import androidx.compose.foundation.relocation.BringIntoViewRequester",
    "import androidx.compose.foundation.relocation.bringIntoViewRequester",
]
for imp in imports:
    if imp not in ui:
        anchor_import = "import androidx.compose.foundation.layout.*"
        if anchor_import not in ui:
            raise SystemExit("Compose import anchor missing for AI preview visibility fix")
        ui = ui.replace(anchor_import, anchor_import + "\n" + imp, 1)

requester_anchor = '  var aiPreviewVisible by rememberSaveable { mutableStateOf(false) }'
if "val aiPreviewRequester = remember { BringIntoViewRequester() }" not in ui:
    if requester_anchor not in ui:
        raise SystemExit("AI preview state anchor missing")
    ui = ui.replace(requester_anchor, requester_anchor + '\n  val aiPreviewRequester = remember { BringIntoViewRequester() }', 1)

effect_anchor = '  fun applyDesignPrompt(prompt:String) {'
effect = '''  // Wait for Compose to place the newly-created preview before requesting scroll.
  // The old immediate request could run against the previous layout and leave the
  // generated card below the viewport, which looked like the Generate button did nothing.
  LaunchedEffect(aiPreviewVisible,aiDesignDescription) {
    if(aiPreviewVisible) {
      withFrameNanos { }
      aiPreviewRequester.bringIntoView()
      withFrameNanos { }
      aiPreviewRequester.bringIntoView()
    }
  }
'''
if effect.strip() not in ui:
    if effect_anchor not in ui:
        raise SystemExit("AI prompt helper anchor missing for auto-scroll")
    ui = ui.replace(effect_anchor, effect + effect_anchor, 1)

# The generated document number must match the document kind selected by the prompt.
number_anchor = '    designId=plan.themeId;kind=plan.kind;aiLayout=plan.layout;aiDesignDescription=plan.summary;aiPreviewVisible=true'
number_fix = '''    designId=plan.themeId;kind=plan.kind
    number=StudioDocumentNumber.create(profile.invoicePrefix,plan.kind,SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date()))
    aiLayout=plan.layout;aiDesignDescription=plan.summary;aiPreviewVisible=true'''
if number_anchor in ui:
    ui = ui.replace(number_anchor, number_fix, 1)
elif number_fix not in ui:
    raise SystemExit("AI prompt plan assignment anchor missing")

preview_anchor = '    if(aiPreviewVisible) {\n      StudioGeneratedPreview('
preview_replacement = '    if(aiPreviewVisible) {\n      Column(Modifier.bringIntoViewRequester(aiPreviewRequester)) {\n      StudioGeneratedPreview('
if preview_anchor in ui:
    ui = ui.replace(preview_anchor, preview_replacement, 1)
    # Close the bring-into-view wrapper after the preview call, before the saved-design title.
    close_anchor = '''        logoUri=profile.logoImageUri,primaryBrandColor=profile.brandPrimaryColorHex,accentBrandColor=profile.brandAccentColorHex
      )
    }
    OutlinedTextField(value=draftTitle'''
    close_replacement = '''        logoUri=profile.logoImageUri,primaryBrandColor=profile.brandPrimaryColorHex,accentBrandColor=profile.brandAccentColorHex
      )
      }
    }
    OutlinedTextField(value=draftTitle'''
    if close_anchor not in ui:
        raise SystemExit("AI preview close anchor missing; refusing malformed Compose wrapper")
    ui = ui.replace(close_anchor, close_replacement, 1)
elif 'Column(Modifier.bringIntoViewRequester(aiPreviewRequester))' not in ui:
    raise SystemExit("AI preview render anchor missing")

screen.write_text(ui, encoding="utf-8")
print("PASS: AI preview automatically scrolls into view and prompt updates the matching document number.")


# BringIntoViewRequester is experimental in the current Compose Foundation version.
screen = root / "app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
ui = screen.read_text(encoding="utf-8")
opt_in_import = "import androidx.compose.foundation.ExperimentalFoundationApi"
if opt_in_import not in ui:
    anchor_import = "import androidx.compose.foundation.layout.*"
    if anchor_import not in ui:
        raise SystemExit("Compose import anchor missing for BringIntoView opt-in")
    ui = ui.replace(anchor_import, anchor_import + "\n" + opt_in_import, 1)
function_anchor = "@Composable\nfun BusinessDocumentStudioScreen(state:FinanceUiState,onBack:()->Unit) {"
function_opt_in = "@OptIn(ExperimentalFoundationApi::class)\n" + function_anchor
if function_anchor in ui:
    ui = ui.replace(function_anchor, function_opt_in, 1)
elif function_opt_in not in ui:
    raise SystemExit("Business Document Studio composable anchor missing for foundation opt-in")
screen.write_text(ui, encoding="utf-8")
print("PASS: Opted BusinessDocumentStudioScreen into the Compose Foundation bring-into-view API.")


## Expanded offline prompt interpretation: business category, document type,
## palette and six composition directions, without network/API dependency.
screen = root / "app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
ui = screen.read_text(encoding="utf-8")
start = ui.find("object StudioPromptEngine {")
end = ui.find("\n}\n\nobject StudioQrPayload", start)
if start < 0 or end < 0:
    raise SystemExit("StudioPromptEngine boundaries not found")
engine = """object StudioPromptEngine {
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
}"""
ui = ui[:start] + engine + ui[end+2:]
screen.write_text(ui, encoding="utf-8")
print("PASS: expanded offline prompt interpretation.")


## Render the selected layout direction as a visibly different preview structure.
ui = screen.read_text(encoding="utf-8")
old_header = """        Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
          Text(business,color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
          Text(title,color=androidx.compose.ui.graphics.Color.White,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.ExtraBold)
          Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.85f),style=MaterialTheme.typography.bodySmall)
        }"""
new_header = """        Column(Modifier.fillMaxWidth().padding(if(layout=="minimal")20.dp else 16.dp),verticalArrangement=Arrangement.spacedBy(if(layout=="luxury")12.dp else 6.dp)) {
          when(layout) {
            "split" -> Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
              Column(Modifier.weight(1f)) {
                Text(business,color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
                Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.8f),style=MaterialTheme.typography.bodySmall)
              }
              Text(title,color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.ExtraBold,style=MaterialTheme.typography.titleLarge)
            }
            "classic" -> {
              Text(business,color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Medium,style=MaterialTheme.typography.titleMedium)
              Divider(color=androidx.compose.ui.graphics.Color.White.copy(alpha=.6f))
              Text(title,color=androidx.compose.ui.graphics.Color.White,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
              Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.85f),style=MaterialTheme.typography.bodySmall)
            }
            "luxury" -> {
              Text("✦  "+business+"  ✦",color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
              Spacer(Modifier.height(8.dp))
              Text(title,color=androidx.compose.ui.graphics.Color.White,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.ExtraBold)
              Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),style=MaterialTheme.typography.labelMedium)
            }
            "minimal" -> {
              Text(title,color=androidx.compose.ui.graphics.Color.White,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
              Text(business,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.95f),fontWeight=FontWeight.Medium)
              Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.8f),style=MaterialTheme.typography.labelSmall)
            }
            else -> {
              Text(business,color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
              Text(title,color=androidx.compose.ui.graphics.Color.White,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.ExtraBold)
              Text(number,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.85f),style=MaterialTheme.typography.bodySmall)
            }
          }
        }"""
if old_header in ui:
    ui = ui.replace(old_header,new_header,1)
elif 'when(layout) {' not in ui[ui.find('private fun StudioGeneratedPreview'):]:
    raise SystemExit("Generated preview header anchor missing")
screen.write_text(ui, encoding="utf-8")
print("PASS: split, classic, luxury and minimal prompts now render distinct header compositions.")


# The expanded prompt parser intentionally maps "luxury" to the luxury layout.
test_file = root / "app/src/test/java/com/example/ui/screens/StudioThemesTest.kt"
test_source = test_file.read_text(encoding="utf-8")
old_expectation = 'assertEquals("editorial",gold.layout)'
new_expectation = 'assertEquals("luxury",gold.layout)'
if old_expectation in test_source:
    test_source = test_source.replace(old_expectation,new_expectation,1)
elif new_expectation not in test_source:
    raise SystemExit("StudioThemesTest luxury-layout expectation anchor missing")
test_file.write_text(test_source, encoding="utf-8")
print("PASS: StudioThemesTest now verifies the explicit luxury prompt behavior.")

# Guard against a prompt that updates state but produces an empty preview description.
test_source = test_file.read_text(encoding="utf-8")
preview_test = """ @Test fun everySupportedPromptProducesRenderablePreviewContent() {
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
"""
if "everySupportedPromptProducesRenderablePreviewContent" not in test_source:
    close=test_source.rfind("\n}")
    if close<0: raise SystemExit("StudioThemesTest closing brace missing")
    test_source=test_source[:close]+"\n"+preview_test+test_source[close:]
    test_file.write_text(test_source,encoding="utf-8")
print("PASS: Added regression coverage for non-empty AI preview output across all five document types.")
