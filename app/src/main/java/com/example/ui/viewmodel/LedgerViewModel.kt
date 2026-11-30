package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FirestoreProvider
import com.example.data.local.HaresDatabase
import com.example.data.local.UserRole
import com.example.data.model.AccountCategory
import com.example.data.model.BankAccountCard
import com.example.data.model.GoodsUnit
import com.example.data.model.InvoiceLineItem
import com.example.data.model.InvoiceType
import com.example.data.model.LedgerAccount
import com.example.data.model.LedgerCurrency
import com.example.data.model.LedgerInvoice
import com.example.data.model.LedgerTransaction
import com.example.data.model.LedgerVoucher
import com.example.data.model.StaffUser
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.VoucherStatus
import com.example.data.network.ConnectivityObserver
import com.example.data.repository.AuthErrorCode
import com.example.data.repository.AuthResult
import com.example.data.repository.AuthUserRepository
import com.example.data.repository.LedgerRepository
import com.example.export.ExportedFile
import com.example.export.LedgerExportManager
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.Localization
import com.example.ui.components.TutorialSection
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)

class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = appContext.getSharedPreferences("hares_prefs", Context.MODE_PRIVATE)

    private val db = HaresDatabase.getInstance(appContext)
    private val firestore = FirestoreProvider.getDatabase(appContext)
    private val auth = Firebase.auth

    private val authRepo = AuthUserRepository(
        staffUserDao = db.staffUserDao(),
        vaultFile = File(appContext.filesDir, "staff_users_vault.json")
    )
    private val ledgerRepo = LedgerRepository(db, firestore, auth)
    private val connectivityObserver = ConnectivityObserver(appContext)

    private val _currentLanguage = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString("language_code", AppLanguage.KURDISH.code))
    )
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    private val _themeMode = MutableStateFlow(
        ThemeMode.fromRaw(prefs.getString("theme_mode", ThemeMode.SYSTEM.name))
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _colorTheme = MutableStateFlow(
        AppColorTheme.fromRaw(prefs.getString("color_theme", AppColorTheme.EMERALD_GOLD.name))
    )
    val colorTheme: StateFlow<AppColorTheme> = _colorTheme.asStateFlow()

    private val _defaultCurrency = MutableStateFlow(
        LedgerCurrency.fromRaw(prefs.getString("default_currency", LedgerCurrency.DEFAULT_PRIMARY.name))
    )
    val defaultCurrency: StateFlow<LedgerCurrency> = _defaultCurrency.asStateFlow()

    val strings: StateFlow<AppStrings> = _currentLanguage
        .map { Localization.get(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Localization.get(_currentLanguage.value))

    val staffUserCount: StateFlow<Int> = authRepo.observeUserCount()
        .stateIn(viewModelScope, SharingStarted.Eagerly, -1)

    val mainAdminCount: StateFlow<Int> = authRepo.observeMainAdminCount()
        .stateIn(viewModelScope, SharingStarted.Eagerly, -1)

    private val _loggedInStaff = MutableStateFlow<StaffUser?>(null)
    val loggedInStaff: StateFlow<StaffUser?> = _loggedInStaff.asStateFlow()

    private val activeWorkspaceId = _loggedInStaff
        .map { it?.workspaceId?.takeIf { ws -> ws.isNotBlank() } }
        .distinctUntilChanged()

    val allStaffUsers: StateFlow<List<StaffUser>> = _loggedInStaff
        .flatMapLatest { actor ->
            if (actor == null) flowOf(emptyList())
            else authRepo.observeVisibleUsers(actor)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _authError = MutableStateFlow<AuthErrorCode?>(null)
    val authError: StateFlow<AuthErrorCode?> = _authError.asStateFlow()

    private val _isAuthBusy = MutableStateFlow(false)
    val isAuthBusy: StateFlow<Boolean> = _isAuthBusy.asStateFlow()

    private val _firebaseUserEmail = MutableStateFlow(auth.currentUser?.email)
    val firebaseUserEmail: StateFlow<String?> = _firebaseUserEmail.asStateFlow()

    private val _isFirebaseSignedIn = MutableStateFlow(auth.currentUser != null)
    val isFirebaseSignedIn: StateFlow<Boolean> = _isFirebaseSignedIn.asStateFlow()

    val isOnline: StateFlow<Boolean> = connectivityObserver.observeIsOnline()
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val accounts: StateFlow<List<LedgerAccount>> = activeWorkspaceId
        .flatMapLatest { ws -> if (ws == null) flowOf(emptyList()) else ledgerRepo.observeAccounts(ws) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bankCards: StateFlow<List<BankAccountCard>> = activeWorkspaceId
        .flatMapLatest { ws -> if (ws == null) flowOf(emptyList()) else ledgerRepo.observeBankCards(ws) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val transactions: StateFlow<List<LedgerTransaction>> = activeWorkspaceId
        .flatMapLatest { ws -> if (ws == null) flowOf(emptyList()) else ledgerRepo.observeTransactions(ws) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val vouchers: StateFlow<List<LedgerVoucher>> = activeWorkspaceId
        .flatMapLatest { ws -> if (ws == null) flowOf(emptyList()) else ledgerRepo.observeVouchers(ws) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val invoices: StateFlow<List<LedgerInvoice>> = activeWorkspaceId
        .flatMapLatest { ws -> if (ws == null) flowOf(emptyList()) else ledgerRepo.observeInvoices(ws) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val orderedCurrencies: StateFlow<List<LedgerCurrency>> = combine(
        transactions,
        vouchers,
        invoices,
        bankCards
    ) { txs, vchs, invs, cards ->
        val counts = mutableMapOf<LedgerCurrency, Int>()
        txs.forEach { c -> counts[c.safeCurrency] = (counts[c.safeCurrency] ?: 0) + 1 }
        vchs.forEach { c -> counts[c.safeCurrency] = (counts[c.safeCurrency] ?: 0) + 1 }
        invs.forEach { c -> counts[c.safeCurrency] = (counts[c.safeCurrency] ?: 0) + 1 }
        cards.forEach { c -> counts[c.safeCurrency] = (counts[c.safeCurrency] ?: 0) + 1 }
        LedgerCurrency.orderedByUsage(counts)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LedgerCurrency.orderedByUsage(emptyMap()))

    val pendingSyncCount: StateFlow<Int> = activeWorkspaceId
        .flatMapLatest { ws -> if (ws == null) flowOf(0) else ledgerRepo.observePendingSyncCount(ws) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _exportedFile = MutableStateFlow<ExportedFile?>(null)
    val exportedFile: StateFlow<ExportedFile?> = _exportedFile.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private val _seenTutorials = MutableStateFlow(
        prefs.getStringSet("seen_tutorials", emptySet())?.toSet() ?: emptySet()
    )
    val seenTutorials: StateFlow<Set<String>> = _seenTutorials.asStateFlow()

    init {
        val savedStaffId = prefs.getString("logged_staff_id", null)
        viewModelScope.launch {
            authRepo.restoreVaultIfEmpty()
            if (!savedStaffId.isNullOrBlank()) {
                val user = authRepo.getUserById(savedStaffId)
                if (user != null && user.active) {
                    _loggedInStaff.value = user
                } else {
                    prefs.edit().remove("logged_staff_id").apply()
                }
            }
        }
    }

    fun markTutorialSeen(section: TutorialSection) {
        val updated = _seenTutorials.value + section.name
        _seenTutorials.value = updated
        prefs.edit().putStringSet("seen_tutorials", updated).apply()
    }

    fun setLanguage(lang: AppLanguage) {
        _currentLanguage.value = lang
        prefs.edit().putString("language_code", lang.code).apply()
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun setColorTheme(theme: AppColorTheme) {
        _colorTheme.value = theme
        prefs.edit().putString("color_theme", theme.name).apply()
    }

    fun setDefaultCurrency(currency: LedgerCurrency) {
        _defaultCurrency.value = currency
        prefs.edit().putString("default_currency", currency.name).apply()
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun clearUiMessage() {
        _uiMessage.value = null
    }

    fun clearExportedFile() {
        _exportedFile.value = null
    }

    fun setupMainAdmin(username: String, displayName: String, password: String) {
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            when (val res = authRepo.setupMainAdmin(username, displayName, password)) {
                is AuthResult.Success -> {
                    _loggedInStaff.value = res.user
                    prefs.edit().putString("logged_staff_id", res.user.id).apply()
                }
                is AuthResult.Error -> _authError.value = res.code
            }
            _isAuthBusy.value = false
        }
    }

    fun registerPublicAccount(
        username: String,
        displayName: String,
        workspaceName: String,
        password: String,
        confirmPassword: String
    ) {
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            when (
                val res = authRepo.registerPublicAccount(
                    rawUsername = username,
                    rawDisplayName = displayName,
                    rawWorkspaceName = workspaceName,
                    rawPassword = password,
                    confirmPassword = confirmPassword
                )
            ) {
                is AuthResult.Success -> {
                    _loggedInStaff.value = res.user
                    prefs.edit().putString("logged_staff_id", res.user.id).apply()
                }
                is AuthResult.Error -> _authError.value = res.code
            }
            _isAuthBusy.value = false
        }
    }

    fun loginStaff(username: String, password: String) {
        viewModelScope.launch {
            _isAuthBusy.value = true
            _authError.value = null
            when (val res = authRepo.login(username, password)) {
                is AuthResult.Success -> {
                    _loggedInStaff.value = res.user
                    prefs.edit().putString("logged_staff_id", res.user.id).apply()
                }
                is AuthResult.Error -> _authError.value = res.code
            }
            _isAuthBusy.value = false
        }
    }

    fun logoutStaff() {
        _loggedInStaff.value = null
        prefs.edit().remove("logged_staff_id").apply()
    }

    fun createStaffUser(
        username: String,
        displayName: String,
        password: String,
        role: UserRole,
        createIsolatedWorkspace: Boolean = false,
        workspaceName: String = "",
        onComplete: (AuthResult) -> Unit
    ) {
        val actor = _loggedInStaff.value ?: return
        viewModelScope.launch {
            val res = authRepo.createUser(
                actor = actor,
                rawUsername = username,
                rawDisplayName = displayName,
                rawPassword = password,
                role = role,
                createIsolatedWorkspace = createIsolatedWorkspace,
                rawWorkspaceName = workspaceName
            )
            onComplete(res)
        }
    }

    fun updateStaffUser(
        targetId: String,
        displayName: String,
        role: UserRole,
        active: Boolean,
        newPassword: String?,
        workspaceName: String? = null,
        onComplete: (AuthResult) -> Unit
    ) {
        val actor = _loggedInStaff.value ?: return
        viewModelScope.launch {
            val res = authRepo.updateUser(actor, targetId, displayName, role, active, newPassword, workspaceName)
            if (res is AuthResult.Success && res.user.id == actor.id) {
                _loggedInStaff.value = res.user
            }
            onComplete(res)
        }
    }

    fun deleteStaffUser(targetId: String, onComplete: (AuthResult) -> Unit) {
        val actor = _loggedInStaff.value ?: return
        viewModelScope.launch {
            val res = authRepo.deleteUser(actor, targetId)
            onComplete(res)
        }
    }

    fun changeOwnPassword(
        currentPassword: String,
        newPassword: String,
        onComplete: (AuthResult) -> Unit
    ) {
        val actor = _loggedInStaff.value ?: return
        viewModelScope.launch {
            val res = authRepo.changeOwnPassword(actor.id, currentPassword, newPassword)
            if (res is AuthResult.Success) {
                _loggedInStaff.value = res.user
            }
            onComplete(res)
        }
    }

    fun refreshFirebaseAuthState() {
        val user = auth.currentUser
        _isFirebaseSignedIn.value = user != null
        _firebaseUserEmail.value = user?.email
    }

    fun syncNow() {
        val ws = _loggedInStaff.value?.workspaceId ?: return
        if (_isSyncing.value) return
        if (!isOnline.value) return
        if (auth.currentUser == null) return

        viewModelScope.launch {
            _isSyncing.value = true
            _syncMessage.value = null
            val res = ledgerRepo.syncWithFirestore(ws)
            res.onFailure { err ->
                _syncMessage.value = err.localizedMessage ?: "Sync error"
            }.onSuccess {
                _syncMessage.value = strings.value.onlineSyncedBadge
            }
            _isSyncing.value = false
        }
    }

    fun upsertAccount(
        existingId: String?,
        name: String,
        phone: String,
        accountNumber: String,
        category: AccountCategory,
        currency: LedgerCurrency,
        note: String,
        priorBalance: Double = 0.0,
        archived: Boolean = false
    ) {
        val ws = _loggedInStaff.value?.workspaceId ?: "ws_main"
        viewModelScope.launch {
            ledgerRepo.upsertAccount(
                workspaceId = ws,
                existingId = existingId,
                name = name,
                phone = phone,
                accountNumber = accountNumber,
                category = category,
                currency = currency,
                note = note,
                priorBalance = priorBalance,
                archived = archived
            )
            tryAutoSync()
        }
    }

    fun toggleArchiveAccount(accountId: String, archived: Boolean) {
        viewModelScope.launch {
            ledgerRepo.toggleArchiveAccount(accountId, archived)
            tryAutoSync()
        }
    }

    fun deleteAccount(accountId: String) {
        viewModelScope.launch {
            ledgerRepo.deleteAccountWithTransactions(accountId)
            tryAutoSync()
        }
    }

    fun saveBankCard(
        existingId: String?,
        senderAccount: LedgerAccount,
        cardHolderName: String,
        cardNumber: String,
        bankName: String,
        requiredAmount: Double,
        currency: LedgerCurrency,
        localImagePath: String,
        note: String,
        registrationDateMillis: Long
    ) {
        val ws = _loggedInStaff.value?.workspaceId ?: "ws_main"
        viewModelScope.launch {
            ledgerRepo.saveBankCard(
                workspaceId = ws,
                existingId = existingId,
                senderAccount = senderAccount,
                cardHolderName = cardHolderName,
                cardNumber = cardNumber,
                bankName = bankName,
                requiredAmount = requiredAmount,
                currency = currency,
                localImagePath = localImagePath,
                note = note,
                registrationDateMillis = registrationDateMillis
            )
            tryAutoSync()
        }
    }

    fun deleteBankCard(cardId: String) {
        viewModelScope.launch {
            ledgerRepo.deleteBankCard(cardId)
            tryAutoSync()
        }
    }

    fun addTransaction(
        account: LedgerAccount,
        type: TransactionType,
        txCategory: TransactionCategory,
        amount: Double,
        currency: LedgerCurrency,
        note: String,
        entryDateMillis: Long
    ) {
        val ws = _loggedInStaff.value?.workspaceId ?: "ws_main"
        viewModelScope.launch {
            ledgerRepo.addTransaction(ws, account, type, txCategory, amount, currency, note, entryDateMillis)
            tryAutoSync()
        }
    }

    fun saveGoodsDeal(
        existingId: String? = null,
        account: LedgerAccount,
        type: TransactionType,
        goodsName: String,
        goodsUnit: GoodsUnit,
        quantity: Double,
        unitPrice: Double,
        currency: LedgerCurrency,
        note: String,
        entryDateMillis: Long
    ) {
        val ws = _loggedInStaff.value?.workspaceId ?: "ws_main"
        viewModelScope.launch {
            ledgerRepo.saveGoodsTransaction(
                workspaceId = ws,
                existingId = existingId,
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
            tryAutoSync()
        }
    }

    fun saveFxDeal(
        account: LedgerAccount,
        baseCurrency: LedgerCurrency,
        baseAmount: Double,
        counterCurrency: LedgerCurrency,
        rate: Double,
        multiplyByRate: Boolean,
        baseDirection: TransactionType,
        note: String,
        entryDateMillis: Long
    ) {
        val ws = _loggedInStaff.value?.workspaceId ?: "ws_main"
        viewModelScope.launch {
            ledgerRepo.saveFxDeal(
                workspaceId = ws,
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
            tryAutoSync()
        }
    }

    fun updateTransaction(
        existing: LedgerTransaction,
        newType: TransactionType,
        newTxCategory: TransactionCategory,
        newAmount: Double,
        newCurrency: LedgerCurrency,
        newNote: String,
        newDateMillis: Long
    ) {
        viewModelScope.launch {
            ledgerRepo.updateTransaction(existing, newType, newTxCategory, newAmount, newCurrency, newNote, newDateMillis)
            tryAutoSync()
        }
    }

    fun deleteTransaction(tx: LedgerTransaction) {
        viewModelScope.launch {
            ledgerRepo.deleteTransaction(tx)
            tryAutoSync()
        }
    }

    fun saveVoucher(
        existingId: String?,
        cardSenderAccount: LedgerAccount,
        depositorAccount: LedgerAccount?,
        depositorName: String,
        bankCard: BankAccountCard?,
        bankTag: String,
        receiptCode: String,
        totalAmount: Double,
        paidAmount: Double,
        currency: LedgerCurrency,
        status: VoucherStatus,
        note: String,
        localImagePath: String,
        entryDateMillis: Long,
        postBalanceTransfer: Boolean
    ) {
        val ws = _loggedInStaff.value?.workspaceId ?: "ws_main"
        viewModelScope.launch {
            ledgerRepo.saveVoucher(
                workspaceId = ws,
                existingId = existingId,
                cardSenderAccount = cardSenderAccount,
                depositorAccount = depositorAccount,
                depositorName = depositorName,
                bankCard = bankCard,
                bankTag = bankTag,
                receiptCode = receiptCode,
                totalAmount = totalAmount,
                paidAmount = paidAmount,
                currency = currency,
                status = status,
                note = note,
                localImagePath = localImagePath,
                entryDateMillis = entryDateMillis,
                postBalanceTransfer = postBalanceTransfer
            )
            tryAutoSync()
        }
    }

    fun updateVoucherStatus(voucherId: String, status: VoucherStatus) {
        viewModelScope.launch {
            ledgerRepo.updateVoucherStatus(voucherId, status)
            tryAutoSync()
        }
    }

    fun deleteVoucher(voucherId: String) {
        viewModelScope.launch {
            ledgerRepo.deleteVoucher(voucherId)
            tryAutoSync()
        }
    }

    fun saveInvoice(
        existingId: String?,
        invoiceNumber: String,
        account: LedgerAccount,
        invoiceType: InvoiceType,
        items: List<InvoiceLineItem>,
        discount: Double,
        paidAmount: Double,
        currency: LedgerCurrency,
        note: String,
        entryDateMillis: Long,
        postToAccountBalance: Boolean
    ) {
        val ws = _loggedInStaff.value?.workspaceId ?: "ws_main"
        viewModelScope.launch {
            ledgerRepo.saveInvoice(
                workspaceId = ws,
                existingId = existingId,
                invoiceNumber = invoiceNumber,
                account = account,
                invoiceType = invoiceType,
                items = items,
                discount = discount,
                paidAmount = paidAmount,
                currency = currency,
                note = note,
                entryDateMillis = entryDateMillis,
                postToAccountBalance = postToAccountBalance
            )
            tryAutoSync()
        }
    }

    fun deleteInvoice(invoiceId: String) {
        viewModelScope.launch {
            ledgerRepo.deleteInvoice(invoiceId)
            tryAutoSync()
        }
    }

    suspend fun copyPickedImageToInternal(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(appContext.filesDir, "receipts")
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, "receipt_${UUID.randomUUID()}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun generateBalanceCardImage(account: LedgerAccount) {
        viewModelScope.launch {
            _isExporting.value = true
            val file = withContext(Dispatchers.IO) {
                LedgerExportManager.exportBalanceCardImage(
                    context = appContext,
                    account = account,
                    transactions = transactions.value,
                    strings = strings.value,
                    isRtl = _currentLanguage.value.isRtl
                )
            }
            _exportedFile.value = file
            _isExporting.value = false
        }
    }

    fun generateBalanceTotalsCardImage(account: LedgerAccount) {
        viewModelScope.launch {
            _isExporting.value = true
            val file = withContext(Dispatchers.IO) {
                LedgerExportManager.exportBalanceTotalsCardImage(
                    context = appContext,
                    account = account,
                    transactions = transactions.value,
                    strings = strings.value,
                    isRtl = _currentLanguage.value.isRtl
                )
            }
            _exportedFile.value = file
            _isExporting.value = false
        }
    }

    fun generateBalanceTotalsPdf(focusedAccount: LedgerAccount? = null) {
        viewModelScope.launch {
            _isExporting.value = true
            val file = withContext(Dispatchers.IO) {
                LedgerExportManager.exportBalanceTotalsPdf(
                    context = appContext,
                    accounts = accounts.value,
                    transactions = transactions.value,
                    strings = strings.value,
                    isRtl = _currentLanguage.value.isRtl,
                    focusedAccount = focusedAccount
                )
            }
            _exportedFile.value = file
            _isExporting.value = false
        }
    }

    fun generateVoucherImage(voucher: LedgerVoucher) {
        viewModelScope.launch {
            _isExporting.value = true
            val file = withContext(Dispatchers.IO) {
                LedgerExportManager.exportVoucherImage(
                    context = appContext,
                    voucher = voucher,
                    strings = strings.value,
                    isRtl = _currentLanguage.value.isRtl
                )
            }
            _exportedFile.value = file
            _isExporting.value = false
        }
    }

    fun generateInvoiceImage(invoice: LedgerInvoice) {
        viewModelScope.launch {
            _isExporting.value = true
            val acc = accounts.value.firstOrNull { it.id == invoice.accountId }
            val file = withContext(Dispatchers.IO) {
                LedgerExportManager.exportInvoiceImage(
                    context = appContext,
                    invoice = invoice,
                    account = acc,
                    strings = strings.value,
                    isRtl = _currentLanguage.value.isRtl
                )
            }
            _exportedFile.value = file
            _isExporting.value = false
        }
    }

    fun generateInvoicePdf(invoice: LedgerInvoice) {
        viewModelScope.launch {
            _isExporting.value = true
            val acc = accounts.value.firstOrNull { it.id == invoice.accountId }
            val file = withContext(Dispatchers.IO) {
                LedgerExportManager.exportInvoicePdf(
                    context = appContext,
                    invoice = invoice,
                    account = acc,
                    strings = strings.value,
                    isRtl = _currentLanguage.value.isRtl
                )
            }
            _exportedFile.value = file
            _isExporting.value = false
        }
    }

    fun generateInvoiceExcel(invoice: LedgerInvoice) {
        viewModelScope.launch {
            _isExporting.value = true
            val file = withContext(Dispatchers.IO) {
                LedgerExportManager.exportInvoiceExcel(
                    context = appContext,
                    invoice = invoice,
                    strings = strings.value,
                    isRtl = _currentLanguage.value.isRtl
                )
            }
            _exportedFile.value = file
            _isExporting.value = false
        }
    }

    fun generatePdfReport(focusedAccount: LedgerAccount? = null) {
        viewModelScope.launch {
            _isExporting.value = true
            val file = withContext(Dispatchers.IO) {
                LedgerExportManager.exportPdfReport(
                    context = appContext,
                    accounts = accounts.value,
                    transactions = transactions.value,
                    strings = strings.value,
                    isRtl = _currentLanguage.value.isRtl,
                    focusedAccount = focusedAccount
                )
            }
            _exportedFile.value = file
            _isExporting.value = false
        }
    }

    fun generateExcelReport(focusedAccount: LedgerAccount? = null) {
        viewModelScope.launch {
            _isExporting.value = true
            val file = withContext(Dispatchers.IO) {
                LedgerExportManager.exportExcelReport(
                    context = appContext,
                    accounts = accounts.value,
                    transactions = transactions.value,
                    vouchers = vouchers.value,
                    strings = strings.value,
                    isRtl = _currentLanguage.value.isRtl,
                    focusedAccount = focusedAccount
                )
            }
            _exportedFile.value = file
            _isExporting.value = false
        }
    }

    private fun tryAutoSync() {
        if (isOnline.value && auth.currentUser != null) {
            syncNow()
        }
    }
}
