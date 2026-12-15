package com.example.business

import com.example.data.model.Budget
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

internal object PlannerBudgetPeriods {
  private fun period(value: String) = when (value.trim().lowercase(Locale.ROOT)) {
    "weekly" -> "weekly"
    "yearly" -> "yearly"
    else -> "monthly"
  }

  fun currentSpending(budgets: List<Budget>, transactions: List<Transaction>, now: Long,
    zone: TimeZone = TimeZone.getDefault()): List<Budget> {
    val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
    val spending = budgets.map { period(it.period) }.distinct().associateWith { period ->
      val start = Calendar.getInstance(zone).apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        when (period) {
          "weekly" -> add(Calendar.DAY_OF_MONTH, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
          "yearly" -> set(Calendar.DAY_OF_YEAR, 1)
          else -> set(Calendar.DAY_OF_MONTH, 1)
        }
      }.timeInMillis
      expenses.asSequence().filter { it.dateMillis in start..now }
        .groupingBy { it.category.trim().lowercase(Locale.ROOT) }.fold(0.0) { sum, entry -> sum + entry.amount }
    }
    return budgets.map { budget ->
      val amount = spending[period(budget.period)]?.get(budget.category.trim().lowercase(Locale.ROOT)) ?: 0.0
      budget.copy(spentAmount = amount)
    }
  }

  fun monthlyBudgets(budgets: List<Budget>): List<Budget> = budgets.filter { period(it.period) == "monthly" }
}
