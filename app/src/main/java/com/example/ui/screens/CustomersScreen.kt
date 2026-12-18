package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomerEntity
import com.example.data.InvoiceEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaymentStatusChip
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoconutCream
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestTintSoft
import com.example.ui.theme.HuskBrown
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.UnpaidRedText
import com.example.util.FormatUtils
import com.example.viewmodel.CustomerWithStats

@Composable
fun CustomersScreen(
    customers: List<CustomerWithStats>,
    currencySymbol: String = "₹",
    onSaveCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onCreateBillForCustomer: (CustomerEntity) -> Unit,
    onPreviewInvoice: (InvoiceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var showCustomerDialog by remember { mutableStateOf(false) }
    var customerToDelete by remember { mutableStateOf<CustomerEntity?>(null) }
    var detailCustomer by remember { mutableStateOf<CustomerWithStats?>(null) }

    val filtered = remember(customers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) customers else customers.filter {
            it.customer.name.lowercase().contains(q) ||
                it.customer.phone.lowercase().contains(q) ||
                it.customer.address.lowercase().contains(q)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search customer name, phone...") },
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
                    .weight(1f)
                    .testTag("customers_search_input")
            )

            Button(
                onClick = {
                    editingCustomer = null
                    showCustomerDialog = true
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                modifier = Modifier
                    .height(54.dp)
                    .testTag("add_customer_button")
            ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = "Add Customer")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.People,
                        title = if (customers.isEmpty()) "No Customers Yet" else "No Matching Customers",
                        subtitle = if (customers.isEmpty()) {
                            "Customers are saved automatically when you create orders, or you can add them here."
                        } else {
                            "Try searching with a different name or phone number."
                        },
                        actionLabel = if (customers.isEmpty()) "Add Customer" else null,
                        onAction = if (customers.isEmpty()) {
                            {
                                editingCustomer = null
                                showCustomerDialog = true
                            }
                        } else null
                    )
                }
            } else {
                items(filtered, key = { it.customer.id }) { item ->
                    val c = item.customer
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { detailCustomer = item },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, BorderSubtle),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(CoconutCream),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = c.name.trim().firstOrNull()?.uppercase() ?: "C",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ForestGreen
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = c.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PrimaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (c.phone.isNotBlank()) {
                                        Text(
                                            text = c.phone,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ForestGreen
                                        )
                                    }
                                    if (c.address.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.LocationOn,
                                                contentDescription = null,
                                                tint = SecondaryText,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = c.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SecondaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                if (c.phone.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.phone}"))
                                            context.startActivity(dialIntent)
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Call, contentDescription = "Call ${c.name}", tint = ForestGreen)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingCustomer = c
                                        showCustomerDialog = true
                                    }
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit ${c.name}", tint = SecondaryText)
                                }
                                IconButton(onClick = { customerToDelete = c }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${c.name}", tint = UnpaidRedText)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = BorderSubtle)
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = ForestTintSoft) {
                                        Text(
                                            text = "${item.orderCount} orders",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ForestGreen,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Purchased: ${FormatUtils.formatCurrencyCompact(item.totalBilled, currencySymbol)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = PrimaryText
                                        )
                                        if (item.pendingBalance > 0.01) {
                                            Text(
                                                text = "Due: ${FormatUtils.formatCurrencyCompact(item.pendingBalance, currencySymbol)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = HuskBrown
                                            )
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = { onCreateBillForCustomer(c) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ForestGreen)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = ForestGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("New Bill", color = ForestGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    detailCustomer?.let { stats ->
        AlertDialog(
            onDismissRequest = { detailCustomer = null },
            title = {
                Column {
                    Text(stats.customer.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${stats.orderCount} orders • Total ${FormatUtils.formatCurrencyCompact(stats.totalBilled, currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
            },
            text = {
                if (stats.orders.isEmpty()) {
                    Text("No previous orders for this customer yet.", color = SecondaryText)
                } else {
                    LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(stats.orders, key = { it.id }) { inv ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CoconutCream,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        detailCustomer = null
                                        onPreviewInvoice(inv)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inv.invoiceNumber, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                                        Text(
                                            text = "${FormatUtils.formatDate(inv.eventDateMillis)} • ${inv.coconutQuantity} pcs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SecondaryText
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = FormatUtils.formatCurrencyCompact(inv.grandTotal, currencySymbol),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = PrimaryText
                                        )
                                        PaymentStatusChip(status = inv.effectiveStatus)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val c = stats.customer
                        detailCustomer = null
                        onCreateBillForCustomer(c)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("New Bill")
                }
            },
            dismissButton = {
                TextButton(onClick = { detailCustomer = null }) { Text("Close") }
            }
        )
    }

    if (showCustomerDialog) {
        CustomerEditDialog(
            initial = editingCustomer,
            onDismiss = { showCustomerDialog = false },
            onConfirm = { saved ->
                onSaveCustomer(saved)
                showCustomerDialog = false
            }
        )
    }

    customerToDelete?.let { c ->
        ConfirmDeleteDialog(
            title = "Delete ${c.name}?",
            message = "Existing invoices for this customer will remain intact in Order History.",
            onDismiss = { customerToDelete = null },
            onConfirm = {
                onDeleteCustomer(c)
                customerToDelete = null
            }
        )
    }
}

@Composable
private fun CustomerEditDialog(
    initial: CustomerEntity?,
    onDismiss: () -> Unit,
    onConfirm: (CustomerEntity) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
    var address by remember(initial) { mutableStateOf(initial?.address ?: "") }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Customer" else "Edit Customer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text("Customer Name *") },
                    shape = RoundedCornerShape(12.dp),
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_name")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_phone")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address / Venue") },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = "Customer name is required"
                    } else {
                        onConfirm(
                            (initial ?: CustomerEntity(name = "", phone = "", address = "")).copy(
                                name = name.trim(),
                                phone = phone.trim(),
                                address = address.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("dialog_save_customer")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) { Text("Cancel") }
        }
    )
}
