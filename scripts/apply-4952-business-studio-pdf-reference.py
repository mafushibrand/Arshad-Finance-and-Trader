#!/usr/bin/env python3
from pathlib import Path
import sys, time
root = Path(sys.argv[1])
p = root / "app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s = p.read_text(encoding="utf-8")
for old, new in [
    ("import android.graphics.pdf.PdfDocument", "import android.graphics.pdf.PdfDocument\nimport android.graphics.pdf.PdfRenderer"),
    ("import android.net.Uri", "import android.net.Uri\nimport android.os.ParcelFileDescriptor"),
]:
    if old in s and new not in s: s = s.replace(old, new, 1)
    elif new not in s: raise SystemExit("Missing PDF import anchor: " + old)
helper_anchor = """@OptIn(ExperimentalFoundationApi::class)
private fun persistStudioSampleImage"""
pdf_helpers = """private data class StudioPdfReference(val uri: String, val pageCount: Int, val firstPage: Bitmap)

private fun persistStudioSamplePdf(context: Context, uri: Uri): StudioPdfReference {
  val folder = File(context.filesDir, "studio-sample-pdfs").apply { mkdirs() }
  val target = File(folder, "reference-" + System.currentTimeMillis() + ".pdf")
  val input = context.contentResolver.openInputStream(uri) ?: error("Unable to read selected PDF")
  input.use { source -> target.outputStream().use { sink -> source.copyTo(sink) } }
  val descriptor = ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY)
  descriptor.use { fd ->
    PdfRenderer(fd).use { renderer ->
      require(renderer.pageCount > 0) { "The selected PDF has no pages" }
      renderer.openPage(0).use { page ->
        val scale = minOf(1.0f, 1200f / page.width.toFloat())
        val bitmap = Bitmap.createBitmap((page.width * scale).toInt().coerceAtLeast(1),(page.height * scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(AColor.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return StudioPdfReference(Uri.fromFile(target).toString(), renderer.pageCount, bitmap)
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
private fun persistStudioSampleImage"""
if "private data class StudioPdfReference" not in s:
    if helper_anchor not in s: raise SystemExit("PDF helper insertion anchor missing")
    s = s.replace(helper_anchor, pdf_helpers, 1)
state_anchor = """  var studioSampleImageUri by rememberSaveable { mutableStateOf("") }
  val studioSampleImagePicker"""
state_new = """  var studioSampleImageUri by rememberSaveable { mutableStateOf("") }
  var studioSamplePdfUri by rememberSaveable { mutableStateOf("") }
  var studioSamplePdfPages by rememberSaveable { mutableIntStateOf(0) }
  var studioSamplePdfPreview by remember { mutableStateOf<Bitmap?>(null) }
  val studioSamplePdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
    if (picked == null) {
      studioSamplePdfUri = ""; studioSamplePdfPages = 0; studioSamplePdfPreview = null
    } else {
      runCatching { persistStudioSamplePdf(context, picked) }
        .onSuccess { reference ->
          studioSamplePdfUri = reference.uri; studioSamplePdfPages = reference.pageCount; studioSamplePdfPreview = reference.firstPage
          Toast.makeText(context, w("PDF reference loaded", "PDF نمونہ لوڈ ہو گیا"), Toast.LENGTH_SHORT).show()
        }
        .onFailure { Toast.makeText(context, it.localizedMessage ?: w("Could not read PDF", "PDF نہیں کھل سکی"), Toast.LENGTH_LONG).show() }
    }
  }
  val studioSampleImagePicker"""
if state_anchor in s: s = s.replace(state_anchor, state_new, 1)
elif "val studioSamplePdfPicker" not in s: raise SystemExit("PDF picker state anchor missing")
ui_anchor = """        if(studioSampleImageUri.isNotBlank()) {
          AsyncImage(model=studioSampleImageUri,contentDescription=w("Uploaded design example","اپ لوڈ کردہ ڈیزائن نمونہ"),modifier=Modifier.fillMaxWidth().height(150.dp),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
          TextButton(onClick={studioSampleImageUri=""}) { Text(w("Remove example","نمونہ ہٹائیں")) }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()) {"""
ui_new = """        if(studioSampleImageUri.isNotBlank()) {
          AsyncImage(model=studioSampleImageUri,contentDescription=w("Uploaded design example","اپ لوڈ کردہ ڈیزائن نمونہ"),modifier=Modifier.fillMaxWidth().height(150.dp),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
          TextButton(onClick={studioSampleImageUri=""}) { Text(w("Remove example","نمونہ ہٹائیں")) }
        }
        OutlinedButton(onClick={studioSamplePdfPicker.launch("application/pdf")},modifier=Modifier.fillMaxWidth()) {
          Text(w("Upload PDF design reference","PDF ڈیزائن نمونہ اپ لوڈ کریں"))
        }
        if(studioSamplePdfPreview != null) {
          Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
              Text(w("PDF reference • $studioSamplePdfPages pages • first page preview","PDF نمونہ • $studioSamplePdfPages صفحات • پہلے صفحے کا پیش منظر"),fontWeight=FontWeight.SemiBold)
              ComposeImage(bitmap=studioSamplePdfPreview!!.asImageBitmap(),contentDescription=w("First page of uploaded PDF","اپ لوڈ کردہ PDF کا پہلا صفحہ"),modifier=Modifier.fillMaxWidth().heightIn(max=280.dp))
              TextButton(onClick={studioSamplePdfUri="";studioSamplePdfPages=0;studioSamplePdfPreview=null}) { Text(w("Remove PDF reference","PDF نمونہ ہٹائیں")) }
            }
          }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()) {"""
if ui_anchor in s: s = s.replace(ui_anchor, ui_new, 1)
elif "Upload PDF design reference" not in s: raise SystemExit("PDF reference UI anchor missing")
p.write_text(s, encoding="utf-8")
print("Added PDF reference upload, local copy, page-count detection, and first-page rendering to Business Studio AI Designer.")
