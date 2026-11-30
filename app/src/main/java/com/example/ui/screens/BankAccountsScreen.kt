package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BankAccountCard
import com.example.data.model.BankCardFillStatus
import com.example.data.model.LedgerCurrency
import com.example.data.model.LedgerVoucher
import com.example.data.model.VoucherStatus
import com.example.data.model.computeCardDepositedAmount
import com.example.data.model.computeCardFillStatus
import com.example.data.model.filterUnfilledCardsForSender
import com.example.data.model.formatMoney
import com.example.data.model.localDayKey
import com.example.i18n.AppStrings
import com.example.ui.theme.CreditEmerald
import com.example.ui.theme.CreditEmeraldBg
import com.example.ui.theme.DebitCrimson
import com.example.ui.theme.DebitCrimsonBg
import com.example.ui.theme.OverfillBlue
import com.example.ui.theme.OverfillBlueBg
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BankAccountsScreen(
    strings: AppStrings,
    bankCards: List<BankAccountCard>,
    vouchers: List<LedgerVoucher>,
    defaultCurrency: LedgerCurrency,
    hasAccounts: Boolean,
    onBack: () -> Unit,
    onGoToPeopleList: () -> Unit,
    onGoToBalances: () -> Unit,
    onAddCardClick: () -> Unit,
    onEditCard: (BankAccountCard) -> Unit,
    onDeleteCard: (BankAccountCard) -> Unit,
    onQuickAddVoucher: (BankAccountCard) -> Unit
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var fromDateMillis by remember { mutableStateOf<Long?>(null) }
    var toDateMillis by remember { mutableStateOf<Long?>(null) }
    // null = closed, true = selecting From date, false = selecting To date
    var pickingRangeStart by remember { mutableStateOf<Boolean?>(null) }
    var statsVouchersCard by remember { mutableStateOf<BankAccountCard?>(null) }
    var statsSenderCard by remember { mutableStateOf<BankAccountCard?>(null) }

    val dayFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val filteredCards = remember(bankCards, searchQuery, fromDateMillis, toDateMillis) {
        val q = searchQuery.trim()
        val fromKey = fromDateMillis?.let { localDayKey(it) }
        val toKey = toDateMillis?.let { localDayKey(it) }
        bankCards.filter { card ->
            val cardDateMs = card.registrationDateMillis.takeIf { d -> d > 0L } ?: card.updatedAtMillis
            val cardDayKey = if (cardDateMs > 0L) localDayKey(cardDateMs) else 0
            val matchesFrom = fromKey == null || cardDayKey >= fromKey
            val matchesTo = toKey == null || cardDayKey <= toKey
            val matchesQuery = q.isEmpty() ||
                card.cardHolderName.contains(q, ignoreCase = true) ||
                card.senderName.contains(q, ignoreCase = true) ||
                card.bankName.contains(q, ignoreCase = true) ||
                card.cardNumber.contains(q, ignoreCase = true)
            matchesFrom && matchesTo && matchesQuery
        }
    }

    val depositedByCard = remember(filteredCards, vouchers) {
        filteredCards.associate { card ->
            card.id to computeCardDepositedAmount(card, vouchers)
        }
    }

    val summaryCurrency = filteredCards.firstOrNull()?.safeCurrency ?: defaultCurrency
    val scopedForSummary = filteredCards.filter { it.safeCurrency == summaryCurrency }
    val totalRequired = scopedForSummary.sumOf { it.requiredAmount }
    val totalDeposited = scopedForSummary.sumOf { depositedByCard[it.id] ?: 0.0 }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        if (hasAccounts) onAddCardClick() else onGoToPeopleList()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("bank_cards_add_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.newBankCardLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onGoToBalances,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.balancesTitle, maxLines = 1)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = strings.deleteLabel)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bank_cards_search_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = fromDateMillis == null && toDateMillis == null,
                    onClick = {
                        fromDateMillis = null
                        toDateMillis = null
                    },
                    label = { Text("${strings.allDatesLabel} (${bankCards.size})") },
                    modifier = Modifier.testTag("bank_cards_all_dates_chip")
                )
                FilterChip(
                    selected = fromDateMillis != null,
                    onClick = { pickingRangeStart = true },
                    leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        val dateText = fromDateMillis?.let { dayFormatter.format(Date(it)) } ?: "…"
                        Text("${strings.dateFromLabel}: $dateText")
                    },
                    modifier = Modifier.testTag("bank_cards_date_from_chip")
                )
                FilterChip(
                    selected = toDateMillis != null,
                    onClick = { pickingRangeStart = false },
                    leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        val dateText = toDateMillis?.let { dayFormatter.format(Date(it)) } ?: "…"
                        Text("${strings.dateToLabel}: $dateText")
                    },
                    modifier = Modifier.testTag("bank_cards_date_to_chip")
                )
            }

            if (filteredCards.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = DebitCrimsonBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${strings.requiredAmountLabel} (${summaryCurrency.code})",
                                style = MaterialTheme.typography.labelSmall,
                                color = DebitCrimson,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatMoney(totalRequired, summaryCurrency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = DebitCrimson
                            )
                        }
                    }
                    Surface(
                        color = CreditEmeraldBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${strings.depositedSoFarLabel} (${summaryCurrency.code})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CreditEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatMoney(totalDeposited, summaryCurrency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CreditEmerald
                            )
                        }
                    }
                }
            }
        }

        if (filteredCards.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (hasAccounts) strings.addBankCardPrompt else strings.selectRegisteredPersonPrompt,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { if (hasAccounts) onAddCardClick() else onGoToPeopleList() },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (hasAccounts) strings.newBankCardLabel else strings.goToPeopleListLabel)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredCards, key = { it.id }) { card ->
                    val deposited = depositedByCard[card.id] ?: 0.0
                    BankCardItem(
                        card = card,
                        depositedAmount = deposited,
                        strings = strings,
                        dayFormatter = dayFormatter,
                        onShowCardVouchersStats = { statsVouchersCard = card },
                        onShowSenderUnfilledStats = { statsSenderCard = card },
                        onEdit = { onEditCard(card) },
                        onDelete = { onDeleteCard(card) },
                        onQuickAddVoucher = { onQuickAddVoucher(card) },
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                }
                item { Spacer(modifier = Modifier.height(76.dp)) }
            }
        }
    }

    pickingRangeStart?.let { isStart ->
        val initialMillis = (if (isStart) fromDateMillis else toDateMillis) ?: System.currentTimeMillis()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { pickingRangeStart = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { chosen ->
                            if (isStart) {
                                fromDateMillis = chosen
                                if (toDateMillis != null && localDayKey(chosen) > localDayKey(toDateMillis!!)) {
                                    toDateMillis = chosen
                                }
                            } else {
                                toDateMillis = chosen
                                if (fromDateMillis != null && localDayKey(chosen) < localDayKey(fromDateMillis!!)) {
                                    fromDateMillis = chosen
                                }
                            }
                        }
                        pickingRangeStart = null
                    }
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { pickingRangeStart = null }) { Text(strings.cancelLabel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    statsVouchersCard?.let { card ->
        val matchingVouchers = remember(card, vouchers) {
            vouchers.filter { card.matchesVoucher(it) }
                .sortedByDescending { it.entryDateMillis }
        }
        val cardDeposited = remember(matchingVouchers) {
            matchingVouchers.sumOf { it.paidAmount.takeIf { p -> p > 0.0 } ?: it.totalAmount }
        }
        val approvedCount = matchingVouchers.count { it.safeStatus == VoucherStatus.APPROVED }
        val completedCount = matchingVouchers.count { it.safeStatus == VoucherStatus.COMPLETED }
        val newCount = matchingVouchers.count { it.safeStatus == VoucherStatus.NEW }
        val cur = card.safeCurrency

        AlertDialog(
            onDismissRequest = { statsVouchersCard = null },
            title = {
                Text(
                    text = "${strings.cardVouchersStatsTitle} ${card.cardHolderName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${strings.cardSentByLabel}: ${card.senderName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${strings.requiredAmountLabel}: ${formatMoney(card.requiredAmount, cur)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "${strings.depositedSoFarLabel}: ${formatMoney(cardDeposited, cur)} (${matchingVouchers.size})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.statusNew}: $newCount • ${strings.statusApproved}: $approvedCount • ${strings.statusCompleted}: $completedCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (matchingVouchers.isEmpty()) {
                        Text(
                            text = strings.noRecordsFound,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(matchingVouchers, key = { it.id }) { v ->
                                val amt = v.paidAmount.takeIf { p -> p > 0.0 } ?: v.totalAmount
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = v.depositorName.ifBlank { v.accountName },
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = listOfNotNull(
                                                v.entryDateMillis.takeIf { it > 0L }?.let { dayFormatter.format(Date(it)) },
                                                v.receiptCode.takeIf { it.isNotBlank() },
                                                v.safeStatus.label(strings)
                                            ).joinToString(" • ")
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = formatMoney(amt, v.safeCurrency),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = CreditEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { statsVouchersCard = null }) {
                    Text(strings.closeLabel)
                }
            }
        )
    }

    statsSenderCard?.let { senderCard ->
        val unfilledCardPairs = remember(senderCard, bankCards, vouchers) {
            filterUnfilledCardsForSender(senderCard, bankCards, vouchers)
        }
        val senderCur = senderCard.safeCurrency
        val scopedCards = unfilledCardPairs.filter { (c, _) -> c.safeCurrency == senderCur }
        val sumRequired = scopedCards.sumOf { (c, _) -> c.requiredAmount }
        val sumDeposited = scopedCards.sumOf { (_, dep) -> dep }
        val sumRemaining = (sumRequired - sumDeposited).coerceAtLeast(0.0)

        AlertDialog(
            onDismissRequest = { statsSenderCard = null },
            title = {
                Text(
                    text = "${strings.senderUnfilledAccountsTitle} ${senderCard.senderName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = DebitCrimsonBg.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${strings.unfilledStatusLabel}: ${unfilledCardPairs.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = DebitCrimson,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.requiredAmountLabel} (${senderCur.code}): ${formatMoney(sumRequired, senderCur)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "${strings.depositedSoFarLabel}: ${formatMoney(sumDeposited, senderCur)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreditEmerald
                            )
                            Text(
                                text = "${strings.remainingLabel}: ${formatMoney(sumRemaining, senderCur)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = DebitCrimson
                            )
                        }
                    }

                    if (unfilledCardPairs.isEmpty()) {
                        Text(
                            text = strings.filledStatusLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreditEmerald,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(unfilledCardPairs, key = { (c, _) -> c.id }) { (itemCard, dep) ->
                                val rem = (itemCard.requiredAmount - dep).coerceAtLeast(0.0)
                                val dMs = itemCard.registrationDateMillis.takeIf { it > 0L } ?: itemCard.updatedAtMillis
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = itemCard.cardHolderName,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${strings.remainingLabel}: ${formatMoney(rem, itemCard.safeCurrency)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = DebitCrimson,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "${dayFormatter.format(Date(dMs))} • ${formatMoney(dep, itemCard.safeCurrency)} / ${formatMoney(itemCard.requiredAmount, itemCard.safeCurrency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { statsSenderCard = null }) {
                    Text(strings.closeLabel)
                }
            }
        )
    }
}

@Composable
private fun BankCardItem(
    card: BankAccountCard,
    depositedAmount: Double,
    strings: AppStrings,
    dayFormatter: SimpleDateFormat,
    onShowCardVouchersStats: () -> Unit,
    onShowSenderUnfilledStats: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onQuickAddVoucher: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandPhoto by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val cur = card.safeCurrency
    val hasPhoto = card.localImagePath.isNotBlank() && File(card.localImagePath).exists()
    val required = card.requiredAmount.coerceAtLeast(0.0)
    val fillStatus = computeCardFillStatus(required, depositedAmount)
    val remaining = (required - depositedAmount).coerceAtLeast(0.0)
    val excess = (depositedAmount - required).coerceAtLeast(0.0)
    val progress = if (required > 0.0) (depositedAmount / required).toFloat().coerceIn(0f, 1f) else 0f
    val dateMs = card.registrationDateMillis.takeIf { it > 0L } ?: card.updatedAtMillis

    val statusColor = when (fillStatus) {
        BankCardFillStatus.UNDERFILLED -> DebitCrimson
        BankCardFillStatus.EXACTLY_FILLED -> CreditEmerald
        BankCardFillStatus.OVERFILLED -> OverfillBlue
    }
    val statusBg = when (fillStatus) {
        BankCardFillStatus.UNDERFILLED -> DebitCrimsonBg
        BankCardFillStatus.EXACTLY_FILLED -> CreditEmeraldBg
        BankCardFillStatus.OVERFILLED -> OverfillBlueBg
    }
    val statusText = when (fillStatus) {
        BankCardFillStatus.UNDERFILLED -> strings.unfilledStatusLabel
        BankCardFillStatus.EXACTLY_FILLED -> strings.filledStatusLabel
        BankCardFillStatus.OVERFILLED -> strings.overfilledStatusLabel
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("bank_card_item_${card.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (hasPhoto) {
                        AsyncImage(
                            model = File(card.localImagePath),
                            contentDescription = card.cardHolderName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { expandPhoto = !expandPhoto }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(statusBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = statusColor
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.cardHolderName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val bankSub = listOfNotNull(
                            card.bankName.takeIf { it.isNotBlank() },
                            card.cardNumber.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (bankSub.isNotBlank()) {
                            Text(
                                text = bankSub,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = statusBg,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.padding(top = 3.dp)
                        ) {
                            val badgeLabel = if (fillStatus == BankCardFillStatus.OVERFILLED && excess > 0.005) {
                                "$statusText • +${formatMoney(excess, cur)}"
                            } else {
                                statusText
                            }
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag("bank_card_status_${card.id}")
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bank_card_menu_${card.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = strings.editLabel
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) },
                            text = { Text("${strings.cardVouchersStatsTitle} ${card.cardHolderName}") },
                            onClick = {
                                showMenu = false
                                onShowCardVouchersStats()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Assessment, contentDescription = null) },
                            text = { Text("${strings.senderUnfilledAccountsTitle} ${card.senderName}") },
                            onClick = {
                                showMenu = false
                                onShowSenderUnfilledStats()
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            text = { Text(strings.editLabel) },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            text = { Text(strings.deleteLabel, color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            if (expandPhoto && hasPhoto) {
                AsyncImage(
                    model = File(card.localImagePath),
                    contentDescription = card.cardHolderName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { expandPhoto = false }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${strings.requiredAmountLabel}: ${formatMoney(required, cur)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${strings.depositedSoFarLabel}: ${formatMoney(depositedAmount, cur)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }

            if (required > 0.0) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = statusColor,
                    trackColor = statusColor.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${strings.cardSentByLabel}: ${card.senderName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${strings.cardRegistrationDateLabel}: ${dayFormatter.format(Date(dateMs))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    when (fillStatus) {
                        BankCardFillStatus.UNDERFILLED -> if (remaining > 0.005) {
                            Text(
                                text = "${strings.remainingLabel}: ${formatMoney(remaining, cur)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DebitCrimson,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        BankCardFillStatus.OVERFILLED -> Text(
                            text = "${strings.overfilledStatusLabel}: +${formatMoney(excess, cur)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = OverfillBlue,
                            fontWeight = FontWeight.Bold
                        )
                        BankCardFillStatus.EXACTLY_FILLED -> Text(
                            text = strings.filledStatusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = CreditEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onQuickAddVoucher,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.newVoucher, maxLines = 1)
                }
            }
        }
    }
}

