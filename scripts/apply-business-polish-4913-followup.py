from pathlib import Path
import sys
root=Path(sys.argv[1])

def update(rel, fn):
 p=root/rel; s=p.read_text(encoding="utf-8"); n=fn(s)
 if n!=s: p.write_text(n,encoding="utf-8"); print("Updated",rel)

def inventory(s):
 s=s.replace('uiState.word("Add new product", "نیا سامان شامل کریں")','uiState.word("Add New Product", "نیا سامان شامل کریں")',1)
 if "import coil.compose.AsyncImage" not in s:
  s=s.replace("import androidx.compose.ui.unit.sp\n","import androidx.compose.ui.unit.sp\nimport androidx.compose.ui.layout.ContentScale\nimport coil.compose.AsyncImage\n",1)
 s=s.replace('leadingEmoji: String = "",\n  controls:', 'leadingEmoji: String = "", imageUri: String = "",\n  controls:',1)
 s=s.replace("""          if (leadingEmoji.isNotBlank()) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {""","""          if (imageUri.isNotBlank()) {
            AsyncImage(model=imageUri,contentDescription=title,contentScale=ContentScale.Crop,modifier=Modifier.size(48.dp))
          } else if (leadingEmoji.isNotBlank()) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {""",1)
 return s
update("app/src/main/java/com/example/ui/screens/PremiumInventoryScreen.kt",inventory)

def translator(s):
 if "import androidx.activity.compose.BackHandler" not in s:
  s=s.replace("package com.example.ui.screens\n","package com.example.ui.screens\n\nimport androidx.activity.compose.BackHandler",1)
 if "import androidx.compose.material.icons.filled.ArrowBack" not in s:
  s=s.replace("import androidx.compose.material.icons.filled.ContentCopy\n","import androidx.compose.material.icons.filled.ArrowBack\nimport androidx.compose.material.icons.filled.ContentCopy\n",1)
 s=s.replace("fun TranslationCenterScreen(state: FinanceUiState) {","fun TranslationCenterScreen(state: FinanceUiState, onBack:()->Unit = {}) {",1)
 s=s.replace("""  val context=LocalContext.current
  val scope= rememberCoroutineScope()""","""  val context=LocalContext.current
  BackHandler { onBack() }
  val scope= rememberCoroutineScope()""",1)
 old='''PremiumPage(state.word("Urdu ↔ English translator","اردو ↔ انگریزی مترجم"),state.word("Translate names, product details, notes and messages","نام، سامان کی تفصیل، نوٹس اور پیغامات کا ترجمہ"),Icons.Default.Translate) {'''
 new='''PremiumPage(state.word("Urdu ↔ English translator","اردو ↔ انگریزی مترجم"),state.word("Translate names, product details, notes and messages","نام، سامان کی تفصیل، نوٹس اور پیغامات کا ترجمہ"),Icons.Default.Translate,footer={OutlinedButton(onClick=onBack,modifier=Modifier.fillMaxWidth().padding(16.dp).heightIn(min=50.dp)){Icon(Icons.Default.ArrowBack,null);Text(state.word("Back to app","ایپ پر واپس جائیں"))}}) {'''
 s=s.replace(old,new,1)
 return s
update("app/src/main/java/com/example/ui/screens/TranslationCenterScreen.kt",translator)

def main(s):
 return s.replace("TranslationCenterScreen(uiState)","TranslationCenterScreen(uiState) { viewModel.selectTab(FinanceTab.HOME) }")
update("app/src/main/java/com/example/MainActivity.kt",main)
print("Applied 4.9.13 UI wiring follow-up.")
