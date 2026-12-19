package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.*
import com.example.ui.FinanceUiState
import com.example.ui.dialogs.SubscriptionDialog
import com.example.ui.dialogs.InvoiceDetailDialog
import com.example.ui.screens.PersonalKhataScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.BusinessProfile
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers=RobolectricDeviceQualifiers.Pixel8,sdk=[35])
class AccessDesignTest {
 @get:Rule val compose=createComposeRule()
  @org.junit.Before
  fun keepTourStillForScreenshotTests() {
    val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val prefs = com.example.ui.components.HomeExperiencePrefs
    prefs.put(app, prefs.TOUR_AUTOPLAY, false)
  }

 private fun screen(personal:Boolean,urdu:Boolean) {
   val language=if(urdu)AppLanguage.URDU else AppLanguage.ENGLISH
   compose.setContent {MyApplicationTheme {CompositionLocalProvider(LocalLayoutDirection provides if(urdu)LayoutDirection.Rtl else LayoutDirection.Ltr) {
     if(personal)PersonalKhataScreen(FinanceUiState(appLanguage=language,appMode=AppMode.PERSONAL_KHATA),{},{},{},{_,_,_,_,_->},{_,_,_,_,_,_,_->})
     else SubscriptionDialog(SubscriptionState(deviceId="Phone-ID"),language,{}, {_,_->})
   }}}
   compose.waitForIdle()
   if(personal){compose.onNodeWithText("Products").assertDoesNotExist();compose.onNodeWithText("Services").assertDoesNotExist();compose.onNodeWithText("POS").assertDoesNotExist();compose.onNodeWithTag("personal_add_contact").assertExists()}
   val dir=File("build/design-previews").apply{mkdirs()}
   compose.onRoot().captureRoboImage(filePath=File(dir,"${if(personal)"personal-free" else "subscription-pricing"}-${if(urdu)"URDU" else "ENGLISH"}.png").absolutePath)
 }
 @Test fun personalEnglish()=screen(true,false)
 @Test fun personalUrdu()=screen(true,true)
 @Test fun pricingEnglish()=screen(false,false)
 @Test fun pricingUrdu()=screen(false,true)
 @Test fun welcomeOffersAccountActionsAndLeadsToSingleRegistrationForm() {
   compose.setContent { MyApplicationTheme {
     com.example.ui.screens.LoginScreen(UserAccount(), AppLanguage.ENGLISH, {}, { _, _, _, _ -> },
       onCreateWorkspace = { _, _, _ -> true })
   } }
   compose.onNodeWithTag("welcome_sign_in").assertExists()
   compose.onNodeWithTag("welcome_recovery").performScrollTo().performClick()
   compose.onNodeWithText("Back to account").performScrollTo().performClick()
   compose.onNodeWithTag("welcome_sign_up").performScrollTo().performClick()
   compose.onNodeWithTag("feature_tour_screen").assertExists()
   compose.onNodeWithText("Continue to registration").performScrollTo().performClick()
   compose.onNodeWithTag("registration_modes").assertExists()
   compose.onNodeWithText("Create workspace").assertExists()
 }
 @Test fun newAccountOffersSignUpBeforeProfileSettings() {
   var signupOpened = false
   compose.setContent { MyApplicationTheme {
     com.example.ui.dialogs.AuthDialog(UserAccount(), AppLanguage.ENGLISH,
       onDismiss = {}, onContinue = { error("A new account cannot sign in") },
       onSignUp = { signupOpened = true }, onProfile = { error("Profile settings require sign-in") },
       onSignOut = {})
   } }
   compose.onNodeWithTag("auth_sign_up_btn").assertIsDisplayed().performClick()
   compose.onNodeWithText("Profile settings").assertDoesNotExist()
   Assert.assertTrue(signupOpened)
 }

 @Test fun registeredAccountOffersLocalSignInAndRecovery() {
   compose.setContent { MyApplicationTheme {
     com.example.ui.dialogs.AuthDialog(UserAccount(identityLocked = true), AppLanguage.ENGLISH,
       onDismiss = {}, onContinue = { error("Device verification was not requested") },
       onSignUp = { error("Existing identity must not be replaced") }, onProfile = {}, onSignOut = {})
   } }
   compose.onNodeWithTag("auth_login_btn").assertIsDisplayed()
   compose.onNodeWithTag("auth_sign_up_btn").assertDoesNotExist()
   compose.onNodeWithText("Forgot password?").performClick()
   compose.onNodeWithText("This workspace uses your phone’s screen lock", substring = true).assertIsDisplayed()
 }

 @Test fun appearanceCanSwitchLanguageWithoutResettingTheme() {
   var languageChanges = 0
   compose.setContent { MyApplicationTheme {
     com.example.ui.screens.ThemeSettingsScreen(FinanceUiState(appLanguage = AppLanguage.ENGLISH), "system",
       onSelectTheme = { error("Changing language must not change theme") },
       onLanguage = { languageChanges++ })
   } }
   compose.onNodeWithTag("appearance_language").assertIsDisplayed().performClick()
   Assert.assertEquals(1, languageChanges)
 }
 @Test fun urduShopPaymentFormKeepsCloseAndSaveInView() {
   compose.setContent { MyApplicationTheme {
     CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
       com.example.ui.dialogs.ShopAccountsDialog(BusinessProfile(), {}, {}, urdu = true)
     }
   } }
   compose.onNodeWithContentDescription("بند کریں").assertIsDisplayed()
   compose.onNodeWithText("اکاؤنٹس محفوظ کریں").assertIsDisplayed()
   val dir = File("build/reports/studio-qa").apply { mkdirs() }
   compose.onNodeWithTag("shop_accounts_dialog")
     .captureRoboImage(filePath = File(dir, "shop-payment-accounts-urdu.png").absolutePath)
 }

 @Test fun customerPlansKeepFreeAndCheckoutSeparate() {
   var freeOpened = false
   compose.setContent { MyApplicationTheme {
     SubscriptionDialog(SubscriptionState(deviceId = "test-phone"), AppLanguage.ENGLISH, {}, { _, _ -> },
       onUsePersonal = { freeOpened = true })
   } }
   compose.onNodeWithTag("continue_free_personal_khata").assertIsDisplayed().performClick()
   Assert.assertTrue(freeOpened)
   compose.onNodeWithText("PKR 300 / month").assertExists()
   compose.onNodeWithText("PKR 3,000 / year").assertExists()
   compose.onNodeWithText("Monthly plan").performScrollTo().performClick()
   compose.onNodeWithTag("customer_payment_checkout").performScrollTo().performClick()
   compose.onNodeWithText("PKR 300").assertIsDisplayed()
   compose.onNodeWithText("Monthly Business plan").assertIsDisplayed()
   compose.onNodeWithTag("pick_payment_receipt").assertExists()
   compose.onNodeWithTag("checkout_signed_activation").assertExists()
   compose.onNodeWithText("Send proof for verification").assertDoesNotExist()
   compose.onNodeWithText("Developer sign-in").assertDoesNotExist()
 }
 @Test fun featureTourMovesBetweenSlidesAndCanOpenFreeKhata() {
   var openedFree = false
   compose.setContent { MyApplicationTheme {
     com.example.ui.components.CustomerFeatureTour(false, {}, { openedFree = true }, {})
   } }
   compose.onNodeWithTag("tour_page_dots").assertIsDisplayed()
   compose.onNodeWithTag("tour_feature_diagram").assertIsDisplayed()
   val footerBounds = compose.onNodeWithTag("tour_fixed_footer").assertIsDisplayed().getUnclippedBoundsInRoot()
   compose.onNodeWithTag("tour_app_brand").assertTextEquals(com.example.business.AppBrand.name)
   compose.onNodeWithTag("tour_developer_footer").assertTextEquals(com.example.business.AppBrand.footer)
   compose.onNodeWithTag("tour_preview_khata").assertExists()
   compose.onNodeWithText("1 / 10").assertDoesNotExist()
   compose.onNodeWithText("Khata").assertIsDisplayed()
   compose.onNodeWithText("Next").performScrollTo().performClick()
   compose.onNodeWithText("POS system").assertIsDisplayed()
   repeat(2) { compose.onNodeWithText("Next").performScrollTo().performClick() }
   compose.onNodeWithTag("tour_product_catalog").assertIsDisplayed()
   val output = File("build/reports/studio-qa").apply { mkdirs() }
   compose.onRoot().captureRoboImage(filePath = File(output, "feature-tour-products.png").absolutePath)
   compose.onNodeWithText("Next").performScrollTo().performClick()
   compose.onNodeWithTag("tour_service_catalog").assertIsDisplayed()
   compose.onRoot().captureRoboImage(filePath = File(output, "feature-tour-services.png").absolutePath)
   compose.onNodeWithText("Next").performScrollTo().performClick()
   compose.onNodeWithText("Visiting cards").assertIsDisplayed()
   compose.onNodeWithTag("tour_preview_studio").assertExists()
   Assert.assertEquals(footerBounds, compose.onNodeWithTag("tour_fixed_footer").getUnclippedBoundsInRoot())
   compose.onRoot().captureRoboImage(filePath = File(output, "feature-tour-studio.png").absolutePath)
   compose.onNodeWithTag("tour_open_free_khata").performScrollTo().performClick()
   Assert.assertTrue(openedFree)
 }
 @Test fun receiptFooterSettingsShowsEditorAndKeepsLocalValues() {
   val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
   val previous = com.example.util.ReceiptFooter.load(context)
   try {
     com.example.util.ReceiptFooter.save(context, "QA Shop", "03000000000")
     compose.setContent { MyApplicationTheme {
       com.example.ui.screens.SettingsScreen(FinanceUiState(appLanguage = AppLanguage.ENGLISH, ownerAuthRequired = false),
         onOpenShopProfile = {}, onOpenShopAccounts = {}, onOpenIndustryCatalog = {},
         onLoadDemoData = {}, onResetData = {}, onOpenTrialActivation = {})
     } }
     compose.onNodeWithTag("premium-page-list").performScrollToNode(hasText("Receipt footer"))
     compose.onNodeWithText("Receipt footer").performClick()
     compose.onNodeWithTag("receipt_footer_name").assertIsDisplayed()
     compose.onNodeWithTag("receipt_footer_contact").assertIsDisplayed()
     compose.onNodeWithText("Save footer").assertIsEnabled()
     Assert.assertEquals("QA Shop\n03000000000", com.example.util.ReceiptFooter.load(context).text)
   } finally {
     com.example.util.ReceiptFooter.save(context, previous.name, previous.contact)
   }
 }
 @Test fun classicBillKeepsLongShopNameAndActionsUsable() {
   var settingsOpened = false
   compose.setContent { MyApplicationTheme {
     com.example.ui.dialogs.LegacyAddEditInvoiceDialog(
       businessProfile = com.example.util.BusinessProfile(businessName = com.example.business.AppBrand.name, phone = ""),
       customers = emptyList(), inventoryItems = emptyList(),
       onOpenShopProfile = { settingsOpened = true }, onSaveInvoice = { _, _, _, _ -> }, onDismiss = {}
     )
   } }
   compose.onAllNodesWithText(com.example.business.AppBrand.name, substring = true).assertCountEquals(1)
   compose.onNodeWithTag("invoice_shop_details").assertIsDisplayed().performClick()
   compose.onNodeWithText("Save bill").assertIsDisplayed()
   compose.onNodeWithText("WhatsApp").assertIsDisplayed()
   Assert.assertTrue(settingsOpened)
   val output = File("build/reports/studio-qa").apply { mkdirs() }
   compose.onRoot().captureRoboImage(filePath = File(output, "compact-customer-bill.png").absolutePath)
 }
 @Test fun developerWithoutCredentialCanOpenFreeKhataDirectly() {
   var openedFree = false
   compose.setContent { MyApplicationTheme {
     com.example.ui.screens.DeveloperConsoleScreen(
       state = SubscriptionState(), language = AppLanguage.ENGLISH,
       ownerPinConfigured = false, credentialAvailable = { false },
       importCredential = { _, _ -> }, validateOwnerPin = { false },
       onSetDeveloperAccess = { false }, onUpdatePricing = { _, _ -> false },
       onSaveMerchant = { _, _, _, _ -> false }, onOpenWorkspace = {},
       onUsePersonalKhata = { openedFree = true }, onBack = {}
     )
   } }
   compose.onNodeWithTag("console_free_khata").assertIsDisplayed().performClick()
   Assert.assertTrue(openedFree)
   compose.onNodeWithTag("console_open_owner_qa").assertDoesNotExist()
 }
 @Test fun ownerToolsAndRecoveryAreAvailableWithoutDeveloperFile() {
   var openedPin = false
   var openedBackup = false
   compose.setContent { MyApplicationTheme {
     com.example.ui.screens.DeveloperConsoleScreen(
       state = SubscriptionState(), language = AppLanguage.ENGLISH,
       ownerPinConfigured = true, credentialAvailable = { false },
       importCredential = { _, _ -> }, validateOwnerPin = { false },
       onSetDeveloperAccess = { false }, onUpdatePricing = { _, _ -> false },
       onSaveMerchant = { _, _, _, _ -> false }, onOpenWorkspace = {},
       onUsePersonalKhata = {}, onBack = {}, onOpenOwnerQa = { openedPin = true },
       onOpenRecovery = { openedBackup = true }
     )
   } }
   compose.onNodeWithTag("console_open_owner_qa").assertIsDisplayed().performClick()
   compose.onNodeWithTag("workspace_backup_access").assertIsDisplayed().performClick()
   Assert.assertTrue(openedPin && openedBackup)
   compose.onNodeWithText("Turn developer access ON").assertDoesNotExist()
 }
 @Test fun developerSignInIsUnavailableWithoutServerConfiguration() {
   compose.setContent { MyApplicationTheme {
     com.example.ui.screens.DeveloperEmailSignIn(false, {}, { error("Unconfigured sign-in started") }, configured = false)
   } }
   compose.onNodeWithTag("developer_google_sign_in").assertIsNotEnabled()
   compose.onNodeWithText("Developer email verification is awaiting setup.").assertIsDisplayed()
 }
 @Test fun editingTourAdsKeepsHomeSlidesSeparate() {
   val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
   val prefs = com.example.ui.components.HomeExperiencePrefs
   val before = prefs.slides(app)
   val original = prefs.tourSlides(app)
   val custom = com.example.ui.components.HomePromoSlideConfig("test-ad", titleEn = "Custom shop promotion", isSale = true)
   try {
     prefs.saveTourSlides(app, listOf(custom))
     Assert.assertEquals(listOf(custom), prefs.tourSlides(app))
     prefs.saveTourSlides(app, emptyList())
     Assert.assertTrue(prefs.tourSlides(app).isEmpty())
     Assert.assertEquals(before, prefs.slides(app))
   } finally {
     prefs.saveTourSlides(app, original)
   }
 }
 private fun headerPlans(urdu:Boolean) {
   var opened=false
   val lang=if(urdu)AppLanguage.URDU else AppLanguage.ENGLISH
   compose.setContent {MyApplicationTheme {CompositionLocalProvider(LocalLayoutDirection provides if(urdu)LayoutDirection.Rtl else LayoutDirection.Ltr) {
     com.example.ui.components.HeaderBar(onProfileClick={},appLanguage=lang,
       subscriptionState=SubscriptionState(trialStartedMillis=System.currentTimeMillis()-86_400_000L),onTrialAlertClick={opened=true},showSubscriptionAccess=true)
   }}}
   compose.onNodeWithTag("subscription_access_card").assertIsDisplayed().performClick()
   Assert.assertTrue(opened)
   compose.onNodeWithText(if(urdu)"مفت ٹرائل" else "Free trial",substring=true).assertExists()
   compose.onRoot().captureRoboImage(filePath=File("build/design-previews/header-trial-${if(urdu)"URDU" else "ENGLISH"}.png").absolutePath)
 }
 @Test fun trialHeaderEnglishOpensPlans()=headerPlans(false)
 @Test fun trialHeaderUrduOpensPlans()=headerPlans(true)
 @Test fun trialCardIsNotShownOnRegularSettingsPage() {
   compose.setContent {MyApplicationTheme {com.example.ui.screens.SettingsScreen(FinanceUiState(appLanguage=AppLanguage.ENGLISH),
     onOpenShopProfile={},onOpenShopAccounts={},onOpenIndustryCatalog={},onLoadDemoData={},onResetData={},onOpenTrialActivation={})}}
   compose.onNodeWithTag("subscription_access_card").assertDoesNotExist()
 }
 private fun expiredPersonal(urdu:Boolean) {
   val lang=if(urdu)AppLanguage.URDU else AppLanguage.ENGLISH
   compose.setContent {MyApplicationTheme {CompositionLocalProvider(LocalLayoutDirection provides if(urdu)LayoutDirection.Rtl else LayoutDirection.Ltr) {
     PersonalKhataScreen(FinanceUiState(appLanguage=lang,appMode=AppMode.BUSINESS_RETAIL,
       subscriptionState=SubscriptionState(trialStartedMillis=System.currentTimeMillis()-31*86_400_000L)),{},{},{},{_,_,_,_,_->},{_,_,_,_,_,_,_->})
   }}}
   compose.onNodeWithText(if(urdu)"کاروباری رسائی ختم ہو گئی" else "Business access expired").assertIsDisplayed()
   compose.onNodeWithTag("personal_business_upgrade").assertIsDisplayed()
   compose.onNodeWithText("Products").assertDoesNotExist();compose.onNodeWithText("POS").assertDoesNotExist()
   compose.onRoot().captureRoboImage(filePath=File("build/design-previews/expired-personal-${if(urdu)"URDU" else "ENGLISH"}.png").absolutePath)
 }
 @Test fun expiredTrialEnglishShowsPersonalOnly()=expiredPersonal(false)
 @Test fun expiredTrialUrduShowsPersonalOnly()=expiredPersonal(true)
 @Test fun employeeBillingOverviewHasNoEditAction() {
   compose.setContent {MyApplicationTheme {com.example.ui.screens.BillingScreen(
     FinanceUiState(appLanguage=AppLanguage.ENGLISH,userRole=UserRole.EMPLOYEE,invoices=listOf(Invoice(id=1,invoiceNumber="B1",customerName="Customer",grandTotal=10.0))),
     onOpenAddInvoice={},onOpenEditInvoice={},onSelectInvoice={},onOpenAddCustomer={},onEditCustomer={},onSelectCustomer={},onOpenEditProfile={},onOpenShopProfile={},onOpenIndustryCatalog={},onDeleteInvoice={})}}
   compose.onNodeWithText("All bills").performClick()
   compose.onNodeWithText("Customer").assertExists()
   compose.onNodeWithText("Edit").assertDoesNotExist()
 }
 @Test fun employeeBillDetailHasNoEditAction() {
   compose.setContent {MyApplicationTheme {InvoiceDetailDialog(Invoice(invoiceNumber="B1",customerName="Customer",grandTotal=10.0),BusinessProfile(),onEditInvoice={},onDeleteInvoice={},onDismiss={},canEdit=false)}}
   compose.onNodeWithText("Edit / Update Bill (تبدیل کریں)").assertDoesNotExist()
   compose.onNodeWithTag("save_bill_image").assertExists()
 }
}
