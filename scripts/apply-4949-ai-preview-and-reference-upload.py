#!/usr/bin/env python3
from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s=p.read_text(encoding="utf-8")

# The preceding workflow patch already installs BringIntoViewRequester. Do not
# duplicate its state/effect/wrapper; only add it when working from an older base.
if "val aiPreviewRequester = remember { BringIntoViewRequester() }" not in s:
    if "import androidx.compose.foundation.relocation.BringIntoViewRequester" not in s:
        s=s.replace("import androidx.compose.foundation.layout.*\n","import androidx.compose.foundation.layout.*\nimport androidx.compose.foundation.relocation.BringIntoViewRequester\nimport androidx.compose.foundation.relocation.bringIntoViewRequester\n",1)
    if "import androidx.compose.runtime.withFrameNanos" not in s:
        s=s.replace("import androidx.compose.runtime.*\n","import androidx.compose.runtime.*\nimport androidx.compose.runtime.withFrameNanos\n",1)
    anchor='  var aiPreviewVisible by rememberSaveable { mutableStateOf(false) }'
    if anchor not in s: raise SystemExit("AI preview state anchor missing")
    s=s.replace(anchor,anchor+'\n  val aiPreviewRequester = remember { BringIntoViewRequester() }\n  LaunchedEffect(aiPreviewVisible, aiDesignDescription) { if(aiPreviewVisible && aiDesignDescription.isNotBlank()) { withFrameNanos { }; aiPreviewRequester.bringIntoView() } }',1)
    old='        if(aiPreviewVisible) StudioGeneratedPreview(\n'
    if old in s:
        s=s.replace(old,'        if(aiPreviewVisible) Box(Modifier.fillMaxWidth().bringIntoViewRequester(aiPreviewRequester)) {\n          StudioGeneratedPreview(\n',1)
        close='          referenceExampleUri=referenceExampleUri\n        )\n'
        if close not in s: raise SystemExit("AI preview close anchor missing")
        s=s.replace(close,'          referenceExampleUri=referenceExampleUri\n          )\n        }\n',1)

# Make the sample upload purpose unmistakable, independent of any translated
# button label introduced by earlier UI patches.
hint='        Text(w("Choose a sample image (PNG/JPG/WebP) to guide your layout","اپنے ڈیزائن کی رہنمائی کے لیے نمونہ تصویر منتخب کریں (PNG/JPG/WebP)"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)\n'
if "Choose a sample image (PNG/JPG/WebP)" not in s:
    anchor='        Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {\n          OutlinedButton(onClick={referenceExamplePicker.launch("image/*")}'
    if anchor in s:
        s=s.replace(anchor,hint+anchor,1)
    elif 'referenceExamplePicker.launch("image/*")' in s:
        # A prior patch may have changed the surrounding row; put the hint
        # immediately before the existing picker button.
        needle='OutlinedButton(onClick={referenceExamplePicker.launch("image/*")}'
        if needle not in s: raise SystemExit("Reference image picker is not wired")
        s=s.replace(needle,hint+'          '+needle,1)
    else:
        raise SystemExit("Reference image picker is not wired")

if 'aiPreviewRequester.bringIntoView()' not in s:
    raise SystemExit("AI preview auto-scroll is not wired")
if 'referenceExamplePicker.launch("image/*")' not in s:
    raise SystemExit("Reference image picker is not wired")
p.write_text(s,encoding="utf-8")

g=root/"app/build.gradle.kts"
v=g.read_text(encoding="utf-8")
if 'versionCode = 108' in v and 'versionName = "4.9.48"' in v:
    v=v.replace('versionCode = 108','versionCode = 109',1).replace('versionName = "4.9.48"','versionName = "4.9.49"',1)
elif not ('versionCode = 109' in v and 'versionName = "4.9.49"' in v):
    raise SystemExit("Unexpected version markers; refusing unsafe version change")
g.write_text(v,encoding="utf-8")
print("Applied visible sample-image guidance and verified wired picker/auto-scroll; version 4.9.49 / code 109.")
