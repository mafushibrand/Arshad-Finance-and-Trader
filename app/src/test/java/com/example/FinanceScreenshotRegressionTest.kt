package com.example

import com.example.business.PlannerBudgetPeriods
import com.example.business.RoznamchaArchiveDates
import com.example.data.model.Budget
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import java.time.Instant
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class FinanceScreenshotRegressionTest {
  @Test
  fun archiveReadsProviderAndLegacyDates() {
    val now = millis("2026-12-15T12:00:00Z")
    val modified = millis("2026-12-14T11:00:00Z")

    assertEquals(modified, RoznamchaArchiveDates.normalize(modified, now, now))
    assertEquals(modified, RoznamchaArchiveDates.normalize(modified / 1000, now, now))
    assertEquals(modified, RoznamchaArchiveDates.normalize(modified * 1000, now, now))
  }

  @Test
  fun archiveUsesStoredCreationDateWhenProviderDateIsMissing() {
    val now = millis("2026-12-15T12:00:00Z")
    val created = millis("2026-12-14T11:00:00Z")

    assertEquals(created, RoznamchaArchiveDates.normalize(0, created, now))
    assertEquals(now, RoznamchaArchiveDates.normalize(Long.MAX_VALUE, -1, now))
  }

  @Test
  fun plannerOnlyCountsExpensesInsideEachBudgetPeriod() {
    val now = millis("2026-12-15T12:00:00Z")
    val budgets = listOf("Weekly", "Monthly", "Yearly").map { period ->
      Budget(category = "Food", limitAmount = 100.0, period = period)
    }
    val transactions = listOf(
      transaction("2026-12-14T00:00:00Z", 10.0),
      transaction("2026-12-13T23:59:59Z", 20.0),
      transaction("2026-11-30T23:59:59Z", 30.0),
      transaction("2025-12-31T23:59:59Z", 40.0),
      transaction("2026-12-16T00:00:00Z", 50.0),
      transaction("2026-12-15T08:00:00Z", 60.0).copy(type = TransactionType.INCOME),
      transaction("2026-12-15T08:00:00Z", 70.0).copy(category = "Fuel")
    )

    val updated = PlannerBudgetPeriods.currentSpending(budgets, transactions, now, TimeZone.getTimeZone("UTC"))

    assertEquals(listOf(10.0, 30.0, 60.0), updated.map(Budget::spentAmount))
    assertEquals(listOf(updated[1]), PlannerBudgetPeriods.monthlyBudgets(updated))
  }

  private fun millis(value: String) = Instant.parse(value).toEpochMilli()

  private fun transaction(date: String, amount: Double) = Transaction(
    title = "Purchase",
    amount = amount,
    type = TransactionType.EXPENSE,
    category = " food ",
    icon = "",
    accountName = "Cash",
    dateMillis = millis(date)
  )
}
