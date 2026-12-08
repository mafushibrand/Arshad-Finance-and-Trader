from pathlib import Path
import sys

root=Path(sys.argv[1])
test=root/"app/src/test/java/com/example/BusinessStudioVisualQaTest.kt"
test.parent.mkdir(parents=True,exist_ok=True)
test.write_text("""package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.AppLanguage
import com.example.ui.FinanceUiState
import com.example.ui.screens.BusinessCardMakerScreen
import com.example.ui.screens.BusinessDocumentStudioScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.BusinessProfile
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers=RobolectricDeviceQualifiers.Pixel8,sdk=[35])
class BusinessStudioVisualQaTest {
  @get:Rule val compose=createComposeRule()

  private fun state(language:AppLanguage)=FinanceUiState(
    appLanguage=language,
    businessProfile=BusinessProfile(
      businessName="Arshad Traders",
      ownerName="Arshad",
      phone="0300 1234567",
      address="Main Market, Lahore",
      tagline="Quality • Trust • Value"
    )
  )

  private fun capture(name:String) {
    File("build/design-previews").mkdirs()
    compose.waitForIdle()
    compose.onRoot().captureRoboImage(filePath="build/design-previews/$name.png")
  }

  @Test fun businessCardMakerEnglishShowsFrontBackAndQr() {
    compose.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BusinessCardMakerScreen(state(AppLanguage.ENGLISH),onBack={})
      }
    }}
    compose.onNodeWithText("Business Card Maker").assertExists()
    compose.onNodeWithText("FRONT").assertExists()
    compose.onNodeWithText("BACK").assertExists()
    compose.onNodeWithText("Generate two-sided PDF").assertExists()
    capture("business-card-maker-en")
  }

  @Test fun businessCardMakerUrduRendersInRtl() {
    compose.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BusinessCardMakerScreen(state(AppLanguage.URDU),onBack={})
      }
    }}
    compose.onNodeWithText("بزنس کارڈ میکر").assertExists()
    compose.onNodeWithText("FRONT").assertExists()
    compose.onNodeWithText("BACK").assertExists()
    capture("business-card-maker-ur")
  }

  private fun generateQuotationPreview(language:AppLanguage) {
    val urdu=language==AppLanguage.URDU
    compose.setContent { MyApplicationTheme {
      CompositionLocalProvider(LocalLayoutDirection provides if(urdu)LayoutDirection.Rtl else LayoutDirection.Ltr) {
        BusinessDocumentStudioScreen(state(language),onBack={})
      }
    }}
    val promptLabel=if(urdu)"اپنا مطلوبہ ڈیزائن بیان کریں" else "Describe the design you want"
    val generate=if(urdu)"ڈیزائن بنائیں اور نمونہ دیکھیں" else "Generate design and show preview"
    val preview=if(urdu)"ڈیزائن کا پیش نظارہ" else "Design preview"
    compose.onNodeWithText(promptLabel).performTextInput("Luxury gold quotation for construction company")
    compose.onNodeWithText(generate).performClick()
    compose.waitForIdle()
    compose.onNodeWithText(preview).assertExists()
    compose.onNodeWithText(if(urdu)"کوٹیشن" else "QUOTATION").assertExists()
    capture(if(urdu)"document-studio-quotation-ur" else "document-studio-quotation-en")
  }

  @Test fun promptActionProducesVisibleEnglishQuotationPreview() =
    generateQuotationPreview(AppLanguage.ENGLISH)

  @Test fun promptActionProducesVisibleUrduQuotationPreview() =
    generateQuotationPreview(AppLanguage.URDU)
}
""",encoding="utf-8")
print("Added Robolectric Compose screenshot/interaction QA for Business Card Maker front/back and prompt-generated Invoice Studio quotation preview in English and Urdu.")
