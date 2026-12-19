package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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

internal fun studioDocumentTemplates(kind: StudioCanvasKind): List<StudioTemplate> = when (kind) {
  StudioCanvasKind.INVOICE -> listOf(StudioTemplate("invoice-account", "royal", "Account Statement", "اکاؤنٹ رسید"))
  StudioCanvasKind.QUOTATION -> listOf(StudioTemplate("quotation-offer", "royal", "Project Estimate", "منصوبے کا تخمینہ"))
  StudioCanvasKind.BILL -> listOf(StudioTemplate("bill-counter", "emerald", "Counter Bill", "کاؤنٹر بل"))
  StudioCanvasKind.LETTERHEAD -> listOf(
    StudioTemplate("letter-stationery", "midnight", "Formal Stationery", "رسمی لیٹر ہیڈ"),
    StudioTemplate("letter-watermark", "midnight", "Watermark Letterhead", "واٹرمارک لیٹر ہیڈ"),
    StudioTemplate("letter-blue-footer", "royal", "Blue Footer Letterhead", "نیلے فوٹر والا لیٹر ہیڈ")
  )
  StudioCanvasKind.BUSINESS_CARD -> emptyList()
} + studioTemplates

internal fun studioTemplateSample(kind: StudioCanvasKind, template: StudioTemplate, urdu: Boolean): StudioLayoutPage {
  fun label(en: String, ur: String) = if (urdu) ur else en
  val theme = StudioThemes.get(template.palette)
  val brand = StudioCardSample.name
  if (kind == StudioCanvasKind.BUSINESS_CARD) {
    return studioCardSamplePages(template, urdu).first()
  }
  val lines = when (kind) {
    StudioCanvasKind.INVOICE -> listOf(StudioLine(label("Monthly support", "ماہانہ معاونت"), "1", "5000"),
      StudioLine(label("Service visit", "سروس وزٹ"), "2", "1200"))
    StudioCanvasKind.QUOTATION -> listOf(StudioLine(label("Campaign audit", "مہم کا جائزہ"), "1", "8000"),
      StudioLine(label("Launch creatives", "اشتہاری ڈیزائن"), "4", "2500"))
    StudioCanvasKind.BILL -> listOf(StudioLine(label("Notebook", "نوٹ بک"), "3", "450"),
      StudioLine(label("Packaging", "پیکنگ"), "1", "250"))
    else -> emptyList()
  }
  val totals = StudioDocumentMath.calculate(lines, 0.0, 0.0)
  val details = when (kind) {
    StudioCanvasKind.QUOTATION -> label("Valid for 15 days", "پندرہ دن کے لیے مؤثر")
    StudioCanvasKind.BILL -> label("Payment received", "ادائیگی وصول ہوگئی")
    else -> ""
  }
  val body = when (kind) {
    StudioCanvasKind.LETTERHEAD -> if (template.layout == "letter-blue-footer") label(
      "To whom it may concern,\n\nThis letter confirms that Ahmed worked with our shop solutions team as a Support Specialist. He helped customers with onboarding and day-to-day support.\n\nWe wish him success in his next role.\n\nBest regards,\nArshad",
      "متعلقہ فرد کے نام،\n\nاس خط سے تصدیق کی جاتی ہے کہ احمد نے ہماری ٹیم میں معاونت کے ماہر کے طور پر کام کیا۔ انہوں نے نئے صارفین اور روزمرہ معاونت میں مدد کی۔\n\nہم ان کی آئندہ کامیابی کے لیے نیک خواہشات رکھتے ہیں۔\n\nنیک تمناؤں کے ساتھ،\nارشد"
    ) else label("Dear team,\n\nThis letter confirms our meeting for the upcoming supplier review. Please bring your updated proposal.",
      "محترم ٹیم،\n\nآنے والے سپلائر جائزے کی ملاقات کی تصدیق کی جاتی ہے۔ براہِ کرم تازہ تجویز ساتھ لائیں۔")
    StudioCanvasKind.QUOTATION -> label("Scope and schedule subject to written approval.", "کام اور شیڈول تحریری منظوری سے مشروط ہیں۔")
    else -> ""
  }
  val paid = if (kind == StudioCanvasKind.BILL) totals.grandTotal else 0.0
  return StudioLayouts.document(StudioDocumentContent(kind, brand, StudioCardSample.email, "",
    "AF-001", "16 Dec 2026", label("River Studio", "ریور اسٹوڈیو"), lines, totals, paid,
    totals.grandTotal - paid, details, body, if (template.layout == "letter-blue-footer") "${StudioCardSample.address}   •   ${StudioCardSample.phone}"
    else StudioCardSample.address, "Rs", urdu,
    StudioContactBlock(StudioCardSample.phone, StudioCardSample.email, StudioCardSample.website, StudioCardSample.address),
    subject = when {
      template.layout == "letter-blue-footer" -> label("Experience Letter", "تجربے کا سرٹیفکیٹ")
      kind == StudioCanvasKind.LETTERHEAD -> label("Supplier Review", "سپلائر کا جائزہ")
      else -> ""
    }), theme, template.layout).first()
}

internal fun studioCardSamplePages(template: StudioTemplate, urdu: Boolean): List<StudioLayoutPage> {
  val sample = studioIndustrySample(template.layout, urdu)
  val name = StudioCardSample.name
  val owner = StudioCardSample.owner
  val tagline = sample?.tagline ?: labelSample(StudioCardSample.tagline, urdu)
  val fields = sample?.fields ?: StudioCardSample.fields.copy(role = labelSample(StudioCardSample.role, urdu))
  val contact = listOf(fields.phone, fields.email, fields.website, fields.address).joinToString("\n")
  return StudioLayouts.cards(name, owner, contact, tagline, "", "",
    StudioQrPayload.create(name, owner, fields.phone, fields.address, fields.email, fields.website),
    StudioThemes.get(template.palette).copy(id = "card-preset"), template.layout, urdu, fields)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioTemplateGallery(
  kind: StudioCanvasKind, layout: String, urdu: Boolean, enabled: Boolean, select: (StudioTemplate) -> Unit
) {
  val context = LocalContext.current
  val card = kind == StudioCanvasKind.BUSINESS_CARD
  var industryName by rememberSaveable { mutableStateOf("") }
  val industry = StudioIndustry.entries.firstOrNull { it.name == industryName }
  if (card) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    FilterChip(industryName.isEmpty(), { industryName = "" }, { Text(if (urdu) "تمام" else "All") })
    StudioIndustry.entries.forEach { category ->
      FilterChip(industry == category, { industryName = category.name },
        { Text(if (urdu) category.urdu else category.title) })
    }
  }
  val templates = if (!card) studioDocumentTemplates(kind)
    else if (industry == null) StudioVisitingCards.templates.filter { it.layout in studioIndustrySamples } +
      StudioVisitingCards.templates.filterNot { it.layout in studioIndustrySamples } + studioTemplates
    else StudioVisitingCards.templates.filter { studioIndustrySamples[it.layout]?.industry == industry }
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
