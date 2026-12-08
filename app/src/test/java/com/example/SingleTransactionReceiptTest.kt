package com.example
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
