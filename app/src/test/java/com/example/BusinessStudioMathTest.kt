package com.example
import com.example.ui.screens.StudioLine
import com.example.ui.screens.StudioMath
import com.example.ui.screens.StudioBillStatus
import com.example.ui.screens.StudioDocumentMath
import org.junit.Assert.*
import org.junit.Test
class BusinessStudioMathTest {
 @Test fun lineTotalsAndAdvanceDueAreCalculated() {
  val total=StudioMath.total(listOf(StudioLine("Rice","2","150"),StudioLine("Oil","3","400")))
  assertEquals(1500.0,total,0.001);assertEquals(1000.0,StudioMath.due(total,500.0),0.001)
 }
 @Test fun advanceCannotMakeDueNegative() { assertEquals(0.0,StudioMath.due(1200.0,1500.0),0.001) }
 @Test fun billStatusFollowsAmountReceived() {
  assertEquals("UNPAID",StudioBillStatus.from(1000.0,0.0))
  assertEquals("PARTIAL",StudioBillStatus.from(1000.0,250.0))
  assertEquals("PAID",StudioBillStatus.from(1000.0,1000.0))
  assertEquals("PAID",StudioBillStatus.from(1000.0,1200.0))
 }

 @Test fun negativeAndInvalidLineValuesCannotReduceValidItems() {
  val total=StudioMath.total(listOf(
   StudioLine("Valid","2","100"),
   StudioLine("Negative quantity","-5","100"),
   StudioLine("Negative rate","2","-100"),
   StudioLine("Invalid quantity","not-a-number","900"),
   StudioLine("Infinite rate","1","Infinity")
  ))
  assertEquals(200.0,total,0.001)
 }
 @Test fun documentTotalsClampInvalidDiscountAndTaxInputs() {
  val totals=StudioDocumentMath.calculate(listOf(StudioLine("Item","2","100")),Double.NaN,Double.POSITIVE_INFINITY)
  assertEquals(200.0,totals.subtotal,0.001)
  assertEquals(0.0,totals.discount,0.001)
  assertEquals(0.0,totals.tax,0.001)
  assertEquals(200.0,totals.grandTotal,0.001)
 }

 @Test fun exportedLineTotalSanitizationRejectsNegativeAndNonFiniteValues() {
  assertEquals(0.0,StudioLine("negative","-2","50").total(),0.001)
  assertEquals(0.0,StudioLine("bad quantity","NaN","50").total(),0.001)
  assertEquals(0.0,StudioLine("infinite rate","2","Infinity").total(),0.001)
  assertEquals(150.0,StudioLine("valid","3","50").total(),0.001)
 }

}
