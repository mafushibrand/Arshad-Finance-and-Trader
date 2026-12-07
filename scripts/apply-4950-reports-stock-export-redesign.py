#!/usr/bin/env python3
from pathlib import Path
import sys

root = Path(sys.argv[1])
report = root / "app/src/main/java/com/example/ui/screens/BusinessReportDetails.kt"
source = report.read_text(encoding="utf-8")
needle = """    }
  }
  }
}
"""
preview = """    }

    // A real on-screen data preview: the old screen calculated rows for export
    // but showed only a few summary metrics, leaving users unable to inspect
    // what they were about to download.
    val previewHeaders = reportRows.firstOrNull().orEmpty()
    val previewRows = reportRows.drop(1)
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
      Column(
        Modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
      ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text(
            state.word("Report data preview", "رپورٹ ڈیٹا کا پیش منظر"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            state.word("${previewRows.size} records", "${previewRows.size} ریکارڈ"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
          )
        }
        if (previewRows.isEmpty()) {
          Text(
            state.word("No records are available for this report and date range.", "اس رپورٹ اور منتخب مدت کے لیے کوئی ریکارڈ موجود نہیں۔"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          previewRows.take(30).forEachIndexed { index, row ->
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(13.dp),
              color = MaterialTheme.colorScheme.surface
            ) {
              Column(
                Modifier.fillMaxWidth().padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
              ) {
                Text(
                  row.firstOrNull().orEmpty().ifBlank { "${index + 1}" },
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold
                )
                row.drop(1).forEachIndexed { cellIndex, value ->
                  if (value.isNotBlank()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Text(
                        previewHeaders.getOrNull(cellIndex + 1).orEmpty(),
                        modifier = Modifier.weight(0.9f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                      Text(
                        value,
                        modifier = Modifier.weight(1.1f),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                      )
                    }
                  }
                }
              }
            }
          }
          if (previewRows.size > 30) {
            Text(
              state.word("Showing 30 records here; PDF and Excel exports include all ${previewRows.size} records.", "یہاں پہلے 30 ریکارڈ دکھائے گئے ہیں؛ PDF اور Excel میں تمام ${previewRows.size} ریکارڈ شامل ہوں گے۔"),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
  }
}
"""
if source.count(needle) != 1:
    raise SystemExit("BusinessReportDetails ending changed; refusing unsafe report preview patch")
source = source.replace(needle, preview, 1)
if "Report data preview" not in source:
    raise SystemExit("Report preview insertion failed")
report.write_text(source, encoding="utf-8")

stock = root / "app/src/main/java/com/example/ui/dialogs/StockExportDialog.kt"
s = stock.read_text(encoding="utf-8")
s = s.replace(
    "val totalValuation = filteredItems.sumOf { it.currentStock * it.salePrice }",
    "val totalValuation = filteredItems.sumOf { it.currentStock * it.costPrice }"
)
s = s.replace(
    'text = "Stock Valuation",',
    'text = w("Stock cost valuation", "اسٹاک کی لاگت کے مطابق مالیت"),'
)
s = s.replace(
    'title = "JSON Backup File (.json)",',
    'title = "Stock Data Export (.json)",'
)
s = s.replace(
    'subtitle = "Full database backup file for restore on another mobile",',
    'subtitle = "Export the filtered stock records only; this is not a full app backup",'
)
s = s.replace(
    'badge = "BACKUP",',
    'badge = "STOCK DATA",'
)
if "Stock cost valuation" not in s or "this is not a full app backup" not in s:
    raise SystemExit("Stock export accuracy patch did not apply")
stock.write_text(s, encoding="utf-8")
print("Applied detailed report preview and corrected stock export valuation/JSON wording.")
