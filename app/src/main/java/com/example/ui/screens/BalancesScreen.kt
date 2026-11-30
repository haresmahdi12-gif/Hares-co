package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LedgerAccount
import com.example.data.model.LedgerCurrency
import com.example.data.model.LedgerTransaction
import com.example.data.model.computeAllAccountsCurrencyBalances
import com.example.data.model.computeDebtAndAssets
import com.example.data.model.formatMoney
import com.example.i18n.AppStrings
import com.example.ui.components.CurrencyFilterRow
import com.example.ui.theme.CreditEmerald
import com.example.ui.theme.CreditEmeraldBg
import com.example.ui.theme.DebitCrimson
import com.example.ui.theme.DebitCrimsonBg
import kotlin.math.abs

@Composable
fun BalancesScreen(
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    transactions: List<LedgerTransaction> = emptyList(),
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    onBack: () -> Unit,
    onGoToPeopleList: () -> Unit,
    onAccountClick: (LedgerAccount) -> Unit,
    onGenerateBalanceCardImage: (LedgerAccount) -> Unit,
    onExportPdf: (LedgerAccount) -> Unit,
    onExportAllTotalsPdf: () -> Unit = {},
    onOpenAccountDetails: () -> Unit = {}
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

    val filtered = remember(sortedActive, balancesByAccount, searchQuery, selectedCurrency) {
        val q = searchQuery.trim()
        sortedActive.filter { acc ->
            val accBalances = balancesByAccount[acc.id].orEmpty()
            val matchesCurrency = selectedCurrency == null || accBalances.any { it.currency == selectedCurrency }
            val matchesQuery = q.isEmpty() ||
                acc.name.contains(q, ignoreCase = true) ||
                acc.accountNumber.contains(q, ignoreCase = true) ||
                acc.phone.contains(q, ignoreCase = true)
            matchesCurrency && matchesQuery
        }
    }

    val summaryCurrency = selectedCurrency ?: defaultCurrency
    val debtAssets = remember(filtered, transactions, summaryCurrency) {
        computeDebtAndAssets(filtered, transactions, summaryCurrency)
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
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.balancesTotalsSubtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onExportAllTotalsPdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("balances_export_all_totals_pdf")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.exportAllTotalsPdfLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenAccountDetails,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("balances_open_details_button")
                ) {
                    Icon(Icons.Rounded.ListAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.accountDetailsTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Totals Header (Assets in GREEN, Debt in RED) strictly for summaryCurrency
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = CreditEmeraldBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CreditEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${strings.totalAssetsLabel} (${summaryCurrency.code})",
                            style = MaterialTheme.typography.labelSmall,
                            color = CreditEmerald
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatMoney(debtAssets.totalAssets, summaryCurrency),
                            style = MaterialTheme.typography.titleMedium,
                            color = CreditEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    color = DebitCrimsonBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, DebitCrimson.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${strings.totalDebtLabel} (${summaryCurrency.code})",
                            style = MaterialTheme.typography.labelSmall,
                            color = DebitCrimson
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatMoney(debtAssets.totalDebt, summaryCurrency),
                            style = MaterialTheme.typography.titleMedium,
                            color = DebitCrimson,
                            fontWeight = FontWeight.Bold
                        )
                    }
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
                    .testTag("balances_search_input")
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
                    val personBalances = (balancesByAccount[acc.id].orEmpty()).let { list ->
                        if (selectedCurrency != null) list.filter { it.currency == selectedCurrency } else list
                    }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .clickable { onAccountClick(acc) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                        acc.accountNumber.takeIf { it.isNotBlank() },
                                        acc.phone.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        onClick = { onGenerateBalanceCardImage(acc) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Rounded.Image,
                                            contentDescription = strings.generateInvoiceImage,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onExportPdf(acc) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Rounded.PictureAsPdf,
                                            contentDescription = strings.exportPdf,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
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
                                        color = netBg.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(12.dp),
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
                                                    text = "${bal.currency.code} (${bal.currency.symbol})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = strings.finalNetBalanceLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = formatMoney(abs(net), bal.currency),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = netColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = dirLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = netColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(76.dp)) }
            }
        }
    }
}
