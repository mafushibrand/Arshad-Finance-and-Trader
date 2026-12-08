package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.business.BusinessSchema
import com.example.data.local.FinanceDatabase
import com.example.data.model.Account
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
class AccountManagementWorkflowTest {
  @Test fun renamingAccountKeepsItsHistoryAndTransferReferences() = runBlocking {
    val db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<android.content.Context>(),FinanceDatabase::class.java).addCallback(BusinessSchema.callback).allowMainThreadQueries().build()
    try {
      val dao=db.financeDao();val repo=FinanceRepository(dao,db)
      val cashId=dao.insertAccount(Account(name="Cash",accountType="Cash",balance=100.0,accountNumber="C"))
      dao.insertAccount(Account(name="Bank",accountType="Bank",balance=0.0,accountNumber="B"))
      repo.recordTransactionAtomically(Transaction(title="Transfer",amount=25.0,type=TransactionType.TRANSFER,category="Transfer & Remittance",icon="🔁",accountName="Cash",recipientInfo="Bank"))
      val cash=dao.getAllAccountsList().first { it.id==cashId }
      repo.updateAccount(cash.copy(name="Main Cash"))
      val saved=dao.getAllTransactionsList().single()
      assertEquals("Main Cash",saved.accountName)
      assertEquals("Bank",saved.recipientInfo)
      assertEquals(75.0,dao.getAllAccountsList().first { it.id==cashId }.balance,0.0)
      assertTrue(runCatching { repo.deleteAccount(dao.getAllAccountsList().first { it.id==cashId }) }.isFailure)
    } finally { db.close() }
  }

  @Test fun emptyAccountCanBeDeleted() = runBlocking {
    val db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<android.content.Context>(),FinanceDatabase::class.java).addCallback(BusinessSchema.callback).allowMainThreadQueries().build()
    try {
      val dao=db.financeDao();val repo=FinanceRepository(dao,db)
      val id=dao.insertAccount(Account(name="Unused Wallet",accountType="Wallet",balance=0.0,accountNumber="W"))
      repo.deleteAccount(dao.getAllAccountsList().first { it.id==id })
      assertTrue(dao.getAllAccountsList().none { it.id==id })
    } finally { db.close() }
  }
}
