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
