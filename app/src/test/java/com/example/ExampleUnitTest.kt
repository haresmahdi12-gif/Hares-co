package com.example

import com.example.data.local.UserRole
import com.example.data.model.AnalyticsPeriod
import com.example.data.model.BankAccountCard
import com.example.data.model.BankCardFillStatus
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
import com.example.data.model.computeAccountCurrencyBalances
import com.example.data.model.computeAllAccountsCurrencyBalances
import com.example.data.model.computeCardFillStatus
import com.example.data.model.computeDebtAndAssets
import com.example.data.model.computeProfitLoss
import com.example.data.model.filterUnfilledCardsForSender
import com.example.data.model.formatMoney
import com.example.data.model.isCardSelectableForVoucherDate
import com.example.i18n.AppLanguage
import com.example.i18n.Localization
import com.example.i18n.formatTransactionEffectSentence
import androidx.compose.ui.text.AnnotatedString
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.components.formatNumberWithCommas
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun sixLanguagesSupportRtlAndLtrCorrectly() {
        assertEquals(6, AppLanguage.entries.size)
        assertTrue(AppLanguage.KURDISH.isRtl)
        assertTrue(AppLanguage.PERSIAN.isRtl)
        assertTrue(AppLanguage.ARABIC.isRtl)
        assertTrue(AppLanguage.URDU.isRtl)
        assertTrue(AppLanguage.DARI.isRtl)
        assertFalse(AppLanguage.TURKISH.isRtl)

        AppLanguage.entries.forEach { lang ->
            val strings = Localization.get(lang)
            assertEquals("Hares-co", strings.appBrand)
            assertTrue(strings.usernameLabel.isNotBlank())
            assertTrue(strings.passwordLabel.isNotBlank())
            assertTrue(strings.invoicesTitle.isNotBlank())
            assertTrue(strings.balancesTitle.isNotBlank())
            assertTrue(strings.profileTitle.isNotBlank())
            assertTrue(strings.priorBalanceLabel.isNotBlank())
            assertTrue(strings.goodsDealLabel.isNotBlank())
            assertTrue(strings.currencyDealLabel.isNotBlank())
            assertTrue(strings.cardHolderNameLabel.isNotBlank())
            assertTrue(strings.depositorPersonLabel.isNotBlank())
            // Phase 2 translations across all 6 languages
            assertTrue(strings.createWorkspaceOwnerLabel.isNotBlank())
            assertTrue(strings.workspaceNameLabel.isNotBlank())
            assertTrue(strings.isolatedWorkspaceDesc.isNotBlank())
            assertTrue(strings.myAccountantsLabel.isNotBlank())
            assertTrue(strings.roleAccountant.isNotBlank())
            assertTrue(strings.unitPieceLabel.isNotBlank())
            assertTrue(strings.unitKiloLabel.isNotBlank())
            assertTrue(strings.goodsUnitLabel.isNotBlank())
            assertTrue(strings.calculatedTotalLabel.isNotBlank())
            assertTrue(strings.fxDealSectionTitle.isNotBlank())
            assertTrue(strings.baseCurrencyLabel.isNotBlank())
            assertTrue(strings.targetCurrencyLabel.isNotBlank())
            assertTrue(strings.exchangeRateLabel.isNotBlank())
            assertTrue(strings.fxMultiplyRateLabel.isNotBlank())
            assertTrue(strings.fxDivideRateLabel.isNotBlank())
            assertTrue(strings.fxBaseDebitLabel.isNotBlank())
            assertTrue(strings.fxBaseCreditLabel.isNotBlank())
            assertTrue(strings.fxCounterAmountLabel.isNotBlank())
            assertTrue(strings.allCurrenciesBadgeLabel.isNotBlank())
            assertTrue(strings.noTransactionsYetLabel.isNotBlank())
            assertTrue(strings.fxSameCurrencyError.isNotBlank())
            assertTrue(strings.cashDealShortLabel.isNotBlank())
            // Phase 3 translations across all 6 languages
            assertEquals("﴿وَمَا مِن دَابَّةٍ فِي الْأَرْضِ إِلَّا عَلَى اللَّهِ رِزْقُهَا﴾", strings.quranicVerseBanner)
            assertTrue(strings.accountDetailsTitle.isNotBlank())
            assertTrue(strings.balancesTotalsSubtitle.isNotBlank())
            assertTrue(strings.finalNetBalanceLabel.isNotBlank())
            assertTrue(strings.exportAllTotalsPdfLabel.isNotBlank())
            assertTrue(strings.txEffectCustomerOwesYou.isNotBlank())
            assertTrue(strings.txEffectYouOweCustomer.isNotBlank())
            assertTrue(strings.txEffectLiveTitle.isNotBlank())
            assertTrue(strings.projectedBalanceLabel.isNotBlank())
            assertTrue(strings.tutorialTitlePrefix.isNotBlank())
            assertTrue(strings.tutorialGotItLabel.isNotBlank())
            assertTrue(strings.tutorialHelpDesc.isNotBlank())
            assertTrue(strings.tutDashboardBody.isNotBlank())
            assertTrue(strings.tutPeopleBody.isNotBlank())
            assertTrue(strings.tutBalancesBody.isNotBlank())
            assertTrue(strings.tutAccountDetailsBody.isNotBlank())
            assertTrue(strings.tutTransactionsBody.isNotBlank())
            assertTrue(strings.tutVouchersBody.isNotBlank())
            assertTrue(strings.tutInvoicesBody.isNotBlank())
            assertTrue(strings.tutBankCardsBody.isNotBlank())
            assertTrue(strings.tutReportsBody.isNotBlank())
            assertTrue(strings.tutProfileBody.isNotBlank())
            assertTrue(strings.tutUsersBody.isNotBlank())
            assertTrue(strings.tutCloudSyncBody.isNotBlank())
            // Phase 4 translations across all 6 languages
            assertTrue(strings.overfilledStatusLabel.isNotBlank())
            assertTrue(strings.filledStatusLabel.isNotBlank())
            assertTrue(strings.unfilledStatusLabel.isNotBlank())
            assertTrue(strings.excessAmountLabel.isNotBlank())
            assertTrue(strings.searchCurrencyHint.isNotBlank())
            assertTrue(strings.dateFromLabel.isNotBlank())
            assertTrue(strings.dateToLabel.isNotBlank())
            assertTrue(strings.cardVouchersStatsTitle.isNotBlank())
            assertTrue(strings.senderUnfilledAccountsTitle.isNotBlank())
            assertTrue(strings.txLinkedPnlNote.isNotBlank())
            assertTrue(strings.transactionsCountLabel.isNotBlank())
            assertTrue(strings.createWorkspaceAdminLabel.isNotBlank())
        }
        assertEquals("زیادەی بۆ چووە", Localization.get(AppLanguage.KURDISH).overfilledStatusLabel)
    }

    @Test
    fun transactionEffectSentenceCoversDebitAndCreditAcrossLanguages() {
        AppLanguage.entries.forEach { lang ->
            val strings = Localization.get(lang)
            val debitSentence = formatTransactionEffectSentence(
                personName = "محسن",
                formattedAmount = "$500",
                isDebit = true,
                strings = strings
            )
            val creditSentence = formatTransactionEffectSentence(
                personName = "محسن",
                formattedAmount = "$500",
                isDebit = false,
                strings = strings
            )
            assertTrue(debitSentence.contains("محسن"))
            assertTrue(debitSentence.contains("$500"))
            assertTrue(creditSentence.contains("محسن"))
            assertTrue(creditSentence.contains("$500"))
            assertFalse(debitSentence == creditSentence)
        }
    }

    @Test
    fun rbacRolesAndWorkspaceIsolationWorkCorrectly() {
        assertTrue(UserRole.MAIN_ADMIN.canManageUsers)
        assertTrue(UserRole.CO_ADMIN.canManageUsers)
        assertFalse(UserRole.USER.canManageUsers)

        val mainAdmin = StaffUser("u1", "ws_main", "", "main", "Main", UserRole.MAIN_ADMIN, true, "system", 1L)
        val owner = StaffUser("u2", "ws_shop_1", "Shop 1", "owner1", "Owner 1", UserRole.CO_ADMIN, true, "u1", 2L)
        val accountant = StaffUser("u3", "ws_shop_1", "Shop 1", "acc1", "Acc 1", UserRole.USER, true, "u2", 3L)

        assertTrue(mainAdmin.isMainAdmin)
        assertTrue(mainAdmin.isWorkspaceOwner)
        assertFalse(owner.isMainAdmin)
        assertTrue(owner.isWorkspaceOwner)
        assertFalse(accountant.isWorkspaceOwner)
    }

    @Test
    fun multiCurrencyFormattingAndPriorityOrderingWorkCorrectly() {
        assertEquals(21, LedgerCurrency.entries.size)
        assertEquals(LedgerCurrency.IRR, LedgerCurrency.DEFAULT_PRIMARY)

        // Base priority order: USD -> IRR -> CNY -> IQD -> AED -> USDT ...
        val baseOrdered = LedgerCurrency.orderedByUsage(emptyMap())
        assertEquals(
            listOf(
                LedgerCurrency.USD,
                LedgerCurrency.IRR,
                LedgerCurrency.CNY,
                LedgerCurrency.IQD,
                LedgerCurrency.AED,
                LedgerCurrency.USDT
            ),
            baseOrdered.take(6)
        )

        // Usage frequency pushes most-used currency to the top
        val usageOrdered = LedgerCurrency.orderedByUsage(
            mapOf(
                LedgerCurrency.USDT to 5,
                LedgerCurrency.IRR to 2
            )
        )
        assertEquals(LedgerCurrency.USDT, usageOrdered[0])
        assertEquals(LedgerCurrency.IRR, usageOrdered[1])
        assertEquals(LedgerCurrency.USD, usageOrdered[2])

        assertEquals("28,600,000 تمەن", formatMoney(28_600_000.0, LedgerCurrency.IRR))
        assertEquals("1,500,000 د.ع", formatMoney(1_500_000.0, LedgerCurrency.IQD))
        assertEquals("$250.50", formatMoney(250.5, LedgerCurrency.USD))
        assertEquals("500 USDT", formatMoney(500.0, LedgerCurrency.USDT))
        assertEquals("₺100", formatMoney(100.0, LedgerCurrency.TRY))
        assertEquals("500 Rs", formatMoney(500.0, LedgerCurrency.PKR))
        assertEquals("750 ؋", formatMoney(750.0, LedgerCurrency.AFN))
    }

    @Test
    fun strictPerCurrencySeparationNeverMixesCurrenciesForSamePerson() {
        val accounts = listOf(
            LedgerAccount(id = "a1", name = "محسن"),
            LedgerAccount(id = "a2", name = "سۆران")
        )
        val transactions = listOf(
            // Mohsen USD: +1000 DEBIT - 250 CREDIT = +750 USD
            LedgerTransaction(id = "t1", accountId = "a1", accountName = "محسن", type = TransactionType.DEBIT.name, amount = 1_000.0, currency = LedgerCurrency.USD.name),
            LedgerTransaction(id = "t2", accountId = "a1", accountName = "محسن", type = TransactionType.CREDIT.name, amount = 250.0, currency = LedgerCurrency.USD.name),
            // Mohsen IRR: +1,000,000 DEBIT - 5,000,000 CREDIT = -4,000,000 IRR (owner owes Mohsen)
            LedgerTransaction(id = "t3", accountId = "a1", accountName = "محسن", type = TransactionType.DEBIT.name, amount = 1_000_000.0, currency = LedgerCurrency.IRR.name),
            LedgerTransaction(id = "t4", accountId = "a1", accountName = "محسن", type = TransactionType.CREDIT.name, amount = 5_000_000.0, currency = LedgerCurrency.IRR.name),
            // Soran IRR: +2,000,000 DEBIT = +2,000,000 IRR (owes owner)
            LedgerTransaction(id = "t5", accountId = "a2", accountName = "سۆران", type = TransactionType.DEBIT.name, amount = 2_000_000.0, currency = LedgerCurrency.IRR.name)
        )

        val mohsenBalances = computeAccountCurrencyBalances("a1", transactions)
        assertEquals(2, mohsenBalances.size)
        val mohsenUsd = mohsenBalances.first { it.currency == LedgerCurrency.USD }
        val mohsenIrr = mohsenBalances.first { it.currency == LedgerCurrency.IRR }
        assertEquals(750.0, mohsenUsd.netBalance, 0.01)
        assertEquals(-4_000_000.0, mohsenIrr.netBalance, 0.01)

        val allByAcc = computeAllAccountsCurrencyBalances(transactions)
        assertEquals(2, allByAcc["a1"]?.size)
        assertEquals(1, allByAcc["a2"]?.size)

        val irrSummary = computeDebtAndAssets(accounts, transactions, LedgerCurrency.IRR)
        assertEquals(2_000_000.0, irrSummary.totalAssets, 0.01)
        assertEquals(4_000_000.0, irrSummary.totalDebt, 0.01)
        assertEquals(-2_000_000.0, irrSummary.netWorth, 0.01)
        assertFalse(irrSummary.isNetOwnerAssetPositive)

        val usdSummary = computeDebtAndAssets(accounts, transactions, LedgerCurrency.USD)
        assertEquals(750.0, usdSummary.totalAssets, 0.01)
        assertEquals(0.0, usdSummary.totalDebt, 0.01)
        assertEquals(750.0, usdSummary.netWorth, 0.01)
        assertTrue(usdSummary.isNetOwnerAssetPositive)
    }

    @Test
    fun goodsUnitAndFxRateTransactionsPopulateMetadataCleanly() {
        val qty = 12.5
        val unitPrice = 4_000.0
        val total = qty * unitPrice
        val goodsTx = LedgerTransaction(
            id = "g1",
            accountId = "a1",
            accountName = "محسن",
            type = TransactionType.DEBIT.name,
            txCategory = TransactionCategory.GOODS.name,
            amount = total,
            currency = LedgerCurrency.IQD.name,
            goodsName = "برنج",
            goodsUnit = GoodsUnit.KILO.name,
            goodsQuantity = qty,
            goodsUnitPrice = unitPrice
        )
        assertTrue(goodsTx.isGoodsDeal)
        assertEquals(GoodsUnit.KILO, goodsTx.safeGoodsUnit)
        assertEquals(50_000.0, goodsTx.amount, 0.01)

        val pieceTx = LedgerTransaction(
            id = "g2",
            accountId = "a1",
            accountName = "محسن",
            type = TransactionType.CREDIT.name,
            txCategory = TransactionCategory.GOODS.name,
            amount = 3 * 25.0,
            currency = LedgerCurrency.USD.name,
            goodsName = "کارتۆن",
            goodsUnit = GoodsUnit.PIECE.name,
            goodsQuantity = 3.0,
            goodsUnitPrice = 25.0
        )
        assertTrue(pieceTx.isGoodsDeal)
        assertEquals(GoodsUnit.PIECE, pieceTx.safeGoodsUnit)

        // FX Deal: 100 USD DEBIT <-> 150,000 IQD CREDIT at 1,500
        val fxBase = 100.0
        val fxRate = 1_500.0
        val fxCounter = fxBase * fxRate
        val fxLeg1 = LedgerTransaction(
            id = "fx1",
            accountId = "a1",
            accountName = "محسن",
            type = TransactionType.DEBIT.name,
            txCategory = TransactionCategory.CURRENCY.name,
            amount = fxBase,
            currency = LedgerCurrency.USD.name,
            fxGroupId = "fxg_1",
            fxCounterCurrency = LedgerCurrency.IQD.name,
            fxRate = fxRate,
            fxCounterAmount = fxCounter
        )
        val fxLeg2 = LedgerTransaction(
            id = "fx2",
            accountId = "a1",
            accountName = "محسن",
            type = TransactionType.CREDIT.name,
            txCategory = TransactionCategory.CURRENCY.name,
            amount = fxCounter,
            currency = LedgerCurrency.IQD.name,
            fxGroupId = "fxg_1",
            fxCounterCurrency = LedgerCurrency.USD.name,
            fxRate = fxRate,
            fxCounterAmount = fxBase
        )
        assertTrue(fxLeg1.isFxDeal)
        assertTrue(fxLeg2.isFxDeal)
        val fxBalances = computeAccountCurrencyBalances("a1", listOf(fxLeg1, fxLeg2))
        assertEquals(100.0, fxBalances.first { it.currency == LedgerCurrency.USD }.netBalance, 0.01)
        assertEquals(-150_000.0, fxBalances.first { it.currency == LedgerCurrency.IQD }.netBalance, 0.01)
    }

    @Test
    fun profitAndLossAvoidsDoubleCountingAndCoversAllPeriods() {
        val now = System.currentTimeMillis()
        val invoices = listOf(
            LedgerInvoice(
                id = "inv1",
                invoiceNumber = "INV-1",
                accountId = "a1",
                accountName = "ئارام",
                invoiceType = InvoiceType.SALE.name,
                totalAmount = 1_000.0,
                currency = "USD",
                entryDateMillis = now - 60_000L
            ),
            LedgerInvoice(
                id = "inv2",
                invoiceNumber = "INV-2",
                accountId = "a2",
                accountName = "سۆران",
                invoiceType = InvoiceType.PURCHASE.name,
                totalAmount = 400.0,
                currency = "USD",
                entryDateMillis = now - 30_000L
            )
        )
        val txs = listOf(
            LedgerTransaction(
                id = "t1",
                accountId = "a1",
                accountName = "ئارام",
                type = TransactionType.DEBIT.name,
                txCategory = TransactionCategory.GOODS.name,
                amount = 1_000.0,
                currency = "USD",
                note = "[SALE-INV #INV-1]",
                entryDateMillis = now - 60_000L
            ),
            LedgerTransaction(
                id = "t2",
                accountId = "a1",
                accountName = "ئارام",
                type = TransactionType.CREDIT.name,
                txCategory = TransactionCategory.CURRENCY.name,
                amount = 200.0,
                currency = "USD",
                note = "Direct receipt",
                entryDateMillis = now - 10_000L
            )
        )
        assertEquals(TransactionCategory.GOODS, txs[0].safeTxCategory)
        assertEquals(TransactionCategory.CURRENCY, txs[1].safeTxCategory)

        val summary = computeProfitLoss(
            invoices = invoices,
            transactions = txs,
            period = AnalyticsPeriod.DAILY,
            currency = LedgerCurrency.USD,
            nowMillis = now
        )
        assertEquals(1_200.0, summary.totalProfit, 0.01)
        assertEquals(400.0, summary.totalLoss, 0.01)
        assertEquals(800.0, summary.netProfit, 0.01)
        assertEquals(75f, summary.profitPercent, 0.5f)
        assertEquals(25f, summary.lossPercent, 0.5f)
        assertEquals(1, summary.transactionCount)
        assertEquals(2, summary.invoiceCount)
        assertEquals(200.0, summary.transactionProfit, 0.01)
        assertEquals(0.0, summary.transactionLoss, 0.01)
        assertEquals(1_000.0, summary.invoiceProfit, 0.01)
        assertEquals(400.0, summary.invoiceLoss, 0.01)
        assertEquals(4, summary.buckets.size)
    }

    @Test
    fun invoiceLineItemBankCardAndThemePresetsAreValid() {
        val line = InvoiceLineItem("Sugar", quantity = 3.0, unitPrice = 2_500.0)
        assertEquals(7_500.0, line.lineTotal, 0.01)

        val card = BankAccountCard(
            id = "c1",
            senderAccountId = "a1",
            senderName = "ئارام",
            cardHolderName = "حسین کریمی",
            requiredAmount = 50_000_000.0,
            currency = LedgerCurrency.IRR.name
        )
        assertEquals(LedgerCurrency.IRR, card.safeCurrency)
        assertEquals(3, ThemeMode.entries.size)
        assertEquals(6, AppColorTheme.entries.size)
        assertEquals(AppColorTheme.EMERALD_GOLD, AppColorTheme.fromRaw("UNKNOWN"))
    }

    @Test
    fun thousandsSeparatorFormattingAndCursorMappingWorkCorrectly() {
        assertEquals("", formatNumberWithCommas(""))
        assertEquals("999", formatNumberWithCommas("999"))
        assertEquals("3,000", formatNumberWithCommas("3000"))
        assertEquals("45,456", formatNumberWithCommas("45456"))
        assertEquals("234,334,500", formatNumberWithCommas("234334500"))
        assertEquals("234,334,500.75", formatNumberWithCommas("234334500.75"))
        assertEquals(".5", formatNumberWithCommas(".5"))

        assertEquals("234334500.75", sanitizeDecimalInput("234,334,500..75abc"))
        assertEquals("3000", sanitizeDecimalInput("۳۰۰۰"))
        assertEquals("45456.5", sanitizeDecimalInput("٤٥٤٥٦.٥"))

        val transformation = ThousandSeparatorVisualTransformation()
        listOf("", "3", "3000", "45456", "234334500", "234334500.75", ".25").forEach { raw ->
            val result = transformation.filter(AnnotatedString(raw))
            assertEquals(formatNumberWithCommas(raw), result.text.text)

            var prevTrans = -1
            for (o in 0..raw.length) {
                val mapped = result.offsetMapping.originalToTransformed(o)
                assertTrue(mapped in 0..result.text.text.length)
                assertTrue(mapped >= prevTrans)
                prevTrans = mapped
            }

            var prevOrig = -1
            for (t in 0..result.text.text.length) {
                val mapped = result.offsetMapping.transformedToOriginal(t)
                assertTrue(mapped in 0..raw.length)
                assertTrue(mapped >= prevOrig)
                prevOrig = mapped
            }
        }
    }

    @Test
    fun currencyCountryFlagsAndSearchMatchCodesNamesAndCountries() {
        LedgerCurrency.entries.forEach { cur ->
            assertTrue(cur.flag.isNotBlank())
            assertTrue(cur.countryNameKu.isNotBlank())
            assertTrue(cur.countryNameEn.isNotBlank())
        }
        assertEquals("🇮🇷", LedgerCurrency.IRR.flag)
        assertEquals("🇮🇶", LedgerCurrency.IQD.flag)
        assertEquals("🇺🇸", LedgerCurrency.USD.flag)

        assertTrue(LedgerCurrency.IRR.matchesSearch("ئێران"))
        assertTrue(LedgerCurrency.IRR.matchesSearch("iran"))
        assertTrue(LedgerCurrency.IQD.matchesSearch("Iraq"))
        assertTrue(LedgerCurrency.USDT.matchesSearch("tether"))
        assertTrue(LedgerCurrency.TRY.matchesSearch("TRY"))
        assertFalse(LedgerCurrency.TRY.matchesSearch("ئەمریکا"))
    }

    @Test
    fun bankCardFillStatusPastDayHidingAndSenderUnfilledStatsWorkCorrectly() {
        assertEquals(BankCardFillStatus.UNDERFILLED, computeCardFillStatus(1_000.0, 900.0))
        assertEquals(BankCardFillStatus.EXACTLY_FILLED, computeCardFillStatus(1_000.0, 1_000.0))
        assertEquals(BankCardFillStatus.OVERFILLED, computeCardFillStatus(1_000.0, 1_250.0))

        val dayMs = 86_400_000L
        val today = 1_796_000_000_000L
        val yesterday = today - dayMs

        val filledYesterdayCard = BankAccountCard(
            id = "c_old",
            senderAccountId = "s1",
            senderName = "ئارام",
            cardHolderName = "علی رضایی",
            requiredAmount = 1_000.0,
            currency = LedgerCurrency.USD.name,
            registrationDateMillis = yesterday
        )
        val unfilledCard = BankAccountCard(
            id = "c_open",
            senderAccountId = "s1",
            senderName = "ئارام",
            cardHolderName = "کریم حسنی",
            requiredAmount = 2_000.0,
            currency = LedgerCurrency.USD.name,
            registrationDateMillis = yesterday
        )
        val otherSenderCard = BankAccountCard(
            id = "c_other",
            senderAccountId = "s2",
            senderName = "سۆران",
            cardHolderName = "محسن",
            requiredAmount = 500.0,
            currency = LedgerCurrency.USD.name,
            registrationDateMillis = yesterday
        )

        val vouchers = listOf(
            LedgerVoucher(
                id = "v1",
                bankCardId = "c_old",
                cardHolderName = "علی رضایی",
                paidAmount = 1_000.0,
                totalAmount = 1_000.0,
                entryDateMillis = yesterday
            ),
            LedgerVoucher(
                id = "v2",
                bankCardId = "c_open",
                cardHolderName = "کریم حسنی",
                paidAmount = 500.0,
                totalAmount = 500.0,
                entryDateMillis = yesterday
            )
        )

        // Filled on previous day -> hidden when creating a voucher for today
        assertFalse(
            isCardSelectableForVoucherDate(
                card = filledYesterdayCard,
                vouchers = vouchers,
                selectedVoucherDateMillis = today,
                todayMillis = today
            )
        )
        // Revealed when voucher date is set back to yesterday
        assertTrue(
            isCardSelectableForVoucherDate(
                card = filledYesterdayCard,
                vouchers = vouchers,
                selectedVoucherDateMillis = yesterday,
                todayMillis = today
            )
        )
        // Revealed when editing a voucher linked to that card
        assertTrue(
            isCardSelectableForVoucherDate(
                card = filledYesterdayCard,
                vouchers = vouchers,
                selectedVoucherDateMillis = today,
                todayMillis = today,
                editingBankCardId = "c_old"
            )
        )
        // Unfilled card stays selectable on today's date
        assertTrue(
            isCardSelectableForVoucherDate(
                card = unfilledCard,
                vouchers = vouchers,
                selectedVoucherDateMillis = today,
                todayMillis = today
            )
        )

        val senderUnfilled = filterUnfilledCardsForSender(
            referenceCard = filledYesterdayCard,
            allCards = listOf(filledYesterdayCard, unfilledCard, otherSenderCard),
            vouchers = vouchers
        )
        assertEquals(listOf(unfilledCard to 500.0), senderUnfilled)
    }
}

