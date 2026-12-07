#!/usr/bin/env python3
from pathlib import Path
import sys

root = Path(sys.argv[1])
p = root / "app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s = p.read_text(encoding="utf-8")

def once(old, new, label):
    global s
    count = s.count(old)
    if count != 1:
        raise SystemExit(f"{label}: expected exactly one anchor, found {count}")
    s = s.replace(old, new, 1)

if "BringIntoViewRequester" not in s:
    once("import androidx.compose.foundation.layout.*\n",
         "import androidx.compose.foundation.layout.*\nimport androidx.compose.foundation.relocation.BringIntoViewRequester\nimport androidx.compose.foundation.relocation.bringIntoViewRequester\n",
         "bring-into-view imports")
if "import androidx.compose.runtime.withFrameNanos" not in s:
    once("import androidx.compose.runtime.*\n",
         "import androidx.compose.runtime.*\nimport androidx.compose.runtime.withFrameNanos\n",
         "frame import")
once('  var aiPreviewVisible by rememberSaveable { mutableStateOf(false) }\n',
     '  var aiPreviewVisible by rememberSaveable { mutableStateOf(false) }\n  val aiPreviewRequester = remember { BringIntoViewRequester() }\n  LaunchedEffect(aiPreviewVisible, aiDesignDescription) {\n    if (aiPreviewVisible && aiDesignDescription.isNotBlank()) {\n      withFrameNanos { }\n      aiPreviewRequester.bringIntoView()\n    }\n  }\n',
     "AI preview scroll state")
once('Text(w(if(referenceExampleUri.isBlank()) "Upload example" else "Change example",if(referenceExampleUri.isBlank()) "نمونہ اپ لوڈ کریں" else "نمونہ تبدیل کریں"))',
     'Text(w(if(referenceExampleUri.isBlank()) "Upload reference image (PNG/JPG/WebP)" else "Change reference image",if(referenceExampleUri.isBlank()) "نمونہ تصویر اپ لوڈ کریں (PNG/JPG/WebP)" else "نمونہ تصویر تبدیل کریں"))',
     "reference upload label")
once('        if(aiPreviewVisible) StudioGeneratedPreview(\n',
     '        if(aiPreviewVisible) Box(Modifier.fillMaxWidth().bringIntoViewRequester(aiPreviewRequester)) {\n          StudioGeneratedPreview(\n',
     "preview container")
once('          referenceExampleUri=referenceExampleUri\n        )\n',
     '          referenceExampleUri=referenceExampleUri\n          )\n        }\n',
     "preview container close")
p.write_text(s, encoding="utf-8")

# Keep the same installed package/signing identity while making this a genuine newer build.
g = root / "app/build.gradle.kts"
v = g.read_text(encoding="utf-8")
if 'versionCode = 108' in v and 'versionName = "4.9.48"' in v:
    v = v.replace('versionCode = 108', 'versionCode = 109', 1).replace('versionName = "4.9.48"', 'versionName = "4.9.49"', 1)
elif not ('versionCode = 109' in v and 'versionName = "4.9.49"' in v):
    raise SystemExit("Unexpected version markers; refusing unsafe version change")
g.write_text(v, encoding="utf-8")
print("Applied AI preview visibility and explicit reference-image upload UI; version 4.9.49 / code 109.")
