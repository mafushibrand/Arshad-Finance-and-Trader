package com.example.ui.screens

import android.content.Context

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image as ComposeImage
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.FinanceUiState
import coil.compose.AsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject


private const val STUDIO_TERMS_EN = "Prices valid for the stated period. Work starts after approval."
private const val STUDIO_TERMS_UR = "قیمتیں درج مدت تک مؤثر ہیں۔ منظوری کے بعد کام شروع ہوگا۔"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BusinessDocumentStudioScreen(
  state: FinanceUiState, initialKind: String = "INVOICE",
  onToggleLanguage: (() -> Unit)? = null, onAppearance: (() -> Unit)? = null, onBack: () -> Unit
) {
  val urdu=state.appLanguage==com.example.data.model.AppLanguage.URDU
  fun w(en:String,ur:String)=if(urdu)ur else en
  val profile=state.businessProfile
  var kind by rememberSaveable(initialKind) { mutableStateOf(initialKind) }
  var designId by rememberSaveable { mutableStateOf("brand") }
  var number by rememberSaveable { mutableStateOf(StudioDocumentNumber.create(profile.invoicePrefix,"INV",SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date()))) }
  var customer by rememberSaveable { mutableStateOf("") }
  var phone by rememberSaveable { mutableStateOf("") }
  var address by rememberSaveable { mutableStateOf("") }
  var advance by rememberSaveable { mutableStateOf("0") }
  var note by rememberSaveable { mutableStateOf("") }
  var discount by rememberSaveable { mutableStateOf("0") }
  var taxRate by rememberSaveable { mutableStateOf((if(profile.isFbrTaxEnabled)profile.fbrTaxRatePercent else 0.0).toString()) }
  var validityDays by rememberSaveable { mutableStateOf("15") }
  var quotationTerms by rememberSaveable { mutableStateOf(STUDIO_TERMS_EN) }
  val visibleTerms = if (quotationTerms == STUDIO_TERMS_EN || quotationTerms == STUDIO_TERMS_UR)
    w(STUDIO_TERMS_EN, STUDIO_TERMS_UR) else quotationTerms
  var billDueDate by rememberSaveable { mutableStateOf("") }
  var letterheadFooter by rememberSaveable { mutableStateOf("") }
  var designPrompt by rememberSaveable { mutableStateOf("") }
  var studioTab by rememberSaveable { mutableStateOf("EDIT") }
  var showTemplateControls by rememberSaveable { mutableStateOf(false) }
  var referencePanel by rememberSaveable { mutableStateOf(false) }
  val scroll = rememberScrollState()
  LaunchedEffect(studioTab, showTemplateControls, referencePanel) { scroll.scrollTo(0) }
  BackHandler {
    when {
      studioTab == "DESIGN" && showTemplateControls -> showTemplateControls = false
      studioTab != "EDIT" -> studioTab = "EDIT"
      else -> onBack()
    }
  }
  var aiLayout by rememberSaveable { mutableStateOf("editorial") }
  var draftTitle by rememberSaveable { mutableStateOf("") }
  var cardName by rememberSaveable { mutableStateOf(StudioCardSample.name) }
  var cardOwner by rememberSaveable { mutableStateOf(profile.ownerName) }
  var cardRole by rememberSaveable { mutableStateOf("") }
  var cardPhone by rememberSaveable { mutableStateOf(profile.phone) }
  var cardAddress by rememberSaveable { mutableStateOf(profile.address) }
  var cardTagline by rememberSaveable { mutableStateOf(profile.tagline) }
  var cardLogo by rememberSaveable { mutableStateOf(profile.logoImageUri) }
  var cardPhoto by rememberSaveable { mutableStateOf("") }
  var cardEmail by rememberSaveable { mutableStateOf("") }
  var cardWebsite by rememberSaveable { mutableStateOf("") }
  var cardContactIcons by rememberSaveable { mutableStateOf(true) }
  var documentPhone by rememberSaveable { mutableStateOf(profile.phone) }
  var documentEmail by rememberSaveable { mutableStateOf("") }
  var documentWebsite by rememberSaveable { mutableStateOf("") }
  var documentAddress by rememberSaveable { mutableStateOf(profile.address) }
  var documentLogo by rememberSaveable { mutableStateOf(profile.logoImageUri) }
  var documentContactIcons by rememberSaveable { mutableStateOf(true) }
  var documentDate by rememberSaveable { mutableStateOf("") }
  var letterheadSubject by rememberSaveable { mutableStateOf("") }
  var showContactEditor by rememberSaveable { mutableStateOf(false) }
  var kindMenu by remember { mutableStateOf(false) }
  val canvasEdits = rememberSaveable(saver = listSaver(
    save = { edits: androidx.compose.runtime.snapshots.SnapshotStateMap<String, String> ->
      edits.entries.map { entry -> JSONObject().put("key", entry.key).put("data", entry.value).toString() }
    },
    restore = { entries -> mutableStateMapOf<String, String>().apply {
      entries.forEach { item -> JSONObject(item).let { put(it.getString("key"), it.getString("data")) } }
    } }
  )) { mutableStateMapOf<String, String>() }
  val editHistory = remember { mutableStateMapOf<String, StudioEditTimeline>() }
  fun commitCanvasEdit(page: String, next: String) {
    val current = canvasEdits[page].orEmpty()
    if (next == current) return
    editHistory[page] = (editHistory[page] ?: StudioEditTimeline()).record(current)
    canvasEdits[page] = next
  }
  fun stepCanvasHistory(page: String, redo: Boolean) {
    val timeline = editHistory[page] ?: return
    val current = canvasEdits[page].orEmpty()
    val (value, changed) = (if (redo) timeline.redo(current) else timeline.undo(current)) ?: return
    canvasEdits[page] = value
    editHistory[page] = changed
  }
  val lines=rememberSaveable(saver = listSaver(
    save = { items: androidx.compose.runtime.snapshots.SnapshotStateList<StudioLine> ->
      items.map { JSONArray(listOf(it.description, it.quantity, it.rate)).toString() }
    },
    restore = { entries -> mutableStateListOf<StudioLine>().apply {
      entries.forEach { value -> JSONArray(value).let { add(StudioLine(it.getString(0), it.getString(1), it.getString(2))) } }
    } }
  )) { mutableStateListOf(StudioLine()) }
  val parsedDiscount=discount.toDoubleOrNull()?.takeIf{it.isFinite()} ?: 0.0
  val parsedTaxRate=taxRate.toDoubleOrNull()?.takeIf{it.isFinite()} ?: 0.0
  val totals=StudioDocumentMath.calculate(lines,parsedDiscount,parsedTaxRate)
  val subtotal=totals.subtotal
  val total=totals.grandTotal
  val paid=(advance.toDoubleOrNull()?.takeIf(Double::isFinite) ?: 0.0).coerceAtLeast(0.0)
  val billPaymentStatus=StudioBillStatus.from(total,paid)
  val due=StudioMath.due(total,paid)
  val context = LocalContext.current
  val studioScope = rememberCoroutineScope()
  var referencePrimary by rememberSaveable { mutableIntStateOf(0) }
  var referenceAccent by rememberSaveable { mutableIntStateOf(0) }
  var loadingReference by remember { mutableStateOf(false) }
  var paletteHistory by remember { mutableStateOf(StudioEditTimeline()) }
  fun paletteSnapshot() = JSONObject().put("theme", designId)
    .put("primary", referencePrimary).put("accent", referenceAccent).toString()
  fun choosePalette(id: String, primary: Int = 0, accent: Int = 0) {
    if (designId == id && referencePrimary == primary && referenceAccent == accent) return
    paletteHistory = paletteHistory.record(paletteSnapshot())
    designId = id
    referencePrimary = primary
    referenceAccent = accent
  }
  fun stepPalette(redo: Boolean) {
    val current = paletteSnapshot()
    val (value, history) = (if (redo) paletteHistory.redo(current) else paletteHistory.undo(current)) ?: return
    val saved = JSONObject(value)
    designId = saved.getString("theme")
    referencePrimary = saved.getInt("primary")
    referenceAccent = saved.getInt("accent")
    paletteHistory = history
  }
  val selectedTheme = if (designId == "card-preset") {
    StudioThemes.get("emerald").copy(id = "card-preset")
  } else if (referencePrimary != 0 && referenceAccent != 0) {
    StudioThemes.get(designId).copy(start = referencePrimary, end = referenceAccent, accent = referenceAccent)
  } else if (designId == "brand") {
    StudioThemes.withBranding("emerald", profile.brandPrimaryColorHex, profile.brandAccentColorHex)
  } else StudioThemes.get(designId)
  var studioSampleImageUri by rememberSaveable { mutableStateOf("") }
  var studioSamplePdfUri by rememberSaveable { mutableStateOf("") }
  var studioSamplePdfPages by rememberSaveable { mutableIntStateOf(0) }
  var studioSamplePdfPage by rememberSaveable { mutableIntStateOf(0) }
  var studioSamplePdfPreview by remember { mutableStateOf<Bitmap?>(null) }
  var useRebuiltReference by rememberSaveable { mutableStateOf(false) }
  var referenceBack by rememberSaveable { mutableStateOf(false) }
  var requestedCanvasPage by rememberSaveable { mutableIntStateOf(0) }
  val rebuiltReferences = rememberSaveable(saver = listSaver(
    save = { entries: androidx.compose.runtime.snapshots.SnapshotStateMap<String, String> ->
      entries.entries.map { JSONObject().put("key", it.key).put("doc", it.value).toString() }
    },
    restore = { entries -> mutableStateMapOf<String, String>().apply {
      entries.forEach { raw -> JSONObject(raw).let { put(it.getString("key"), it.getString("doc")) } }
    } }
  )) { mutableStateMapOf<String, String>() }

  fun applyRebuiltDocument(document: StudioCanvasDocument, savedId: String) {
    val slot = if (document.side == StudioCanvasSide.BACK) 1 else 0
    val page = StudioLayoutPage(document)
    val key = studioPageKey(page, slot)
    canvasEdits.remove(key)
    editHistory.remove(key)
    rebuiltReferences[key] = savedId
    useRebuiltReference = true
    requestedCanvasPage = slot
  }

  suspend fun rebuild(bitmap: Bitmap) {
    val canvasKind = StudioCanvasKind.valueOf(kind)
    val side = if (canvasKind != StudioCanvasKind.BUSINESS_CARD) StudioCanvasSide.PAGE
      else if (referenceBack) StudioCanvasSide.BACK else StudioCanvasSide.FRONT
    val document = StudioReferenceImport.extract(context, bitmap, canvasKind, side)
    val savedId = withContext(Dispatchers.IO) { StudioReferenceImport.persist(context, document) }
    applyRebuiltDocument(document, savedId)
    val count = document.elements.count { it.id.startsWith("reference-line-") }
    Toast.makeText(context, if (count > 0) w("$count editable text lines", "$count قابلِ ترمیم سطریں")
      else w("Artwork imported. Add text or use Replace area.", "آرٹ ورک شامل ہے۔ متن شامل کریں یا جگہ بدلیں منتخب کریں۔"), Toast.LENGTH_LONG).show()
  }

  fun reflowCanvas() {
    canvasEdits.keys.filter { it.startsWith("$kind-") }.forEach { key ->
      canvasEdits[key]?.let { commitCanvasEdit(key, StudioLayoutEdits.reflow(it)) }
    }
  }
  fun applyReference(style: StudioReferenceStyle) {
    choosePalette(style.themeId, style.primary, style.accent)
    aiLayout = if (kind == "LETTERHEAD") style.letterheadLayout else style.layout
    useRebuiltReference = false
    reflowCanvas()
    showTemplateControls = false
    studioTab = "DESIGN"
  }

  fun useReferenceSource(copyArtwork: Boolean) {
    val imageUri = studioSampleImageUri
    val pdfPath = Uri.parse(studioSamplePdfUri).path
    if (imageUri.isBlank() && pdfPath.isNullOrBlank()) return
    studioScope.launch {
      loadingReference = true
      try {
        val bitmap = withContext(Dispatchers.IO) {
          if (imageUri.isNotBlank()) StudioReferenceImport.decode(context, Uri.parse(imageUri))
          else readStudioSamplePdf(File(requireNotNull(pdfPath)), studioSamplePdfPage).firstPage
        }
        try {
          if (copyArtwork) {
            rebuild(bitmap)
            showTemplateControls = false
            studioTab = "DESIGN"
          } else {
            applyReference(withContext(Dispatchers.Default) { StudioReferenceAnalyzer.analyze(bitmap) })
          }
        } finally {
          bitmap.recycle()
        }
      } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        Toast.makeText(context, w("Could not apply this reference", "یہ نمونہ استعمال نہیں ہو سکا"), Toast.LENGTH_LONG).show()
      } finally {
        loadingReference = false
      }
    }
  }

  val studioSamplePdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
    if (picked != null) studioScope.launch {
      loadingReference = true
      try {
        val (reference, style) = withContext(Dispatchers.IO) {
          val reference = persistStudioSamplePdf(context, picked)
          reference to StudioReferenceAnalyzer.analyze(reference.firstPage)
        }
        studioSampleImageUri = ""
        studioSamplePdfUri = reference.uri
        studioSamplePdfPages = reference.pageCount
        studioSamplePdfPage = 0
        studioSamplePdfPreview = reference.firstPage
        applyReference(style)
        rebuild(reference.firstPage)
      } catch (failure: java.util.concurrent.CancellationException) {
        throw failure
      } catch (failure: Exception) {
        Toast.makeText(context, w("Could not open this PDF", "یہ PDF نہیں کھل سکی"), Toast.LENGTH_LONG).show()
      } finally {
        loadingReference = false
      }
    }
  }
  val studioSampleImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { picked ->
    if (picked != null) studioScope.launch {
      loadingReference = true
      try {
        val (uri, bitmap) = withContext(Dispatchers.IO) {
          val uri = persistStudioSampleImage(context, picked)
          uri to StudioReferenceImport.decode(context, Uri.parse(uri))
        }
        try {
          val style = withContext(Dispatchers.Default) { StudioReferenceAnalyzer.analyze(bitmap) }
          studioSampleImageUri = uri
          studioSamplePdfUri = ""
          studioSamplePdfPages = 0
          studioSamplePdfPreview = null
          applyReference(style)
          rebuild(bitmap)
        } finally {
          bitmap.recycle()
        }
      } catch (failure: java.util.concurrent.CancellationException) {
        throw failure
      } catch (failure: Exception) {
        Toast.makeText(context, w("Could not open this image", "یہ تصویر نہیں کھل سکی"), Toast.LENGTH_LONG).show()
      } finally {
        loadingReference = false
      }
    }
  }
  LaunchedEffect(studioSamplePdfUri, studioSamplePdfPage) {
    if (studioSamplePdfUri.isNotBlank() && studioSamplePdfPreview == null) {
      val reference = withContext(Dispatchers.IO) {
        try { readStudioSamplePdf(File(requireNotNull(Uri.parse(studioSamplePdfUri).path)), studioSamplePdfPage) }
        catch (failure: Exception) { null }
      }
      studioSamplePdfPages = reference?.pageCount ?: 0
      studioSamplePdfPreview = reference?.firstPage
    }
  }
  fun useReferencePage(index: Int) {
    val path = Uri.parse(studioSamplePdfUri).path ?: return
    studioScope.launch {
      loadingReference = true
      try {
        val (page, style) = withContext(Dispatchers.IO) {
          val page = readStudioSamplePdf(File(path), index)
          page to StudioReferenceAnalyzer.analyze(page.firstPage)
        }
        studioSamplePdfPreview = page.firstPage
        studioSamplePdfPages = page.pageCount
        studioSamplePdfPage = index
        applyReference(style)
        rebuild(page.firstPage)
      } catch (failure: java.util.concurrent.CancellationException) {
        throw failure
      } catch (failure: Exception) {
        Toast.makeText(context, w("Could not open this page", "یہ صفحہ نہیں کھل سکا"), Toast.LENGTH_LONG).show()
      } finally {
        loadingReference = false
      }
    }
  }

  fun importCardImage(picked: Uri?, update: (String) -> Unit) {
    if (picked != null) studioScope.launch {
      try {
        update(withContext(Dispatchers.IO) { persistStudioSampleImage(context, picked) })
      } catch (failure: java.util.concurrent.CancellationException) {
        throw failure
      } catch (failure: Exception) {
        Toast.makeText(context, w("Could not open this image", "یہ تصویر نہیں کھل سکی"), Toast.LENGTH_LONG).show()
      }
    }
  }
  val cardLogoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { importCardImage(it) { uri -> cardLogo = uri } }
  val cardPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { importCardImage(it) { uri -> cardPhoto = uri } }
  val documentLogoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { importCardImage(it) { uri -> documentLogo = uri } }

  val studioPrefs=remember(context){context.getSharedPreferences("business_studio_saved_designs",Context.MODE_PRIVATE)}
  val savedDesigns=remember { mutableStateListOf<String>().apply { runCatching { val arr=JSONArray(studioPrefs.getString("drafts","[]"));for(i in 0 until arr.length())add(arr.getString(i)) } } }
  fun persistDesigns(){studioPrefs.edit().putString("drafts",JSONArray(savedDesigns).toString()).apply()}
  var editingDraftIndex by rememberSaveable { mutableStateOf(-1) }
  var shownRevisions by remember { mutableIntStateOf(-1) }
  var showTrash by rememberSaveable { mutableStateOf(false) }
  fun loadDesign(raw: String, index: Int, useAsTemplate: Boolean = false) {
    val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return
    kind = obj.optString("kind", "INVOICE")
    number = if (useAsTemplate) StudioDocumentNumber.create(profile.invoicePrefix, kind,
      SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date())) else obj.optString("number", number)
    customer = obj.optString("customer")
    phone = obj.optString("phone")
    address = obj.optString("address")
    advance = obj.optString("advance", "0")
    note = obj.optString("note")
    discount = obj.optString("discount", "0")
    taxRate = obj.optString("taxRate", (if (profile.isFbrTaxEnabled) profile.fbrTaxRatePercent else 0.0).toString())
    validityDays = obj.optString("validityDays", "15")
    quotationTerms = obj.optString("quotationTerms", quotationTerms)
    billDueDate = obj.optString("billDueDate")
    letterheadFooter = obj.optString("letterheadFooter")
    designId = obj.optString("theme", "emerald")
    paletteHistory = StudioEditTimeline()
    designPrompt = obj.optString("designPrompt")
    aiLayout = obj.optString("aiLayout", "editorial")
    referencePrimary = obj.optInt("referencePrimary")
    referenceAccent = obj.optInt("referenceAccent")
    studioSampleImageUri = obj.optString("sampleImageUri")
    val pdfUri = obj.optString("samplePdfUri")
    val pageIndex = obj.optInt("samplePdfPage", 0)
    if (pdfUri != studioSamplePdfUri || pageIndex != studioSamplePdfPage) {
      studioSamplePdfPage = pageIndex
      studioSamplePdfPreview = null
      studioSamplePdfPages = 0
      studioSamplePdfUri = pdfUri
    }
    cardEmail = obj.optString("cardEmail")
    cardWebsite = obj.optString("cardWebsite")
    cardContactIcons = obj.optBoolean("cardContactIcons", true)
    documentPhone = obj.optString("documentPhone", profile.phone)
    documentEmail = obj.optString("documentEmail")
    documentWebsite = obj.optString("documentWebsite")
    documentAddress = obj.optString("documentAddress", profile.address)
    documentLogo = obj.optString("documentLogo", profile.logoImageUri)
    documentContactIcons = obj.optBoolean("documentContactIcons", true)
    documentDate = obj.optString("documentDate")
    letterheadSubject = obj.optString("letterheadSubject")
    cardName = obj.optString("cardName", StudioCardSample.name)
    cardOwner = obj.optString("cardOwner", profile.ownerName)
    cardRole = obj.optString("cardRole")
    cardPhone = obj.optString("cardPhone", profile.phone)
    cardAddress = obj.optString("cardAddress", profile.address)
    cardTagline = obj.optString("cardTagline", profile.tagline)
    cardLogo = obj.optString("cardLogo", profile.logoImageUri)
    cardPhoto = obj.optString("cardPhoto")
    canvasEdits.keys.filter { it.startsWith("$kind-") }.forEach(canvasEdits::remove)
    editHistory.keys.filter { it.startsWith("$kind-") }.forEach(editHistory::remove)
    rebuiltReferences.keys.filter { it.startsWith("$kind-") }.forEach(rebuiltReferences::remove)
    obj.optJSONObject("rebuiltReferences")?.let { saved ->
      saved.keys().forEach { page -> rebuiltReferences[page] = saved.getString(page) }
    }
    useRebuiltReference = obj.optBoolean("useRebuiltReference")
    obj.optJSONObject("canvasEdits")?.let { saved ->
      saved.keys().forEach { page -> canvasEdits[page] = saved.getString(page) }
    }
    editingDraftIndex = index
    draftTitle = if (useAsTemplate) "" else obj.optString("name")
    requestedCanvasPage = 0
    showTemplateControls = false
    val savedLines = obj.optJSONArray("lines") ?: JSONArray()
    lines.clear()
    for (i in 0 until savedLines.length()) {
      val line = savedLines.optJSONObject(i) ?: continue
      lines.add(StudioLine(line.optString("description"), line.optString("quantity", "1"), line.optString("rate", "0")))
    }
    if (lines.isEmpty()) lines.add(StudioLine())
    studioTab = "DESIGN"
  }

  fun saveCurrentDesign(asCopy: Boolean = false, asTemplate: Boolean = false) {
    val title = draftTitle.ifBlank { if (kind == "BUSINESS_CARD") cardName.ifBlank { kind } else customer.ifBlank { "$kind $number" } }
    val name=if (asCopy) title+w(" (copy)", " (نقل)") else title
    val obj=JSONObject().put("name",name).put("kind",kind).put("number",number).put("customer",customer).put("phone",phone).put("address",address).put("advance",advance).put("note",note).put("discount",discount).put("taxRate",taxRate).put("validityDays",validityDays).put("quotationTerms",quotationTerms).put("billPaymentStatus",billPaymentStatus).put("billDueDate",billDueDate).put("letterheadFooter",letterheadFooter).put("theme",designId).put("designPrompt",designPrompt).put("aiLayout",aiLayout).put("referencePrimary",referencePrimary).put("referenceAccent",referenceAccent).put("sampleImageUri",studioSampleImageUri).put("samplePdfUri",studioSamplePdfUri).put("samplePdfPage",studioSamplePdfPage) .put("cardEmail",cardEmail).put("cardWebsite",cardWebsite) .put("cardName", cardName).put("cardOwner", cardOwner).put("cardPhone", cardPhone).put("cardAddress", cardAddress)
      .put("documentPhone", documentPhone).put("documentEmail", documentEmail)
      .put("documentWebsite", documentWebsite).put("documentAddress", documentAddress).put("documentLogo", documentLogo)
      .put("documentContactIcons", documentContactIcons).put("documentDate", documentDate).put("letterheadSubject", letterheadSubject)
      .put("cardContactIcons", cardContactIcons).put("cardRole", cardRole).put("cardTagline", cardTagline).put("cardLogo", cardLogo).put("cardPhoto", cardPhoto)
      .put("canvasEdits", JSONObject(canvasEdits.filterKeys { it.startsWith("$kind-") }))
      .put("rebuiltReferences", JSONObject(rebuiltReferences.filterKeys { it.startsWith("$kind-") }))
      .put("useRebuiltReference", useRebuiltReference)
    val arr=JSONArray();lines.forEach{arr.put(JSONObject().put("description",it.description).put("quantity",it.quantity).put("rate",it.rate))};obj.put("lines",arr)
    val current = savedDesigns.getOrNull(editingDraftIndex)?.let { runCatching { JSONObject(it) }.getOrNull() }
    val existingTemplate = current?.optBoolean("template") == true
    val index = if (asCopy || asTemplate && !existingTemplate) -1 else editingDraftIndex
    val previous = savedDesigns.getOrNull(index)
    if (asTemplate || existingTemplate) obj.put("template", true)
    val saved = StudioSavedRevisions.save(obj, previous, System.currentTimeMillis()).toString()
    if (previous == null) {
      savedDesigns.add(saved)
      editingDraftIndex = savedDesigns.lastIndex
    } else savedDesigns[index] = saved
    persistDesigns()
    draftTitle = name
    Toast.makeText(context, if (asTemplate || existingTemplate) w("Template saved on this device", "ٹیمپلیٹ اس ڈیوائس میں محفوظ ہو گیا")
      else w("Design saved on this device", "ڈیزائن اس ڈیوائس میں محفوظ ہو گیا"), Toast.LENGTH_SHORT).show()
  }

  fun useCardSampleDetails() {
    val sample = studioIndustrySample(aiLayout, urdu)
    val fields = sample?.fields ?: StudioCardSample.fields
    cardName = StudioCardSample.name
    cardOwner = StudioCardSample.owner
    cardRole = sample?.role ?: labelSample(fields.role, urdu)
    cardPhone = fields.phone
    cardEmail = fields.email
    cardWebsite = fields.website
    cardAddress = fields.address
    cardTagline = sample?.tagline ?: labelSample(StudioCardSample.tagline, urdu)
  }

  fun selectKind(next: String) {
    if (kind == next) return
    kind = next
    useRebuiltReference = rebuiltReferences.keys.any { it.startsWith("$next-") }
    requestedCanvasPage = 0
    if (studioSampleImageUri.isBlank() && studioSamplePdfUri.isBlank()) {
      aiLayout = when (next) {
        "QUOTATION" -> "split"
        "BILL" -> "minimal"
        "LETTERHEAD" -> "letter-watermark"
        else -> "editorial"
      }
    }
    number = StudioDocumentNumber.create(profile.invoicePrefix, next, SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date()))
    editingDraftIndex = -1
    draftTitle = ""
  }

  fun applyDesignPrompt(prompt: String) {
    if (prompt.isBlank()) return
    designPrompt = prompt
    val plan = StudioPromptEngine.create(prompt, profile.businessName + " " + profile.tagline)
    if (plan.kind != "INVOICE" || prompt.contains("invoice", ignoreCase = true) || prompt.contains("انوائس")) selectKind(plan.kind)
    if (referencePrimary == 0 || referenceAccent == 0) {
      choosePalette(plan.themeId)
    }
    aiLayout = plan.layout
    useRebuiltReference = false
    reflowCanvas()
    showTemplateControls = false
    studioTab = "DESIGN"
  }

  val kinds = linkedMapOf("INVOICE" to w("Invoice", "انوائس"), "QUOTATION" to w("Quotation", "کوٹیشن"),
    "BILL" to w("Bills", "بل"), "LETTERHEAD" to w("Letterhead", "لیٹر ہیڈ"), "BUSINESS_CARD" to w("Business card", "بزنس کارڈ"))
  if (showContactEditor) {
    val card = kind == "BUSINESS_CARD"
    StudioContactEditor(
      if (card) StudioContactBlock(cardPhone, cardEmail, cardWebsite, cardAddress)
      else StudioContactBlock(documentPhone, documentEmail, documentWebsite, documentAddress),
      if (card) cardContactIcons else documentContactIcons, urdu, onDismiss = { showContactEditor = false }
    ) { contacts, icons ->
      if (card) {
        cardPhone = contacts.phone
        cardEmail = contacts.email
        cardWebsite = contacts.website
        cardAddress = contacts.address
        cardContactIcons = icons
      } else {
        documentPhone = contacts.phone
        documentEmail = contacts.email
        documentWebsite = contacts.website
        documentAddress = contacts.address
        documentContactIcons = icons
      }
      showContactEditor = false
    }
  }
  Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, w("Back", "واپس")) }
      Text(w("Business Studio", "بزنس اسٹوڈیو"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Box {
        FilledTonalButton(onClick = { kindMenu = true }, enabled = !loadingReference, contentPadding = PaddingValues(horizontal = 11.dp)) {
          Text(kinds[kind].orEmpty(), maxLines = 1)
          Icon(Icons.Default.ExpandMore, w("Choose document type", "دستاویز کی قسم منتخب کریں"), Modifier.size(18.dp))
        }
        DropdownMenu(expanded = kindMenu, onDismissRequest = { kindMenu = false }) {
          kinds.forEach { (value, label) ->
            DropdownMenuItem(text = { Text(label) }, onClick = { selectKind(value); kindMenu = false })
          }
        }
      }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      listOf("EDIT" to w("Details", "تفصیل"), "DESIGN" to w("Canvas", "کینوس"),
        "PREVIEW" to w("Share", "شیئر"), "SAVED" to w("Saved", "محفوظ")).forEach { (value, label) ->
        val button = Modifier.weight(1f)
        if (studioTab == value) FilledTonalButton(onClick = {}, modifier = button, contentPadding = PaddingValues(horizontal = 3.dp)) {
          Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else TextButton(onClick = { studioTab = value }, enabled = !loadingReference, modifier = button, contentPadding = PaddingValues(horizontal = 3.dp)) {
          Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      if (studioTab == "EDIT" || studioTab == "DESIGN") {
        TextButton(onClick = { showContactEditor = true }) { Text(w("Edit contacts", "رابطے تبدیل کریں")) }
      } else Spacer(Modifier.weight(1f))
      if (onAppearance != null) IconButton(onClick = onAppearance) {
        Icon(Icons.Default.Palette, w("Language and theme", "زبان اور تھیم"))
      } else if (onToggleLanguage != null) TextButton(onClick = onToggleLanguage) { Text(w("اردو", "English")) }
    }
    HorizontalDivider()
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).imePadding().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (studioTab == "DESIGN") {
    OutlinedButton(onClick = { showTemplateControls = !showTemplateControls }, modifier = Modifier.fillMaxWidth()) {
      Text(if (showTemplateControls) w("Back to canvas", "کینوس پر واپس") else w("Templates & reference", "ڈیزائن اور نمونہ"))
    }
    }
    if (studioTab == "DESIGN" && showTemplateControls) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(selected = !referencePanel, onClick = { referencePanel = false },
        modifier = Modifier.weight(1f), label = { Text(w("Templates", "ٹیمپلیٹس")) })
      FilterChip(selected = referencePanel, onClick = { referencePanel = true },
        modifier = Modifier.weight(1f), label = { Text(w("Reference", "نمونہ")) })
    }
    if (referencePanel) {
    if (kind == "BUSINESS_CARD") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(selected = !referenceBack, onClick = { referenceBack = false }, label = { Text(w("Front", "سامنے")) })
      FilterChip(selected = referenceBack, onClick = { referenceBack = true }, label = { Text(w("Back", "پیچھے")) })
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = { studioSampleImagePicker.launch("image/*") }, modifier = Modifier.weight(1f), enabled = !loadingReference) {
        Text(w("Upload image", "تصویر اپ لوڈ"))
      }
      OutlinedButton(onClick = { studioSamplePdfPicker.launch("application/pdf") }, modifier = Modifier.weight(1f), enabled = !loadingReference) {
        Text(w("Upload PDF", "PDF اپ لوڈ"))
      }
    }
    val hasSource = studioSampleImageUri.isNotBlank() || studioSamplePdfUri.isNotBlank()
    val sideSlot = if (kind == "BUSINESS_CARD" && referenceBack) 1 else 0
    val hasArtwork = rebuiltReferences.containsKey("$kind-import-$sideSlot")
    if (hasSource) {
      OutlinedButton(onClick = { useReferenceSource(copyArtwork = false) }, enabled = !loadingReference,
        modifier = Modifier.fillMaxWidth()) {
        Text(w("Use reference style", "نمونے کا انداز لگائیں"))
      }
    }
    if (hasArtwork || hasSource) {
      OutlinedButton(onClick = {
        if (hasArtwork) {
          useRebuiltReference = true
          requestedCanvasPage = sideSlot
          showTemplateControls = false
        } else useReferenceSource(copyArtwork = true)
      }, enabled = !loadingReference, modifier = Modifier.fillMaxWidth()) {
        Text(if (hasArtwork) w("Open imported artwork", "درآمد شدہ آرٹ ورک کھولیں")
          else w("Import reference artwork for editing", "نمونے کا آرٹ ورک ترمیم کے لیے شامل کریں"))
      }
    }
    Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.secondaryContainer),shape=androidx.compose.foundation.shape.RoundedCornerShape(18.dp)) {
      Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(w("Edit an uploaded design", "اپ لوڈ شدہ ڈیزائن میں ترمیم"), fontWeight = FontWeight.Bold)
        OutlinedTextField(value=designPrompt,onValueChange={designPrompt=it},modifier=Modifier.fillMaxWidth(),label={Text(w("Describe the design you want","اپنا مطلوبہ ڈیزائن بیان کریں"))},placeholder={Text(w("e.g. luxury gold quotation for a construction company","مثلاً تعمیراتی کمپنی کے لیے گولڈن کوٹیشن"))},minLines=2)
        if(studioSampleImageUri.isNotBlank()) {
          AsyncImage(model=studioSampleImageUri,contentDescription=w("Uploaded design example","اپ لوڈ کردہ ڈیزائن نمونہ"),modifier=Modifier.fillMaxWidth().height(150.dp),contentScale=androidx.compose.ui.layout.ContentScale.Fit)
          TextButton(onClick={studioSampleImageUri="";referencePrimary=0;referenceAccent=0}) { Text(w("Remove example","نمونہ ہٹائیں")) }
        }
        if(studioSamplePdfPreview != null) {
          Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
              Text(w("PDF reference", "PDF نمونہ") + "  ${studioSamplePdfPage + 1} / $studioSamplePdfPages", fontWeight = FontWeight.SemiBold)
              ComposeImage(bitmap=studioSamplePdfPreview!!.asImageBitmap(),contentDescription=w("Selected PDF page", "منتخب PDF صفحہ"),modifier=Modifier.fillMaxWidth().heightIn(max=280.dp))
              if (studioSamplePdfPages > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { useReferencePage(studioSamplePdfPage - 1) },
                  enabled = !loadingReference && studioSamplePdfPage > 0, modifier = Modifier.weight(1f)) {
                  Text(w("Previous page", "پچھلا صفحہ"))
                }
                OutlinedButton(onClick = { useReferencePage(studioSamplePdfPage + 1) },
                  enabled = !loadingReference && studioSamplePdfPage + 1 < studioSamplePdfPages, modifier = Modifier.weight(1f)) {
                  Text(w("Next page", "اگلا صفحہ"))
                }
              }
              TextButton(onClick={studioSamplePdfUri="";studioSamplePdfPages=0;studioSamplePdfPreview=null;referencePrimary=0;referenceAccent=0}) { Text(w("Remove PDF reference","PDF نمونہ ہٹائیں")) }
            }
          }
        }
        Button(onClick = { applyDesignPrompt(designPrompt) }, enabled = designPrompt.isNotBlank() && !loadingReference,
          modifier = Modifier.fillMaxWidth()) { Text(w("Apply prompt", "پرامپٹ لگائیں")) }
        Text(w("Recognized Latin text becomes editable. For Urdu or missed words, use Replace area on the canvas.",
          "پہچانا گیا انگریزی متن قابلِ ترمیم بنتا ہے۔ اردو یا رہ جانے والے الفاظ کے لیے کینوس پر جگہ بدلیں استعمال کریں۔"),
          style = MaterialTheme.typography.bodySmall)
        if (loadingReference) LinearProgressIndicator(Modifier.fillMaxWidth())
      }
    }
    } else {
    val customTemplates = savedDesigns.mapNotNull { raw ->
      runCatching { JSONObject(raw) }.getOrNull()
        ?.takeIf { it.optBoolean("template") && it.optString("kind") == kind && !it.has("deletedAt") }
        ?.let { raw to it.optString("name") }
    }
    if (customTemplates.isNotEmpty()) {
      Text(w("My Templates", "میرے ٹیمپلیٹس"), style = MaterialTheme.typography.titleMedium)
      customTemplates.forEach { (raw, label) ->
        OutlinedButton(onClick = { loadDesign(raw, -1, useAsTemplate = true) }, modifier = Modifier.fillMaxWidth()) {
          Text(label)
        }
      }
    }
    if (kind == "BUSINESS_CARD") {
      OutlinedButton(onClick = {
        useCardSampleDetails()
        useRebuiltReference = false
        showTemplateControls = false
      }, modifier = Modifier.fillMaxWidth()) { Text(w("Use this template’s sample details", "اس ٹیمپلیٹ کے نمونے کی تفصیل استعمال کریں")) }
    }
    StudioTemplateGallery(StudioCanvasKind.valueOf(kind), aiLayout, urdu, !loadingReference) { template ->
      aiLayout = template.layout
      val visitingCard = kind == "BUSINESS_CARD" && template in StudioVisitingCards.templates
      choosePalette(if (visitingCard) "card-preset" else template.palette)
      useRebuiltReference = false
      reflowCanvas()
      showTemplateControls = false
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Text(w("Palette", "رنگ"), Modifier.weight(1f), fontWeight = FontWeight.Bold)
      FilterChip(selected = designId == "brand", onClick = { choosePalette("brand") },
        label = { Text(w("Business colors", "کاروباری رنگ")) })
    }
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
      StudioThemes.all.take(3).forEach { theme -> FilterChip(selected=designId==theme.id,onClick={choosePalette(theme.id)},label={Text(w(theme.label,theme.urduLabel))}) }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
      StudioThemes.all.drop(3).forEach { theme -> FilterChip(selected=designId==theme.id,onClick={choosePalette(theme.id)},label={Text(w(theme.label,theme.urduLabel))}) }
      OutlinedButton(onClick={choosePalette(StudioThemes.suggest(profile.businessName+" "+profile.tagline))}) { Text(w("Smart pick","اسمارٹ انتخاب")) }
    }
    Row(Modifier.horizontalScroll(rememberScrollState())) {
      TextButton(onClick = { stepPalette(false) }, enabled = paletteHistory.canUndo) { Text(w("Undo palette", "پچھلے رنگ")) }
      TextButton(onClick = { stepPalette(true) }, enabled = paletteHistory.canRedo) { Text(w("Redo palette", "اگلے رنگ")) }
    }
    }
    }
    if (studioTab == "SAVED") {
    OutlinedTextField(value=draftTitle,onValueChange={draftTitle=it},modifier=Modifier.fillMaxWidth(),label={Text(w("Saved design name","محفوظ ڈیزائن کا نام"))},singleLine=true)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
      Button(onClick = { saveCurrentDesign() }, modifier = Modifier.weight(1f)) {
        Text(if (editingDraftIndex in savedDesigns.indices) w("Save changes", "تبدیلیاں محفوظ کریں") else w("Save design", "ڈیزائن محفوظ کریں"))
      }
      if (editingDraftIndex in savedDesigns.indices) {
        OutlinedButton(onClick = { saveCurrentDesign(asCopy = true) }, modifier = Modifier.weight(1f)) { Text(w("Save copy", "نقل محفوظ کریں")) }
      }

    }
    OutlinedButton(onClick = { saveCurrentDesign(asTemplate = true) }, modifier = Modifier.fillMaxWidth()) {
      Text(w("Save as template", "ٹیمپلیٹ کے طور پر محفوظ کریں"))
    }
    if(savedDesigns.isNotEmpty()) Card { Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
      Text(w("Saved designs • tap to reopen and edit","محفوظ ڈیزائن • دوبارہ کھولنے اور ترمیم کے لیے منتخب کریں"),fontWeight=FontWeight.Bold)
      savedDesigns.forEachIndexed { index,raw ->
        val record = runCatching { JSONObject(raw) }.getOrNull() ?: return@forEachIndexed
        if (record.has("deletedAt")) return@forEachIndexed
        val label = record.optString("name", w("Saved design", "محفوظ ڈیزائن"))
        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
          TextButton(onClick={loadDesign(raw,index)},modifier=Modifier.weight(1f)){
            Text(if (record.optBoolean("template")) "$label · " + w("Template", "ٹیمپلیٹ") else label)
          }
          TextButton(onClick={
            val copy=JSONObject(raw).apply { remove("revisions") }.put("name",label+" (Copy)").put("number",StudioDocumentNumber.create(profile.invoicePrefix,JSONObject(raw).optString("kind","INVOICE"),SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date())))
            savedDesigns.add(copy.toString());persistDesigns()
            Toast.makeText(context,w("Design duplicated","ڈیزائن کی نقل محفوظ ہو گئی"),Toast.LENGTH_SHORT).show()
          }) { Text(w("Duplicate","نقل")) }
          IconButton(onClick={
            savedDesigns[index] = JSONObject(raw).put("deletedAt", System.currentTimeMillis()).toString()
            shownRevisions = -1
            if (editingDraftIndex == index) editingDraftIndex = -1
            persistDesigns()
          }){Icon(Icons.Default.Delete,w("Delete saved design","محفوظ ڈیزائن حذف کریں"))}
        }
        val revisions = remember(raw) { runCatching { StudioSavedRevisions.revisions(raw) }.getOrDefault(emptyList()) }
        if (revisions.isNotEmpty()) TextButton(onClick = { shownRevisions = if (shownRevisions == index) -1 else index }) {
          Text(w("Versions (${revisions.size})", "پرانے ورژن (${revisions.size})"))
        }
        if (shownRevisions == index) revisions.forEachIndexed { revision, data ->
          val savedAt = JSONObject(data).optLong("savedAt")
          val date = if (savedAt <= 0) w("Earlier design ${revision + 1}", "پرانا ڈیزائن ${revision + 1}")
            else SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault()).format(Date(savedAt))
          TextButton(onClick = { loadDesign(data, index) }) { Text(w("Open version • $date", "ورژن کھولیں • $date")) }
        }
      }
      val trashed = savedDesigns.mapIndexedNotNull { index, raw ->
        runCatching { JSONObject(raw) }.getOrNull()?.takeIf { it.has("deletedAt") }?.let { index to it }
      }
      if (trashed.isNotEmpty()) {
        TextButton(onClick = { showTrash = !showTrash }) { Text(w("Erased designs (${trashed.size})", "مٹائے ہوئے ڈیزائن (${trashed.size})")) }
        if (showTrash) trashed.forEach { (index, record) ->
          Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(record.optString("name"), Modifier.weight(1f))
            TextButton(onClick = {
              record.remove("deletedAt")
              savedDesigns[index] = record.toString()
              persistDesigns()
            }) { Text(w("Restore", "بحال کریں")) }
          }
        }
      }
    } }
    }
    if (studioTab == "EDIT") {
    Text(if (kind == "BUSINESS_CARD") cardName else StudioCardSample.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    val businessContact = listOf(profile.phone, profile.address).filter(String::isNotBlank).joinToString(" • ")
    if (businessContact.isNotBlank()) Text(businessContact, style = MaterialTheme.typography.bodySmall)
    if(kind=="BUSINESS_CARD") {
      TextButton(onClick = { useCardSampleDetails() }) {
        Text(w("Use template sample details", "ٹیمپلیٹ کے نمونے کی تفصیل استعمال کریں"))
      }
      OutlinedTextField(cardName, { cardName = it }, Modifier.fillMaxWidth(), label = { Text(w("Business name", "کاروبار کا نام")) })
      OutlinedTextField(cardOwner, { cardOwner = it }, Modifier.fillMaxWidth(), label = { Text(w("Name", "نام")) })
      OutlinedTextField(cardRole, { cardRole = it }, Modifier.fillMaxWidth(), label = { Text(w("Job title", "عہدہ")) })
      Text(w("Contact printed on this card", "کارڈ پر دکھائی دینے والا رابطہ"), fontWeight = FontWeight.SemiBold)
      OutlinedTextField(cardEmail, { cardEmail = it }, Modifier.fillMaxWidth(),
        label = { Text(w("Business email", "کاروباری ای میل")) }, singleLine = true)
      OutlinedTextField(cardWebsite, { cardWebsite = it }, Modifier.fillMaxWidth(),
        label = { Text(w("Website / social link", "ویب سائٹ / سوشل لنک")) }, singleLine = true)
      FilterChip(cardContactIcons, { cardContactIcons = !cardContactIcons },
        label = { Text(w("Contact icons", "رابطہ آئیکنز")) })
      OutlinedTextField(cardPhone, { cardPhone = it }, Modifier.fillMaxWidth(), label = { Text(w("Phone", "فون")) })
      OutlinedTextField(cardAddress, { cardAddress = it }, Modifier.fillMaxWidth(), label = { Text(w("Address", "پتہ")) })
      OutlinedTextField(cardTagline, { cardTagline = it }, Modifier.fillMaxWidth(), label = { Text(w("Tagline", "تعارف")) })
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { cardLogoPicker.launch("image/*") }, modifier = Modifier.weight(1f)) { Text(w("Logo", "لوگو")) }
        OutlinedButton(onClick = { cardPhotoPicker.launch("image/*") }, modifier = Modifier.weight(1f)) { Text(w("Photo", "تصویر")) }
      }
    } else {
      Text(w("Business contact on document", "دستاویز پر کاروباری رابطہ"), fontWeight = FontWeight.Bold)
      TextButton(onClick = {
        if (documentPhone.isBlank()) documentPhone = StudioCardSample.phone
        if (documentEmail.isBlank()) documentEmail = StudioCardSample.email
        if (documentWebsite.isBlank()) documentWebsite = StudioCardSample.website
        if (documentAddress.isBlank()) documentAddress = StudioCardSample.address
      }) { Text(w("Fill blank contact fields with sample details", "خالی رابطہ خانے نمونے سے پُر کریں")) }
      OutlinedTextField(documentPhone, { documentPhone = it }, Modifier.fillMaxWidth(), label = { Text(w("Business phone", "کاروباری فون")) })
      OutlinedTextField(documentEmail, { documentEmail = it }, Modifier.fillMaxWidth(), label = { Text(w("Business email", "کاروباری ای میل")) })
      OutlinedTextField(documentWebsite, { documentWebsite = it }, Modifier.fillMaxWidth(), label = { Text(w("Website", "ویب سائٹ")) })
      OutlinedTextField(documentAddress, { documentAddress = it }, Modifier.fillMaxWidth(), label = { Text(w("Business address", "کاروباری پتہ")) })
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(documentContactIcons, { documentContactIcons = !documentContactIcons },
          label = { Text(w("Contact icons", "رابطہ آئیکنز")) })
        OutlinedButton(onClick = { documentLogoPicker.launch("image/*") }) { Text(w("Document logo", "دستاویز کا لوگو")) }
      }
      OutlinedTextField(number, { number = it }, Modifier.fillMaxWidth(), label = { Text(w("Document number", "دستاویز نمبر")) })
      OutlinedTextField(documentDate, { documentDate = it }, Modifier.fillMaxWidth(), label = { Text(w("Document date (optional)", "دستاویز کی تاریخ")) })
      if (kind == "LETTERHEAD") OutlinedTextField(letterheadSubject, { letterheadSubject = it }, Modifier.fillMaxWidth(),
        label = { Text(w("Letter subject", "خط کا عنوان")) })
    }
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") Text(w("Customer details","گاہک کی تفصیل"),fontWeight=FontWeight.Bold)
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") OutlinedTextField(value=customer,onValueChange={customer=it},label={Text(w("Customer name","گاہک کا نام"))},modifier=Modifier.fillMaxWidth())
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") OutlinedTextField(value=phone,onValueChange={phone=it},label={Text(w("Customer contact","گاہک کا رابطہ نمبر"))},modifier=Modifier.fillMaxWidth())
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") OutlinedTextField(value=address,onValueChange={address=it},label={Text(w("Customer address","گاہک کا پتہ"))},modifier=Modifier.fillMaxWidth())
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") Text(w("Items and calculations","آئٹمز اور حساب"),fontWeight=FontWeight.Bold)
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") {
    lines.forEachIndexed { index,line ->
      Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text(w("Item","آئٹم")+" "+(index+1),fontWeight=FontWeight.SemiBold)
            IconButton(onClick={if(lines.size>1)lines.removeAt(index)}){Icon(Icons.Default.Delete,w("Remove item","آئٹم حذف کریں"))}
          }
          OutlinedTextField(value=line.description,onValueChange={lines[index]=line.copy(description=it)},label={Text(w("Description","تفصیل"))},modifier=Modifier.fillMaxWidth())
          Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value=line.quantity,onValueChange={lines[index]=line.copy(quantity=it)},label={Text(w("Quantity","تعداد"))},modifier=Modifier.weight(1f))
            OutlinedTextField(value=line.rate,onValueChange={lines[index]=line.copy(rate=it)},label={Text(w("Price / unit","فی عدد قیمت"))},modifier=Modifier.weight(1f))
          }
          Text(w("Line total: ","لائن کا ٹوٹل: ")+studioMoney(line.total(),state.currencySymbol),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
        }
      }
    }
    OutlinedButton(onClick={lines.add(StudioLine())},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Add,null);Text(w("Add next item","اگلا آئٹم شامل کریں"))}
    }
    if (kind != "BUSINESS_CARD") OutlinedTextField(value=note,onValueChange={note=it},label={Text(if(kind=="LETTERHEAD")w("Letterhead message / body (optional)","لیٹر ہیڈ کا متن (اختیاری)") else w("Description / notes","تفصیل / نوٹس"))},placeholder={if(kind=="LETTERHEAD")Text(w("Write a message or leave blank for reusable stationery","متن لکھیں یا خالی چھوڑیں تاکہ خالی لیٹر ہیڈ بنے"))},modifier=Modifier.fillMaxWidth(),minLines=if(kind=="LETTERHEAD")6 else 2)
    if(kind=="LETTERHEAD") OutlinedTextField(value=letterheadFooter,onValueChange={letterheadFooter=it},label={Text(w("Custom footer text","فوٹر کا متن"))},placeholder={Text(w("Website • email • slogan • branch details","ویب سائٹ • ای میل • سلوگن • برانچ کی تفصیل"))},modifier=Modifier.fillMaxWidth(),minLines=2)
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") {
      Text(w("Pricing and tax","قیمت اور ٹیکس"),fontWeight=FontWeight.Bold)
      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value=discount,onValueChange={discount=it},label={Text(w("Discount amount","رعایت کی رقم"))},modifier=Modifier.weight(1f))
        OutlinedTextField(value=taxRate,onValueChange={taxRate=it},label={Text(w("Tax rate %","ٹیکس شرح %"))},modifier=Modifier.weight(1f))
      }
      if(kind=="QUOTATION") {
        OutlinedTextField(value=validityDays,onValueChange={validityDays=it},label={Text(w("Quotation validity (days)","کوٹیشن کی مدت (دن)"))},modifier=Modifier.fillMaxWidth())
        OutlinedTextField(value=visibleTerms,onValueChange={quotationTerms=it},label={Text(w("Terms and conditions","شرائط و ضوابط"))},modifier=Modifier.fillMaxWidth(),minLines=2)
        OutlinedButton(onClick={
          // Conversion creates a new invoice draft; keep the saved quotation intact.
          kind="INVOICE"
          number=StudioDocumentNumber.create(profile.invoicePrefix,"INVOICE",SimpleDateFormat("yyMMdd-HHmm",Locale.US).format(Date()))
          editingDraftIndex=-1
          draftTitle=""
          studioTab = "PREVIEW"
        },modifier=Modifier.fillMaxWidth()) { Text(w("Convert quotation to invoice","کوٹیشن کو انوائس میں تبدیل کریں")) }
      }
      if(kind=="BILL") {
        Text(w("Payment status (calculated from amount received)","ادائیگی کی حالت (وصول شدہ رقم کے مطابق)"),fontWeight=FontWeight.SemiBold)
        Text(when(billPaymentStatus){"PAID"->w("Paid in full","مکمل ادا شدہ");"PARTIAL"->w("Partially paid","جزوی ادا شدہ");else->w("Unpaid","غیر ادا شدہ")},color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
        OutlinedTextField(value=billDueDate,onValueChange={billDueDate=it},label={Text(w("Payment due date (optional)","ادائیگی کی آخری تاریخ (اختیاری)"))},placeholder={Text("DD-MM-YYYY")},modifier=Modifier.fillMaxWidth())
      }
      OutlinedTextField(value=advance,onValueChange={advance=it},label={Text(w("Advance / amount received","ایڈوانس / وصول شدہ رقم"))},modifier=Modifier.fillMaxWidth())
    }
    if(kind!="LETTERHEAD"&&kind!="BUSINESS_CARD") Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) {
      Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Text(w("Document summary","دستاویز کا خلاصہ"),fontWeight=FontWeight.Bold)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Subtotal","ذیلی کل"));Text(studioMoney(subtotal,state.currencySymbol))}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Discount","رعایت"));Text("- "+studioMoney(totals.discount,state.currencySymbol))}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Tax","ٹیکس"));Text(studioMoney(totals.tax,state.currencySymbol))}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Grand total","مکمل کل"));Text(studioMoney(total,state.currencySymbol),fontWeight=FontWeight.Bold)}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Advance","ایڈوانس"));Text(studioMoney(paid,state.currencySymbol),fontWeight=FontWeight.Bold)}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(w("Due / balance","بقایا / بیلنس"));Text(studioMoney(due,state.currencySymbol),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.error)}
      }
    }
    Button(onClick = { studioTab = "DESIGN" }, modifier = Modifier.fillMaxWidth()) {
      Text(w("Open canvas", "کینوس کھولیں"))
    }
    }
    if (studioTab == "PREVIEW" || studioTab == "DESIGN" && !showTemplateControls) {
      val card = kind == "BUSINESS_CARD"
      val documentLines = lines.filter { it.description.isNotBlank() }
      val date = remember(number, urdu) { SimpleDateFormat("dd MMM yyyy", if (urdu) Locale.forLanguageTag("ur-PK") else Locale.US).format(Date()) }
      val quote = kind == "QUOTATION"
      val bill = kind == "BILL"
      val businessPages = remember(kind, cardName, cardOwner, cardRole, cardPhone, cardAddress, cardTagline, cardEmail, cardWebsite,
        cardLogo, cardPhoto, selectedTheme, aiLayout, urdu, number, customer, phone, address, documentLines,
        totals, paid, due, validityDays, visibleTerms, billDueDate, billPaymentStatus, letterheadFooter, note, date, profile, state.currencySymbol, cardContactIcons, documentPhone, documentEmail,
        documentWebsite, documentAddress, documentLogo, documentContactIcons, documentDate, letterheadSubject) {
        if (card) {
          val english = studioIndustrySample(aiLayout, false)
          val translated = studioIndustrySample(aiLayout, true)
          fun localized(text: String, en: String?, ur: String?): String =
            if (en != null && ur != null && (text == en || text == ur)) w(en, ur) else labelSample(text, urdu)
          StudioLayouts.cards(cardName, cardOwner,
            listOf(cardPhone, cardEmail, cardWebsite, cardAddress).filter(String::isNotBlank).joinToString("\n"),
            localized(cardTagline, english?.tagline, translated?.tagline), cardLogo, cardPhoto, StudioQrPayload.create(cardName, cardOwner, cardPhone, cardAddress, cardEmail, cardWebsite),
            selectedTheme, aiLayout, urdu, StudioCardFields(cardPhone, cardWebsite, cardEmail, cardAddress,
              localized(cardRole, english?.role, translated?.role), cardContactIcons))
        } else {
          val contacts = StudioContactBlock(documentPhone, documentEmail, documentWebsite, documentAddress)
          val customerBlock = listOf(
            when { quote -> w("Prepared for", "جس کے لیے تیار کیا گیا"); bill -> w("Customer", "گاہک"); else -> w("Bill to", "گاہک") },
            customer, phone, address).filter(String::isNotBlank).joinToString("\n")
          val details = when {
            quote -> w("Valid for $validityDays days", "$validityDays دن کے لیے مؤثر")
            bill -> listOf(when (billPaymentStatus) {
              "PAID" -> w("Paid", "ادا شدہ")
              "PARTIAL" -> w("Partially paid", "جزوی ادائیگی")
              else -> w("Payment due", "ادائیگی باقی")
            }, billDueDate).filter(String::isNotBlank).joinToString("\n")
            else -> ""
          }
          val pageTotals = StudioDocumentMath.calculate(documentLines, parsedDiscount, parsedTaxRate)
          StudioLayouts.document(StudioDocumentContent(StudioCanvasKind.valueOf(kind), StudioCardSample.name,
            "", documentLogo, number, documentDate.ifBlank { date }, customerBlock, documentLines,
            pageTotals, paid, StudioMath.due(pageTotals.grandTotal, paid), details,
            if (quote) listOf(note, visibleTerms).filter(String::isNotBlank).joinToString("\n\n") else note,
            letterheadFooter, state.currencySymbol, urdu, contacts, documentContactIcons, letterheadSubject),
            selectedTheme, aiLayout)
        }
      }
      val imported = if (useRebuiltReference) rebuiltReferences.filterKeys { it.startsWith("$kind-import-") } else emptyMap()
      val base = remember(imported, businessPages) { if (imported.isEmpty()) businessPages else {
        val fallback = if (card) businessPages else businessPages.take(1)
        fallback.mapIndexed { index, template ->
          imported["$kind-import-$index"]?.let {
            runCatching { StudioLayoutPage(StudioReferenceImport.load(context, it)) }.getOrNull()
          } ?: template
        }
      } }
      if (studioTab == "DESIGN") {
        if (loadingReference) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (imported.isNotEmpty()) {
          Text(w("Imported artwork and editable text", "درآمد شدہ آرٹ ورک اور قابلِ ترمیم متن"),
            style = MaterialTheme.typography.labelLarge)
          val contactPage = base.indexOfFirst { page -> page.document.elements.any { it.id == REFERENCE_BACKGROUND } }
          val contactLayers = (if (card && businessPages.first().document.elements.none { it.id == "phone" || it.id == "email" || it.id == "website" })
            businessPages.last() else businessPages.first()).document.elements.filter { layer ->
            layer.id.startsWith("issuer-") || layer.id in setOf("phone", "email", "website", "address",
              "phone-icon", "email-icon", "website-icon", "address-icon", "phone-disc", "email-disc",
              "website-disc", "address-disc", "phone-label", "email-label", "website-label", "address-label")
          }
          if (contactPage >= 0) OutlinedButton(onClick = {
            val reference = base[contactPage]
            val key = studioPageKey(reference, contactPage)
            var edits = canvasEdits[key].orEmpty()
            val topLayer = StudioLayoutEdits.apply(reference, edits).document.elements.maxOfOrNull { it.zIndex } ?: 0
            contactLayers.forEachIndexed { index, layer ->
              val copy = layer.copy(id = "reference-contact-${layer.id}", zIndex = topLayer + index + 1)
              edits = StudioLayoutEdits.update(reference, edits, copy, emptySet())
            }
            commitCanvasEdit(key, edits)
          }, enabled = contactLayers.isNotEmpty()) {
            Text(w("Add business contact layers to reference", "نمونے میں کاروباری رابطہ شامل کریں"))
          }
        }
        StudioCanvasEditor(base, canvasEdits, urdu, ::commitCanvasEdit, requestedCanvasPage,
          history = editHistory, onHistoryStep = ::stepCanvasHistory,
          onSave = { saveCurrentDesign() },
          onSaveTemplate = { saveCurrentDesign(asTemplate = true) }) { studioTab = "PREVIEW" }
      } else {
        val pages = base.mapIndexed { index, page -> StudioLayoutEdits.apply(page, canvasEdits[studioPageKey(page, index)].orEmpty()) }
        key(pages) {
          StudioPagePreview(kind, if (card) cardName else StudioCardSample.name, if (card) "" else number, card, urdu,
            imported.isNotEmpty() || if (card) cardName.isNotBlank() && cardPhone.isNotBlank()
            else number.isNotBlank() && (kind == "LETTERHEAD" || documentLines.isNotEmpty()), pages)
        }
      }
    }
    }
  }
}

@Composable
private fun StudioPagePreview(kind: String, business: String, number: String, card: Boolean, urdu: Boolean,
  canExport: Boolean, pages: List<StudioLayoutPage>) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var exporting by remember { mutableStateOf(false) }
  var pageIndex by rememberSaveable { mutableIntStateOf(0) }
  val current = pages[pageIndex.coerceIn(pages.indices)]
  val result by produceState<Result<Bitmap>?>(null, current, urdu) {
    value = null
    value = withContext(Dispatchers.Default) { runCatching { StudioLayoutDrawing.draw(context, current, urdu, maxSide = 1250) } }
  }
  fun w(en:String,ur:String) = if (urdu) ur else en
  val preview = result?.getOrNull()
  when {
    result == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
    preview == null -> Text(w("Preview could not be rendered.", "پیش نظارہ تیار نہیں ہو سکا۔"), color = MaterialTheme.colorScheme.error)
    else -> {
      fun export(png: Boolean) {
        scope.launch {
          exporting = true
          try {
            val uris = withContext(Dispatchers.IO) { StudioRenderer.writeLayoutExport(context, pages, "Business_$kind", png, card, urdu) }
            StudioRenderer.shareExport(context, uris, png, listOf(business, number).filter(String::isNotBlank).joinToString(" • "))
          } catch (failure: java.util.concurrent.CancellationException) {
            throw failure
          } catch (failure: Exception) {
            Toast.makeText(context, w("Could not share the file", "فائل شیئر نہیں ہو سکی"), Toast.LENGTH_LONG).show()
          } finally {
            exporting = false
          }
        }
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { export(false) }, enabled = canExport && !exporting, modifier = Modifier.weight(1f)) { Text(w("Share PDF", "PDF شیئر کریں")) }
        OutlinedButton(onClick = { export(true) }, enabled = canExport && !exporting, modifier = Modifier.weight(1f)) { Text(w("Share PNG", "PNG شیئر کریں")) }
      }
      if (!canExport) Text(when {
        card -> w("Enter the business name and phone number to share.", "شیئر کرنے کے لیے کاروبار کا نام اور فون نمبر درج کریں۔")
        kind == "LETTERHEAD" -> w("Enter a reference number to share.", "شیئر کرنے کے لیے حوالہ نمبر درج کریں۔")
        else -> w("Add a document number and an item to share.", "شیئر کرنے کے لیے دستاویز نمبر اور ایک آئٹم درج کریں۔")
      }, style = MaterialTheme.typography.bodySmall)
      if (pages.size > 1) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { pageIndex-- }, enabled = pageIndex > 0) { Text(w("Previous", "پچھلا")) }
        Text("${pageIndex + 1} / ${pages.size}", Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        TextButton(onClick = { pageIndex++ }, enabled = pageIndex < pages.lastIndex) { Text(w("Next", "اگلا")) }
      }
      OutlinedCard(Modifier.fillMaxWidth()) {
        ComposeImage(remember(preview) { preview.asImageBitmap() },
          contentDescription = w("Page ${pageIndex + 1}", "صفحہ ${pageIndex + 1}"),
          modifier = Modifier.fillMaxWidth().aspectRatio(preview.width.toFloat() / preview.height))
      }
    }
  }
}

@Composable
fun BusinessCardMakerScreen(state: FinanceUiState, onAppearance: (() -> Unit)? = null, onBack: () -> Unit) {
  BusinessDocumentStudioScreen(state, initialKind = "BUSINESS_CARD", onAppearance = onAppearance, onBack = onBack)
}
