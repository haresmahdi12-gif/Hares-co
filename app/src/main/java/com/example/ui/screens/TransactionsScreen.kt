package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LedgerTransaction
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.i18n.AppStrings
import com.example.ui.components.TransactionRowCard

@Composable
fun TransactionsScreen(
    strings: AppStrings,
    transactions: List<LedgerTransaction>,
    hasAccounts: Boolean,
    onAddTransactionClick: () -> Unit,
    onAddGoodsDealClick: () -> Unit = {},
    onAddFxDealClick: () -> Unit = {},
    onGoToPeopleList: () -> Unit = {},
    onEditTransaction: (LedgerTransaction) -> Unit,
    onDeleteTransaction: (LedgerTransaction) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var categoryFilter by remember { mutableStateOf<TransactionCategory?>(null) }

    val filtered = transactions.filter { tx ->
        val matchesType = typeFilter == null || tx.safeType == typeFilter
        val matchesCategory = categoryFilter == null || tx.safeTxCategory == categoryFilter
        val q = query.trim()
        val matchesQuery = q.isEmpty() ||
            tx.accountName.contains(q, ignoreCase = true) ||
            tx.goodsName.contains(q, ignoreCase = true) ||
            tx.note.contains(q, ignoreCase = true)
        matchesType && matchesCategory && matchesQuery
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onAddTransactionClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("tx_quick_cash_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.cashDealShortLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onAddGoodsDealClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("tx_quick_goods_button")
                ) {
                    Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.goodsDealLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onAddFxDealClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("tx_quick_fx_button")
                ) {
                    Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.fxDealSectionTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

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
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_search_input")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = typeFilter == null && categoryFilter == null,
                        onClick = {
                            typeFilter = null
                            categoryFilter = null
                        },
                        label = { Text("${strings.allFilter} (${transactions.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = typeFilter == TransactionType.DEBIT,
                        onClick = {
                            typeFilter = if (typeFilter == TransactionType.DEBIT) null else TransactionType.DEBIT
                        },
                        label = { Text(TransactionType.DEBIT.label(strings)) }
                    )
                }
                item {
                    FilterChip(
                        selected = typeFilter == TransactionType.CREDIT,
                        onClick = {
                            typeFilter = if (typeFilter == TransactionType.CREDIT) null else TransactionType.CREDIT
                        },
                        label = { Text(TransactionType.CREDIT.label(strings)) }
                    )
                }
                items(TransactionCategory.entries) { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = {
                            categoryFilter = if (categoryFilter == cat) null else cat
                        },
                        label = { Text(cat.label(strings)) }
                    )
                }
            }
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
                if (hasAccounts) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onAddTransactionClick,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.widthIn(8.dp))
                        Text(strings.newTransaction)
                    }
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.selectRegisteredPersonPrompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onGoToPeopleList,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(strings.goToPeopleListLabel)
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        strings = strings,
                        showAccountName = true,
                        onEdit = { onEditTransaction(tx) },
                        onDelete = { onDeleteTransaction(tx) },
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                }
                item { Spacer(modifier = Modifier.height(76.dp)) }
            }
        }
    }
}
