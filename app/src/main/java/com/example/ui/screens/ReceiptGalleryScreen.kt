package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.ThousandSeparatorVisualTransformation
import com.example.ui.components.sanitizeDecimalInput
import coil.compose.AsyncImage
import com.example.data.model.BankAccountCard
import com.example.data.model.LedgerAccount
import com.example.data.model.LedgerCurrency
import com.example.data.model.LedgerVoucher
import com.example.data.model.isCardSelectableForVoucherDate
import com.example.i18n.AppStrings
import com.example.ui.components.CurrencySelectorRow
import com.example.ui.components.SearchableBankCardPickerField
import com.example.ui.components.SearchablePersonPickerField
import com.example.ui.theme.CreditEmerald
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptGalleryScreen(
    strings: AppStrings,
    accounts: List<LedgerAccount>,
    bankCards: List<BankAccountCard>,
    vouchers: List<LedgerVoucher> = emptyList(),
    defaultCurrency: LedgerCurrency = LedgerCurrency.DEFAULT_PRIMARY,
    orderedCurrencies: List<LedgerCurrency> = LedgerCurrency.entries,
    pickedImagePath: String?,
    onPickImageFromGallery: () -> Unit,
    onGoToPeopleList: () -> Unit = {},
    onGoToAccountNumbers: () -> Unit = {},
    onBack: () -> Unit,
    onSaveReceiptVoucher: (
        cardSenderAccount: LedgerAccount,
        depositorAccount: LedgerAccount?,
        depositorName: String,
        bankCard: BankAccountCard?,
        bankTag: String,
        receiptCode: String,
        amount: Double,
        currency: LedgerCurrency,
        note: String,
        localImagePath: String,
        entryDateMillis: Long,
        postBalanceTransfer: Boolean
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    val sortedAccounts = remember(accounts) {
        accounts.filter { !it.archived }.sortedBy { it.name.lowercase() }
    }
    var selectedDepositor by remember(sortedAccounts) {
        mutableStateOf(sortedAccounts.firstOrNull())
    }
    var entryDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val selectableBankCards = remember(bankCards, vouchers, entryDateMillis) {
        bankCards.filter { card ->
            isCardSelectableForVoucherDate(
                card = card,
                vouchers = vouchers,
                selectedVoucherDateMillis = entryDateMillis
            )
        }
    }
    var selectedBankCard by remember(bankCards) {
        mutableStateOf(selectableBankCards.firstOrNull())
    }
    LaunchedEffect(selectableBankCards) {
        val current = selectedBankCard
        if (current == null || selectableBankCards.none { it.id == current.id }) {
            selectedBankCard = selectableBankCards.firstOrNull()
        }
    }
    var trackingCode by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var currency by remember {
        mutableStateOf(selectedBankCard?.safeCurrency ?: defaultCurrency)
    }
    var note by remember { mutableStateOf("") }
    var postBalanceTransfer by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val hasImage = !pickedImagePath.isNullOrBlank() && File(pickedImagePath).exists()

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(enabled = !hasImage) { onPickImageFromGallery() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasImage) {
                            AsyncImage(
                                model = File(pickedImagePath!!),
                                contentDescription = strings.receiptGallery,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                        detectTransformGestures { _, _, zoom, _ ->
                                            zoomScale = (zoomScale * zoom).coerceIn(1f, 3f)
                                        }
                                    }
                                    .graphicsLayer(
                                        scaleX = zoomScale,
                                        scaleY = zoomScale
                                    )
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        zoomScale = if (zoomScale > 1.1f) 1f else 2f
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (zoomScale > 1.1f) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn,
                                        contentDescription = null
                                    )
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = strings.uploadFromGallery,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = strings.uploadFromGallery,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onPickImageFromGallery,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("gallery_pick_photo_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.uploadFromGallery)
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Depositor ("تێکەری پارەکە") from ڕیزی کەسەکان (name-only searchable)
                    SearchablePersonPickerField(
                        label = "${strings.depositorPersonLabel} *",
                        strings = strings,
                        accounts = accounts,
                        selectedAccount = selectedDepositor,
                        onSelect = { selectedDepositor = it },
                        onGoToPeopleList = onGoToPeopleList,
                        testTagPrefix = "gallery_depositor"
                    )

                    // 2. Bank Card Holder ("ناوی خاوەن حساب") from ژمارە حسابەکان
                    SearchableBankCardPickerField(
                        label = "${strings.cardHolderNameLabel} *",
                        strings = strings,
                        bankCards = selectableBankCards,
                        selectedCard = selectedBankCard,
                        onSelect = { card ->
                            selectedBankCard = card
                            currency = card.safeCurrency
                        },
                        onGoToAccountNumbers = onGoToAccountNumbers,
                        testTagPrefix = "gallery_card_holder"
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = trackingCode,
                            onValueChange = { trackingCode = it.take(60) },
                            label = { Text(strings.trackingCodeLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gallery_tracking_code_input")
                        )
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = {
                                amountText = sanitizeDecimalInput(it)
                                errorMsg = null
                            },
                            label = { Text("${strings.amountLabel} (${currency.symbol}) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            visualTransformation = remember { ThousandSeparatorVisualTransformation() },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gallery_amount_input")
                        )
                    }

                    CurrencySelectorRow(
                        orderedCurrencies = orderedCurrencies,
                        selectedCurrency = currency,
                        onSelect = { currency = it },
                        strings = strings
                    )

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${strings.dateLabel}: ${dateFormatter.format(Date(entryDateMillis))}")
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(300) },
                        label = { Text(strings.noteLabel) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.postToAccountBalanceLabel,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = postBalanceTransfer, onCheckedChange = { postBalanceTransfer = it })
                    }

                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Button(
                        onClick = {
                            val dep = selectedDepositor
                            val card = selectedBankCard
                            val cardSenderAcc = card?.let { c -> accounts.firstOrNull { it.id == c.senderAccountId } }
                            val parsed = amountText.toDoubleOrNull()
                            when {
                                dep == null -> errorMsg = strings.selectRegisteredPersonPrompt
                                card == null -> errorMsg = strings.addBankCardPrompt
                                cardSenderAcc == null -> errorMsg = strings.selectRegisteredPersonPrompt
                                parsed == null || parsed <= 0.0 -> errorMsg = strings.amountLabel
                                else -> onSaveReceiptVoucher(
                                    cardSenderAcc,
                                    dep,
                                    dep.name,
                                    card,
                                    card.bankName,
                                    trackingCode.trim(),
                                    parsed,
                                    currency,
                                    note.trim(),
                                    pickedImagePath.orEmpty(),
                                    entryDateMillis,
                                    postBalanceTransfer
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CreditEmerald),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("gallery_approve_save_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.approveVoucher, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(64.dp)) }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = entryDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { entryDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelLabel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

