package com.example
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
 @Test fun urduSupplierReminderStatesPayableDirection() {
  val text=PaymentReminderCopy.message("ABC Suppliers",7500.0,"Rs","Arshad Store","03001234567","03 Dec 2026",true,true)
  assertTrue(text.contains("آپ کو ہماری طرف سے مبلغ Rs 7,500.00 ادا کرنا باقی ہے"))
 }
 @Test fun supplierReminderStatesBusinessPayable() {
  val text=PaymentReminderCopy.message("ABC Suppliers",7500.0,"Rs","Arshad Store","03001234567","03 Dec 2026",false,true)
  assertTrue(text.contains("our business has an outstanding payable of Rs 7,500.00 to you"))
 }
}
