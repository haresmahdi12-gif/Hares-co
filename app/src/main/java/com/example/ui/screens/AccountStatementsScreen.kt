package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LedgerAccount
import com.example.data.model.LedgerCurrency
import com.example.data.model.LedgerTransaction
import com.example.data.model.computeAllAccountsCurrencyBalances
import com.example.data.model.formatMoney
import com.example.i18n.AppStrings
import com.example.ui.components.CurrencyFilterRow
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.CreditEmerald
import com.example.ui.theme.CreditEmeraldBg
import com.example.ui.theme.DebitCrimson
import com.example.ui.theme.DebitCrimsonBg
import kotlin.math.abs

/**
 * Full Detailed Account Statements ("وردەکاری حسابەکان"):
 * Shows Debit, Credit, Net Balance, transaction counts, inline expandable transactions
 * (each showing the clear debt/receivable statement below it), and detailed PNG/PDF/Excel exports.
 */
@Composable
fun AccountStatementsScreen(
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    transactions: List<LedgerTransaction>,
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    onBack: () -> Unit,
    onGoToPeopleList: () -> Unit,
    onAccountClick: (LedgerAccount) -> Unit,
    onGenerateDetailedCardImage: (LedgerAccount) -> Unit,
    onExportDetailedPdf: (LedgerAccount?) -> Unit,
    onExportDetailedExcel: (LedgerAccount?) -> Unit,
    onEditTransaction: (LedgerTransaction) -> Unit,
    onDeleteTransaction: (LedgerTransaction) -> Unit
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf<LedgerCurrency?>(null) }

    val sortedActive = remember(accounts) {
        accounts.filter { !it.archived }.sortedBy { it.name.lowercase() }
    }
    val balancesByAccount = remember(transactions, orderedCurrencies) {
        computeAllAccountsCurrencyBalances(transactions, orderedCurrencies)
    }
    val txByAccount = remember(transactions) {
        transactions.groupBy { it.accountId }
    }

    val filtered = remember(sortedActive, balancesByAccount, searchQuery, selectedCurrency) {
        val q = searchQuery.trim()
        sortedActive.filter { acc ->
            val accBalances = balancesByAccount[acc.id].orEmpty()
            val matchesCurrency = selectedCurrency == null || accBalances.any { it.currency == selectedCurrency }
            val matchesQuery = q.isEmpty() ||
                acc.name.contains(q, ignoreCase = true) ||
                acc.phone.contains(q, ignoreCase = true) ||
                acc.accountNumber.contains(q, ignoreCase = true)
            matchesCurrency && matchesQuery
        }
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { onExportDetailedPdf(null) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("details_export_all_pdf")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.exportPdf, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onExportDetailedExcel(null) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("details_export_all_excel")
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.exportExcel, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    .testTag("account_details_search_input")
            )

            CurrencyFilterRow(
                orderedCurrencies = orderedCurrencies,
                selectedCurrency = selectedCurrency,
                allLabel = "${strings.allFilter} (${sortedActive.size})",
                strings = strings,
                onSelect = { selectedCurrency = it }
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
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (sortedActive.isEmpty()) strings.selectRegisteredPersonPrompt else strings.noRecordsFound,
                    style = MaterialTheme.typography.titleMedium
                )
                if (sortedActive.isEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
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
                items(filtered, key = { it.id }) { acc ->
                    var expanded by remember(acc.id) { mutableStateOf(false) }
                    val personBalances = (balancesByAccount[acc.id].orEmpty()).let { list ->
                        if (selectedCurrency != null) list.filter { it.currency == selectedCurrency } else list
                    }
                    val personTxs = (txByAccount[acc.id].orEmpty()).let { list ->
                        if (selectedCurrency != null) list.filter { it.safeCurrency == selectedCurrency } else list
                    }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .testTag("account_detail_statement_card_${acc.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expanded = !expanded },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = listOfNotNull(
                                        acc.phone.takeIf { it.isNotBlank() },
                                        "${personTxs.size} ${strings.transactionsCashbook}"
                                    ).joinToString(" • ")
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onGenerateDetailedCardImage(acc) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Rounded.Image,
                                            contentDescription = strings.generateInvoiceImage,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onExportDetailedPdf(acc) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Rounded.PictureAsPdf,
                                            contentDescription = strings.exportPdf,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onExportDetailedExcel(acc) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Rounded.TableChart,
                                            contentDescription = strings.exportExcel,
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                    Icon(
                                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null
                                    )
                                }
                            }

                            if (personBalances.isEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = strings.noTransactionsYetLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            } else {
                                personBalances.forEach { bal ->
                                    val net = bal.netBalance
                                    val isAsset = net > 0.005
                                    val isDebt = net < -0.005
                                    val netColor = when {
                                        isAsset -> CreditEmerald
                                        isDebt -> DebitCrimson
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    val netBg = when {
                                        isAsset -> CreditEmeraldBg
                                        isDebt -> DebitCrimsonBg
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                    val dirLabel = when {
                                        isAsset -> strings.owesYouLabel
                                        isDebt -> strings.youOweLabel
                                        else -> strings.settledLabel
                                    }

                                    Surface(
                                        color = netBg.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${bal.currency.code} (${bal.currency.symbol})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${formatMoney(abs(net), bal.currency)} • $dirLabel",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = netColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${strings.debitLabel}: ${formatMoney(bal.totalDebit, bal.currency)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DebitCrimson
                                                )
                                                Text(
                                                    text = "${strings.creditLabel}: ${formatMoney(bal.totalCredit, bal.currency)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CreditEmerald
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = expanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HorizontalDivider()
                                    if (personTxs.isEmpty()) {
                                        Text(
                                            text = strings.noTransactionsYetLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        personTxs.take(8).forEach { tx ->
                                            TransactionRowCard(
                                                transaction = tx,
                                                strings = strings,
                                                showAccountName = false,
                                                onEdit = { onEditTransaction(tx) },
                                                onDelete = { onDeleteTransaction(tx) }
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { onAccountClick(acc) },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.openLabel)
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(84.dp)) }
            }
        }
    }
}
