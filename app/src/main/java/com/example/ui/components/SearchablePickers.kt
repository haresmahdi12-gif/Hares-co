package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BankAccountCard
import com.example.data.model.LedgerAccount
import com.example.data.model.LedgerCurrency
import com.example.data.model.formatMoney
import com.example.i18n.AppStrings

/**
 * Searchable Person Picker showing ONLY registered person names from "ڕیزی کەسەکان"
 * (no phone numbers, account numbers, or currency codes cluttering the selection).
 */
@Composable
fun SearchablePersonPickerField(
    label: String,
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    selectedAccount: LedgerAccount?,
    onSelect: (LedgerAccount) -> Unit,
    onGoToPeopleList: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "person_picker"
) {
    val activeAccounts = remember(accounts) {
        accounts.filter { !it.archived }.sortedBy { it.name.lowercase() }
    }
    var showDialog by remember { mutableStateOf(false) }

    if (activeAccounts.isEmpty()) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.selectRegisteredPersonPrompt,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(onClick = onGoToPeopleList) {
                    Text(strings.goToPeopleListLabel)
                }
            }
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = selectedAccount?.name ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                placeholder = { Text(strings.receiverAccountLabel) },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_field")
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showDialog = true }
            )
        }
    }

    if (showDialog) {
        var query by remember { mutableStateOf("") }
        val filtered = remember(activeAccounts, query) {
            val q = query.trim()
            if (q.isEmpty()) activeAccounts
            else activeAccounts.filter { it.name.contains(q, ignoreCase = true) }
        }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(strings.searchPersonHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = strings.deleteLabel)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagPrefix}_search_input")
                    )

                    if (filtered.isEmpty()) {
                        Text(
                            text = strings.noRecordsFound,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(filtered, key = { it.id }) { acc ->
                                val isSelected = selectedAccount?.id == acc.id
                                Surface(
                                    onClick = {
                                        onSelect(acc)
                                        showDialog = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("${testTagPrefix}_item_${acc.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = acc.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(strings.closeLabel)
                }
            }
        )
    }
}

/**
 * Searchable Bank Card Picker connected to "بەشی ژمارە حسابەکان" so receipt/voucher entry
 * links directly to the registered bank card holder & card sender.
 */
@Composable
fun SearchableBankCardPickerField(
    label: String,
    strings: AppStrings,
    bankCards: List<BankAccountCard>,
    selectedCard: BankAccountCard?,
    onSelect: (BankAccountCard) -> Unit,
    onGoToAccountNumbers: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "bank_card_picker"
) {
    var showDialog by remember { mutableStateOf(false) }

    if (bankCards.isEmpty()) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.addBankCardPrompt,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(onClick = onGoToAccountNumbers) {
                    Text(strings.goToAccountNumbersLabel)
                }
            }
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = selectedCard?.cardHolderName ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                placeholder = { Text(strings.selectedBankAccountLabel) },
                leadingIcon = { Icon(Icons.Rounded.CreditCard, contentDescription = null) },
                trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, contentDescription = null) },
                supportingText = selectedCard?.let { card ->
                    {
                        Text(
                            text = "${strings.cardSentByLabel}: ${card.senderName} • ${formatMoney(card.requiredAmount, card.safeCurrency)}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_field")
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showDialog = true }
            )
        }
    }

    if (showDialog) {
        var query by remember { mutableStateOf("") }
        val filtered = remember(bankCards, query) {
            val q = query.trim()
            if (q.isEmpty()) bankCards
            else bankCards.filter {
                it.cardHolderName.contains(q, ignoreCase = true) ||
                    it.senderName.contains(q, ignoreCase = true) ||
                    it.bankName.contains(q, ignoreCase = true) ||
                    it.cardNumber.contains(q, ignoreCase = true)
            }
        }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(strings.searchPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = strings.deleteLabel)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (filtered.isEmpty()) {
                        Text(
                            text = strings.noRecordsFound,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filtered, key = { it.id }) { card ->
                                val isSelected = selectedCard?.id == card.id
                                Surface(
                                    onClick = {
                                        onSelect(card)
                                        showDialog = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = card.cardHolderName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append("${strings.cardSentByLabel}: ${card.senderName}")
                                                    if (card.bankName.isNotBlank()) append(" • ${card.bankName}")
                                                    append(" • ${formatMoney(card.requiredAmount, card.safeCurrency)}")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isSelected) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(strings.closeLabel)
                }
            }
        )
    }
}

/**
 * Searchable currency selector displaying all world currencies + USDT with country flags & country names,
 * dynamically ordered by account usage frequency (and base priority USD -> IRR -> CNY -> IQD -> AED -> USDT -> others).
 */
@Composable
fun CurrencySelectorRow(
    orderedCurrencies: List<LedgerCurrency>,
    selectedCurrency: LedgerCurrency,
    onSelect: (LedgerCurrency) -> Unit,
    modifier: Modifier = Modifier,
    strings: AppStrings? = null
) {
    var showSearchDialog by remember { mutableStateOf(false) }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        item(key = "currency_search_trigger") {
            OutlinedButton(
                onClick = { showSearchDialog = true },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .testTag("currency_search_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = strings?.searchCurrencyHint ?: "Search currency",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${selectedCurrency.flag} ${selectedCurrency.countryNameKu}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
        items(orderedCurrencies, key = { it.code }) { cur ->
            FilterChip(
                selected = selectedCurrency == cur,
                onClick = { onSelect(cur) },
                label = {
                    val labelText = if (cur == LedgerCurrency.IRR) {
                        "${cur.flag} ${cur.code} (${cur.symbol})"
                    } else {
                        "${cur.flag} ${cur.code} ${cur.symbol}"
                    }
                    Text(labelText, maxLines = 1)
                }
            )
        }
    }

    if (showSearchDialog) {
        CurrencySearchDialog(
            orderedCurrencies = orderedCurrencies,
            selectedCurrency = selectedCurrency,
            strings = strings,
            onSelect = {
                onSelect(it)
                showSearchDialog = false
            },
            onDismiss = { showSearchDialog = false }
        )
    }
}

/**
 * Filter strip supporting "All" + searchable currency selection with country flags & names.
 */
@Composable
fun CurrencyFilterRow(
    orderedCurrencies: List<LedgerCurrency>,
    selectedCurrency: LedgerCurrency?,
    allLabel: String,
    strings: AppStrings,
    onSelect: (LedgerCurrency?) -> Unit,
    modifier: Modifier = Modifier,
    trailingChip: (@Composable () -> Unit)? = null
) {
    var showSearchDialog by remember { mutableStateOf(false) }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        item(key = "filter_all") {
            FilterChip(
                selected = selectedCurrency == null,
                onClick = { onSelect(null) },
                label = { Text(allLabel) }
            )
        }
        item(key = "filter_currency_search") {
            OutlinedButton(
                onClick = { showSearchDialog = true },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = strings.searchCurrencyHint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = selectedCurrency?.let { "${it.flag} ${it.countryNameKu}" } ?: strings.currencyLabel,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
        }
        items(orderedCurrencies, key = { it.code }) { cur ->
            FilterChip(
                selected = selectedCurrency == cur,
                onClick = { onSelect(if (selectedCurrency == cur) null else cur) },
                label = { Text("${cur.flag} ${cur.code}") }
            )
        }
        if (trailingChip != null) {
            item(key = "filter_trailing") {
                trailingChip()
            }
        }
    }

    if (showSearchDialog) {
        CurrencySearchDialog(
            orderedCurrencies = orderedCurrencies,
            selectedCurrency = selectedCurrency,
            strings = strings,
            onSelect = {
                onSelect(it)
                showSearchDialog = false
            },
            onDismiss = { showSearchDialog = false }
        )
    }
}

@Composable
private fun CurrencySearchDialog(
    orderedCurrencies: List<LedgerCurrency>,
    selectedCurrency: LedgerCurrency?,
    strings: AppStrings?,
    onSelect: (LedgerCurrency) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filteredCurrencies = remember(orderedCurrencies, query) {
        orderedCurrencies.filter { it.matchesSearch(query) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings?.currencyLabel ?: "Currency",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings?.searchCurrencyHint ?: "Search currency or country…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = strings?.deleteLabel ?: "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("currency_search_input")
                )

                if (filteredCurrencies.isEmpty()) {
                    Text(
                        text = strings?.noRecordsFound ?: "No records found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(filteredCurrencies, key = { it.code }) { cur ->
                            val isSelected = selectedCurrency == cur
                            Surface(
                                onClick = { onSelect(cur) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("currency_picker_item_${cur.code}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = cur.flag,
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${cur.code} (${cur.symbol}) • ${cur.kurdishName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${cur.countryNameKu} • ${cur.countryNameEn}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings?.closeLabel ?: "Close")
            }
        }
    )
}


