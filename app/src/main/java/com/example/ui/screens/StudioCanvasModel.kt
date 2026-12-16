package com.example.ui.screens

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min

/**
 * Normalized, document-independent model for the Business Studio visual editor.
 * Coordinates are fractions of the page (0f..1f), so the same design scales
 * consistently between the on-screen preview and print/export dimensions.
 */
enum class StudioCanvasKind { BUSINESS_CARD, INVOICE, QUOTATION, BILL, LETTERHEAD }
enum class StudioCanvasSide { FRONT, BACK, PAGE }
enum class StudioElementKind { TEXT, LOGO, IMAGE, SHAPE, CONTACT, QR, TABLE, TOTALS }

enum class StudioTextAnchor { NATURAL, LEFT, RIGHT }

data class StudioElement(
    val id: String,
    val kind: StudioElementKind,
    val text: String = "",
    val assetUri: String = "",
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val rotation: Float = 0f,
    val zIndex: Int = 0,
    val fontSize: Float = 14f,
    val color: Long = 0xFF172033,
    val bold: Boolean = false,
    val visible: Boolean = true,
    val originalColor: Long? = null,
    val assetTint: Long? = null,
    val centered: Boolean = false,
    val textAnchor: StudioTextAnchor = StudioTextAnchor.NATURAL,
    val contactValue: Boolean = false
) {
    fun normalized(): StudioElement {
        val minimum = when {
            id.startsWith("reference-line-") -> .005f
            kind == StudioElementKind.SHAPE -> .002f
            contactValue -> .004f
            kind == StudioElementKind.TOTALS -> .020f
            else -> MIN_ELEMENT_SIZE
        }
        val w = width.coerceIn(minimum, 1f)
        val h = height.coerceIn(minimum, 1f)
        val left = x.coerceIn(0f, 1f - w)
        val top = y.coerceIn(0f, 1f - h)
        return copy(
            x = left, y = top, width = w, height = h,
            rotation = ((rotation % 360f) + 360f) % 360f,
            fontSize = fontSize.coerceIn(if (id.startsWith("reference-line-")) 3f else 6f, 96f)
        )
    }

    fun moveBy(dx: Float, dy: Float): StudioElement =
        copy(x = x + dx, y = y + dy).normalized()

    fun resizeBy(dw: Float, dh: Float): StudioElement =
        copy(width = width + dw, height = height + dh).normalized()

    fun rotateBy(degrees: Float): StudioElement =
        copy(rotation = rotation + degrees).normalized()

    companion object {
        const val MIN_ELEMENT_SIZE = 0.035f
    }
}

data class StudioCanvasDocument(
    val kind: StudioCanvasKind,
    val side: StudioCanvasSide,
    val pageWidth: Int,
    val pageHeight: Int,
    val backgroundColor: Long,
    val elements: List<StudioElement>
) {
    fun add(element: StudioElement): StudioCanvasDocument =
        copy(elements = (elements.filterNot { it.id == element.id } + element.normalized())
            .sortedBy { it.zIndex })

    fun update(element: StudioElement): StudioCanvasDocument =
        copy(elements = elements.map { if (it.id == element.id) element.normalized() else it })

    fun remove(id: String): StudioCanvasDocument =
        copy(elements = elements.filterNot { it.id == id })

    fun duplicate(id: String, newId: String): StudioCanvasDocument {
        val original = elements.firstOrNull { it.id == id } ?: return this
        val copy = original.copy(id = newId, x = original.x + 0.025f,
            y = original.y + 0.025f, zIndex = (elements.maxOfOrNull { it.zIndex } ?: 0) + 1)
            .normalized()
        return add(copy)
    }

    fun toJson(): String = JSONObject().apply {
        put("kind", kind.name)
        put("side", side.name)
        put("pageWidth", pageWidth)
        put("pageHeight", pageHeight)
        put("backgroundColor", backgroundColor.toString())
        put("elements", JSONArray().apply {
            elements.forEach { element ->
                put(JSONObject().apply {
                    put("id", element.id)
                    put("kind", element.kind.name)
                    put("text", element.text)
                    put("assetUri", element.assetUri)
                    put("x", element.x.toDouble())
                    put("y", element.y.toDouble())
                    put("width", element.width.toDouble())
                    put("height", element.height.toDouble())
                    put("rotation", element.rotation.toDouble())
                    put("zIndex", element.zIndex)
                    put("fontSize", element.fontSize.toDouble())
                    put("color", element.color.toString())
                    put("bold", element.bold)
                    if (element.centered) put("centered", true)
                    if (element.textAnchor != StudioTextAnchor.NATURAL) put("textAnchor", element.textAnchor.name)
                    if (element.contactValue) put("contactValue", true)
                    put("visible", element.visible)
                    element.originalColor?.let { put("originalColor", it.toString()) }
                    element.assetTint?.let { put("assetTint", it.toString()) }
                })
            }
        })
    }.toString()

    companion object {
        fun fromJson(json: String): StudioCanvasDocument {
            val root = JSONObject(json)
            val array = root.optJSONArray("elements") ?: JSONArray()
            val elements = (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                runCatching {
                    StudioElement(
                        id = item.getString("id"),
                        kind = StudioElementKind.valueOf(item.getString("kind")),
                        text = item.optString("text"),
                        assetUri = item.optString("assetUri"),
                        x = item.optDouble("x").toFloat(),
                        y = item.optDouble("y").toFloat(),
                        width = item.optDouble("width").toFloat(),
                        height = item.optDouble("height").toFloat(),
                        rotation = item.optDouble("rotation").toFloat(),
                        zIndex = item.optInt("zIndex"),
                        fontSize = item.optDouble("fontSize", 14.0).toFloat(),
                        color = item.optString("color", "4279900692").toLongOrNull() ?: 0xFF172033,
                        bold = item.optBoolean("bold"),
                        visible = item.optBoolean("visible", true),
                        originalColor = item.optString("originalColor").toLongOrNull(),
                        assetTint = item.optString("assetTint").toLongOrNull(),
                        centered = item.optBoolean("centered"),
                        textAnchor = StudioTextAnchor.entries.firstOrNull { it.name == item.optString("textAnchor") }
                            ?: StudioTextAnchor.NATURAL,
                        contactValue = item.optBoolean("contactValue")
                    ).normalized()
                }.getOrNull()
            }
            return StudioCanvasDocument(
                kind = StudioCanvasKind.valueOf(root.getString("kind")),
                side = StudioCanvasSide.valueOf(root.getString("side")),
                pageWidth = root.optInt("pageWidth", 1080),
                pageHeight = root.optInt("pageHeight", 680),
                backgroundColor = root.optString("backgroundColor", "4294967295")
                    .toLongOrNull() ?: 0xFFFFFFFF,
                elements = elements.sortedBy { it.zIndex }
            )
        }

        /**
         * Separate starting compositions; these are editable starting points,
         * not merely recolors of one shared document layout.
         */
        fun starter(kind: StudioCanvasKind, side: StudioCanvasSide = StudioCanvasSide.PAGE): StudioCanvasDocument {
            val card = kind == StudioCanvasKind.BUSINESS_CARD
            val letter = kind == StudioCanvasKind.LETTERHEAD
            val elements = when {
                card && side == StudioCanvasSide.FRONT -> listOf(
                    StudioElement("brand-mark", StudioElementKind.LOGO, x=.07f, y=.12f, width=.19f, height=.25f, zIndex=1),
                    StudioElement("business-name", StudioElementKind.TEXT, "BUSINESS NAME", x=.07f, y=.48f, width=.84f, height=.16f, fontSize=26f, bold=true, color=0xFFFFFFFF, zIndex=2),
                    StudioElement("tagline", StudioElementKind.TEXT, "Your business tagline", x=.07f, y=.68f, width=.84f, height=.10f, fontSize=12f, color=0xFFEAF4F2, zIndex=3)
                )
                card -> listOf(
                    StudioElement("phone", StudioElementKind.CONTACT, "Phone", x=.07f, y=.12f, width=.56f, height=.12f, zIndex=1),
                    StudioElement("email", StudioElementKind.CONTACT, "Email", x=.07f, y=.29f, width=.56f, height=.12f, zIndex=2),
                    StudioElement("website", StudioElementKind.CONTACT, "Website", x=.07f, y=.46f, width=.56f, height=.12f, zIndex=3),
                    StudioElement("qr", StudioElementKind.QR, x=.70f, y=.22f, width=.23f, height=.38f, zIndex=4)
                )
                letter -> listOf(
                    StudioElement("letter-logo", StudioElementKind.LOGO, x=.07f, y=.045f, width=.14f, height=.10f, zIndex=1),
                    StudioElement("letter-heading", StudioElementKind.TEXT, "BUSINESS NAME", x=.24f, y=.055f, width=.68f, height=.07f, fontSize=23f, bold=true, zIndex=2),
                    StudioElement("letter-contact", StudioElementKind.CONTACT, "Address • Phone • Email • Website", x=.07f, y=.17f, width=.86f, height=.055f, fontSize=9f, zIndex=3),
                    StudioElement("letter-body", StudioElementKind.TEXT, "Write your letter here…", x=.08f, y=.29f, width=.84f, height=.56f, fontSize=13f, zIndex=4),
                    StudioElement("letter-footer", StudioElementKind.TEXT, "Footer details", x=.07f, y=.91f, width=.86f, height=.045f, fontSize=9f, zIndex=5)
                )
                else -> listOf(
                    StudioElement("doc-brand", StudioElementKind.LOGO, x=.06f, y=.045f, width=.12f, height=.10f, zIndex=1),
                    StudioElement("doc-title", StudioElementKind.TEXT, kind.name.replace('_',' '), x=.67f, y=.05f, width=.27f, height=.08f, fontSize=22f, bold=true, zIndex=2),
                    StudioElement("doc-business", StudioElementKind.TEXT, "BUSINESS NAME", x=.22f, y=.055f, width=.42f, height=.07f, fontSize=18f, bold=true, zIndex=3),
                    StudioElement("doc-customer", StudioElementKind.TEXT, "BILL TO\nCustomer name\nAddress / contact", x=.06f, y=.19f, width=.43f, height=.18f, fontSize=11f, zIndex=4),
                    StudioElement("doc-meta", StudioElementKind.TEXT, "No. / Date / Due date", x=.62f, y=.19f, width=.32f, height=.18f, fontSize=10f, zIndex=5),
                    StudioElement("doc-items", StudioElementKind.TABLE, "Description     Qty     Rate     Amount", x=.06f, y=.43f, width=.88f, height=.30f, fontSize=11f, zIndex=6),
                    StudioElement("doc-totals", StudioElementKind.TOTALS, "Subtotal\nTax\nDiscount\nTotal\nPaid / Balance", x=.58f, y=.77f, width=.36f, height=.18f, fontSize=11f, zIndex=7)
                )
            }
            return StudioCanvasDocument(
                kind = kind, side = side,
                pageWidth = when { card -> 1050; letter -> 2480; else -> 1240 },
                pageHeight = when { card -> 600; letter -> 3508; else -> 1754 },
                backgroundColor = if (card && side == StudioCanvasSide.FRONT) 0xFF123D3A else 0xFFFFFFFF,
                elements = elements
            )
        }
    }
}
