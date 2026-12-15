package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class StudioTemplate(val layout: String, val palette: String, val title: String, val urduTitle: String)

internal val studioTemplates = listOf(
  StudioTemplate("editorial", "emerald", "Editorial", "ایڈیٹوریل"),
  StudioTemplate("frame", "midnight", "Gold Frame", "سنہری فریم"),
  StudioTemplate("blocks", "royal", "Color Blocks", "رنگین بلاکس"),
  StudioTemplate("signature", "sunset", "Signature", "سگنیچر"),
  StudioTemplate("minimal", "minimal", "Ivory Minimal", "آئیوری سادہ"),
  StudioTemplate("bold", "rose", "Bold Header", "نمایاں سرخی"),
  StudioTemplate("split", "royal", "Left Panel", "بایاں پینل"),
  StudioTemplate("right", "emerald", "Right Panel", "دایاں پینل"),
  StudioTemplate("luxury", "midnight", "Midnight", "مڈنائٹ")
)

internal fun studioTemplateSample(kind: StudioCanvasKind, template: StudioTemplate, urdu: Boolean): StudioLayoutPage {
  fun label(en: String, ur: String) = if (urdu) ur else en
  val theme = StudioThemes.get(template.palette)
  val brand = StudioCardSample.documentName
  if (kind == StudioCanvasKind.BUSINESS_CARD) {
    return studioCardSamplePages(template, urdu).first()
  }
  val lines = listOf(StudioLine(label("Design consultation", "ڈیزائن مشاورت"), "1", "5000"),
    StudioLine(label("Project preparation", "پروجیکٹ کی تیاری"), "2", "1200"))
  return StudioLayouts.document(StudioDocumentContent(kind, brand, StudioCardSample.email, "",
    "AF-001", "15 Dec 2026", label("River Studio", "ریور اسٹوڈیو"), lines,
    StudioDocumentMath.calculate(lines, 0.0, 0.0), 0.0, 7400.0,
    if (kind == StudioCanvasKind.QUOTATION) label("Valid for 15 days", "پندرہ دن کے لیے مؤثر") else "",
    if (kind == StudioCanvasKind.LETTERHEAD) label(
      "Thank you for discussing your project with us. We look forward to working together.",
      "اپنے منصوبے پر بات کرنے کا شکریہ۔ ہم آپ کے ساتھ کام کرنے کے منتظر ہیں۔"
    ) else "", "", "Rs", urdu), theme, template.layout).first()
}

internal fun studioCardSamplePages(template: StudioTemplate, urdu: Boolean): List<StudioLayoutPage> =
  StudioLayouts.cards(StudioCardSample.name, StudioCardSample.owner,
    listOf(StudioCardSample.phone, StudioCardSample.email, StudioCardSample.website, StudioCardSample.address).joinToString("\n"),
    StudioCardSample.tagline, "", "", StudioQrPayload.create(StudioCardSample.name, StudioCardSample.owner, StudioCardSample.phone,
      StudioCardSample.address, StudioCardSample.email, StudioCardSample.website),
    StudioThemes.get(template.palette).copy(id = "card-preset"), template.layout, urdu, StudioCardSample.fields)

@Composable
internal fun StudioTemplateGallery(
  kind: StudioCanvasKind, layout: String, urdu: Boolean, enabled: Boolean, select: (StudioTemplate) -> Unit
) {
  val context = LocalContext.current
  val card = kind == StudioCanvasKind.BUSINESS_CARD
  val templates = if (card) StudioVisitingCards.templates + studioTemplates else studioTemplates
  templates.chunked(2).forEach { row ->
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      row.forEach { template ->
        val preview by produceState(emptyList<Bitmap>(), template, kind, urdu) {
          value = withContext(Dispatchers.Default) {
            val pages = if (card) studioCardSamplePages(template, urdu) else listOf(studioTemplateSample(kind, template, urdu))
            pages.map { StudioLayoutDrawing.draw(context, it, urdu, maxSide = 300) }
          }
        }
        val shape = RoundedCornerShape(12.dp)
        val selected = layout == template.layout
        Surface(
          Modifier.weight(1f).clip(shape)
            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = { select(template) })
            .testTag("studio_template_${template.layout}"),
          color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
        ) {
          Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(if (card) 2 else 1) { side ->
              Box(Modifier.fillMaxWidth().height(if (card) 73.dp else 122.dp), contentAlignment = Alignment.Center) {
                preview.getOrNull(side)?.let {
                  val description = if (!card) null else if (side == 0) {
                    if (urdu) "سامنے" else "Front"
                  } else if (urdu) "پیچھے" else "Back"
                  Image(it.asImageBitmap(), description, Modifier.fillMaxSize())
                }
              }
            }
            Text(if (urdu) template.urduTitle else template.title, style = MaterialTheme.typography.labelLarge)
          }
        }
      }
      if (row.size == 1) Spacer(Modifier.weight(1f))
    }
  }
}
