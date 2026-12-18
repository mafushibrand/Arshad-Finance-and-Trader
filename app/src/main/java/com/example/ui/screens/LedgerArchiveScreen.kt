package com.example.ui.screens

import com.example.business.LedgerPeriods
import com.example.ui.components.LedgerPeriodActions
import com.example.ui.components.LedgerStatementLine
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.business.ArchivedLedger
import com.example.business.ArchivedLedgerRow
import com.example.business.BusinessRecord
import com.example.data.model.AppLanguage
import com.example.data.model.UserRole
import com.example.ui.FinanceUiState
import com.example.ui.FinanceViewModel
import com.example.util.BusinessReportExport
import com.example.util.ReportExportFormat
import com.example.util.ThermalReceiptImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private data class LedgerArchiveDraft(val source: PickedLedgerArchive, val id: String?, val rows: List<ArchivedLedgerRow>)
private data class LedgerArchiveEntry(val source: BusinessRecord, val row: ArchivedLedgerRow, val index: Int)
private enum class LedgerArchiveFormat(val suffix: String, val mime: String) {
  PDF("pdf", "application/pdf"), EXCEL("xlsx", LedgerArchiveReader.XLSX), IMAGES("zip", "application/zip"),
  ORIGINALS("zip", "application/zip")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LedgerArchiveScreen(state: FinanceUiState, viewModel: FinanceViewModel, kind: String, onBack: () -> Unit) {
  val urdu = state.appLanguage == AppLanguage.URDU
  fun w(en: String, ur: String) = if (urdu) ur else en
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val writable = kind == ArchivedLedger.PERSONAL || state.userRole == UserRole.OWNER && !state.ownerAuthRequired
  val section = if (kind == ArchivedLedger.ROZNAMCHA) w("Roznamcha", "روزنامچہ") else w("Khata", "کھاتہ")
  val sources = remember(state.businessRecords, kind) { state.businessRecords.filter { it.kind == kind && !it.archived } }
  val entries = remember(sources) {
    sources.flatMap { source -> ArchivedLedger.entries(source).mapIndexed { index, row -> LedgerArchiveEntry(source, row, index) } }
  }
  var draft by remember { mutableStateOf<LedgerArchiveDraft?>(null) }
  var query by rememberSaveable { mutableStateOf("") }
  var yearly by rememberSaveable { mutableStateOf(false) }
  var showSources by rememberSaveable { mutableStateOf(false) }
  var busy by remember { mutableStateOf(false) }
  var preview by remember { mutableStateOf<LedgerFilePreview?>(null) }
  var sheetPreview by remember { mutableStateOf(false) }
  var editingEntry by remember { mutableStateOf<LedgerArchiveEntry?>(null) }
  var deletingEntry by remember { mutableStateOf<LedgerArchiveEntry?>(null) }
  val expandedParties = remember { mutableStateMapOf<String, Boolean>() }
  var message by remember { mutableStateOf("") }
  var pendingDownload by rememberSaveable { mutableStateOf("") }
  val uploadQueue = remember { mutableStateListOf<Uri>() }
  fun discardDraft() {
    draft?.takeIf { it.id == null }?.source?.file?.delete()
    draft = null
  }
  val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { answer ->
    val uri = answer.data?.data
    val prepared = pendingDownload.takeIf(String::isNotBlank)?.let(::File)
    pendingDownload = ""
    if (prepared != null) scope.launch {
      busy = true
      try {
        if (uri != null) {
          withContext(Dispatchers.IO) {
            requireNotNull(context.contentResolver.openOutputStream(uri)) { "Could not open destination" }.use { output ->
              prepared.inputStream().use { it.copyTo(output) }
            }
          }
          message = w("Download saved", "ڈاؤن لوڈ محفوظ ہو گیا")
        }
      } catch (cancelled: CancellationException) { throw cancelled }
      catch (error: Exception) { message = error.message.orEmpty() }
      finally { prepared.delete(); busy = false }
    }
  }
  fun closePreview() {
    preview?.takeIf { it.temporary && it.file.absolutePath != pendingDownload }?.file?.delete()
    preview = null
  }
  fun chooseDownload(file: File, name: String, mime: String) {
    pendingDownload = file.absolutePath
    saveFile.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
      .setType(mime).putExtra(Intent.EXTRA_TITLE, name))
  }
  fun showReceipt(entry: LedgerArchiveEntry) {
    if (busy) return
    busy = true
    scope.launch {
      try {
        val image = withContext(Dispatchers.IO) {
          ThermalReceiptImage.khataStatementImageFile(context, "$section " + w("Archived Receipt", "پرانے ریکارڈ کی رسید"),
            receiptContent(entry, state), state.businessProfile)
        }
        preview = LedgerFilePreview(image, "image/png", "Receipt-${entry.index + 1}.png", temporary = true)
      } catch (cancelled: CancellationException) { throw cancelled }
      catch (error: Exception) { message = error.message.orEmpty() }
      finally { busy = false }
    }
  }
  fun changeEntry(entry: LedgerArchiveEntry, replacement: ArchivedLedgerRow?) {
    if (busy) return
    busy = true
    viewModel.changeArchivedLedgerEntry(kind, entry.source.id, entry.index, entry.row, replacement) { error ->
      busy = false
      message = error ?: if (replacement == null) w("Entry deleted", "اندراج حذف ہو گیا") else w("Entry updated", "اندراج بدل دیا گیا")
      if (error == null) { editingEntry = null; deletingEntry = null }
    }
  }
  val exportRows = remember(entries, urdu, state.currencySymbol) {
    listOf(listOf(w("Name", "نام"), w("Item", "تفصیل"), w("Date", "تاریخ"),
      w("Amount", "رقم"), w("Type", "قسم"), w("Source", "اصل فائل"))) + entries.map {
      val date = LedgerPeriods.parseDate(it.row.date)?.let { d -> LedgerPeriods.date(d, urdu = urdu) } ?: it.row.date
      val amount = LedgerPeriods.archiveAmount(it.row)?.let { n -> LedgerPeriods.signed(n, state.currencySymbol) } ?: it.row.amount
      listOf(it.row.party, it.row.item, date, amount, it.row.direction, it.source.title)
    }
  }
  fun prepareExport(format: LedgerArchiveFormat, single: PickedLedgerArchive? = null) {
    if (busy) return
    busy = true
    scope.launch {
      try {
        val title = if (kind == ArchivedLedger.ROZNAMCHA) "Roznamcha" else "Khata"
        val file = withContext(Dispatchers.IO) {
          val folder = File(context.cacheDir, "archive-downloads").apply { mkdirs() }
          val result = File.createTempFile("$title-", ".${format.suffix}", folder)
          try {
            when {
              single != null -> single.file.copyTo(result, overwrite = true)
              format == LedgerArchiveFormat.ORIGINALS -> originalFilesZip(result, sources)
              format == LedgerArchiveFormat.IMAGES -> archiveImagesZip(context, result, entries, state, section)
              else -> {
                if (format == LedgerArchiveFormat.EXCEL) result.writeBytes(ReportExportFormat.xlsx(exportRows))
                else BusinessReportExport.writePdf(result, "$title uploaded history", exportRows)
              }
            }
            result
          } catch (error: Exception) { result.delete(); throw error }
        }
        val name = single?.name?.substringAfterLast('/')?.substringAfterLast('\\')
          ?: "$title-${format.name.lowercase()}.${format.suffix}"
        val mime = single?.mime?.ifBlank { "application/octet-stream" } ?: format.mime
        if (format == LedgerArchiveFormat.PDF && single == null) {
          preview = LedgerFilePreview(file, mime, name, temporary = true)
        } else chooseDownload(file, name, mime)
      } catch (cancelled: CancellationException) { throw cancelled }
      catch (error: Exception) { message = error.message.orEmpty() }
      finally { busy = false }
    }
  }
  fun parse(source: PickedLedgerArchive, id: String?) {
    busy = true
    message = ""
    scope.launch {
      try {
        val rows = try { withContext(Dispatchers.IO) { LedgerArchiveReader.read(context, source) } }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) {
          message = error.message ?: w("Could not read the file", "فائل پڑھی نہیں جا سکی")
          emptyList()
        }
        draft = LedgerArchiveDraft(source, id, rows.ifEmpty { listOf(ArchivedLedgerRow()) })
        if (rows.isEmpty() && message.isBlank()) message = w("Enter the details that could not be read.", "جو تفصیل پڑھی نہیں گئی وہ خود لکھیں۔")
      } finally { busy = false }
    }
  }
  fun nextUpload() {
    if (uploadQueue.isEmpty()) return
    busy = true
    scope.launch {
      while (uploadQueue.isNotEmpty()) {
        val next = uploadQueue.removeAt(0)
        try {
          val source = withContext(Dispatchers.IO) { LedgerArchiveReader.copy(context, next) }
          parse(source, null)
          return@launch
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) { message = error.message.orEmpty() }
      }
      busy = false
    }
  }
  val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
    if (uris.isNotEmpty() && writable && !busy) {
      uploadQueue.addAll(uris)
      nextUpload()
    }
  }
  fun skipDraft() {
    discardDraft()
    nextUpload()
  }
  BackHandler {
    if (!busy) {
      if (draft != null) skipDraft() else onBack()
    }
  }
  if (sheetPreview) LedgerArchiveSheetPreview(exportRows, ::w, { sheetPreview = false }) {
    sheetPreview = false
    prepareExport(LedgerArchiveFormat.EXCEL)
  }
  preview?.let { shown ->
    LedgerArchiveFilePreview(shown, ::w, ::closePreview, onDownload = if (busy) null else {
      {
        if (shown.temporary) {
          chooseDownload(shown.file, shown.name, shown.mime)
          preview = null
        } else prepareExport(LedgerArchiveFormat.ORIGINALS, PickedLedgerArchive(shown.name, shown.mime, shown.file))
      }
    }, onShare = if (!shown.temporary || shown.mime !in setOf("image/png", "application/pdf")) null else {
      {
        runCatching {
          val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", shown.file)
          val intent = Intent(Intent.ACTION_SEND).setType(shown.mime).putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          intent.clipData = android.content.ClipData.newUri(context.contentResolver, shown.name, uri)
          ThermalReceiptImage.shareTransactionImage(context, intent)
          // Keep the shared file available until the receiving app has read it.
          preview = null
        }.onFailure { message = it.message.orEmpty() }
      }
    })
  }
  editingEntry?.let { entry -> EditLedgerArchiveEntry(entry.row, ::w, { if (!busy) editingEntry = null }) {
    changeEntry(entry, it)
  } }
  deletingEntry?.let { entry ->
    AlertDialog(onDismissRequest = { if (!busy) deletingEntry = null },
      title = { Text(w("Delete this entry?", "یہ اندراج حذف کریں؟")) },
      text = { Text(entry.row.item.ifBlank { entry.row.party }.ifBlank { entry.source.title }) },
      dismissButton = { TextButton(onClick = { deletingEntry = null }, enabled = !busy) { Text(w("Cancel", "منسوخ")) } },
      confirmButton = { TextButton(onClick = { changeEntry(entry, null) }, enabled = !busy) { Text(w("Delete", "حذف کریں")) } })
  }
  val active = draft
  if (active != null) {
    val sourceCanPreview = active.source.mime == "application/pdf" || active.source.mime.startsWith("image/")
    LedgerArchiveReview(active, busy, message, ::w, ::skipDraft,
      onPreview = if (sourceCanPreview) ({ preview = LedgerFilePreview(active.source.file, active.source.mime, active.source.name) }) else null) { rows ->
      busy = true
      viewModel.saveLedgerArchive(kind, active.id, active.source.name, active.source.mime, active.source.file.absolutePath,
        active.source.file.length(), rows) { error ->
        busy = false
        if (error == null) {
          draft = null
          showSources = false
          message = w("Uploaded records saved", "اپ لوڈ شدہ ریکارڈ محفوظ ہو گیا")
          nextUpload()
        } else message = error
      }
    }
    return
  }
  val shown = entries.filter { entry ->
    val row = entry.row
    query.isBlank() || listOf(row.party, row.item, row.date, row.amount, entry.source.title).any { it.contains(query, true) }
  }.groupBy { it.row.party.trim().lowercase(Locale.ROOT) }
  PremiumPage(w("$section uploaded history", "$section اپ لوڈ شدہ ریکارڈ"),
    w("Review entries, open receipts and save downloads", "اندراجات، رسیدیں اور ڈاؤن لوڈ"), Icons.Default.FolderOpen,
    footer = { OutlinedButton(onClick = onBack, enabled = !busy, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
      Text(w("Back to $section", "$section واپس جائیں"))
    } }) {
    item {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (writable) Button(onClick = { picker.launch(LedgerArchiveReader.mimeTypes) }, enabled = !busy) {
          Icon(Icons.Default.UploadFile, null)
          Spacer(Modifier.width(6.dp))
          Text(w("Upload files", "فائلیں اپ لوڈ کریں"))
        }
        FilterChip(showSources, { showSources = !showSources }, { Text(w("Original files", "اصل فائلیں")) }, enabled = !busy)
      }
      Text(w("Image, PDF, XLSX or CSV", "تصویر، PDF، XLSX یا CSV"), style = MaterialTheme.typography.bodySmall)
      if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
      if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodyMedium)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { prepareExport(LedgerArchiveFormat.PDF) }, enabled = entries.isNotEmpty() && !busy) { Text(w("Preview PDF", "PDF دیکھیں")) }
        OutlinedButton(onClick = { sheetPreview = true }, enabled = entries.isNotEmpty() && !busy) { Text(w("Preview Excel", "ایکسل دیکھیں")) }
        OutlinedButton(onClick = { prepareExport(LedgerArchiveFormat.IMAGES) }, enabled = entries.isNotEmpty() && !busy) {
          Text(w("Receipt images (ZIP)", "رسید تصاویر (ZIP)"))
        }
        if (showSources) OutlinedButton(onClick = { prepareExport(LedgerArchiveFormat.ORIGINALS) }, enabled = sources.isNotEmpty() && !busy) {
          Text(w("Originals (ZIP)", "اصل فائلیں (ZIP)"))
        }
      }
    }
    if (showSources) {
      itemsIndexed(sources, key = { _, source -> source.id }) { _, source ->
        val metadata = runCatching { JSONObject(source.payload) }.getOrElse { JSONObject() }
        val file = File(metadata.optString("path"))
        val mime = metadata.optString("mime")
        Column(Modifier.fillMaxWidth()) {
          Text(source.title, fontWeight = FontWeight.Bold)
          Text("${ArchivedLedger.entries(source).size} " + w("saved entries", "محفوظ اندراجات"))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = {
              try {
                if (mime == "application/pdf" || mime.startsWith("image/")) {
                  preview = LedgerFilePreview(file, mime, source.title)
                  return@TextButton
                }
                val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
                  .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), w("Open uploaded file", "اصل فائل کھولیں")))
              } catch (error: Exception) { message = error.message.orEmpty() }
            }, enabled = file.isFile && !busy) { Text(w("Open", "کھولیں")) }
            TextButton(onClick = {
              prepareExport(LedgerArchiveFormat.ORIGINALS, PickedLedgerArchive(source.title, mime, file))
            }, enabled = file.isFile && !busy) { Text(w("Download", "ڈاؤن لوڈ")) }
            if (writable) TextButton(onClick = {
              val picked = PickedLedgerArchive(source.title, mime, file)
              val existing = ArchivedLedger.entries(source)
              if (existing.isNotEmpty()) draft = LedgerArchiveDraft(picked, source.id, existing)
              else parse(picked, source.id)
            }, enabled = file.isFile && !busy) { Text(w("Read / edit entries", "اندراجات پڑھیں / بدلیں")) }
            if (writable && ArchivedLedger.entries(source).isNotEmpty()) TextButton(onClick = {
              parse(PickedLedgerArchive(source.title, mime, file), source.id)
            }, enabled = file.isFile && !busy) { Text(w("Read again", "دوبارہ پڑھیں")) }
          }
        }
      }
    } else {
      item {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text(w("Find name or item", "نام یا سامان تلاش کریں")) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(!yearly, { yearly = false }, { Text(w("By month", "ماہ وار")) })
          FilterChip(yearly, { yearly = true }, { Text(w("By year", "سال وار")) })
        }
        if (shown.isEmpty()) Text(w("No matching uploaded entries.", "کوئی متعلقہ اندراج موجود نہیں۔"))
      }
      for ((partyKey, ledger) in shown.toSortedMap()) {
        val party = ledger.first().row.party.ifBlank { w("Unassigned name", "نام درج نہیں") }
        val expanded = expandedParties[partyKey] ?: (shown.size == 1 || query.isNotBlank())
        item(key = "party-$partyKey") {
          FilledTonalButton({ expandedParties[partyKey] = !expanded }, Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Person, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(party, Modifier.weight(1f))
            Text(ledger.size.toString())
            Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
          }
        }
        if (expanded) {
          val sorted = ledger.map { it to LedgerPeriods.parseDate(it.row.date) }.sortedByDescending { it.second }
          val periodPattern = if (yearly) "yyyy" else "MMMM yyyy"
          item(key = "report-$partyKey") {
            LedgerPeriodActions("$section · $party", sorted.map { (entry, date) ->
              LedgerStatementLine(date, entry.row.item, LedgerPeriods.archiveAmount(entry.row), entry.row.date, entry.row.amount)
            }, state.businessProfile, state.currencySymbol, urdu)
          }
          for ((period, entriesInPeriod) in sorted.groupBy { (_, date) ->
            date?.let { LedgerPeriods.date(it, periodPattern, urdu) } ?: w("Date missing", "تاریخ درج نہیں")
          }) {
            item(key = "date-$partyKey-$period") {
              Text(period, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            itemsIndexed(entriesInPeriod, key = { _, (entry, _) -> "${entry.source.id}-${entry.index}" }) { _, (entry, _) ->
              LedgerEntryCard(entry.row, entry.source.title, ::w, currency = state.currencySymbol, urdu = urdu,
                onEdit = if (writable && !busy) ({ editingEntry = entry }) else null,
                onDelete = if (writable && !busy) ({ deletingEntry = entry }) else null,
                onReceipt = if (!busy) ({ showReceipt(entry) }) else null)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LedgerArchiveReview(draft: LedgerArchiveDraft, busy: Boolean, message: String, w: (String, String) -> String,
  onBack: () -> Unit, onPreview: (() -> Unit)?, onSave: (List<ArchivedLedgerRow>) -> Unit) {
  val rows = remember(draft) { mutableStateListOf<ArchivedLedgerRow>().apply { addAll(draft.rows) } }
  var editing by remember(draft) { mutableStateOf<Int?>(null) }
  var deleting by remember(draft) { mutableStateOf<Int?>(null) }
  editing?.let { index -> EditLedgerArchiveEntry(rows[index], w, { editing = null }) {
    rows[index] = it
    editing = null
  } }
  deleting?.let { index ->
    AlertDialog(onDismissRequest = { deleting = null }, title = { Text(w("Remove this draft entry?", "یہ اندراج ہٹائیں؟")) },
      text = { Text(rows[index].item.ifBlank { rows[index].party }) },
      dismissButton = { TextButton(onClick = { deleting = null }) { Text(w("Cancel", "منسوخ")) } },
      confirmButton = { TextButton(onClick = { rows.removeAt(index); deleting = null }) { Text(w("Remove", "ہٹا دیں")) } })
  }
  PremiumPage(w("Review uploaded entries", "اپ لوڈ شدہ اندراجات کا جائزہ"), draft.source.name, Icons.Default.FolderOpen,
    footer = {
      Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onBack, enabled = !busy, modifier = Modifier.weight(1f)) { Text(w("Cancel", "منسوخ")) }
        Button(onClick = {
          onSave(rows.filter { it.party.isNotBlank() || it.item.isNotBlank() || it.amount.isNotBlank() })
        }, enabled = !busy, modifier = Modifier.weight(1f)) { Text(w("Save archive", "آرکائیو محفوظ کریں")) }
      }
    }) {
    item {
      if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(w("${rows.size} entries · Check names, items and amounts before saving.",
        "${rows.size} اندراجات · محفوظ کرنے سے پہلے نام، آئٹم اور رقم چیک کریں۔"), style = MaterialTheme.typography.bodySmall)
      if (onPreview != null) OutlinedButton(onClick = onPreview) {
        Icon(Icons.Default.Visibility, null, Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(w("Preview original file", "اصل فائل دیکھیں"))
      }
    }
    itemsIndexed(rows) { index, row ->
      LedgerEntryCard(row, "", w, onEdit = if (busy) null else ({ editing = index }),
        onDelete = if (busy) null else ({ deleting = index }))
    }
    item {
      TextButton(onClick = { rows.add(ArchivedLedgerRow()); editing = rows.lastIndex }, enabled = rows.size < 2500 && !busy) {
        Icon(Icons.Default.Add, null, Modifier.size(18.dp))
        Text(w("Add another entry", "مزید اندراج شامل کریں"))
      }
    }
  }
}

private fun receiptContent(entry: LedgerArchiveEntry, state: FinanceUiState): String = buildString {
  val row = entry.row
  val urdu = state.appLanguage == AppLanguage.URDU
  fun label(en: String, ur: String, value: String) { if (value.isNotBlank()) appendLine("${if (urdu) ur else en}: $value") }
  appendLine(state.businessProfile.businessName)
  label("Name", "نام", row.party)
  label("Date", "تاریخ", LedgerPeriods.parseDate(row.date)?.let { LedgerPeriods.date(it, urdu = urdu) } ?: row.date)
  label("Item", "تفصیل", row.item)
  label("Amount", "رقم", LedgerPeriods.archiveAmount(row)?.let { LedgerPeriods.signed(it, state.currencySymbol) } ?: row.amount)
  label("Type", "قسم", row.direction)
  label("Source", "اصل فائل", entry.source.title)
}

private fun originalFilesZip(file: File, records: List<BusinessRecord>) {
  ZipOutputStream(file.outputStream().buffered()).use { out ->
    var saved = 0
    for (record in records) {
      val source = File(JSONObject(record.payload).optString("path"))
      if (!source.isFile) continue
      val name = record.title.substringAfterLast('/').substringAfterLast('\\').ifBlank { "record" }
      out.putNextEntry(ZipEntry("${++saved}-$name"))
      source.inputStream().use { it.copyTo(out) }
      out.closeEntry()
    }
    require(saved > 0) { "The original files are missing" }
  }
}

private fun archiveImagesZip(context: Context, file: File, rows: List<LedgerArchiveEntry>,
  state: FinanceUiState, section: String) {
  ZipOutputStream(file.outputStream().buffered()).use { out ->
    rows.forEachIndexed { index, entry ->
      val image = ThermalReceiptImage.khataStatementImageFile(context, "$section Archived Receipt", receiptContent(entry, state), state.businessProfile)
      try {
        out.putNextEntry(ZipEntry("Receipt-${index + 1}.png"))
        image.inputStream().use { it.copyTo(out) }
        out.closeEntry()
      } finally { image.delete() }
    }
  }
}
