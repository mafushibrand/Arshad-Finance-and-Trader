package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.data.model.AppMode
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.example.ui.components.HomePromoBannerSlider
import com.example.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomePromoBannerTest {
  @get:Rule val compose = createComposeRule()

  @Test fun businessHomeShowsSwipeablePromoSlider() {
    compose.setContent {
      MyApplicationTheme {
        HomePromoBannerSlider(AppMode.BUSINESS_RETAIL, false, {}, {}, {}, {})
      }
    }
    compose.onNodeWithTag("home_promo_banner_slider").assertIsDisplayed()
    compose.onNodeWithTag("home_promo_banner_0").assertIsDisplayed()
    compose.onNodeWithText("Sell smarter, every day").assertIsDisplayed()
  }

  @Test fun personalModeShowsPersonalFinancePromos() {
    compose.setContent {
      MyApplicationTheme {
        HomePromoBannerSlider(AppMode.PERSONAL_KHATA, true, {}, {}, {}, {})
      }
    }
    compose.onNodeWithTag("home_promo_banner_slider").assertIsDisplayed()
    compose.onNodeWithText("اپنے پیسوں کا حساب").assertIsDisplayed()
  }
}
