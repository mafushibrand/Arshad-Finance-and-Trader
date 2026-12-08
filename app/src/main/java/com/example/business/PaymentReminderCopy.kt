package com.example.business
import java.util.Locale
object PaymentReminderCopy {
 fun message(partyName:String,amount:Double,currency:String,businessName:String,businessPhone:String,date:String,isUrdu:Boolean,isSupplier:Boolean=false):String {
  val formatted=String.format(Locale.US,"%s %,.2f",currency,amount)
  val name=partyName.ifBlank { if(isUrdu) "محترم صارف" else "Valued Customer" }
  return if(isUrdu) {
   val due=if(isSupplier) "ہمارے ریکارڈ کے مطابق آپ کو ہماری طرف سے مبلغ $formatted ادا کرنا باقی ہے۔" else "ہمارے ریکارڈ کے مطابق آپ کے کھاتے میں مبلغ $formatted واجب الادا ہے۔"
   "محترم جناب $name صاحب، السلام علیکم۔\n\n$due\nبراہِ کرم اپنی سہولت کے مطابق ادائیگی فرما دیں۔ اگر آپ ادائیگی کر چکے ہیں تو اس پیغام کو نظر انداز فرمائیں۔\n\nتعاون کا شکریہ۔\n$businessName\nرابطہ: $businessPhone\nتاریخ: $date"
  } else {
   val due=if(isSupplier) "According to our records, our business has an outstanding payable of $formatted to you." else "According to our records, an amount of $formatted is outstanding on your account."
   "Respected $name,\n\n$due Please arrange the payment at your convenience. If you have already settled this amount, kindly disregard this reminder.\n\nThank you for your cooperation.\n$businessName\nContact: $businessPhone\nDate: $date"
  }
 }
}
