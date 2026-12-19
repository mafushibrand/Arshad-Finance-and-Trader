package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.widget.Toast
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioCanvasEditor(
  base: List<StudioLayoutPage>,
  edits: Map<String, String>,
  urdu: Boolean,
  onEdit: (String, String) -> Unit,
  requestedPage: Int = 0,
  history: Map<String, StudioEditTimeline> = emptyMap(),
  onHistoryStep: (String, Boolean) -> Unit = { _, _ -> },
  onSave: (() -> Unit)? = null,
  onSaveTemplate: (() -> Unit)? = null,
  onPreview: () -> Unit
) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  var index by rememberSaveable(base.firstOrNull()?.document?.kind, requestedPage) { mutableIntStateOf(requestedPage) }
  val pageIndex = index.coerceIn(base.indices)
  val sheet = base[pageIndex]
  val pageKey = studioPageKey(sheet, pageIndex)
  val raw = edits[pageKey].orEmpty()
  val page = remember(sheet, raw) { StudioLayoutEdits.apply(sheet, raw) }
  var selectedId by rememberSaveable(pageKey) { mutableStateOf("") }
  var dragging by remember { mutableStateOf<StudioElement?>(null) }
  var showLayers by remember { mutableStateOf(false) }
  var showAdd by remember { mutableStateOf(false) }
  var hexColor by remember(pageKey) { mutableStateOf<String?>(null) }
  var replaceAsset by rememberSaveable(pageKey) { mutableStateOf<String?>(null) }
  var pickingBackground by rememberSaveable(pageKey) { mutableStateOf(false) }
  var backgroundControls by rememberSaveable(pageKey) { mutableStateOf(false) }
  var backgroundHex by rememberSaveable(pageKey) { mutableStateOf("") }
  var addingLogo by rememberSaveable(pageKey) { mutableStateOf(false) }
  var crop by remember(pageKey) { mutableStateOf<StudioElement?>(null) }
  var extracting by remember(pageKey) { mutableStateOf(false) }
  var editingText by remember(pageKey) { mutableStateOf<StudioElement?>(null) }
  var textDraft by remember(pageKey) { mutableStateOf("") }
  fun openText(element: StudioElement) {
    if (element.kind != StudioElementKind.TEXT && element.kind != StudioElementKind.CONTACT) return
    textDraft = element.text
    editingText = element
  }
  val selection = crop ?: page.document.elements.firstOrNull { it.id == selectedId && it.visible }
  val shown = dragging ?: selection
  val context = LocalContext.current
  val bitmap by produceState<android.graphics.Bitmap?>(null, page, urdu) {
    value = withContext(Dispatchers.Default) { StudioLayoutDrawing.draw(context, page, urdu, maxSide = 1050, branded = false) }
  }
  fun change(element: StudioElement, vararg fields: String) {
    if (element.id == StudioLogoArtwork.SELECTION_ID) crop = element
    else onEdit(pageKey, StudioLayoutEdits.update(sheet, raw, element, fields.toSet()))
  }
  val scope = rememberCoroutineScope()
  val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
    val background = pickingBackground
    pickingBackground = false
    if (uri != null) scope.launch {
      try {
        val saved = withContext(Dispatchers.IO) { persistStudioSampleImage(context, uri) }
        val existing = page.document.elements.firstOrNull {
          it.id == (if (background) STUDIO_BACKGROUND_IMAGE else replaceAsset)
        }
        replaceAsset = null
        if (background) {
          val covering = existing?.copy(assetUri = saved, visible = true) ?: StudioElement(
            STUDIO_BACKGROUND_IMAGE, StudioElementKind.IMAGE, assetUri = saved, x = 0f, y = 0f,
            width = 1f, height = 1f, zIndex = Int.MIN_VALUE
          )
          change(covering, "assetUri", "visible")
          return@launch
        }
        val element = existing?.copy(assetUri = saved) ?: StudioElement(
          java.util.UUID.randomUUID().toString(),
          if (addingLogo) StudioElementKind.LOGO else StudioElementKind.IMAGE, assetUri = saved,
          x = .1f, y = .2f, width = .26f, height = .25f,
          zIndex = (page.document.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
        )
        change(element, "assetUri")
        selectedId = element.id
      } catch (error: java.util.concurrent.CancellationException) {
        throw error
      } catch (error: Exception) {
        Toast.makeText(context, w("Could not add this image", "یہ تصویر شامل نہیں ہو سکی"), Toast.LENGTH_SHORT).show()
      }
    }
  }
  val currentCrop by rememberUpdatedState(crop)
  val currentPage by rememberUpdatedState(page)
  val currentCommit by rememberUpdatedState<(StudioElement) -> Unit> { change(it, "x", "y") }
  val currentSelection by rememberUpdatedState(selection)
  val accent = MaterialTheme.colorScheme.primary
  val ratio = page.document.pageWidth.toFloat() / page.document.pageHeight

  fun applyPendingText() {
    editingText?.let { change(it.copy(text = textDraft), "text") }
    editingText = null
  }
  if (crop == null) {
    OutlinedButton(onClick = {
      applyPendingText()
      selectedId = ""
      backgroundHex = "#%06X".format(java.util.Locale.ROOT, page.document.backgroundColor and 0xFFFFFFL)
      backgroundControls = !backgroundControls
    }) { Text(w("Background & color", "پس منظر اور رنگ")) }
    if (backgroundControls) {
      val entered = backgroundHex.trim().removePrefix("#")
      val color = entered.takeIf { it.length == 6 }?.toLongOrNull(16)?.takeIf { it >= 0L }?.or(0xFF000000L)
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(0xFFFFFFFFL to w("White background", "سفید پس منظر"),
          0xFFF4EBDD to w("Ivory background", "آئیوری پس منظر"),
          0xFFE0F0FF to w("Sky background", "آسمانی پس منظر"),
          0xFF142335L to w("Navy background", "نیوی پس منظر")).forEach { (swatch, title) ->
          IconButton(onClick = {
            backgroundHex = "#%06X".format(java.util.Locale.ROOT, swatch and 0xFFFFFFL)
            onEdit(pageKey, StudioLayoutEdits.backgroundColor(raw, swatch))
          }, modifier = Modifier.size(40.dp).semantics { contentDescription = title }) {
            Box(Modifier.size(24.dp).background(Color(swatch), CircleShape)
              .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
          }
        }
      }
      OutlinedTextField(backgroundHex, { backgroundHex = it.take(7) }, Modifier.fillMaxWidth(),
        label = { Text(w("Background color (#RRGGBB)", "پس منظر کا رنگ (#RRGGBB)")) }, singleLine = true)
      FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(onClick = {
          if (color != null) onEdit(pageKey, StudioLayoutEdits.backgroundColor(raw, color))
        }, enabled = color != null) { Text(w("Apply color", "رنگ لگائیں")) }
        TextButton(onClick = {
          onEdit(pageKey, StudioLayoutEdits.backgroundColor(raw, null))
          backgroundHex = "#%06X".format(java.util.Locale.ROOT, sheet.document.backgroundColor and 0xFFFFFFL)
        }) { Text(w("Original color", "اصل رنگ")) }
        TextButton(onClick = {
          pickingBackground = true
          imagePicker.launch("image/*")
        }) { Text(w("Upload background image", "پس منظر کی تصویر اپ لوڈ کریں")) }
        val artwork = page.document.elements.firstOrNull { it.id == REFERENCE_BACKGROUND }
        if (artwork != null) TextButton(onClick = { change(artwork.copy(visible = !artwork.visible), "visible") }) {
          Text(if (artwork.visible) w("Hide reference artwork", "نمونے کی تصویر چھپائیں")
            else w("Show reference artwork", "نمونے کی تصویر دکھائیں"))
        }
        val background = page.document.elements.firstOrNull { it.id == STUDIO_BACKGROUND_IMAGE && it.visible }
        if (background != null) TextButton(onClick = { change(background.copy(visible = false), "visible") }) {
          Text(w("Remove background image", "پس منظر کی تصویر ہٹائیں"))
        }
      }
    }
  }

  val timeline = history[pageKey]
  FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
    TextButton(onClick = { editingText = null; onHistoryStep(pageKey, false) }, enabled = timeline?.canUndo == true) {
      Text(w("Undo", "واپس"))
    }
    TextButton(onClick = { editingText = null; onHistoryStep(pageKey, true) }, enabled = timeline?.canRedo == true) {
      Text(w("Redo", "دوبارہ"))
    }
    if (onSave != null) TextButton(onClick = { applyPendingText(); onSave() }) { Text(w("Save", "محفوظ کریں")) }
    if (onSaveTemplate != null) TextButton(onClick = { applyPendingText(); onSaveTemplate() }) {
      Text(w("Save as template", "ٹیمپلیٹ محفوظ کریں"))
    }
  }
  if (base.size > 1) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    TextButton(onClick = { index = pageIndex - 1 }, enabled = pageIndex > 0) { Text(w("Previous", "پچھلا")) }
    Text(if (page.document.kind == StudioCanvasKind.BUSINESS_CARD) {
      if (pageIndex == 0) w("Front", "سامنے") else w("Back", "پیچھے")
    } else "${pageIndex + 1} / ${base.size}", modifier = Modifier.weight(1f),
      textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    TextButton(onClick = { index = pageIndex + 1 }, enabled = pageIndex < base.lastIndex) { Text(w("Next", "اگلا")) }
  }
  if (editingText != null) {
    ElevatedCard(Modifier.fillMaxWidth()) {
      Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(textDraft, { textDraft = it }, Modifier.fillMaxWidth().testTag("studio_layer_text"),
          label = { Text(w("Edit selected text", "منتخب متن میں ترمیم")) }, minLines = 1, maxLines = 4)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = { editingText = null }) { Text(w("Cancel", "منسوخ")) }
          Button(onClick = ::applyPendingText) { Text(w("Apply", "لگائیں")) }
        }
      }
    }
  }
  OutlinedCard(Modifier.fillMaxWidth()) {
    Box(Modifier.fillMaxWidth().aspectRatio(ratio)) {
      bitmap?.let { Image(it.asImageBitmap(), w("Editable design", "قابل ترمیم ڈیزائن"), Modifier.matchParentSize()) }
      Canvas(
        Modifier.matchParentSize().testTag("studio_canvas_surface")
          .pointerInput(pageKey) {
            detectTapGestures { position ->
              val x = position.x / size.width.coerceAtLeast(1)
              val y = position.y / size.height.coerceAtLeast(1)
              if (currentCrop != null) return@detectTapGestures
              val hit = studioHit(currentPage.document, x, y)
              selectedId = hit?.id.orEmpty()
              hit?.let(::openText)
            }
          }
          .pointerInput(pageKey) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              val w = size.width.coerceAtLeast(1)
              val h = size.height.coerceAtLeast(1)
              val x = down.position.x / w
              val y = down.position.y / h
              val hit = currentSelection?.takeIf { studioContains(it, x, y, ratio) }
                ?: (if (currentCrop == null) studioHit(currentPage.document, x, y) else null)
                ?: return@awaitEachGesture
              val start = awaitTouchSlopOrCancellation(down.id) { change, delta ->
                dragging = hit.moveBy(delta.x / w, delta.y / h)
                change.consume()
              } ?: return@awaitEachGesture
              selectedId = hit.id
              try {
                val finished = drag(start.id) { change ->
                  val delta = change.positionChange()
                  dragging = dragging?.moveBy(delta.x / w, delta.y / h)
                  change.consume()
                }
                if (finished) dragging?.let(currentCommit)
              } finally {
                dragging = null
              }
            }
          }
      ) {
        shown?.let {
          val start = Offset(it.x * size.width, it.y * size.height)
          val area = Size(it.width * size.width, it.height * size.height)
          rotate(it.rotation, start + Offset(area.width / 2, area.height / 2)) {
            drawRect(accent, start, area, style = Stroke(width = 2.dp.toPx()))
          }
          if (dragging != null) {
            if (kotlin.math.abs(it.x + it.width / 2f - .5f) < .022f) {
              drawLine(accent, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height))
            }
            if (kotlin.math.abs(it.y + it.height / 2f - .5f) < .022f) {
              drawLine(accent, Offset(0f, size.height / 2), Offset(size.width, size.height / 2))
            }
          }
        }
      }
    }
  }

  Box {
    TextButton(onClick = { showLayers = true }) { Text(w("Layers", "حصے")) }
    DropdownMenu(expanded = showLayers, onDismissRequest = { showLayers = false }) {
      page.document.elements.asReversed().forEach { element ->
        val label = when (element.kind) {
          StudioElementKind.TABLE -> w("Item table", "آئٹم ٹیبل")
          StudioElementKind.TOTALS -> w("Totals", "مجموعی رقم")
          StudioElementKind.SHAPE -> when {
            element.id.startsWith("eraser-") -> w("Erased area", "مٹائی ہوئی جگہ")
            element.text == "card-phone" -> w("Phone icon", "فون آئیکن")
            element.text == "card-web" -> w("Website icon", "ویب آئیکن")
            element.text == "card-email" -> w("Email icon", "ای میل آئیکن")
            element.text == "card-pin" -> w("Address icon", "پتے کا آئیکن")
            element.text == "card-lock" || element.id.contains("brand-badge") -> w("Logo artwork", "لوگو آرٹ ورک")
            element.id.startsWith("service-") && element.id.endsWith("-icon") -> w("Service icon", "سروس آئیکن")
            else -> w("Decoration", "آرائش")
          }
          StudioElementKind.QR -> "QR"
          StudioElementKind.LOGO, StudioElementKind.IMAGE -> when (element.id) {
            REFERENCE_BACKGROUND -> w("Reference artwork", "نمونے کا آرٹ ورک")
            STUDIO_BACKGROUND_IMAGE -> w("Background image", "پس منظر کی تصویر")
            else -> w("Image", "تصویر")
          }
          else -> element.text.lineSequence().firstOrNull().orEmpty().take(36)
        }
        DropdownMenuItem(
          text = { Text(if (element.visible) label else "$label • " + w("Removed · tap to restore", "مٹا دیا گیا · بحال کریں")) },
          onClick = {
            showLayers = false
            if (!element.visible) change(element.copy(visible = true), "visible")
            selectedId = element.id
            if (element.visible) openText(element)
          }
        )
      }
    }
  }

  fun StudioElement.hasAssetColor() = id != REFERENCE_BACKGROUND && kind in listOf(StudioElementKind.LOGO, StudioElementKind.IMAGE)
  fun applyColor(element: StudioElement, color: Long) {
    if (element.hasAssetColor()) change(element.copy(assetTint = color), "assetTint")
    else change(element.copy(color = color), "color")
  }
  val colorTarget = selection
  hexColor?.let { entered ->
    if (colorTarget != null) {
      val color = entered.trim().removePrefix("#").takeIf { it.length == 6 && it.all { char -> char in "0123456789abcdefABCDEF" } }
        ?.toLong(16)?.or(0xFF000000L)
      OutlinedTextField(entered, { hexColor = it.take(8) }, Modifier.fillMaxWidth(),
        label = { Text(w("Custom color (hex)", "حسب مرضی رنگ (Hex)")) }, singleLine = true)
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(onClick = { hexColor = null }) { Text(w("Cancel", "منسوخ")) }
        Button(onClick = { if (color != null) applyColor(colorTarget, color); hexColor = null }, enabled = color != null) {
          Text(w("Apply color", "رنگ لگائیں"))
        }
      }
    }
  }
  if (selection?.id == StudioLogoArtwork.SELECTION_ID) {
    Text(w("Place the box over the logo. Drag to move it or adjust its size.",
      "لوگو کے اوپر باکس رکھیں۔ اسے کھینچیں یا سائز بدلیں۔"), style = MaterialTheme.typography.bodySmall)
    Text(w("Selection width", "منتخب حصے کی چوڑائی"))
    StudioSizeSlider(selection.width, .035f..1f) { crop = selection.resizeBy(it - selection.width, 0f) }
    Text(w("Selection height", "منتخب حصے کی اونچائی"))
    StudioSizeSlider(selection.height, .035f..1f) { crop = selection.resizeBy(0f, it - selection.height) }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Button(onClick = {
        scope.launch {
          extracting = true
          try {
            val uri = withContext(Dispatchers.IO) { StudioLogoArtwork.extract(context, page, selection) }
            val (next, id) = StudioLogoArtwork.apply(sheet, raw, selection, uri, java.util.UUID.randomUUID().toString())
            onEdit(pageKey, next)
            selectedId = id
            crop = null
          } catch (error: java.util.concurrent.CancellationException) {
            throw error
          } catch (error: Exception) {
            Toast.makeText(context, w("Could not separate this logo", "یہ لوگو الگ نہیں ہو سکا"), Toast.LENGTH_SHORT).show()
          } finally {
            extracting = false
          }
        }
      }, enabled = !extracting) { Text(w("Make editable logo", "قابلِ ترمیم لوگو بنائیں")) }
      TextButton(onClick = { crop = null }, enabled = !extracting) { Text(w("Cancel", "منسوخ")) }
    }
  } else if (selection == null) {
    Text(w("Tap a layer to edit it. To change a logo already in the artwork, use Logo from artwork.",
      "ترمیم کے لیے تہہ دبائیں۔ آرٹ ورک کے لوگو کے لیے آرٹ ورک سے لوگو منتخب کریں۔"), style = MaterialTheme.typography.bodySmall)
  } else {
    if (selection.kind in listOf(StudioElementKind.TEXT, StudioElementKind.CONTACT)) {
      Text(w("Text size", "متن کا سائز"), style = MaterialTheme.typography.labelMedium)
      StudioSizeSlider(selection.fontSize, 3f..96f) { change(selection.copy(fontSize = it), "fontSize") }
    }
    if ((selection.hasAssetColor() || selection.kind in listOf(StudioElementKind.TEXT, StudioElementKind.CONTACT, StudioElementKind.SHAPE,
      StudioElementKind.TOTALS, StudioElementKind.TABLE)) && !selection.id.startsWith("eraser-")) {
      val selectedColor = if (selection.hasAssetColor()) selection.assetTint else selection.color
      Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(when {
          selection.hasAssetColor() -> w("Image or logo tint", "تصویر یا لوگو کا رنگ")
          selection.kind == StudioElementKind.TABLE -> w("Table header color", "ٹیبل سرخی کا رنگ")
          selection.text.startsWith("card-") && selection.kind == StudioElementKind.SHAPE -> w("Icon color", "آئیکن کا رنگ")
          else -> w("Color", "رنگ")
        }, style = MaterialTheme.typography.labelMedium)
        listOf(0xFFFFFFFFL to w("White", "سفید"), 0xFF142335L to w("Navy", "نیوی"),
          0xFF066995L to w("Blue", "نیلا"), 0xFFD6A84BL to w("Gold", "سنہری"),
          (page.accent.toLong() and 0xFFFFFFFFL) to w("Accent", "نمایاں رنگ")).forEach { (color, name) ->
          IconButton(onClick = { applyColor(selection, color) }, modifier = Modifier.size(40.dp).semantics { contentDescription = name }) {
            Box(Modifier.size(24.dp).background(Color(color), CircleShape).border(
              if (selectedColor?.toInt() == color.toInt()) 2.dp else 1.dp, MaterialTheme.colorScheme.outline, CircleShape))
          }
        }
      }
      Row(Modifier.horizontalScroll(rememberScrollState())) {
        TextButton(onClick = { hexColor = "#%06X".format(java.util.Locale.ROOT, (selectedColor ?: selection.color) and 0xFFFFFFL) }) {
          Text(w("Custom color", "حسب مرضی رنگ"))
        }
        TextButton(onClick = {
          if (selection.hasAssetColor()) change(selection.copy(assetTint = null), "assetTint")
          else onEdit(pageKey, StudioLayoutEdits.restoreColor(sheet, raw, selection))
        }) {
          Text(w("Original color", "اصل رنگ"))
        }
      }
    }
    Text(w("Width", "چوڑائی"), style = MaterialTheme.typography.labelMedium)
    StudioSizeSlider(selection.width, minOf(.035f, selection.width)..1f) {
      change(selection.resizeBy(it - selection.width, 0f), "width", "x")
    }
    Text(w("Height", "اونچائی"), style = MaterialTheme.typography.labelMedium)
    StudioSizeSlider(selection.height, minOf(.035f, selection.height)..1f) {
      change(selection.resizeBy(0f, it - selection.height), "height", "y")
    }
    FlowRow(Modifier.fillMaxWidth()) {
      if (selection.id != REFERENCE_BACKGROUND && selection.kind in listOf(StudioElementKind.LOGO, StudioElementKind.IMAGE)) {
        TextButton(onClick = { replaceAsset = selection.id; imagePicker.launch("image/*") }) { Text(if (selection.kind == StudioElementKind.LOGO) w("Replace logo", "لوگو بدلیں") else w("Replace image", "تصویر بدلیں")) }
      }
      TextButton(onClick = { change(selection.rotateBy(15f), "rotation") }) { Text(w("Rotate", "گھمائیں")) }
      TextButton(onClick = { change(selection.copy(visible = false), "visible"); selectedId = ""; editingText = null; hexColor = null }) {
        Text(w("Erase layer", "تہہ مٹائیں"))
      }
    }
  }
  fun addElement(elementKind: StudioElementKind, label: String, prefix: String = "") {
    val added = StudioElement(prefix + java.util.UUID.randomUUID(), elementKind, label,
      x = .10f, y = .45f, width = if (elementKind == StudioElementKind.TEXT) .45f else .30f, height = .09f,
      color = if (elementKind == StudioElementKind.SHAPE) (page.accent.toLong() and 0xFFFFFFFFL) else 0xFF142335L,
      zIndex = (page.document.elements.maxOfOrNull { it.zIndex } ?: 0) + 1)
    change(added)
    selectedId = added.id
    if (elementKind == StudioElementKind.TEXT && prefix.isEmpty()) openText(added)
  }

  if (crop == null) FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    TextButton(onClick = {
      applyPendingText()
      replaceAsset = null
      addingLogo = true
      imagePicker.launch("image/*")
    }) { Text(w("Add logo", "لوگو شامل کریں")) }
    if (page.document.elements.any { it.id == REFERENCE_BACKGROUND && it.visible }) TextButton(onClick = {
      applyPendingText()
      selectedId = ""
      hexColor = null
      crop = StudioLogoArtwork.selection()
    }) { Text(w("Logo from artwork", "آرٹ ورک سے لوگو")) }
    TextButton(onClick = { addElement(StudioElementKind.TEXT, w("New text", "نیا متن")) }) { Text(w("Add text", "متن شامل کریں")) }
    Box {
      TextButton(onClick = { showAdd = true }) { Text(w("Add object", "آئٹم شامل کریں")) }
      DropdownMenu(expanded = showAdd, onDismissRequest = { showAdd = false }) {
        DropdownMenuItem(text = { Text(w("Add image", "تصویر شامل کریں")) }, onClick = {
          showAdd = false
          replaceAsset = null
          addingLogo = false
          imagePicker.launch("image/*")
        })
        DropdownMenuItem(text = { Text(w("Shape", "شکل")) }, onClick = { showAdd = false; addElement(StudioElementKind.SHAPE, "", "mask-") })
        listOf("☎" to w("Phone icon", "فون آئیکن"), "✉" to w("Email icon", "ای میل آئیکن"),
          "✓" to w("Check icon", "چیک آئیکن"), "★" to w("Star icon", "ستارہ آئیکن")).forEach { (glyph, label) ->
          DropdownMenuItem(text = { Text("$glyph  $label") }, onClick = { showAdd = false; addElement(StudioElementKind.TEXT, glyph, "icon-") })
        }
      }
    }
    if (page.document.elements.any { it.id == REFERENCE_BACKGROUND }) TextButton(onClick = {
      addElement(StudioElementKind.SHAPE, "", "eraser-")
    }) { Text(w("Erase area", "جگہ مٹائیں")) }
    TextButton(onClick = { onEdit(pageKey, ""); selectedId = ""; editingText = null }, enabled = raw.isNotBlank()) { Text(w("Reset page", "صفحہ بحال کریں")) }
  }
  Button(onClick = { applyPendingText(); onPreview() }, modifier = Modifier.fillMaxWidth()) { Text(w("Preview & share", "پیش نظارہ اور شیئر")) }
}

@Composable
private fun StudioSizeSlider(value: Float, range: ClosedFloatingPointRange<Float>, commit: (Float) -> Unit) {
  var draft by remember(value) { mutableStateOf<Float?>(null) }
  Slider(value = (draft ?: value).coerceIn(range.start, range.endInclusive),
    onValueChange = { draft = it }, onValueChangeFinished = { draft?.let(commit); draft = null }, valueRange = range)
}

internal fun studioPageKey(page: StudioLayoutPage, index: Int): String =
  "${page.document.kind.name}-${if (page.document.elements.any { it.id == REFERENCE_BACKGROUND }) "import-" else ""}$index"

private fun studioHit(document: StudioCanvasDocument, x: Float, y: Float): StudioElement? =
  document.elements.asReversed().firstOrNull {
    it.visible && it.id != REFERENCE_BACKGROUND && it.id != STUDIO_BACKGROUND_IMAGE && (it.kind != StudioElementKind.SHAPE || it.id.startsWith("mask-") || it.id.startsWith("eraser-") ||
        it.text.startsWith("card-") && (it.id.endsWith("-icon") || it.id == "brand-icon")) &&
      studioContains(it, x, y, document.pageWidth.toFloat() / document.pageHeight)
  }

private fun studioContains(element: StudioElement, x: Float, y: Float, aspect: Float): Boolean {
  val centerX = element.x + element.width / 2
  val centerY = element.y + element.height / 2
  val rad = Math.toRadians(-element.rotation.toDouble())
  val dx = (x - centerX) * aspect
  val dy = y - centerY
  val localX = (dx * cos(rad) - dy * sin(rad)) / aspect
  val localY = dx * sin(rad) + dy * cos(rad)
  return kotlin.math.abs(localX) <= element.width / 2 && kotlin.math.abs(localY) <= element.height / 2
}
