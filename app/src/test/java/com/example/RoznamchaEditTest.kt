package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FinanceDatabase
import com.example.data.model.Account
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
class RoznamchaEditTest {
  @Test fun editEntryUpdatesPartyAndReconcilesCashBalance()=runBlocking {
    val context=ApplicationProvider.getApplicationContext<Context>()
    val db=Room.inMemoryDatabaseBuilder(context,FinanceDatabase::class.java).allowMainThreadQueries().build()
    try {
      val dao=db.financeDao()
      val repository=FinanceRepository(dao,db)
      val accountId=dao.insertAccount(Account(name="Cash",accountType="Cash In Hand",balance=0.0,accountNumber="TEST-CASH"))
      val id=repository.recordTransactionAtomically(Transaction(title="Cash In",amount=100.0,type=TransactionType.INCOME,category="Roznamcha",icon="💰",accountName="Cash",recipientInfo="Ali"))
      assertEquals(100.0,dao.getAllAccountsList().first { it.id==accountId }.balance,0.001)
      val original=dao.getTransactionById(id)!!
      repository.updateTransactionAtomically(original.copy(amount=175.0,recipientInfo="Ahmed",note="Updated client payment"))
      val edited=dao.getTransactionById(id)!!
      assertEquals("Ahmed",edited.recipientInfo)
      assertEquals(175.0,edited.amount,0.001)
      assertEquals(175.0,dao.getAllAccountsList().first { it.id==accountId }.balance,0.001)
    } finally { db.close() }
  }
}
