package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.local.AccountEntity
import com.example.data.local.BankCardEntity
import com.example.data.local.HaresDatabase
import com.example.data.local.InvoiceEntity
import com.example.data.local.SyncState
import com.example.data.local.TransactionEntity
import com.example.data.local.VoucherEntity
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
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.VoucherStatus
import com.example.data.model.encodeInvoiceItems
import com.example.data.model.toDomain
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.math.abs

class LedgerRepository(
    private val db: HaresDatabase,
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val accountDao = db.accountDao()
    private val bankCardDao = db.bankCardDao()
    private val txDao = db.transactionDao()
    private val voucherDao = db.voucherDao()
    private val invoiceDao = db.invoiceDao()

    fun observeAccounts(workspaceId: String): Flow<List<LedgerAccount>> =
        accountDao.observeActiveAccounts(workspaceId).map { list -> list.map { it.toDomain() } }

    fun observeBankCards(workspaceId: String): Flow<List<BankAccountCard>> =
        bankCardDao.observeAllBankCards(workspaceId).map { list -> list.map { it.toDomain() } }

    fun observeTransactions(workspaceId: String): Flow<List<LedgerTransaction>> =
        txDao.observeAllTransactions(workspaceId).map { list -> list.map { it.toDomain() } }

    fun observeVouchers(workspaceId: String): Flow<List<LedgerVoucher>> =
        voucherDao.observeAllVouchers(workspaceId).map { list -> list.map { it.toDomain() } }

    fun observeInvoices(workspaceId: String): Flow<List<LedgerInvoice>> =
        invoiceDao.observeAllInvoices(workspaceId).map { list -> list.map { it.toDomain() } }

    fun observePendingSyncCount(workspaceId: String): Flow<Int> = combine(
        accountDao.observeActiveAccounts(workspaceId),
        bankCardDao.observeAllBankCards(workspaceId),
        txDao.observeAllTransactions(workspaceId),
        voucherDao.observeAllVouchers(workspaceId),
        invoiceDao.observeAllInvoices(workspaceId)
    ) { accounts, cards, txs, vouchers, invoices ->
        accounts.count { it.syncState != SyncState.SYNCED } +
            cards.count { it.syncState != SyncState.SYNCED } +
            txs.count { it.syncState != SyncState.SYNCED } +
            vouchers.count { it.syncState != SyncState.SYNCED } +
            invoices.count { it.syncState != SyncState.SYNCED }
    }

    suspend fun upsertAccount(
        workspaceId: String,
        existingId: String?,
        name: String,
        phone: String,
        accountNumber: String,
        category: AccountCategory,
        currency: LedgerCurrency,
        note: String,
        priorBalance: Double = 0.0,
        archived: Boolean = false
    ): String {
        val now = System.currentTimeMillis()
        val id = existingId?.takeIf { it.isNotBlank() } ?: "acc_${UUID.randomUUID()}"
        val current = accountDao.getById(id)

        val entity = if (current == null) {
            AccountEntity(
                id = id,
                workspaceId = workspaceId,
                name = name.trim().take(80),
                phone = phone.trim().take(30),
                accountNumber = accountNumber.trim().take(40),
                category = category.name,
                currency = currency.name,
                note = note.trim().take(250),
                priorBalance = 0.0,
                totalDebit = 0.0,
                totalCredit = 0.0,
                transactionCount = 0L,
                archived = archived,
                syncState = SyncState.PENDING_UPSERT,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        } else {
            current.copy(
                name = name.trim().take(80),
                phone = phone.trim().take(30),
                accountNumber = accountNumber.trim().take(40),
                category = category.name,
                currency = currency.name,
                note = note.trim().take(250),
                priorBalance = 0.0,
                archived = archived,
                syncState = SyncState.PENDING_UPSERT,
                updatedAtMillis = now
            )
        }

        db.withTransaction {
            accountDao.upsert(entity)
            if (current == null && abs(priorBalance) > 0.005) {
                txDao.upsert(
                    TransactionEntity(
                        id = "tx_${UUID.randomUUID()}",
                        workspaceId = workspaceId,
                        accountId = id,
                        accountName = entity.name,
                        type = if (priorBalance >= 0) TransactionType.DEBIT.name else TransactionType.CREDIT.name,
                        txCategory = TransactionCategory.CURRENCY.name,
                        amount = abs(priorBalance),
                        currency = currency.name,
                        note = "[OPENING] ${note.trim()}".trim().take(300),
                        entryDateMillis = now,
                        syncState = SyncState.PENDING_UPSERT,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            }
            if (current != null && current.name != entity.name) {
                val relatedTxs = txDao.getByAccountId(id)
                relatedTxs.forEach { tx ->
                    txDao.upsert(
                        tx.copy(
                            accountName = entity.name,
                            syncState = SyncState.PENDING_UPSERT,
                            updatedAtMillis = now
                        )
                    )
                }
            }
        }
        return id
    }

    suspend fun toggleArchiveAccount(accountId: String, archived: Boolean) {
        val current = accountDao.getById(accountId) ?: return
        accountDao.upsert(
            current.copy(
                archived = archived,
                syncState = SyncState.PENDING_UPSERT,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteAccountWithTransactions(accountId: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val related = txDao.getByAccountId(accountId)
            related.forEach { tx ->
                txDao.upsert(
                    tx.copy(
                        syncState = SyncState.PENDING_DELETE,
                        updatedAtMillis = now
                    )
                )
            }
            val account = accountDao.getById(accountId)
            if (account != null) {
                accountDao.upsert(
                    account.copy(
                        syncState = SyncState.PENDING_DELETE,
                        updatedAtMillis = now
                    )
                )
            }
        }
    }

    suspend fun saveBankCard(
        workspaceId: String,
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
    ): String {
        val now = System.currentTimeMillis()
        val id = existingId?.takeIf { it.isNotBlank() } ?: "card_${UUID.randomUUID()}"
        val safeDate = registrationDateMillis.coerceAtLeast(1L)
        val existing = bankCardDao.getById(id)

        val entity = BankCardEntity(
            id = id,
            workspaceId = workspaceId,
            senderAccountId = senderAccount.id,
            senderName = senderAccount.name.trim().take(80),
            cardHolderName = cardHolderName.trim().take(80),
            cardNumber = cardNumber.trim().take(40),
            bankName = bankName.trim().take(40),
            requiredAmount = requiredAmount.coerceAtLeast(0.0),
            currency = currency.name,
            localImagePath = localImagePath.ifBlank { existing?.localImagePath.orEmpty() },
            note = note.trim().take(300),
            registrationDateMillis = safeDate,
            syncState = SyncState.PENDING_UPSERT,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
        bankCardDao.upsert(entity)
        return id
    }

    suspend fun deleteBankCard(cardId: String) {
        val existing = bankCardDao.getById(cardId) ?: return
        bankCardDao.upsert(
            existing.copy(
                syncState = SyncState.PENDING_DELETE,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun addTransaction(
        workspaceId: String,
        account: LedgerAccount,
        type: TransactionType,
        txCategory: TransactionCategory,
        amount: Double,
        currency: LedgerCurrency,
        note: String,
        entryDateMillis: Long
    ): String {
        val now = System.currentTimeMillis()
        val id = "tx_${UUID.randomUUID()}"
        val safeDate = entryDateMillis.coerceAtLeast(1L)

        db.withTransaction {
            val accEntity = accountDao.getById(account.id) ?: return@withTransaction
            val txEntity = TransactionEntity(
                id = id,
                workspaceId = workspaceId,
                accountId = accEntity.id,
                accountName = accEntity.name,
                type = type.name,
                txCategory = txCategory.name,
                amount = amount,
                currency = currency.name,
                note = note.trim().take(300),
                entryDateMillis = safeDate,
                syncState = SyncState.PENDING_UPSERT,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            txDao.upsert(txEntity)

            val newDebit = if (type == TransactionType.DEBIT) accEntity.totalDebit + amount else accEntity.totalDebit
            val newCredit = if (type == TransactionType.CREDIT) accEntity.totalCredit + amount else accEntity.totalCredit
            accountDao.upsert(
                accEntity.copy(
                    totalDebit = newDebit.coerceAtLeast(0.0),
                    totalCredit = newCredit.coerceAtLeast(0.0),
                    transactionCount = accEntity.transactionCount + 1L,
                    syncState = SyncState.PENDING_UPSERT,
                    updatedAtMillis = now
                )
            )
        }
        return id
    }

    suspend fun saveGoodsTransaction(
        workspaceId: String,
        existingId: String?,
        account: LedgerAccount,
        type: TransactionType,
        goodsName: String,
        goodsUnit: GoodsUnit,
        quantity: Double,
        unitPrice: Double,
        currency: LedgerCurrency,
        note: String,
        entryDateMillis: Long
    ): String {
        val now = System.currentTimeMillis()
        val id = existingId?.takeIf { it.isNotBlank() } ?: "tx_${UUID.randomUUID()}"
        val safeDate = entryDateMillis.coerceAtLeast(1L)
        val safeQty = quantity.coerceAtLeast(0.0001)
        val safePrice = unitPrice.coerceAtLeast(0.0001)
        val total = (safeQty * safePrice).coerceAtLeast(0.01)

        db.withTransaction {
            val existing = txDao.getById(id)
            val accEntity = accountDao.getById(account.id) ?: return@withTransaction
            val txEntity = TransactionEntity(
                id = id,
                workspaceId = existing?.workspaceId ?: workspaceId,
                accountId = accEntity.id,
                accountName = accEntity.name,
                type = type.name,
                txCategory = TransactionCategory.GOODS.name,
                amount = total,
                currency = currency.name,
                note = note.trim().take(300),
                entryDateMillis = safeDate,
                syncState = SyncState.PENDING_UPSERT,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now,
                goodsName = goodsName.trim().take(120),
                goodsUnit = goodsUnit.name,
                goodsQuantity = safeQty,
                goodsUnitPrice = safePrice
            )
            txDao.upsert(txEntity)

            if (existing == null) {
                val newDebit = if (type == TransactionType.DEBIT) accEntity.totalDebit + total else accEntity.totalDebit
                val newCredit = if (type == TransactionType.CREDIT) accEntity.totalCredit + total else accEntity.totalCredit
                accountDao.upsert(
                    accEntity.copy(
                        totalDebit = newDebit.coerceAtLeast(0.0),
                        totalCredit = newCredit.coerceAtLeast(0.0),
                        transactionCount = accEntity.transactionCount + 1L,
                        syncState = SyncState.PENDING_UPSERT,
                        updatedAtMillis = now
                    )
                )
            }
        }
        return id
    }

    /**
     * Posts a paired double-entry Currency Exchange (FX) transaction sharing [fxGroupId]
     * so Base Currency and Counter Currency ledgers are strictly separated and balanced.
     */
    suspend fun saveFxDeal(
        workspaceId: String,
        account: LedgerAccount,
        baseCurrency: LedgerCurrency,
        baseAmount: Double,
        counterCurrency: LedgerCurrency,
        rate: Double,
        multiplyByRate: Boolean,
        baseDirection: TransactionType,
        note: String,
        entryDateMillis: Long
    ): String {
        if (baseCurrency == counterCurrency || baseAmount <= 0.0 || rate <= 0.0) return ""
        val counterAmount = if (multiplyByRate) baseAmount * rate else baseAmount / rate
        if (counterAmount <= 0.0) return ""

        val now = System.currentTimeMillis()
        val safeDate = entryDateMillis.coerceAtLeast(1L)
        val groupId = "fx_${UUID.randomUUID()}"
        val counterDirection = if (baseDirection == TransactionType.DEBIT) {
            TransactionType.CREDIT
        } else {
            TransactionType.DEBIT
        }
        val cleanNote = note.trim().take(240)
        val opSym = if (multiplyByRate) "×" else "÷"
        val rateText = if (rate % 1.0 == 0.0) rate.toLong().toString() else "%.4f".format(rate).trimEnd('0').trimEnd('.')

        db.withTransaction {
            val accEntity = accountDao.getById(account.id) ?: return@withTransaction
            val baseTx = TransactionEntity(
                id = "tx_${UUID.randomUUID()}",
                workspaceId = workspaceId,
                accountId = accEntity.id,
                accountName = accEntity.name,
                type = baseDirection.name,
                txCategory = TransactionCategory.CURRENCY.name,
                amount = baseAmount.coerceAtLeast(0.01),
                currency = baseCurrency.name,
                note = cleanNote.ifBlank { "${baseCurrency.code} ↔ ${counterCurrency.code} ($opSym$rateText)" },
                entryDateMillis = safeDate,
                syncState = SyncState.PENDING_UPSERT,
                createdAtMillis = now,
                updatedAtMillis = now,
                fxGroupId = groupId,
                fxCounterCurrency = counterCurrency.name,
                fxRate = rate,
                fxCounterAmount = counterAmount
            )
            val counterTx = TransactionEntity(
                id = "tx_${UUID.randomUUID()}",
                workspaceId = workspaceId,
                accountId = accEntity.id,
                accountName = accEntity.name,
                type = counterDirection.name,
                txCategory = TransactionCategory.CURRENCY.name,
                amount = counterAmount.coerceAtLeast(0.01),
                currency = counterCurrency.name,
                note = cleanNote.ifBlank { "${baseCurrency.code} ↔ ${counterCurrency.code} ($opSym$rateText)" },
                entryDateMillis = safeDate,
                syncState = SyncState.PENDING_UPSERT,
                createdAtMillis = now + 1L,
                updatedAtMillis = now + 1L,
                fxGroupId = groupId,
                fxCounterCurrency = baseCurrency.name,
                fxRate = rate,
                fxCounterAmount = baseAmount
            )
            txDao.upsert(baseTx)
            txDao.upsert(counterTx)
            accountDao.upsert(
                accEntity.copy(
                    transactionCount = accEntity.transactionCount + 2L,
                    syncState = SyncState.PENDING_UPSERT,
                    updatedAtMillis = now + 1L
                )
            )
        }
        return groupId
    }

    suspend fun updateTransaction(
        existing: LedgerTransaction,
        newType: TransactionType,
        newTxCategory: TransactionCategory,
        newAmount: Double,
        newCurrency: LedgerCurrency,
        newNote: String,
        newDateMillis: Long
    ) {
        val now = System.currentTimeMillis()
        val safeDate = newDateMillis.coerceAtLeast(1L)

        db.withTransaction {
            val txEntity = txDao.getById(existing.id) ?: return@withTransaction
            val accEntity = accountDao.getById(txEntity.accountId) ?: return@withTransaction

            val oldType = TransactionType.fromRaw(txEntity.type)
            var debit = accEntity.totalDebit
            var credit = accEntity.totalCredit
            if (oldType == TransactionType.DEBIT) debit -= txEntity.amount else credit -= txEntity.amount
            if (newType == TransactionType.DEBIT) debit += newAmount else credit += newAmount

            txDao.upsert(
                txEntity.copy(
                    type = newType.name,
                    txCategory = newTxCategory.name,
                    amount = newAmount,
                    currency = newCurrency.name,
                    note = newNote.trim().take(300),
                    entryDateMillis = safeDate,
                    syncState = SyncState.PENDING_UPSERT,
                    updatedAtMillis = now
                )
            )
            accountDao.upsert(
                accEntity.copy(
                    totalDebit = debit.coerceAtLeast(0.0),
                    totalCredit = credit.coerceAtLeast(0.0),
                    syncState = SyncState.PENDING_UPSERT,
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun deleteTransaction(tx: LedgerTransaction) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val txEntity = txDao.getById(tx.id) ?: return@withTransaction
            val targets = if (txEntity.fxGroupId.isNotBlank()) {
                txDao.findByFxGroupId(txEntity.fxGroupId)
            } else {
                listOf(txEntity)
            }
            val accEntity = accountDao.getById(txEntity.accountId)
            var debit = accEntity?.totalDebit ?: 0.0
            var credit = accEntity?.totalCredit ?: 0.0
            var count = accEntity?.transactionCount ?: 0L

            for (item in targets) {
                txDao.upsert(
                    item.copy(
                        syncState = SyncState.PENDING_DELETE,
                        updatedAtMillis = now
                    )
                )
                val oldType = TransactionType.fromRaw(item.type)
                if (oldType == TransactionType.DEBIT) {
                    debit = (debit - item.amount).coerceAtLeast(0.0)
                } else {
                    credit = (credit - item.amount).coerceAtLeast(0.0)
                }
                count = (count - 1L).coerceAtLeast(0L)
            }
            if (accEntity != null) {
                accountDao.upsert(
                    accEntity.copy(
                        totalDebit = debit,
                        totalCredit = credit,
                        transactionCount = count,
                        syncState = SyncState.PENDING_UPSERT,
                        updatedAtMillis = now
                    )
                )
            }
        }
    }

    /**
     * Reverses any linked [VCH-ID:<voucherId>] transactions before updating or deleting a voucher,
     * ensuring depositor & card-sender balances stay 100% consistent across edits and deletes.
     */
    private suspend fun reverseLinkedVoucherTransactions(voucherId: String, now: Long) {
        val marker = "[VCH-ID:$voucherId]"
        val existingVoucher = voucherDao.getById(voucherId) ?: return

        val candidateAccountIds = setOf(
            existingVoucher.accountId,
            existingVoucher.depositorAccountId
        ).filter { it.isNotBlank() }

        for (accId in candidateAccountIds) {
            val related = txDao.getByAccountId(accId).filter { it.note.contains(marker) }
            if (related.isNotEmpty()) {
                val accEntity = accountDao.getById(accId)
                var debit = accEntity?.totalDebit ?: 0.0
                var credit = accEntity?.totalCredit ?: 0.0
                var count = accEntity?.transactionCount ?: 0L

                related.forEach { tx ->
                    val oldType = TransactionType.fromRaw(tx.type)
                    if (oldType == TransactionType.DEBIT) {
                        debit = (debit - tx.amount).coerceAtLeast(0.0)
                    } else {
                        credit = (credit - tx.amount).coerceAtLeast(0.0)
                    }
                    count = (count - 1L).coerceAtLeast(0L)
                    txDao.upsert(
                        tx.copy(
                            syncState = SyncState.PENDING_DELETE,
                            updatedAtMillis = now
                        )
                    )
                }
                if (accEntity != null) {
                    accountDao.upsert(
                        accEntity.copy(
                            totalDebit = debit,
                            totalCredit = credit,
                            transactionCount = count,
                            syncState = SyncState.PENDING_UPSERT,
                            updatedAtMillis = now
                        )
                    )
                }
            }
        }
    }

    /**
     * Saves or edits a receipt/voucher.
     * When [depositorAccount] and [bankCard] are linked:
     * - Deducts [paidAmount] from the depositor's balance (CREDIT entry)
     * - Credits [paidAmount] onto the card sender's balance (DEBIT entry)
     */
    suspend fun saveVoucher(
        workspaceId: String,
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
    ): String {
        val now = System.currentTimeMillis()
        val id = existingId?.takeIf { it.isNotBlank() } ?: "vch_${UUID.randomUUID()}"
        val safeDate = entryDateMillis.coerceAtLeast(1L)
        val effectiveDepositorName = (depositorAccount?.name ?: depositorName).trim().take(80)
        val effectiveCardHolder = (bankCard?.cardHolderName ?: cardSenderAccount.name).trim().take(80)
        val effectiveBankTag = (bankTag.ifBlank { bankCard?.bankName.orEmpty() }).trim().take(40)

        db.withTransaction {
            val existing = voucherDao.getById(id)
            if (existing != null) {
                reverseLinkedVoucherTransactions(id, now)
            }
            val effectiveWorkspace = existing?.workspaceId ?: workspaceId

            val entity = VoucherEntity(
                id = id,
                workspaceId = effectiveWorkspace,
                accountId = cardSenderAccount.id,
                accountName = cardSenderAccount.name,
                depositorAccountId = depositorAccount?.id.orEmpty(),
                depositorName = effectiveDepositorName,
                bankCardId = bankCard?.id.orEmpty(),
                cardHolderName = effectiveCardHolder,
                bankTag = effectiveBankTag,
                receiptCode = receiptCode.trim().take(60),
                totalAmount = totalAmount.coerceAtLeast(0.01),
                paidAmount = paidAmount.coerceAtLeast(0.0),
                currency = currency.name,
                status = status.name,
                note = note.trim().take(300),
                localImagePath = localImagePath.ifBlank { existing?.localImagePath.orEmpty() },
                entryDateMillis = safeDate,
                syncState = SyncState.PENDING_UPSERT,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
            voucherDao.upsert(entity)

            if (postBalanceTransfer && paidAmount > 0.0) {
                val marker = "[VCH-ID:$id]"
                val codePart = if (receiptCode.isNotBlank()) "#${receiptCode.trim()} " else ""

                // 1. Subtract from Depositor balance (CREDIT reduces netBalance)
                if (depositorAccount != null) {
                    val depAcc = accountDao.getById(depositorAccount.id)
                    if (depAcc != null) {
                        val depNote = "$marker ${codePart}→ $effectiveCardHolder (${cardSenderAccount.name})".trim().take(300)
                        txDao.upsert(
                            TransactionEntity(
                                id = "tx_${UUID.randomUUID()}",
                                workspaceId = effectiveWorkspace,
                                accountId = depAcc.id,
                                accountName = depAcc.name,
                                type = TransactionType.CREDIT.name,
                                txCategory = TransactionCategory.CURRENCY.name,
                                amount = paidAmount,
                                currency = currency.name,
                                note = depNote,
                                entryDateMillis = safeDate,
                                syncState = SyncState.PENDING_UPSERT,
                                createdAtMillis = now,
                                updatedAtMillis = now
                            )
                        )
                        accountDao.upsert(
                            depAcc.copy(
                                totalCredit = (depAcc.totalCredit + paidAmount).coerceAtLeast(0.0),
                                transactionCount = depAcc.transactionCount + 1L,
                                syncState = SyncState.PENDING_UPSERT,
                                updatedAtMillis = now
                            )
                        )
                    }
                }

                // 2. Add to Card Sender balance (DEBIT increases netBalance)
                val senderAcc = accountDao.getById(cardSenderAccount.id)
                if (senderAcc != null) {
                    val senderNote = "$marker ${codePart}← $effectiveDepositorName ($effectiveCardHolder)".trim().take(300)
                    txDao.upsert(
                        TransactionEntity(
                            id = "tx_${UUID.randomUUID()}",
                            workspaceId = effectiveWorkspace,
                            accountId = senderAcc.id,
                            accountName = senderAcc.name,
                            type = TransactionType.DEBIT.name,
                            txCategory = TransactionCategory.CURRENCY.name,
                            amount = paidAmount,
                            currency = currency.name,
                            note = senderNote,
                            entryDateMillis = safeDate,
                            syncState = SyncState.PENDING_UPSERT,
                            createdAtMillis = now + 1L,
                            updatedAtMillis = now + 1L
                        )
                    )
                    accountDao.upsert(
                        senderAcc.copy(
                            totalDebit = (senderAcc.totalDebit + paidAmount).coerceAtLeast(0.0),
                            transactionCount = senderAcc.transactionCount + 1L,
                            syncState = SyncState.PENDING_UPSERT,
                            updatedAtMillis = now + 1L
                        )
                    )
                }
            }
        }
        return id
    }

    suspend fun updateVoucherStatus(voucherId: String, status: VoucherStatus) {
        val existing = voucherDao.getById(voucherId) ?: return
        voucherDao.upsert(
            existing.copy(
                status = status.name,
                syncState = SyncState.PENDING_UPSERT,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteVoucher(voucherId: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = voucherDao.getById(voucherId) ?: return@withTransaction
            reverseLinkedVoucherTransactions(voucherId, now)
            voucherDao.upsert(
                existing.copy(
                    syncState = SyncState.PENDING_DELETE,
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun saveInvoice(
        workspaceId: String,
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
    ): String {
        val now = System.currentTimeMillis()
        val id = existingId?.takeIf { it.isNotBlank() } ?: "inv_${UUID.randomUUID()}"
        val safeDate = entryDateMillis.coerceAtLeast(1L)
        val safeInvNum = invoiceNumber.trim().ifBlank { "INV-${(now % 100000)}" }.take(40)
        val subtotal = items.sumOf { it.lineTotal }.coerceAtLeast(0.0)
        val safeDiscount = discount.coerceIn(0.0, subtotal)
        val totalAmount = (subtotal - safeDiscount).coerceAtLeast(0.01)
        val safePaid = paidAmount.coerceIn(0.0, totalAmount)
        val itemsJson = encodeInvoiceItems(items).take(16000)

        db.withTransaction {
            val existing = invoiceDao.getById(id)
            val effectiveWorkspace = existing?.workspaceId ?: workspaceId
            val entity = InvoiceEntity(
                id = id,
                workspaceId = effectiveWorkspace,
                invoiceNumber = safeInvNum,
                accountId = account.id,
                accountName = account.name,
                invoiceType = invoiceType.name,
                itemsJson = itemsJson,
                subtotal = subtotal,
                discount = safeDiscount,
                totalAmount = totalAmount,
                paidAmount = safePaid,
                currency = currency.name,
                note = note.trim().take(300),
                entryDateMillis = safeDate,
                syncState = SyncState.PENDING_UPSERT,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
            invoiceDao.upsert(entity)

            if (postToAccountBalance && existing == null) {
                val accEntity = accountDao.getById(account.id)
                if (accEntity != null) {
                    var newDebit = accEntity.totalDebit
                    var newCredit = accEntity.totalCredit
                    var addedCount = 0L

                    if (invoiceType == InvoiceType.SALE) {
                        val debitNote = "[SALE-INV #$safeInvNum] ${note.trim()}".trim().take(300)
                        txDao.upsert(
                            TransactionEntity(
                                id = "tx_${UUID.randomUUID()}",
                                workspaceId = effectiveWorkspace,
                                accountId = accEntity.id,
                                accountName = accEntity.name,
                                type = TransactionType.DEBIT.name,
                                txCategory = TransactionCategory.GOODS.name,
                                amount = totalAmount,
                                currency = currency.name,
                                note = debitNote,
                                entryDateMillis = safeDate,
                                syncState = SyncState.PENDING_UPSERT,
                                createdAtMillis = now,
                                updatedAtMillis = now
                            )
                        )
                        newDebit += totalAmount
                        addedCount++

                        if (safePaid > 0.0) {
                            val payNote = "[SALE-PAY #$safeInvNum] ${note.trim()}".trim().take(300)
                            txDao.upsert(
                                TransactionEntity(
                                    id = "tx_${UUID.randomUUID()}",
                                    workspaceId = effectiveWorkspace,
                                    accountId = accEntity.id,
                                    accountName = accEntity.name,
                                    type = TransactionType.CREDIT.name,
                                    txCategory = TransactionCategory.CURRENCY.name,
                                    amount = safePaid,
                                    currency = currency.name,
                                    note = payNote,
                                    entryDateMillis = safeDate,
                                    syncState = SyncState.PENDING_UPSERT,
                                    createdAtMillis = now + 1L,
                                    updatedAtMillis = now + 1L
                                )
                            )
                            newCredit += safePaid
                            addedCount++
                        }
                    } else {
                        val creditNote = "[PUR-INV #$safeInvNum] ${note.trim()}".trim().take(300)
                        txDao.upsert(
                            TransactionEntity(
                                id = "tx_${UUID.randomUUID()}",
                                workspaceId = effectiveWorkspace,
                                accountId = accEntity.id,
                                accountName = accEntity.name,
                                type = TransactionType.CREDIT.name,
                                txCategory = TransactionCategory.GOODS.name,
                                amount = totalAmount,
                                currency = currency.name,
                                note = creditNote,
                                entryDateMillis = safeDate,
                                syncState = SyncState.PENDING_UPSERT,
                                createdAtMillis = now,
                                updatedAtMillis = now
                            )
                        )
                        newCredit += totalAmount
                        addedCount++

                        if (safePaid > 0.0) {
                            val payNote = "[PUR-PAY #$safeInvNum] ${note.trim()}".trim().take(300)
                            txDao.upsert(
                                TransactionEntity(
                                    id = "tx_${UUID.randomUUID()}",
                                    workspaceId = effectiveWorkspace,
                                    accountId = accEntity.id,
                                    accountName = accEntity.name,
                                    type = TransactionType.DEBIT.name,
                                    txCategory = TransactionCategory.CURRENCY.name,
                                    amount = safePaid,
                                    currency = currency.name,
                                    note = payNote,
                                    entryDateMillis = safeDate,
                                    syncState = SyncState.PENDING_UPSERT,
                                    createdAtMillis = now + 1L,
                                    updatedAtMillis = now + 1L
                                )
                            )
                            newDebit += safePaid
                            addedCount++
                        }
                    }

                    accountDao.upsert(
                        accEntity.copy(
                            totalDebit = newDebit.coerceAtLeast(0.0),
                            totalCredit = newCredit.coerceAtLeast(0.0),
                            transactionCount = accEntity.transactionCount + addedCount,
                            syncState = SyncState.PENDING_UPSERT,
                            updatedAtMillis = now
                        )
                    )
                }
            }
        }
        return id
    }

    suspend fun deleteInvoice(invoiceId: String) {
        val existing = invoiceDao.getById(invoiceId) ?: return
        invoiceDao.upsert(
            existing.copy(
                syncState = SyncState.PENDING_DELETE,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    /**
     * Non-destructive bidirectional sync gated behind Firebase Authentication.
     * Local PENDING_UPSERT and PENDING_DELETE items are ALWAYS pushed first and
     * NEVER wiped or overwritten by remote snapshots when connectivity returns.
     */
    suspend fun syncWithFirestore(workspaceId: String): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Cloud sync requires Google sign-in."))

        val userDoc = firestore.collection("users").document(uid)
        val accountsCol = userDoc.collection("accounts")
        val bankCardsCol = userDoc.collection("bank_cards")
        val txCol = userDoc.collection("transactions")
        val vouchersCol = userDoc.collection("vouchers")
        val invoicesCol = userDoc.collection("invoices")

        return try {
            // 1. Push pending account upserts for active workspace only
            for (acc in accountDao.getPendingUpserts(workspaceId)) {
                val docRef = accountsCol.document(acc.id)
                val remoteSnap = docRef.get().await()
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "workspaceId" to acc.workspaceId,
                    "name" to acc.name.ifBlank { "-" },
                    "phone" to acc.phone,
                    "accountNumber" to acc.accountNumber,
                    "category" to acc.category,
                    "currency" to acc.currency,
                    "note" to acc.note,
                    "priorBalance" to acc.priorBalance,
                    "totalDebit" to acc.totalDebit.coerceAtLeast(0.0),
                    "totalCredit" to acc.totalCredit.coerceAtLeast(0.0),
                    "transactionCount" to acc.transactionCount.coerceAtLeast(0L),
                    "archived" to acc.archived,
                    "updatedAtMillis" to acc.updatedAtMillis.coerceAtLeast(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!remoteSnap.exists()) {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(payload).await()
                } else {
                    docRef.update(payload).await()
                }
                accountDao.upsert(acc.copy(syncState = SyncState.SYNCED))
            }

            // 1b. Push pending bank card upserts
            for (card in bankCardDao.getPendingUpserts(workspaceId)) {
                val docRef = bankCardsCol.document(card.id)
                val remoteSnap = docRef.get().await()
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "workspaceId" to card.workspaceId,
                    "senderAccountId" to card.senderAccountId,
                    "senderName" to card.senderName.ifBlank { "-" },
                    "cardHolderName" to card.cardHolderName.ifBlank { "-" },
                    "cardNumber" to card.cardNumber,
                    "bankName" to card.bankName,
                    "requiredAmount" to card.requiredAmount.coerceAtLeast(0.0),
                    "currency" to card.currency,
                    "note" to card.note,
                    "registrationDateMillis" to card.registrationDateMillis.coerceAtLeast(1L),
                    "updatedAtMillis" to card.updatedAtMillis.coerceAtLeast(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!remoteSnap.exists()) {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(payload).await()
                } else {
                    docRef.update(payload).await()
                }
                bankCardDao.upsert(card.copy(syncState = SyncState.SYNCED))
            }

            // 2. Push pending transaction upserts
            for (tx in txDao.getPendingUpserts(workspaceId)) {
                val docRef = txCol.document(tx.id)
                val remoteSnap = docRef.get().await()
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "workspaceId" to tx.workspaceId,
                    "accountId" to tx.accountId,
                    "accountName" to tx.accountName.ifBlank { "-" },
                    "type" to tx.type,
                    "txCategory" to tx.txCategory,
                    "amount" to tx.amount.coerceAtLeast(0.01),
                    "currency" to tx.currency,
                    "note" to tx.note,
                    "entryDateMillis" to tx.entryDateMillis.coerceAtLeast(1L),
                    "updatedAtMillis" to tx.updatedAtMillis.coerceAtLeast(1L),
                    "goodsName" to tx.goodsName,
                    "goodsUnit" to tx.goodsUnit,
                    "goodsQuantity" to tx.goodsQuantity,
                    "goodsUnitPrice" to tx.goodsUnitPrice,
                    "fxGroupId" to tx.fxGroupId,
                    "fxCounterCurrency" to tx.fxCounterCurrency,
                    "fxRate" to tx.fxRate,
                    "fxCounterAmount" to tx.fxCounterAmount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!remoteSnap.exists()) {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(payload).await()
                } else {
                    docRef.update(payload).await()
                }
                txDao.upsert(tx.copy(syncState = SyncState.SYNCED))
            }

            // 3. Push pending voucher upserts
            for (v in voucherDao.getPendingUpserts(workspaceId)) {
                val docRef = vouchersCol.document(v.id)
                val remoteSnap = docRef.get().await()
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "workspaceId" to v.workspaceId,
                    "accountId" to v.accountId,
                    "accountName" to v.accountName.ifBlank { "-" },
                    "depositorAccountId" to v.depositorAccountId,
                    "depositorName" to v.depositorName,
                    "bankCardId" to v.bankCardId,
                    "cardHolderName" to v.cardHolderName,
                    "bankTag" to v.bankTag,
                    "receiptCode" to v.receiptCode,
                    "totalAmount" to v.totalAmount.coerceAtLeast(0.01),
                    "paidAmount" to v.paidAmount.coerceAtLeast(0.0),
                    "currency" to v.currency,
                    "status" to v.status,
                    "note" to v.note,
                    "entryDateMillis" to v.entryDateMillis.coerceAtLeast(1L),
                    "updatedAtMillis" to v.updatedAtMillis.coerceAtLeast(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!remoteSnap.exists()) {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(payload).await()
                } else {
                    docRef.update(payload).await()
                }
                voucherDao.upsert(v.copy(syncState = SyncState.SYNCED))
            }

            // 3b. Push pending invoice upserts
            for (inv in invoiceDao.getPendingUpserts(workspaceId)) {
                val docRef = invoicesCol.document(inv.id)
                val remoteSnap = docRef.get().await()
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "workspaceId" to inv.workspaceId,
                    "invoiceNumber" to inv.invoiceNumber,
                    "accountId" to inv.accountId,
                    "accountName" to inv.accountName.ifBlank { "-" },
                    "invoiceType" to inv.invoiceType,
                    "itemsJson" to inv.itemsJson,
                    "subtotal" to inv.subtotal.coerceAtLeast(0.0),
                    "discount" to inv.discount.coerceAtLeast(0.0),
                    "totalAmount" to inv.totalAmount.coerceAtLeast(0.01),
                    "paidAmount" to inv.paidAmount.coerceAtLeast(0.0),
                    "currency" to inv.currency,
                    "note" to inv.note,
                    "entryDateMillis" to inv.entryDateMillis.coerceAtLeast(1L),
                    "updatedAtMillis" to inv.updatedAtMillis.coerceAtLeast(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!remoteSnap.exists()) {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(payload).await()
                } else {
                    docRef.update(payload).await()
                }
                invoiceDao.upsert(inv.copy(syncState = SyncState.SYNCED))
            }

            // 4. Push pending deletes
            for (tx in txDao.getPendingDeletes(workspaceId)) {
                txCol.document(tx.id).delete().await()
                txDao.hardDeleteById(tx.id)
            }
            for (v in voucherDao.getPendingDeletes(workspaceId)) {
                vouchersCol.document(v.id).delete().await()
                voucherDao.hardDeleteById(v.id)
            }
            for (inv in invoiceDao.getPendingDeletes(workspaceId)) {
                invoicesCol.document(inv.id).delete().await()
                invoiceDao.hardDeleteById(inv.id)
            }
            for (card in bankCardDao.getPendingDeletes(workspaceId)) {
                bankCardsCol.document(card.id).delete().await()
                bankCardDao.hardDeleteById(card.id)
            }
            for (acc in accountDao.getPendingDeletes(workspaceId)) {
                accountsCol.document(acc.id).delete().await()
                accountDao.hardDeleteById(acc.id)
            }

            // 5. Non-destructive pull from Firestore scoped strictly to [workspaceId]
            val remoteAccounts = accountsCol.get().await().toObjects(LedgerAccount::class.java)
            for (remote in remoteAccounts) {
                val remoteWs = remote.workspaceId.ifBlank { "ws_main" }
                if (remoteWs != workspaceId) continue
                val local = accountDao.getById(remote.id)
                if (local == null || (local.syncState == SyncState.SYNCED && remote.updatedAtMillis > local.updatedAtMillis)) {
                    accountDao.upsert(
                        AccountEntity(
                            id = remote.id,
                            workspaceId = remoteWs,
                            name = remote.name,
                            phone = remote.phone,
                            accountNumber = remote.accountNumber,
                            category = remote.category,
                            currency = remote.currency,
                            note = remote.note,
                            priorBalance = 0.0,
                            totalDebit = remote.totalDebit,
                            totalCredit = remote.totalCredit,
                            transactionCount = remote.transactionCount,
                            archived = remote.archived,
                            syncState = SyncState.SYNCED,
                            createdAtMillis = local?.createdAtMillis ?: remote.updatedAtMillis,
                            updatedAtMillis = remote.updatedAtMillis
                        )
                    )
                }
            }

            val remoteCards = bankCardsCol.get().await().toObjects(BankAccountCard::class.java)
            for (remote in remoteCards) {
                val remoteWs = remote.workspaceId.ifBlank { "ws_main" }
                if (remoteWs != workspaceId) continue
                val local = bankCardDao.getById(remote.id)
                if (local == null || (local.syncState == SyncState.SYNCED && remote.updatedAtMillis > local.updatedAtMillis)) {
                    bankCardDao.upsert(
                        BankCardEntity(
                            id = remote.id,
                            workspaceId = remoteWs,
                            senderAccountId = remote.senderAccountId,
                            senderName = remote.senderName,
                            cardHolderName = remote.cardHolderName,
                            cardNumber = remote.cardNumber,
                            bankName = remote.bankName,
                            requiredAmount = remote.requiredAmount,
                            currency = remote.currency,
                            localImagePath = local?.localImagePath.orEmpty(),
                            note = remote.note,
                            registrationDateMillis = remote.registrationDateMillis,
                            syncState = SyncState.SYNCED,
                            createdAtMillis = local?.createdAtMillis ?: remote.registrationDateMillis,
                            updatedAtMillis = remote.updatedAtMillis
                        )
                    )
                }
            }

            val remoteTxs = txCol.get().await().toObjects(LedgerTransaction::class.java)
            for (remote in remoteTxs) {
                val remoteWs = remote.workspaceId.ifBlank { "ws_main" }
                if (remoteWs != workspaceId) continue
                val local = txDao.getById(remote.id)
                if (local == null || (local.syncState == SyncState.SYNCED && remote.updatedAtMillis > local.updatedAtMillis)) {
                    txDao.upsert(
                        TransactionEntity(
                            id = remote.id,
                            workspaceId = remoteWs,
                            accountId = remote.accountId,
                            accountName = remote.accountName,
                            type = remote.type,
                            txCategory = remote.txCategory,
                            amount = remote.amount,
                            currency = remote.currency,
                            note = remote.note,
                            entryDateMillis = remote.entryDateMillis,
                            syncState = SyncState.SYNCED,
                            createdAtMillis = local?.createdAtMillis ?: remote.entryDateMillis,
                            updatedAtMillis = remote.updatedAtMillis,
                            goodsName = remote.goodsName,
                            goodsUnit = remote.goodsUnit,
                            goodsQuantity = remote.goodsQuantity,
                            goodsUnitPrice = remote.goodsUnitPrice,
                            fxGroupId = remote.fxGroupId,
                            fxCounterCurrency = remote.fxCounterCurrency,
                            fxRate = remote.fxRate,
                            fxCounterAmount = remote.fxCounterAmount
                        )
                    )
                }
            }

            val remoteVouchers = vouchersCol.get().await().toObjects(LedgerVoucher::class.java)
            for (remote in remoteVouchers) {
                val remoteWs = remote.workspaceId.ifBlank { "ws_main" }
                if (remoteWs != workspaceId) continue
                val local = voucherDao.getById(remote.id)
                if (local == null || (local.syncState == SyncState.SYNCED && remote.updatedAtMillis > local.updatedAtMillis)) {
                    voucherDao.upsert(
                        VoucherEntity(
                            id = remote.id,
                            workspaceId = remoteWs,
                            accountId = remote.accountId,
                            accountName = remote.accountName,
                            depositorAccountId = remote.depositorAccountId,
                            depositorName = remote.depositorName,
                            bankCardId = remote.bankCardId,
                            cardHolderName = remote.cardHolderName,
                            bankTag = remote.bankTag,
                            receiptCode = remote.receiptCode,
                            totalAmount = remote.totalAmount,
                            paidAmount = remote.paidAmount,
                            currency = remote.currency,
                            status = remote.status,
                            note = remote.note,
                            localImagePath = local?.localImagePath.orEmpty(),
                            entryDateMillis = remote.entryDateMillis,
                            syncState = SyncState.SYNCED,
                            createdAtMillis = local?.createdAtMillis ?: remote.entryDateMillis,
                            updatedAtMillis = remote.updatedAtMillis
                        )
                    )
                }
            }

            val remoteInvoices = invoicesCol.get().await().toObjects(LedgerInvoice::class.java)
            for (remote in remoteInvoices) {
                val remoteWs = remote.workspaceId.ifBlank { "ws_main" }
                if (remoteWs != workspaceId) continue
                val local = invoiceDao.getById(remote.id)
                if (local == null || (local.syncState == SyncState.SYNCED && remote.updatedAtMillis > local.updatedAtMillis)) {
                    invoiceDao.upsert(
                        InvoiceEntity(
                            id = remote.id,
                            workspaceId = remoteWs,
                            invoiceNumber = remote.invoiceNumber,
                            accountId = remote.accountId,
                            accountName = remote.accountName,
                            invoiceType = remote.invoiceType,
                            itemsJson = remote.itemsJson,
                            subtotal = remote.subtotal,
                            discount = remote.discount,
                            totalAmount = remote.totalAmount,
                            paidAmount = remote.paidAmount,
                            currency = remote.currency,
                            note = remote.note,
                            entryDateMillis = remote.entryDateMillis,
                            syncState = SyncState.SYNCED,
                            createdAtMillis = local?.createdAtMillis ?: remote.entryDateMillis,
                            updatedAtMillis = remote.updatedAtMillis
                        )
                    )
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }
}
