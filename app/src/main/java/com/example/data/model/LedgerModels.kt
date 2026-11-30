package com.example.data.model

import androidx.annotation.Keep
import com.example.data.local.AccountEntity
import com.example.data.local.BankCardEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.SyncState
import com.example.data.local.TransactionEntity
import com.example.data.local.UserRole
import com.example.data.local.VoucherEntity
import com.example.i18n.AppStrings
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class AccountCategory {
    CUSTOMER,
    SUPPLIER,
    PARTNER,
    OTHER;

    fun label(s: AppStrings): String = when (this) {
        CUSTOMER -> s.customerCat
        SUPPLIER -> s.supplierCat
        PARTNER -> s.partnerCat
        OTHER -> s.otherCat
    }

    companion object {
        fun fromRaw(raw: String): AccountCategory =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

/**
 * Currencies ordered strictly per user requirement:
 * 1. US Dollar (USD)
 * 2. Iranian Toman (IRR)
 * 3. Chinese Yuan (CNY)
 * 4. Iraqi Dinar (IQD)
 * 5. UAE Dirham (AED)
 * 6. Tether (USDT)
 * followed by major global/regional currencies.
 */
enum class LedgerCurrency(
    val code: String,
    val symbol: String,
    val kurdishName: String,
    val flag: String,
    val countryNameKu: String,
    val countryNameEn: String,
    val countryAliases: String,
    val basePriority: Int
) {
    USD("USD", "$", "دۆلاری ئەمریکی", "🇺🇸", "ئەمریکا", "United States", "usa america us dollar دلار امریکا آمریکا", 0),
    IRR("IRR", "تمەن", "تمەنی ئێرانی", "🇮🇷", "ئێران", "Iran", "iran toman rial تومان ایران ئیران ڕیاڵ", 1),
    CNY("CNY", "¥", "یوانی چینی", "🇨🇳", "چین", "China", "china yuan rmb یوان چین صين", 2),
    IQD("IQD", "د.ع", "دیناری عێراقی", "🇮🇶", "عێراق", "Iraq", "iraq dinar عراق عێراق دينار", 3),
    AED("AED", "د.إ", "درهەمی ئیماراتی", "🇦🇪", "ئیمارات", "UAE", "uae emirates dubai dirham امارات درهم دبي", 4),
    USDT("USDT", "USDT", "تێزەر (USDT)", "🌐", "دراوی دیجیتاڵ", "Global Crypto", "tether crypto usdt digital تتر کریپتو", 5),
    EUR("EUR", "€", "یۆرۆ", "🇪🇺", "ئەوروپا", "Eurozone", "europe eu euro يورو اروپا یورو", 6),
    TRY("TRY", "₺", "لیرەی تورکی", "🇹🇷", "تورکیا", "Turkey", "turkey turkiye lira ترکیه لیر تركيا", 7),
    GBP("GBP", "£", "پاوەندی بەریتانی", "🇬🇧", "بەریتانیا", "United Kingdom", "uk britain england pound لندن بریتانیا پوند", 8),
    SAR("SAR", "ر.س", "ڕیاڵی سعودی", "🇸🇦", "سعودیە", "Saudi Arabia", "saudi arabia riyal عربستان السعودية ریاڵ", 9),
    PKR("PKR", "Rs", "ڕوپیەی پاکستانی", "🇵🇰", "پاکستان", "Pakistan", "pakistan rupee پاکستان روپیه", 10),
    AFN("AFN", "؋", "ئەفغانی", "🇦🇫", "ئەفغانستان", "Afghanistan", "afghanistan afghani افغانستان افغانی", 11),
    KWD("KWD", "د.ك", "دیناری کوەیتی", "🇰🇼", "کوەیت", "Kuwait", "kuwait dinar کویت کوێت", 12),
    QAR("QAR", "ر.ق", "ڕیاڵی قەتەری", "🇶🇦", "قەتەر", "Qatar", "qatar riyal قطر قەتەر", 13),
    JOD("JOD", "د.أ", "دیناری ئوردنی", "🇯🇴", "ئوردن", "Jordan", "jordan dinar اردن الأردن", 14),
    CAD("CAD", "C$", "دۆلاری کەنەدی", "🇨🇦", "کەنەدا", "Canada", "canada dollar کانادا كندا", 15),
    AUD("AUD", "A$", "دۆلاری ئوسترالی", "🇦🇺", "ئوسترالیا", "Australia", "australia dollar استرالیا أستراليا", 16),
    CHF("CHF", "Fr", "فرانکی سویسری", "🇨🇭", "سویسرا", "Switzerland", "switzerland swiss franc سوئیس سويسرا", 17),
    RUB("RUB", "₽", "ڕوبڵی ڕووسی", "🇷🇺", "ڕووسیا", "Russia", "russia ruble روسیه روسيا", 18),
    INR("INR", "₹", "ڕوپیەی هیندی", "🇮🇳", "هیندستان", "India", "india rupee هند الهند", 19),
    JPY("JPY", "¥", "یەنی ژاپۆنی", "🇯🇵", "ژاپۆن", "Japan", "japan yen ژاپن اليابان", 20);

    fun matchesSearch(rawQuery: String): Boolean {
        val q = rawQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return true
        return code.lowercase(Locale.ROOT).contains(q) ||
            symbol.lowercase(Locale.ROOT).contains(q) ||
            kurdishName.lowercase(Locale.ROOT).contains(q) ||
            countryNameKu.lowercase(Locale.ROOT).contains(q) ||
            countryNameEn.lowercase(Locale.ROOT).contains(q) ||
            countryAliases.lowercase(Locale.ROOT).contains(q)
    }

    companion object {
        val DEFAULT_PRIMARY: LedgerCurrency = IRR

        fun fromRaw(raw: String?): LedgerCurrency =
            entries.firstOrNull { it.name == raw } ?: DEFAULT_PRIMARY

        fun orderedByUsage(usageCounts: Map<LedgerCurrency, Int>): List<LedgerCurrency> =
            entries.sortedWith(
                compareByDescending<LedgerCurrency> { usageCounts[it] ?: 0 }
                    .thenBy { it.basePriority }
            )
    }
}

enum class TransactionType {
    DEBIT,
    CREDIT;

    fun label(s: AppStrings): String = when (this) {
        DEBIT -> s.debitLabel
        CREDIT -> s.creditLabel
    }

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: DEBIT
    }
}

enum class TransactionCategory {
    GOODS,
    CURRENCY;

    fun label(s: AppStrings): String = when (this) {
        GOODS -> s.goodsDealLabel
        CURRENCY -> s.currencyDealLabel
    }

    companion object {
        fun fromRaw(raw: String?): TransactionCategory =
            entries.firstOrNull { it.name == raw } ?: CURRENCY
    }
}

enum class GoodsUnit {
    PIECE,
    KILO;

    fun label(s: AppStrings): String = when (this) {
        PIECE -> s.unitPieceLabel
        KILO -> s.unitKiloLabel
    }

    companion object {
        fun fromRaw(raw: String?): GoodsUnit? =
            entries.firstOrNull { it.name == raw }
    }
}

data class CurrencyLedgerBalance(
    val currency: LedgerCurrency,
    val totalDebit: Double,
    val totalCredit: Double,
    val txCount: Int
) {
    val netBalance: Double
        get() = totalDebit - totalCredit
}

enum class VoucherStatus {
    NEW,
    APPROVED,
    COMPLETED;

    fun label(s: AppStrings): String = when (this) {
        NEW -> s.statusNew
        APPROVED -> s.statusApproved
        COMPLETED -> s.statusCompleted
    }

    companion object {
        fun fromRaw(raw: String): VoucherStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class InvoiceType {
    SALE,
    PURCHASE;

    fun label(s: AppStrings): String = when (this) {
        SALE -> s.invoiceTypeSale
        PURCHASE -> s.invoiceTypePurchase
    }

    companion object {
        fun fromRaw(raw: String): InvoiceType =
            entries.firstOrNull { it.name == raw } ?: SALE
    }
}

data class InvoiceLineItem(
    val name: String,
    val quantity: Double,
    val unitPrice: Double
) {
    val lineTotal: Double
        get() = (quantity * unitPrice).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class LedgerAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workspaceId: String = "ws_main",
    val name: String = "",
    val phone: String = "",
    val accountNumber: String = "",
    val category: String = AccountCategory.CUSTOMER.name,
    val currency: String = LedgerCurrency.DEFAULT_PRIMARY.name,
    val note: String = "",
    val priorBalance: Double = 0.0,
    val totalDebit: Double = 0.0,
    val totalCredit: Double = 0.0,
    val transactionCount: Long = 0L,
    val archived: Boolean = false,
    val syncState: String = SyncState.SYNCED,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveDebit: Double
        get() = totalDebit + priorBalance.coerceAtLeast(0.0)

    val effectiveCredit: Double
        get() = totalCredit + (-priorBalance).coerceAtLeast(0.0)

    val netBalance: Double
        get() = priorBalance + totalDebit - totalCredit

    val safeCategory: AccountCategory
        get() = AccountCategory.fromRaw(category)

    val safeCurrency: LedgerCurrency
        get() = LedgerCurrency.fromRaw(currency)
}

@Keep
@IgnoreExtraProperties
data class BankAccountCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workspaceId: String = "ws_main",
    val senderAccountId: String = "",
    val senderName: String = "",
    val cardHolderName: String = "",
    val cardNumber: String = "",
    val bankName: String = "",
    val requiredAmount: Double = 0.0,
    val currency: String = LedgerCurrency.DEFAULT_PRIMARY.name,
    val localImagePath: String = "",
    val note: String = "",
    val registrationDateMillis: Long = 0L,
    val syncState: String = SyncState.SYNCED,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safeCurrency: LedgerCurrency
        get() = LedgerCurrency.fromRaw(currency)

    fun matchesVoucher(v: LedgerVoucher): Boolean =
        v.bankCardId == id || (v.bankCardId.isBlank() && v.cardHolderName.equals(cardHolderName, ignoreCase = true))
}

enum class BankCardFillStatus {
    UNDERFILLED,
    EXACTLY_FILLED,
    OVERFILLED
}

fun localDayKey(millis: Long): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return cal.get(Calendar.YEAR) * 10_000 +
        (cal.get(Calendar.MONTH) + 1) * 100 +
        cal.get(Calendar.DAY_OF_MONTH)
}

fun computeCardDepositedAmount(card: BankAccountCard, vouchers: List<LedgerVoucher>): Double =
    vouchers
        .asSequence()
        .filter { card.matchesVoucher(it) }
        .sumOf { it.paidAmount.takeIf { p -> p > 0.0 } ?: it.totalAmount }

fun computeCardFillStatus(requiredAmount: Double, depositedAmount: Double): BankCardFillStatus {
    val required = requiredAmount.coerceAtLeast(0.0)
    return if (required > 0.005) {
        when {
            depositedAmount > required + 0.005 -> BankCardFillStatus.OVERFILLED
            depositedAmount >= required - 0.005 -> BankCardFillStatus.EXACTLY_FILLED
            else -> BankCardFillStatus.UNDERFILLED
        }
    } else {
        if (depositedAmount > 0.005) BankCardFillStatus.OVERFILLED else BankCardFillStatus.UNDERFILLED
    }
}

fun computeCardFilledDayKey(card: BankAccountCard, vouchers: List<LedgerVoucher>): Int? {
    val required = card.requiredAmount.coerceAtLeast(0.0)
    if (required <= 0.005) return null
    val matching = vouchers
        .filter { card.matchesVoucher(it) }
        .sortedBy { it.entryDateMillis }
    var running = 0.0
    for (v in matching) {
        val amt = v.paidAmount.takeIf { p -> p > 0.0 } ?: v.totalAmount
        running += amt
        if (running >= required - 0.005) {
            val dateMs = v.entryDateMillis.takeIf { it > 0L }
                ?: card.registrationDateMillis.takeIf { it > 0L }
                ?: card.updatedAtMillis
            return if (dateMs > 0L) localDayKey(dateMs) else null
        }
    }
    return null
}

/**
 * Hides bank account cards that reached their target on an earlier day from today's voucher picker,
 * while automatically revealing them if the user sets the voucher date back to that card's date
 * (or when editing an existing voucher linked to that card).
 */
fun isCardSelectableForVoucherDate(
    card: BankAccountCard,
    vouchers: List<LedgerVoucher>,
    selectedVoucherDateMillis: Long,
    todayMillis: Long = System.currentTimeMillis(),
    editingBankCardId: String? = null
): Boolean {
    if (!editingBankCardId.isNullOrBlank() && editingBankCardId == card.id) return true
    val filledDayKey = computeCardFilledDayKey(card, vouchers) ?: return true
    val todayKey = localDayKey(todayMillis)
    if (filledDayKey >= todayKey) return true
    val regMs = card.registrationDateMillis.takeIf { it > 0L } ?: card.updatedAtMillis
    val voucherDayKey = localDayKey(selectedVoucherDateMillis)
    return voucherDayKey == filledDayKey || (regMs > 0L && voucherDayKey == localDayKey(regMs))
}

fun filterUnfilledCardsForSender(
    referenceCard: BankAccountCard,
    allCards: List<BankAccountCard>,
    vouchers: List<LedgerVoucher>
): List<Pair<BankAccountCard, Double>> =
    allCards.mapNotNull { candidate ->
        val sameSender = (referenceCard.senderAccountId.isNotBlank() && candidate.senderAccountId == referenceCard.senderAccountId) ||
            candidate.senderName.equals(referenceCard.senderName, ignoreCase = true)
        if (!sameSender) return@mapNotNull null
        val deposited = computeCardDepositedAmount(candidate, vouchers)
        val status = computeCardFillStatus(candidate.requiredAmount, deposited)
        if (status == BankCardFillStatus.UNDERFILLED) candidate to deposited else null
    }

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workspaceId: String = "ws_main",
    val accountId: String = "",
    val accountName: String = "",
    val type: String = TransactionType.DEBIT.name,
    val txCategory: String = TransactionCategory.CURRENCY.name,
    val amount: Double = 0.0,
    val currency: String = LedgerCurrency.DEFAULT_PRIMARY.name,
    val note: String = "",
    val entryDateMillis: Long = 0L,
    val syncState: String = SyncState.SYNCED,
    val updatedAtMillis: Long = 0L,
    val goodsName: String = "",
    val goodsUnit: String = "",
    val goodsQuantity: Double = 0.0,
    val goodsUnitPrice: Double = 0.0,
    val fxGroupId: String = "",
    val fxCounterCurrency: String = "",
    val fxRate: Double = 0.0,
    val fxCounterAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safeType: TransactionType
        get() = TransactionType.fromRaw(type)

    val safeTxCategory: TransactionCategory
        get() = TransactionCategory.fromRaw(txCategory)

    val safeCurrency: LedgerCurrency
        get() = LedgerCurrency.fromRaw(currency)

    val safeGoodsUnit: GoodsUnit?
        get() = GoodsUnit.fromRaw(goodsUnit)

    val isGoodsDeal: Boolean
        get() = safeTxCategory == TransactionCategory.GOODS && (goodsName.isNotBlank() || goodsUnit.isNotBlank())

    val isFxDeal: Boolean
        get() = fxGroupId.isNotBlank() && fxCounterCurrency.isNotBlank() && fxRate > 0.0
}

@Keep
@IgnoreExtraProperties
data class LedgerVoucher(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workspaceId: String = "ws_main",
    val accountId: String = "",
    val accountName: String = "",
    val depositorAccountId: String = "",
    val depositorName: String = "",
    val bankCardId: String = "",
    val cardHolderName: String = "",
    val bankTag: String = "",
    val receiptCode: String = "",
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val currency: String = LedgerCurrency.DEFAULT_PRIMARY.name,
    val status: String = VoucherStatus.NEW.name,
    val note: String = "",
    val localImagePath: String = "",
    val entryDateMillis: Long = 0L,
    val syncState: String = SyncState.SYNCED,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val remainingAmount: Double
        get() = (totalAmount - paidAmount).coerceAtLeast(0.0)

    val safeStatus: VoucherStatus
        get() = VoucherStatus.fromRaw(status)

    val safeCurrency: LedgerCurrency
        get() = LedgerCurrency.fromRaw(currency)
}

@Keep
@IgnoreExtraProperties
data class LedgerInvoice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workspaceId: String = "ws_main",
    val invoiceNumber: String = "",
    val accountId: String = "",
    val accountName: String = "",
    val invoiceType: String = InvoiceType.SALE.name,
    val itemsJson: String = "[]",
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val currency: String = LedgerCurrency.DEFAULT_PRIMARY.name,
    val note: String = "",
    val entryDateMillis: Long = 0L,
    val syncState: String = SyncState.SYNCED,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safeType: InvoiceType
        get() = InvoiceType.fromRaw(invoiceType)

    val safeCurrency: LedgerCurrency
        get() = LedgerCurrency.fromRaw(currency)

    val remainingAmount: Double
        get() = (totalAmount - paidAmount).coerceAtLeast(0.0)

    val parsedItems: List<InvoiceLineItem>
        get() = parseInvoiceItems(itemsJson)
}

fun encodeInvoiceItems(items: List<InvoiceLineItem>): String {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(
            JSONObject().apply {
                put("n", item.name)
                put("q", item.quantity)
                put("p", item.unitPrice)
            }
        )
    }
    return arr.toString()
}

fun parseInvoiceItems(rawJson: String): List<InvoiceLineItem> {
    if (rawJson.isBlank()) return emptyList()
    return try {
        val arr = JSONArray(rawJson)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    InvoiceLineItem(
                        name = obj.optString("n", ""),
                        quantity = obj.optDouble("q", 1.0),
                        unitPrice = obj.optDouble("p", 0.0)
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

data class StaffUser(
    val id: String,
    val workspaceId: String = "ws_main",
    val workspaceName: String = "",
    val username: String,
    val displayName: String,
    val role: UserRole,
    val active: Boolean,
    val createdBy: String,
    val createdAtMillis: Long
) {
    val isMainAdmin: Boolean get() = role == UserRole.MAIN_ADMIN
    val isWorkspaceOwner: Boolean get() = role == UserRole.MAIN_ADMIN || role == UserRole.CO_ADMIN
}

/**
 * Computes strictly separated per-currency balances for a single registered person from their transactions.
 * Currencies are NEVER mixed or converted into a single scalar total.
 */
fun computeAccountCurrencyBalances(
    accountId: String,
    transactions: List<LedgerTransaction>,
    preferredOrder: List<LedgerCurrency> = LedgerCurrency.entries
): List<CurrencyLedgerBalance> {
    val grouped = transactions
        .asSequence()
        .filter { it.accountId == accountId }
        .groupBy { it.safeCurrency }
    val rank = preferredOrder.withIndex().associate { it.value to it.index }
    return grouped.entries.map { (cur, txs) ->
        var debit = 0.0
        var credit = 0.0
        for (tx in txs) {
            if (tx.safeType == TransactionType.DEBIT) debit += tx.amount else credit += tx.amount
        }
        CurrencyLedgerBalance(
            currency = cur,
            totalDebit = debit,
            totalCredit = credit,
            txCount = txs.size
        )
    }.sortedBy { rank[it.currency] ?: it.currency.basePriority }
}

/**
 * Computes strictly separated per-currency balances for all accounts in a single pass.
 */
fun computeAllAccountsCurrencyBalances(
    transactions: List<LedgerTransaction>,
    preferredOrder: List<LedgerCurrency> = LedgerCurrency.entries
): Map<String, List<CurrencyLedgerBalance>> {
    if (transactions.isEmpty()) return emptyMap()
    val rank = preferredOrder.withIndex().associate { it.value to it.index }
    val byAccount = transactions.groupBy { it.accountId }
    return byAccount.mapValues { (_, accTxs) ->
        accTxs.groupBy { it.safeCurrency }.entries.map { (cur, txs) ->
            var debit = 0.0
            var credit = 0.0
            for (tx in txs) {
                if (tx.safeType == TransactionType.DEBIT) debit += tx.amount else credit += tx.amount
            }
            CurrencyLedgerBalance(
                currency = cur,
                totalDebit = debit,
                totalCredit = credit,
                txCount = txs.size
            )
        }.sortedBy { rank[it.currency] ?: it.currency.basePriority }
    }
}

fun AccountEntity.toDomain(): LedgerAccount = LedgerAccount(
    id = id,
    workspaceId = workspaceId,
    name = name,
    phone = phone,
    accountNumber = accountNumber,
    category = category,
    currency = currency,
    note = note,
    priorBalance = priorBalance,
    totalDebit = totalDebit,
    totalCredit = totalCredit,
    transactionCount = transactionCount,
    archived = archived,
    syncState = syncState,
    updatedAtMillis = updatedAtMillis
)

fun BankCardEntity.toDomain(): BankAccountCard = BankAccountCard(
    id = id,
    workspaceId = workspaceId,
    senderAccountId = senderAccountId,
    senderName = senderName,
    cardHolderName = cardHolderName,
    cardNumber = cardNumber,
    bankName = bankName,
    requiredAmount = requiredAmount,
    currency = currency,
    localImagePath = localImagePath,
    note = note,
    registrationDateMillis = registrationDateMillis,
    syncState = syncState,
    updatedAtMillis = updatedAtMillis
)

fun TransactionEntity.toDomain(): LedgerTransaction = LedgerTransaction(
    id = id,
    workspaceId = workspaceId,
    accountId = accountId,
    accountName = accountName,
    type = type,
    txCategory = txCategory,
    amount = amount,
    currency = currency,
    note = note,
    entryDateMillis = entryDateMillis,
    syncState = syncState,
    updatedAtMillis = updatedAtMillis,
    goodsName = goodsName,
    goodsUnit = goodsUnit,
    goodsQuantity = goodsQuantity,
    goodsUnitPrice = goodsUnitPrice,
    fxGroupId = fxGroupId,
    fxCounterCurrency = fxCounterCurrency,
    fxRate = fxRate,
    fxCounterAmount = fxCounterAmount
)

fun VoucherEntity.toDomain(): LedgerVoucher = LedgerVoucher(
    id = id,
    workspaceId = workspaceId,
    accountId = accountId,
    accountName = accountName,
    depositorAccountId = depositorAccountId,
    depositorName = depositorName,
    bankCardId = bankCardId,
    cardHolderName = cardHolderName,
    bankTag = bankTag,
    receiptCode = receiptCode,
    totalAmount = totalAmount,
    paidAmount = paidAmount,
    currency = currency,
    status = status,
    note = note,
    localImagePath = localImagePath,
    entryDateMillis = entryDateMillis,
    syncState = syncState,
    updatedAtMillis = updatedAtMillis
)

fun InvoiceEntity.toDomain(): LedgerInvoice = LedgerInvoice(
    id = id,
    workspaceId = workspaceId,
    invoiceNumber = invoiceNumber,
    accountId = accountId,
    accountName = accountName,
    invoiceType = invoiceType,
    itemsJson = itemsJson,
    subtotal = subtotal,
    discount = discount,
    totalAmount = totalAmount,
    paidAmount = paidAmount,
    currency = currency,
    note = note,
    entryDateMillis = entryDateMillis,
    syncState = syncState,
    updatedAtMillis = updatedAtMillis
)

fun formatMoney(amount: Double, currency: LedgerCurrency, showSign: Boolean = false): String {
    val absVal = abs(amount)
    val formattedNumber = when (currency) {
        LedgerCurrency.IQD, LedgerCurrency.IRR, LedgerCurrency.JPY -> {
            val rounded = absVal.roundToLong()
            NumberFormat.getNumberInstance(Locale.US).format(rounded)
        }
        else -> {
            val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
                minimumFractionDigits = if (absVal % 1.0 == 0.0) 0 else 2
                maximumFractionDigits = 2
            }
            formatter.format(absVal)
        }
    }
    val prefix = when {
        amount < -0.005 -> "-"
        showSign && amount > 0.005 -> "+"
        else -> ""
    }
    return when (currency) {
        LedgerCurrency.USD,
        LedgerCurrency.EUR,
        LedgerCurrency.GBP,
        LedgerCurrency.TRY,
        LedgerCurrency.CNY,
        LedgerCurrency.CAD,
        LedgerCurrency.AUD,
        LedgerCurrency.INR,
        LedgerCurrency.JPY -> "$prefix${currency.symbol}$formattedNumber"
        else -> "$prefix$formattedNumber ${currency.symbol}"
    }
}
