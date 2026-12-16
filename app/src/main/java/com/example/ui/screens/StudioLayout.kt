package com.example.ui.screens

import android.graphics.Color
import org.json.JSONObject

internal data class StudioLayoutPage(
  val document: StudioCanvasDocument,
  val rows: List<List<String>> = emptyList(),
  val accent: Int = Color.BLACK
)

internal data class StudioContactBlock(
  val phone: String, val email: String, val website: String, val address: String
) {
  fun rows() = listOf("phone" to phone, "email" to email, "web" to website, "pin" to address)
    .filter { it.second.isNotBlank() }
}

internal data class StudioDocumentContent(
  val kind: StudioCanvasKind,
  val business: String,
  val businessContact: String,
  val logo: String,
  val number: String,
  val date: String,
  val customer: String,
  val lines: List<StudioLine>,
  val totals: StudioTotals,
  val paid: Double,
  val due: Double,
  val details: String,
  val body: String,
  val footer: String,
  val currency: String,
  val urdu: Boolean,
  val contacts: StudioContactBlock? = null,
  val contactIcons: Boolean = true,
  val subject: String = ""
)

internal object StudioLayouts {
  private const val INK = 0xFF142335
  private const val MUTED = 0xFF425569
  private const val PAPER = 0xFFFFFFFF
  private const val A4_WIDTH = 1240
  private const val A4_HEIGHT = 1754
  const val TABLE_ROWS = 8

  private fun tint(color: Int) = Color.rgb(
    (Color.red(color) + 255 * 8) / 9,
    (Color.green(color) + 255 * 8) / 9,
    (Color.blue(color) + 255 * 8) / 9
  )

  fun cards(
    name: String, owner: String, contact: String, tagline: String, logo: String,
    photo: String, qr: String, theme: StudioTheme, style: String, urdu: Boolean, fields: StudioCardFields? = null
  ): List<StudioLayoutPage> {
    StudioVisitingCards.pages(style, theme, name, owner, contact, tagline, logo, photo, qr, urdu, fields)?.let { return it }
    val right = style == "right"
    val split = right || style == "split"
    val plain = style == "minimal"
    val ribbon = style == "bold" || style == "luxury"
    val framed = style == "frame"
    val blocks = style == "blocks"
    val signature = style == "signature"
    val x = when {
      split && !right -> .34f
      framed -> .13f
      else -> .075f
    }
    val w = if (split || blocks) .56f else if (photo.isNotBlank()) .61f else if (framed) .74f else .85f
    val front = PageBuilder(StudioCanvasKind.BUSINESS_CARD, StudioCanvasSide.FRONT, 1600, 900, theme.accent)
    val darkFront = !split && !plain && !framed && !blocks && !signature
    with(front) {
      if (framed) {
        frame("front-frame", .045f, .07f, .91f, .86f, theme.accent)
        shape("front-frame-accent", .13f, .105f, .10f, .014f, theme.accent)
      } else if (blocks) {
        shape("front-tile", .69f, 0f, .31f, 1f, theme.start)
        shape("front-tile-accent", .80f, .76f, .20f, .24f, theme.accent)
        shape("front-tile-top", .69f, 0f, .16f, .15f, theme.end)
      } else if (signature) {
        shape("front-band", 0f, .84f, 1f, .16f, theme.start)
        shape("front-band-accent", .70f, .84f, .30f, .16f, theme.accent)
      } else if (darkFront) {
        paperColor = theme.start.toLong() and 0xFFFFFFFFL
        shape("front-edge", .96f, 0f, .04f, 1f, theme.accent)
        if (ribbon) shape("front-band", 0f, .89f, .96f, .11f, theme.end)
      } else if (split) {
        shape("front-panel", if (right) .72f else 0f, 0f, .28f, 1f, theme.start)
      }
      val ink = if (darkFront) Color.WHITE else INK.toInt()
      val muted = if (darkFront) 0xFFE1EBF4.toInt() else MUTED.toInt()
      shape("front-rule", x, .47f, .12f, .012f, if (darkFront) Color.WHITE else theme.accent)
      val panelLeft = if (right) .745f else .025f
      if (split && photo.isBlank() && logo.isNotBlank()) {
        asset("front-mark", logo, panelLeft, .28f, .23f, .44f)
      } else {
        asset("front-mark", logo, x, if (framed) .13f else .10f, .23f, .16f)
      }
      if (photo.isNotBlank()) {
        asset("portrait", photo, if (split) panelLeft else .74f, .23f, .21f, .49f)
      }
      if ((split || blocks) && photo.isBlank() && logo.isBlank()) {
        val initials = name.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull() }.joinToString("")
        text("front-monogram", initials, if (blocks) .76f else panelLeft + .046f, .41f, .17f, .20f, 33f, Color.WHITE, bold = true)
      }
      text("business-name", name, x, .30f, w, .16f, 25f, ink, bold = true)
      if (owner.isNotBlank() && !name.trim().equals(owner.trim(), ignoreCase = true)) {
        text("owner", owner, x, .54f, w, .13f, 17f, ink, bold = true)
      }
      text("tagline", tagline, x, .69f, w, if (signature) .13f else .18f, 13f, muted)
    }
    val back = PageBuilder(StudioCanvasKind.BUSINESS_CARD, StudioCanvasSide.BACK, 1600, 900, theme.accent)
    with(back) {
      val qrLeft = if (split && !right) .075f else .695f
      val detailsLeft = if (split && !right) .33f else if (framed) .115f else .075f
      when {
        framed -> frame("back-frame", .045f, .07f, .91f, .86f, theme.accent)
        blocks -> {
          shape("back-panel", .66f, 0f, .34f, 1f, tint(theme.start))
          shape("back-tile", .80f, 0f, .20f, .17f, theme.start)
        }
        signature -> shape("back-band", 0f, .90f, 1f, .10f, theme.start)
        else -> shape("back-panel", if (split && !right) 0f else .65f, 0f, if (split && !right) .29f else .35f, 1f, tint(theme.start))
      }
      shape("back-rule", detailsLeft, .285f, .09f, .012f, theme.accent)
      text("back-name", name, detailsLeft, .105f, .55f, .16f, 21f, INK.toInt(), bold = true)
      val contacts = fields?.let { StudioContactBlock(it.phone, it.email, it.website, it.address) }
      if (contacts == null || contacts.rows().isEmpty()) {
        text("contact", contact, detailsLeft, .34f, .54f, .55f, 13f, INK.toInt(), StudioElementKind.CONTACT)
      } else {
        studioContactLayers(contacts, detailsLeft, .362f, .50f, .108f, .035f, 13f,
          INK, theme.accent.toLong(), fields?.showIcons != false, urdu).forEach { elements.add(it.copy(zIndex = elements.size)) }
      }
      elements.add(StudioElement("qr", StudioElementKind.QR, qr, x = qrLeft, y = .26f, width = .225f, height = .40f, zIndex = elements.size))
      text("scan", if (urdu) "رابطہ محفوظ کریں" else "Save contact", qrLeft, .70f, .225f, .08f, 10f, MUTED.toInt())
    }
    return listOf(front.page(), back.page())
  }

  fun document(content: StudioDocumentContent, theme: StudioTheme, style: String): List<StudioLayoutPage> {
    val c = content
    fun w(en: String, ur: String) = if (c.urdu) ur else en
    val title = when (c.kind) {
      StudioCanvasKind.QUOTATION -> w("Quotation", "کوٹیشن")
      StudioCanvasKind.BILL -> w("Bill", "بل")
      StudioCanvasKind.LETTERHEAD -> c.subject.ifBlank { w("Correspondence", "مراسلت") }
      else -> w("Invoice", "انوائس")
    }
    val letter = c.kind == StudioCanvasKind.LETTERHEAD
    val framed = style == "frame"
    val blocks = style == "blocks"
    val signature = style == "signature"
    val account = style == "invoice-account"
    val estimate = style == "quotation-offer"
    val counter = style == "bill-counter"
    val stationery = style == "letter-stationery"
    val watermark = style == "letter-watermark"
    val blueFooter = style == "letter-blue-footer"
    val left = when (style) {
      "split" -> .12f
      "frame", "quotation-offer" -> .095f
      else -> .075f
    }
    val right = when (style) {
      "right" -> .87f
      "frame", "bill-counter" -> .905f
      else -> .925f
    }
    val wide = right - left
    val strong = style == "bold" || style == "luxury"
    val startAnchor = if (c.urdu) StudioTextAnchor.RIGHT else StudioTextAnchor.LEFT
    fun side(x: Float, width: Float) = if (c.urdu) left + right - x - width else x
    fun page(index: Int): PageBuilder {
      val page = PageBuilder(c.kind, StudioCanvasSide.PAGE, A4_WIDTH, A4_HEIGHT, theme.accent)
      with(page) {
        if (account) {
          shape("account-masthead", 0f, 0f, 1f, .172f, tint(theme.start))
          shape("account-rule", 0f, .164f, 1f, .008f, theme.accent)
          shape("account-reference", side(right - wide * .42f, wide * .42f), .182f, wide * .42f, .074f, tint(theme.accent))
        } else if (estimate) {
          shape("estimate-spine", 0f, 0f, .064f, 1f, theme.start)
          shape("estimate-mark", .065f, .435f, .010f, .151f, theme.accent)
        } else if (counter) {
          shape("counter-rule", 0f, 0f, 1f, .023f, theme.start)
          shape("counter-heading", side(left, wide * .52f), .184f, wide * .52f, .071f, theme.start)
          shape("counter-footer", left, .978f, wide, .006f, theme.accent)
        } else if (watermark) {
          frame("watermark-frame", .039f, .026f, .922f, .948f, tint(theme.start))
          shape("watermark-rule", left, .179f, wide, .003f, theme.accent)
          shape("watermark-footer", 0f, .979f, 1f, .021f, theme.start)
          text("watermark", "AF", .275f, .355f, .450f, .250f, 88f, tint(theme.start), bold = true, centered = true)
        } else if (blueFooter) {
          shape("letter-corner", 0f, 0f, .28f, .009f, theme.accent)
          shape("letter-footer", 0f, .943f, 1f, .057f, theme.start)
          shape("letter-footer-stripe", .065f, .924f, .87f, .020f, theme.accent)
          text("watermark", "AF", .275f, .367f, .450f, .246f, 86f, tint(theme.start), bold = true, centered = true)
        } else if (stationery) {
          frame("stationery-frame", .040f, .028f, .920f, .950f, theme.accent)
          shape("stationery-crest", .409f, .048f, .182f, .007f, theme.accent)
          shape("stationery-footer", .208f, .967f, .584f, .005f, theme.start)
        } else if (framed) {
          frame("page-frame", .040f, .027f, .92f, .946f, theme.accent)
          shape("frame-accent", left, .048f, .12f, .007f, theme.accent)
        } else if (blocks) {
          shape("title-tile", side(left, wide * .53f), .184f, wide * .53f, .070f, theme.start)
          shape("reference-tile", side(right - wide * .43f, wide * .43f), .184f, wide * .43f, .070f, tint(theme.start))
          shape("top-tile", 0f, 0f, .30f, .017f, theme.accent)
        } else if (signature) {
          shape("signature-band", 0f, .981f, 1f, .019f, theme.start)
          shape("signature-accent", .70f, .981f, .30f, .019f, theme.accent)
        } else if (strong) shape("header-panel", 0f, 0f, 1f, .18f, theme.start)
        else if (style == "split" || style == "right") {
          shape("side-panel", if (style == "split") 0f else .93f, 0f, .07f, 1f, tint(theme.start))
        } else if (style != "minimal") shape("top-line", left, .045f, wide, .005f, theme.accent)
        val ink = if (strong) Color.WHITE else INK.toInt()
        val muted = if (strong) 0xFFE5EEF6.toInt() else MUTED.toInt()
        val logoWidth = if (c.logo.isBlank()) 0f else .095f
        asset("logo", c.logo, side(left, .075f), .061f, .075f, .075f)
        val contacts = c.contacts?.rows().orEmpty()
        val brandWidth = if (contacts.isEmpty()) wide - logoWidth else wide * .50f - logoWidth
        text("business", c.business, side(left + logoWidth, brandWidth), .062f, brandWidth, .102f, 20f, ink,
          bold = true, centered = stationery && contacts.isEmpty(), anchor = startAnchor)
        if (contacts.isEmpty()) {
          text("business-contact", c.businessContact, side(left + logoWidth, wide - logoWidth), .137f,
            wide - logoWidth, .031f, 9f, muted, centered = stationery, anchor = startAnchor)
        } else {
          val contactWidth = wide * .45f
          studioContactLayers(requireNotNull(c.contacts), side(right - contactWidth, contactWidth), .047f, contactWidth,
            .030f, .018f, 9.5f, muted.toLong(), ink.toLong(), c.contactIcons, c.urdu, prefix = "issuer-")
            .forEach { elements.add(it.copy(zIndex = elements.size)) }
        }
        val headingInset = if (blocks || counter) .013f else 0f
        val titleWidth = if (blueFooter) wide else wide * .49f
        text("heading", title, if (blueFooter) left else side(left + headingInset, titleWidth), .192f, titleWidth, .062f, 25f,
          if (blocks || counter) Color.WHITE else theme.start, bold = true, centered = blueFooter, anchor = startAnchor)
        val reference = listOf(c.number.takeIf(String::isNotBlank)?.let { w("Ref. $it", "حوالہ $it") },
          c.date.takeIf(String::isNotBlank)?.let { w("Date $it", "تاریخ $it") }).filterNotNull().joinToString("\n")
        if (blueFooter) {
          text("reference", reference, side(right - wide * .44f, wide * .44f), .259f, wide * .44f, .052f,
            10f, MUTED.toInt(), anchor = startAnchor)
        } else {
          text("reference", reference, side(right - wide * .39f, wide * .39f), .198f, wide * .39f, .057f,
            10f, MUTED.toInt(), anchor = startAnchor)
          shape("heading-rule", left, .267f, wide, .0025f, theme.accent)
        }
        if (!blueFooter) text("page", index.toString(), side(right - .05f, .05f), .95f, .05f, .035f,
          8f, MUTED.toInt(), centered = true)
      }
      return page
    }
    if (letter) {
      // Wrapping uses the same font and width as the drawing path.
      val bodyTop = if (blueFooter) .330f else .305f
      val bodyHeight = if (blueFooter) .560f else .57f
      val bodies = StudioLayoutDrawing.paginateText(c.body, A4_WIDTH, wide, bodyHeight, 13f, c.urdu)
      return bodies.mapIndexed { index, body ->
        page(index + 1).apply {
          text("body", body, left, bodyTop, wide, bodyHeight, 13f, INK.toInt(), anchor = startAnchor)
          if (blueFooter) {
            val footerText = c.footer.ifBlank { c.contacts?.address.orEmpty() }
            text("footer", footerText, left, .951f, wide, .036f, 9f, Color.WHITE, centered = true)
          } else {
            shape("footer-rule", left, .91f, wide, .0025f, theme.accent)
            text("footer", c.footer, side(left, wide - .06f), .92f, wide - .06f, .048f, 9f,
              MUTED.toInt(), anchor = startAnchor)
          }
        }.page()
      }
    }
    val groups = c.lines.chunked(TABLE_ROWS).ifEmpty { listOf(emptyList()) }
    val last = groups.lastIndex
    val inlineNote = c.body.takeIf { it.length <= 190 && it.count { char -> char == '\n' } <= 3 }.orEmpty()
    val notes = if (inlineNote.isNotBlank()) emptyList() else StudioLayoutDrawing.paginateText(c.body, A4_WIDTH, wide, .60f, 12f, c.urdu)
      .filter(String::isNotBlank)
    val pages = groups.mapIndexed { index, lines ->
      val rows = listOf(listOf(w("Description", "تفصیل"), w("Qty", "تعداد"), w("Unit price", "فی قیمت"), w("Amount", "رقم"))) +
        lines.map { item -> listOf(item.description, item.quantity, studioMoney(item.rate.toDoubleOrNull() ?: 0.0, c.currency), studioMoney(item.total(), c.currency)) }
      page(index + 1).apply {
        if (c.kind == StudioCanvasKind.QUOTATION) shape("customer-panel", left, .28f, wide, .105f, tint(theme.accent))
        if (c.kind == StudioCanvasKind.BILL) shape("payment-panel", side(right - wide * .40f, wide * .40f),
          .28f, wide * .40f, .105f, tint(theme.accent))
        val inset = if (c.kind == StudioCanvasKind.QUOTATION) .02f else 0f
        text("customer", c.customer, side(left + inset, wide * .52f), .294f, wide * .52f, .085f, 11f,
          INK.toInt(), StudioElementKind.CONTACT, anchor = startAnchor)
        text("details", c.details, side(right - wide * .38f, wide * .36f), .294f, wide * .36f, .085f, 10f,
          MUTED.toInt(), anchor = startAnchor)
        val tableHeight = .038f * rows.size
        elements.add(StudioElement("items", StudioElementKind.TABLE, x = left, y = .405f, width = wide,
          height = tableHeight, fontSize = 10f, color = theme.accent.toLong(), zIndex = elements.size))
        if (index == last) {
          val summaryY = .435f + tableHeight
          val summaryX = side(right - wide * .46f, wide * .46f)
          val totalsLabels = buildList {
            add(w("Subtotal", "ذیلی کل") to studioMoney(c.totals.subtotal, c.currency))
            if (c.totals.discount != 0.0) add(w("Discount", "رعایت") to studioMoney(c.totals.discount, c.currency))
            if (c.totals.tax != 0.0) add(w("Tax", "ٹیکس") to studioMoney(c.totals.tax, c.currency))
          }
          val breakdownHeight = totalsLabels.size * .020f
          val totalY = summaryY + breakdownHeight + .008f
          shape("totals-panel", summaryX, summaryY, wide * .46f, breakdownHeight + .092f, tint(theme.start))
          text("totals", totalsLabels.joinToString("\n") { (label, value) -> "$label  $value" },
            summaryX + .012f, summaryY + .006f, wide * .41f, breakdownHeight, 9f, MUTED.toInt(), StudioElementKind.TOTALS, anchor = startAnchor)
          text("grand-total", w("Total", "کل رقم") + "  " + studioMoney(c.totals.grandTotal, c.currency),
            summaryX + .012f, totalY, wide * .41f, .032f, 13f, theme.start, StudioElementKind.TOTALS, bold = true, anchor = startAnchor)
          if (c.kind != StudioCanvasKind.QUOTATION) {
            val payment = w("Received", "وصول شدہ") + "  " + studioMoney(c.paid, c.currency) + "\n" +
              w("Balance", "بقایا") + "  " + studioMoney(c.due, c.currency)
            text("balance", payment, summaryX + .012f, totalY + .037f, wide * .41f, .044f, 9f, INK.toInt(), StudioElementKind.TOTALS, anchor = startAnchor)
          }
          text("footer", listOf(inlineNote, c.footer).filter(String::isNotBlank).joinToString("\n"),
            side(left, wide * .45f), summaryY + .01f, wide * .45f, .12f, 10f,
            MUTED.toInt(), anchor = startAnchor)
        }
      }.page(rows)
    }
    return pages + notes.mapIndexed { index, body ->
      page(pages.size + index + 1).apply {
        text("notes", body, left, .30f, wide, .60f, 12f, INK.toInt(), anchor = startAnchor)
      }.page()
    }
  }

  private class PageBuilder(
    val kind: StudioCanvasKind, val side: StudioCanvasSide, val width: Int, val height: Int,
    val accent: Int
  ) {
    val elements = mutableListOf<StudioElement>()
    var paperColor = PAPER
    fun page(rows: List<List<String>> = emptyList()) =
      StudioLayoutPage(StudioCanvasDocument(kind, side, width, height, paperColor, elements.map(StudioElement::normalized)), rows, accent)
    fun shape(id: String, x: Float, y: Float, w: Float, h: Float, color: Int, form: String = "") {
      // Hairlines are allowed in the template. Interactive resizing still has a usable minimum.
      elements.add(StudioElement(id, StudioElementKind.SHAPE, form, x = x, y = y, width = w, height = h, color = color.toLong(), zIndex = elements.size))
    }
    fun frame(id: String, x: Float, y: Float, w: Float, h: Float, color: Int) {
      val horizontal = .003f
      val vertical = horizontal * width / height
      shape("$id-top", x, y, w, vertical, color)
      shape("$id-bottom", x, y + h - vertical, w, vertical, color)
      shape("$id-left", x, y, horizontal, h, color)
      shape("$id-right", x + w - horizontal, y, horizontal, h, color)
    }
    fun text(id: String, value: String, x: Float, y: Float, w: Float, h: Float, size: Float, color: Int,
      kind: StudioElementKind = StudioElementKind.TEXT, bold: Boolean = false, centered: Boolean = false,
      anchor: StudioTextAnchor = StudioTextAnchor.NATURAL) {
      if (value.isBlank()) return
      elements.add(StudioElement(id, kind, value, x = x, y = y, width = w, height = h,
        fontSize = size, color = color.toLong(), bold = bold, centered = centered, textAnchor = anchor, zIndex = elements.size))
    }
    fun asset(id: String, uri: String, x: Float, y: Float, w: Float, h: Float) {
      if (uri.isNotBlank()) elements.add(StudioElement(id, StudioElementKind.LOGO, assetUri = uri,
        x = x, y = y, width = w, height = h, zIndex = elements.size))
    }
  }
}

internal object StudioLayoutEdits {
  fun backgroundColor(json: String, color: Long?): String {
    val edits = runCatching { JSONObject(json) }.getOrElse { JSONObject() }
    if (color == null) edits.remove("_backgroundColor") else edits.put("_backgroundColor", color.toString())
    return edits.toString()
  }

  fun restoreColor(page: StudioLayoutPage, json: String, element: StudioElement): String {
    val edits = JSONObject(json.ifBlank { "{}" })
    val patch = edits.optJSONObject(element.id)
    if (patch != null) {
      patch.remove("color")
      return edits.toString()
    }
    val original = element.originalColor ?: return json
    return update(page, json, element.copy(color = original), setOf("color"))
  }

  fun reflow(json: String): String {
    val edits = runCatching { JSONObject(json) }.getOrElse { JSONObject() }
    edits.keys().forEach { id ->
      val item = edits.optJSONObject(id) ?: return@forEach
      listOf("x", "y", "width", "height", "rotation").forEach(item::remove)
    }
    return edits.toString()
  }

  fun apply(page: StudioLayoutPage, json: String): StudioLayoutPage {
    val edits = runCatching { JSONObject(json) }.getOrElse { JSONObject() }
    val elements = page.document.elements.map { item ->
      val edit = edits.optJSONObject(item.id) ?: return@map item
      item.copy(
        x = edit.optDouble("x", item.x.toDouble()).toFloat(),
        y = edit.optDouble("y", item.y.toDouble()).toFloat(),
        width = edit.optDouble("width", item.width.toDouble()).toFloat(),
        height = edit.optDouble("height", item.height.toDouble()).toFloat(),
        rotation = edit.optDouble("rotation", item.rotation.toDouble()).toFloat(),
        fontSize = edit.optDouble("fontSize", item.fontSize.toDouble()).toFloat(),
        text = edit.optString("text", item.text),
        assetUri = edit.optString("assetUri", item.assetUri),
        assetTint = if (edit.has("assetTint")) edit.optString("assetTint").toLongOrNull() else item.assetTint,
        color = edit.optString("color", item.color.toString()).toLongOrNull() ?: item.color,
        visible = edit.optBoolean("visible", item.visible)
      ).normalized()
    }
    val added = edits.optString("_added")
    val extra = if (added.isBlank()) emptyList() else
      runCatching { StudioCanvasDocument.fromJson(added).elements }.getOrDefault(emptyList())
    val backgroundColor = edits.optString("_backgroundColor").toLongOrNull() ?: page.document.backgroundColor
    return page.copy(document = page.document.copy(elements = elements + extra, backgroundColor = backgroundColor))
  }

  fun update(page: StudioLayoutPage, json: String, updated: StudioElement, fields: Set<String>): String {
    val edits = runCatching { JSONObject(json) }.getOrElse { JSONObject() }
    if (page.document.elements.none { it.id == updated.id }) {
      val extras = apply(page, json).document.elements.filter { element -> page.document.elements.none { it.id == element.id } }
      val existing = extras.firstOrNull { it.id == updated.id }
      val originalColor = existing?.originalColor ?: existing?.color ?: updated.color
      val next = extras.filterNot { it.id == updated.id } + updated.copy(originalColor = originalColor).normalized()
      edits.put("_added", page.document.copy(elements = next).toJson())
      return edits.toString()
    }
    val edit = edits.optJSONObject(updated.id) ?: JSONObject()
    val values = mapOf("x" to updated.x.toDouble(), "y" to updated.y.toDouble(),
      "width" to updated.width.toDouble(), "height" to updated.height.toDouble(),
      "rotation" to updated.rotation.toDouble(), "fontSize" to updated.fontSize.toDouble(),
      "text" to updated.text, "assetUri" to updated.assetUri, "assetTint" to (updated.assetTint?.toString() ?: ""), "color" to updated.color.toString(), "visible" to updated.visible)
    fields.forEach { name -> values[name]?.let { edit.put(name, it) } }
    edits.put(updated.id, edit)
    return edits.toString()
  }
}
