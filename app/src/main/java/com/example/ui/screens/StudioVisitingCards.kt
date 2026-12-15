package com.example.ui.screens

import java.util.Locale

internal object StudioCardSample {
  const val name = "Arshad Finance and Digital Business Solution"
  const val phone = "0300 0000000"
  const val email = "hello@arshadfinance.example"
  const val website = "arshadfinance.example"
  const val address = "123 Sample Avenue, Lahore, Pakistan"
  const val tagline = "Finance • Retail • Digital Services"
}

internal object StudioVisitingCards {
  private data class Design(
    val id: String, val title: String, val urdu: String, val motif: String, val placement: Int,
    val paper: Long, val ink: Long, val accent: Long, val detail: Long
  )
  private val designs = listOf(
    Design("azure-fold", "Azure Fold", "نیلا فولڈ", "fold", 0, 0xFFFFFFFF, 0xFF122842, 0xFF009DD9, 0xFF09729D),
    Design("cyan-wave", "Cyan Wave", "سائن لہریں", "wave", 1, 0xFF0B2135, 0xFFFFFFFF, 0xFF00C2E8, 0xFF176A93),
    Design("gold-silk", "Gold Silk", "سنہری لہریں", "wave", 2, 0xFFF9F5E8, 0xFF242015, 0xFFB78328, 0xFFF0CD75),
    Design("navy-chevron", "Navy Chevron", "نیوی شیورون", "chevron", 1, 0xFFF4F7FA, 0xFF0A2138, 0xFF132D49, 0xFF467299),
    Design("onyx-saffron", "Onyx Saffron", "سیاہ زعفرانی", "chevron", 0, 0xFF151619, 0xFFF9F8F3, 0xFFEFB300, 0xFF74590E),
    Design("emerald-panel", "Emerald Panel", "زمردی پینل", "panel", 1, 0xFFF7FBF9, 0xFF0A3928, 0xFF007751, 0xFF5ACC9A),
    Design("lime-ledger", "Lime Ledger", "لیموں سبز", "ribbon", 2, 0xFF181F1C, 0xFFFAFFF9, 0xFF8FCC3B, 0xFF487528),
    Design("copper-crown", "Copper Crown", "تانبے کا تاج", "columns", 0, 0xFF162033, 0xFFF9F3E7, 0xFFD59146, 0xFF936937),
    Design("ruby-edge", "Ruby Edge", "یاقوتی کنارہ", "corner", 2, 0xFFFCFAFB, 0xFF21131A, 0xFFD92849, 0xFF94203B),
    Design("olive-minimal", "Olive Minimal", "زیتونی سادہ", "columns", 1, 0xFFF9FAF1, 0xFF28331C, 0xFF627F31, 0xFFD7E8B4),
    Design("red-black", "Red & Black", "سرخ اور سیاہ", "ribbon", 0, 0xFF141519, 0xFFFAFAFA, 0xFFD93849, 0xFF762536),
    Design("sky-strip", "Sky Stripe", "آسمانی پٹی", "panel", 0, 0xFFF6FDFF, 0xFF123348, 0xFF178FC1, 0xFFABDDF1),
    Design("amber-arc", "Amber Arc", "کہربائی قوس", "arc", 1, 0xFF18212C, 0xFFFCF6EB, 0xFFF1A82C, 0xFF945824),
    Design("green-orbit", "Green Orbit", "سبز مدار", "arc", 0, 0xFFFBFEFA, 0xFF113822, 0xFF2B7D4C, 0xFFC5E6C8),
    Design("blueprint", "Blueprint", "بلو پرنٹ", "frame", 2, 0xFF062944, 0xFFF3FAFF, 0xFF1BBDEA, 0xFF3C769D),
    Design("rose-letterpress", "Rose Letterpress", "گلابی لیٹر پریس", "frame", 1, 0xFFFCF5F1, 0xFF4B2730, 0xFFAD526A, 0xFFE0A7AA),
    Design("scarlet-tab", "Scarlet Tab", "قرمزی ٹیب", "tab", 0, 0xFF12151B, 0xFFF9FAFC, 0xFFED4E4C, 0xFF862F39),
    Design("coral-direction", "Coral Direction", "مرجانی سمت", "fold", 1, 0xFFFFF8F3, 0xFF302631, 0xFFDE5229, 0xFFAD321B),
    Design("gold-corner", "Gold Corner", "سنہری کونہ", "corner", 1, 0xFF202328, 0xFFFFF8E5, 0xFFE3B32B, 0xFF8C6A1A),
    Design("yellow-tab", "Yellow Tab", "پیلا ٹیب", "tab", 2, 0xFFFFF9E6, 0xFF252019, 0xFFF1C21D, 0xFFA06714)
  )

  val templates = designs.map { StudioTemplate(it.id, "brand", it.title, it.urdu) }

  fun pages(
    style: String, theme: StudioTheme, name: String, owner: String, contact: String, tagline: String,
    logo: String, photo: String, qr: String, urdu: Boolean
  ): List<StudioLayoutPage>? {
    val design = designs.firstOrNull { it.id == style } ?: return null
    val accent = if (theme.id == "card-preset") design.accent else theme.accent.toLong() and 0xFFFFFFFF
    val detail = if (theme.id == "card-preset") design.detail else theme.end.toLong() and 0xFFFFFFFF
    val initials = name.split(Regex("\\s+")).mapNotNull { word -> word.firstOrNull { it.isLetterOrDigit() } }
      .take(2).joinToString("").uppercase(Locale.ROOT)
    val x = when (design.placement) { 0 -> .10f; 1 -> .38f; else -> .10f }
    val width = if (design.placement == 2 && design.motif != "tab") .79f else .51f
    return listOf(StudioCanvasSide.FRONT, StudioCanvasSide.BACK).map { side ->
      val layers = mutableListOf<StudioElement>()
      fun shape(id: String, x: Float, y: Float, w: Float, h: Float, color: Long, form: String = "") {
        layers.add(StudioElement(id, StudioElementKind.SHAPE, form, x = x, y = y, width = w, height = h,
          color = color, zIndex = layers.size))
      }
      fun text(id: String, value: String, x: Float, y: Float, w: Float, h: Float, size: Float, bold: Boolean = false) {
        if (value.isBlank()) return
        layers.add(StudioElement(id, StudioElementKind.TEXT, value, x = x, y = y, width = w, height = h,
          color = design.ink, fontSize = size, bold = bold, zIndex = layers.size))
      }
      fun asset(id: String, uri: String, x: Float, y: Float, w: Float, h: Float) {
        if (uri.isNotBlank()) layers.add(StudioElement(id, StudioElementKind.IMAGE, assetUri = uri,
          x = x, y = y, width = w, height = h, zIndex = layers.size))
      }
      val left = design.placement == 1
      val back = side == StudioCanvasSide.BACK
      val edge = if (left xor back) 0f else .72f
      when (design.motif) {
        "fold" -> {
          shape("fold-main", edge, 0f, .28f, 1f, accent, if (edge == 0f) "chevron-right" else "chevron-left")
          shape("fold-tip", edge, if (back) .64f else 0f, .21f, .36f, detail, if (edge == 0f) "triangle-left" else "triangle-right")
        }
        "wave" -> {
          if (design.placement == 2) {
            shape("wave-main", 0f, .84f, 1f, .16f, accent, "wave-bottom")
            shape("wave-light", .4f, .90f, .60f, .10f, detail, "wave-bottom")
          } else {
            shape("wave-main", edge, 0f, .28f, 1f, accent, if (edge == 0f) "wave-left" else "wave-right")
            shape("wave-light", edge, .14f, .18f, .72f, detail, if (edge == 0f) "wave-left" else "wave-right")
          }
        }
        "chevron" -> {
          shape("chevron-main", edge, .04f, .28f, .92f, accent, if (edge == 0f) "chevron-right" else "chevron-left")
          shape("chevron-inset", edge, .23f, .16f, .54f, detail, if (edge == 0f) "chevron-right" else "chevron-left")
        }
        "panel" -> {
          shape("panel-main", edge, 0f, .28f, 1f, accent)
          shape("panel-cap", edge + .04f, if (back) .12f else .70f, .20f, .16f, detail)
        }
        "ribbon" -> {
          shape("ribbon-main", 0f, .90f, 1f, .10f, accent)
          shape("ribbon-inset", if (back) 0f else .61f, .83f, .39f, .17f, detail, "chevron-left")
        }
        "columns" -> {
          shape("column-primary", edge, 0f, .07f, 1f, accent)
          shape("column-secondary", edge + .091f, .18f, .023f, .64f, detail)
          shape("column-detail", edge + .136f, .32f, .016f, .36f, accent)
        }
        "corner" -> {
          shape("corner-main", edge, if (back) 0f else .65f, .28f, .35f, accent, if (edge == 0f) "triangle-left" else "triangle-right")
          shape("corner-small", edge + .08f, if (back) .02f else .77f, .16f, .21f, detail, if (edge == 0f) "triangle-left" else "triangle-right")
        }
        "arc" -> {
          shape("arc-outer", edge, .09f, .27f, .82f, accent, "ellipse")
          shape("arc-inner", edge + .033f, .19f, .20f, .62f, design.paper, "ellipse")
          shape("arc-dot", edge + .106f, .37f, .06f, .22f, detail, "ellipse")
        }
        "frame" -> {
          shape("frame-top", .04f, .07f, .92f, .01f, accent)
          shape("frame-bottom", .04f, .91f, .92f, .01f, detail)
          shape("frame-left", .04f, .07f, .006f, .85f, accent)
          shape("frame-right", .954f, .07f, .006f, .85f, detail)
          shape("frame-pin", if (back) .85f else .76f, .16f, .08f, .02f, accent)
        }
        "tab" -> {
          shape("tab-main", edge, .31f, .28f, .25f, accent, "rounded")
          shape("tab-pin", edge + .055f, .63f, .09f, .04f, detail, "rounded")
        }
      }
      if (!back) {
        if (logo.isNotBlank()) asset("front-mark", logo, x, .10f, .17f, .19f)
        else text("front-initials", initials, x, .13f, .17f, .16f, 26f, true)
        shape("front-rule", x, .33f, .12f, .012f, accent)
        val nameWidth = if (photo.isNotBlank()) minOf(width, .45f) else width
        text("business-name", name, x, .37f, nameWidth, .26f, 27f, true)
        text("owner", owner, x, .65f, width, .09f, 15f)
        text("tagline", tagline, x, .74f, width, .09f, 13f)
        asset("portrait", photo, if (left) .10f else .75f, .19f, .14f, .24f)
      } else {
        val inset = edge == 0f && (design.placement != 2 || design.motif == "tab" || design.motif == "corner")
        val contentX = if (inset) .33f else .09f
        val qrX = if (inset) .77f else .72f
        val contentWidth = qrX - contentX - .035f
        text("back-name", name, contentX, .13f, contentWidth, .19f, 19f, true)
        shape("back-rule", contentX, .34f, .10f, .010f, accent)
        text("contact", contact, contentX, .39f, contentWidth, .41f, 13f)
        if (qr.isNotBlank()) {
          layers.add(StudioElement("qr", StudioElementKind.QR, qr, x = qrX, y = .33f, width = .18f, height = .32f, zIndex = layers.size))
          shape("scan-label-paper", qrX, .66f, .18f, .10f, design.paper, "rounded")
          text("scan", if (urdu) "رابطہ محفوظ کریں" else "Save contact", qrX, .67f, .18f, .10f, 9f)
        }
      }
      StudioLayoutPage(StudioCanvasDocument(StudioCanvasKind.BUSINESS_CARD, side, 1600, 900, design.paper,
        layers.map(StudioElement::normalized)), accent = accent.toInt())
    }
  }
}
