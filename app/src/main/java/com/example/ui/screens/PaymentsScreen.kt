package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.InvoiceEntity
import com.example.data.PaymentRecordEntity
import com.example.data.PaymentStatus
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaymentStatusChip
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoconutCream
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestTintSoft
import com.example.ui.theme.HuskBrown
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PaidGreenBg
import com.example.ui.theme.PaidGreenText
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.UnpaidRedText
import com.example.util.FormatUtils
import com.example.viewmodel.PaymentWithInvoice

private enum class PaymentTab(val label: String) {
    PENDING("Outstanding"),
    LEDGER("Received"),
    SETTLED("Settled")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(
    invoices: List<InvoiceEntity>,
    payments: List<PaymentWithInvoice>,
    currencySymbol: String = "₹",
    onBack: (() -> Unit)? = null,
    onRecordPayment: (InvoiceEntity) -> Unit,
    onPreviewInvoice: (InvoiceEntity) -> Unit,
    onDeletePayment: (PaymentRecordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(PaymentTab.PENDING) }
    var paymentToDelete by remember { mutableStateOf<PaymentWithInvoice?>(null) }

    val totalCollected = remember(invoices) {
        invoices.sumOf { it.advancePayment.coerceAtMost(it.grandTotal) }
    }
    val totalPending = remember(invoices) {
        invoices.sumOf { it.balanceDue }
    }
    val pendingBills = remember(invoices) {
        invoices.filter { it.balanceDue > 0.01 && it.effectiveStatus != PaymentStatus.PAID }
    }
    val settledBills = remember(invoices) {
        invoices.filter { it.effectiveStatus == PaymentStatus.PAID || it.balanceDue <= 0.01 }
    }

    val content: @Composable (PaddingValues) -> Unit = { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CoconutCream),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Total Collected",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = FormatUtils.formatCurrencyCompact(totalCollected, currencySymbol),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = ForestGreen
                        )
                        Text(
                            text = "${payments.size} payments received",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "Outstanding Balance",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = FormatUtils.formatCurrencyCompact(totalPending, currencySymbol),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = HuskBrown
                        )
                        Text(
                            text = "${pendingBills.size} pending orders",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = {
                            val badge = when (tab) {
                                PaymentTab.PENDING -> " (${pendingBills.size})"
                                PaymentTab.LEDGER -> " (${payments.size})"
                                PaymentTab.SETTLED -> " (${settledBills.size})"
                            }
                            Text(tab.label + badge, maxLines = 1)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestTintSoft,
                            selectedLabelColor = ForestGreen
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    PaymentTab.PENDING -> {
                        if (pendingBills.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Outlined.CheckCircle,
                                    title = "No Outstanding Balances",
                                    subtitle = "All catering orders are fully settled."
                                )
                            }
                        } else {
                            items(pendingBills, key = { it.id }) { invoice ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, BorderSubtle)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = invoice.invoiceNumber,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = ForestGreen
                                                )
                                                Text(
                                                    text = invoice.customerName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = PrimaryText
                                                )
                                                Text(
                                                    text = "${FormatUtils.formatDate(invoice.invoiceDateMillis)} • Total ${FormatUtils.formatCurrency(invoice.grandTotal, currencySymbol)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = SecondaryText
                                                )
                                            }
                                            PaymentStatusChip(status = invoice.effectiveStatus)
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Advance / Paid: ${FormatUtils.formatCurrency(invoice.advancePayment, currencySymbol)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ForestGreen
                                                )
                                                Text(
                                                    text = "Balance: ${FormatUtils.formatCurrency(invoice.balanceDue, currencySymbol)}",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = HuskBrown
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { onPreviewInvoice(invoice) }) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PictureAsPdf,
                                                        contentDescription = "Preview PDF",
                                                        tint = ForestGreen
                                                    )
                                                }
                                                Button(
                                                    onClick = { onRecordPayment(invoice) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                                    modifier = Modifier.testTag("record_payment_${invoice.invoiceNumber}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Payments,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Receive")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PaymentTab.LEDGER -> {
                        if (payments.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Outlined.AccountBalanceWallet,
                                    title = "No Payments Recorded Yet",
                                    subtitle = "Advances and additional payments received appear here."
                                )
                            }
                        } else {
                            items(payments, key = { it.payment.id }) { item ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, BorderSubtle)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(PaidGreenBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Payments,
                                                contentDescription = null,
                                                tint = PaidGreenText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${item.customerName} (${item.invoiceNumber})",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = PrimaryText
                                            )
                                            Text(
                                                text = "${FormatUtils.formatDate(item.payment.paymentDateMillis)} • ${item.payment.paymentMode}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SecondaryText
                                            )
                                            if (item.payment.referenceNote.isNotBlank()) {
                                                Text(
                                                    text = item.payment.referenceNote,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = SecondaryText
                                                )
                                            }
                                        }
                                        Text(
                                            text = "+${FormatUtils.formatCurrency(item.payment.amount, currencySymbol)}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = PaidGreenText
                                        )
                                        IconButton(onClick = { paymentToDelete = item }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete Payment",
                                                tint = UnpaidRedText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PaymentTab.SETTLED -> {
                        if (settledBills.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Outlined.CheckCircle,
                                    title = "No Settled Bills Yet",
                                    subtitle = "Fully paid invoices will show here once settled."
                                )
                            }
                        } else {
                            items(settledBills, key = { it.id }) { invoice ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, BorderSubtle)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${invoice.invoiceNumber} • ${invoice.customerName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = PrimaryText
                                            )
                                            Text(
                                                text = "${FormatUtils.formatDate(invoice.invoiceDateMillis)} • ${FormatUtils.formatNumber(invoice.coconutQuantity)} coconuts",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SecondaryText
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = FormatUtils.formatCurrency(invoice.grandTotal, currencySymbol),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = PaidGreenText
                                            )
                                            IconButton(onClick = { onPreviewInvoice(invoice) }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.PictureAsPdf,
                                                    contentDescription = "View PDF",
                                                    tint = ForestGreen
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (onBack != null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Payment Tracking", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = PrimaryText,
                        navigationIconContentColor = PrimaryText
                    )
                )
            },
            content = content
        )
    } else {
        content(PaddingValues(0.dp))
    }

    paymentToDelete?.let { entry ->
        ConfirmDeleteDialog(
            title = "Remove Payment Record?",
            message = "This will deduct ${FormatUtils.formatCurrency(entry.payment.amount, currencySymbol)} from paid amount on ${entry.invoiceNumber}.",
            onDismiss = { paymentToDelete = null },
            onConfirm = {
                onDeletePayment(entry.payment)
                paymentToDelete = null
            }
        )
    }
}
