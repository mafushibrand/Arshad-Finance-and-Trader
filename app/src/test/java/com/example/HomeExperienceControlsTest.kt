package com.example

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HomeExperienceControlsTest {
  @Test fun sliderOfferAndDemoControlsAreConnected() {
    val slider = File("src/main/java/com/example/ui/components/HomePromoBannerSlider.kt").readText()
    val nav = File("src/main/java/com/example/ui/components/BottomNavBar.kt").readText()
    val manager = File("src/main/java/com/example/ui/screens/HomeSliderManagerScreen.kt").readText()
    val settings = File("src/main/java/com/example/ui/screens/SettingsScreen.kt").readText()
    val home = File("src/main/java/com/example/ui/screens/BusinessHomeScreen.kt").readText()
    assertTrue(slider.contains("HomeExperiencePrefs.SLIDER_ENABLED"))
    assertTrue(slider.contains("isSale"))
    assertTrue(nav.contains("nav_home_sliders"))
    assertTrue(manager.contains("HomeExperiencePrefs.SLIDER_ENABLED"))
    assertTrue(manager.contains("HomeExperiencePrefs.DEMO_ENABLED"))
    assertFalse(settings.contains("Home Slider & Demo Controls"))
    assertTrue(home.contains("demoProductsEnabled"))
  }

  @Test fun servicesIsAvailableInsideCatalogAndNotAsBottomTab() {
    val nav = File("src/main/java/com/example/ui/components/BottomNavBar.kt").readText()
    assertTrue(nav.contains("MenuDestination(\"Services\""))
    assertFalse(nav.contains("nav_tab_services_direct"))
  }
}
