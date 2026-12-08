from pathlib import Path
import sys

root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/BusinessReportDetails.kt"
s=p.read_text(encoding="utf-8")

imports=[
 "import androidx.compose.foundation.BorderStroke",
 "import androidx.compose.ui.Alignment",
 "import androidx.compose.ui.text.style.TextAlign",
 "import androidx.compose.ui.text.style.TextOverflow",
]
for item in imports:
    if item not in s:
        s=s.replace("import androidx.compose.foundation.layout.*\n","import androidx.compose.foundation.layout.*\n"+item+"\n",1)

marker="@Composable\ninternal fun BusinessReportDetails"
helper="""internal object ReportPreviewPaging {
  const val PAGE_SIZE = 30
  fun visibleCount(total: Int, requested: Int): Int = requested.coerceIn(0, total)
  fun nextVisibleCount(current: Int, total: Int): Int = minOf(total, current + PAGE_SIZE)
}

"""
if "internal object ReportPreviewPaging" not in s:
    s=s.replace(marker,helper+marker,1)

needle="  val context=LocalContext.current\n"
replacement=needle+"  var visibleRowCount by remember(section,reportRangeDays) { mutableIntStateOf(ReportPreviewPaging.PAGE_SIZE) }\n"
if replacement not in s:
    if needle not in s: raise SystemExit("Report context insertion point missing")
    s=s.replace(needle,replacement,1)

old='''    Text(state.word("Detailed business reports","تفصیلی کاروباری رپورٹس"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)'''
new='''    Surface(
      modifier=Modifier.fillMaxWidth(),
      shape=RoundedCornerShape(17.dp),
      color=MaterialTheme.colorScheme.primaryContainer
    ) {
      Row(
        Modifier.fillMaxWidth().padding(14.dp),
        verticalAlignment=Alignment.CenterVertically
      ) {
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
          Text(state.word("BUSINESS REPORTS","کاروباری رپورٹس"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
          Text(state.word("Detailed business reports","تفصیلی کاروباری رپورٹس"),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
          Text(reports[section].orEmpty(),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(state.word("INSIGHTS","تجزیہ"),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
      }
    }'''
if old not in s: raise SystemExit("Report title header not found")
s=s.replace(old,new,1)

s=s.replace(
 'Text(state.word("${previewRows.size} records", "${previewRows.size} ریکارڈ"),',
 'Text(state.word("${minOf(previewRows.size,visibleRowCount)} / ${previewRows.size} records", "${minOf(previewRows.size,visibleRowCount)} / ${previewRows.size} ریکارڈ"),',
 1
)
s=s.replace(
 'previewRows.take(30).forEachIndexed { index, row ->',
 'previewRows.take(ReportPreviewPaging.visibleCount(previewRows.size,visibleRowCount)).forEachIndexed { index, row ->',
 1
)
s=s.replace(
 'shape = RoundedCornerShape(13.dp),\n              color = MaterialTheme.colorScheme.surface',
 'shape = RoundedCornerShape(13.dp),\n              color = MaterialTheme.colorScheme.surface,\n              border = BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)',
 1
)
old_value='''                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                      )'''
new_value='''                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                      )'''
if old_value not in s: raise SystemExit("Report value text style not found")
s=s.replace(old_value,new_value,1)

old_more='''          if (previewRows.size > 30) {
            Text(
              state.word("Showing 30 records here; PDF and Excel exports include all ${previewRows.size} records.", "یہاں پہلے 30 ریکارڈ دکھائے گئے ہیں؛ PDF اور Excel میں تمام ${previewRows.size} ریکارڈ شامل ہوں گے۔"),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }'''
new_more='''          if (previewRows.size > visibleRowCount) {
            OutlinedButton(
              onClick={visibleRowCount=ReportPreviewPaging.nextVisibleCount(visibleRowCount,previewRows.size)},
              modifier=Modifier.fillMaxWidth()
            ) {
              Text(state.word("Show next records","مزید ریکارڈ دکھائیں")+" • "+minOf(ReportPreviewPaging.PAGE_SIZE,previewRows.size-visibleRowCount))
            }
          } else if (previewRows.size > ReportPreviewPaging.PAGE_SIZE) {
            Text(
              state.word("All ${previewRows.size} records are visible. PDF and Excel exports include the same filtered data.", "تمام ${previewRows.size} ریکارڈ دکھائے جا چکے ہیں۔ PDF اور Excel میں بھی یہی فلٹر شدہ ڈیٹا شامل ہے۔"),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }'''
if old_more not in s: raise SystemExit("Report 30-row cap block not found")
s=s.replace(old_more,new_more,1)

p.write_text(s,encoding="utf-8")

test=root/"app/src/test/java/com/example/ui/screens/ReportPreviewPagingTest.kt"
test.parent.mkdir(parents=True,exist_ok=True)
test.write_text("""package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class ReportPreviewPagingTest {
  @Test fun initialPreviewShowsFirstThirtyRecords() {
    assertEquals(30, ReportPreviewPaging.visibleCount(250, ReportPreviewPaging.PAGE_SIZE))
  }

  @Test fun nextPageAddsThirtyAndStopsAtTotal() {
    assertEquals(60, ReportPreviewPaging.nextVisibleCount(30, 250))
    assertEquals(250, ReportPreviewPaging.nextVisibleCount(240, 250))
    assertEquals(250, ReportPreviewPaging.nextVisibleCount(250, 250))
  }

  @Test fun visibleCountNeverExceedsAvailableRows() {
    assertEquals(12, ReportPreviewPaging.visibleCount(12, 30))
    assertEquals(0, ReportPreviewPaging.visibleCount(0, 30))
  }
}
""",encoding="utf-8")
print("Polished report-detail hierarchy, right-aligned values, and added progressive access to every report row.")
