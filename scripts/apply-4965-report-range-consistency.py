from pathlib import Path
import sys

root=Path(sys.argv[1])
report_path=root/"app/src/main/java/com/example/ui/screens/BusinessReportDetails.kt"
report=report_path.read_text(encoding="utf-8")

if "internal object ReportDateRangeSpec" not in report:
    marker="@Composable\ninternal fun BusinessReportDetails"
    spec="""internal object ReportDateRangeSpec {
  const val DAY_MILLIS = 86_400_000L
  fun cutoff(now: Long, days: Int): Long =
    if (days <= 0) 0L else (now - days.toLong() * DAY_MILLIS).coerceAtLeast(0L)
  fun includes(timestamp: Long, cutoff: Long): Boolean = timestamp >= cutoff
}

"""
    if marker not in report:
        raise SystemExit("BusinessReportDetails composable marker missing")
    report=report.replace(marker,spec+"@Composable\ninternal fun BusinessReportDetails",1)

report=report.replace("import com.example.data.model.Invoice\n","")
report=report.replace(
    "internal fun BusinessReportDetails(state:FinanceUiState,sales:List<Invoice>,start:Long) {",
    "internal fun BusinessReportDetails(state:FinanceUiState) {",
    1
)
old="""  val reportCutoff = if (reportRangeDays == 0) start else maxOf(start, System.currentTimeMillis() - reportRangeDays.toLong() * 86400000L)
  val reportSales = sales.filter { reportRangeDays == 0 || it.dateMillis >= reportCutoff }"""
new="""  val reportCutoff = ReportDateRangeSpec.cutoff(System.currentTimeMillis(),reportRangeDays)
  val reportSales = state.invoices.filter { ReportDateRangeSpec.includes(it.dateMillis,reportCutoff) }"""
if old not in report:
    raise SystemExit("Detailed report date range calculation block missing")
report=report.replace(old,new,1)
report=report.replace(
    "state.invoices.filter{it.remainingBalance>0&&(reportRangeDays==0||it.dateMillis>=reportCutoff)}",
    "state.invoices.filter{it.remainingBalance>0&&ReportDateRangeSpec.includes(it.dateMillis,reportCutoff)}"
)
report=report.replace("it.createdAt>=reportCutoff","ReportDateRangeSpec.includes(it.createdAt,reportCutoff)")
report=report.replace("it.createdAt >= reportCutoff","ReportDateRangeSpec.includes(it.createdAt,reportCutoff)")
report=report.replace(
    'state.businessRecords.filter {it.kind=="APPOINTMENT"&&JSONObject(it.payload).has("start")}',
    'state.businessRecords.filter {it.kind=="APPOINTMENT"&&ReportDateRangeSpec.includes(it.createdAt,reportCutoff)&&JSONObject(it.payload).has("start")}'
)
report_path.write_text(report,encoding="utf-8")

stats_path=root/"app/src/main/java/com/example/ui/screens/PremiumStatsScreen.kt"
stats=stats_path.read_text(encoding="utf-8")
old_call="BusinessReportDetails(uiState,sales,start)"
if old_call not in stats:
    raise SystemExit("BusinessReportDetails call site missing")
stats=stats.replace(old_call,"BusinessReportDetails(uiState)",1)
stats_path.write_text(stats,encoding="utf-8")

test_path=root/"app/src/test/java/com/example/ui/screens/ReportDateRangeSpecTest.kt"
test_path.parent.mkdir(parents=True,exist_ok=True)
test_path.write_text("""package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportDateRangeSpecTest {
  @Test fun allDatesStartsAtEpochInsteadOfInheritingDashboardFilter() {
    assertEquals(0L, ReportDateRangeSpec.cutoff(20_000_000_000L, 0))
  }

  @Test fun presetRangeUsesTheRequestedNumberOfDays() {
    val now = 20_000_000_000L
    assertEquals(now - 7L * ReportDateRangeSpec.DAY_MILLIS, ReportDateRangeSpec.cutoff(now, 7))
    assertEquals(now - 30L * ReportDateRangeSpec.DAY_MILLIS, ReportDateRangeSpec.cutoff(now, 30))
  }

  @Test fun reportRowsRespectInclusiveStartBoundary() {
    val cutoff = 1_000_000L
    assertFalse(ReportDateRangeSpec.includes(cutoff - 1, cutoff))
    assertTrue(ReportDateRangeSpec.includes(cutoff, cutoff))
    assertTrue(ReportDateRangeSpec.includes(cutoff + 1, cutoff))
  }
}
""",encoding="utf-8")
print("Made detailed-report All dates independent from the parent dashboard filter and aligned appointment rows with the selected range.")
