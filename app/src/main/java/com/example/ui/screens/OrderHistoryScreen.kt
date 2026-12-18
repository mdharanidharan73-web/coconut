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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.InvoiceEntity
import com.example.data.PaymentStatus
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InvoiceOrderCard
import com.example.ui.theme.CoconutCream
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestTintSoft
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.util.FormatUtils

private enum class DateFilterMode(val label: String) {
    ALL("All Dates"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    CUSTOM_RANGE("Custom Range")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderHistoryScreen(
    invoices: List<InvoiceEntity>,
    currencySymbol: String = "₹",
    onCreateNewBill: () -> Unit,
    onPreviewInvoice: (InvoiceEntity) -> Unit,
    onEditInvoice: (InvoiceEntity) -> Unit,
    onShareInvoice: (InvoiceEntity) -> Unit,
    onRecordPayment: (InvoiceEntity) -> Unit,
    onDeleteInvoice: (InvoiceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<PaymentStatus?>(null) }
    var dateFilterMode by remember { mutableStateOf(DateFilterMode.ALL) }
    var rangeStartMillis by remember { mutableLongStateOf(System.currentTimeMillis() - 7L * 86400_000L) }
    var rangeEndMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showRangeDialog by remember { mutableStateOf(false) }
    var invoiceToDelete by remember { mutableStateOf<InvoiceEntity?>(null) }

    val filteredInvoices = remember(
        invoices,
        searchQuery,
        selectedStatus,
        dateFilterMode,
        rangeStartMillis,
        rangeEndMillis
    ) {
        val now = System.currentTimeMillis()
        val query = searchQuery.trim().lowercase()
        invoices.filter { inv ->
            val matchesQuery = if (query.isEmpty()) true else {
                inv.customerName.lowercase().contains(query) ||
                    inv.invoiceNumber.lowercase().contains(query) ||
                    inv.customerPhone.lowercase().contains(query) ||
                    inv.eventName.lowercase().contains(query)
            }
            val matchesStatus = selectedStatus == null || inv.effectiveStatus == selectedStatus
            val matchesDate = when (dateFilterMode) {
                DateFilterMode.ALL -> true
                DateFilterMode.TODAY -> FormatUtils.isSameDay(inv.invoiceDateMillis, now)
                DateFilterMode.THIS_WEEK -> FormatUtils.isSameWeek(inv.invoiceDateMillis, now)
                DateFilterMode.THIS_MONTH -> FormatUtils.isSameMonth(inv.invoiceDateMillis, now)
                DateFilterMode.CUSTOM_RANGE -> FormatUtils.isWithinDayRange(
                    inv.invoiceDateMillis,
                    rangeStartMillis,
                    rangeEndMillis
                )
            }
            matchesQuery && matchesStatus && matchesDate
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search customer, mobile, invoice no...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("orders_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("All (${invoices.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestTintSoft,
                            selectedLabelColor = ForestGreen
                        )
                    )
                }
                items(PaymentStatus.entries) { status ->
                    val count = invoices.count { it.effectiveStatus == status }
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = {
                            selectedStatus = if (selectedStatus == status) null else status
                        },
                        label = { Text("${status.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestTintSoft,
                            selectedLabelColor = ForestGreen
                        )
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DateFilterMode.entries) { mode ->
                    val label = if (mode == DateFilterMode.CUSTOM_RANGE && dateFilterMode == DateFilterMode.CUSTOM_RANGE) {
                        "${FormatUtils.formatDateShort(rangeStartMillis)} - ${FormatUtils.formatDateShort(rangeEndMillis)}"
                    } else mode.label

                    FilterChip(
                        selected = dateFilterMode == mode,
                        onClick = {
                            if (mode == DateFilterMode.CUSTOM_RANGE) {
                                showRangeDialog = true
                            } else {
                                dateFilterMode = mode
                            }
                        },
                        leadingIcon = if (mode == DateFilterMode.CUSTOM_RANGE) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.height(16.dp)
                                )
                            }
                        } else null,
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoconutCream,
                            selectedLabelColor = PrimaryText
                        )
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredInvoices.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        title = if (invoices.isEmpty()) "No Orders Yet" else "No Matching Orders",
                        subtitle = if (invoices.isEmpty()) {
                            "Create your first tender coconut catering bill to start tracking orders."
                        } else {
                            "Try clearing your search or changing the date or status filters."
                        },
                        actionLabel = if (invoices.isEmpty()) "Create New Bill" else null,
                        onAction = if (invoices.isEmpty()) onCreateNewBill else null
                    )
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${filteredInvoices.size} order(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryText
                        )
                        Text(
                            text = "Total: ${FormatUtils.formatCurrencyCompact(filteredInvoices.sumOf { it.grandTotal }, currencySymbol)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ForestGreen
                        )
                    }
                }
                items(filteredInvoices, key = { it.id }) { invoice ->
                    InvoiceOrderCard(
                        invoice = invoice,
                        currencySymbol = currencySymbol,
                        showEventDate = true,
                        onPreviewPdf = { onPreviewInvoice(invoice) },
                        onEdit = { onEditInvoice(invoice) },
                        onShareWhatsApp = { onShareInvoice(invoice) },
                        onRecordPayment = if (invoice.balanceDue > 0.01) {
                            { onRecordPayment(invoice) }
                        } else null,
                        onDelete = { invoiceToDelete = invoice }
                    )
                }
            }
        }
    }

    if (showRangeDialog) {
        AlertDialog(
            onDismissRequest = { showRangeDialog = false },
            title = { Text("Select Date Range") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DatePickerField(
                        label = "Start Date",
                        dateMillis = rangeStartMillis,
                        onDateSelected = { rangeStartMillis = it }
                    )
                    DatePickerField(
                        label = "End Date",
                        dateMillis = rangeEndMillis,
                        onDateSelected = { rangeEndMillis = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        dateFilterMode = DateFilterMode.CUSTOM_RANGE
                        showRangeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Apply Range")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRangeDialog = false }) { Text("Cancel") }
            }
        )
    }

    invoiceToDelete?.let { inv ->
        ConfirmDeleteDialog(
            title = "Delete Invoice ${inv.invoiceNumber}?",
            message = "This will permanently delete the order for ${inv.customerName} and its payment records.",
            onDismiss = { invoiceToDelete = null },
            onConfirm = {
                onDeleteInvoice(inv)
                invoiceToDelete = null
            }
        )
    }
}
