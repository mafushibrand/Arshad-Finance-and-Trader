package com.example.ui.screens

import androidx.activity.compose.BackHandler
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.ui.FinanceUiState
import com.example.util.UrduAutoTranslator
import kotlinx.coroutines.launch

@Composable
fun TranslationCenterScreen(state: FinanceUiState, onBack:()->Unit = {}) {
  val context=LocalContext.current
  BackHandler { onBack() }
  val scope= rememberCoroutineScope()
  var targetUrdu by rememberSaveable { mutableStateOf(state.appLanguage==AppLanguage.URDU) }
  var input by rememberSaveable { mutableStateOf("") }
  var output by rememberSaveable { mutableStateOf("") }
  var error by rememberSaveable { mutableStateOf("") }
  var translating by remember { mutableStateOf(false) }
  PremiumPage(state.word("Urdu ↔ English translator","اردو ↔ انگریزی مترجم"),state.word("Translate names, product details, notes and messages","نام، سامان کی تفصیل، نوٹس اور پیغامات کا ترجمہ"),Icons.Default.Translate,footer={OutlinedButton(onClick=onBack,modifier=Modifier.fillMaxWidth().padding(16.dp).heightIn(min=50.dp)){Icon(Icons.Default.ArrowBack,null);Text(state.word("Back to app","ایپ پر واپس جائیں"))}}) {
    item { Card(shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) { Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
      Text(state.word("Translation direction","ترجمے کی سمت"),fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onPrimaryContainer)
      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        FilterChip(selected=targetUrdu,onClick={targetUrdu=true},label={Text("English → اردو")})
        FilterChip(selected=!targetUrdu,onClick={targetUrdu=false},label={Text("اردو → English")})
      }
      Text(state.word("Input text","اصل عبارت"),fontWeight=FontWeight.SemiBold)
      OutlinedTextField(value=input,onValueChange={input=it;error=""},modifier=Modifier.fillMaxWidth().heightIn(min=140.dp),placeholder={Text(state.word("Type or paste text here…","یہاں عبارت لکھیں یا پیسٹ کریں…"))})
      Button(onClick={
        if(input.isBlank()){error=state.word("Enter text to translate","ترجمے کے لیے عبارت درج کریں");return@Button}
        translating=true;error="";output=""
        scope.launch { try { output=UrduAutoTranslator.translateForLanguage(input,targetUrdu) } catch(failure:Exception) { error=failure.message ?: state.word("Translation failed","ترجمہ ناکام ہو گیا") } finally { translating=false } }
      },enabled=!translating,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) {
        if(translating) CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp) else Icon(Icons.Default.SwapHoriz,null)
        Spacer(Modifier.width(8.dp));Text(if(translating)state.word("Preparing language model…","ترجمے کا ماڈل تیار ہو رہا ہے…") else state.word("Translate","ترجمہ کریں"))
      }
      if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
    } } }
    if(output.isNotBlank()) item { Card(shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) { Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
      Row { Text(state.word("Translated result","ترجمہ شدہ عبارت"),modifier=Modifier.weight(1f),fontWeight=FontWeight.Bold);IconButton(onClick={val cm=context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager;cm.setPrimaryClip(ClipData.newPlainText("translation",output))}){Icon(Icons.Default.ContentCopy,state.word("Copy","کاپی"))} }
      Text(output,style=MaterialTheme.typography.bodyLarge)
    } } }
    item { Text(state.word("First use requires an internet connection to download Google's on-device language model. After the model is downloaded, translation can run offline. Translation quality may vary for names, slang and mixed Urdu/Roman Urdu.","پہلی بار گوگل کا زبان ماڈل ڈاؤن لوڈ کرنے کے لیے انٹرنیٹ درکار ہے۔ ماڈل ڈاؤن لوڈ ہونے کے بعد ترجمہ آف لائن بھی ہو سکتا ہے۔ ناموں، محاوروں اور رومن اردو میں نتیجہ مختلف ہو سکتا ہے۔"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
  }
}
