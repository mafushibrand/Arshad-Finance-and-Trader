from pathlib import Path
import sys
root=Path(sys.argv[1])
def patch(rel,old,new,label):
 p=root/rel;s=p.read_text(encoding="utf-8")
 if old in s:s=s.replace(old,new,1)
 elif new not in s:raise SystemExit("Missing patch anchor: "+label)
 p.write_text(s,encoding="utf-8");print("PATCH",label)

helper="""package com.example.util
/** Fixed-field content for one selected transaction; no ledger/history collection is accepted. */
object TransactionReceiptContent {
 fun build(businessName:String,receiptRef:String,partyLabel:String,partyName:String,transactionLabel:String,transactionValue:String,amountLabel:String,amount:String,dateLabel:String,date:String,accountLabel:String="Account",account:String="",detailsLabel:String="Details",details:String="",balanceLabel:String="Balance",balance:String="",stamp:String):String=buildString {
  appendLine(businessName);appendLine("Receipt No: "+receiptRef);appendLine(partyLabel+": "+partyName)
  appendLine(transactionLabel+": "+transactionValue);appendLine(amountLabel+": "+amount);appendLine(dateLabel+": "+date)
  if(account.isNotBlank())appendLine(accountLabel+": "+account)
  if(details.isNotBlank())appendLine(detailsLabel+": "+details)
  if(balance.isNotBlank())appendLine(balanceLabel+": "+balance)
  appendLine("Stamp: "+stamp)
 }
}
"""
(root/"app/src/main/java/com/example/util/TransactionReceiptContent.kt").write_text(helper,encoding="utf-8")

p=root/"app/src/main/java/com/example/util/ThermalReceiptImage.kt";s=p.read_text(encoding="utf-8")
old='''  fun bitmap(invoice:Invoice,profile:BusinessProfile,currency:String,appLanguage: AppLanguage = AppLanguage.URDU,accentColor:Int = Color.rgb(8,107,77)):Bitmap {
    return receiptBitmap("INVOICE / بل کی تفصیل", text(invoice,profile,currency,appLanguage))
  }'''
new='''  /** Original WhatsApp/thermal receipt layout retained for Product invoices and single entries. */
  private fun legacyThermalBitmap(receiptText:String):Bitmap {
    val paint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(25,35,30); textSize=27f; typeface=Typeface.MONOSPACE }
    val layout=StaticLayout.Builder.obtain(receiptText,0,receiptText.length,paint,632).setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(true).setLineSpacing(7f,1f).build()
    val bmp=Bitmap.createBitmap(720,layout.height+88,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(bmp);canvas.drawColor(Color.WHITE);canvas.save();canvas.translate(44f,44f);layout.draw(canvas);canvas.restore();return bmp
  }
  fun bitmap(invoice:Invoice,profile:BusinessProfile,currency:String,appLanguage: AppLanguage = AppLanguage.URDU,accentColor:Int = Color.rgb(8,107,77)):Bitmap {
    return legacyThermalBitmap(text(invoice,profile,currency,appLanguage))
  }'''
patch("app/src/main/java/com/example/util/ThermalReceiptImage.kt",old,new,"restore original product thermal receipt renderer")
patch("app/src/main/java/com/example/util/ThermalReceiptImage.kt",'val imageFile = File(folder, "Thermal_\${invoice.id}_\${safe}.jpg")','val imageFile = File(folder, "Thermal_\${invoice.id}_\${safe}_\${UUID.randomUUID()}.jpg")',"unique Product WhatsApp image URI")
patch("app/src/main/java/com/example/util/ThermalReceiptImage.kt",'val image=File(folder,"Khata_"+System.currentTimeMillis()+".png")','val image=File(folder,"Khata_"+System.currentTimeMillis()+"_"+UUID.randomUUID()+".png")',"unique statement image URI")

constMethod='''  /** Share one transaction from fixed fields; statement rows cannot enter this API. */
  fun shareSingleTransactionReceipt(context:Context,title:String,businessName:String,receiptRef:String,partyLabel:String,partyName:String,transactionLabel:String,transactionValue:String,amountLabel:String,amount:String,dateLabel:String,date:String,accountLabel:String="Account",account:String="",detailsLabel:String="Details",details:String="",balanceLabel:String="Balance",balance:String="",stamp:String) {
    val content=TransactionReceiptContent.build(businessName,receiptRef,partyLabel,partyName,transactionLabel,transactionValue,amountLabel,amount,dateLabel,date,accountLabel,account,detailsLabel,details,balanceLabel,balance,stamp)
    val bitmap=legacyThermalBitmap(content);val folder=File(context.cacheDir,"khata-whatsapp").apply { mkdirs() }
    val image=File(folder,"TransactionReceipt_"+System.currentTimeMillis()+"_"+UUID.randomUUID()+".png")
    try { image.outputStream().use { out -> check(bitmap.compress(Bitmap.CompressFormat.PNG,100,out)) { "Receipt image creation failed" } } } finally { bitmap.recycle() }
    val uri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",image)
    val send=Intent(Intent.ACTION_SEND).apply { type="image/png";putExtra(Intent.EXTRA_STREAM,uri);clipData=android.content.ClipData.newUri(context.contentResolver,"Single transaction receipt",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    context.startActivity(Intent.createChooser(send,"Share transaction receipt / لین دین کی رسید شیئر کریں").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    Toast.makeText(context,"Single transaction receipt ready / ایک لین دین کی رسید تیار ہے",Toast.LENGTH_SHORT).show()
  }

'''
patch("app/src/main/java/com/example/util/ThermalReceiptImage.kt",'  fun shareKhataStatement(context: Context, title: String, statement: String) {',constMethod+'  fun shareKhataStatement(context: Context, title: String, statement: String) {',"dedicated single-entry image share API")

p=root/"app/src/main/java/com/example/ui/dialogs/PremiumCustomerDetailDialog.kt";s=p.read_text(encoding="utf-8")
a=s.index('  fun shareLedgerReceipt(entry: com.example.business.BusinessRecord, balance: Double) {');b=s.index('\n  var billSearch',a)
rep='''  fun shareLedgerReceipt(entry: com.example.business.BusinessRecord, balance: Double) {
    val debit=entry.kind=="CUSTOMER_DEBIT"
    val date=java.text.SimpleDateFormat("dd MMM yyyy • hh:mm a",java.util.Locale("en","PK")).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(java.util.Date(entry.createdAt))
    ThermalReceiptImage.shareSingleTransactionReceipt(context=context,title=label("Khata Transaction Receipt","کھاتہ لین دین کی رسید"),businessName=businessProfile.businessName,receiptRef="KH-"+entry.id.takeLast(8).uppercase(),partyLabel=label(if(isSupplier) "Supplier" else "Customer",if(isSupplier) "سپلائر" else "گاہک"),partyName=customer.name,transactionLabel=label("Transaction","لین دین"),transactionValue=if(debit) label("Debit / payable","ادھار / واجب الادا") else label("Credit / payment received","جمع / رقم وصول"),amountLabel=label("Amount","رقم"),amount=money(entry.amount),dateLabel=label("Date","تاریخ"),date=date,detailsLabel=label("Details","تفصیل"),details=entry.title,balanceLabel=label("Running balance","مسلسل بقایا"),balance=money(balance),stamp=if(debit) "DUE" else "RECEIVED")
  }'''
s=s.slice(0,a)+rep+s.slice(b)
oldBill='''          val receipt = buildString {
            appendLine(businessProfile.businessName)
            appendLine(label("KHATA BILL RECEIPT", "کھاتہ بل رسید"))
            appendLine(label("Customer: ", "گاہک: ") + customer.name)
            appendLine(label("Bill No: ", "بل نمبر: ") + latestBill.invoiceNumber)
            appendLine(label("Bill total: ", "کل بل: ") + money(latestBill.netTotal()))
            appendLine(label("Received: ", "وصول شدہ: ") + money(latestBill.amountPaid))
            appendLine(label("Bill due: ", "بل بقایا: ") + money(latestBill.remainingBalance))
            appendLine(label("Date: ", "تاریخ: ") + java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(latestBill.dateMillis)))
            appendLine("Stamp: " + if (latestBill.remainingBalance <= 0.0) "PAID" else "DUE")
          }
          ThermalReceiptImage.shareKhataStatement(context, label("Khata Bill Receipt", "کھاتہ بل رسید"), receipt)'''
newBill='''          ThermalReceiptImage.shareSingleTransactionReceipt(context=context,title=label("Khata Bill Receipt","کھاتہ بل رسید"),businessName=businessProfile.businessName,receiptRef=latestBill.invoiceNumber,partyLabel=label("Customer","گاہک"),partyName=customer.name,transactionLabel=label("Transaction","لین دین"),transactionValue=label("Invoice","بل"),amountLabel=label("Bill total","کل بل"),amount=money(latestBill.netTotal()),dateLabel=label("Date","تاریخ"),date=java.text.SimpleDateFormat("dd MMM yyyy",java.util.Locale("en","PK")).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(java.util.Date(latestBill.dateMillis)),detailsLabel=label("Received","وصول شدہ"),details=money(latestBill.amountPaid),balanceLabel=label("Bill due","بل بقایا"),balance=money(latestBill.remainingBalance),stamp=if(latestBill.remainingBalance<=0.0) "PAID" else "DUE")'''
patch("app/src/main/java/com/example/ui/dialogs/PremiumCustomerDetailDialog.kt",oldBill,newBill,"latest Khata bill single receipt")
p.write_text(s,encoding="utf-8")

p=root/"app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt"
old='''                val receipt=buildString { appendLine(state.businessProfile.businessName);appendLine(text("Receipt No: ","رسید نمبر: ")+("RZ-"+SimpleDateFormat("yyMMdd",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(Date(tx.dateMillis))+"-"+tx.id.toString().padStart(4,'0')));appendLine(text("Party: ","پارٹی: ")+selectedRoznamchaParty);appendLine(text("Entry: ","اندراج: ")+if(incoming) text("Cash received","نقد وصولی") else text("Cash paid","نقد ادائیگی"));appendLine(text("Amount: ","رقم: ")+state.money(tx.amount));appendLine(text("Date & time: ","تاریخ اور وقت: ")+stamp);appendLine(text("Account: ","اکاؤنٹ: ")+tx.accountName);appendLine("Stamp: "+if(incoming) "RECEIVED" else "PAID");if(tx.note.isNotBlank()) appendLine(text("Description: ","تفصیل: ")+tx.note) };
                ThermalReceiptImage.shareKhataStatement(receiptContext,text("Roznamcha Receipt","روزنامچہ رسید"),receipt)'''
new='''                val receiptRef="RZ-"+SimpleDateFormat("yyMMdd",Locale.US).apply { timeZone=java.util.TimeZone.getTimeZone("Asia/Karachi") }.format(Date(tx.dateMillis))+"-"+tx.id.toString().padStart(4,'0')
                ThermalReceiptImage.shareSingleTransactionReceipt(context=receiptContext,title=text("Roznamcha Receipt","روزنامچہ رسید"),businessName=state.businessProfile.businessName,receiptRef=receiptRef,partyLabel=text("Party","پارٹی"),partyName=selectedRoznamchaParty,transactionLabel=text("Entry","اندراج"),transactionValue=if(incoming) text("Cash received","نقد وصولی") else text("Cash paid","نقد ادائیگی"),amountLabel=text("Amount","رقم"),amount=state.money(tx.amount),dateLabel=text("Date & time","تاریخ اور وقت"),date=stamp,accountLabel=text("Account","اکاؤنٹ"),account=tx.accountName,detailsLabel=text("Description","تفصیل"),details=tx.note,stamp=if(incoming) "RECEIVED" else "PAID")'''
patch("app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt",old,new,"Roznamcha tapped transaction single receipt")
test='''package com.example
import com.example.util.TransactionReceiptContent
import org.junit.Assert.*
import org.junit.Test
class SingleTransactionReceiptTest {
 @Test fun khataReceiptHasOnlySelectedEntryFields() {
  val s=TransactionReceiptContent.build("Arshad Store","KH-1234","Customer","Ali Traders","Transaction","Cash received","Amount","Rs 1,500","Date","03 Dec 2026",balanceLabel="Running balance",balance="Rs 2,000",stamp="RECEIVED")
  assertTrue(s.contains("KH-1234"));assertTrue(s.contains("Rs 1,500"));assertTrue(s.contains("Stamp: RECEIVED"));assertFalse(s.contains("Previous transaction"));assertEquals(1,s.lines().count{it.startsWith("Receipt No:")})
 }
 @Test fun roznamchaReceiptHasOneEntryNotLedgerHistory() {
  val s=TransactionReceiptContent.build("Arshad Store","RZ-261203-0012","Party","Bilal","Entry","Cash paid","Amount","Rs 700","Date","03 Dec 2026",accountLabel="Account",account="Cash",detailsLabel="Description",details="Fuel",stamp="PAID")
  assertTrue(s.contains("RZ-261203-0012"));assertTrue(s.contains("Fuel"));assertTrue(s.contains("Stamp: PAID"));assertFalse(s.contains("Ledger Statement"));assertEquals(1,s.lines().count{it.startsWith("Receipt No:")})
 }
}
'''
(root/"app/src/test/java/com/example/SingleTransactionReceiptTest.kt").write_text(test,encoding="utf-8")
khata=(root/"app/src/main/java/com/example/ui/dialogs/PremiumCustomerDetailDialog.kt").read_text(encoding="utf-8")
roz=(root/"app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt").read_text(encoding="utf-8")
thermal=(root/"app/src/main/java/com/example/util/ThermalReceiptImage.kt").read_text(encoding="utf-8")
assert "shareSingleTransactionReceipt(" in khata and "shareSingleTransactionReceipt(" in roz
assert "shareKhataStatement(context, label(\"Khata Transaction Receipt\"" not in khata
assert "shareKhataStatement(receiptContext,text(\"Roznamcha Receipt\"" not in roz
assert "legacyThermalBitmap(text(invoice,profile,currency,appLanguage))" in thermal
assert "UUID.randomUUID()" in thermal
print("PASS: single-entry routing, restored Product renderer, unique image paths.")
