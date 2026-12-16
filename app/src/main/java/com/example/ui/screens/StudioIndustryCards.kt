package com.example.ui.screens

internal enum class StudioIndustry(val title: String, val urdu: String) {
  BUSINESS("Business", "کاروبار"), MARKETING("Digital Marketing", "ڈیجیٹل مارکیٹنگ"),
  SOFTWARE("Software House", "سافٹ ویئر ہاؤس"), SHOP("Shop", "دکان"),
  SALON("Salon", "سیلون"), GYM("Gym", "جم")
}

internal data class StudioIndustrySample(
  val industry: StudioIndustry, val business: String, val person: String, val role: String,
  val domain: String, val tagline: String, val action: String, val services: List<String>
) {
  val fields get() = StudioCardFields("+92 300 0000000", "www.$domain.example", "hello@$domain.example",
    "123 Sample Avenue, Lahore", role)
}

internal val studioIndustrySamples = linkedMapOf(
  "advisory-line" to StudioIndustrySample(StudioIndustry.BUSINESS, "Cedar Advisory", "Sara Khan", "Business Consultant",
    "cedar-advisory", "Planning for growing businesses", "Book a consultation", listOf("Strategy", "Finance", "Planning")),
  "executive-seal" to StudioIndustrySample(StudioIndustry.BUSINESS, "Summit Partners", "Bilal Ahmed", "Managing Partner",
    "summit-partners", "Business and trade advisory", "Schedule a meeting", listOf("Trade", "Operations", "Advisory")),
  "growth-signal" to StudioIndustrySample(StudioIndustry.MARKETING, "Reach District", "Amina Noor", "Growth Strategist",
    "reach-district", "Campaigns with measurable results", "Request a campaign audit", listOf("Paid Media", "SEO", "Analytics")),
  "campaign-cut" to StudioIndustrySample(StudioIndustry.MARKETING, "Brightline Social", "Omar Sheikh", "Creative Lead",
    "brightline-social", "Content, campaigns and communities", "Plan your next campaign", listOf("Social", "Content", "Branding")),
  "code-terminal" to StudioIndustrySample(StudioIndustry.SOFTWARE, "Stackworks", "Hassan Ali", "Software Engineer",
    "stackworks", "Custom software and integrations", "Discuss your project", listOf("Web Apps", "APIs", "Cloud")),
  "product-grid" to StudioIndustrySample(StudioIndustry.SOFTWARE, "Pixel Foundry", "Nadia Shah", "Product Director",
    "pixel-foundry", "Digital products for modern teams", "Request a product demo", listOf("UI Design", "Mobile", "QA")),
  "market-counter" to StudioIndustrySample(StudioIndustry.SHOP, "Corner Market", "Usman Raza", "Store Manager",
    "corner-market", "Groceries and everyday essentials", "Order for collection", listOf("Groceries", "Household", "Pickup")),
  "retail-stripe" to StudioIndustrySample(StudioIndustry.SHOP, "North Street Goods", "Fariha Aslam", "Shop Owner",
    "north-street", "Gifts and everyday finds", "Ask about availability", listOf("Gifts", "Accessories", "Delivery")),
  "salon-appointment" to StudioIndustrySample(StudioIndustry.SALON, "Bloom Salon", "Mariam Zahid", "Senior Stylist",
    "bloom-salon", "Hair, beauty and bridal styling", "Book an appointment", listOf("Hair", "Makeup", "Bridal")),
  "salon-monogram" to StudioIndustrySample(StudioIndustry.SALON, "Velvet Studio", "Zoya Malik", "Beauty Specialist",
    "velvet-studio", "Personal care by appointment", "Reserve your session", listOf("Skin", "Nails", "Styling")),
  "training-track" to StudioIndustrySample(StudioIndustry.GYM, "Peak Strength", "Ali Hamza", "Personal Trainer",
    "peak-strength", "Strength training and coaching", "Book a trial session", listOf("Strength", "Cardio", "Coaching")),
  "fitness-score" to StudioIndustrySample(StudioIndustry.GYM, "Momentum Fitness", "Rida Asif", "Fitness Coach",
    "momentum-fit", "Group classes and one-to-one training", "Ask about memberships", listOf("Classes", "Mobility", "Fitness"))
)
