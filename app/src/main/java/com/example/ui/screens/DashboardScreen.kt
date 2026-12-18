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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.InvoiceEntity
import com.example.ui.components.AnimatedCountText
import com.example.ui.components.AnimatedCurrencyText
import com.example.ui.components.CoconutBrandLogo
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InvoiceOrderCard
import com.example.ui.components.SevenDayBarChart
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoconutCream
import com.example.ui.theme.CoconutGreen
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestTintSoft
import com.example.ui.theme.HuskBrown
import com.example.ui.theme.HuskTintSoft
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.TealTintSoft
import com.example.util.FormatUtils
import com.example.viewmodel.DashboardUiState

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onCreateNewBill: () -> Unit,
    onOpenOrderHistory: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    onPreviewInvoice: (InvoiceEntity) -> Unit,
    onEditInvoice: (InvoiceEntity) -> Unit,
    onShareInvoice: (InvoiceEntity) -> Unit,
    onRecordPayment: (InvoiceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val sym = state.settings.currencySymbol.ifBlank { "₹" }
    val ownerName = state.settings.ownerName.ifBlank { "Madesh" }
    var showAlertsDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Minimal Branded Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CoconutCream,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Box(modifier = Modifier.padding(6.dp)) {
                            CoconutBrandLogo(size = 34.dp)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Hello, $ownerName!",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = PrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Here's how your business is doing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showAlertsDialog = true },
                        modifier = Modifier.testTag("dashboard_notifications_button")
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Reminders and Pending Alerts",
                                tint = PrimaryText
                            )
                            if (state.upcomingOrPendingAlerts.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(AccentTeal)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("dashboard_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Business Settings",
                            tint = PrimaryText
                        )
                    }
                }
            }
        }

        // 2. Welcome Banner with Realistic Tender Coconut Photography
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CoconutCream),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tender_coconut_hero),
                        contentDescription = "Fresh green tender coconut catering",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        CoconutCream.copy(alpha = 0.96f),
                                        CoconutCream.copy(alpha = 0.86f),
                                        CoconutCream.copy(alpha = 0.15f)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ForestTintSoft
                        ) {
                            Text(
                                text = state.settings.businessName.ifBlank { "MADESH TENDER COCONUT" },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ForestGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Fresh Coconut Catering",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = PrimaryText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Manage your orders and business effortlessly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText,
                            modifier = Modifier.fillMaxWidth(0.68f)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onCreateNewBill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("create_new_bill_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForestGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CREATE NEW BILL",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        // 3. Business Overview (4 Minimal Statistics Cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Business Overview",
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OverviewStatCard(
                        title = "Total Revenue",
                        icon = Icons.Outlined.TrendingUp,
                        iconBg = ForestTintSoft,
                        iconTint = ForestGreen,
                        onClick = onOpenReports,
                        modifier = Modifier.weight(1f)
                    ) {
                        AnimatedCurrencyText(
                            targetValue = state.totalRevenue,
                            currencySymbol = sym,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = PrimaryText
                        )
                        Text(
                            text = "Collected ${FormatUtils.formatCurrencyCompact(state.totalCollected, sym)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OverviewStatCard(
                        title = "Total Orders",
                        icon = Icons.Outlined.Receipt,
                        iconBg = TealTintSoft,
                        iconTint = AccentTeal,
                        onClick = onOpenOrderHistory,
                        modifier = Modifier.weight(1f)
                    ) {
                        AnimatedCountText(
                            targetValue = state.totalOrders,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = PrimaryText
                        )
                        Text(
                            text = "${state.paidInvoicesCount} settled",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OverviewStatCard(
                        title = "Pending Payments",
                        icon = Icons.Outlined.PendingActions,
                        iconBg = HuskTintSoft,
                        iconTint = HuskBrown,
                        onClick = onOpenPayments,
                        modifier = Modifier.weight(1f)
                    ) {
                        AnimatedCurrencyText(
                            targetValue = state.pendingPayments,
                            currencySymbol = sym,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (state.pendingPayments > 0.0) HuskBrown else PrimaryText
                        )
                        Text(
                            text = "${state.unpaidOrPartialCount} open bills",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }

                    OverviewStatCard(
                        title = "Total Customers",
                        icon = Icons.Outlined.People,
                        iconBg = CoconutCream,
                        iconTint = ForestGreen,
                        onClick = onOpenCustomers,
                        modifier = Modifier.weight(1f)
                    ) {
                        AnimatedCountText(
                            targetValue = state.totalCustomers,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = PrimaryText
                        )
                        Text(
                            text = "Saved clients",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            }
        }

        // 4. Sales Analytics Card (Daily, Monthly, Collection, 7-day trend)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Sales Analytics",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryText
                            )
                            Text(
                                text = "7-day revenue & payment collection",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                        TextButton(
                            onClick = onOpenReports,
                            modifier = Modifier.testTag("open_reports_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BarChart,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reports", color = ForestGreen, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CoconutCream,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Daily Sales", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = FormatUtils.formatCurrencyCompact(state.dailySales, sym),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PrimaryText
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ForestTintSoft,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Monthly Sales", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = FormatUtils.formatCurrencyCompact(state.monthlySales, sym),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ForestGreen
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val collectionProgress = if (state.totalRevenue > 0.0) {
                        (state.totalCollected / state.totalRevenue).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    val pct = (collectionProgress * 100).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Payment Collection",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryText
                        )
                        Text(
                            text = "$pct% collected",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ForestGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { collectionProgress },
                        color = ForestGreen,
                        trackColor = BorderSubtle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    SevenDayBarChart(points = state.sevenDayTrend)
                }
            }
        }

        // 5. Recent Orders
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Orders",
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryText
                )
                if (state.totalOrders > 0) {
                    TextButton(onClick = onOpenOrderHistory) {
                        Text("View All", color = ForestGreen, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (state.recentOrders.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    title = "No Catering Orders Yet",
                    subtitle = "Create your first tender coconut bill to track sales, events, and payments.",
                    actionLabel = "Create First Bill",
                    onAction = onCreateNewBill
                )
            }
        } else {
            items(state.recentOrders, key = { it.id }) { invoice ->
                InvoiceOrderCard(
                    invoice = invoice,
                    currencySymbol = sym,
                    onPreviewPdf = { onPreviewInvoice(invoice) },
                    onEdit = { onEditInvoice(invoice) },
                    onShareWhatsApp = { onShareInvoice(invoice) },
                    onRecordPayment = if (invoice.balanceDue > 0.01) {
                        { onRecordPayment(invoice) }
                    } else null
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAlertsDialog) {
        AlertDialog(
            onDismissRequest = { showAlertsDialog = false },
            title = { Text("Pending & Today's Reminders") },
            text = {
                if (state.upcomingOrPendingAlerts.isEmpty()) {
                    Text(
                        text = "You're all caught up! No pending payments or events scheduled for today.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.upcomingOrPendingAlerts.forEach { inv ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CoconutCream,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showAlertsDialog = false
                                        onPreviewInvoice(inv)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${inv.invoiceNumber} • ${inv.customerName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PrimaryText
                                    )
                                    val detail = if (inv.balanceDue > 0.01) {
                                        "Balance due: ${FormatUtils.formatCurrency(inv.balanceDue, sym)}"
                                    } else {
                                        "Event today: ${inv.eventName}"
                                    }
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HuskBrown
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAlertsDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun OverviewStatCard(
    title: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
