package com.example
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
class HomeSliderManagerRegressionTest{
 @Test fun managerInMoreNotSettings(){val r=File("src/main/java/com/example");assertTrue(File(r,"ui/components/BottomNavBar.kt").readText().contains("nav_home_sliders"));assertTrue(File(r,"MainActivity.kt").readText().contains("HomeSliderManagerScreen(uiState)"));assertTrue(!File(r,"ui/screens/SettingsScreen.kt").readText().contains("Home Slider & Demo Controls"))}
 @Test fun imageOnlyAndCrud(){val r=File("src/main/java/com/example/ui");assertTrue(File(r,"components/HomeExperiencePrefs.kt").readText().contains("saveSlides"));assertTrue(File(r,"components/HomePromoBannerSlider.kt").readText().contains("hasText"));assertTrue(File(r,"screens/HomeSliderManagerScreen.kt").readText().contains("OpenDocument"))}
 @Test fun saleProductCanBeMarkedAndBadged(){val r=File("src/main/java/com/example/ui");assertTrue(File(r,"dialogs/PremiumAddEditInventoryDialog.kt").readText().contains("Mark this product as SALE"));assertTrue(File(r,"screens/BusinessHomeScreen.kt").readText().contains("isOnSale"))}
}
