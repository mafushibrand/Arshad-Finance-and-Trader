package com.example.util
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
object UrduAutoTranslator {
  fun needsUrduTranslation(value:String):Boolean = value.any { it in 'A'..'Z' || it in 'a'..'z' }
  fun needsEnglishTranslation(value:String):Boolean = value.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' || it in '\uFB50'..'\uFDFF' || it in '\uFE70'..'\uFEFF' }
  suspend fun translateForLanguage(value:String,targetUrdu:Boolean):String {
    val input=value.trim()
    if(input.isBlank()) return value
    if(targetUrdu && !needsUrduTranslation(input)) return value
    if(!targetUrdu && !needsEnglishTranslation(input)) return value
    val source=if(targetUrdu) TranslateLanguage.ENGLISH else TranslateLanguage.URDU
    val target=if(targetUrdu) TranslateLanguage.URDU else TranslateLanguage.ENGLISH
    val translator=Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build())
    try {
      translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).awaitResult()
      return translator.translate(input).awaitResult()
    } catch(error:Exception) {
      throw IllegalStateException("Translation model needs one internet download; after that it can work offline. / ترجمے کا ماڈل پہلی مرتبہ انٹرنیٹ سے ڈاؤن لوڈ ہوگا، پھر آف لائن بھی کام کر سکتا ہے۔",error)
    } finally { translator.close() }
  }
  suspend fun translateOrOriginal(value:String,targetUrdu:Boolean,onFailure:(String)->Unit = {}):String =
    try { translateForLanguage(value,targetUrdu) }
    catch(error:Exception) { onFailure(error.message ?: "Translation model unavailable / ترجمے کا ماڈل دستیاب نہیں"); value.trim() }
  suspend fun englishToUrdu(value:String):String = translateForLanguage(value,true)
  suspend fun urduToEnglish(value:String):String = translateForLanguage(value,false)
  private suspend fun <T> Task<T>.awaitResult():T = suspendCancellableCoroutine { c ->
    addOnSuccessListener { if(c.isActive) c.resume(it) }
    addOnFailureListener { if(c.isActive) c.resumeWithException(it) }
    addOnCanceledListener { c.cancel() }
  }
}
