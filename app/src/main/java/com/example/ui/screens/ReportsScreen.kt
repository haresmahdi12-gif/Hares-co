package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.unit.dp
import com.example.data.model.LedgerAccount
import com.example.data.model.LedgerCurrency
import com.example.data.model.LedgerTransaction
import com.example.data.model.TransactionType
import com.example.data.model.formatMoney
import com.example.i18n.AppStrings
import com.example.ui.theme.CreditEmerald
import com.example.ui.theme.DebitCrimson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    transactions: List<LedgerTransaction> = emptyList(),
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    onExportPdf: (LedgerAccount?) -> Unit,
    onExportExcel: (LedgerAccount?) -> Unit,
    onGenerateBalanceCardImage: (LedgerAccount) -> Unit
) {
    var selectedAccount by remember { mutableStateOf<LedgerAccount?>(null) }
    var accountDropdownExpanded by remember { mutableStateOf(false) }

    val scopedTransactions = remember(transactions, selectedAccount) {
        val target = selectedAccount
        if (target == null) transactions else transactions.filter { it.accountId == target.id }
    }

    val currenciesInUse = remember(scopedTransactions, orderedCurrencies, defaultCurrency) {
        orderedCurrencies.filter { cur ->
            scopedTransactions.any { it.safeCurrency == cur }
        }.ifEmpty { listOf(defaultCurrency, LedgerCurrency.USD).distinct() }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.pdfExcelReports,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    ExposedDropdownMenuBox(
                        expanded = accountDropdownExpanded,
                        onExpandedChange = { accountDropdownExpanded = !accountDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedAccount?.name ?: strings.allFilter,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.receiverAccountLabel) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountDropdownExpanded)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        )
                        ExposedDropdownMenu(
                            expanded = accountDropdownExpanded,
                            onDismissRequest = { accountDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.allFilter) },
                                onClick = {
                                    selectedAccount = null
                                    accountDropdownExpanded = false
                                }
                            )
                            accounts.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text(acc.name) },
                                    onClick = {
                                        selectedAccount = acc
                                        accountDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onExportPdf(selectedAccount) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("reports_export_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF")
                        }
                        Button(
                            onClick = { onExportExcel(selectedAccount) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("reports_export_excel_button")
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Excel (.xlsx)")
                        }
                    }

                    val targetForImage = selectedAccount ?: accounts.firstOrNull()
                    if (targetForImage != null) {
                        Button(
                            onClick = { onGenerateBalanceCardImage(targetForImage) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("reports_generate_invoice_image_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${strings.generateInvoiceImage} (${targetForImage.name})")
                        }
                    }
                }
            }
        }

        items(currenciesInUse, key = { it.code }) { currency ->
            val scopedTxs = scopedTransactions.filter { it.safeCurrency == currency }
            val debit = scopedTxs.filter { it.safeType == TransactionType.DEBIT }.sumOf { it.amount }
            val credit = scopedTxs.filter { it.safeType == TransactionType.CREDIT }.sumOf { it.amount }
            FinancialBreakdownCard(
                strings = strings,
                currency = currency,
                totalDebit = debit,
                totalCredit = credit,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(64.dp)) }
    }
}

@Composable
private fun FinancialBreakdownCard(
    strings: AppStrings,
    currency: LedgerCurrency,
    totalDebit: Double,
    totalCredit: Double,
    modifier: Modifier = Modifier
) {
    val total = (totalDebit + totalCredit).coerceAtLeast(1.0)
    val creditRatio = (totalCredit / total).toFloat().coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "${currency.code} (${currency.symbol})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(strings.debitLabel, style = MaterialTheme.typography.labelMedium, color = DebitCrimson)
                    Text(
                        formatMoney(totalDebit, currency),
                        style = MaterialTheme.typography.titleSmall,
                        color = DebitCrimson,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.creditLabel, style = MaterialTheme.typography.labelMedium, color = CreditEmerald)
                    Text(
                        formatMoney(totalCredit, currency),
                        style = MaterialTheme.typography.titleSmall,
                        color = CreditEmerald,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            LinearProgressIndicator(
                progress = { if (totalDebit + totalCredit == 0.0) 0f else creditRatio },
                color = CreditEmerald,
                trackColor = DebitCrimson.copy(alpha = 0.25f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val pct = if (totalDebit <= 0.0) 100 else ((totalCredit / totalDebit) * 100).toInt().coerceIn(0, 100)
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
