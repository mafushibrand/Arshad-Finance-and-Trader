package com.example.ui.screens

internal enum class StudioIndustry(val title: String, val urdu: String) {
  BUSINESS("Business", "کاروبار"), MARKETING("Digital Marketing", "ڈیجیٹل مارکیٹنگ"),
  SOFTWARE("Software House", "سافٹ ویئر ہاؤس"), SHOP("Shop", "دکان"),
  SALON("Salon", "سیلون"), GYM("Gym", "جم")
}

internal data class StudioIndustrySample(
  val industry: StudioIndustry, val role: String,
  val tagline: String, val action: String, val services: List<String>
) {
  val fields get() = StudioCardSample.fields.copy(role = role)
}

internal val studioIndustrySamples = linkedMapOf(
  "advisory-line" to StudioIndustrySample(StudioIndustry.BUSINESS, "Business Consultant",
    "Planning for growing businesses", "Book a consultation", listOf("Strategy", "Finance", "Planning")),
  "executive-seal" to StudioIndustrySample(StudioIndustry.BUSINESS, "Managing Partner",
    "Business and trade advisory", "Schedule a meeting", listOf("Trade", "Operations", "Advisory")),
  "growth-signal" to StudioIndustrySample(StudioIndustry.MARKETING, "Growth Strategist",
    "Campaigns with measurable results", "Request a campaign audit", listOf("Paid Media", "SEO", "Analytics")),
  "campaign-cut" to StudioIndustrySample(StudioIndustry.MARKETING, "Creative Lead",
    "Content, campaigns and communities", "Plan your next campaign", listOf("Social", "Content", "Branding")),
  "code-terminal" to StudioIndustrySample(StudioIndustry.SOFTWARE, "Software Engineer",
    "Custom software and integrations", "Discuss your project", listOf("Web Apps", "APIs", "Cloud")),
  "product-grid" to StudioIndustrySample(StudioIndustry.SOFTWARE, "Product Director",
    "Digital products for modern teams", "Request a product demo", listOf("UI Design", "Mobile", "QA")),
  "market-counter" to StudioIndustrySample(StudioIndustry.SHOP, "Store Manager",
    "Groceries and everyday essentials", "Order for collection", listOf("Groceries", "Household", "Pickup")),
  "retail-stripe" to StudioIndustrySample(StudioIndustry.SHOP, "Shop Owner",
    "Gifts and everyday finds", "Ask about availability", listOf("Gifts", "Accessories", "Delivery")),
  "salon-appointment" to StudioIndustrySample(StudioIndustry.SALON, "Senior Stylist",
    "Hair, beauty and bridal styling", "Book an appointment", listOf("Hair", "Makeup", "Bridal")),
  "salon-monogram" to StudioIndustrySample(StudioIndustry.SALON, "Beauty Specialist",
    "Personal care by appointment", "Reserve your session", listOf("Skin", "Nails", "Styling")),
  "training-track" to StudioIndustrySample(StudioIndustry.GYM, "Personal Trainer",
    "Strength training and coaching", "Book a trial session", listOf("Strength", "Cardio", "Coaching")),
  "fitness-score" to StudioIndustrySample(StudioIndustry.GYM, "Fitness Coach",
    "Group classes and one-to-one training", "Ask about memberships", listOf("Classes", "Mobility", "Fitness"))
)

private data class UrduMarketingCopy(val role: String, val tagline: String, val action: String, val services: List<String>)

private val urduMarketingCopy = mapOf(
  "advisory-line" to UrduMarketingCopy("کاروباری مشیر", "بڑھتے کاروباروں کی منصوبہ بندی", "مشاورت بک کریں", listOf("حکمت عملی", "مالیات", "منصوبہ بندی")),
  "executive-seal" to UrduMarketingCopy("منتظم شراکت دار", "کاروباری اور تجارتی مشاورت", "ملاقات طے کریں", listOf("تجارت", "انتظام", "مشاورت")),
  "growth-signal" to UrduMarketingCopy("ترقی کے ماہر", "قابلِ پیمائش نتائج والی مہمات", "مہم کا جائزہ کروائیں", listOf("اشتہارات", "سرچ", "تجزیہ")),
  "campaign-cut" to UrduMarketingCopy("تخلیقی سربراہ", "مواد، مہمات اور کمیونٹی", "اگلی مہم کی منصوبہ بندی کریں", listOf("سوشل", "مواد", "برانڈنگ")),
  "code-terminal" to UrduMarketingCopy("سافٹ ویئر انجینئر", "ضرورت کے مطابق سافٹ ویئر", "اپنے منصوبے پر بات کریں", listOf("ویب ایپس", "اے پی آئی", "کلاؤڈ")),
  "product-grid" to UrduMarketingCopy("پروڈکٹ ڈائریکٹر", "جدید ٹیموں کے لیے ڈیجیٹل مصنوعات", "ڈیمو کی درخواست کریں", listOf("ڈیزائن", "موبائل", "جانچ")),
  "market-counter" to UrduMarketingCopy("اسٹور مینیجر", "راشن اور روزمرہ ضروریات", "آرڈر دے کر وصول کریں", listOf("راشن", "گھریلو سامان", "وصولی")),
  "retail-stripe" to UrduMarketingCopy("دکان کے مالک", "تحائف اور روزمرہ اشیا", "دستیابی معلوم کریں", listOf("تحائف", "لوازمات", "ترسیل")),
  "salon-appointment" to UrduMarketingCopy("سینئر اسٹائلسٹ", "بال، میک اپ اور دلہن کی تیاری", "اپائنٹمنٹ بک کریں", listOf("بال", "میک اپ", "دلہن")),
  "salon-monogram" to UrduMarketingCopy("آرائش کے ماہر", "وقت لے کر ذاتی نگہداشت", "اپنا سیشن بک کریں", listOf("جلد", "ناخن", "اسٹائلنگ")),
  "training-track" to UrduMarketingCopy("ذاتی ٹرینر", "طاقت کی ورزش اور تربیت", "آزمائشی سیشن بک کریں", listOf("طاقت", "کارڈیو", "تربیت")),
  "fitness-score" to UrduMarketingCopy("فٹنس کوچ", "گروپ کلاسیں اور انفرادی تربیت", "رکنیت کی تفصیل پوچھیں", listOf("کلاسیں", "حرکت", "فٹنس"))
)

internal fun studioIndustrySample(layout: String, urdu: Boolean): StudioIndustrySample? {
  val sample = studioIndustrySamples[layout] ?: return null
  val copy = urduMarketingCopy[layout].takeIf { urdu } ?: return sample
  return sample.copy(role = copy.role, tagline = copy.tagline, action = copy.action, services = copy.services)
}

internal fun labelSample(text: String, urdu: Boolean): String = when (text) {
  StudioCardSample.role, "مارکیٹنگ ایگزیکٹو" -> if (urdu) "مارکیٹنگ ایگزیکٹو" else StudioCardSample.role
  StudioCardSample.tagline, "کاروبار اور تجارت کے لیے ڈیجیٹل سہولیات" ->
    if (urdu) "کاروبار اور تجارت کے لیے ڈیجیٹل سہولیات" else StudioCardSample.tagline
  else -> text
}
