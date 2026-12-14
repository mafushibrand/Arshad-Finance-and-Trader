package com.example.ui.screens

import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsExpensePresentationTest {
  private fun expense(title: String, amount: Double, date: Long = 0L) = Transaction(
    title = title,
    amount = amount,
    type = TransactionType.EXPENSE,
    category = "General",
    icon = "",
    accountName = "Cash",
    dateMillis = date
  )

  @Test fun topExpensesExcludeZeroNegativeAndNonFiniteAmounts() {
    val rows = listOf(
      expense("Valid", 250.0),
      expense("Zero", 0.0),
      expense("Negative", -50.0),
      expense("NaN", Double.NaN),
      expense("Infinite", Double.POSITIVE_INFINITY)
    )
    assertEquals(listOf("Valid"), StatsExpensePresentation.topTransactions(rows).map { it.title })
  }

  @Test fun topExpensesSortByAmountThenMostRecentAndRespectLimit() {
    val rows = listOf(
      expense("Older 500", 500.0, 10L),
      expense("Newer 500", 500.0, 20L),
      expense("Largest", 900.0, 1L),
      expense("Fourth", 100.0, 1L),
      expense("Fifth", 50.0, 1L)
    )
    assertEquals(
      listOf("Largest", "Newer 500", "Older 500", "Fourth"),
      StatsExpensePresentation.topTransactions(rows).map { it.title }
    )
    assertEquals(2, StatsExpensePresentation.topTransactions(rows, 2).size)
    assertEquals(0, StatsExpensePresentation.topTransactions(rows, -1).size)
  }
}
