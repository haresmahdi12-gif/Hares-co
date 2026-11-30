package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.BankAccountCard
import com.example.data.model.LedgerAccount
import com.example.data.model.LedgerInvoice
import com.example.data.model.LedgerTransaction
import com.example.data.model.LedgerVoucher
import com.example.data.model.TransactionType
import com.example.data.model.VoucherStatus
import com.example.export.LedgerExportManager
import com.example.i18n.AppStrings
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.PurpleSplashScreen
import com.example.ui.components.AccountEditorDialog
import com.example.ui.components.BankCardEditorDialog
import com.example.ui.components.ExportReadyDialog
import com.example.ui.components.FeatureTutorialDialog
import com.example.ui.components.FxDealDialog
import com.example.ui.components.GoodsDealDialog
import com.example.ui.components.HaresTopBar
import com.example.ui.components.InvoiceEditorDialog
import com.example.ui.components.TransactionEditorDialog
import com.example.ui.components.TutorialSection
import com.example.ui.components.VoucherEditorDialog
import com.example.ui.screens.AccountDetailScreen
import com.example.ui.screens.AccountStatementsScreen
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.BalancesScreen
import com.example.ui.screens.BankAccountsScreen
import com.example.ui.screens.CloudSyncScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HomeMenuDestination
import com.example.ui.screens.InvoicesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReceiptGalleryScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.UserManagementScreen
import com.example.ui.screens.VouchersScreen
import com.example.ui.theme.HaresLedgerTheme
import com.example.ui.viewmodel.LedgerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object Routes {
    const val DASHBOARD = "dashboard"
    const val ACCOUNTS = "accounts"
    const val INVOICES = "invoices"
    const val BALANCES = "balances"
    const val ACCOUNT_DETAILS = "account_details"
    const val PROFILE = "profile"
    const val ACCOUNT_NUMBERS = "account_numbers"
    const val VOUCHERS = "vouchers"
    const val RECEIPT_GALLERY = "receipt_gallery"
    const val TRANSACTIONS = "transactions"
    const val REPORTS = "reports"
    const val CLOUD_SYNC = "cloud_sync"
    const val USER_MANAGEMENT = "user_management"
    const val ACCOUNT_DETAIL = "account_detail/{accountId}"

    fun accountDetail(accountId: String): String = "account_detail/$accountId"
}

private enum class TopTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val titleSelector: (AppStrings) -> String
) {
    DASHBOARD(Routes.DASHBOARD, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, { it.homeTitle }),
    ACCOUNTS(Routes.ACCOUNTS, Icons.Rounded.People, Icons.Outlined.People, { it.peopleList }),
    INVOICES(Routes.INVOICES, Icons.Rounded.Description, Icons.Outlined.Description, { it.invoicesTitle }),
    BALANCES(Routes.BALANCES, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, { it.balancesTitle }),
    PROFILE(Routes.PROFILE, Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle, { it.profileTitle })
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: LedgerViewModel = viewModel()
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val colorTheme by vm.colorTheme.collectAsStateWithLifecycle()
            val currentLanguage by vm.currentLanguage.collectAsStateWithLifecycle()
            val layoutDirection = if (currentLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            HaresLedgerTheme(
                themeMode = themeMode,
                colorTheme = colorTheme
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    AppRoot(viewModel = vm)
                }
            }
        }
    }
}

@Composable
private fun AppRoot(viewModel: LedgerViewModel) {
    val currentLanguage by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val staffUserCount by viewModel.staffUserCount.collectAsStateWithLifecycle()
    val mainAdminCount by viewModel.mainAdminCount.collectAsStateWithLifecycle()
    val loggedInStaff by viewModel.loggedInStaff.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isAuthBusy by viewModel.isAuthBusy.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1800L)
        showSplash = false
    }

    when {
        showSplash -> {
            PurpleSplashScreen()
        }

        staffUserCount < 0 || mainAdminCount < 0 -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        loggedInStaff == null -> {
            AuthScreen(
                isFirstSetup = mainAdminCount == 0,
                currentLanguage = currentLanguage,
                strings = strings,
                isBusy = isAuthBusy,
                errorCode = authError,
                onLanguageSelected = viewModel::setLanguage,
                onClearError = viewModel::clearAuthError,
                onLogin = viewModel::loginStaff,
                onSetupMainAdmin = viewModel::setupMainAdmin,
                onRegisterAccount = viewModel::registerPublicAccount
            )
        }

        else -> {
            HaresLedgerMainApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun HaresLedgerMainApp(viewModel: LedgerViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentLanguage by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val colorTheme by viewModel.colorTheme.collectAsStateWithLifecycle()
    val defaultCurrency by viewModel.defaultCurrency.collectAsStateWithLifecycle()
    val orderedCurrencies by viewModel.orderedCurrencies.collectAsStateWithLifecycle()
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val loggedInStaff by viewModel.loggedInStaff.collectAsStateWithLifecycle()
    val allStaffUsers by viewModel.allStaffUsers.collectAsStateWithLifecycle()

    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val bankCards by viewModel.bankCards.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val vouchers by viewModel.vouchers.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isFirebaseSignedIn by viewModel.isFirebaseSignedIn.collectAsStateWithLifecycle()
    val firebaseUserEmail by viewModel.firebaseUserEmail.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()
    val exportedFile by viewModel.exportedFile.collectAsStateWithLifecycle()
    val seenTutorials by viewModel.seenTutorials.collectAsStateWithLifecycle()

    // Non-destructive auto-sync whenever internet returns while connected to Google Cloud Sync
    LaunchedEffect(isOnline, isFirebaseSignedIn, pendingSyncCount) {
        if (isOnline && isFirebaseSignedIn && pendingSyncCount > 0) {
            viewModel.syncNow()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.DASHBOARD

    val currentTutorialSection = remember(currentRoute) { mapRouteToTutorialSection(currentRoute) }
    var activeTutorial by remember { mutableStateOf<TutorialSection?>(null) }

    LaunchedEffect(currentTutorialSection, seenTutorials) {
        if (currentTutorialSection.name !in seenTutorials) {
            activeTutorial = currentTutorialSection
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    // Modal state
    var showAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<LedgerAccount?>(null) }

    var showTxDialog by remember { mutableStateOf(false) }
    var txFixedAccount by remember { mutableStateOf<LedgerAccount?>(null) }
    var editingTransaction by remember { mutableStateOf<LedgerTransaction?>(null) }
    var initialTxType by remember { mutableStateOf(TransactionType.DEBIT) }

    var showGoodsDialog by remember { mutableStateOf(false) }
    var editingGoodsTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var goodsFixedAccount by remember { mutableStateOf<LedgerAccount?>(null) }
    var initialGoodsType by remember { mutableStateOf(TransactionType.DEBIT) }

    var showFxDialog by remember { mutableStateOf(false) }
    var fxFixedAccount by remember { mutableStateOf<LedgerAccount?>(null) }

    var showVoucherDialog by remember { mutableStateOf(false) }
    var editingVoucher by remember { mutableStateOf<LedgerVoucher?>(null) }
    var voucherPresetBankCard by remember { mutableStateOf<BankAccountCard?>(null) }

    var showBankCardDialog by remember { mutableStateOf(false) }
    var editingBankCard by remember { mutableStateOf<BankAccountCard?>(null) }
    var pickedCardImagePath by remember { mutableStateOf<String?>(null) }

    var showInvoiceDialog by remember { mutableStateOf(false) }
    var editingInvoice by remember { mutableStateOf<LedgerInvoice?>(null) }

    var pickedGalleryImagePath by remember { mutableStateOf<String?>(null) }

    // Zero-permission Photo Picker launcher for Receipt Gallery
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = viewModel.copyPickedImageToInternal(uri)
                if (savedPath != null) {
                    pickedGalleryImagePath = savedPath
                }
            }
        }
    }

    // Zero-permission Photo Picker launcher for Bank Account Card photos
    val cardPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = viewModel.copyPickedImageToInternal(uri)
                if (savedPath != null) {
                    pickedCardImagePath = savedPath
                }
            }
        }
    }

    // Document creation launcher for saving PDF / Excel / PNG to device storage
    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val file = exportedFile
        if (destUri != null && file != null) {
            LedgerExportManager.copyFileToUri(context, file.file, destUri)
            scope.launch {
                snackbarHostState.showSnackbar(strings.saveLabel)
            }
        }
    }

    fun navigateToPeopleList(showHint: Boolean = false) {
        navController.navigate(Routes.ACCOUNTS) {
            popUpTo(Routes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        if (showHint) {
            scope.launch {
                snackbarHostState.showSnackbar(strings.selectRegisteredPersonPrompt)
            }
        }
    }

    val isSubRoute = currentRoute.startsWith("account_detail") ||
        currentRoute == Routes.ACCOUNT_DETAILS ||
        currentRoute == Routes.RECEIPT_GALLERY ||
        currentRoute == Routes.CLOUD_SYNC ||
        currentRoute == Routes.USER_MANAGEMENT ||
        currentRoute == Routes.ACCOUNT_NUMBERS ||
        currentRoute == Routes.VOUCHERS ||
        currentRoute == Routes.TRANSACTIONS ||
        currentRoute == Routes.REPORTS

    val detailAccountId = backStackEntry?.arguments?.getString("accountId")
    val focusedDetailAccount = if (currentRoute.startsWith("account_detail") && detailAccountId != null) {
        accounts.firstOrNull { it.id == detailAccountId }
    } else null

    val subtitle = when {
        focusedDetailAccount != null -> focusedDetailAccount.name
        currentRoute == Routes.ACCOUNTS -> strings.peopleList
        currentRoute == Routes.INVOICES -> strings.invoicesTitle
        currentRoute == Routes.BALANCES -> strings.balancesTitle
        currentRoute == Routes.ACCOUNT_DETAILS -> strings.accountDetailsTitle
        currentRoute == Routes.PROFILE -> strings.profileTitle
        currentRoute == Routes.ACCOUNT_NUMBERS -> strings.accountNumbers
        currentRoute == Routes.VOUCHERS -> strings.vouchersReceipts
        currentRoute == Routes.RECEIPT_GALLERY -> strings.receiptGallery
        currentRoute == Routes.TRANSACTIONS -> strings.transactionsCashbook
        currentRoute == Routes.REPORTS -> strings.pdfExcelReports
        currentRoute == Routes.CLOUD_SYNC -> strings.cloudSyncTitle
        currentRoute == Routes.USER_MANAGEMENT -> strings.userManagement
        else -> strings.brandSubtitle
    }

    val activeAccounts = remember(accounts) { accounts.filter { !it.archived } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val showFloatingBottomBar = !useRail && !isSubRoute

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = if (showFloatingBottomBar) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars,
            topBar = {
                HaresTopBar(
                    strings = strings,
                    currentLanguage = currentLanguage,
                    staffUser = loggedInStaff,
                    isOnline = isOnline,
                    pendingSyncCount = pendingSyncCount,
                    isSyncing = isSyncing,
                    isFirebaseSignedIn = isFirebaseSignedIn,
                    subtitle = subtitle,
                    showBack = isSubRoute,
                    onBackClick = { navController.popBackStack() },
                    onTutorialClick = { activeTutorial = currentTutorialSection },
                    onLanguageSelected = viewModel::setLanguage,
                    onSyncStatusClick = {
                        navController.navigate(Routes.CLOUD_SYNC) { launchSingleTop = true }
                    },
                    onProfileClick = {
                        navController.navigate(Routes.PROFILE) { launchSingleTop = true }
                    },
                    onUserManagementClick = {
                        navController.navigate(Routes.USER_MANAGEMENT) { launchSingleTop = true }
                    },
                    onExportPdfClick = { viewModel.generatePdfReport(focusedDetailAccount) },
                    onExportExcelClick = { viewModel.generateExcelReport(focusedDetailAccount) },
                    onSignOutClick = viewModel::logoutStaff
                )
            },
            bottomBar = {
                if (showFloatingBottomBar) {
                    TelegramFloatingBottomBar(
                        strings = strings,
                        currentRoute = currentRoute,
                        onSelectTab = { tab ->
                            if (currentRoute != tab.route) {
                                navController.navigate(tab.route) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            },
            floatingActionButton = {
                val showFab = !isSubRoute &&
                    currentRoute != Routes.REPORTS &&
                    currentRoute != Routes.BALANCES &&
                    currentRoute != Routes.PROFILE
                if (showFab) {
                    val fabLabel = when (currentRoute) {
                        Routes.ACCOUNTS -> strings.newAccount
                        Routes.INVOICES -> strings.newInvoice
                        Routes.VOUCHERS -> strings.newVoucher
                        else -> strings.newTransaction
                    }
                    ExtendedFloatingActionButton(
                        onClick = {
                            when (currentRoute) {
                                Routes.ACCOUNTS -> {
                                    editingAccount = null
                                    showAccountDialog = true
                                }
                                Routes.INVOICES -> {
                                    if (activeAccounts.isEmpty()) {
                                        navigateToPeopleList(showHint = true)
                                    } else {
                                        editingInvoice = null
                                        showInvoiceDialog = true
                                    }
                                }
                                Routes.VOUCHERS -> {
                                    if (activeAccounts.isEmpty()) {
                                        navigateToPeopleList(showHint = true)
                                    } else {
                                        editingVoucher = null
                                        voucherPresetBankCard = null
                                        showVoucherDialog = true
                                    }
                                }
                                else -> {
                                    if (activeAccounts.isEmpty()) {
                                        navigateToPeopleList(showHint = true)
                                    } else {
                                        txFixedAccount = null
                                        editingTransaction = null
                                        initialTxType = TransactionType.DEBIT
                                        showTxDialog = true
                                    }
                                }
                            }
                        },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text(fabLabel) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("main_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !isSubRoute) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        TopTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(Routes.DASHBOARD) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.titleSelector(strings)
                                    )
                                },
                                label = { Text(tab.titleSelector(strings), maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.DASHBOARD
                    ) {
                        composable(Routes.DASHBOARD) {
                            DashboardScreen(
                                strings = strings,
                                staffUser = loggedInStaff,
                                accounts = accounts,
                                transactions = transactions,
                                vouchers = vouchers,
                                invoices = invoices,
                                defaultCurrency = defaultCurrency,
                                isOnline = isOnline,
                                pendingSyncCount = pendingSyncCount,
                                onMenuClick = { dest ->
                                    when (dest) {
                                        HomeMenuDestination.PEOPLE -> navigateToPeopleList()
                                        HomeMenuDestination.BALANCES -> navController.navigate(Routes.BALANCES) { launchSingleTop = true }
                                        HomeMenuDestination.ACCOUNT_DETAILS -> navController.navigate(Routes.ACCOUNT_DETAILS) { launchSingleTop = true }
                                        HomeMenuDestination.INVOICES -> navController.navigate(Routes.INVOICES) { launchSingleTop = true }
                                        HomeMenuDestination.ACCOUNT_NUMBERS -> navController.navigate(Routes.ACCOUNT_NUMBERS)
                                        HomeMenuDestination.VOUCHERS -> navController.navigate(Routes.VOUCHERS)
                                        HomeMenuDestination.RECEIPT_GALLERY -> navController.navigate(Routes.RECEIPT_GALLERY)
                                        HomeMenuDestination.INVOICE_CARD -> {
                                            val first = activeAccounts.firstOrNull()
                                            if (first != null) {
                                                viewModel.generateBalanceCardImage(first)
                                            } else {
                                                navigateToPeopleList(showHint = true)
                                            }
                                        }
                                        HomeMenuDestination.TRANSACTIONS -> navController.navigate(Routes.TRANSACTIONS)
                                        HomeMenuDestination.REPORTS -> navController.navigate(Routes.REPORTS)
                                        HomeMenuDestination.PROFILE -> navController.navigate(Routes.PROFILE) { launchSingleTop = true }
                                        HomeMenuDestination.CLOUD_SYNC -> navController.navigate(Routes.CLOUD_SYNC)
                                        HomeMenuDestination.USER_MANAGEMENT -> navController.navigate(Routes.USER_MANAGEMENT)
                                    }
                                },
                                onGoToPeopleClick = { navigateToPeopleList() },
                                onAddTransactionClick = {
                                    if (activeAccounts.isEmpty()) {
                                        navigateToPeopleList(showHint = true)
                                    } else {
                                        txFixedAccount = null
                                        editingTransaction = null
                                        initialTxType = TransactionType.DEBIT
                                        showTxDialog = true
                                    }
                                },
                                onAddGoodsDealClick = {
                                    if (activeAccounts.isEmpty()) {
                                        navigateToPeopleList(showHint = true)
                                    } else {
                                        goodsFixedAccount = null
                                        editingGoodsTx = null
                                        initialGoodsType = TransactionType.DEBIT
                                        showGoodsDialog = true
                                    }
                                },
                                onAddFxDealClick = {
                                    if (activeAccounts.isEmpty()) {
                                        navigateToPeopleList(showHint = true)
                                    } else {
                                        fxFixedAccount = null
                                        showFxDialog = true
                                    }
                                }
                            )
                        }

                        composable(Routes.ACCOUNTS) {
                            AccountsScreen(
                                strings = strings,
                                accounts = accounts,
                                transactions = transactions,
                                orderedCurrencies = orderedCurrencies,
                                onlyWithAccountNumbers = false,
                                onAccountClick = { acc -> navController.navigate(Routes.accountDetail(acc.id)) },
                                onQuickAddTx = { acc ->
                                    txFixedAccount = acc
                                    editingTransaction = null
                                    initialTxType = TransactionType.DEBIT
                                    showTxDialog = true
                                },
                                onAddAccountClick = {
                                    editingAccount = null
                                    showAccountDialog = true
                                }
                            )
                        }

                        composable(Routes.INVOICES) {
                            InvoicesScreen(
                                strings = strings,
                                invoices = invoices,
                                hasAccounts = activeAccounts.isNotEmpty(),
                                onBack = { navController.popBackStack() },
                                onGoToPeopleList = { navigateToPeopleList() },
                                onAddInvoiceClick = {
                                    if (activeAccounts.isEmpty()) {
                                        navigateToPeopleList(showHint = true)
                                    } else {
                                        editingInvoice = null
                                        showInvoiceDialog = true
                                    }
                                },
                                onExportImage = { inv -> viewModel.generateInvoiceImage(inv) },
                                onExportPdf = { inv -> viewModel.generateInvoicePdf(inv) },
                                onExportExcel = { inv -> viewModel.generateInvoiceExcel(inv) },
                                onEditInvoice = { inv ->
                                    editingInvoice = inv
                                    showInvoiceDialog = true
                                },
                                onDeleteInvoice = { inv -> viewModel.deleteInvoice(inv.id) }
                            )
                        }

                        composable(Routes.BALANCES) {
                            BalancesScreen(
                                strings = strings,
                                accounts = accounts,
                                transactions = transactions,
                                defaultCurrency = defaultCurrency,
                                orderedCurrencies = orderedCurrencies,
                                onBack = { navController.popBackStack() },
                                onGoToPeopleList = { navigateToPeopleList() },
                                onAccountClick = { acc -> navController.navigate(Routes.accountDetail(acc.id)) },
                                onGenerateBalanceCardImage = { acc -> viewModel.generateBalanceTotalsCardImage(acc) },
                                onExportPdf = { acc -> viewModel.generateBalanceTotalsPdf(acc) },
                                onExportAllTotalsPdf = { viewModel.generateBalanceTotalsPdf(null) },
                                onOpenAccountDetails = {
                                    navController.navigate(Routes.ACCOUNT_DETAILS) { launchSingleTop = true }
                                }
                            )
                        }

                        composable(Routes.ACCOUNT_DETAILS) {
                            AccountStatementsScreen(
                                strings = strings,
                                accounts = accounts,
                                transactions = transactions,
                                orderedCurrencies = orderedCurrencies,
                                onBack = { navController.popBackStack() },
                                onGoToPeopleList = { navigateToPeopleList() },
                                onAccountClick = { acc -> navController.navigate(Routes.accountDetail(acc.id)) },
                                onGenerateDetailedCardImage = { acc -> viewModel.generateBalanceCardImage(acc) },
                                onExportDetailedPdf = { acc -> viewModel.generatePdfReport(acc) },
                                onExportDetailedExcel = { acc -> viewModel.generateExcelReport(acc) },
                                onEditTransaction = { tx ->
                                    if (tx.isGoodsDeal) {
                                        goodsFixedAccount = accounts.firstOrNull { it.id == tx.accountId }
                                        editingGoodsTx = tx
                                        showGoodsDialog = true
                                    } else {
                                        txFixedAccount = null
                                        editingTransaction = tx
                                        showTxDialog = true
                                    }
                                },
                                onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx) }
                            )
                        }

                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                strings = strings,
                                staffUser = loggedInStaff,
                                themeMode = themeMode,
                                colorTheme = colorTheme,
                                defaultCurrency = defaultCurrency,
                                orderedCurrencies = orderedCurrencies,
                                accounts = accounts,
                                transactions = transactions,
                                invoices = invoices,
                                onBack = { navController.popBackStack() },
                                onThemeModeChange = viewModel::setThemeMode,
                                onColorThemeChange = viewModel::setColorTheme,
                                onDefaultCurrencyChange = viewModel::setDefaultCurrency,
                                onChangeOwnPassword = viewModel::changeOwnPassword,
                                onSignOut = viewModel::logoutStaff
                            )
                        }

                        composable(Routes.ACCOUNT_NUMBERS) {
                            BankAccountsScreen(
                                strings = strings,
                                bankCards = bankCards,
                                vouchers = vouchers,
                                defaultCurrency = defaultCurrency,
                                hasAccounts = activeAccounts.isNotEmpty(),
                                onBack = { navController.popBackStack() },
                                onGoToPeopleList = { navigateToPeopleList(showHint = true) },
                                onGoToBalances = {
                                    navController.navigate(Routes.BALANCES) { launchSingleTop = true }
                                },
                                onAddCardClick = {
                                    editingBankCard = null
                                    pickedCardImagePath = null
                                    showBankCardDialog = true
                                },
                                onEditCard = { card ->
                                    editingBankCard = card
                                    pickedCardImagePath = null
                                    showBankCardDialog = true
                                },
                                onDeleteCard = { card -> viewModel.deleteBankCard(card.id) },
                                onQuickAddVoucher = { card ->
                                    editingVoucher = null
                                    voucherPresetBankCard = card
                                    showVoucherDialog = true
                                }
                            )
                        }

                        composable(Routes.VOUCHERS) {
                            VouchersScreen(
                                strings = strings,
                                vouchers = vouchers,
                                hasAccounts = activeAccounts.isNotEmpty(),
                                onAddVoucherClick = {
                                    if (activeAccounts.isEmpty()) {
                                        navigateToPeopleList(showHint = true)
                                    } else {
                                        editingVoucher = null
                                        voucherPresetBankCard = null
                                        showVoucherDialog = true
                                    }
                                },
                                onOpenGalleryUploadClick = {
                                    navController.navigate(Routes.RECEIPT_GALLERY)
                                },
                                onGoToPeopleList = { navigateToPeopleList() },
                                onExportVoucherImage = { v -> viewModel.generateVoucherImage(v) },
                                onApproveVoucher = { v -> viewModel.updateVoucherStatus(v.id, VoucherStatus.APPROVED) },
                                onEditVoucher = { v ->
                                    editingVoucher = v
                                    voucherPresetBankCard = null
                                    showVoucherDialog = true
                                },
                                onDeleteVoucher = { v -> viewModel.deleteVoucher(v.id) }
                            )
                        }

                        composable(Routes.RECEIPT_GALLERY) {
                            ReceiptGalleryScreen(
                                strings = strings,
                                accounts = accounts,
                                bankCards = bankCards,
                                vouchers = vouchers,
                                defaultCurrency = defaultCurrency,
                                orderedCurrencies = orderedCurrencies,
                                pickedImagePath = pickedGalleryImagePath,
                                onPickImageFromGallery = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onGoToPeopleList = { navigateToPeopleList() },
                                onGoToAccountNumbers = {
                                    navController.navigate(Routes.ACCOUNT_NUMBERS) { launchSingleTop = true }
                                },
                                onBack = { navController.popBackStack() },
                                onSaveReceiptVoucher = { cardSenderAcc, depositorAcc, depositorName, bankCard, bankTag, code, amount, cur, note, path, dateMs, postTransfer ->
                                    viewModel.saveVoucher(
                                        existingId = null,
                                        cardSenderAccount = cardSenderAcc,
                                        depositorAccount = depositorAcc,
                                        depositorName = depositorName,
                                        bankCard = bankCard,
                                        bankTag = bankTag,
                                        receiptCode = code,
                                        totalAmount = amount,
                                        paidAmount = amount,
                                        currency = cur,
                                        status = VoucherStatus.APPROVED,
                                        note = note,
                                        localImagePath = path,
                                        entryDateMillis = dateMs,
                                        postBalanceTransfer = postTransfer
                                    )
                                    pickedGalleryImagePath = null
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(Routes.TRANSACTIONS) {
                            TransactionsScreen(
                                strings = strings,
                                transactions = transactions,
                                hasAccounts = activeAccounts.isNotEmpty(),
                                onAddTransactionClick = {
                                    if (activeAccounts.isEmpty()) {
                                        navigateToPeopleList(showHint = true)
                                    } else {
                                        txFixedAccount = null
                                        editingTransaction = null
                                        initialTxType = TransactionType.DEBIT
                                        showTxDialog = true
                                    }
                                },
                                onAddGoodsDealClick = {
                                    if (activeAccounts.isEmpty()) {
                                        navigateToPeopleList(showHint = true)
                                    } else {
                                        goodsFixedAccount = null
                                        editingGoodsTx = null
                                        initialGoodsType = TransactionType.DEBIT
                                        showGoodsDialog = true
                                    }
                                },
                                onAddFxDealClick = {
                                    if (activeAccounts.isEmpty()) {
                                        navigateToPeopleList(showHint = true)
                                    } else {
                                        fxFixedAccount = null
                                        showFxDialog = true
                                    }
                                },
                                onGoToPeopleList = { navigateToPeopleList() },
                                onEditTransaction = { tx ->
                                    if (tx.isGoodsDeal) {
                                        goodsFixedAccount = accounts.firstOrNull { it.id == tx.accountId }
                                        editingGoodsTx = tx
                                        showGoodsDialog = true
                                    } else {
                                        txFixedAccount = null
                                        editingTransaction = tx
                                        showTxDialog = true
                                    }
                                },
                                onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx) }
                            )
                        }

                        composable(Routes.REPORTS) {
                            ReportsScreen(
                                strings = strings,
                                accounts = accounts,
                                transactions = transactions,
                                defaultCurrency = defaultCurrency,
                                orderedCurrencies = orderedCurrencies,
                                onExportPdf = { acc -> viewModel.generatePdfReport(acc) },
                                onExportExcel = { acc -> viewModel.generateExcelReport(acc) },
                                onGenerateBalanceCardImage = { acc -> viewModel.generateBalanceCardImage(acc) }
                            )
                        }

                        composable(Routes.CLOUD_SYNC) {
                            CloudSyncScreen(
                                strings = strings,
                                isOnline = isOnline,
                                pendingSyncCount = pendingSyncCount,
                                isSyncing = isSyncing,
                                isFirebaseSignedIn = isFirebaseSignedIn,
                                firebaseUserEmail = firebaseUserEmail,
                                syncMessage = syncMessage,
                                onBack = { navController.popBackStack() },
                                onFirebaseAuthChanged = viewModel::refreshFirebaseAuthState,
                                onSyncNow = viewModel::syncNow
                            )
                        }

                        composable(Routes.USER_MANAGEMENT) {
                            UserManagementScreen(
                                strings = strings,
                                currentStaff = loggedInStaff,
                                allUsers = allStaffUsers,
                                onBack = { navController.popBackStack() },
                                onCreateUser = viewModel::createStaffUser,
                                onUpdateUser = viewModel::updateStaffUser,
                                onDeleteUser = viewModel::deleteStaffUser
                            )
                        }

                        composable(
                            route = Routes.ACCOUNT_DETAIL,
                            arguments = listOf(navArgument("accountId") { type = NavType.StringType })
                        ) { entry ->
                            val accId = entry.arguments?.getString("accountId").orEmpty()
                            val account = accounts.firstOrNull { it.id == accId }
                            if (account == null) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(strings.noRecordsFound)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(onClick = { navController.popBackStack() }) {
                                            Text(strings.backLabel)
                                        }
                                    }
                                }
                            } else {
                                AccountDetailScreen(
                                    strings = strings,
                                    account = account,
                                    transactions = transactions,
                                    orderedCurrencies = orderedCurrencies,
                                    onBack = { navController.popBackStack() },
                                    onEditAccount = {
                                        editingAccount = account
                                        showAccountDialog = true
                                    },
                                    onDeleteAccount = {
                                        viewModel.deleteAccount(account.id)
                                        navController.popBackStack()
                                    },
                                    onAddDebit = {
                                        txFixedAccount = account
                                        editingTransaction = null
                                        initialTxType = TransactionType.DEBIT
                                        showTxDialog = true
                                    },
                                    onAddCredit = {
                                        txFixedAccount = account
                                        editingTransaction = null
                                        initialTxType = TransactionType.CREDIT
                                        showTxDialog = true
                                    },
                                    onAddGoodsDeal = {
                                        goodsFixedAccount = account
                                        editingGoodsTx = null
                                        initialGoodsType = TransactionType.DEBIT
                                        showGoodsDialog = true
                                    },
                                    onAddFxDeal = {
                                        fxFixedAccount = account
                                        showFxDialog = true
                                    },
                                    onGenerateBalanceCardImage = { viewModel.generateBalanceCardImage(account) },
                                    onExportPdf = { viewModel.generatePdfReport(account) },
                                    onExportExcel = { viewModel.generateExcelReport(account) },
                                    onEditTransaction = { tx ->
                                        if (tx.isGoodsDeal) {
                                            goodsFixedAccount = account
                                            editingGoodsTx = tx
                                            showGoodsDialog = true
                                        } else {
                                            txFixedAccount = account
                                            editingTransaction = tx
                                            showTxDialog = true
                                        }
                                    },
                                    onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AccountEditorDialog(
            strings = strings,
            defaultCurrency = defaultCurrency,
            initialAccount = editingAccount,
            onDismiss = { showAccountDialog = false },
            onSave = { name, phone, accNumber, category, currency, note, priorBalance, archived ->
                viewModel.upsertAccount(
                    existingId = editingAccount?.id,
                    name = name,
                    phone = phone,
                    accountNumber = accNumber,
                    category = category,
                    currency = currency,
                    note = note,
                    priorBalance = priorBalance,
                    archived = archived
                )
                showAccountDialog = false
            }
        )
    }

    if (showTxDialog) {
        TransactionEditorDialog(
            strings = strings,
            accounts = accounts,
            transactions = transactions,
            defaultCurrency = defaultCurrency,
            orderedCurrencies = orderedCurrencies,
            fixedAccount = txFixedAccount,
            initialTransaction = editingTransaction,
            initialType = initialTxType,
            onGoToPeopleList = { navigateToPeopleList() },
            onDismiss = { showTxDialog = false },
            onSave = { account, type, txCategory, amount, currency, note, entryDateMillis ->
                val targetTx = editingTransaction
                if (targetTx == null) {
                    viewModel.addTransaction(account, type, txCategory, amount, currency, note, entryDateMillis)
                } else {
                    viewModel.updateTransaction(targetTx, type, txCategory, amount, currency, note, entryDateMillis)
                }
                showTxDialog = false
            }
        )
    }

    if (showGoodsDialog) {
        GoodsDealDialog(
            strings = strings,
            accounts = accounts,
            transactions = transactions,
            defaultCurrency = defaultCurrency,
            orderedCurrencies = orderedCurrencies,
            fixedAccount = goodsFixedAccount,
            initialTransaction = editingGoodsTx,
            initialType = initialGoodsType,
            onGoToPeopleList = { navigateToPeopleList() },
            onDismiss = {
                showGoodsDialog = false
                editingGoodsTx = null
            },
            onSave = { account, type, goodsName, goodsUnit, quantity, unitPrice, currency, note, entryDateMillis ->
                viewModel.saveGoodsDeal(
                    existingId = editingGoodsTx?.id,
                    account = account,
                    type = type,
                    goodsName = goodsName,
                    goodsUnit = goodsUnit,
                    quantity = quantity,
                    unitPrice = unitPrice,
                    currency = currency,
                    note = note,
                    entryDateMillis = entryDateMillis
                )
                showGoodsDialog = false
                editingGoodsTx = null
            }
        )
    }

    if (showFxDialog) {
        FxDealDialog(
            strings = strings,
            accounts = accounts,
            transactions = transactions,
            defaultCurrency = defaultCurrency,
            orderedCurrencies = orderedCurrencies,
            fixedAccount = fxFixedAccount,
            onGoToPeopleList = { navigateToPeopleList() },
            onDismiss = { showFxDialog = false },
            onSave = { account, baseCurrency, baseAmount, counterCurrency, rate, multiplyByRate, baseDirection, note, entryDateMillis ->
                viewModel.saveFxDeal(
                    account = account,
                    baseCurrency = baseCurrency,
                    baseAmount = baseAmount,
                    counterCurrency = counterCurrency,
                    rate = rate,
                    multiplyByRate = multiplyByRate,
                    baseDirection = baseDirection,
                    note = note,
                    entryDateMillis = entryDateMillis
                )
                showFxDialog = false
            }
        )
    }

    if (showBankCardDialog) {
        BankCardEditorDialog(
            strings = strings,
            accounts = accounts,
            defaultCurrency = defaultCurrency,
            orderedCurrencies = orderedCurrencies,
            pickedImagePath = pickedCardImagePath,
            initialCard = editingBankCard,
            onPickImageFromGallery = {
                cardPhotoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onGoToPeopleList = { navigateToPeopleList() },
            onDismiss = {
                showBankCardDialog = false
                pickedCardImagePath = null
            },
            onSave = { senderAcc, holderName, cardNumber, bankName, requiredAmount, cur, path, note, regDateMs ->
                viewModel.saveBankCard(
                    existingId = editingBankCard?.id,
                    senderAccount = senderAcc,
                    cardHolderName = holderName,
                    cardNumber = cardNumber,
                    bankName = bankName,
                    requiredAmount = requiredAmount,
                    currency = cur,
                    localImagePath = path,
                    note = note,
                    registrationDateMillis = regDateMs
                )
                showBankCardDialog = false
                pickedCardImagePath = null
            }
        )
    }

    if (showVoucherDialog) {
        VoucherEditorDialog(
            strings = strings,
            accounts = accounts,
            bankCards = bankCards,
            vouchers = vouchers,
            defaultCurrency = defaultCurrency,
            orderedCurrencies = orderedCurrencies,
            initialVoucher = editingVoucher,
            initialBankCard = voucherPresetBankCard,
            onGoToPeopleList = { navigateToPeopleList() },
            onGoToAccountNumbers = {
                navController.navigate(Routes.ACCOUNT_NUMBERS) { launchSingleTop = true }
            },
            onDismiss = {
                showVoucherDialog = false
                voucherPresetBankCard = null
            },
            onSave = { cardSenderAcc, depositorAcc, depositorName, bankCard, bankTag, code, total, paid, currency, status, note, dateMs, postTransfer ->
                viewModel.saveVoucher(
                    existingId = editingVoucher?.id,
                    cardSenderAccount = cardSenderAcc,
                    depositorAccount = depositorAcc,
                    depositorName = depositorName,
                    bankCard = bankCard,
                    bankTag = bankTag,
                    receiptCode = code,
                    totalAmount = total,
                    paidAmount = paid,
                    currency = currency,
                    status = status,
                    note = note,
                    localImagePath = editingVoucher?.localImagePath.orEmpty(),
                    entryDateMillis = dateMs,
                    postBalanceTransfer = postTransfer
                )
                showVoucherDialog = false
                voucherPresetBankCard = null
            }
        )
    }

    if (showInvoiceDialog) {
        InvoiceEditorDialog(
            strings = strings,
            accounts = accounts,
            defaultCurrency = defaultCurrency,
            orderedCurrencies = orderedCurrencies,
            initialInvoice = editingInvoice,
            onGoToPeopleList = { navigateToPeopleList() },
            onDismiss = { showInvoiceDialog = false },
            onSave = { invoiceNumber, account, invoiceType, items, discount, paidAmount, currency, note, dateMs, postToBalance ->
                viewModel.saveInvoice(
                    existingId = editingInvoice?.id,
                    invoiceNumber = invoiceNumber,
                    account = account,
                    invoiceType = invoiceType,
                    items = items,
                    discount = discount,
                    paidAmount = paidAmount,
                    currency = currency,
                    note = note,
                    entryDateMillis = dateMs,
                    postToAccountBalance = postToBalance
                )
                showInvoiceDialog = false
            }
        )
    }

    exportedFile?.let { file ->
        ExportReadyDialog(
            strings = strings,
            exportedFile = file,
            onDismiss = viewModel::clearExportedFile,
            onShare = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = file.mimeType
                    putExtra(Intent.EXTRA_STREAM, file.uri)
                    putExtra(Intent.EXTRA_SUBJECT, file.fileName)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, strings.shareLabel))
            },
            onSaveToDevice = {
                saveDocumentLauncher.launch(file.fileName)
            },
            onOpen = {
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(file.uri, file.mimeType)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try {
                    context.startActivity(viewIntent)
                } catch (_: Exception) {
                    scope.launch {
                        snackbarHostState.showSnackbar(strings.noRecordsFound)
                    }
                }
            }
        )
    }

    activeTutorial?.let { sec ->
        FeatureTutorialDialog(
            section = sec,
            strings = strings,
            onDismiss = {
                activeTutorial = null
                viewModel.markTutorialSeen(sec)
            }
        )
    }
}

private fun mapRouteToTutorialSection(route: String): TutorialSection = when {
    route == Routes.ACCOUNTS -> TutorialSection.PEOPLE
    route == Routes.BALANCES -> TutorialSection.BALANCES
    route == Routes.ACCOUNT_DETAILS || route.startsWith("account_detail") -> TutorialSection.ACCOUNT_DETAILS
    route == Routes.TRANSACTIONS -> TutorialSection.TRANSACTIONS
    route == Routes.VOUCHERS || route == Routes.RECEIPT_GALLERY -> TutorialSection.VOUCHERS
    route == Routes.INVOICES -> TutorialSection.INVOICES
    route == Routes.ACCOUNT_NUMBERS -> TutorialSection.BANK_CARDS
    route == Routes.REPORTS -> TutorialSection.REPORTS
    route == Routes.PROFILE -> TutorialSection.PROFILE
    route == Routes.USER_MANAGEMENT -> TutorialSection.USERS
    route == Routes.CLOUD_SYNC -> TutorialSection.CLOUD_SYNC
    else -> TutorialSection.DASHBOARD
}

@Composable
private fun TelegramFloatingBottomBar(
    strings: AppStrings,
    currentRoute: String,
    onSelectTab: (TopTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .testTag("telegram_bottom_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val tint = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val pillColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(pillColor)
                            .clickable { onSelectTab(tab) }
                            .minimumInteractiveComponentSize()
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("nav_tab_${tab.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.titleSelector(strings),
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = tab.titleSelector(strings),
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

