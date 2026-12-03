from pathlib import Path
import sys
root=Path(sys.argv[1])
def patch(rel,old,new,label):
 p=root/rel;s=p.read_text(encoding="utf-8")
 if old in s:s=s.replace(old,new,1)
 elif new not in s:raise SystemExit("Missing patch anchor: "+label)
 p.write_text(s,encoding="utf-8");print("PATCH",label)

copy="""package com.example.business
import java.util.Locale
object PaymentReminderCopy {
 fun message(partyName:String,amount:Double,currency:String,businessName:String,businessPhone:String,date:String,isUrdu:Boolean,isSupplier:Boolean=false):String {
  val formatted=String.format(Locale.US,"%s %,.2f",currency,amount)
  val name=partyName.ifBlank { if(isUrdu) "محترم صارف" else "Valued Customer" }
  return if(isUrdu) {
   val due=if(isSupplier) "ہمارے ریکارڈ کے مطابق آپ کے کھاتے میں ہماری طرف سے مبلغ $formatted واجب الادا ہے۔" else "ہمارے ریکارڈ کے مطابق آپ کے کھاتے میں مبلغ $formatted واجب الادا ہے۔"
   "محترم جناب $name صاحب، السلام علیکم۔\\\\n\\\\n$due\\\\nبراہِ کرم اپنی سہولت کے مطابق ادائیگی فرما دیں۔ اگر آپ ادائیگی کر چکے ہیں تو اس پیغام کو نظر انداز فرمائیں۔\\\\n\\\\nتعاون کا شکریہ۔\\\\n$businessName\\\\nرابطہ: $businessPhone\\\\nتاریخ: $date"
  } else {
   val due=if(isSupplier) "According to our records, an amount of $formatted is payable by our business to you." else "According to our records, an amount of $formatted is outstanding on your account."
   "Respected $name,\\\\n\\\\n$due Please arrange the payment at your convenience. If you have already settled this amount, kindly disregard this reminder.\\\\n\\\\nThank you for your cooperation.\\\\n$businessName\\\\nContact: $businessPhone\\\\nDate: $date"
  }
 }
}
"""
p=root/"app/src/main/java/com/example/business/PaymentReminderCopy.kt";p.parent.mkdir(parents=True,exist_ok=True);p.write_text(copy,encoding="utf-8")
p=root/"app/src/main/java/com/example/util/ThermalReceiptImage.kt";s=p.read_text(encoding="utf-8")
if "import com.example.business.PaymentReminderCopy" not in s:s=s.replace("import com.example.data.model.Invoice","import com.example.data.model.Invoice\\nimport com.example.business.PaymentReminderCopy",1)
marker="  fun shareKhataStatement(context: Context, title: String, statement: String) {"
method="""  /** Branded reminder card for WhatsApp; includes a caption and a shareable image. */
  fun sharePaymentReminder(context:Context,profile:BusinessProfile,partyName:String,amount:Double,currency:String,isUrdu:Boolean,isSupplier:Boolean=false) {
    val date=SimpleDateFormat("dd MMM yyyy",Locale("en","PK")).apply { timeZone=TimeZone.getTimeZone("Asia/Karachi") }.format(Date())
    val caption=PaymentReminderCopy.message(partyName,amount,currency,profile.businessName,profile.phone,date,isUrdu,isSupplier)
    val width=1080;val height=1320;val bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(bmp);canvas.drawColor(Color.rgb(246,248,251))
    val header=Paint(Paint.ANTI_ALIAS_FLAG).apply { shader=LinearGradient(0f,0f,width.toFloat(),380f,intArrayOf(Color.rgb(10,78,92),Color.rgb(20,130,112)),null,Shader.TileMode.CLAMP) }
    canvas.drawRect(0f,0f,width.toFloat(),390f,header)
    val white=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.WHITE };canvas.drawRoundRect(RectF(52f,300f,width-52f,height-72f),42f,42f,white)
    val title=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.WHITE;textSize=48f;typeface=Typeface.create("sans-serif",Typeface.BOLD) }
    val brand=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.WHITE;textSize=35f;typeface=Typeface.create("sans-serif",Typeface.BOLD) }
    val sub=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(220,245,240);textSize=27f }
    val body=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(43,55,60);textSize=34f;typeface=Typeface.create("sans-serif",Typeface.NORMAL) }
    val label=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(100,116,124);textSize=25f;typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL) }
    val amountPaint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(10,94,85);textSize=64f;typeface=Typeface.create("sans-serif",Typeface.BOLD) }
    val direction=if(isUrdu) android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL else android.text.TextDirectionHeuristics.LTR
    fun block(value:String,paint:TextPaint,x:Float,y:Float,w:Int):Int {
      val l=StaticLayout.Builder.obtain(value,0,value.length,paint,w).setAlignment(Layout.Alignment.ALIGN_NORMAL).setTextDirection(direction).setIncludePad(true).setLineSpacing(10f,1.12f).build()
      canvas.save();canvas.translate(x,y);l.draw(canvas);canvas.restore();return l.height
    }
    var logo:Bitmap?=null
    if(profile.logoImageUri.isNotBlank()) logo=runCatching { context.contentResolver.openInputStream(Uri.parse(profile.logoImageUri))?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
    if(logo!=null) { canvas.drawRoundRect(RectF(66f,60f,190f,184f),24f,24f,white);canvas.drawBitmap(logo!!,null,RectF(78f,72f,178f,172f),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG));logo!!.recycle() }
    else canvas.drawRoundRect(RectF(66f,60f,190f,184f),24f,24f,white)
    canvas.drawText(profile.businessName.take(34),220f,112f,brand)
    if(profile.phone.isNotBlank()) canvas.drawText(profile.phone,220f,162f,sub)
    block(if(isUrdu) "ادائیگی کی یاد دہانی" else "PAYMENT REMINDER",title,66f,218f,width-132)
    val name=partyName.ifBlank { if(isUrdu) "محترم صارف" else "Valued Customer" }
    block((if(isUrdu) "محترم جناب " else "Respected ")+name,body,100f,360f,width-200)
    block(if(isUrdu) "ہمارے ریکارڈ کے مطابق درج ذیل رقم کھاتے میں واجب الادا ہے" else "According to our records, the following amount is outstanding",label,100f,465f,width-200)
    val amountBox=RectF(92f,570f,width-92f,760f);val amountBg=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.rgb(229,245,240) };canvas.drawRoundRect(amountBox,30f,30f,amountBg)
    block(if(isUrdu) "واجب الادا رقم" else "OUTSTANDING AMOUNT",label,130f,600f,width-260)
    block(String.format(Locale.US,"%s %,.2f",currency,amount),amountPaint,130f,650f,width-260)
    block(if(isUrdu) "براہِ کرم اپنی سہولت کے مطابق ادائیگی فرما دیں۔ اگر ادائیگی ہو چکی ہے تو اس پیغام کو نظر انداز فرمائیں۔" else "Kindly arrange payment at your convenience. If already paid, please disregard this reminder.",body,100f,815f,width-200)
    val footer=height-190f;block(profile.businessName,brand,100f,footer,width-200)
    if(profile.address.isNotBlank()) block(profile.address,label,100f,footer+54f,width-200)
    if(profile.phone.isNotBlank()) block((if(isUrdu) "رابطہ: " else "Contact: ")+profile.phone,label,100f,footer+96f,width-200)
    val folder=File(context.cacheDir,"payment-reminders").apply { mkdirs() };val image=File(folder,"Reminder_"+System.currentTimeMillis()+"_"+UUID.randomUUID()+".png")
    try { image.outputStream().use { out -> check(bmp.compress(Bitmap.CompressFormat.PNG,100,out)) { "Reminder image creation failed" } } } finally { bmp.recycle() }
    val uri=FileProvider.getUriForFile(context,"\\\${context.packageName}.fileprovider",image)
    val send=Intent(Intent.ACTION_SEND).apply { type="image/png";putExtra(Intent.EXTRA_STREAM,uri);putExtra(Intent.EXTRA_TEXT,caption);clipData=android.content.ClipData.newUri(context.contentResolver,"Payment reminder card",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    context.startActivity(Intent.createChooser(send,if(isUrdu) "ادائیگی کی یاد دہانی شیئر کریں" else "Share payment reminder").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    Toast.makeText(context,if(isUrdu) "خوبصورت یاددہانی کارڈ تیار ہے" else "Branded reminder card is ready",Toast.LENGTH_SHORT).show()
  }

"""
if "fun sharePaymentReminder(" not in s:
 if marker not in s:raise SystemExit("Thermal insertion anchor missing")
 s=s.replace(marker,method+marker,1)
p.write_text(s,encoding="utf-8")

p=root/"app/src/main/java/com/example/ui/dialogs/PremiumCustomerDetailDialog.kt";s=p.read_text(encoding="utf-8")
start=s.find('    if(customer.currentBalance > .000001 && customer.phone.isNotBlank()) OutlinedButton(onClick = {');end=s.find('\\n    if(isSupplier) {',start)
if start<0 or end<0:raise SystemExit("Khata reminder block not found")
rep='''    if(customer.currentBalance > .000001 && customer.phone.isNotBlank()) OutlinedButton(onClick = {
      ThermalReceiptImage.sharePaymentReminder(context,businessProfile,customer.name,kotlin.math.abs(customer.currentBalance),currencySymbol,urdu,isSupplier)
    },modifier=Modifier.fillMaxWidth().height(50.dp)) { Icon(Icons.Default.NotificationsActive,null); Spacer(Modifier.width(8.dp)); Text(label(if(isSupplier) "Send supplier payment reminder" else "Send payment reminder",if(isSupplier) "سپلائر ادائیگی کی یاد دہانی بھیجیں" else "ادائیگی کی یاد دہانی بھیجیں")) }'''
s=s[:start]+rep+s[end:];p.write_text(s,encoding="utf-8")

p=root/"app/src/main/java/com/example/ui/screens/BusinessOperationsScreen.kt";s=p.read_text(encoding="utf-8")
start=s.find('          if(due>0 && masterData.optString("phone").isNotBlank()) Button(onClick={');end=s.find('\\n          OutlinedButton(onClick={',start)
if start<0 or end<0:raise SystemExit("Roznamcha reminder block not found")
rep='''          if(due>0 && masterData.optString("phone").isNotBlank()) Button(onClick={
            ThermalReceiptImage.sharePaymentReminder(receiptContext,state.businessProfile,selectedRoznamchaParty,kotlin.math.abs(due),state.currencySymbol,state.appLanguage==com.example.data.model.AppLanguage.URDU,false)
          },modifier=Modifier.weight(1f)) { Icon(Icons.Default.NotificationsActive,null); Spacer(Modifier.width(5.dp)); Text(text("Reminder","یاد دہانی")) }'''
s=s[:start]+rep+s[end:];p.write_text(s,encoding="utf-8")

test="""package com.example
import com.example.business.PaymentReminderCopy
import org.junit.Assert.*
import org.junit.Test
class PaymentReminderCopyTest {
 @Test fun urduReminderUsesRespectedAddressAndRecordedAmount() {
  val text=PaymentReminderCopy.message("Ali Traders",50000.0,"Rs","Arshad Store","03001234567","03 Dec 2026",true)
  assertTrue(text.contains("محترم جناب Ali Traders صاحب"));assertTrue(text.contains("Rs 50,000.00"));assertTrue(text.contains("Arshad Store"))
 }
 @Test fun englishReminderUsesRespectedAndRecordedAmount() {
  val text=PaymentReminderCopy.message("Ali Traders",10000.0,"Rs","Arshad Store","03001234567","03 Dec 2026",false)
  assertTrue(text.contains("Respected Ali Traders"));assertTrue(text.contains("Rs 10,000.00"));assertTrue(text.contains("outstanding on your account"))
 }
 @Test fun supplierReminderStatesBusinessPayable() {
  val text=PaymentReminderCopy.message("ABC Suppliers",7500.0,"Rs","Arshad Store","03001234567","03 Dec 2026",false,true)
  assertTrue(text.contains("payable by our business to you"))
 }
}
"""
p=root/"app/src/test/java/com/example/PaymentReminderCopyTest.kt";p.parent.mkdir(parents=True,exist_ok=True);p.write_text(test,encoding="utf-8")
print("PASS: branded reminder image and bilingual reminder copy wired into Khata and Roznamcha.")
