package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountCategory
import com.example.data.model.LedgerAccount
import com.example.data.model.LedgerCurrency
import com.example.data.model.LedgerTransaction
import com.example.data.model.computeAllAccountsCurrencyBalances
import com.example.i18n.AppStrings
import com.example.ui.components.AccountSummaryCard
import com.example.ui.components.CurrencyFilterRow

@Composable
fun AccountsScreen(
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    transactions: List<LedgerTransaction> = emptyList(),
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    onlyWithAccountNumbers: Boolean = false,
    onAccountClick: (LedgerAccount) -> Unit,
    onQuickAddTx: (LedgerAccount) -> Unit,
    onAddAccountClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AccountCategory?>(null) }
    var selectedCurrency by remember { mutableStateOf<LedgerCurrency?>(null) }
    var showArchived by remember { mutableStateOf(false) }

    val balancesByAccount = remember(transactions, orderedCurrencies) {
        computeAllAccountsCurrencyBalances(transactions, orderedCurrencies)
    }

    val filtered = accounts.filter { acc ->
        val matchesArchive = if (showArchived) true else !acc.archived
        val matchesNumFilter = if (onlyWithAccountNumbers) acc.accountNumber.isNotBlank() else true
        val matchesCategory = selectedCategory == null || acc.safeCategory == selectedCategory
        val accBalances = balancesByAccount[acc.id].orEmpty()
        val matchesCurrency = selectedCurrency == null || accBalances.any { it.currency == selectedCurrency }
        val q = searchQuery.trim()
        val matchesQuery = q.isEmpty() ||
            acc.name.contains(q, ignoreCase = true) ||
            acc.accountNumber.contains(q, ignoreCase = true) ||
            acc.phone.contains(q, ignoreCase = true) ||
            acc.note.contains(q, ignoreCase = true)
        matchesArchive && matchesNumFilter && matchesCategory && matchesCurrency && matchesQuery
    }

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
            if (!onlyWithAccountNumbers) {
                Button(
                    onClick = onAddAccountClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("accounts_add_person_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                    Spacer(modifier = Modifier.widthIn(8.dp))
                    Text(strings.newAccount)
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
                    .testTag("accounts_search_input")
            )

            CurrencyFilterRow(
                orderedCurrencies = orderedCurrencies,
                selectedCurrency = selectedCurrency,
                allLabel = strings.allFilter,
                strings = strings,
                onSelect = { cur ->
                    if (cur == null) {
                        selectedCategory = null
                    }
                    selectedCurrency = cur
                },
                trailingChip = {
                    FilterChip(
                        selected = showArchived,
                        onClick = { showArchived = !showArchived },
                        label = { Text(strings.archivedLabel) }
                    )
                }
            )
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = strings.noRecordsFound,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onAddAccountClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                    Spacer(modifier = Modifier.widthIn(8.dp))
                    Text(strings.newAccount)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { account ->
                    AccountSummaryCard(
                        account = account,
                        strings = strings,
                        currencyBalances = balancesByAccount[account.id].orEmpty(),
                        onClick = { onAccountClick(account) },
                        onQuickAddTx = { onQuickAddTx(account) },
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                }
                item { Spacer(modifier = Modifier.height(76.dp)) }
            }
        }
    }
}
