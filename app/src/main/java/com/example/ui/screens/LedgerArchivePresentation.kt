package com.example.ui.screens

import com.example.business.LedgerPeriods
import com.example.ui.components.ledgerAmountColor
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.business.ArchivedLedgerRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal data class LedgerFilePreview(
  val file: File, val mime: String, val name: String, val temporary: Boolean = false
)

@Composable
internal fun LedgerEntryCard(
  row: ArchivedLedgerRow, source: String, w: (String, String) -> String,
  onEdit: (() -> Unit)? = null, onDelete: (() -> Unit)? = null, onReceipt: (() -> Unit)? = null,
  currency: String = "Rs", urdu: Boolean = false
) {
  OutlinedCard(Modifier.fillMaxWidth(), colors = CardDefaults.outlinedCardColors(
    containerColor = MaterialTheme.colorScheme.surface
  )) {
    Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
      Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(row.item.ifBlank { w("Item details needed", "سامان کی تفصیل شامل کریں") },
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2,
            overflow = TextOverflow.Ellipsis)
          if (row.party.isNotBlank()) Text(row.party, style = MaterialTheme.typography.bodySmall,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val amount = LedgerPeriods.archiveAmount(row)
        if (row.amount.isNotBlank()) Text(amount?.let { LedgerPeriods.signed(it, currency) } ?: row.amount,
          style = MaterialTheme.typography.titleSmall, color = ledgerAmountColor(amount), fontWeight = FontWeight.SemiBold)
      }
      val date = LedgerPeriods.parseDate(row.date)?.let { LedgerPeriods.date(it, urdu = urdu) }
        ?: row.date.ifBlank { w("Date missing", "تاریخ درج نہیں") }
      val metadata = listOf(date, row.direction).filter(String::isNotBlank).joinToString("  •  ")
      if (metadata.isNotBlank()) Text(metadata, style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
      if (source.isNotBlank()) Text(source, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
      if (onEdit != null || onDelete != null || onReceipt != null) {
        HorizontalDivider(Modifier.padding(top = 3.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          if (onReceipt != null) TextButton(onClick = onReceipt) {
            Icon(Icons.Default.ReceiptLong, null, Modifier.size(17.dp)); Spacer(Modifier.width(5.dp))
            Text(w("Receipt", "رسید"))
          }
          Spacer(Modifier.weight(1f))
          if (onEdit != null) TextButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
            Text(w("Edit", "تبدیل کریں"))
          }
          if (onDelete != null) IconButton(onClick = onDelete) {
            Icon(Icons.Default.DeleteOutline, w("Delete entry", "اندراج حذف کریں"),
              tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
  }
}

@Composable
internal fun EditLedgerArchiveEntry(
  row: ArchivedLedgerRow, w: (String, String) -> String, onClose: () -> Unit,
  onSave: (ArchivedLedgerRow) -> Unit
) {
  var value by remember(row) { mutableStateOf(row) }
  AlertDialog(onDismissRequest = onClose, title = { Text(w("Edit entry", "اندراج تبدیل کریں")) }, text = {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value.party, { value = value.copy(party = it) }, Modifier.fillMaxWidth(),
        label = { Text(w("Name / party", "نام / پارٹی")) }, singleLine = true)
      OutlinedTextField(value.item, { value = value.copy(item = it) }, Modifier.fillMaxWidth(),
        label = { Text(w("Item / details", "سامان / تفصیل")) }, minLines = 2, maxLines = 5)
      OutlinedTextField(value.date, { value = value.copy(date = it) }, Modifier.fillMaxWidth(),
        label = { Text(w("Date", "تاریخ")) }, singleLine = true)
      OutlinedTextField(value.amount, { value = value.copy(amount = it) }, Modifier.fillMaxWidth(),
        label = { Text(w("Amount", "رقم")) }, singleLine = true)
      OutlinedTextField(value.direction, { value = value.copy(direction = it) }, Modifier.fillMaxWidth(),
        label = { Text(w("Type", "قسم")) }, singleLine = true)
    }
  }, dismissButton = { TextButton(onClick = onClose) { Text(w("Cancel", "منسوخ")) } },
    confirmButton = { Button(onClick = { onSave(value) }) { Text(w("Save entry", "اندراج محفوظ کریں")) } })
}

@Composable
internal fun LedgerArchiveFilePreview(
  preview: LedgerFilePreview, w: (String, String) -> String, onClose: () -> Unit,
  onDownload: (() -> Unit)? = null, onShare: (() -> Unit)? = null
) {
  var page by remember(preview) { mutableIntStateOf(0) }
  val isPdf = preview.mime == "application/pdf"
  val rendered by produceState<Result<StudioPdfReference>?>(null, preview, page) {
    value = null
    if (isPdf) value = withContext(Dispatchers.IO) { runCatching { readStudioSamplePdf(preview.file, page) } }
  }
  val pdf = rendered?.getOrNull()
  val bitmap: Bitmap? = pdf?.firstPage
  DisposableEffect(bitmap) { onDispose { bitmap?.recycle() } }
  AlertDialog(onDismissRequest = onClose, title = { Text(preview.name, maxLines = 2, overflow = TextOverflow.Ellipsis) }, text = {
    Column(Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState())) {
      if (isPdf) when {
        pdf != null -> {
          Image(pdf.firstPage.asImageBitmap(), w("PDF page", "PDF صفحہ"), Modifier.fillMaxWidth(),
            contentScale = ContentScale.FillWidth)
          if (pdf.pageCount > 1) Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { page-- }, enabled = page > 0) { Icon(Icons.Default.NavigateBefore, w("Previous page", "پچھلا صفحہ")) }
            Text("${page + 1} / ${pdf.pageCount}", Modifier.weight(1f))
            IconButton(onClick = { page++ }, enabled = page + 1 < pdf.pageCount) { Icon(Icons.Default.NavigateNext, w("Next page", "اگلا صفحہ")) }
          }
        }
        rendered == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
        else -> Text(w("This PDF could not be previewed", "اس PDF کی پیش نظارہ دستیاب نہیں"))
      } else AsyncImage(preview.file, w("File preview", "فائل کا پیش نظارہ"), Modifier.fillMaxWidth(),
        contentScale = ContentScale.FillWidth)
    }
  }, dismissButton = { TextButton(onClick = onClose) { Text(w("Close", "بند کریں")) } },
    confirmButton = {
      Row {
        if (onShare != null) TextButton(onClick = onShare) { Text(w("Share", "شیئر کریں")) }
        if (onDownload != null) TextButton(onClick = onDownload) { Text(w("Download", "ڈاؤن لوڈ")) }
      }
    })
}

@Composable
internal fun LedgerArchiveSheetPreview(rows: List<List<String>>, w: (String, String) -> String,
  onClose: () -> Unit, onDownload: () -> Unit) {
  AlertDialog(onDismissRequest = onClose, title = { Text(w("Excel preview", "ایکسل پیش نظارہ")) }, text = {
    Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
      Column(Modifier.width(708.dp)) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer) {
          Row(Modifier.fillMaxWidth()) {
            rows.firstOrNull().orEmpty().forEach { label ->
              Text(label, Modifier.width(118.dp).padding(8.dp), fontWeight = FontWeight.SemiBold)
            }
          }
        }
        LazyColumn(Modifier.heightIn(max = 360.dp)) {
          items(rows.drop(1)) { row ->
            Row {
              row.forEach { cell ->
                Text(cell.ifBlank { "–" }, Modifier.width(118.dp).padding(8.dp),
                  style = MaterialTheme.typography.bodySmall)
              }
            }
            HorizontalDivider()
          }
        }
      }
    }
  }, dismissButton = { TextButton(onClick = onClose) { Text(w("Close", "بند کریں")) } },
    confirmButton = { Button(onClick = onDownload) { Text(w("Download Excel", "ایکسل ڈاؤن لوڈ")) } })
}
