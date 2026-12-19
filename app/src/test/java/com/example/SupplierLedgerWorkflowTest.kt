package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.business.BusinessSchema
import com.example.business.CustomerLedger
import com.example.data.local.FinanceDatabase
import com.example.data.model.Account
import com.example.data.model.Customer
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class SupplierLedgerWorkflowTest {
  private fun database()=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<android.content.Context>(),FinanceDatabase::class.java).addCallback(BusinessSchema.callback).build()

  @Test fun supplierPurchaseAndPaymentUpdateLedgerAndCashAtomically()= runBlocking {
    val db=database();try {
      val dao=db.financeDao();val repo=FinanceRepository(dao,db)
      val cash=dao.insertAccount(Account(name="Cash Counter",accountType="Cash In Hand",balance=500.0,accountNumber="CASH"))
      val supplier=repo.saveCustomerAtomically(Customer(name="Wholesale Supplier",detailsJson=JSONObject().put("partyRole","SUPPLIER").toString()))
      val afterBill=repo.recordSupplierBillAtomically(supplier.id,250.0,"Stock purchase bill")
      assertEquals(250.0,afterBill.currentBalance,0.0)
      assertEquals(250.0,CustomerLedger.balance(db,supplier.id),0.0)
      val afterPayment=repo.paySupplierAtomically(supplier.id,100.0,"Paid by cash")
      assertEquals(150.0,afterPayment.currentBalance,0.0)
      assertEquals(150.0,CustomerLedger.balance(db,supplier.id),0.0)
      assertEquals(400.0,dao.getAllAccountsList().single { it.id==cash }.balance,0.0)
      val payment=dao.getAllTransactions().first().single()
      assertEquals("Supplier payment",payment.category)
      assertEquals(100.0,payment.amount,0.0)
      assertEquals(com.example.data.model.TransactionType.EXPENSE,payment.type)
    } finally {db.close()}
  }

  @Test fun supplierCannotBeOverpaidAndCustomerCannotUseSupplierActions()= runBlocking {
    val db=database();try {
      val dao=db.financeDao();val repo=FinanceRepository(dao,db)
      dao.insertAccount(Account(name="Cash",accountType="Cash",balance=100.0,accountNumber="C"))
      val supplier=repo.saveCustomerAtomically(Customer(name="Supplier",detailsJson=JSONObject().put("partyRole","SUPPLIER").toString()))
      repo.recordSupplierBillAtomically(supplier.id,40.0,"Bill")
      assertTrue(runCatching {repo.paySupplierAtomically(supplier.id,50.0,"Overpay")}.isFailure)
      assertEquals(100.0,dao.getAllAccountsList().single().balance,0.0)
      assertEquals(40.0,dao.getCustomerById(supplier.id)!!.currentBalance,0.0)
      val customer=repo.saveCustomerAtomically(Customer(name="Customer"))
      assertTrue(runCatching {repo.recordSupplierBillAtomically(customer.id,10.0,"Wrong role")}.isFailure)
      assertTrue(runCatching {repo.paySupplierAtomically(customer.id,1.0,"Wrong role")}.isFailure)
    } finally {db.close()}
  }
  @Test fun supplierPaymentCannotOverdrawCashAccount() = runBlocking {
    val db=database();try {
      val dao=db.financeDao();val repo=FinanceRepository(dao,db)
      val cash=dao.insertAccount(Account(name="Cash Drawer",accountType="Cash",balance=20.0,accountNumber="LOW-CASH"))
      val supplier=repo.saveCustomerAtomically(Customer(name="Cash Limited Supplier",detailsJson=JSONObject().put("partyRole","SUPPLIER").toString()))
      repo.recordSupplierBillAtomically(supplier.id,80.0,"Credit purchase")
      assertTrue(runCatching {repo.paySupplierAtomically(supplier.id,40.0,"Insufficient cash")}.isFailure)
      assertEquals(20.0,dao.getAllAccountsList().single {it.id==cash}.balance,0.0)
      assertEquals(80.0,dao.getCustomerById(supplier.id)!!.currentBalance,0.0)
    } finally {db.close()}
  }

}
