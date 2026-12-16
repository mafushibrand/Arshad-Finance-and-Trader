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
