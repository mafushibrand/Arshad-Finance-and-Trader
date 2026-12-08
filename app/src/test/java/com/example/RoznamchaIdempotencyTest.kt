package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.business.BusinessCore
import com.example.business.BusinessSchema
import com.example.data.local.FinanceDatabase
import com.example.data.model.Account
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
class RoznamchaIdempotencyTest {
  private val context: Context = ApplicationProvider.getApplicationContext()

  @Test fun repeatedSaveWithSameRequestIdPostsOneTransactionAndOneBalanceChange() = runBlocking {
    val db = Room.inMemoryDatabaseBuilder(context, FinanceDatabase::class.java)
      .addCallback(BusinessSchema.callback).build()
    try {
      val accountId = db.financeDao().insertAccount(Account(name="Cash", accountType="Cash", balance=1000.0, accountNumber=""))
      val core = BusinessCore(db)
      repeat(2) {
        core.roznamchaEntry(125.0, false, 1_700_000_000_000L, "Shop expense", accountId, "owner", "Vendor A", "test-request-001")
      }
      val rows = db.financeDao().getTransactionsByReference("ROZNAMCHA/test-request-001")
      assertEquals(1, rows.size)
      assertEquals(875.0, db.financeDao().getAllAccountsList().single().balance, 0.000001)
    } finally { db.close() }
  }
}
