package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.business.AppBrand
import com.example.business.LedgerPeriods
import com.example.util.BusinessProfile
import com.example.util.BusinessReportExport
import com.example.util.ThermalReceiptImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class LedgerStatementLine(val date: Long?, val description: String, val amount: Double?, val originalDate: String = "", val originalAmount: String = "")

@Composable
internal fun ledgerAmountColor(amount: Double?): Color = when {
  amount == null || kotlin.math.abs(amount) < 0.000001 -> MaterialTheme.colorScheme.onSurface
  amount < 0 -> MaterialTheme.colorScheme.error
  else -> if (MaterialTheme.colorScheme.surface.luminance() < .35f) Color(0xFF9BE2B3) else Color(0xFF166B43)
}

@Composable
internal fun LedgerPeriodActions(
  title: String, lines: List<LedgerStatementLine>, profile: BusinessProfile, currency: String, urdu: Boolean
) {
  if (lines.isEmpty()) return
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  fun t(en: String, ur: String) = if (urdu) ur else en
  var mode by remember { mutableStateOf("MONTH") }
  var selected by remember { mutableStateOf<String?>(null) }
  var showChoices by remember { mutableStateOf(false) }
  var showEntries by remember { mutableStateOf(false) }
  var busy by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf(false) }
  val pattern = when (mode) {
    "DAY" -> "yyyy-MM-dd"
    "YEAR" -> "yyyy"
    else -> "yyyy-MM"
  }
  val display = when (mode) { "DAY" -> "dd MMM yyyy"; "YEAR" -> "yyyy"; else -> "MMMM yyyy" }
  val groups = remember(lines, pattern) {
    lines.sortedByDescending { it.date }.groupBy { it.date?.let { date -> LedgerPeriods.date(date, pattern) }.orEmpty() }
  }
  val key = selected?.takeIf { it in groups }
  val chosen = if (key == null) lines.sortedByDescending { it.date } else groups.getValue(key)
  fun periodLabel(id: String?): String = when (id) {
    null -> t("All displayed entries", "تمام دکھائے گئے اندراجات")
    "" -> t("Date missing", "تاریخ درج نہیں")
    else -> groups[id]?.firstOrNull()?.date?.let { LedgerPeriods.date(it, display, urdu) }.orEmpty()
  }
  val reportTitle = "$title · ${periodLabel(key)}"
  val known = chosen.mapNotNull { it.amount }
  val summary = t("Net of classified amounts", "درجہ بند رقوم کا خالص فرق") + "  " + LedgerPeriods.signed(known.sum(), currency)
  fun rowDate(line: LedgerStatementLine) = line.date?.let { LedgerPeriods.date(it, urdu = urdu) }
    ?: line.originalDate.ifBlank { t("Date missing", "تاریخ درج نہیں") }
  fun rowDescription(line: LedgerStatementLine) = AppBrand.shortReceiptReferences(line.description)
  fun rowAmount(line: LedgerStatementLine) = line.amount?.let { LedgerPeriods.signed(it, currency) } ?: line.originalAmount
  if (showEntries) AlertDialog(
    onDismissRequest = { showEntries = false },
    title = { Text(reportTitle) },
    text = {
      LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(chosen) { row ->
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
              Text(rowDescription(row).ifBlank { t("Entry", "اندراج") }, style = MaterialTheme.typography.bodyMedium)
              Text(rowDate(row), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(rowAmount(row), color = ledgerAmountColor(row.amount), style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = { showEntries = false }) { Text(t("Done", "مکمل")) } }
  )
  Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      listOf("DAY" to t("Day", "دن"), "MONTH" to t("Month", "ماہ"), "YEAR" to t("Year", "سال")).forEach { (value, label) ->
        FilterChip(mode == value, { mode = value; selected = null }, label = { Text(label) })
      }
    }
    Box {
      OutlinedButton(onClick = { showChoices = true }, modifier = Modifier.fillMaxWidth()) { Text(periodLabel(key)) }
      DropdownMenu(showChoices, { showChoices = false }, modifier = Modifier.heightIn(max = 280.dp)) {
        (listOf<String?>(null) + groups.keys).forEach { id ->
          DropdownMenuItem(text = { Text(periodLabel(id)) }, onClick = { selected = id; showChoices = false })
        }
      }
    }
    if (known.isNotEmpty()) Text(summary, color = ledgerAmountColor(known.sum()), style = MaterialTheme.typography.labelLarge)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(modifier = Modifier.weight(1f), enabled = !busy, onClick = {
        val table = listOf(listOf(t("Date", "تاریخ"), t("Details", "تفصیل"), t("Amount", "رقم"))) +
          chosen.map { listOf(rowDate(it), rowDescription(it), rowAmount(it)) } +
          if (known.isNotEmpty()) listOf(listOf("", t("Net of classified amounts", "درجہ بند رقوم کا خالص فرق"), LedgerPeriods.signed(known.sum(), currency))) else emptyList()
        BusinessReportExport.exportPdf(context, reportTitle, table)
      }) { Text(t("Share PDF", "PDF شیئر کریں")) }
      OutlinedButton(modifier = Modifier.weight(1f), enabled = !busy, onClick = {
        busy = true; error = false
        scope.launch {
          try {
            val uris = withContext(Dispatchers.IO) {
              chosen.chunked(28).mapIndexed { index, page ->
                val body = buildString {
                  AppBrand.distinctIssuer(profile.businessName).takeIf(String::isNotBlank)?.let { appendLine(it) }
                  if (known.isNotEmpty()) appendLine(summary)
                  page.forEach {
                    appendLine()
                    appendLine("${rowDate(it)}   •   ${rowAmount(it)}")
                    appendLine(rowDescription(it))
                  }
                }
                val image = ThermalReceiptImage.khataStatementImageFile(context, "$reportTitle · ${index + 1}", body, profile)
                FileProvider.getUriForFile(context, context.packageName + ".fileprovider", image)
              }
            }
            val intent = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
              type = "image/png"
              if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris.single())
              else putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
              clipData = android.content.ClipData.newRawUri(reportTitle, uris.first()).apply {
                uris.drop(1).forEach { addItem(android.content.ClipData.Item(it)) }
              }
              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, t("Share statement", "اسٹیٹمنٹ شیئر کریں")))
          } catch (cancelled: CancellationException) {
            throw cancelled
          } catch (_: Exception) {
            error = true
          } finally { busy = false }
        }
      }) { Text(t("Share images", "تصاویر شیئر کریں")) }
    }
    TextButton(onClick = { showEntries = true }) {
      Text(t("View ${chosen.size} dated entries", "${chosen.size} تاریخ وار اندراجات دیکھیں"))
    }
    if (error) Text(t("Could not prepare statement images.", "اسٹیٹمنٹ کی تصاویر تیار نہیں ہو سکیں۔"), color = MaterialTheme.colorScheme.error)
  }
}
