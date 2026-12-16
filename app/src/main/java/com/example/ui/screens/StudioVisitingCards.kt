package com.example.ui.screens

import java.util.Locale

internal data class StudioCardFields(
  val phone: String, val website: String, val email: String, val address: String, val role: String,
  val showIcons: Boolean = true
)

internal object StudioCardSample {
  const val name = "Arshad Finance and Digital Business Solution"
  const val owner = "Muhammad Arshad"
  const val role = "Marketing Executive"
  const val phone = "+92 300 0000000"
  const val email = "hello@arshadfinance.example"
  const val website = "www.arshadfinance.example"
  const val address = "123 Sample Avenue, Lahore, Pakistan"
  const val tagline = "Software & Business Solutions"
  val fields = StudioCardFields(phone, website, email, address, role)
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
    Design("yellow-tab", "Yellow Tab", "پیلا ٹیب", "tab", 2, 0xFFFFF9E6, 0xFF252019, 0xFFF1C21D, 0xFFA06714),
    Design("advisory-line", "Business Advisory", "کاروباری مشاورت", "frame", 0, 0xFFF7F5ED, 0xFF182927, 0xFF2D5D52, 0xFFB09050),
    Design("executive-seal", "Business Executive", "کاروباری ایگزیکٹو", "panel", 2, 0xFF141C29, 0xFFFAF5E5, 0xFFDBB96E, 0xFF866539),
    Design("growth-signal", "Marketing Strategy", "مارکیٹنگ حکمتِ عملی", "wave", 1, 0xFF241A4C, 0xFFFAF6FF, 0xFFAE8BFF, 0xFF793BF0),
    Design("campaign-cut", "Social Campaign", "سوشل مہم", "fold", 0, 0xFFFFF1E5, 0xFF291B2E, 0xFFAE3C68, 0xFFFF9A50),
    Design("code-terminal", "Software Engineering", "سافٹ ویئر انجینئرنگ", "columns", 1, 0xFF0C2025, 0xFFE9FFF3, 0xFF68DFC0, 0xFF277E77),
    Design("product-grid", "Software Product", "سافٹ ویئر پروڈکٹ", "tab", 2, 0xFFEAF4FF, 0xFF152B42, 0xFF2660A4, 0xFF9DC3EB),
    Design("market-counter", "Shop Counter", "دکان کاؤنٹر", "ribbon", 0, 0xFFFFF4D4, 0xFF332912, 0xFF926217, 0xFFF1B24B),
    Design("retail-stripe", "Shop Retail", "ریٹیل دکان", "panel", 1, 0xFFE6F0E6, 0xFF123B2C, 0xFF3D6657, 0xFF91AD87),
    Design("salon-appointment", "Salon Appointment", "سیلون اپائنٹمنٹ", "arc", 0, 0xFFFFECEA, 0xFF4C2235, 0xFF994964, 0xFFDA9CA9),
    Design("salon-monogram", "Salon Monogram", "سیلون مونوگرام", "frame", 1, 0xFF352235, 0xFFFDEDE9, 0xFFDEA7A2, 0xFF916B87),
    Design("training-track", "Gym Strength", "جم اسٹرینتھ", "chevron", 0, 0xFF151B1C, 0xFFF8F9EA, 0xFFC3E547, 0xFF63812C),
    Design("fitness-score", "Gym Fitness", "جم فٹنس", "corner", 1, 0xFF1E1B23, 0xFFFFF1DE, 0xFFFF8B4F, 0xFFA1482B)
  )

  val templates = designs.map { StudioTemplate(it.id, "brand", it.title, it.urdu) }

  fun pages(
    style: String, theme: StudioTheme, name: String, owner: String, contact: String, tagline: String,
    logo: String, photo: String, qr: String, urdu: Boolean, fields: StudioCardFields?
  ): List<StudioLayoutPage>? {
    val design = designs.firstOrNull { it.id == style } ?: return null
    val accent = if (theme.id == "card-preset") design.accent else theme.accent.toLong() and 0xFFFFFFFF
    val detail = if (theme.id == "card-preset") design.detail else theme.end.toLong() and 0xFFFFFFFF
    val initials = name.split(Regex("\\s+")).mapNotNull { word -> word.firstOrNull { it.isLetterOrDigit() } }
      .take(2).joinToString("").uppercase(Locale.ROOT)
    fun w(en: String, ur: String) = if (urdu) ur else en
    val tintedIcon = if (android.graphics.Color.luminance(accent.toInt()) > .42f) 0xFF172437 else 0xFFFFFFFF
    val decorativeInk = (accent and 0xFFFFFF) or 0x38000000
    return listOf(StudioCanvasSide.FRONT, StudioCanvasSide.BACK).map { side ->
      val layers = mutableListOf<StudioElement>()
      fun shape(id: String, x: Float, y: Float, w: Float, h: Float, color: Long, form: String = "") {
        layers.add(StudioElement(id, StudioElementKind.SHAPE, form, x = x, y = y, width = w, height = h,
          color = color, zIndex = layers.size))
      }
      fun text(id: String, value: String, x: Float, y: Float, w: Float, h: Float, size: Float,
        bold: Boolean = false, color: Long = design.ink, centered: Boolean = false) {
        if (value.isBlank()) return
        layers.add(StudioElement(id, StudioElementKind.TEXT, value, x = x, y = y, width = w, height = h,
          color = color, fontSize = size, bold = bold, zIndex = layers.size, centered = centered))
      }
      fun asset(id: String, uri: String, x: Float, y: Float, w: Float, h: Float, kind: StudioElementKind = StudioElementKind.LOGO) {
        if (uri.isNotBlank()) layers.add(StudioElement(id, kind, assetUri = uri,
          x = x, y = y, width = w, height = h, zIndex = layers.size))
      }
      val left = design.placement == 1
      val back = side == StudioCanvasSide.BACK
      val edge = if (left xor back) 0f else .72f
      if (!back) {
        val artX = if (left) .01f else .54f
        shape("network-pattern", artX, .04f, .43f, .88f, decorativeInk, "card-network")
      }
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
      val industry = studioIndustrySamples[style]
      if (industry != null) {
        val category = industry.industry
        val categoryTitle = w(category.title, category.urdu)
        val x = if (left) .34f else .075f
        val column = if (left) .58f else .575f
        val badgeX = if (left) .063f else .736f
        val contactFields = fields ?: StudioCardFields("", "", "", "", "")
        val displayMark = when (category) {
          StudioIndustry.BUSINESS -> initials
          StudioIndustry.MARKETING -> "↗"
          StudioIndustry.SOFTWARE -> "</>"
          StudioIndustry.SHOP -> "▤"
          StudioIndustry.SALON -> "✦"
          StudioIndustry.GYM -> "»"
        }
        if (!back) {
          val centered = category == StudioIndustry.SALON || category == StudioIndustry.BUSINESS && design.placement == 2
          shape("industry-brand-badge", badgeX - .011f, .227f, .210f, .374f, accent,
            if (category == StudioIndustry.SOFTWARE || category == StudioIndustry.GYM) "rounded" else "card-medallion")
          if (logo.isNotBlank()) asset("front-mark", logo, badgeX + .018f, .272f, .147f, .266f)
          else text("industry-mark", displayMark, badgeX + .005f, .327f, .177f, .150f, 28f,
            true, tintedIcon, centered = true)
          if (photo.isNotBlank()) asset("portrait", photo, badgeX + .033f, .629f, .127f, .196f, StudioElementKind.IMAGE)
          text("business-name", name, x, .087f, column, .161f, 26f, true, centered = centered)
          text("category", categoryTitle, x, .252f, column, .056f, 12f, true, centered = centered)
          text("tagline", tagline, x, .314f, column, .061f, 11f, centered = centered)
          shape("industry-divider", if (centered) x + column * .39f else x, .383f,
            if (centered) column * .22f else .13f, .010f, accent)
          text("owner", owner, x, .416f, column, .105f, 22f, true, centered = centered)
          text("role", contactFields.role, x, .522f, column, .073f, 13f, centered = centered)
          val contacts = StudioContactBlock(contactFields.phone, contactFields.email,
            contactFields.website, contactFields.address).rows()
          contacts.forEachIndexed { index, (id, value) ->
            val row = .622f + index * .062f
            val offset = if (contactFields.showIcons) .054f else 0f
            val layer = when (id) { "web" -> "website"; "pin" -> "address"; else -> id }
            if (contactFields.showIcons) shape("$layer-icon", x, row + .005f, .031f, .051f, accent, "card-$id")
            text(layer, value, x + offset, row, column - offset, .060f, 11f)
          }
        } else {
          shape("service-panel", .244f, .084f, .512f, .766f, design.paper, "rounded")
          text("back-name", name, .265f, .114f, .470f, .153f, 20f, true, centered = true)
          text("back-category", categoryTitle, .268f, .268f, .464f, .056f, 12f, true, centered = true)
          text("service-action", industry.action, .268f, .332f, .464f, .070f, 14f, centered = true)
          val icons = when (category) {
            StudioIndustry.BUSINESS -> listOf("shield", "gear", "support")
            StudioIndustry.MARKETING -> listOf("speed", "web", "gear")
            StudioIndustry.SOFTWARE -> listOf("web", "gear", "shield")
            StudioIndustry.SHOP -> listOf("gear", "web", "pin")
            StudioIndustry.SALON -> listOf("sparkle", "sparkle", "sparkle")
            StudioIndustry.GYM -> listOf("speed", "shield", "support")
          }
          industry.services.forEachIndexed { index, label ->
            val itemX = .274f + index * .152f
            shape("service-$index-icon", itemX + .045f, .438f, .056f, .096f, accent, "card-${icons[index]}")
            text("service-$index", label, itemX, .551f, .143f, .074f, 11f, centered = true)
          }
          if (contactFields.website.isNotBlank()) {
            shape("website-banner", .304f, .685f, .392f, .104f, accent, "rounded")
            text("back-website", contactFields.website, .320f, .702f, .360f, .070f, 14f,
              true, tintedIcon, centered = true)
          }
          if (qr.isNotBlank()) {
            val qrX = if (edge == 0f) .816f else .066f
            layers.add(StudioElement("qr", StudioElementKind.QR, qr, x = qrX, y = .635f,
              width = .116f, height = .207f, zIndex = layers.size))
          }
        }
      } else if (!back) {
        val x = if (left) .36f else .078f
        val badgeX = if (left) .048f else .682f
        val logoX = x + .009f
        val textWidth = if (left) .554f else .542f
        shape("brand-dot", logoX, .073f, .080f, .142f, accent, "card-medallion")
        if (logo.isNotBlank()) asset("front-mark", logo, logoX + .006f, .085f, .068f, .116f)
        else shape("brand-icon", logoX + .015f, .098f, .050f, .090f, tintedIcon, "card-lock")
        text("business-name", name, x + .108f, .063f, textWidth - .108f, .140f, 18f, true)
        text("tagline", tagline, x + .108f, .207f, textWidth - .108f, .060f, 10f)
        text("owner", owner.ifBlank { name }, x, .274f, textWidth, .128f, 31f, true)
        text("role", fields?.role.orEmpty(), x, .405f, textWidth, .064f, 17f)
        shape("front-rule", x, .478f, .102f, .012f, accent)
        val contactRows = if (fields != null) listOf(
          Triple("phone", w("Phone", "فون"), fields.phone),
          Triple("website", w("Website", "ویب سائٹ"), fields.website),
          Triple("email", w("Email", "ای میل"), fields.email),
          Triple("address", w("Address", "پتہ"), fields.address)
        ).filter { it.third.isNotBlank() } else emptyList()
        if (contactRows.isNotEmpty()) contactRows.forEachIndexed { index, (id, label, value) ->
          val y = .506f + index * .088f
          val offset = if (fields?.showIcons != false) .071f else 0f
          if (fields?.showIcons != false) {
            shape("$id-disc", x, y + .005f, .044f, .079f, accent, "card-medallion")
            val icon = when (id) { "website" -> "card-web"; "address" -> "card-pin"; else -> "card-$id" }
            shape("$id-icon", x + .008f, y + .017f, .028f, .057f, tintedIcon, icon)
          }
          text("$id-label", label, x + offset, y, textWidth - offset, .044f, 8f, true)
          text(id, value, x + offset, y + .039f, textWidth - offset, .054f, 10f)

        } else {
          text("contact", contact, x, .54f, textWidth, .33f, 13f)
        }
        val badgeY = if (design.motif == "ribbon" || design.placement == 2) .230f else .214f
        shape("emblem-rim", badgeX - .013f, badgeY - .018f, .276f, .490f, 0xFFFAFAFB, "ellipse")
        shape("emblem", badgeX, badgeY, .250f, .447f, accent, "card-medallion")
        if (photo.isNotBlank()) asset("portrait", photo, badgeX + .024f, badgeY + .055f, .202f, .331f, StudioElementKind.IMAGE)
        else if (logo.isNotBlank()) asset("emblem-logo", logo, badgeX + .037f, badgeY + .066f, .176f, .314f)
        else {
          shape("emblem-icon", badgeX + .048f, badgeY + .063f, .154f, .274f, tintedIcon, "card-lock")
          text("emblem-monogram", initials, badgeX + .056f, badgeY + .338f, .138f, .081f, 13f, true, tintedIcon, centered = true)
        }
      } else {
        if (design.motif != "frame") {
          shape("back-center", .253f, .040f, .494f, .807f, design.paper, "rounded")
        }
        shape("back-crest", .447f, .073f, .106f, .188f, accent, "card-medallion")
        if (logo.isNotBlank()) asset("back-logo", logo, .460f, .095f, .080f, .144f)
        else shape("back-icon", .465f, .103f, .070f, .128f, tintedIcon, "card-lock")
        text("back-name", name, .241f, .264f, .518f, .140f, 19f, true, centered = true)
        text("back-tagline", tagline, .257f, .407f, .486f, .060f, 10f, centered = true)
        val services = listOf("shield" to w("Secure", "محفوظ"), "gear" to w("Reliable", "قابلِ بھروسا"),
          "speed" to w("Fast", "تیز"), "support" to w("Support", "سپورٹ"))
        services.forEachIndexed { index, (icon, label) ->
          val x = .270f + index * .116f
          if (index > 0) shape("service-divider-$index", x - .005f, .473f, .004f, .156f, decorativeInk)
          shape("service-$icon-icon", x + .028f, .467f, .054f, .097f, accent, "card-$icon")
          text("service-$icon", label, x, .570f, .110f, .074f, 11f, centered = true)
        }
        val website = fields?.website.orEmpty()
        if (website.isNotBlank()) {
          shape("website-banner", .294f, .692f, .412f, .111f, accent, "rounded")
          shape("back-web-icon", .316f, .711f, .040f, .073f, tintedIcon, "card-web")
          text("back-website", website, .367f, .710f, .306f, .074f, 15f, true, tintedIcon, centered = true)
        } else if (contact.isNotBlank()) {
          text("contact", contact, .27f, .670f, .46f, .18f, 10f, centered = true)
        }
        text("back-address", fields?.address.orEmpty(), .278f, .803f, .444f, .056f, 9f, centered = true)
        if (qr.isNotBlank()) {
          val qrX = if (edge == 0f) .810f else .065f
          layers.add(StudioElement("qr", StudioElementKind.QR, qr, x = qrX, y = .646f, width = .125f, height = .222f, zIndex = layers.size))
        }
      }
      StudioLayoutPage(StudioCanvasDocument(StudioCanvasKind.BUSINESS_CARD, side, 1600, 900, design.paper,
        layers.map(StudioElement::normalized)), accent = accent.toInt())
    }
  }
}
