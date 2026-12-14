package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Interactive editor surface shared by all Business Studio document types.
 * Element coordinates are normalized and therefore remain stable across
 * phone sizes and the print/export canvas dimensions.
 */
@Composable
fun StudioCanvasEditor(
    kind: String,
    business: String,
    owner: String,
    phone: String,
    address: String,
    logoUri: String,
    qrBitmap: Bitmap?,
    urdu: Boolean
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val canvasKind = remember(kind) {
        when (kind) {
            "BUSINESS_CARD" -> StudioCanvasKind.BUSINESS_CARD
            "QUOTATION" -> StudioCanvasKind.QUOTATION
            "BILL" -> StudioCanvasKind.BILL
            "LETTERHEAD" -> StudioCanvasKind.LETTERHEAD
            else -> StudioCanvasKind.INVOICE
        }
    }
    var side by remember(kind) { mutableStateOf(StudioCanvasSide.FRONT) }
    var document by remember(kind) {
        mutableStateOf(StudioCanvasDocument.starter(
            canvasKind,
            if (canvasKind == StudioCanvasKind.BUSINESS_CARD) StudioCanvasSide.FRONT else StudioCanvasSide.PAGE
        ))
    }
    var selectedId by remember(kind) { mutableStateOf(document.elements.firstOrNull()?.id.orEmpty()) }
    val selected = document.elements.firstOrNull { it.id == selectedId }
    var newText by remember(kind) { mutableStateOf("") }
    val prefs = remember(context, kind) {
        context.getSharedPreferences("business_studio_canvas_v1", android.content.Context.MODE_PRIVATE)
    }
    fun changeSide(next: StudioCanvasSide) {
        side = next
        val key = "$kind-${next.name}"
        val saved = prefs.getString(key, null)
        document = if (saved != null) runCatching { StudioCanvasDocument.fromJson(saved) }.getOrElse {
            StudioCanvasDocument.starter(canvasKind, next)
        } else StudioCanvasDocument.starter(canvasKind, next)
        selectedId = document.elements.firstOrNull()?.id.orEmpty()
    }
    fun updateElement(element: StudioElement) {
        document = document.update(element)
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (urdu) "قابلِ ترمیم کینوس" else "Editable design canvas", fontWeight = FontWeight.Bold)
            if (canvasKind == StudioCanvasKind.BUSINESS_CARD) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(selected = side == StudioCanvasSide.FRONT, onClick = { changeSide(StudioCanvasSide.FRONT) }, label = { Text(if (urdu) "سامنے" else "Front") })
                    FilterChip(selected = side == StudioCanvasSide.BACK, onClick = { changeSide(StudioCanvasSide.BACK) }, label = { Text(if (urdu) "پیچھے" else "Back") })
                }
            }
        }

        val aspect = document.pageWidth.toFloat() / document.pageHeight.toFloat()
        BoxWithConstraints(
            Modifier.fillMaxWidth().aspectRatio(aspect.coerceIn(.5f, 2.2f))
                .clip(RoundedCornerShape(12.dp))
                .background(Color(document.backgroundColor.toInt()))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
        ) {
            val pageWidth = maxWidth
            val pageHeight = maxHeight
            document.elements.filter { it.visible }.sortedBy { it.zIndex }.forEach { element ->
                val isSelected = element.id == selectedId
                Box(
                    Modifier.offset(x = pageWidth * element.x, y = pageHeight * element.y)
                        .width(pageWidth * element.width)
                        .height(pageHeight * element.height)
                        .graphicsLayer { rotationZ = element.rotation }
                        .then(if (isSelected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)) else Modifier)
                        .clickable { selectedId = element.id }
                        .pointerInput(element.id, pageWidth, pageHeight) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                updateElement(element.moveBy(drag.x / with(density) { pageWidth.toPx() }.coerceAtLeast(1f), drag.y / with(density) { pageHeight.toPx() }.coerceAtLeast(1f)))
                                selectedId = element.id
                            }
                        }
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = .08f) else Color.Transparent,
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Box(Modifier.fillMaxSize().padding(2.dp), contentAlignment = Alignment.CenterStart) {
                            when (element.kind) {
                                StudioElementKind.LOGO -> {
                                    if (logoUri.isNotBlank()) AsyncImage(model = logoUri, contentDescription = "Business logo", modifier = Modifier.fillMaxSize())
                                    else Text("LOGO", color = Color(element.color.toInt()), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                                StudioElementKind.QR -> {
                                    if (qrBitmap != null) {
                                        Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = if (urdu) "رابطہ محفوظ کرنے کا QR کوڈ" else "Scan to save business contact", modifier = Modifier.fillMaxSize())
                                    } else {
                                        Box(Modifier.fillMaxSize().background(Color.White).border(1.dp, Color.DarkGray), contentAlignment = Alignment.Center) {
                                            Text("QR", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                                StudioElementKind.CONTACT -> Text(
                                    text = when (element.id) {
                                        "phone" -> "☎  ${element.text}: $phone"
                                        "email" -> "✉  ${element.text}"
                                        "website" -> "◎  ${element.text}"
                                        else -> "⌖  ${element.text}: $address"
                                    },
                                    color = Color(element.color), fontSize = (element.fontSize * .65f).coerceIn(6f, 14f).sp,
                                    maxLines = 2
                                )
                                StudioElementKind.TABLE -> Text("DESCRIPTION        QTY        RATE        AMOUNT", color = Color(element.color), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                StudioElementKind.TOTALS -> Text(element.text, color = Color(element.color), fontSize = 8.sp)
                                StudioElementKind.SHAPE -> Box(Modifier.fillMaxSize().background(Color(element.color)))
                                StudioElementKind.IMAGE, StudioElementKind.TEXT -> Text(
                                    text = when (element.id) {
                                        "business-name", "doc-business", "letter-heading" -> business
                                        "doc-title" -> element.text
                                        "letter-body" -> if (urdu) "یہاں خط تحریر کریں" else "Write your letter here"
                                        "tagline" -> if (owner.isNotBlank()) owner else element.text
                                        else -> element.text
                                    },
                                    color = Color(element.color),
                                    fontSize = (element.fontSize * .65f).coerceIn(6f, 20f).sp,
                                    fontWeight = if (element.bold) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 4
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(if (urdu) "کسی عنصر کو منتخب کریں، پھر اسے کینوس پر کھینچ کر منتقل کریں۔" else "Select an element, then drag it on the canvas to reposition it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0xFFFFFFFFL, 0xFFF4F0E8L, 0xFF102D2AL, 0xFF172033L).forEach { color ->
                FilterChip(selected = document.backgroundColor == color, onClick = { document = document.copy(backgroundColor = color) }, label = { Text(if (color == 0xFFFFFFFFL) "White" else if (color == 0xFFF4F0E8L) "Ivory" else if (color == 0xFF102D2AL) "Dark" else "Navy") })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = {
                val id = "text-${System.currentTimeMillis()}"
                val element = StudioElement(id, StudioElementKind.TEXT, if (urdu) "نیا متن" else "New text", x=.12f, y=.78f, width=.55f, height=.10f, zIndex=(document.elements.maxOfOrNull { it.zIndex } ?: 0)+1, color=0xFF172033)
                document = document.add(element); selectedId = id
            }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Add, null); Text(if (urdu) "متن" else "Text") }
            OutlinedButton(onClick = { selected?.let { val id = "copy-${System.currentTimeMillis()}"; document = document.duplicate(it.id, id); selectedId = id } }, enabled = selected != null, modifier = Modifier.weight(1f)) { Icon(Icons.Default.ContentCopy, null); Text(if (urdu) "نقل" else "Duplicate") }
            OutlinedButton(onClick = { selected?.let { document = document.remove(it.id); selectedId = document.elements.firstOrNull()?.id.orEmpty() } }, enabled = selected != null, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Delete, null); Text(if (urdu) "حذف" else "Delete") }
        }
        if (selected != null) {
            OutlinedTextField(value = selected.text, onValueChange = { updateElement(selected.copy(text = it)) }, modifier = Modifier.fillMaxWidth(), label = { Text(if (urdu) "منتخب عنصر کا متن" else "Selected element text") }, singleLine = false)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (urdu) "چوڑائی" else "Width", style = MaterialTheme.typography.labelSmall)
                Slider(value = selected.width, onValueChange = { updateElement(selected.copy(width = it)) }, valueRange = .06f..1f, modifier = Modifier.weight(1f))
                IconButton(onClick = { updateElement(selected.rotateBy(90f)) }) { Icon(Icons.Default.RotateRight, contentDescription = if (urdu) "گھمائیں" else "Rotate") }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (urdu) "اونچائی" else "Height", style = MaterialTheme.typography.labelSmall)
                Slider(value = selected.height, onValueChange = { updateElement(selected.copy(height = it)) }, valueRange = .06f..1f, modifier = Modifier.weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                prefs.edit().putString("$kind-${side.name}", document.toJson()).apply()
            }, modifier = Modifier.weight(1f)) { Text(if (urdu) "محفوظ کریں" else "Save design") }
            OutlinedButton(onClick = {
                val saved = prefs.getString("$kind-${side.name}", null)
                if (saved != null) runCatching { StudioCanvasDocument.fromJson(saved) }.onSuccess {
                    document = it; selectedId = it.elements.firstOrNull()?.id.orEmpty()
                }
            }, modifier = Modifier.weight(1f)) { Text(if (urdu) "دوبارہ کھولیں" else "Reopen") }
        }
    }
}
