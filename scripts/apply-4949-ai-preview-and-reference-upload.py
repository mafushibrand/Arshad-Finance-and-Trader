#!/usr/bin/env python3
from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s=p.read_text(encoding="utf-8")

# Explicit, independent sample-image picker. This avoids relying on earlier
# patch variants that may render an AI preview but omit the upload control.
if "studioSampleImagePicker" not in s:
    for imp in [
      "import android.net.Uri",
      "import java.io.File",
      "import androidx.activity.compose.rememberLauncherForActivityResult",
      "import androidx.activity.result.contract.ActivityResultContracts",
      "import coil.compose.AsyncImage"
    ]:
      if imp not in s:
        s=s.replace("package com.example.ui.screens\n","package com.example.ui.screens\n\n"+imp+"\n",1)
    helper='''private fun persistStudioSampleImage(context:Context,uri:Uri):String {
  val extension=when(context.contentResolver.getType(uri)) {
    "image/png" -> "png"
    "image/webp" -> "webp"
    else -> "jpg"
  }
  val folder=File(context.filesDir,"studio-sample-images").apply { mkdirs() }
  val target=File(folder,"sample-${System.currentTimeMillis()}.$extension")
  val input=context.contentResolver.openInputStream(uri) ?: error("Unable to read selected sample image")
  input.use { source -> target.outputStream().use { sink -> source.copyTo(sink) } }
  return Uri.fromFile(target).toString()
}

'''
    if "private fun persistStudioSampleImage(" not in s:
      marker="@Composable\nfun BusinessDocumentStudioScreen"
      if marker not in s: raise SystemExit("Business Studio screen declaration missing")
      s=s.replace(marker,helper+marker,1)
    state='''  var studioSampleImageUri by rememberSaveable { mutableStateOf("") }
  val studioSampleImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
    studioSampleImageUri = if(picked==null) "" else runCatching { persistStudioSampleImage(context,picked) }.getOrElse {
      Toast.makeText(context,it.localizedMessage ?: "Could not save sample image",Toast.LENGTH_LONG).show()
      ""
    }
  }
'''
    context_anchor="  val context= LocalContext.current\n"
    if context_anchor not in s: raise SystemExit("Business Studio context anchor missing")
    s=s.replace(context_anchor,context_anchor+state,1)
    prompt_anchor='''        OutlinedTextField(value=designPrompt,onValueChange={designPrompt=it},modifier=Modifier.fillMaxWidth(),label={Text(w("Describe the design you want","اپنا مطلوبہ ڈیزائن بیان کریں"))},placeholder={Text(w("e.g. luxury gold quotation for a construction company","مثلاً تعمیراتی کمپنی کے لیے گولڈن کوٹیشن"))},minLines=2)'''
    upload='''        OutlinedButton(onClick={studioSampleImagePicker.launch("image/*")},modifier=Modifier.fillMaxWidth()) {
          Icon(Icons.Default.Image,null); Spacer(Modifier.width(6.dp))
          Text(w("Upload example image (PNG/JPG/WebP)","نمونہ تصویر اپ لوڈ کریں (PNG/JPG/WebP)"))
        }
        if(studioSampleImageUri.isNotBlank()) {
          AsyncImage(model=studioSampleImageUri,contentDescription=w("Uploaded design example","اپ لوڈ کردہ ڈیزائن نمونہ"),modifier=Modifier.fillMaxWidth().height(150.dp),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
          TextButton(onClick={studioSampleImageUri=""}) { Text(w("Remove example","نمونہ ہٹائیں")) }
        }
'''
    if prompt_anchor not in s: raise SystemExit("AI prompt field anchor missing for upload UI")
    s=s.replace(prompt_anchor,prompt_anchor+"\n"+upload.rstrip(),1)

# Existing auto-scroll from the preceding workflow patch is required.
# BringIntoViewRequester and bringIntoView are experimental Foundation APIs.
# Opt in at the screen boundary so Kotlin compilation does not fail.
opt_in = "@OptIn(ExperimentalFoundationApi::class)\\n@Composable\\nfun BusinessDocumentStudioScreen"
plain = "@Composable\\nfun BusinessDocumentStudioScreen"
if opt_in.replace("\\\\n", "\\n") not in s:
  if plain.replace("\\\\n", "\\n") not in s:
    raise SystemExit("Business Studio composable declaration missing for Foundation opt-in")
  s=s.replace(plain.replace("\\\\n", "\\n"), opt_in.replace("\\\\n", "\\n"), 1)

if "aiPreviewRequester.bringIntoView()" not in s:
  raise SystemExit("AI preview auto-scroll is not wired")
if "studioSampleImagePicker.launch(\"image/*\")" not in s:
  raise SystemExit("Sample image picker insertion failed")
p.write_text(s,encoding="utf-8")

g=root/"app/build.gradle.kts"
v=g.read_text(encoding="utf-8")
if 'versionCode = 105' in v and 'versionName = "4.9.45"' in v:
  v=v.replace('versionCode = 105','versionCode = 109',1).replace('versionName = "4.9.45"','versionName = "4.9.49"',1)
elif 'versionCode = 108' in v and 'versionName = "4.9.48"' in v:
  v=v.replace('versionCode = 108','versionCode = 109',1).replace('versionName = "4.9.48"','versionName = "4.9.49"',1)
elif not ('versionCode = 109' in v and 'versionName = "4.9.49"' in v):
  raise SystemExit("Unexpected version markers; refusing unsafe version change")
g.write_text(v,encoding="utf-8")
print("Added independent persistent sample-image picker and visible preview; version 4.9.49 / code 109.")
