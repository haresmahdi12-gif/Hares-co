package com.example.data.model

import java.util.Calendar
import java.util.Date
import kotlin.math.abs

enum class AnalyticsPeriod {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY
}

data class ProfitLossBucket(
    val label: String,
    val profit: Double,
    val loss: Double
)

data class ProfitLossSummary(
    val period: AnalyticsPeriod,
    val currency: LedgerCurrency,
    val totalProfit: Double,
    val totalLoss: Double,
    val netProfit: Double,
    val profitPercent: Float,
    val lossPercent: Float,
    val buckets: List<ProfitLossBucket>,
    val transactionCount: Int = 0,
    val invoiceCount: Int = 0,
    val transactionProfit: Double = 0.0,
    val transactionLoss: Double = 0.0,
    val invoiceProfit: Double = 0.0,
    val invoiceLoss: Double = 0.0
)

data class DebtAssetsSummary(
    val currency: LedgerCurrency,
    val totalAssets: Double,
    val totalDebt: Double,
    val netWorth: Double,
    val assetsPercent: Float,
    val debtPercent: Float,
    val isNetOwnerAssetPositive: Boolean
)

/**
 * Computes overall Assets (what registered people owe the owner -> netBalance > 0)
 * vs overall Debts (what the owner owes registered people -> netBalance < 0)
 * strictly for [currency] across all active registered people, NEVER mixing distinct currencies.
 */
fun computeDebtAndAssets(
    accounts: List<LedgerAccount>,
    transactions: List<LedgerTransaction>,
    currency: LedgerCurrency
): DebtAssetsSummary {
    val activeIds = accounts.asSequence().filter { !it.archived }.map { it.id }.toSet()
    val netByAccount = mutableMapOf<String, Double>()
    for (tx in transactions) {
        if (tx.accountId !in activeIds || tx.safeCurrency != currency) continue
        val signed = if (tx.safeType == TransactionType.DEBIT) tx.amount else -tx.amount
        netByAccount[tx.accountId] = (netByAccount[tx.accountId] ?: 0.0) + signed
    }
    var totalAssets = 0.0
    var totalDebt = 0.0
    for (net in netByAccount.values) {
        if (net > 0.005) totalAssets += net
        else if (net < -0.005) totalDebt += abs(net)
    }
    val netWorth = totalAssets - totalDebt
    val combined = totalAssets + totalDebt
    val assetsPct = if (combined > 0.0) ((totalAssets / combined) * 100.0).toFloat() else 0f
    val debtPct = if (combined > 0.0) ((totalDebt / combined) * 100.0).toFloat() else 0f
    return DebtAssetsSummary(
        currency = currency,
        totalAssets = totalAssets,
        totalDebt = totalDebt,
        netWorth = netWorth,
        assetsPercent = assetsPct,
        debtPercent = debtPct,
        isNetOwnerAssetPositive = netWorth >= -0.005
    )
}

/**
 * Computes Profit (Green: SALE invoices + non-invoice CREDIT entries) vs
 * Loss (Red: PURCHASE invoices + non-invoice DEBIT entries) over Daily/Weekly/Monthly/Yearly periods
 * and builds sub-buckets for bar-chart visualization without double-counting invoice ledger postings.
 */
fun computeProfitLoss(
    invoices: List<LedgerInvoice>,
    transactions: List<LedgerTransaction>,
    period: AnalyticsPeriod,
    currency: LedgerCurrency,
    nowMillis: Long = System.currentTimeMillis()
): ProfitLossSummary {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val dayMs = 86_400_000L

    val startMillis: Long
    val bucketRanges: List<Pair<String, LongRange>>

    when (period) {
        AnalyticsPeriod.DAILY -> {
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            startMillis = cal.timeInMillis
            val sixHours = 6 * 3_600_000L
            bucketRanges = listOf(
                "00-06" to (startMillis until startMillis + sixHours),
                "06-12" to (startMillis + sixHours until startMillis + 2 * sixHours),
                "12-18" to (startMillis + 2 * sixHours until startMillis + 3 * sixHours),
                "18-24" to (startMillis + 3 * sixHours..startMillis + dayMs)
            )
        }

        AnalyticsPeriod.WEEKLY -> {
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val todayStart = cal.timeInMillis
            startMillis = todayStart - 6 * dayMs
            bucketRanges = (0..6).map { offset ->
                val bStart = startMillis + offset * dayMs
                val bEnd = if (offset == 6) nowMillis.coerceAtLeast(bStart + dayMs) else (bStart + dayMs - 1)
                val dayCal = Calendar.getInstance().apply { timeInMillis = bStart }
                val label = "${dayCal.get(Calendar.DAY_OF_MONTH)}"
                label to (bStart..bEnd)
            }
        }

        AnalyticsPeriod.MONTHLY -> {
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val todayStart = cal.timeInMillis
            startMillis = todayStart - 29 * dayMs
            val weekBlock = 7 * dayMs
            bucketRanges = (0..3).map { w ->
                val bStart = startMillis + w * weekBlock
                val bEnd = if (w == 3) nowMillis.coerceAtLeast(startMillis + 30 * dayMs) else (bStart + weekBlock - 1)
                "W${w + 1}" to (bStart..bEnd)
            }
        }

        AnalyticsPeriod.YEARLY -> {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.MONTH, -11)
            startMillis = cal.timeInMillis
            bucketRanges = (0..11).map { mIdx ->
                val c = Calendar.getInstance().apply {
                    timeInMillis = startMillis
                    add(Calendar.MONTH, mIdx)
                }
                val bStart = c.timeInMillis
                c.add(Calendar.MONTH, 1)
                val bEnd = if (mIdx == 11) nowMillis.coerceAtLeast(c.timeInMillis) else c.timeInMillis - 1
                val mLabel = (Calendar.getInstance().apply { time = Date(bStart) }.get(Calendar.MONTH) + 1).toString()
                mLabel to (bStart..bEnd)
            }
        }
    }

    val endMillis = bucketRanges.lastOrNull()?.second?.last ?: nowMillis

    val scopedInvoices = invoices.filter {
        it.safeCurrency == currency && it.entryDateMillis in startMillis..endMillis
    }
    val scopedTxs = transactions.filter {
        it.safeCurrency == currency &&
            it.entryDateMillis in startMillis..endMillis &&
            !it.note.startsWith("[SALE-INV") &&
            !it.note.startsWith("[SALE-PAY") &&
            !it.note.startsWith("[PUR-INV") &&
            !it.note.startsWith("[PUR-PAY") &&
            !it.note.startsWith("[OPENING]")
    }

    fun sumProfitIn(range: LongRange): Double {
        val invProfit = scopedInvoices
            .filter { it.safeType == InvoiceType.SALE && it.entryDateMillis in range }
            .sumOf { it.totalAmount }
        val txProfit = scopedTxs
            .filter { it.safeType == TransactionType.CREDIT && it.entryDateMillis in range }
            .sumOf { it.amount }
        return invProfit + txProfit
    }

    fun sumLossIn(range: LongRange): Double {
        val invLoss = scopedInvoices
            .filter { it.safeType == InvoiceType.PURCHASE && it.entryDateMillis in range }
            .sumOf { it.totalAmount }
        val txLoss = scopedTxs
            .filter { it.safeType == TransactionType.DEBIT && it.entryDateMillis in range }
            .sumOf { it.amount }
        return invLoss + txLoss
    }

    val buckets = bucketRanges.map { (label, range) ->
        ProfitLossBucket(
            label = label,
            profit = sumProfitIn(range),
            loss = sumLossIn(range)
        )
    }

    val txProfitTotal = scopedTxs.filter { it.safeType == TransactionType.CREDIT }.sumOf { it.amount }
    val txLossTotal = scopedTxs.filter { it.safeType == TransactionType.DEBIT }.sumOf { it.amount }
    val invProfitTotal = scopedInvoices.filter { it.safeType == InvoiceType.SALE }.sumOf { it.totalAmount }
    val invLossTotal = scopedInvoices.filter { it.safeType == InvoiceType.PURCHASE }.sumOf { it.totalAmount }

    val totalProfit = buckets.sumOf { it.profit }
    val totalLoss = buckets.sumOf { it.loss }
    val net = totalProfit - totalLoss
    val combined = totalProfit + totalLoss
    val profitPct = if (combined > 0.0) ((totalProfit / combined) * 100.0).toFloat() else 0f
    val lossPct = if (combined > 0.0) ((totalLoss / combined) * 100.0).toFloat() else 0f

    return ProfitLossSummary(
        period = period,
        currency = currency,
        totalProfit = totalProfit,
        totalLoss = totalLoss,
        netProfit = net,
        profitPercent = profitPct,
        lossPercent = lossPct,
        buckets = buckets,
        transactionCount = scopedTxs.size,
        invoiceCount = scopedInvoices.size,
        transactionProfit = txProfitTotal,
        transactionLoss = txLossTotal,
        invoiceProfit = invProfitTotal,
        invoiceLoss = invLossTotal
    )
}
