package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppLanguage
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.ui.FinanceTab
import com.example.ui.FinanceViewModel
import com.example.ui.PlannerSubTab
import com.example.ui.components.BottomNavBar
import com.example.ui.components.HeaderBar
import com.example.ui.dialogs.AddAccountDialog
import com.example.ui.dialogs.AddBillDialog
import com.example.ui.dialogs.AddCustomerDialog
import com.example.ui.dialogs.AddEditBudgetDialog
import com.example.ui.dialogs.AddEditInventoryDialog
import com.example.ui.dialogs.AddEditInvoiceDialog
import com.example.ui.dialogs.AddEditRecurringDialog
import com.example.ui.dialogs.AddTransactionDialog
import com.example.ui.dialogs.AuthDialog
import com.example.ui.dialogs.hasLocalIdentity
import com.example.ui.dialogs.CustomerDetailDialog
import com.example.ui.dialogs.EmployeePermissionsDialog
import com.example.ui.dialogs.FbrTaxReportDialog
import com.example.ui.dialogs.IndustryCatalogDialog
import com.example.ui.dialogs.InvoiceDetailDialog
import com.example.ui.dialogs.PendingScreenshotApprovalsDialog
import com.example.ui.dialogs.ProfileDialog
import com.example.ui.dialogs.QuickStockAdjustDialog
import com.example.ui.dialogs.RoleLoginDialog
import com.example.ui.dialogs.ShopAccountsDialog
import com.example.ui.dialogs.ShopProfileDialog
import com.example.ui.dialogs.StockExportDialog
import com.example.ui.dialogs.StockImportDialog
import com.example.ui.dialogs.TransactionDetailDialog
import com.example.ui.dialogs.TrialLockDialog
import com.example.ui.dialogs.UpgradeProDialog
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.CardsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.BusinessHomeScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ModeSelectionScreen
import com.example.ui.screens.PosCounterScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.LightBackground
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.KhataTheme

class MainActivity : ComponentActivity() {
  private val viewModel: FinanceViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      var selectedTheme by remember { mutableStateOf(getSharedPreferences("app_theme", MODE_PRIVATE).getString("selected_theme", "default") ?: "default") }
      MyApplicationTheme(themeId=selectedTheme) {
        FinanceApp(viewModel=viewModel,selectedTheme=selectedTheme,onThemeSelected={ theme ->
          selectedTheme=theme
          getSharedPreferences("app_theme",MODE_PRIVATE).edit().putString("selected_theme",theme).apply()
        })
      }
    }
  }
}

@Composable
fun FinanceApp(
  viewModel: FinanceViewModel,
  selectedTheme:String="default",
  onThemeSelected:(String)->Unit={},
  modifier: Modifier = Modifier
) {
  val storedState by viewModel.uiState.collectAsStateWithLifecycle()
  val uiState = remember(storedState) {
    storedState.copy(
      businessProfile = storedState.businessProfile.copy(
        businessName = com.example.business.AppBrand.workspaceName(storedState.businessProfile.businessName)),
      userAccount = storedState.userAccount.copy(
        shopName = com.example.business.AppBrand.workspaceName(storedState.userAccount.shopName))
    )
  }
  var selectedCashAccount by remember { mutableStateOf("") }
  var backupDialog by remember { mutableStateOf(false) }
  var businessBuilder by remember { mutableStateOf(false) }
  var featuresOnly by remember { mutableStateOf(false) }
  var businessArchive by remember { mutableStateOf(false) }
  var personalArchive by remember { mutableStateOf(false) }
  val layoutDir = if (uiState.appLanguage == AppLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr
  androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { viewModel.refreshSubscription(); onPauseOrDispose { } }
  var businessSetup by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
  val closePlans: () -> Unit = { viewModel.closeTrialLockDialog(); viewModel.closeUpgradeDialog() }
  var showFeatureTour by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
  var showDeveloperSignIn by remember { mutableStateOf(false) }
  var showClientProfile by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
  var showFeatureAds by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
  val openDeveloperSignIn: () -> Unit = { closePlans(); showDeveloperSignIn = true }
  val openBackup: () -> Unit = { backupDialog = true }
  val openClientProfile: () -> Unit = { if (uiState.userAccount.isLoggedIn) showClientProfile = true }
  var showAppearance by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
  val openAppearance: () -> Unit = { showAppearance = true }
  val localDeveloper = viewModel.isLocalDeveloperInstallation()
  val developerVerified = uiState.subscriptionState.developerAccess && viewModel.hasVerifiedDeveloperSession() &&
    uiState.userRole == com.example.data.model.UserRole.OWNER && !uiState.ownerAuthRequired
  val canEditFeatureAds = developerVerified
  val openTour: () -> Unit = { showFeatureTour = true }
  val openFreeKhata: () -> Unit = {
    showFeatureTour = false
    closePlans()
    if (!uiState.userAccount.isLoggedIn && uiState.userAccount.hasLocalIdentity()) viewModel.openAuthDialog()
    else viewModel.continueWithFreeKhata()
  }
  val developerConsole = uiState.selectedTab == FinanceTab.DEVELOPER_CONSOLE
  CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
    if (showAppearance) androidx.compose.ui.window.Dialog(
      onDismissRequest = { showAppearance = false },
      properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
      androidx.compose.material3.Surface(Modifier.fillMaxSize().statusBarsPadding()) {
        com.example.ui.screens.ThemeSettingsScreen(uiState, selectedTheme, onThemeSelected,
          onBack = { showAppearance = false }, onLanguage = viewModel::toggleLanguage)
      }
    }
    if (uiState.showAuthDialog) AuthDialog(
      currentAccount = uiState.userAccount, appLanguage = uiState.appLanguage,
      onDismiss = viewModel::closeAuthDialog,
      onContinue = {
        val account = uiState.userAccount
        if (!account.isLoggedIn) viewModel.resumeLocalWorkspace()
        viewModel.closeAuthDialog()
      },
      onSignUp = { viewModel.closeAuthDialog(); businessSetup = true },
      onProfile = { viewModel.closeAuthDialog(); openClientProfile() },
      onSignOut = { viewModel.closeAuthDialog(); viewModel.logoutUser() }
    )
    if (backupDialog) com.example.ui.dialogs.BackupDialog(uiState.appLanguage,
      viewModel::exportBusinessBackup, viewModel::restoreBusinessBackup, { backupDialog = false },
      workspace = com.example.ui.dialogs.WorkspaceRecordSummary.from(uiState))
    if (showDeveloperSignIn && localDeveloper) {
      com.example.ui.screens.LocalDeveloperPinScreen(
        urdu = uiState.appLanguage == AppLanguage.URDU,
        pinConfigured = viewModel.ownerPinConfigured(),
        onClose = { showDeveloperSignIn = false },
        onSignIn = { pin ->
          viewModel.signInLocalDeveloper(pin).also { accepted ->
            if (accepted) {
              showDeveloperSignIn = false
              showFeatureTour = false
            }
          }
        }
      )
    } else if (showDeveloperSignIn) {
      com.example.ui.screens.DeveloperEmailSignIn(
        urdu = uiState.appLanguage == AppLanguage.URDU,
        onClose = { showDeveloperSignIn = false },
        onVerifiedSignIn = { context ->
          viewModel.signInDeveloper(context)
          showDeveloperSignIn = false
          showFeatureTour = false
        }
      )
    } else if (showClientProfile) {
      androidx.activity.compose.BackHandler { showClientProfile = false }
      androidx.compose.material3.Surface(Modifier.fillMaxSize().statusBarsPadding()) {
        com.example.ui.screens.ClientProfileForm(uiState.userAccount, uiState.appLanguage == AppLanguage.URDU,
          onSave = { viewModel.saveClientProfile(it, openWorkspace = false).also { saved -> if (saved) showClientProfile = false } },
          onCancel = { showClientProfile = false }, onAppearance = openAppearance)
      }
    } else if (showFeatureAds && canEditFeatureAds) {
      androidx.activity.compose.BackHandler { showFeatureAds = false }
      androidx.compose.material3.Surface(Modifier.fillMaxSize().statusBarsPadding()) {
        androidx.compose.foundation.layout.Column {
          androidx.compose.material3.TextButton(onClick = { showFeatureAds = false }) {
            Text(if (uiState.appLanguage == AppLanguage.URDU) "واپس" else "Back")
          }
          com.example.ui.screens.HomeSliderManagerScreen(uiState, tour = true)
        }
      }
    } else if (showFeatureTour) {
      com.example.ui.components.CustomerFeatureTour(
        uiState.appLanguage == AppLanguage.URDU,
        onClose = { showFeatureTour = false },
        onFree = openFreeKhata,
        onBusiness = {
          showFeatureTour = false
          businessSetup = true
          if (developerConsole) viewModel.selectTab(FinanceTab.HOME)
          if (uiState.userAccount.isLoggedIn) viewModel.openModeSelection()
        },
        onLanguage = viewModel::toggleLanguage,
        onAppearance = openAppearance,
        onPlans = {
          showFeatureTour = false
          if (developerConsole) viewModel.selectTab(FinanceTab.HOME)
          viewModel.openTrialLockDialog()
        }
      )
    } else if (developerConsole) {
      com.example.ui.screens.VerifiedDeveloperTools(
        urdu = uiState.appLanguage == AppLanguage.URDU,
        unlocked = developerVerified,
        localDeveloper = localDeveloper,
        onBack = { viewModel.selectTab(FinanceTab.HOME) },
        onVerify = openDeveloperSignIn,
        onBusiness = viewModel::openVerifiedDeveloperWorkspace,
        onEditAds = { showFeatureAds = true },
        onRecovery = openBackup,
        onEndSession = viewModel::endDeveloperSession
      )
    } else if (uiState.showTrialLockDialog || uiState.showUpgradeDialog) {
      com.example.ui.dialogs.SubscriptionDialog(
        uiState.subscriptionState, uiState.appLanguage, closePlans, viewModel::importEntitlement,
        onUsePersonal = openFreeKhata,
        onStartBusiness = {
          closePlans()
          when {
            !uiState.userAccount.isLoggedIn && uiState.userAccount.hasLocalIdentity() -> viewModel.openAuthDialog()
            !uiState.userAccount.isLoggedIn -> businessSetup = true
            !uiState.userAccount.hasSelectedMode -> businessSetup = true
            uiState.appMode == com.example.data.model.AppMode.PERSONAL_KHATA -> {
              businessSetup = true
              viewModel.openModeSelection()
            }
            else -> viewModel.setAppMode(uiState.appMode)
          }
        }
      )
    }
  }
  if (developerConsole || showFeatureTour || showClientProfile || showDeveloperSignIn || showFeatureAds && canEditFeatureAds) return

  if(uiState.userAccount.isLoggedIn && uiState.userAccount.hasSelectedMode &&
    (uiState.appMode==com.example.data.model.AppMode.PERSONAL_KHATA || !uiState.subscriptionState.hasBusinessAccess) && uiState.selectedTab != FinanceTab.DEVELOPER_CONSOLE) {
    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
      if(uiState.selectedTab==FinanceTab.THEME) {
        com.example.ui.screens.ThemeSettingsScreen(uiState,selectedTheme,onThemeSelected) { viewModel.selectTab(FinanceTab.HOME) }
      } else if(uiState.selectedTab==FinanceTab.TRANSLATOR) {
        com.example.ui.screens.TranslationCenterScreen(uiState) { viewModel.selectTab(FinanceTab.HOME) }
      } else if (personalArchive) {
        com.example.ui.screens.LedgerArchiveScreen(uiState, viewModel, com.example.business.ArchivedLedger.PERSONAL) {
          personalArchive = false
        }
      } else com.example.ui.screens.PersonalKhataScreen(uiState,
        {viewModel.openTrialLockDialog()}, {viewModel.toggleLanguage()}, {backupDialog=true},
        {name,phone,photo,description,done->viewModel.personalContact(name,phone,photo,description,done)},
        {id,amount,direction,note,attachment,date,done->viewModel.personalEntry(id,amount,direction,note,attachment,date,done)},
        {viewModel.selectTab(FinanceTab.THEME)},
        {id,name,phone,photo,description,done->viewModel.personalUpdateContact(id,name,phone,photo,description,done)},
        {id,done->viewModel.personalDeleteContact(id,done)},
        {viewModel.selectTab(FinanceTab.TRANSLATOR)},
        {viewModel.selectTab(FinanceTab.DEVELOPER_CONSOLE)}, onOpenArchive = { personalArchive = true },
        onFeatureTour = openTour, onOpenDeveloperSignIn = openDeveloperSignIn,
        onClientProfile = viewModel::openAuthDialog, onAppearance = openAppearance)
    }
    return
  }

  CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
    if (!uiState.userAccount.isLoggedIn) {
      LoginScreen(
        userAccount = uiState.userAccount,
        appLanguage = uiState.appLanguage,
        onToggleLanguage = { viewModel.toggleLanguage() },
        onLoginSuccess = { mobile, shopName, ownerName, city ->
          businessSetup = true
          viewModel.loginUser(mobile, shopName, ownerName, city)
        },
        launchBusinessSetup = businessSetup,
        onCancelBusinessSetup = { businessSetup = false },
        onSaveClientProfile = { viewModel.saveClientProfile(it, openWorkspace = true).also { saved -> if (saved) businessSetup = true } },
        onVerifiedSignIn = viewModel::resumeLocalWorkspace,
        onCreateWorkspace = { input, mode, category ->
          viewModel.saveClientProfile(input, openWorkspace = true).also { saved ->
            if (saved) {
              businessSetup = false
              category?.let(viewModel::applyWorkspaceCategory)
              viewModel.confirmAppMode(mode)
            }
          }
        },
        onUseFree = openFreeKhata,
        onOpenAccount = viewModel::openAuthDialog,
        onAppearance = openAppearance,
        onOpenDeveloperSignIn = openDeveloperSignIn,
        onOpenPlans = viewModel::openTrialLockDialog,
        onDeveloperSignIn = { viewModel.selectTab(FinanceTab.DEVELOPER_CONSOLE) }
      )
    } else if (!uiState.userAccount.hasSelectedMode) {
      ModeSelectionScreen(
        currentMode = if (businessSetup && uiState.appMode == com.example.data.model.AppMode.PERSONAL_KHATA)
          com.example.data.model.AppMode.BUSINESS_RETAIL else uiState.appMode,
        appLanguage = uiState.appLanguage,
        onModeSelected = { mode ->
          businessSetup = false
          viewModel.confirmAppMode(mode)
        },
        subscriptionState = uiState.subscriptionState,
        onOpenPlans = { viewModel.openTrialLockDialog() },
        onCategorySelected = viewModel::applyWorkspaceCategory,
        onAppearance = openAppearance
      )
    } else {
      val studioOpen = uiState.selectedTab == FinanceTab.DOCUMENT_STUDIO ||
        uiState.selectedTab == FinanceTab.BUSINESS_CARD_STUDIO
      Scaffold(
        modifier = modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background),
        topBar = {
          if (!studioOpen) HeaderBar(
            onProfileClick = { viewModel.openProfileDialog() },
            userRole = uiState.userRole,
            appLanguage = uiState.appLanguage,
            appMode = uiState.appMode,
            subscriptionState = uiState.subscriptionState,
            onSwitchRole = { viewModel.openRoleLoginDialog() },
            onToggleLanguage = { viewModel.toggleLanguage() },
            onTrialAlertClick = { viewModel.openTrialLockDialog() },
            onAuthClick = { viewModel.openAuthDialog() },
            onAppearance = openAppearance,
            businessName = uiState.businessProfile.businessName.takeUnless {
              com.example.business.AppBrand.workspaceName(it) == com.example.business.AppBrand.name
            } ?: if (uiState.appLanguage == AppLanguage.URDU) "کاروباری مرکز" else "Business workspace",
            showSubscriptionAccess = false,
            businessLogoUri = uiState.businessProfile.logoImageUri
          )
        },
      bottomBar = {
        if (!studioOpen) BottomNavBar(
          selectedTab = uiState.selectedTab,
          onTabSelected = { tab -> viewModel.selectTab(tab) },
          cartItemCount = uiState.cartItems.values.sum().toInt(),
          appMode = uiState.appMode,
          appLanguage = uiState.appLanguage,
          features = uiState.features,
          onFeatureTour = openTour,
          onEditFeatureAds = if (canEditFeatureAds) ({ showFeatureAds = true }) else null
        )
      },
      containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        when (uiState.selectedTab) {
          FinanceTab.HOME -> {
            BusinessHomeScreen(
              uiState = uiState,
              onSendClick = { viewModel.openAddTransactionDialog(TransactionType.EXPENSE) },
              onReceiveClick = { viewModel.openAddTransactionDialog(TransactionType.INCOME) },
              onStockClick = { viewModel.selectTab(FinanceTab.PRODUCTS) },
              onServicesClick = { viewModel.selectTab(FinanceTab.SERVICES) },
              onBillingClick = { viewModel.selectTab(FinanceTab.LEDGERS) },
              onBillsClick = { viewModel.selectTab(FinanceTab.PLANNER) },
              onFilterSelected = { filter -> viewModel.setFilter(filter) },
              onSearchQueryChanged = { query -> viewModel.setSearchQuery(query) },
              onTransactionClick = { tx -> viewModel.selectTransaction(tx) },
              onAddNewClick = { viewModel.openAddTransactionDialog(TransactionType.EXPENSE) },
              onOpenFbrTaxReport = { viewModel.openFbrTaxReportDialog() },
              onOpenTrialLock = { viewModel.openTrialLockDialog() },
              onSelectBusinessCategory = { cat -> viewModel.selectBusinessCategory(cat) },
              onPosClick = { viewModel.selectTab(FinanceTab.POS) },
              onReportsClick = { viewModel.selectTab(FinanceTab.REPORTS) },
              onBusinessSetup = { featuresOnly = false; businessBuilder = true },
              onAddToCart = { id -> viewModel.addToCart(id) },
              onAddProduct = { viewModel.openAddInventoryDialog() },
              onSaveCategory = { name, old -> viewModel.saveCatalogCategory(name, old) { error -> if (error != null) android.widget.Toast.makeText(viewModel.getApplication(), error, android.widget.Toast.LENGTH_LONG).show() } },
              onDeleteCategory = { name -> viewModel.deleteCatalogCategory(name) { error -> if (error != null) android.widget.Toast.makeText(viewModel.getApplication(), error, android.widget.Toast.LENGTH_LONG).show() } },
              onLoadDemoCatalog = { viewModel.seedTemplateDemo(uiState.businessProfile.templateId.ifBlank { "kiryana" }) { error -> if (error != null) android.widget.Toast.makeText(viewModel.getApplication(), error, android.widget.Toast.LENGTH_LONG).show() } }
            )
          }

        FinanceTab.LEDGERS -> KhataTheme {
          if (businessArchive) {
            com.example.ui.screens.LedgerArchiveScreen(uiState, viewModel, com.example.business.ArchivedLedger.KHATA) {
              businessArchive = false
            }
          } else BillingScreen(
            uiState = uiState,
            onOpenAddInvoice = { viewModel.openAddInvoiceDialog() },
            onOpenEditInvoice = { inv -> viewModel.openEditInvoiceDialog(inv) },
            onSelectInvoice = { inv -> viewModel.openInvoiceDetailDialog(inv) },
            onOpenAddCustomer = { viewModel.openAddCustomerDialog() },
            onOpenAddSupplier = { viewModel.openAddSupplierDialog() },
            onEditCustomer = { cust -> viewModel.openAddCustomerDialog(cust) },
            onSelectCustomer = { cust -> viewModel.openCustomerDetailDialog(cust) },
            onOpenEditProfile = { viewModel.openShopProfileDialog() },
            onOpenShopProfile = { viewModel.openShopProfileDialog() },
            onOpenIndustryCatalog = { viewModel.openIndustryCatalogDialog() },
            onDeleteInvoice = { inv -> viewModel.deleteInvoice(inv) },
            onOpenAddProduct = { viewModel.openAddInventoryDialog() },
            onOpenArchive = { businessArchive = true }
          )
        }

        FinanceTab.SERVICES -> {
          ServicesScreen(
            uiState = uiState,
            onAddOrUpdateService = { service -> viewModel.addOrUpdateService(service) },
            onDeleteService = { id -> viewModel.deleteService(id) },
            onToggleServiceDiscount = { id, active, disc -> viewModel.toggleServiceDiscount(id, active, disc) },
            onToggleFeaturedService = { id -> viewModel.toggleFeaturedService(id) },
            onSelectServiceCategory = { cat -> viewModel.selectServiceCategory(cat) },
            onUpdateShopBioData = { bio -> viewModel.updateShopBioData(bio) },
            onAddServiceToCart = { service -> viewModel.addServiceToCart(service) }
          )
        }

        FinanceTab.POS -> {
          PosCounterScreen(
            uiState = uiState,
            onCompleteSale = { invoice, entries, syncStock, onSaved ->
              viewModel.createInvoice(invoice, entries, syncStock, onSaved)
            },
            onAddNewProduct = { viewModel.openAddInventoryDialog() },
            onAddToCart = { item, qty -> viewModel.addToCart(item.id, qty) },
            onUpdateCartQty = { itemId, qty -> viewModel.updateCartQty(itemId, qty) },
            onClearCart = { viewModel.clearCart() },
            onHoldCart={name,done->viewModel.holdCart(name,done)},onResumeCart={id,done->viewModel.resumeCart(id,done)},
            onOpenStock={viewModel.selectTab(FinanceTab.STOCK)},onOpenReports={viewModel.selectTab(FinanceTab.REPORTS)},
            onOpenAccounts={viewModel.selectTab(FinanceTab.ACCOUNTS)},onOpenSettings={viewModel.selectTab(FinanceTab.SETTINGS)},
            onOpenStudio={viewModel.selectTab(FinanceTab.DOCUMENT_STUDIO)}
          )
        }

        FinanceTab.STOCK -> {
          InventoryScreen(
            uiState = uiState,
            onAddItemClick = { viewModel.openAddInventoryDialog() },
            onEditItemClick = { item -> viewModel.openEditInventoryDialog(item) },
            onQuickAdjustClick = { item -> viewModel.openQuickStockAdjustDialog(item) },
            onDownloadStockClick = { viewModel.openStockExportDialog() },
            onUploadStockClick = { viewModel.openStockImportDialog() },
            onOpenIndustryCatalog = { viewModel.openIndustryCatalogDialog() },
            onDeleteItem = { item -> viewModel.deleteInventoryItem(item) },
            onCorrectMovement = { id, quantity, done -> viewModel.businessAction({ correctMovement(id, quantity) }, done) },
            onRemoveMovement = { id, done -> viewModel.businessAction({ removeMovement(id) }, done) },
            onAddToCart = { item -> viewModel.addToCart(item.id, 1.0) },
            onUpdateCartQty = { itemId, qty -> viewModel.updateCartQty(itemId, qty) },
            onClearCart = { viewModel.clearCart() },
            onGoToPos = { viewModel.selectTab(FinanceTab.POS) },
            onLoadDemoCatalog = { viewModel.seedTemplateDemo(uiState.businessProfile.templateId.ifBlank { "kiryana" }) { error -> if (error != null) android.widget.Toast.makeText(viewModel.getApplication(), error, android.widget.Toast.LENGTH_LONG).show() } }
          )
        }

        FinanceTab.ACCOUNTS -> {
          CardsScreen(
            uiState = uiState,
            onAddAccountClick = { viewModel.openAddAccountDialog() },
            onDeleteAccount = { acc -> viewModel.deleteAccount(acc) },
            onSendClick = { account -> selectedCashAccount = account?.name.orEmpty(); viewModel.openAddTransactionDialog(TransactionType.EXPENSE) },
            onReceiveClick = { account -> selectedCashAccount = account?.name.orEmpty(); viewModel.openAddTransactionDialog(TransactionType.INCOME) },
            onOpenSettings = { viewModel.openShopAccountsDialog() },
            onUpdateAccount = { account -> viewModel.updateAccount(account) },
            onTransferClick = { account -> selectedCashAccount = account?.name.orEmpty(); viewModel.openAddTransactionDialog(TransactionType.TRANSFER) }
          )
        }

        FinanceTab.OPERATIONS -> { com.example.ui.screens.BusinessOperationsScreen(uiState, viewModel, onAddAccount = { viewModel.openAddAccountDialog() }) }
        FinanceTab.ROZNAMCHA -> { com.example.ui.screens.BusinessOperationsScreen(uiState, viewModel, "ROZNAMCHA", onAddAccount = { viewModel.openAddAccountDialog() }) }
        FinanceTab.PURCHASES -> { com.example.ui.screens.PurchasesScreen(uiState,onPurchase={ viewModel.openQuickStockAdjustDialog(it) },onDocuments={viewModel.openCommerce()}) }
        FinanceTab.REPORTS -> {
          StatsScreen(uiState = uiState, onTransactionClick = { viewModel.selectTransaction(it) })
        }
        FinanceTab.PLANNER -> {
          BillsScreen(
            uiState = uiState,
            onSubTabSelected = { viewModel.setPlannerSubTab(it) },
            onAddBillClick = { viewModel.openAddBillDialog() },
            onToggleBillPaid = { viewModel.toggleBillPaid(it) },
            onDeleteBill = { viewModel.deleteBill(it) },
            onAddBudgetClick = { viewModel.openAddBudgetDialog() },
            onEditBudgetClick = { viewModel.openEditBudgetDialog(it) },
            onDeleteBudget = { viewModel.deleteBudget(it) },
            onAddRecurringClick = { viewModel.openAddRecurringDialog() },
            onEditRecurringClick = { viewModel.openEditRecurringDialog(it) },
            onToggleRecurringActive = { viewModel.toggleRecurringActive(it) },
            onExecuteRecurringNow = { viewModel.executeRecurringNow(it) },
            onDeleteRecurring = { viewModel.deleteRecurringTransaction(it) },
            onProcessDueRecurring = { viewModel.processDueRecurringTransactions() }
          )
        }

        FinanceTab.HOME_SLIDERS -> { com.example.ui.screens.HomeSliderManagerScreen(uiState) }
        FinanceTab.DOCUMENT_STUDIO -> { com.example.ui.screens.BusinessDocumentStudioScreen(uiState, onToggleLanguage = viewModel::toggleLanguage, onAppearance = openAppearance) { viewModel.selectTab(FinanceTab.HOME) } }
        FinanceTab.BUSINESS_CARD_STUDIO -> { com.example.ui.screens.BusinessCardMakerScreen(uiState, onAppearance = openAppearance) { viewModel.selectTab(FinanceTab.HOME) } }
        FinanceTab.DEVELOPER_CONSOLE -> Unit
        FinanceTab.THEME -> { com.example.ui.screens.ThemeSettingsScreen(uiState,selectedTheme,onThemeSelected) { viewModel.selectTab(FinanceTab.HOME) } }
        FinanceTab.TRANSLATOR -> { com.example.ui.screens.TranslationCenterScreen(uiState) { viewModel.selectTab(FinanceTab.HOME) } }
        FinanceTab.SETTINGS -> {
          SettingsScreen(
            uiState = uiState,
            onOpenShopProfile = { viewModel.openShopProfileDialog() },
            onOpenShopAccounts = { viewModel.openShopAccountsDialog() },
            onOpenAccounts = { viewModel.selectTab(FinanceTab.ACCOUNTS) },
            onAddAccountClick = { viewModel.openAddAccountDialog() },
            onOpenIndustryCatalog = { viewModel.openIndustryCatalogDialog() },
            onLoadDemoData = { viewModel.loadPakistaniBusinessDemo() },
            onResetData = { viewModel.resetAllData() },
            onSwitchRole = { viewModel.openRoleLoginDialog() },
            onOpenEmployeePermissions = { viewModel.openEmployeePermissionsDialog() },
            onOpenTrialActivation = { viewModel.openTrialLockDialog() },
            onToggleSimulateLock = { viewModel.toggleSimulateTrialLock() },
            onSelectAppMode = { mode -> viewModel.setAppMode(mode) },
            onToggleLanguage = { viewModel.toggleLanguage() },
            onOpenPendingScreenshots = { viewModel.openPendingScreenshotDialog() },
            onExportStock = { viewModel.openStockExportDialog() },
            onImportStock = { viewModel.openStockImportDialog() },
            onOpenAuthDialog = { viewModel.openAuthDialog() },
            onOpenClientProfile = openClientProfile,
            onAppearance = openAppearance,
            onToggleFbrTaxMode = { viewModel.toggleFbrTaxMode() },
            onOpenFbrTaxReport = { viewModel.openFbrTaxReportDialog() },
            onOpenModeSelection = { viewModel.openModeSelection() },
            onLogout = { viewModel.logoutUser() },
            onSelectBusinessCategory = { cat -> viewModel.selectBusinessCategory(cat) },
            onOpenBackup = { backupDialog = true },
            onOpenBusinessBuilder = { featuresOnly = false; businessBuilder = true },
            onOpenFeatureToggles = { featuresOnly = true; businessBuilder = true }
          )
        }
      }
    }

    if (businessBuilder) com.example.ui.dialogs.BusinessBuilderDialog(uiState, featuresOnly,
      { profile, features, currency ->
        viewModel.updateBusinessSetup(profile, features, currency)
        if (!featuresOnly && profile.templateId.isNotBlank()) {
          viewModel.seedTemplateDemo(profile.templateId) { error ->
            if (error != null) android.util.Log.w("ArshadFinance", "Sample catalogue not loaded: $error")
          }
        }
        businessBuilder = false
      }, { businessBuilder = false })

    // Modal Dialogs
    if (uiState.showAddTransactionDialog) {
      AddTransactionDialog(
        appLanguage = uiState.appLanguage,
        initialAccount = selectedCashAccount,
        initialType = uiState.initialTransactionType,
        accounts = uiState.accounts,
        currencySymbol = uiState.currencySymbol,
        onDismiss = { selectedCashAccount = ""; viewModel.closeAddTransactionDialog() },
        onSave = { title, amount, type, category, icon, accountName, note, recipientInfo, paymentMethod, receiptUri, txRef ->
          viewModel.addTransaction(
            title = title,
            amount = amount,
            type = type,
            category = category,
            icon = icon,
            accountName = accountName,
            note = note,
            recipientInfo = recipientInfo,
            paymentMethod = paymentMethod,
            receiptImageUri = receiptUri,
            transactionRef = txRef
          )
        }
      )
    }

    if (uiState.showAddEditInventoryDialog) {
      AddEditInventoryDialog(
        appLanguage = uiState.appLanguage,
        templateId = uiState.businessProfile.templateId,
        onSaveFull = { item -> viewModel.saveExpandedItem(item) { error -> if(error != null) android.widget.Toast.makeText(viewModel.getApplication(), error, android.widget.Toast.LENGTH_LONG).show() } },
        item = uiState.editingInventoryItem,
        currencySymbol = uiState.currencySymbol,
        totalExistingProductsCount = uiState.inventoryItems.size,
        isBasicTierRestricted = uiState.isBasicTierRestricted,
        onDismiss = { viewModel.closeAddEditInventoryDialog() },
        onSave = { id, name, category, icon, costPrice, salePrice, stock, unit, threshold, barcode, supplier, note ->
          viewModel.saveInventoryItem(
            id = id,
            name = name,
            category = category,
            icon = icon,
            costPrice = costPrice,
            salePrice = salePrice,
            currentStock = stock,
            unit = unit,
            lowStockThreshold = threshold,
            barcode = barcode,
            supplierName = supplier,
            note = note
          )
        },
        onDelete = { item -> viewModel.deleteInventoryItem(item) }
      )
    }

    if (uiState.showQuickStockAdjustDialog && uiState.adjustingInventoryItem != null) {
      QuickStockAdjustDialog(
        appLanguage = uiState.appLanguage,
        item = uiState.adjustingInventoryItem!!,
        currencySymbol = uiState.currencySymbol,
        onDismiss = { viewModel.closeQuickStockAdjustDialog() },
        onAddStock = { qty, cost ->
          viewModel.addInventoryStock(uiState.adjustingInventoryItem!!, qty, cost)
        },
        onDeductStock = { qty, recordSale ->
          viewModel.deductInventoryStock(uiState.adjustingInventoryItem!!, qty, recordSale)
        }
      )
    }

    if (uiState.showAddAccountDialog) {
      AddAccountDialog(
        appLanguage = uiState.appLanguage,
        currencySymbol = uiState.currencySymbol,
        onDismiss = { viewModel.closeAddAccountDialog() },
        onSave = { name, accountType, balance, cardNumber, colorHex ->
          viewModel.addAccount(name, accountType, balance, cardNumber, colorHex)
        }
      )
    }

    if (uiState.showAddBillDialog) {
      AddBillDialog(
        currencySymbol = uiState.currencySymbol,
        onDismiss = { viewModel.closeAddBillDialog() },
        onSave = { title, amount, dueDate, category, icon ->
          viewModel.addBill(title, amount, dueDate, category, icon)
        }
      )
    }

    if (uiState.showAddRecurringDialog) {
      AddEditRecurringDialog(
        recurring = uiState.editingRecurring,
        accounts = uiState.accounts,
        currencySymbol = uiState.currencySymbol,
        onDismiss = { viewModel.closeRecurringDialog() },
        onSave = { id, title, amount, type, category, icon, accountName, freq, startMillis, endMillis, nextExec, note ->
          viewModel.saveRecurringTransaction(
            id = id,
            title = title,
            amount = amount,
            type = type,
            category = category,
            icon = icon,
            accountName = accountName,
            frequency = freq,
            startDateMillis = startMillis,
            endDateMillis = endMillis,
            nextExecutionDateMillis = nextExec,
            note = note
          )
        },
        onDelete = { rec -> viewModel.deleteRecurringTransaction(rec) }
      )
    }

    if (uiState.showAddEditBudgetDialog) {
      AddEditBudgetDialog(
        budget = uiState.editingBudget,
        currencySymbol = uiState.currencySymbol,
        onDismiss = { viewModel.closeAddEditBudgetDialog() },
        onSave = { id, category, limit, icon, period ->
          viewModel.saveBudget(
            id = id,
            category = category,
            limitAmount = limit,
            icon = icon,
            period = period
          )
        },
        onDelete = { bud -> viewModel.deleteBudget(bud) }
      )
    }

    if (uiState.selectedTransaction != null) {
      val tx = uiState.selectedTransaction!!
      TransactionDetailDialog(
        transaction = tx,
        currencySymbol = uiState.currencySymbol,
        businessProfile = uiState.businessProfile,
        urdu = uiState.appLanguage == com.example.data.model.AppLanguage.URDU,
        onDismiss = { viewModel.selectTransaction(null) },
        onDelete = { viewModel.deleteTransaction(tx) }
      )
    }

    if (uiState.showProfileDialog) {
      ProfileDialog(
        currentCurrency = uiState.currencySymbol,
        appLanguage = uiState.appLanguage,
        businessProfile = uiState.businessProfile,
        accounts = uiState.accounts,
        transactions = uiState.transactions,
        onCurrencySelected = { cur -> viewModel.setCurrencySymbol(cur) },
        onSaveBusinessProfile = { profile -> viewModel.updateBusinessProfile(profile) },
        onLoadDemoData = { viewModel.loadPakistaniBusinessDemo() },
        onResetAllData = { viewModel.resetAllData() },
        onOpenUpgradePro = { viewModel.openUpgradeDialog() },
        onDismiss = { viewModel.closeProfileDialog() }
      )
    }

    if (uiState.showStockExportDialog) {
      StockExportDialog(
        items = uiState.inventoryItems,
        currencySymbol = uiState.currencySymbol,
        businessProfile = uiState.businessProfile,
        isUrdu = uiState.appLanguage == com.example.data.model.AppLanguage.URDU,
        onDismiss = { viewModel.closeStockExportDialog() }
      )
    }

    if (uiState.showStockImportDialog) {
      StockImportDialog(
        currencySymbol = uiState.currencySymbol,
        businessProfile = uiState.businessProfile,
        onDismiss = { viewModel.closeStockImportDialog() },
        onConfirmImport = { items, replaceExisting ->
          viewModel.importStockItems(items, replaceExisting)
        }
      )
    }

    // Billing & Customer Dialogs
    if (uiState.showAddInvoiceDialog) {
      AddEditInvoiceDialog(
        appLanguage = uiState.appLanguage,
        businessProfile = uiState.businessProfile,
        customers = uiState.customers,
        inventoryItems = uiState.inventoryItems,
        editingInvoice = uiState.editingInvoice,
        initialCustomer = uiState.customerForNewBill,
        currencySymbol = uiState.currencySymbol,
        onUpdateShopProfile = if (uiState.userRole == com.example.data.model.UserRole.OWNER && !uiState.ownerAuthRequired) viewModel::updateBusinessProfile else null,
        onSaveInvoice = { inv, items, syncStock, onSaved ->
          viewModel.createInvoice(inv, items, syncStock, onSaved)
        },
        onAddNewProductToInventory = { item ->
          viewModel.insertInventoryItemDirectly(item)
        },
        onDismiss = { viewModel.closeAddInvoiceDialog() }
      )
    }

    if (uiState.showInvoiceDetailDialog && uiState.selectedInvoice != null) {
      InvoiceDetailDialog(
        invoice = uiState.selectedInvoice!!,
        businessProfile = uiState.businessProfile,
        currencySymbol = uiState.currencySymbol,
        onEditInvoice = { inv -> viewModel.openEditInvoiceDialog(inv) },
        onDeleteInvoice = { inv -> viewModel.deleteInvoice(inv) },
        canEdit = uiState.userRole == com.example.data.model.UserRole.OWNER,
        onDismiss = { viewModel.closeInvoiceDetailDialog() }
      )
    }

    if (uiState.showShopProfileDialog) {
      ShopProfileDialog(
        appLanguage = uiState.appLanguage,
        currentProfile = uiState.businessProfile,
        onSaveProfile = { profile -> viewModel.updateBusinessProfile(profile) },
        onDismiss = { viewModel.closeShopProfileDialog() }
      )
    }

    if (uiState.showAddCustomerDialog) KhataTheme {
      AddCustomerDialog(
        appLanguage = uiState.appLanguage,
        editingCustomer = uiState.selectedCustomer,
        totalExistingCustomersCount = uiState.customers.size,
        isBasicTierRestricted = uiState.isBasicTierRestricted,
        onSaveCustomer = { cust -> viewModel.saveCustomer(cust) },
        onDismiss = { viewModel.closeAddCustomerDialog() }
      )
    }

    if (uiState.showCustomerDetailDialog && !uiState.showAddCustomerDialog && uiState.selectedCustomer != null) KhataTheme {
      CustomerDetailDialog(
        appLanguage = uiState.appLanguage,
        onReceiveCash = { amount, note, done -> viewModel.receiveCustomerCash(uiState.selectedCustomer!!, amount, note, done) },
        onPostSupplierBill = { amount,note,done -> viewModel.recordSupplierBill(uiState.selectedCustomer!!,amount,note,done) },
        onPaySupplier = { amount,note,done -> viewModel.paySupplier(uiState.selectedCustomer!!,amount,note,done) },
        customer = uiState.selectedCustomer!!,
        invoices = uiState.invoices,
        businessRecords = uiState.businessRecords,
        businessProfile = uiState.businessProfile,
        currencySymbol = uiState.currencySymbol,
        onEditCustomer = { cust -> viewModel.openAddCustomerDialog(cust) },
        onSelectInvoice = { inv -> viewModel.openInvoiceDetailDialog(inv) },
        onNewBillForCustomer = { cust ->
          viewModel.openAddInvoiceDialog(cust)
        },
        onDeleteCustomer = { cust -> viewModel.deleteCustomer(cust) },
        onDismiss = { viewModel.closeCustomerDetailDialog() }
      )
    }

    if (uiState.showIndustryCatalogDialog) {
      IndustryCatalogDialog(
        currentBusinessProfile = uiState.businessProfile,
        onImportCatalog = { industryId, shopType, logoEmoji ->
          viewModel.importIndustryCatalog(industryId, shopType, logoEmoji)
        },
        onDismiss = { viewModel.closeIndustryCatalogDialog() }
      )
    }

    if (uiState.showShopAccountsDialog) {
      ShopAccountsDialog(
        currentProfile = uiState.businessProfile,
        onSave = { updated -> viewModel.updateBusinessProfile(updated) },
        onDismiss = { viewModel.closeShopAccountsDialog() },
        urdu = uiState.appLanguage == AppLanguage.URDU
      )
    }

    if (uiState.showRoleLoginDialog || (uiState.userAccount.isLoggedIn && uiState.userAccount.hasSelectedMode && uiState.ownerAuthRequired)) {
      RoleLoginDialog(
        currentRole = uiState.userRole,
        validateOwnerPin = {pin->viewModel.validateOwnerPin(pin)},
        ownerPinConfigured = viewModel.ownerPinConfigured(),
        subscriptionState = uiState.subscriptionState,
        onSelectRole = { role -> viewModel.setUserRole(role) },
        onDismiss = { viewModel.closeRoleLoginDialog() }
      )
    }

    if (uiState.showEmployeePermissionsDialog) {
      EmployeePermissionsDialog(
        currentPermissions = uiState.employeePermissions,
        appLanguage = uiState.appLanguage,
        onSavePermissions = { perms -> viewModel.updateEmployeePermissions(perms) },
        onDismiss = { viewModel.closeEmployeePermissionsDialog() }
      )
    }

    if (uiState.showPendingScreenshotDialog) {
      PendingScreenshotApprovalsDialog(
        pendingInvoices = uiState.pendingScreenshotInvoices,
        currency = uiState.currencySymbol,
        onApprove = { invoice -> viewModel.approveScreenshotInvoice(invoice) },
        onReject = { invoice -> viewModel.rejectScreenshotInvoice(invoice) },
        onDismiss = { viewModel.closePendingScreenshotDialog() }
      )
    }

    if (uiState.showFbrTaxReportDialog) {
      FbrTaxReportDialog(
        invoices = uiState.invoices,
        shopName = uiState.userAccount.shopName,
        ownerName = uiState.userAccount.ownerName,
        ntnNumber = uiState.businessProfile.ntnNumber,
        fbrPosId = uiState.businessProfile.fbrPosId,
        currencySymbol = uiState.currencySymbol,
        appLanguage = uiState.appLanguage,
        onDismiss = { viewModel.closeFbrTaxReportDialog() }
      )
    }
  }
}
}
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
  Text(text = "Hello $name!", modifier = modifier)
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
  MyApplicationTheme { Greeting("Android") }
}
