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

}
