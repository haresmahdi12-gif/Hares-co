package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.LedgerVoucher
import com.example.data.model.VoucherStatus
import com.example.data.model.localDayKey
import com.example.i18n.AppStrings
import com.example.ui.components.VoucherSummaryCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VouchersScreen(
    strings: AppStrings,
    vouchers: List<LedgerVoucher>,
    hasAccounts: Boolean,
    onAddVoucherClick: () -> Unit,
    onOpenGalleryUploadClick: () -> Unit,
    onGoToPeopleList: () -> Unit = {},
    onExportVoucherImage: (LedgerVoucher) -> Unit,
    onApproveVoucher: (LedgerVoucher) -> Unit,
    onEditVoucher: (LedgerVoucher) -> Unit,
    onDeleteVoucher: (LedgerVoucher) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<VoucherStatus?>(null) }
    var fromDateMillis by remember { mutableStateOf<Long?>(null) }
    var toDateMillis by remember { mutableStateOf<Long?>(null) }
    // null = closed, true = picking From, false = picking To
    var pickingRangeStart by remember { mutableStateOf<Boolean?>(null) }
    val dayFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val filtered = remember(vouchers, query, statusFilter, fromDateMillis, toDateMillis) {
        val fromKey = fromDateMillis?.let { localDayKey(it) }
        val toKey = toDateMillis?.let { localDayKey(it) }
        val q = query.trim()
        vouchers.filter { v ->
            val matchesStatus = statusFilter == null || v.safeStatus == statusFilter
            val vDayKey = if (v.entryDateMillis > 0L) localDayKey(v.entryDateMillis) else 0
            val matchesFrom = fromKey == null || vDayKey >= fromKey
            val matchesTo = toKey == null || vDayKey <= toKey
            val matchesQuery = q.isEmpty() ||
                v.accountName.contains(q, ignoreCase = true) ||
                v.cardHolderName.contains(q, ignoreCase = true) ||
                v.depositorName.contains(q, ignoreCase = true) ||
                v.receiptCode.contains(q, ignoreCase = true) ||
                v.bankTag.contains(q, ignoreCase = true)
            matchesStatus && matchesFrom && matchesTo && matchesQuery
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
                    .testTag("vouchers_search_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onOpenGalleryUploadClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("vouchers_gallery_upload_button")
                ) {
                    Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.uploadFromGallery, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onAddVoucherClick,
                    enabled = hasAccounts,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("vouchers_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.newVoucher, maxLines = 1)
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("${strings.allFilter} (${vouchers.size})") }
                    )
                }
                VoucherStatus.entries.forEach { st ->
                    item {
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = if (statusFilter == st) null else st },
                            label = { Text(st.label(strings)) }
                        )
                    }
                }
            }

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
                    label = { Text(strings.allDatesLabel) },
                    modifier = Modifier.testTag("vouchers_all_dates_chip")
                )
                FilterChip(
                    selected = fromDateMillis != null,
                    onClick = { pickingRangeStart = true },
                    leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        val dateText = fromDateMillis?.let { dayFormatter.format(Date(it)) } ?: "…"
                        Text("${strings.dateFromLabel}: $dateText")
                    },
                    modifier = Modifier.testTag("vouchers_date_from_chip")
                )
                FilterChip(
                    selected = toDateMillis != null,
                    onClick = { pickingRangeStart = false },
                    leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        val dateText = toDateMillis?.let { dayFormatter.format(Date(it)) } ?: "…"
                        Text("${strings.dateToLabel}: $dateText")
                    },
                    modifier = Modifier.testTag("vouchers_date_to_chip")
                )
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
                    text = if (hasAccounts) strings.noRecordsFound else strings.selectRegisteredPersonPrompt,
                    style = MaterialTheme.typography.titleMedium
                )
                if (!hasAccounts) {
                    Spacer(modifier = Modifier.height(12.dp))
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
                itemsIndexed(filtered, key = { _, v -> v.id }) { idx, voucher ->
                    VoucherSummaryCard(
                        voucher = voucher,
                        indexNumber = idx + 1,
                        strings = strings,
                        onExportImage = { onExportVoucherImage(voucher) },
                        onApprove = { onApproveVoucher(voucher) },
                        onEdit = { onEditVoucher(voucher) },
                        onDelete = { onDeleteVoucher(voucher) },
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
}

