package com.example.ui.screens

/** Every icon shares the same baseline zone with its value in preview and export. */
internal fun studioContactLayers(
  contacts: StudioContactBlock, left: Float, top: Float, width: Float, rowHeight: Float,
  iconWidth: Float, fontSize: Float, textColor: Long, iconColor: Long, icons: Boolean,
  urdu: Boolean, prefix: String = ""
): List<StudioElement> {
  val rowIconWidth = if (icons) iconWidth.coerceAtMost(width * .15f) else 0f
  val gap = if (icons) iconWidth * .40f else 0f
  val valueWidth = width - rowIconWidth - gap
  val anchor = if (urdu) StudioTextAnchor.RIGHT else StudioTextAnchor.LEFT
  return buildList {
    contacts.rows().forEachIndexed { index, (glyph, value) ->
      val rowTop = top + index * rowHeight
      val layerId = prefix + when {
        prefix == "issuer-" -> glyph
        glyph == "web" -> "website"
        glyph == "pin" -> "address"
        else -> glyph
      }
      if (icons) add(StudioElement("$layerId-icon", StudioElementKind.SHAPE, "card-$glyph",
        x = if (urdu) left + width - rowIconWidth else left, y = rowTop + rowHeight * .14f,
        width = rowIconWidth, height = rowHeight * .68f, color = iconColor))
      add(StudioElement(layerId, StudioElementKind.CONTACT, value.trim(),
        x = if (urdu) left else left + rowIconWidth + gap, y = rowTop, width = valueWidth,
        height = rowHeight * .96f, fontSize = fontSize, color = textColor,
        textAnchor = anchor, contactValue = true))
    }
  }
}
