package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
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
import com.example.data.model.computeAccountCurrencyBalances
import com.example.data.model.formatMoney
import com.example.data.model.isCardSelectableForVoucherDate
import com.example.export.ExportedFile
import com.example.i18n.AppStrings
import com.example.i18n.formatTransactionEffectSentence
import com.example.ui.theme.CreditEmerald
import com.example.ui.theme.CreditEmeraldBg
import com.example.ui.theme.DebitCrimson
import com.example.ui.theme.DebitCrimsonBg
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Pure Person Registration ("ڕیزی کەسەکان"):
 * Introduces only Name and Mobile Phone — NEVER locks a person to a single currency.
 * Each person can transact in all 21 currencies + USDT independently.
 */
@Composable
fun AccountEditorDialog(
    strings: AppStrings,
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    initialAccount: LedgerAccount? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        phone: String,
        accountNumber: String,
        category: AccountCategory,
        currency: LedgerCurrency,
        note: String,
        priorBalance: Double,
        archived: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf(initialAccount?.name ?: "") }
    var phone by remember { mutableStateOf(initialAccount?.phone ?: "") }
    var archived by remember { mutableStateOf(initialAccount?.archived ?: false) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialAccount == null) strings.newAccount else strings.editAccount,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.allCurrenciesBadgeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(80)
                        nameError = null
                    },
                    label = { Text("${strings.receiverAccountLabel} *") },
                    isError = nameError != null,
                    supportingText = nameError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(30) },
                    label = { Text(strings.phoneLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_phone_input")
                )

                if (initialAccount != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = strings.archivedLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = archived, onCheckedChange = { archived = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        nameError = strings.loginErrorEmpty
                    } else {
                        onSave(
                            trimmed,
                            phone.trim(),
                            initialAccount?.accountNumber ?: "",
                            initialAccount?.safeCategory ?: AccountCategory.CUSTOMER,
                            initialAccount?.safeCurrency ?: defaultCurrency,
                            initialAccount?.note ?: "",
                            initialAccount?.priorBalance ?: 0.0,
                            archived
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_account_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorDialog(
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    transactions: List<LedgerTransaction> = emptyList(),
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    fixedAccount: LedgerAccount? = null,
    initialTransaction: LedgerTransaction? = null,
    initialType: TransactionType = TransactionType.DEBIT,
    onGoToPeopleList: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (
        account: LedgerAccount,
        type: TransactionType,
        txCategory: TransactionCategory,
        amount: Double,
        currency: LedgerCurrency,
        note: String,
        entryDateMillis: Long
    ) -> Unit
) {
    val sortedAccounts = remember(accounts) {
        accounts.filter { !it.archived }.sortedBy { it.name.lowercase() }
    }
    var selectedAccount by remember(sortedAccounts) {
        mutableStateOf(
            fixedAccount
                ?: initialTransaction?.let { tx -> accounts.firstOrNull { it.id == tx.accountId } }
                ?: sortedAccounts.firstOrNull()
        )
    }

    var type by remember { mutableStateOf(initialTransaction?.safeType ?: initialType) }
    var txCategory by remember {
        mutableStateOf(initialTransaction?.safeTxCategory ?: TransactionCategory.CURRENCY)
    }
    var activeCurrency by remember {
        mutableStateOf(
            initialTransaction?.safeCurrency ?: defaultCurrency
        )
    }
    var amountText by remember {
        mutableStateOf(
            initialTransaction?.amount?.let { amt ->
                if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
            } ?: ""
        )
    }
    var note by remember { mutableStateOf(initialTransaction?.note ?: "") }
    var entryDateMillis by remember {
        mutableLongStateOf(initialTransaction?.entryDateMillis ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialTransaction == null) strings.newTransaction else strings.editTransaction,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (fixedAccount == null && initialTransaction == null) {
                    SearchablePersonPickerField(
                        label = "${strings.receiverAccountLabel} *",
                        strings = strings,
                        accounts = accounts,
                        selectedAccount = selectedAccount,
                        onSelect = { acc ->
                            selectedAccount = acc
                        },
                        onGoToPeopleList = {
                            onDismiss()
                            onGoToPeopleList()
                        },
                        testTagPrefix = "tx_person"
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${strings.receiverAccountLabel}: ${selectedAccount?.name ?: initialTransaction?.accountName ?: ""}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Goods Deal vs Currency Deal separator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TransactionCategory.entries.forEach { cat ->
                        val selected = txCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { txCategory = cat },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (cat == TransactionCategory.GOODS) {
                                        Icons.Rounded.Inventory2
                                    } else {
                                        Icons.Rounded.CurrencyExchange
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(cat.label(strings)) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tx_cat_${cat.name.lowercase()}")
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val isDebit = type == TransactionType.DEBIT
                    Surface(
                        onClick = { type = TransactionType.DEBIT },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDebit) DebitCrimsonBg else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (isDebit) BorderStroke(1.5.dp, DebitCrimson) else null,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tx_type_debit")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = if (isDebit) DebitCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TransactionType.DEBIT.label(strings),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDebit) DebitCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    val isCredit = type == TransactionType.CREDIT
                    Surface(
                        onClick = { type = TransactionType.CREDIT },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCredit) CreditEmeraldBg else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (isCredit) BorderStroke(1.5.dp, CreditEmerald) else null,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tx_type_credit")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = if (isCredit) CreditEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TransactionType.CREDIT.label(strings),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isCredit) CreditEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                CurrencySelectorRow(
                    orderedCurrencies = orderedCurrencies,
                    selectedCurrency = activeCurrency,
                    onSelect = { activeCurrency = it },
                    strings = strings
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = sanitizeDecimalInput(input)
                        amountError = null
                    },
                    label = { Text("${strings.amountLabel} (${activeCurrency.symbol}) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                    isError = amountError != null,
                    supportingText = amountError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_amount_input")
                )

                val quickPresets = when (activeCurrency) {
                    LedgerCurrency.IRR -> listOf(1_000_000.0, 5_000_000.0, 10_000_000.0, 50_000_000.0)
                    LedgerCurrency.IQD -> listOf(10_000.0, 25_000.0, 50_000.0, 100_000.0)
                    else -> listOf(50.0, 100.0, 500.0, 1_000.0)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickPresets.forEach { preset ->
                        val label = when {
                            preset >= 1_000_000.0 -> "+${(preset / 1_000_000).toInt()}M"
                            preset >= 1_000.0 -> "+${(preset / 1_000).toInt()}k"
                            else -> "+${preset.toInt()}"
                        }
                        FilterChip(
                            selected = false,
                            onClick = {
                                val current = amountText.toDoubleOrNull() ?: 0.0
                                val updated = current + preset
                                amountText = if (updated % 1.0 == 0.0) updated.toLong().toString() else updated.toString()
                                amountError = null
                            },
                            label = { Text(label) }
                        )
                    }
                }

                val enteredAmt = (amountText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                if (selectedAccount != null && enteredAmt > 0.0) {
                    val acc = selectedAccount!!
                    val baseExistingNet = computeAccountCurrencyBalances(acc.id, transactions)
                        .firstOrNull { it.currency == activeCurrency }?.netBalance ?: 0.0
                    val adjustedNet = if (initialTransaction != null && initialTransaction.safeCurrency == activeCurrency) {
                        val oldDelta = if (initialTransaction.safeType == TransactionType.DEBIT) initialTransaction.amount else -initialTransaction.amount
                        baseExistingNet - oldDelta
                    } else {
                        baseExistingNet
                    }
                    LiveTransactionEffectBox(
                        personName = acc.name,
                        currency = activeCurrency,
                        amount = enteredAmt,
                        isDebit = type == TransactionType.DEBIT,
                        baselineNetBalance = adjustedNet,
                        strings = strings
                    )
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${strings.dateLabel}: ${dateFormatter.format(Date(entryDateMillis))}")
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(strings.noteLabel) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val acc = selectedAccount
                    val parsed = amountText.toDoubleOrNull()
                    when {
                        acc == null -> amountError = strings.noRecordsFound
                        parsed == null || parsed <= 0.0 -> amountError = strings.amountLabel
                        else -> onSave(acc, type, txCategory, parsed, activeCurrency, note.trim(), entryDateMillis)
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_tx_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = entryDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { entryDateMillis = it }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.saveLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancelLabel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoucherEditorDialog(
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    bankCards: List<BankAccountCard>,
    vouchers: List<LedgerVoucher> = emptyList(),
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    initialVoucher: LedgerVoucher? = null,
    initialBankCard: BankAccountCard? = null,
    onGoToPeopleList: () -> Unit = {},
    onGoToAccountNumbers: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (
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
        entryDateMillis: Long,
        postBalanceTransfer: Boolean
    ) -> Unit
) {
    val sortedAccounts = remember(accounts) {
        accounts.filter { !it.archived }.sortedBy { it.name.lowercase() }
    }
    var selectedDepositor by remember(sortedAccounts) {
        mutableStateOf(
            initialVoucher?.let { v ->
                accounts.firstOrNull { it.id == v.depositorAccountId }
            } ?: sortedAccounts.firstOrNull()
        )
    }
    var entryDateMillis by remember {
        mutableLongStateOf(initialVoucher?.entryDateMillis ?: System.currentTimeMillis())
    }
    val selectableBankCards = remember(bankCards, vouchers, entryDateMillis, initialVoucher?.bankCardId) {
        bankCards.filter { card ->
            isCardSelectableForVoucherDate(
                card = card,
                vouchers = vouchers,
                selectedVoucherDateMillis = entryDateMillis,
                editingBankCardId = initialVoucher?.bankCardId
            )
        }
    }
    var selectedBankCard by remember(bankCards, initialBankCard, initialVoucher) {
        mutableStateOf(
            initialBankCard
                ?: initialVoucher?.let { v -> bankCards.firstOrNull { it.id == v.bankCardId } }
                ?: selectableBankCards.firstOrNull()
        )
    }
    LaunchedEffect(selectableBankCards) {
        if (initialVoucher == null && initialBankCard == null) {
            val current = selectedBankCard
            if (current == null || selectableBankCards.none { it.id == current.id }) {
                selectedBankCard = selectableBankCards.firstOrNull()
            }
        }
    }
    var receiptCode by remember { mutableStateOf(initialVoucher?.receiptCode ?: "") }
    var amountText by remember {
        mutableStateOf(
            initialVoucher?.paidAmount?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: initialVoucher?.totalAmount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var currency by remember {
        mutableStateOf(
            initialVoucher?.safeCurrency
                ?: initialBankCard?.safeCurrency
                ?: selectedBankCard?.safeCurrency
                ?: defaultCurrency
        )
    }
    var status by remember { mutableStateOf(initialVoucher?.safeStatus ?: VoucherStatus.APPROVED) }
    var note by remember { mutableStateOf(initialVoucher?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var postBalanceTransfer by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialVoucher == null) strings.newVoucher else strings.editLabel,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Depositor ("تێکەری پارەکە") from ڕیزی کەسەکان (name-only searchable)
                SearchablePersonPickerField(
                    label = "${strings.depositorPersonLabel} *",
                    strings = strings,
                    accounts = accounts,
                    selectedAccount = selectedDepositor,
                    onSelect = { selectedDepositor = it },
                    onGoToPeopleList = {
                        onDismiss()
                        onGoToPeopleList()
                    },
                    testTagPrefix = "voucher_depositor"
                )

                // 2. Bank Card Holder ("ناوی خاوەن حساب") from ژمارە حسابەکان
                SearchableBankCardPickerField(
                    label = "${strings.cardHolderNameLabel} *",
                    strings = strings,
                    bankCards = selectableBankCards,
                    selectedCard = selectedBankCard,
                    onSelect = { card ->
                        selectedBankCard = card
                        currency = card.safeCurrency
                    },
                    onGoToAccountNumbers = {
                        onDismiss()
                        onGoToAccountNumbers()
                    },
                    testTagPrefix = "voucher_card_holder"
                )

                OutlinedTextField(
                    value = receiptCode,
                    onValueChange = { receiptCode = it.take(60) },
                    label = { Text(strings.trackingCodeLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voucher_tracking_code_input")
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = sanitizeDecimalInput(it)
                        errorMsg = null
                    },
                    label = { Text("${strings.amountLabel} (${currency.symbol}) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voucher_amount_input")
                )

                CurrencySelectorRow(
                    orderedCurrencies = orderedCurrencies,
                    selectedCurrency = currency,
                    onSelect = { currency = it },
                    strings = strings
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${strings.dateLabel}: ${dateFormatter.format(Date(entryDateMillis))}")
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VoucherStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label(strings)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(strings.noteLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.postToAccountBalanceLabel,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = postBalanceTransfer, onCheckedChange = { postBalanceTransfer = it })
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val card = selectedBankCard
                    val dep = selectedDepositor
                    val cardSenderAcc = card?.let { c -> accounts.firstOrNull { it.id == c.senderAccountId } }
                        ?: initialVoucher?.let { v -> accounts.firstOrNull { it.id == v.accountId } }
                    val amt = amountText.toDoubleOrNull()
                    when {
                        dep == null -> errorMsg = strings.selectRegisteredPersonPrompt
                        card == null && cardSenderAcc == null -> errorMsg = strings.addBankCardPrompt
                        cardSenderAcc == null -> errorMsg = strings.selectRegisteredPersonPrompt
                        amt == null || amt <= 0.0 -> errorMsg = strings.amountLabel
                        else -> onSave(
                            cardSenderAcc,
                            dep,
                            dep.name,
                            card,
                            card?.bankName ?: initialVoucher?.bankTag.orEmpty(),
                            receiptCode,
                            amt,
                            amt,
                            currency,
                            status,
                            note,
                            entryDateMillis,
                            postBalanceTransfer
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_voucher_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = entryDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { entryDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelLabel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserEditorDialog(
    strings: AppStrings,
    actorRole: UserRole,
    actorWorkspaceName: String = "",
    initialUser: StaffUser? = null,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onSave: (
        username: String,
        displayName: String,
        password: String,
        role: UserRole,
        active: Boolean,
        createIsolatedWorkspace: Boolean,
        workspaceName: String
    ) -> Unit
) {
    var username by remember { mutableStateOf(initialUser?.username ?: "") }
    var displayName by remember { mutableStateOf(initialUser?.displayName ?: "") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var createIsolatedWorkspace by remember { mutableStateOf(false) }
    var workspaceName by remember { mutableStateOf(initialUser?.workspaceName ?: "") }
    var role by remember {
        mutableStateOf(
            initialUser?.role?.takeUnless { it == UserRole.MAIN_ADMIN } ?: UserRole.USER
        )
    }
    var active by remember { mutableStateOf(initialUser?.active ?: true) }
    var localError by remember { mutableStateOf<String?>(null) }

    val availableRoles = listOf(UserRole.USER, UserRole.CO_ADMIN)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialUser == null) strings.addUserButton else strings.editLabel,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (actorRole == UserRole.MAIN_ADMIN && initialUser == null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !createIsolatedWorkspace,
                            onClick = { createIsolatedWorkspace = false },
                            label = { Text(strings.myAccountantsLabel) },
                            modifier = Modifier.testTag("user_mode_my_staff")
                        )
                        FilterChip(
                            selected = createIsolatedWorkspace,
                            onClick = {
                                createIsolatedWorkspace = true
                                role = UserRole.CO_ADMIN
                            },
                            label = { Text(strings.createWorkspaceOwnerLabel) },
                            modifier = Modifier.testTag("user_mode_isolated_owner")
                        )
                    }
                    if (createIsolatedWorkspace) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.isolatedWorkspaceDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        OutlinedTextField(
                            value = workspaceName,
                            onValueChange = { workspaceName = it.take(60) },
                            label = { Text(strings.workspaceNameLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("staff_workspace_name_input")
                        )
                    }
                } else if (actorRole == UserRole.MAIN_ADMIN && initialUser != null && initialUser.workspaceId != "ws_main") {
                    OutlinedTextField(
                        value = workspaceName,
                        onValueChange = { workspaceName = it.take(60) },
                        label = { Text(strings.workspaceNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(strings.displayNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        localError = null
                    },
                    enabled = initialUser == null,
                    label = { Text("${strings.usernameLabel} *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_username_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        localError = null
                    },
                    label = {
                        Text(
                            if (initialUser == null) "${strings.passwordLabel} *" else "${strings.passwordLabel} (${strings.editLabel})"
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) strings.hidePasswordDesc else strings.showPasswordDesc
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_password_input")
                )

                if (actorRole == UserRole.CO_ADMIN && actorWorkspaceName.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = actorWorkspaceName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (!createIsolatedWorkspace && initialUser?.role != UserRole.MAIN_ADMIN) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableRoles.forEach { r ->
                            val label = when (r) {
                                UserRole.MAIN_ADMIN -> strings.roleMainAdmin
                                UserRole.CO_ADMIN -> strings.createWorkspaceAdminLabel
                                UserRole.USER -> strings.roleAccountant
                            }
                            FilterChip(
                                selected = role == r,
                                onClick = { role = r },
                                label = { Text(label) },
                                modifier = Modifier.testTag("user_role_chip_${r.name.lowercase()}")
                            )
                        }
                    }
                }

                if (initialUser != null && initialUser.role != UserRole.MAIN_ADMIN) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.statusApproved, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }

                val msg = localError ?: errorMessage
                if (!msg.isNullOrBlank()) {
                    Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (initialUser == null && (username.isBlank() || password.isBlank())) {
                        localError = strings.loginErrorEmpty
                    } else {
                        val effectiveRole = when {
                            createIsolatedWorkspace -> UserRole.CO_ADMIN
                            else -> if (role == UserRole.MAIN_ADMIN) UserRole.CO_ADMIN else role
                        }
                        onSave(
                            username,
                            displayName,
                            password,
                            effectiveRole,
                            active,
                            createIsolatedWorkspace,
                            workspaceName
                        )
                    }
                },
                modifier = Modifier.testTag("staff_save_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )
}

@Composable
fun ExportReadyDialog(
    strings: AppStrings,
    exportedFile: ExportedFile,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onSaveToDevice: () -> Unit,
    onOpen: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = CreditEmerald,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = exportedFile.fileName,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onShare,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("export_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.shareLabel)
                }
                OutlinedButton(
                    onClick = onSaveToDevice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("export_save_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.saveToDeviceLabel)
                }
                OutlinedButton(
                    onClick = onOpen,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("export_open_button")
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.openLabel)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeLabel)
            }
        }
    )
}

private data class EditableInvoiceRow(
    var name: String,
    var qtyText: String,
    var priceText: String
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InvoiceEditorDialog(
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    initialInvoice: LedgerInvoice? = null,
    onGoToPeopleList: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val sortedAccounts = remember(accounts) {
        accounts.filter { !it.archived }.sortedBy { it.name.lowercase() }
    }
    var selectedAccount by remember(sortedAccounts) {
        mutableStateOf(
            initialInvoice?.let { inv -> accounts.firstOrNull { it.id == inv.accountId } }
                ?: sortedAccounts.firstOrNull()
        )
    }

    var invoiceNumber by remember {
        mutableStateOf(
            initialInvoice?.invoiceNumber ?: "INV-${(System.currentTimeMillis() % 90000) + 1000}"
        )
    }
    var invoiceType by remember { mutableStateOf(initialInvoice?.safeType ?: InvoiceType.SALE) }
    var currency by remember {
        mutableStateOf(initialInvoice?.safeCurrency ?: defaultCurrency)
    }

    val itemRows = remember {
        mutableStateListOf<EditableInvoiceRow>().apply {
            val existing = initialInvoice?.parsedItems.orEmpty()
            if (existing.isEmpty()) {
                add(EditableInvoiceRow("", "1", ""))
            } else {
                existing.forEach {
                    add(
                        EditableInvoiceRow(
                            name = it.name,
                            qtyText = if (it.quantity % 1.0 == 0.0) it.quantity.toLong().toString() else it.quantity.toString(),
                            priceText = if (it.unitPrice % 1.0 == 0.0) it.unitPrice.toLong().toString() else it.unitPrice.toString()
                        )
                    )
                }
            }
        }
    }
    // Recomposition counter for item edits inside mutableStateListOf rows
    var itemVersion by remember { mutableLongStateOf(0L) }

    var discountText by remember {
        mutableStateOf(
            initialInvoice?.discount?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var paidText by remember {
        mutableStateOf(
            initialInvoice?.paidAmount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var note by remember { mutableStateOf(initialInvoice?.note ?: "") }
    var entryDateMillis by remember {
        mutableLongStateOf(initialInvoice?.entryDateMillis ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var postToAccount by remember { mutableStateOf(initialInvoice == null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val parsedItems = remember(itemVersion, itemRows.size) {
        itemRows.mapNotNull { row ->
            val q = row.qtyText.toDoubleOrNull() ?: 0.0
            val p = row.priceText.toDoubleOrNull() ?: 0.0
            if (row.name.isNotBlank() && q > 0.0 && p >= 0.0) {
                InvoiceLineItem(row.name.trim(), q, p)
            } else null
        }
    }
    val subtotal = parsedItems.sumOf { it.lineTotal }
    val discountVal = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val totalVal = (subtotal - discountVal).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialInvoice == null) strings.newInvoice else "${strings.editLabel} #${initialInvoice.invoiceNumber}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Searchable Name-Only Selector connected to ڕیزی کەسەکان
                SearchablePersonPickerField(
                    label = "${strings.receiverAccountLabel} *",
                    strings = strings,
                    accounts = accounts,
                    selectedAccount = selectedAccount,
                    onSelect = { acc ->
                        selectedAccount = acc
                    },
                    onGoToPeopleList = {
                        onDismiss()
                        onGoToPeopleList()
                    },
                    testTagPrefix = "invoice_person"
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    InvoiceType.entries.forEach { t ->
                        val isSale = t == InvoiceType.SALE
                        val selected = invoiceType == t
                        FilterChip(
                            selected = selected,
                            onClick = { invoiceType = t },
                            label = {
                                Text(
                                    text = t.label(strings),
                                    color = if (selected) {
                                        if (isSale) CreditEmerald else DebitCrimson
                                    } else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = invoiceNumber,
                    onValueChange = { invoiceNumber = it.take(40) },
                    label = { Text(strings.invoiceNumberLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                itemRows.forEachIndexed { idx, row ->
                    var localName by remember(row, idx) { mutableStateOf(row.name) }
                    var localQty by remember(row, idx) { mutableStateOf(row.qtyText) }
                    var localPrice by remember(row, idx) { mutableStateOf(row.priceText) }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "#${idx + 1} ${strings.itemNameLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (itemRows.size > 1) {
                                    IconButton(
                                        onClick = {
                                            itemRows.removeAt(idx)
                                            itemVersion++
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.deleteLabel,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = localName,
                                onValueChange = {
                                    localName = it.take(60)
                                    row.name = localName
                                    itemVersion++
                                    errorMsg = null
                                },
                                label = { Text(strings.itemNameLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_item_name_$idx")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = localQty,
                                    onValueChange = {
                                        localQty = sanitizeDecimalInput(it)
                                        row.qtyText = localQty
                                        itemVersion++
                                    },
                                    label = { Text(strings.quantityLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.9f)
                                )
                                OutlinedTextField(
                                    value = localPrice,
                                    onValueChange = {
                                        localPrice = sanitizeDecimalInput(it)
                                        row.priceText = localPrice
                                        itemVersion++
                                        errorMsg = null
                                    },
                                    label = { Text(strings.unitPriceLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("invoice_item_price_$idx")
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        itemRows.add(EditableInvoiceRow("", "1", ""))
                        itemVersion++
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.addItemLabel)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = sanitizeDecimalInput(it) },
                        label = { Text(strings.discountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = sanitizeDecimalInput(it) },
                        label = { Text(strings.paidAmountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${strings.subtotalLabel}: ${formatMoney(subtotal, currency)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "${strings.amountLabel}: ${formatMoney(totalVal, currency)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (invoiceType == InvoiceType.SALE) CreditEmerald else DebitCrimson
                        )
                    }
                }

                CurrencySelectorRow(
                    orderedCurrencies = orderedCurrencies,
                    selectedCurrency = currency,
                    onSelect = { currency = it },
                    strings = strings
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${strings.dateLabel}: ${dateFormatter.format(Date(entryDateMillis))}")
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(strings.noteLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (initialInvoice == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.postToAccountBalanceLabel,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = postToAccount, onCheckedChange = { postToAccount = it })
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val acc = selectedAccount
                    val validItems = parsedItems
                    when {
                        acc == null -> errorMsg = strings.selectRegisteredPersonPrompt
                        validItems.isEmpty() || totalVal <= 0.0 -> errorMsg = strings.itemNameLabel
                        else -> {
                            val paid = (paidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalVal)
                            onSave(
                                invoiceNumber,
                                acc,
                                invoiceType,
                                validItems,
                                discountVal,
                                paid,
                                currency,
                                note,
                                entryDateMillis,
                                postToAccount
                            )
                        }
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_invoice_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = entryDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { entryDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelLabel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankCardEditorDialog(
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    pickedImagePath: String?,
    initialCard: BankAccountCard? = null,
    onPickImageFromGallery: () -> Unit,
    onGoToPeopleList: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        senderAccount: LedgerAccount,
        cardHolderName: String,
        cardNumber: String,
        bankName: String,
        requiredAmount: Double,
        currency: LedgerCurrency,
        localImagePath: String,
        note: String,
        registrationDateMillis: Long
    ) -> Unit
) {
    val sortedAccounts = remember(accounts) {
        accounts.filter { !it.archived }.sortedBy { it.name.lowercase() }
    }
    var selectedSender by remember(sortedAccounts) {
        mutableStateOf(
            initialCard?.let { c -> accounts.firstOrNull { it.id == c.senderAccountId } }
                ?: sortedAccounts.firstOrNull()
        )
    }
    var cardHolderName by remember { mutableStateOf(initialCard?.cardHolderName ?: "") }
    var cardNumber by remember { mutableStateOf(initialCard?.cardNumber ?: "") }
    var bankName by remember { mutableStateOf(initialCard?.bankName ?: "") }
    var requiredAmountText by remember {
        mutableStateOf(
            initialCard?.requiredAmount?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var currency by remember { mutableStateOf(initialCard?.safeCurrency ?: defaultCurrency) }
    var note by remember { mutableStateOf(initialCard?.note ?: "") }
    var registrationDateMillis by remember {
        mutableLongStateOf(initialCard?.registrationDateMillis?.takeIf { it > 0L } ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val effectiveImagePath = pickedImagePath?.takeIf { it.isNotBlank() } ?: initialCard?.localImagePath.orEmpty()
    val hasImage = effectiveImagePath.isNotBlank() && File(effectiveImagePath).exists()
    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialCard == null) strings.newBankCardLabel else strings.editBankCardLabel,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onPickImageFromGallery() },
                    contentAlignment = Alignment.Center
                ) {
                    if (hasImage) {
                        AsyncImage(
                            model = File(effectiveImagePath),
                            contentDescription = strings.uploadCardImageLabel,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = strings.uploadCardImageLabel,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = strings.uploadCardImageLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                SearchablePersonPickerField(
                    label = "${strings.cardSentByLabel} *",
                    strings = strings,
                    accounts = accounts,
                    selectedAccount = selectedSender,
                    onSelect = { acc ->
                        selectedSender = acc
                    },
                    onGoToPeopleList = {
                        onDismiss()
                        onGoToPeopleList()
                    },
                    testTagPrefix = "bank_card_sender"
                )

                OutlinedTextField(
                    value = cardHolderName,
                    onValueChange = {
                        cardHolderName = it.take(80)
                        errorMsg = null
                    },
                    label = { Text("${strings.cardHolderNameLabel} *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_card_holder_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it.take(40) },
                        label = { Text(strings.bankNameLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cardNumber,
                        onValueChange = { cardNumber = it.take(40) },
                        label = { Text(strings.cardNumberOptionalLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                OutlinedTextField(
                    value = requiredAmountText,
                    onValueChange = {
                        requiredAmountText = sanitizeDecimalInput(it)
                        errorMsg = null
                    },
                    label = { Text("${strings.requiredAmountLabel} (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_card_required_amount_input")
                )

                CurrencySelectorRow(
                    orderedCurrencies = orderedCurrencies,
                    selectedCurrency = currency,
                    onSelect = { currency = it },
                    strings = strings
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${strings.cardRegistrationDateLabel}: ${dateFormatter.format(Date(registrationDateMillis))}")
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(strings.noteLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sender = selectedSender
                    val holder = cardHolderName.trim()
                    val required = requiredAmountText.toDoubleOrNull() ?: 0.0
                    when {
                        sender == null -> errorMsg = strings.selectRegisteredPersonPrompt
                        holder.isEmpty() -> errorMsg = strings.cardHolderNameLabel
                        else -> onSave(
                            sender,
                            holder,
                            cardNumber.trim(),
                            bankName.trim(),
                            required,
                            currency,
                            effectiveImagePath,
                            note.trim(),
                            registrationDateMillis
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_bank_card_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = registrationDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { registrationDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelLabel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

/**
 * Goods Deal Dialog ("بەشێک بۆ مامەڵەی کاڵا"):
 * Supports Unit (Piece / Kilo), quantity, unit price, and selected currency with live total calculation.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoodsDealDialog(
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    transactions: List<LedgerTransaction> = emptyList(),
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    fixedAccount: LedgerAccount? = null,
    initialTransaction: LedgerTransaction? = null,
    initialType: TransactionType = TransactionType.DEBIT,
    onGoToPeopleList: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (
        account: LedgerAccount,
        type: TransactionType,
        goodsName: String,
        goodsUnit: GoodsUnit,
        quantity: Double,
        unitPrice: Double,
        currency: LedgerCurrency,
        note: String,
        entryDateMillis: Long
    ) -> Unit
) {
    val sortedAccounts = remember(accounts) {
        accounts.filter { !it.archived }.sortedBy { it.name.lowercase() }
    }
    var selectedAccount by remember(sortedAccounts) {
        mutableStateOf(
            fixedAccount
                ?: initialTransaction?.let { tx -> accounts.firstOrNull { it.id == tx.accountId } }
                ?: sortedAccounts.firstOrNull()
        )
    }
    var type by remember { mutableStateOf(initialTransaction?.safeType ?: initialType) }
    var goodsName by remember { mutableStateOf(initialTransaction?.goodsName ?: "") }
    var goodsUnit by remember { mutableStateOf(initialTransaction?.safeGoodsUnit ?: GoodsUnit.PIECE) }
    var quantityText by remember {
        mutableStateOf(
            initialTransaction?.goodsQuantity?.takeIf { it > 0.0 }?.let { q ->
                if (q % 1.0 == 0.0) q.toLong().toString() else q.toString()
            } ?: "1"
        )
    }
    var unitPriceText by remember {
        mutableStateOf(
            initialTransaction?.goodsUnitPrice?.takeIf { it > 0.0 }?.let { p ->
                if (p % 1.0 == 0.0) p.toLong().toString() else p.toString()
            } ?: ""
        )
    }
    var activeCurrency by remember {
        mutableStateOf(initialTransaction?.safeCurrency ?: defaultCurrency)
    }
    var note by remember { mutableStateOf(initialTransaction?.note ?: "") }
    var entryDateMillis by remember {
        mutableLongStateOf(initialTransaction?.entryDateMillis ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val qtyVal = (quantityText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val unitPriceVal = (unitPriceText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val totalVal = qtyVal * unitPriceVal

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.goodsDealLabel,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (fixedAccount == null && initialTransaction == null) {
                    SearchablePersonPickerField(
                        label = "${strings.receiverAccountLabel} *",
                        strings = strings,
                        accounts = accounts,
                        selectedAccount = selectedAccount,
                        onSelect = { selectedAccount = it },
                        onGoToPeopleList = {
                            onDismiss()
                            onGoToPeopleList()
                        },
                        testTagPrefix = "goods_person"
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${strings.receiverAccountLabel}: ${selectedAccount?.name ?: initialTransaction?.accountName ?: ""}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val isDebit = type == TransactionType.DEBIT
                    Surface(
                        onClick = { type = TransactionType.DEBIT },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDebit) DebitCrimsonBg else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (isDebit) BorderStroke(1.5.dp, DebitCrimson) else null,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("goods_type_debit")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = if (isDebit) DebitCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TransactionType.DEBIT.label(strings),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDebit) DebitCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    val isCredit = type == TransactionType.CREDIT
                    Surface(
                        onClick = { type = TransactionType.CREDIT },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCredit) CreditEmeraldBg else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (isCredit) BorderStroke(1.5.dp, CreditEmerald) else null,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("goods_type_credit")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = if (isCredit) CreditEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TransactionType.CREDIT.label(strings),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isCredit) CreditEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = goodsName,
                    onValueChange = {
                        goodsName = it.take(80)
                        errorMsg = null
                    },
                    label = { Text("${strings.itemNameLabel} *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goods_name_input")
                )

                Text(text = strings.goodsUnitLabel, style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GoodsUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = goodsUnit == unit,
                            onClick = { goodsUnit = unit },
                            label = { Text(unit.label(strings)) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goods_unit_${unit.name.lowercase()}")
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = {
                            quantityText = sanitizeDecimalInput(it)
                            errorMsg = null
                        },
                        label = { Text("${strings.quantityLabel} (${goodsUnit.label(strings)}) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("goods_quantity_input")
                    )
                    OutlinedTextField(
                        value = unitPriceText,
                        onValueChange = {
                            unitPriceText = sanitizeDecimalInput(it)
                            errorMsg = null
                        },
                        label = { Text("${strings.unitPriceLabel} (${activeCurrency.symbol}) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("goods_unit_price_input")
                    )
                }

                CurrencySelectorRow(
                    orderedCurrencies = orderedCurrencies,
                    selectedCurrency = activeCurrency,
                    onSelect = { activeCurrency = it },
                    strings = strings
                )

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.calculatedTotalLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = formatMoney(totalVal, activeCurrency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (type == TransactionType.DEBIT) DebitCrimson else CreditEmerald
                        )
                    }
                }

                if (selectedAccount != null && totalVal > 0.0) {
                    val acc = selectedAccount!!
                    val baseExistingNet = computeAccountCurrencyBalances(acc.id, transactions)
                        .firstOrNull { it.currency == activeCurrency }?.netBalance ?: 0.0
                    val adjustedNet = if (initialTransaction != null && initialTransaction.safeCurrency == activeCurrency) {
                        val oldDelta = if (initialTransaction.safeType == TransactionType.DEBIT) initialTransaction.amount else -initialTransaction.amount
                        baseExistingNet - oldDelta
                    } else {
                        baseExistingNet
                    }
                    LiveTransactionEffectBox(
                        personName = acc.name,
                        currency = activeCurrency,
                        amount = totalVal,
                        isDebit = type == TransactionType.DEBIT,
                        baselineNetBalance = adjustedNet,
                        strings = strings
                    )
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${strings.dateLabel}: ${dateFormatter.format(Date(entryDateMillis))}")
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(strings.noteLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val acc = selectedAccount
                    val trimmedName = goodsName.trim()
                    when {
                        acc == null -> errorMsg = strings.selectRegisteredPersonPrompt
                        trimmedName.isEmpty() -> errorMsg = strings.itemNameLabel
                        qtyVal <= 0.0 -> errorMsg = strings.quantityLabel
                        unitPriceVal <= 0.0 -> errorMsg = strings.unitPriceLabel
                        else -> onSave(
                            acc,
                            type,
                            trimmedName,
                            goodsUnit,
                            qtyVal,
                            unitPriceVal,
                            activeCurrency,
                            note.trim(),
                            entryDateMillis
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_goods_deal_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = entryDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { entryDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelLabel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

/**
 * Currency Exchange (FX) Rate Deal Dialog ("بەشێک بۆ مامەڵەی دراو بە پێی ڕەیت/نرخ"):
 * Atomically posts two opposite ledger entries across Base and Target currencies so each currency's
 * balance stays cleanly separated and reconciled.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FxDealDialog(
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    transactions: List<LedgerTransaction> = emptyList(),
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    fixedAccount: LedgerAccount? = null,
    onGoToPeopleList: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (
        account: LedgerAccount,
        baseCurrency: LedgerCurrency,
        baseAmount: Double,
        counterCurrency: LedgerCurrency,
        rate: Double,
        multiplyByRate: Boolean,
        baseDirection: TransactionType,
        note: String,
        entryDateMillis: Long
    ) -> Unit
) {
    val sortedAccounts = remember(accounts) {
        accounts.filter { !it.archived }.sortedBy { it.name.lowercase() }
    }
    var selectedAccount by remember(sortedAccounts) {
        mutableStateOf(fixedAccount ?: sortedAccounts.firstOrNull())
    }
    var baseCurrency by remember { mutableStateOf(LedgerCurrency.USD) }
    var counterCurrency by remember {
        mutableStateOf(
            if (defaultCurrency != LedgerCurrency.USD) defaultCurrency else LedgerCurrency.IRR
        )
    }
    var baseDirection by remember { mutableStateOf(TransactionType.DEBIT) }
    var baseAmountText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("") }
    var multiplyByRate by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    var entryDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val baseVal = (baseAmountText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val rateVal = (rateText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val counterVal = when {
        baseVal <= 0.0 || rateVal <= 0.0 -> 0.0
        multiplyByRate -> baseVal * rateVal
        else -> baseVal / rateVal
    }
    val counterDirection = if (baseDirection == TransactionType.DEBIT) {
        TransactionType.CREDIT
    } else {
        TransactionType.DEBIT
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.fxDealSectionTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (fixedAccount == null) {
                    SearchablePersonPickerField(
                        label = "${strings.receiverAccountLabel} *",
                        strings = strings,
                        accounts = accounts,
                        selectedAccount = selectedAccount,
                        onSelect = { selectedAccount = it },
                        onGoToPeopleList = {
                            onDismiss()
                            onGoToPeopleList()
                        },
                        testTagPrefix = "fx_person"
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${strings.receiverAccountLabel}: ${fixedAccount.name}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = baseDirection == TransactionType.DEBIT,
                        onClick = { baseDirection = TransactionType.DEBIT },
                        label = { Text(strings.fxBaseDebitLabel) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fx_dir_debit")
                    )
                    FilterChip(
                        selected = baseDirection == TransactionType.CREDIT,
                        onClick = { baseDirection = TransactionType.CREDIT },
                        label = { Text(strings.fxBaseCreditLabel) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fx_dir_credit")
                    )
                }

                Text(text = strings.baseCurrencyLabel, style = MaterialTheme.typography.labelLarge)
                CurrencySelectorRow(
                    orderedCurrencies = orderedCurrencies,
                    selectedCurrency = baseCurrency,
                    onSelect = {
                        baseCurrency = it
                        errorMsg = null
                    },
                    strings = strings
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = baseAmountText,
                        onValueChange = {
                            baseAmountText = sanitizeDecimalInput(it)
                            errorMsg = null
                        },
                        label = { Text("${strings.amountLabel} (${baseCurrency.symbol}) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fx_base_amount_input")
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = {
                            rateText = sanitizeDecimalInput(it)
                            errorMsg = null
                        },
                        label = { Text("${strings.exchangeRateLabel} *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fx_rate_input")
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = multiplyByRate,
                        onClick = { multiplyByRate = true },
                        label = { Text(strings.fxMultiplyRateLabel) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fx_op_multiply")
                    )
                    FilterChip(
                        selected = !multiplyByRate,
                        onClick = { multiplyByRate = false },
                        label = { Text(strings.fxDivideRateLabel) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fx_op_divide")
                    )
                }

                Text(text = strings.targetCurrencyLabel, style = MaterialTheme.typography.labelLarge)
                CurrencySelectorRow(
                    orderedCurrencies = orderedCurrencies,
                    selectedCurrency = counterCurrency,
                    onSelect = {
                        counterCurrency = it
                        errorMsg = null
                    },
                    strings = strings
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.fxCounterAmountLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${baseCurrency.code} (${baseDirection.label(strings)})",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = formatMoney(baseVal, baseCurrency),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (baseDirection == TransactionType.DEBIT) DebitCrimson else CreditEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${counterCurrency.code} (${counterDirection.label(strings)})",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = formatMoney(counterVal, counterCurrency),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (counterDirection == TransactionType.DEBIT) DebitCrimson else CreditEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (selectedAccount != null && (baseVal > 0.0 || counterVal > 0.0)) {
                    val acc = selectedAccount!!
                    val accBalances = computeAccountCurrencyBalances(acc.id, transactions)
                    val baseExisting = accBalances.firstOrNull { it.currency == baseCurrency }?.netBalance ?: 0.0
                    val counterExisting = accBalances.firstOrNull { it.currency == counterCurrency }?.netBalance ?: 0.0
                    if (baseVal > 0.0) {
                        LiveTransactionEffectBox(
                            personName = acc.name,
                            currency = baseCurrency,
                            amount = baseVal,
                            isDebit = baseDirection == TransactionType.DEBIT,
                            baselineNetBalance = baseExisting,
                            strings = strings
                        )
                    }
                    if (counterVal > 0.0 && baseCurrency != counterCurrency) {
                        LiveTransactionEffectBox(
                            personName = acc.name,
                            currency = counterCurrency,
                            amount = counterVal,
                            isDebit = counterDirection == TransactionType.DEBIT,
                            baselineNetBalance = counterExisting,
                            strings = strings
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${strings.dateLabel}: ${dateFormatter.format(Date(entryDateMillis))}")
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(strings.noteLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val acc = selectedAccount
                    when {
                        acc == null -> errorMsg = strings.selectRegisteredPersonPrompt
                        baseCurrency == counterCurrency -> errorMsg = strings.fxSameCurrencyError
                        baseVal <= 0.0 -> errorMsg = strings.amountLabel
                        rateVal <= 0.0 -> errorMsg = strings.exchangeRateLabel
                        else -> onSave(
                            acc,
                            baseCurrency,
                            baseVal,
                            counterCurrency,
                            rateVal,
                            multiplyByRate,
                            baseDirection,
                            note.trim(),
                            entryDateMillis
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_fx_deal_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = entryDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { entryDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelLabel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun LiveTransactionEffectBox(
    personName: String,
    currency: LedgerCurrency,
    amount: Double,
    isDebit: Boolean,
    baselineNetBalance: Double,
    strings: AppStrings
) {
    val bgColor = if (isDebit) DebitCrimsonBg else CreditEmeraldBg
    val fgColor = if (isDebit) DebitCrimson else CreditEmerald
    val delta = if (isDebit) amount else -amount
    val projectedNet = baselineNetBalance + delta
    val projectedColor = when {
        projectedNet > 0.005 -> CreditEmerald
        projectedNet < -0.005 -> DebitCrimson
        else -> MaterialTheme.colorScheme.onSurface
    }
    val projectedDir = when {
        projectedNet > 0.005 -> strings.owesYouLabel
        projectedNet < -0.005 -> strings.youOweLabel
        else -> strings.settledLabel
    }

    Surface(
        color = bgColor.copy(alpha = 0.72f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_tx_effect_preview_${currency.code}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = strings.txEffectLiveTitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatTransactionEffectSentence(
                    personName = personName,
                    formattedAmount = formatMoney(amount, currency),
                    isDebit = isDebit,
                    strings = strings
                ),
                style = MaterialTheme.typography.bodySmall,
                color = fgColor,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider(color = fgColor.copy(alpha = 0.2f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.projectedBalanceLabel} (${currency.code}):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${formatMoney(abs(projectedNet), currency)} • $projectedDir",
                    style = MaterialTheme.typography.labelMedium,
                    color = projectedColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}



