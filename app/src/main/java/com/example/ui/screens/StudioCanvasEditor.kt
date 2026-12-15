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

@Composable
internal fun StudioCanvasEditor(
  base: List<StudioLayoutPage>,
  edits: Map<String, String>,
  urdu: Boolean,
  onEdit: (String, String) -> Unit,
  requestedPage: Int = 0,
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
  var editingText by remember(pageKey) { mutableStateOf<StudioElement?>(null) }
  var textDraft by remember(pageKey) { mutableStateOf("") }
  fun openText(element: StudioElement) {
    if (element.kind != StudioElementKind.TEXT && element.kind != StudioElementKind.CONTACT) return
    textDraft = element.text
    editingText = element
  }
  val selection = page.document.elements.firstOrNull { it.id == selectedId && it.visible }
  val shown = dragging ?: selection
  val context = LocalContext.current
  val bitmap by produceState<android.graphics.Bitmap?>(null, page, urdu) {
    value = withContext(Dispatchers.Default) { StudioLayoutDrawing.draw(context, page, urdu, maxSide = 1050) }
  }
  fun change(element: StudioElement, vararg fields: String) {
    onEdit(pageKey, StudioLayoutEdits.update(sheet, raw, element, fields.toSet()))
  }
  val scope = rememberCoroutineScope()
  val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
    if (uri != null) scope.launch {
      try {
        val saved = withContext(Dispatchers.IO) { persistStudioSampleImage(context, uri) }
        val id = java.util.UUID.randomUUID().toString()
        change(StudioElement(id, StudioElementKind.IMAGE, assetUri = saved, x = .1f, y = .2f, width = .26f, height = .25f,
          zIndex = (page.document.elements.maxOfOrNull { it.zIndex } ?: 0) + 1))
        selectedId = id
      } catch (error: java.util.concurrent.CancellationException) {
        throw error
      } catch (error: Exception) {
        Toast.makeText(context, w("Could not add this image", "یہ تصویر شامل نہیں ہو سکی"), Toast.LENGTH_SHORT).show()
      }
    }
  }
  val currentPage by rememberUpdatedState(page)
  val currentCommit by rememberUpdatedState<(StudioElement) -> Unit> { change(it, "x", "y") }
  val currentSelection by rememberUpdatedState(selection)
  val accent = MaterialTheme.colorScheme.primary
  val ratio = page.document.pageWidth.toFloat() / page.document.pageHeight

  if (base.size > 1) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    TextButton(onClick = { index = pageIndex - 1 }, enabled = pageIndex > 0) { Text(w("Previous", "پچھلا")) }
    Text(if (page.document.kind == StudioCanvasKind.BUSINESS_CARD) {
      if (pageIndex == 0) w("Front", "سامنے") else w("Back", "پیچھے")
    } else "${pageIndex + 1} / ${base.size}", modifier = Modifier.weight(1f),
      textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    TextButton(onClick = { index = pageIndex + 1 }, enabled = pageIndex < base.lastIndex) { Text(w("Next", "اگلا")) }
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
                ?: studioHit(currentPage.document, x, y)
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
      page.document.elements.asReversed().filter { it.id != REFERENCE_BACKGROUND }.forEach { element ->
        val label = when (element.kind) {
          StudioElementKind.TABLE -> w("Item table", "آئٹم ٹیبل")
          StudioElementKind.TOTALS -> w("Totals", "مجموعی رقم")
          StudioElementKind.SHAPE -> w("Decoration", "آرائش")
          StudioElementKind.QR -> "QR"
          StudioElementKind.LOGO, StudioElementKind.IMAGE -> w("Image", "تصویر")
          else -> element.text.lineSequence().firstOrNull().orEmpty().take(36)
        }
        DropdownMenuItem(
          text = { Text(if (element.visible) label else "$label • " + w("Hidden", "چھپا ہوا")) },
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
  editingText?.let { element ->
    AlertDialog(onDismissRequest = { editingText = null },
      title = { Text(w("Edit text", "متن میں ترمیم")) },
      text = { OutlinedTextField(textDraft, { textDraft = it }, Modifier.fillMaxWidth().testTag("studio_layer_text"), minLines = 2, maxLines = 7) },
      confirmButton = {
        TextButton(onClick = { change(element.copy(text = textDraft), "text"); editingText = null }) {
          Text(w("Apply", "لگائیں"))
        }
      },
      dismissButton = { TextButton(onClick = { editingText = null }) { Text(w("Cancel", "منسوخ")) } })
  }
  if (selection == null) {
    Text(w("Tap a block to edit it. Drag it to move.", "ترمیم کے لیے کسی حصے کو دبائیں اور منتقل کرنے کے لیے کھینچیں۔"),
      style = MaterialTheme.typography.bodySmall)
  } else {
    if (selection.kind in listOf(StudioElementKind.TEXT, StudioElementKind.CONTACT)) {
      OutlinedTextField(selection.text, { change(selection.copy(text = it), "text") }, Modifier.fillMaxWidth(),
        label = { Text(w("Selected text", "منتخب متن")) }, maxLines = 5)
      Text(w("Text size", "متن کا سائز"), style = MaterialTheme.typography.labelMedium)
      Slider(selection.fontSize.coerceIn(3f, 96f), { change(selection.copy(fontSize = it), "fontSize") }, valueRange = 3f..96f)
    }
    if (selection.kind in listOf(StudioElementKind.TEXT, StudioElementKind.CONTACT, StudioElementKind.SHAPE)) {
      Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(w("Color", "رنگ"), style = MaterialTheme.typography.labelMedium)
        listOf(0xFFFFFFFFL to w("White", "سفید"), 0xFF142335L to w("Navy", "نیوی"),
          0xFF066995L to w("Blue", "نیلا"), 0xFFD6A84BL to w("Gold", "سنہری"),
          (page.accent.toLong() and 0xFFFFFFFFL) to w("Accent", "نمایاں رنگ")).forEach { (color, name) ->
          IconButton(onClick = { change(selection.copy(color = color), "color") }, modifier = Modifier.size(40.dp).semantics { contentDescription = name }) {
            Box(Modifier.size(24.dp).background(Color(color), CircleShape).border(
              if (selection.color.toInt() == color.toInt()) 2.dp else 1.dp, MaterialTheme.colorScheme.outline, CircleShape))
          }
        }
      }
    }
    Text(w("Width", "چوڑائی"), style = MaterialTheme.typography.labelMedium)
    Slider(selection.width.coerceIn(.035f, 1f), { change(selection.resizeBy(it - selection.width, 0f), "width", "x") },
      valueRange = .035f..1f)
    Text(w("Height", "اونچائی"), style = MaterialTheme.typography.labelMedium)
    Slider(selection.height.coerceIn(.035f, 1f), { change(selection.resizeBy(0f, it - selection.height), "height", "y") },
      valueRange = .035f..1f)
    Row {
      TextButton(onClick = { change(selection.rotateBy(15f), "rotation") }) { Text(w("Rotate", "گھمائیں")) }
      TextButton(onClick = { change(selection.copy(visible = false), "visible"); selectedId = "" }) { Text(w("Hide", "چھپائیں")) }
    }
  }
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    TextButton(onClick = {
      val added = StudioElement(java.util.UUID.randomUUID().toString(), StudioElementKind.TEXT, w("New text", "نیا متن"),
        x = .10f, y = .54f, width = .60f, height = .085f, zIndex = (page.document.elements.maxOfOrNull { it.zIndex } ?: 0) + 1)
      change(added)
      selectedId = added.id
    }) { Text(w("Add text", "متن شامل کریں")) }
    if (page.document.elements.any { it.id == REFERENCE_BACKGROUND }) TextButton(onClick = {
      val mask = StudioElement("mask-" + java.util.UUID.randomUUID(), StudioElementKind.SHAPE, x = .10f, y = .45f,
        width = .38f, height = .06f, color = 0xFFFFFFFFL, zIndex = page.document.elements.maxOf { it.zIndex } + 1)
      change(mask)
      selectedId = mask.id
      textDraft = ""
    }) { Text(w("Replace area", "جگہ بدلیں")) }
    TextButton(onClick = { onEdit(pageKey, ""); selectedId = "" }, enabled = raw.isNotBlank()) { Text(w("Reset page", "صفحہ بحال کریں")) }
  }
  TextButton(onClick = { imagePicker.launch("image/*") }) { Text(w("Add logo or image", "لوگو یا تصویر شامل کریں")) }
  Button(onClick = onPreview, modifier = Modifier.fillMaxWidth()) { Text(w("Preview & share", "پیش نظارہ اور شیئر")) }
}

internal fun studioPageKey(page: StudioLayoutPage, index: Int): String =
  "${page.document.kind.name}-${if (page.document.elements.any { it.id == REFERENCE_BACKGROUND }) "import-" else ""}$index"

private fun studioHit(document: StudioCanvasDocument, x: Float, y: Float): StudioElement? =
  document.elements.asReversed().firstOrNull {
    it.visible && it.id != REFERENCE_BACKGROUND && (it.kind != StudioElementKind.SHAPE || it.id.startsWith("mask-")) &&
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
