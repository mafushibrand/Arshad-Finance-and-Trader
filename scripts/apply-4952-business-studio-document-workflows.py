from pathlib import Path
import sys
p=Path(sys.argv[1])/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s=p.read_text(encoding="utf-8")
def rep(old,new,label):
    global s
    if old not in s:
        if new in s: return
        raise SystemExit("Missing "+label)
    s=s.replace(old,new,1)
rep('  var quotationTerms by rememberSaveable { mutableStateOf("Prices valid for the stated period. Work starts after approval.") }\n','''  var quotationTerms by rememberSaveable { mutableStateOf("Prices valid for the stated period. Work starts after approval.") }
  var billPaymentStatus by rememberSaveable { mutableStateOf("UNPAID") }
  var billDueDate by rememberSaveable { mutableStateOf("") }
  var letterheadFooter by rememberSaveable { mutableStateOf("") }
''',"document state")
rep('quotationTerms=obj.optString("quotationTerms",quotationTerms);designId=obj.optString("theme","emerald");','''quotationTerms=obj.optString("quotationTerms",quotationTerms);billPaymentStatus=obj.optString("billPaymentStatus","UNPAID");billDueDate=obj.optString("billDueDate","");letterheadFooter=obj.optString("letterheadFooter","");designId=obj.optString("theme","emerald");''',"draft restore")
rep('.put("quotationTerms",quotationTerms).put("theme",designId)','''.put("quotationTerms",quotationTerms).put("billPaymentStatus",billPaymentStatus).put("billDueDate",billDueDate).put("letterheadFooter",letterheadFooter).put("theme",designId)''',"draft save")
banner='''    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      listOf("INVOICE","QUOTATION","BILL","LETTERHEAD","BUSINESS_CARD").forEach { t->FilterChip(selected=kind==t,onClick={kind=t;number=StudioDocumentNumber.create(profile.invoicePrefix,t,SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date()));aiPreviewVisible=true;aiDesignDescription=w("Selected editable \${t.replace("_"," ")} design","منتخب کردہ قابلِ ترمیم ڈیزائن")},label={Text(w(t.replace("_"," "),when(t){"INVOICE"->"انوائس";"QUOTATION"->"کوٹیشن";"LETTERHEAD"->"لیٹر ہیڈ";"BUSINESS_CARD"->"بزنس کارڈ";else->"بل"}))}) }
    }
'''
rep(banner,banner+'''    Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer),shape=RoundedCornerShape(16.dp)) {
      Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(when(kind) {
          "QUOTATION" -> w("QUOTATION WORKFLOW • Estimate, validity and approval terms","کوٹیشن ورک فلو • تخمینہ، مدت اور منظوری کی شرائط")
          "BILL" -> w("BILL WORKFLOW • Payment state, due date and balance","بل ورک فلو • ادائیگی کی حالت، آخری تاریخ اور بقایا")
          "LETTERHEAD" -> w("A4 LETTERHEAD WORKFLOW • Reusable stationery and footer","A4 لیٹر ہیڈ ورک فلو • دوبارہ استعمال ہونے والا اسٹیشنری ڈیزائن")
          "BUSINESS_CARD" -> w("BUSINESS CARD WORKFLOW • Front and back contact design","بزنس کارڈ ورک فلو • سامنے اور پیچھے رابطے کا ڈیزائن")
          else -> w("INVOICE WORKFLOW • Items, tax, discount and advance","انوائس ورک فلو • آئٹمز، ٹیکس، رعایت اور ایڈوانس")
        },fontWeight=FontWeight.Bold)
        Text(when(kind) {
          "QUOTATION" -> w("Prepare a price proposal; convert it to an invoice after customer approval.","قیمت کی پیشکش تیار کریں؛ منظوری کے بعد انوائس میں تبدیل کریں۔")
          "BILL" -> w("Set whether the bill is paid, partially paid or unpaid before exporting.","ایکسپورٹ سے پہلے بل کی ادائیگی مکمل، جزوی یا غیر ادا شدہ مقرر کریں۔")
          "LETTERHEAD" -> w("Create clean A4 stationery with an editable message and custom footer.","قابلِ ترمیم متن اور حسبِ ضرورت فوٹر کے ساتھ صاف A4 لیٹر ہیڈ بنائیں۔")
          "BUSINESS_CARD" -> w("Use the separate two-sided card maker to edit contact details and QR.","رابطہ تفصیل اور QR میں ترمیم کے لیے الگ دو طرفہ کارڈ میکر استعمال کریں۔")
          else -> w("Create a customer invoice with itemized pricing and tax calculations.","آئٹم وار قیمت اور ٹیکس کے حساب کے ساتھ گاہک کی انوائس بنائیں۔")
        },style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
''',"document workflow banner")
rep('''      OutlinedTextField(value=advance,onValueChange={advance=it},label={Text(w("Advance received","ایڈوانس وصول شدہ"))},modifier=Modifier.fillMaxWidth())
''','''      if(kind=="BILL") {
        Text(w("Payment status","ادائیگی کی حالت"),fontWeight=FontWeight.SemiBold)
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()) {
          listOf("UNPAID","PARTIAL","PAID").forEach { status ->
            FilterChip(selected=billPaymentStatus==status,onClick={billPaymentStatus=status},label={Text(when(status){"PAID"->w("Paid","ادا شدہ");"PARTIAL"->w("Part paid","جزوی ادا");else->w("Unpaid","غیر ادا شدہ")})})
          }
        }
        OutlinedTextField(value=billDueDate,onValueChange={billDueDate=it},label={Text(w("Payment due date (optional)","ادائیگی کی آخری تاریخ (اختیاری)"))},placeholder={Text("DD-MM-YYYY")},modifier=Modifier.fillMaxWidth())
      }
      OutlinedTextField(value=advance,onValueChange={advance=it},label={Text(w("Advance / amount received","ایڈوانس / وصول شدہ رقم"))},modifier=Modifier.fillMaxWidth())
''',"bill payment controls")
rep('''    OutlinedTextField(value=note,onValueChange={note=it},label={Text(if(kind=="LETTERHEAD")w("Letterhead message / body (optional)","لیٹر ہیڈ کا متن (اختیاری)") else w("Description / notes","تفصیل / نوٹس"))},placeholder={if(kind=="LETTERHEAD")Text(w("Write a message or leave blank for reusable stationery","متن لکھیں یا خالی چھوڑیں تاکہ خالی لیٹر ہیڈ بنے"))},modifier=Modifier.fillMaxWidth(),minLines=if(kind=="LETTERHEAD")6 else 2)
''','''    OutlinedTextField(value=note,onValueChange={note=it},label={Text(if(kind=="LETTERHEAD")w("Letterhead message / body (optional)","لیٹر ہیڈ کا متن (اختیاری)") else w("Description / notes","تفصیل / نوٹس"))},placeholder={if(kind=="LETTERHEAD")Text(w("Write a message or leave blank for reusable stationery","متن لکھیں یا خالی چھوڑیں تاکہ خالی لیٹر ہیڈ بنے"))},modifier=Modifier.fillMaxWidth(),minLines=if(kind=="LETTERHEAD")6 else 2)
    if(kind=="LETTERHEAD") OutlinedTextField(value=letterheadFooter,onValueChange={letterheadFooter=it},label={Text(w("Custom footer text","فوٹر کا متن"))},placeholder={Text(w("Website • email • slogan • branch details","ویب سائٹ • ای میل • سلوگن • برانچ کی تفصیل"))},modifier=Modifier.fillMaxWidth(),minLines=2)
''',"letterhead footer control")
rep('''        logoUri=profile.logoImageUri,primaryBrandColor=profile.brandPrimaryColorHex,accentBrandColor=profile.brandAccentColorHex
''','''        logoUri=profile.logoImageUri,primaryBrandColor=profile.brandPrimaryColorHex,accentBrandColor=profile.brandAccentColorHex,
        billPaymentStatus=billPaymentStatus,billDueDate=billDueDate,letterheadFooter=letterheadFooter
''',"preview call")
rep('''      else StudioRenderer.shareDocument(context,profile.businessName,profile.phone,profile.address,kind,number,customer,phone,address,lines.toList(),paid,note,state.currencySymbol,urdu,designId,parsedDiscount,parsedTaxRate,validityDays,quotationTerms,StudioThemes.withBranding(designId,profile.brandPrimaryColorHex,profile.brandAccentColorHex),profile.logoImageUri)
''','''      else StudioRenderer.shareDocument(context,profile.businessName,profile.phone,profile.address,kind,number,customer,phone,address,lines.toList(),paid,note,state.currencySymbol,urdu,designId,parsedDiscount,parsedTaxRate,validityDays,quotationTerms,StudioThemes.withBranding(designId,profile.brandPrimaryColorHex,profile.brandAccentColorHex),profile.logoImageUri,billPaymentStatus,billDueDate,letterheadFooter)
''',"PDF export call")
rep('''  logoUri:String,primaryBrandColor:Long,accentBrandColor:Long
) {''','''  logoUri:String,primaryBrandColor:Long,accentBrandColor:Long,
  billPaymentStatus:String,billDueDate:String,letterheadFooter:String
) {''',"preview signature")
rep('''          Text(if(urdu)"آپ کے کاروبار کے لیے پیشہ ورانہ لیٹر ہیڈ" else "Professional stationery preview for your business")
''','''          Text(if(urdu)"آپ کے کاروبار کے لیے پیشہ ورانہ A4 لیٹر ہیڈ" else "Professional A4 stationery preview for your business")
          if(note.isNotBlank()) Text(note)
          if(letterheadFooter.isNotBlank()) Text(letterheadFooter,fontWeight=FontWeight.SemiBold,color=androidx.compose.ui.graphics.Color(theme.accent))
''',"letterhead preview")
rep('''          if(kind=="QUOTATION") { Text((if(urdu)"مدت: " else "Valid for: ")+validityDays+(if(urdu)" دن" else " days"));Text(terms) }
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(urdu)"ایڈوانس" else "Advance");Text(studioMoney(advance,currency))}
''','''          if(kind=="QUOTATION") { Text((if(urdu)"مدت: " else "Valid for: ")+validityDays+(if(urdu)" دن" else " days"));Text(terms) }
          if(kind=="BILL") {
            Text((if(urdu)"ادائیگی کی حالت: " else "Payment status: ")+when(billPaymentStatus){"PAID"->if(urdu)"ادا شدہ" else "PAID";"PARTIAL"->if(urdu)"جزوی ادا" else "PARTIALLY PAID";else->if(urdu)"غیر ادا شدہ" else "UNPAID"},fontWeight=FontWeight.Bold,color=androidx.compose.ui.graphics.Color(theme.accent))
            if(billDueDate.isNotBlank()) Text((if(urdu)"آخری تاریخ: " else "Due date: ")+billDueDate)
          }
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(urdu)"ایڈوانس" else "Advance");Text(studioMoney(advance,currency))}
''',"bill preview")
rep('''  private fun shareLetterhead(context:Context,shop:String,shopPhone:String,shopAddress:String,number:String,body:String,urdu:Boolean,theme:StudioTheme,logoUri:String) {''','''  private fun shareLetterhead(context:Context,shop:String,shopPhone:String,shopAddress:String,number:String,body:String,urdu:Boolean,theme:StudioTheme,logoUri:String,customFooter:String="") {''',"letterhead renderer signature")
rep('''    layout(c,listOf(shopPhone,shopAddress).filter{it.isNotBlank()}.joinToString("  •  ").ifBlank{if(urdu)"آپ کے اعتماد کا شکریہ" else "Thank you for your trust"},footer,76f,footerY,width-152,urdu)
''','''    val footerLine=listOf(customFooter,shopPhone,shopAddress).filter{it.isNotBlank()}.joinToString("  •  ").ifBlank{if(urdu)"آپ کے اعتماد کا شکریہ" else "Thank you for your trust"}
    layout(c,footerLine,footer,76f,footerY,width-152,urdu)
''',"letterhead PDF footer")
rep('''  fun shareDocument(context:Context,shop:String,shopPhone:String,shopAddress:String,kind:String,number:String,customer:String,customerPhone:String,customerAddress:String,lines:List<StudioLine>,advance:Double,note:String,currency:String,urdu:Boolean,themeId:String,discountAmount:Double,taxRatePercent:Double,validityDays:String,terms:String,themeOverride:StudioTheme?=null,logoUri:String="") {
    val theme=themeOverride ?: StudioThemes.get(themeId)
    if(kind=="LETTERHEAD"){shareLetterhead(context,shop,shopPhone,shopAddress,number,note,urdu,theme,logoUri);return}
''','''  fun shareDocument(context:Context,shop:String,shopPhone:String,shopAddress:String,kind:String,number:String,customer:String,customerPhone:String,customerAddress:String,lines:List<StudioLine>,advance:Double,note:String,currency:String,urdu:Boolean,themeId:String,discountAmount:Double,taxRatePercent:Double,validityDays:String,terms:String,themeOverride:StudioTheme?=null,logoUri:String="",billPaymentStatus:String="UNPAID",billDueDate:String="",letterheadFooter:String="") {
    val theme=themeOverride ?: StudioThemes.get(themeId)
    if(kind=="LETTERHEAD"){shareLetterhead(context,shop,shopPhone,shopAddress,number,note,urdu,theme,logoUri,letterheadFooter);return}
''',"renderer API")
rep('''      layout(c,(if(urdu)"بقایا / بیلنس: " else "Due / balance: ")+studioMoney(due,currency),bold,70f,y,width-140,urdu)
''','''      layout(c,(if(urdu)"بقایا / بیلنس: " else "Due / balance: ")+studioMoney(due,currency),bold,70f,y,width-140,urdu);y+=58
      if(kind=="BILL") {
        val statusLabel=when(billPaymentStatus){"PAID"->if(urdu)"ادا شدہ" else "PAID";"PARTIAL"->if(urdu)"جزوی ادا" else "PARTIALLY PAID";else->if(urdu)"غیر ادا شدہ" else "UNPAID"}
        layout(c,(if(urdu)"ادائیگی کی حالت: " else "Payment status: ")+statusLabel,bold,70f,y,width-140,urdu);y+=52
        if(billDueDate.isNotBlank()) layout(c,(if(urdu)"آخری تاریخ: " else "Due date: ")+billDueDate,muted,70f,y,width-140,urdu)
      }
''',"bill PDF status")
rep('''customer:String,lines:List<StudioLine>,total:Double,advance:Double,due:Double,currency:String,urdu:Boolean,''','''customer:String,note:String,lines:List<StudioLine>,total:Double,advance:Double,due:Double,currency:String,urdu:Boolean,''',"preview body parameter")
rep('''kind=kind,number=number,customer=customer,lines=lines.toList(),''','''kind=kind,number=number,customer=customer,note=note,lines=lines.toList(),''',"preview body argument")
rep('''val totals=StudioDocumentMath.calculate(lines,discountAmount,taxRatePercent);val total=totals.grandTotal;val due=StudioMath.due(total,advance);val width=1200;val height=1250+lines.size*150''','''val totals=StudioDocumentMath.calculate(lines,discountAmount,taxRatePercent);val total=totals.grandTotal;val due=StudioMath.due(total,advance);val width=1200;val height=1450+lines.size*150''',"bill PDF height")
p.write_text(s,encoding="utf-8")
print("PASS: dedicated Bill payment status/due date and Letterhead footer saved, previewed and exported.")
