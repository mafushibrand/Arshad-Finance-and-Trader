package com.example
import com.example.business.PaymentReminderCopy
import org.junit.Assert.*
import org.junit.Test
class PaymentReminderCopyTest {
 @Test fun urduReminderUsesRespectedAddressAndRecordedAmount() {
  val text=PaymentReminderCopy.message("Ali Traders",50000.0,"Rs","Arshad Store","TEST PHONE","03 Dec 2026",true)
  assertTrue(text.contains("محترم Ali Traders"));assertTrue(text.contains("Rs 50,000.00"));assertTrue(text.contains("Arshad Store"))
 }
 @Test fun englishReminderUsesRespectedAndRecordedAmount() {
  val text=PaymentReminderCopy.message("Ali Traders",10000.0,"Rs","Arshad Store","TEST PHONE","03 Dec 2026",false)
  assertTrue(text.contains("Dear Ali Traders"));assertTrue(text.contains("Rs 10,000.00"));assertTrue(text.contains("outstanding balance of Rs 10,000.00 on your account"))
 }
 @Test fun urduSupplierReminderStatesPayableDirection() {
  val text=PaymentReminderCopy.message("ABC Suppliers",7500.0,"Rs","Arshad Store","TEST PHONE","03 Dec 2026",true,true)
  assertTrue(text.contains("ہمیں آپ کو Rs 7,500.00 ادا کرنا ہے"))
 }
 @Test fun supplierReminderStatesBusinessPayable() {
  val text=PaymentReminderCopy.message("ABC Suppliers",7500.0,"Rs","Arshad Store","TEST PHONE","03 Dec 2026",false,true)
  assertTrue(text.contains("we owe you Rs 7,500.00"))
 }
 @Test fun promiseAppearsInBothLanguages() {
  val date = 1797465600000L
  val en = PaymentReminderCopy.message("Ali", 500.0, "Rs", "Shop", "", "16 Dec 2026", false, promisedDate = date)
  val ur = PaymentReminderCopy.message("Ali", 500.0, "Rs", "Shop", "", "16 Dec 2026", true, promisedDate = date)
  assertTrue(en.contains("Promised payment date: 17 Dec 2026"))
  assertTrue(ur.contains("ادائیگی کی وعدہ شدہ تاریخ: 17 Dec 2026"))
 }
 @Test fun messagesKeepShopInformationAndBrandingInFooter() {
  val text = PaymentReminderCopy.message("Customer", 250.0, "Rs", "Demo Shop", "", "17 Dec 2026", false)
  assertTrue(text.startsWith("Dear "))
  assertTrue(text.contains("Demo Shop"))
  assertTrue(text.endsWith("${com.example.business.AppBrand.name}\n${com.example.business.AppBrand.contact}"))
 }
 @Test fun dateBecomesDueAtKarachiMidnight() {
  val date = 1797465600000L
  assertFalse(com.example.business.PaymentPromise.isDue(date, date - 5 * 3600000L - 1L))
  assertTrue(com.example.business.PaymentPromise.isDue(date, date - 5 * 3600000L))
 }
}
