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
effect = '''  LaunchedEffect(aiPreviewVisible,aiDesignDescription) {
    if(aiPreviewVisible) aiPreviewRequester.bringIntoView()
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
