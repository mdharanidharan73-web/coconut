package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.SevenDayBarChart
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoconutCream
import com.example.ui.theme.CoconutGreen
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestTintSoft
import com.example.ui.theme.HuskBrown
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.util.FormatUtils
import com.example.viewmodel.ReportsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: ReportsUiState,
    onBack: () -> Unit
) {
    val sym = state.currencySymbol

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Business Reports", fontWeight = FontWeight.Bold) },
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
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Revenue KPI Pairs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReportMetricCard(
                        label = "Daily Revenue",
                        value = FormatUtils.formatCurrencyCompact(state.dailyRevenue, sym),
                        subtitle = "Today",
                        accent = ForestGreen,
                        modifier = Modifier.weight(1f)
                    )
                    ReportMetricCard(
                        label = "Monthly Revenue",
                        value = FormatUtils.formatCurrencyCompact(state.monthlyRevenue, sym),
                        subtitle = "Current month",
                        accent = AccentTeal,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReportMetricCard(
                        label = "Coconuts Supplied",
                        value = "${FormatUtils.formatNumber(state.totalCoconutQuantity)} pcs",
                        subtitle = "${state.totalOrders} total orders",
                        accent = CoconutGreen,
                        modifier = Modifier.weight(1f)
                    )
                    ReportMetricCard(
                        label = "Transportation",
                        value = FormatUtils.formatCurrencyCompact(state.totalTransportCharges, sym),
                        subtitle = "Delivery billed",
                        accent = HuskBrown,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 7-Day Revenue Chart
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "7-Day Revenue Trend",
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryText
                        )
                        Text(
                            text = "Daily catering billing volume",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        SevenDayBarChart(points = state.sevenDayTrend)
                    }
                }
            }

            // Collection vs Outstanding 2D Donut Chart
            item {
                val total = state.totalRevenue.coerceAtLeast(0.0)
                val collectedRatio = if (total > 0.0) (state.totalCollected / total).toFloat().coerceIn(0f, 1f) else 0f
                val pct = (collectedRatio * 100).toInt()

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Collection & Outstanding Balances",
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryText
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(104.dp)
                            ) {
                                Canvas(modifier = Modifier.size(104.dp)) {
                                    val stroke = 12.dp.toPx()
                                    drawArc(
                                        color = CoconutCream,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    if (collectedRatio > 0f) {
                                        drawArc(
                                            color = ForestGreen,
                                            startAngle = -90f,
                                            sweepAngle = 360f * collectedRatio,
                                            useCenter = false,
                                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ForestGreen
                                    )
                                    Text(
                                        text = "Collected",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LegendValueRow(
                                    dotColor = ForestGreen,
                                    label = "Total Collected",
                                    value = FormatUtils.formatCurrencyCompact(state.totalCollected, sym)
                                )
                                LegendValueRow(
                                    dotColor = HuskBrown,
                                    label = "Outstanding Balance",
                                    value = FormatUtils.formatCurrencyCompact(state.outstandingBalances, sym)
                                )
                                LegendValueRow(
                                    dotColor = AccentTeal,
                                    label = "Total Revenue",
                                    value = FormatUtils.formatCurrencyCompact(state.totalRevenue, sym)
                                )
                            }
                        }
                    }
                }
            }

            // Revenue Composition Breakdown
            item {
                val coconutRevenue = (state.totalRevenue - state.totalTransportCharges - state.totalAdditionalAndOther)
                    .coerceAtLeast(0.0)
                val denom = state.totalRevenue.coerceAtLeast(1.0)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Revenue Composition",
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryText
                        )
                        CompositionBar(
                            label = "Coconut Supply",
                            amount = FormatUtils.formatCurrencyCompact(coconutRevenue, sym),
                            fraction = (coconutRevenue / denom).toFloat().coerceIn(0f, 1f),
                            color = ForestGreen
                        )
                        CompositionBar(
                            label = "Transportation Charges",
                            amount = FormatUtils.formatCurrencyCompact(state.totalTransportCharges, sym),
                            fraction = (state.totalTransportCharges / denom).toFloat().coerceIn(0f, 1f),
                            color = HuskBrown
                        )
                        CompositionBar(
                            label = "Service & Other Charges",
                            amount = FormatUtils.formatCurrencyCompact(state.totalAdditionalAndOther, sym),
                            fraction = (state.totalAdditionalAndOther / denom).toFloat().coerceIn(0f, 1f),
                            color = AccentTeal
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ReportMetricCard(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = SecondaryText)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
        }
    }
}

@Composable
private fun LegendValueRow(
    dotColor: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(50),
                color = dotColor,
                modifier = Modifier.size(10.dp)
            ) {}
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = PrimaryText
        )
    }
}

@Composable
private fun CompositionBar(
    label: String,
    amount: String,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
            Text(amount, style = MaterialTheme.typography.labelMedium, color = PrimaryText)
        }
        LinearProgressIndicator(
            progress = { fraction },
            color = color,
            trackColor = ForestTintSoft,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}
