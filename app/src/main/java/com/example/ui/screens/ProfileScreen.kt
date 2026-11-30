package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.UserRole
import com.example.data.model.AnalyticsPeriod
import com.example.data.model.LedgerAccount
import com.example.data.model.LedgerCurrency
import com.example.data.model.LedgerInvoice
import com.example.data.model.LedgerTransaction
import com.example.data.model.StaffUser
import com.example.data.model.computeDebtAndAssets
import com.example.data.model.computeProfitLoss
import com.example.data.model.formatMoney
import com.example.data.repository.AuthErrorCode
import com.example.data.repository.AuthResult
import com.example.i18n.AppStrings
import com.example.ui.components.CurrencySelectorRow
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.CreditEmerald
import com.example.ui.theme.CreditEmeraldBg
import com.example.ui.theme.CreditEmeraldBgDark
import com.example.ui.theme.CreditEmeraldDark
import com.example.ui.theme.DebitCrimson
import com.example.ui.theme.DebitCrimsonBg
import com.example.ui.theme.DebitCrimsonBgDark
import com.example.ui.theme.DebitCrimsonDark
import com.example.ui.theme.ThemeMode
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    strings: AppStrings,
    staffUser: StaffUser?,
    themeMode: ThemeMode,
    colorTheme: AppColorTheme,
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    accounts: List<LedgerAccount>,
    transactions: List<LedgerTransaction>,
    invoices: List<LedgerInvoice>,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onColorThemeChange: (AppColorTheme) -> Unit,
    onDefaultCurrencyChange: (LedgerCurrency) -> Unit = {},
    onChangeOwnPassword: (currentPassword: String, newPassword: String, onComplete: (AuthResult) -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)

    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Strict semantic colors: Profit/Assets ALWAYS GREEN, Loss/Debt ALWAYS RED
    val profitGreen = if (isDark) CreditEmeraldDark else CreditEmerald
    val profitGreenBg = if (isDark) CreditEmeraldBgDark else CreditEmeraldBg
    val lossRed = if (isDark) DebitCrimsonDark else DebitCrimson
    val lossRedBg = if (isDark) DebitCrimsonBgDark else DebitCrimsonBg

    var selectedCurrency by remember(defaultCurrency) {
        mutableStateOf(defaultCurrency)
    }
    var selectedPeriod by remember { mutableStateOf(AnalyticsPeriod.MONTHLY) }

    val debtAssets = remember(accounts, transactions, selectedCurrency) {
        computeDebtAndAssets(accounts, transactions, selectedCurrency)
    }
    val profitLoss = remember(invoices, transactions, selectedPeriod, selectedCurrency) {
        computeProfitLoss(invoices, transactions, selectedPeriod, selectedCurrency)
    }

    // Password Change State
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var showCurrentPw by remember { mutableStateOf(false) }
    var showNewPw by remember { mutableStateOf(false) }
    var pwFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val roleLabel = when (staffUser?.role) {
        UserRole.MAIN_ADMIN -> strings.roleMainAdmin
        UserRole.CO_ADMIN -> strings.roleCoAdmin
        UserRole.USER -> strings.roleRegularUser
        null -> ""
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Profile Header Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Column {
                            Text(
                                text = staffUser?.displayName ?: "-",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val wsSuffix = staffUser?.workspaceName?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                            Text(
                                text = "@${staffUser?.username ?: "-"} • $roleLabel$wsSuffix",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = lossRed),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.signOut, maxLines = 1)
                    }
                }
            }
        }

        // 2. Overall Debt & Assets Card (Assets = GREEN, Debt = RED)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .testTag("profile_debt_assets_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.debtAndAssetsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    CurrencySelectorRow(
                        orderedCurrencies = orderedCurrencies,
                        selectedCurrency = selectedCurrency,
                        onSelect = { selectedCurrency = it },
                        strings = strings
                    )

                    // Overall Owner Verdict Banner
                    val verdictColor = if (debtAssets.isNetOwnerAssetPositive) profitGreen else lossRed
                    val verdictBg = if (debtAssets.isNetOwnerAssetPositive) profitGreenBg else lossRedBg
                    val verdictTitle = if (debtAssets.isNetOwnerAssetPositive) {
                        strings.ownerHasAssetsLabel
                    } else {
                        strings.ownerInDebtLabel
                    }
                    Surface(
                        color = verdictBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, verdictColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (debtAssets.isNetOwnerAssetPositive) {
                                        Icons.Rounded.TrendingUp
                                    } else Icons.Rounded.TrendingDown,
                                    contentDescription = null,
                                    tint = verdictColor
                                )
                                Text(
                                    text = verdictTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = verdictColor
                                )
                            }
                            Text(
                                text = formatMoney(abs(debtAssets.netWorth), selectedCurrency),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = verdictColor
                            )
                        }
                    }

                    // Assets (GREEN) vs Debt (RED) Split Cards
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = profitGreenBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${strings.totalAssetsLabel} (${debtAssets.assetsPercent.roundToInt()}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = profitGreen
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = formatMoney(debtAssets.totalAssets, selectedCurrency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = profitGreen
                                )
                            }
                        }
                        Surface(
                            color = lossRedBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${strings.totalDebtLabel} (${debtAssets.debtPercent.roundToInt()}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = lossRed
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = formatMoney(debtAssets.totalDebt, selectedCurrency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = lossRed
                                )
                            }
                        }
                    }

                    // Ratio Bar (GREEN vs RED)
                    RatioSplitBar(
                        greenRatio = debtAssets.assetsPercent / 100f,
                        redRatio = debtAssets.debtPercent / 100f,
                        greenColor = profitGreen,
                        redColor = lossRed
                    )
                }
            }
        }

        // 3. Profit & Loss Analytics Card (Daily / Weekly / Monthly / Yearly — ALL Profit GREEN, ALL Loss RED)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .testTag("profile_profit_loss_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.profitLossTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val periodLabels = listOf(
                            AnalyticsPeriod.DAILY to strings.periodDaily,
                            AnalyticsPeriod.WEEKLY to strings.periodWeekly,
                            AnalyticsPeriod.MONTHLY to strings.periodMonthly,
                            AnalyticsPeriod.YEARLY to strings.periodYearly
                        )
                        periodLabels.forEach { (p, label) ->
                            FilterChip(
                                selected = selectedPeriod == p,
                                onClick = { selectedPeriod = p },
                                label = { Text(label) }
                            )
                        }
                    }

                    // Format 1: Numeric KPI Cards (Profit = GREEN, Loss = RED, Net = GREEN/RED)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = profitGreenBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(strings.profitLabel, style = MaterialTheme.typography.labelSmall, color = profitGreen)
                                Text(
                                    text = formatMoney(profitLoss.totalProfit, selectedCurrency),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = profitGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${profitLoss.profitPercent.roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = profitGreen
                                )
                            }
                        }

                        Surface(
                            color = lossRedBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(strings.lossLabel, style = MaterialTheme.typography.labelSmall, color = lossRed)
                                Text(
                                    text = formatMoney(profitLoss.totalLoss, selectedCurrency),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = lossRed,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${profitLoss.lossPercent.roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = lossRed
                                )
                            }
                        }

                        val netPos = profitLoss.netProfit >= 0.0
                        val netCol = if (netPos) profitGreen else lossRed
                        val netBg = if (netPos) profitGreenBg else lossRedBg
                        Surface(
                            color = netBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(strings.netProfitLabel, style = MaterialTheme.typography.labelSmall, color = netCol)
                                Text(
                                    text = formatMoney(profitLoss.netProfit, selectedCurrency, showSign = true),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = netCol,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (netPos) strings.profitLabel else strings.lossLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = netCol
                                )
                            }
                        }
                    }

                    // Transaction-linked breakdown pill (shows transactions directly feeding P&L)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pnl_transactions_link_summary")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.txLinkedPnlNote,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${profitLoss.transactionCount} ${strings.transactionsCountLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${strings.profitLabel}: ${formatMoney(profitLoss.transactionProfit, selectedCurrency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = profitGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${strings.lossLabel}: ${formatMoney(profitLoss.transactionLoss, selectedCurrency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = lossRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Format 2: Proportional Split Bar
                    RatioSplitBar(
                        greenRatio = profitLoss.profitPercent / 100f,
                        redRatio = profitLoss.lossPercent / 100f,
                        greenColor = profitGreen,
                        redColor = lossRed
                    )

                    // Format 3: Donut Ring Chart (Profit GREEN vs Loss RED)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(110.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 18.dp.toPx()
                                val inset = strokeWidth / 2f
                                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                val topLeft = Offset(inset, inset)
                                val total = profitLoss.totalProfit + profitLoss.totalLoss
                                if (total <= 0.0) {
                                    drawArc(
                                        color = Color.Gray.copy(alpha = 0.25f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                } else {
                                    val greenSweep = (profitLoss.profitPercent / 100f) * 360f
                                    val redSweep = 360f - greenSweep
                                    if (redSweep > 0.5f) {
                                        drawArc(
                                            color = lossRed,
                                            startAngle = -90f + greenSweep,
                                            sweepAngle = redSweep,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokeWidth)
                                        )
                                    }
                                    if (greenSweep > 0.5f) {
                                        drawArc(
                                            color = profitGreen,
                                            startAngle = -90f,
                                            sweepAngle = greenSweep,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokeWidth)
                                        )
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val netPos = profitLoss.netProfit >= 0.0
                                Text(
                                    text = "${if (netPos) profitLoss.profitPercent.roundToInt() else profitLoss.lossPercent.roundToInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (netPos) profitGreen else lossRed
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(profitGreen))
                                Text(
                                    text = "${strings.profitRatioLabel}: ${profitLoss.profitPercent.roundToInt()}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = profitGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(lossRed))
                                Text(
                                    text = "${strings.lossRatioLabel}: ${profitLoss.lossPercent.roundToInt()}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = lossRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Format 4: Multi-Bucket Bar Chart (GREEN profit bars & RED loss bars)
                    val maxBucketVal = profitLoss.buckets.maxOfOrNull { maxOf(it.profit, it.loss) } ?: 0.0
                    if (profitLoss.buckets.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                ) {
                                    val count = profitLoss.buckets.size.coerceAtLeast(1)
                                    val groupW = size.width / count
                                    val barW = (groupW * 0.28f).coerceIn(6f, 26f)
                                    val gap = 4f
                                    profitLoss.buckets.forEachIndexed { idx, bucket ->
                                        val cx = groupW * idx + groupW / 2f
                                        val pRatio = if (maxBucketVal > 0.0) (bucket.profit / maxBucketVal).toFloat() else 0f
                                        val lRatio = if (maxBucketVal > 0.0) (bucket.loss / maxBucketVal).toFloat() else 0f
                                        val pHeight = (pRatio * (size.height - 10f)).coerceAtLeast(if (bucket.profit > 0) 6f else 2f)
                                        val lHeight = (lRatio * (size.height - 10f)).coerceAtLeast(if (bucket.loss > 0) 6f else 2f)

                                        drawRect(
                                            color = profitGreen,
                                            topLeft = Offset(cx - barW - gap / 2f, size.height - pHeight),
                                            size = Size(barW, pHeight)
                                        )
                                        drawRect(
                                            color = lossRed,
                                            topLeft = Offset(cx + gap / 2f, size.height - lHeight),
                                            size = Size(barW, lHeight)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    profitLoss.buckets.forEach { b ->
                                        Text(
                                            text = b.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Appearance & Color Themes Card (Light / Dark + 6 Palettes)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .testTag("profile_appearance_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = strings.appearanceTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = themeMode == ThemeMode.LIGHT,
                            onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                            leadingIcon = { Icon(Icons.Rounded.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(strings.themeModeLight) },
                            modifier = Modifier.testTag("theme_mode_light")
                        )
                        FilterChip(
                            selected = themeMode == ThemeMode.DARK,
                            onClick = { onThemeModeChange(ThemeMode.DARK) },
                            leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(strings.themeModeDark) },
                            modifier = Modifier.testTag("theme_mode_dark")
                        )
                        FilterChip(
                            selected = themeMode == ThemeMode.SYSTEM,
                            onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                            leadingIcon = { Icon(Icons.Rounded.BrightnessAuto, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(strings.themeModeSystem) },
                            modifier = Modifier.testTag("theme_mode_system")
                        )
                    }

                    Text(
                        text = strings.colorPaletteLabel,
                        style = MaterialTheme.typography.labelLarge
                    )

                    AppColorTheme.entries.chunked(3).forEach { rowPresets ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowPresets.forEach { preset ->
                                val selected = colorTheme == preset
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onColorThemeChange(preset) }
                                        .testTag("color_theme_${preset.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(preset.swatchPrimary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(preset.swatchSecondary)
                                            )
                                        }
                                        Text(
                                            text = preset.lightLabelKu,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = strings.defaultCurrencyLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    CurrencySelectorRow(
                        orderedCurrencies = orderedCurrencies,
                        selectedCurrency = defaultCurrency,
                        onSelect = {
                            onDefaultCurrencyChange(it)
                            selectedCurrency = it
                        },
                        strings = strings
                    )
                }
            }
        }

        // 5. Change Password Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .testTag("profile_password_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = strings.changePasswordTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = currentPw,
                        onValueChange = { currentPw = it; pwFeedback = null },
                        label = { Text(strings.currentPasswordLabel) },
                        visualTransformation = if (showCurrentPw) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showCurrentPw = !showCurrentPw }) {
                                Icon(
                                    if (showCurrentPw) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showCurrentPw) strings.hidePasswordDesc else strings.showPasswordDesc
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_current_pw_input")
                    )

                    OutlinedTextField(
                        value = newPw,
                        onValueChange = { newPw = it; pwFeedback = null },
                        label = { Text(strings.newPasswordLabel) },
                        visualTransformation = if (showNewPw) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNewPw = !showNewPw }) {
                                Icon(
                                    if (showNewPw) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showNewPw) strings.hidePasswordDesc else strings.showPasswordDesc
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_new_pw_input")
                    )

                    OutlinedTextField(
                        value = confirmPw,
                        onValueChange = { confirmPw = it; pwFeedback = null },
                        label = { Text(strings.confirmPasswordLabel) },
                        visualTransformation = if (showNewPw) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_confirm_pw_input")
                    )

                    pwFeedback?.let { (isOk, msg) ->
                        Text(
                            text = msg,
                            color = if (isOk) profitGreen else lossRed,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            when {
                                currentPw.isBlank() || newPw.isBlank() -> {
                                    pwFeedback = false to strings.loginErrorEmpty
                                }
                                newPw != confirmPw -> {
                                    pwFeedback = false to strings.passwordMismatchError
                                }
                                else -> {
                                    onChangeOwnPassword(currentPw, newPw) { res ->
                                        when (res) {
                                            is AuthResult.Success -> {
                                                currentPw = ""
                                                newPw = ""
                                                confirmPw = ""
                                                pwFeedback = true to strings.passwordChangedSuccess
                                            }
                                            is AuthResult.Error -> {
                                                val errText = when (res.code) {
                                                    AuthErrorCode.INVALID_CREDENTIALS -> strings.loginErrorInvalid
                                                    AuthErrorCode.EMPTY_FIELDS -> strings.loginErrorEmpty
                                                    else -> strings.loginErrorInvalid
                                                }
                                                pwFeedback = false to errText
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("profile_save_pw_button")
                    ) {
                        Text(strings.saveLabel)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun RatioSplitBar(
    greenRatio: Float,
    redRatio: Float,
    greenColor: Color,
    redColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
    ) {
        val totalRatio = (greenRatio + redRatio).coerceAtLeast(0f)
        if (totalRatio <= 0.001f) {
            drawRect(color = Color.Gray.copy(alpha = 0.25f), size = size)
        } else {
            val gW = size.width * (greenRatio / totalRatio).coerceIn(0f, 1f)
            drawRect(color = greenColor, topLeft = Offset.Zero, size = Size(gW, size.height))
            drawRect(color = redColor, topLeft = Offset(gW, 0f), size = Size(size.width - gW, size.height))
        }
    }
}
