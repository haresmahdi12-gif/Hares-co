package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LedgerAccount
import com.example.data.model.LedgerCurrency
import com.example.data.model.LedgerInvoice
import com.example.data.model.LedgerTransaction
import com.example.data.model.LedgerVoucher
import com.example.data.model.StaffUser
import com.example.data.model.computeDebtAndAssets
import com.example.data.model.formatMoney
import com.example.i18n.AppStrings
import com.example.ui.theme.CreditEmerald
import com.example.ui.theme.DebitCrimson

enum class HomeMenuDestination {
    PEOPLE,
    BALANCES,
    ACCOUNT_DETAILS,
    INVOICES,
    ACCOUNT_NUMBERS,
    VOUCHERS,
    RECEIPT_GALLERY,
    INVOICE_CARD,
    TRANSACTIONS,
    REPORTS,
    PROFILE,
    CLOUD_SYNC,
    USER_MANAGEMENT
}

private data class HomeMenuTile(
    val dest: HomeMenuDestination,
    val label: String,
    val icon: ImageVector,
    val bgColor: Color,
    val iconTint: Color,
    val badgeText: String? = null
)

@Composable
fun DashboardScreen(
    strings: AppStrings,
    staffUser: StaffUser?,
    accounts: List<LedgerAccount>,
    transactions: List<LedgerTransaction>,
    vouchers: List<LedgerVoucher>,
    invoices: List<LedgerInvoice>,
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    isOnline: Boolean,
    pendingSyncCount: Int,
    onMenuClick: (HomeMenuDestination) -> Unit,
    onGoToPeopleClick: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onAddGoodsDealClick: () -> Unit = {},
    onAddFxDealClick: () -> Unit = {}
) {
    val activeAccounts = accounts.filter { !it.archived }
    val primaryCurrency = defaultCurrency
    val debtAssets = computeDebtAndAssets(accounts, transactions, primaryCurrency)

    val tiles = buildList {
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.PEOPLE,
                label = strings.peopleList,
                icon = Icons.Rounded.Group,
                bgColor = Color(0xFFE0F2FE),
                iconTint = Color(0xFF0369A1),
                badgeText = activeAccounts.size.toString()
            )
        )
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.INVOICES,
                label = strings.invoicesTitle,
                icon = Icons.Rounded.Description,
                bgColor = Color(0xFFDCFCE7),
                iconTint = Color(0xFF15803D),
                badgeText = invoices.size.toString()
            )
        )
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.BALANCES,
                label = strings.balancesTitle,
                icon = Icons.Rounded.AccountBalanceWallet,
                bgColor = Color(0xFFE6FFFA),
                iconTint = Color(0xFF0F766E)
            )
        )
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.ACCOUNT_DETAILS,
                label = strings.accountDetailsTitle,
                icon = Icons.Rounded.ListAlt,
                bgColor = Color(0xFFDBEAFE),
                iconTint = Color(0xFF1D4ED8)
            )
        )
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.TRANSACTIONS,
                label = strings.transactionsCashbook,
                icon = Icons.Rounded.SwapHoriz,
                bgColor = Color(0xFFFFE4E6),
                iconTint = Color(0xFFBE123C),
                badgeText = transactions.size.toString()
            )
        )
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.VOUCHERS,
                label = strings.vouchersReceipts,
                icon = Icons.Rounded.ReceiptLong,
                bgColor = Color(0xFFFEF3C7),
                iconTint = Color(0xFFB45309),
                badgeText = vouchers.size.toString()
            )
        )
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.RECEIPT_GALLERY,
                label = strings.receiptGallery,
                icon = Icons.Rounded.Collections,
                bgColor = Color(0xFFF3E8FF),
                iconTint = Color(0xFF7E22CE)
            )
        )
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.ACCOUNT_NUMBERS,
                label = strings.accountNumbers,
                icon = Icons.Rounded.AccountBalance,
                bgColor = Color(0xFFECFCCB),
                iconTint = Color(0xFF3F6212)
            )
        )
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.INVOICE_CARD,
                label = strings.invoiceAndBalanceCard,
                icon = Icons.Rounded.Image,
                bgColor = Color(0xFFCCFBF1),
                iconTint = Color(0xFF115E59)
            )
        )
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.REPORTS,
                label = strings.pdfExcelReports,
                icon = Icons.Rounded.PictureAsPdf,
                bgColor = Color(0xFFE0E7FF),
                iconTint = Color(0xFF3730A3)
            )
        )
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.PROFILE,
                label = strings.profileTitle,
                icon = Icons.Rounded.AccountCircle,
                bgColor = Color(0xFFE0F2FE),
                iconTint = Color(0xFF1D4ED8)
            )
        )
        add(
            HomeMenuTile(
                dest = HomeMenuDestination.CLOUD_SYNC,
                label = strings.cloudSyncTitle,
                icon = Icons.Rounded.CloudSync,
                bgColor = Color(0xFFF1F5F9),
                iconTint = Color(0xFF334155),
                badgeText = if (pendingSyncCount > 0) pendingSyncCount.toString() else null
            )
        )
        if (staffUser?.role?.canManageUsers == true) {
            add(
                HomeMenuTile(
                    dest = HomeMenuDestination.USER_MANAGEMENT,
                    label = strings.userManagement,
                    icon = Icons.Rounded.ManageAccounts,
                    bgColor = Color(0xFFFCE7F3),
                    iconTint = Color(0xFF9D174D)
                )
            )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        // Quranic Verse Ornamental Banner at top of Home
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.48f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .testTag("quranic_verse_banner")
            ) {
                Text(
                    text = strings.quranicVerseBanner,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }

        if (!isOnline || pendingSyncCount > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                ) {
                    Text(
                        text = strings.offlineBannerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Compact Summary Card (Assets in GREEN, Debt in RED)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.homeTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (staffUser != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Badge,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    val wsSuffix = staffUser.workspaceName.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                                    Text(
                                        text = "${staffUser.displayName}$wsSuffix",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Image(
                            painter = painterResource(id = R.drawable.img_ledger_hero),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SummaryChip(
                            label = "${strings.totalAssetsLabel} (${primaryCurrency.code})",
                            value = formatMoney(debtAssets.totalAssets, primaryCurrency),
                            color = CreditEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryChip(
                            label = "${strings.totalDebtLabel} (${primaryCurrency.code})",
                            value = formatMoney(debtAssets.totalDebt, primaryCurrency),
                            color = DebitCrimson,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onGoToPeopleClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_people_list_button")
                        ) {
                            Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.peopleList, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = onAddTransactionClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_add_tx_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.newTransaction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onAddGoodsDealClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_add_goods_button")
                        ) {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.goodsDealLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onAddFxDealClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_add_fx_button")
                        ) {
                            Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.fxDealSectionTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Qalam Par-inspired 3-Column Feature Menu Grid
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                tiles.chunked(3).forEach { rowTiles ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowTiles.forEach { tile ->
                            MenuGridTileCard(
                                tile = tile,
                                onClick = { onMenuClick(tile.dest) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowTiles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(64.dp)) }
    }
}

@Composable
private fun SummaryChip(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = color,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MenuGridTileCard(
    tile: HomeMenuTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("menu_tile_${tile.dest.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tile.bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.label,
                    tint = tile.iconTint,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = tile.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            if (tile.badgeText != null) {
                Surface(
                    color = tile.bgColor,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = tile.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = tile.iconTint,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}
