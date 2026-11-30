package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.AdminKpiSnapshot
import com.example.data.repository.HistoricalDaySummary
import com.example.domain.util.Formatters
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoFinancialLarge
import com.example.ui.theme.OpsActionBlue
import com.example.ui.theme.OpsAmberSoft
import com.example.ui.theme.OpsBlueSoft
import com.example.ui.theme.OpsExpenseRed
import com.example.ui.theme.OpsGreenSoft
import com.example.ui.theme.OpsPendingAmber
import com.example.ui.theme.OpsProfitGreen
import com.example.ui.theme.OpsRedSoft
import com.example.ui.theme.OpsSlateNavy

@Composable
fun AdminDashboardScreen(
    adminName: String,
    kpis: AdminKpiSnapshot?,
    historicalDays: List<HistoricalDaySummary>,
    onGoToOrders: () -> Unit,
    onGoToStaff: () -> Unit,
    onGoToFinance: () -> Unit,
    onGoToPackages: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = OpsSlateNavy,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Mihogo Point Executive",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Admin: $adminName • Date: ${kpis?.businessDate ?: Formatters.todayIsoDate()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                    StatusBadge(
                        text = "LIVE",
                        containerColor = OpsProfitGreen,
                        contentColor = Color.White
                    )
                }
            }
        }

        if (kpis != null) {
            // Financial KPIs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Total Daily Revenue",
                        value = Formatters.formatTzs(kpis.totalDailyRevenueTzs),
                        subtitle = "Orders + Verified Counter",
                        accentColor = OpsProfitGreen,
                        modifier = Modifier.weight(1f),
                        onClick = onGoToFinance
                    )
                    KpiCard(
                        title = "Total Daily Expenses",
                        value = Formatters.formatTzs(kpis.totalDailyExpensesTzs),
                        subtitle = "Verified operating spend",
                        accentColor = OpsExpenseRed,
                        modifier = Modifier.weight(1f),
                        onClick = onGoToFinance
                    )
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Net Daily Balance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusBadge(
                                text = if (kpis.netDailyBalanceTzs >= 0) "PROFITABLE" else "DEFICIT",
                                containerColor = if (kpis.netDailyBalanceTzs >= 0) OpsGreenSoft else OpsRedSoft,
                                contentColor = if (kpis.netDailyBalanceTzs >= 0) OpsProfitGreen else OpsExpenseRed
                            )
                        }
                        Text(
                            text = Formatters.formatTzs(kpis.netDailyBalanceTzs),
                            style = MonoFinancialLarge,
                            color = if (kpis.netDailyBalanceTzs >= 0) OpsProfitGreen else OpsExpenseRed
                        )
                        Text(
                            text = "Order Revenue: ${Formatters.formatTzs(kpis.orderBasedRevenueTzs)} • Staff Collections (Tracked Separately): ${Formatters.formatTzs(kpis.staffSubmittedCollectionsTzs)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (kpis.unverifiedRevenueTzs > 0 || kpis.unverifiedExpensesTzs > 0) {
                            StatusBadge(
                                text = "Pending Verification: Rev ${Formatters.formatTzs(kpis.unverifiedRevenueTzs)} | Exp ${Formatters.formatTzs(kpis.unverifiedExpensesTzs)}",
                                containerColor = OpsAmberSoft,
                                contentColor = OpsPendingAmber
                            )
                        }
                    }
                }
            }

            // Orders & Delivery KPIs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Orders Today",
                        value = kpis.totalOrdersToday.toString(),
                        subtitle = "${kpis.pendingOrdersCount} pending • ${kpis.completedOrdersCount} done",
                        accentColor = OpsActionBlue,
                        modifier = Modifier.weight(1f),
                        onClick = onGoToOrders
                    )
                    KpiCard(
                        title = "Active Deliveries",
                        value = kpis.activeDeliveriesCount.toString(),
                        subtitle = "${kpis.registeredCustomersCount} customers",
                        accentColor = OpsPendingAmber,
                        modifier = Modifier.weight(1f),
                        onClick = onGoToOrders
                    )
                }
            }

            // Staff Breakdown KPIs
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    onClick = onGoToStaff,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Workforce & Roles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (kpis.pendingStaffCount > 0) {
                                StatusBadge(
                                    text = "${kpis.pendingStaffCount} Pending Approval",
                                    containerColor = OpsAmberSoft,
                                    contentColor = OpsPendingAmber
                                )
                            } else {
                                StatusBadge(
                                    text = "${kpis.totalStaffCount} Total Staff",
                                    containerColor = OpsBlueSoft,
                                    contentColor = OpsActionBlue
                                )
                            }
                        }
                        Text(
                            text = "Active: ${kpis.activeStaffCount} • Pending: ${kpis.pendingStaffCount} • Suspended: ${kpis.suspendedStaffCount}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Cooks: ${kpis.cookCount} • Riders: ${kpis.riderCount} • Cashiers: ${kpis.cashierCount}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 7-Day Revenue vs Expense Chart
        if (historicalDays.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("7-Day Revenue vs Expenses (TZS)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        RevenueExpenseBarChart(days = historicalDays)
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            StatusBadge("Revenue", OpsGreenSoft, OpsProfitGreen)
                            StatusBadge("Expenses", OpsRedSoft, OpsExpenseRed)
                        }
                    }
                }
            }
        }

        // Quick Shortcut Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                onClick = onGoToPackages,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Live Package Pricing Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Tap to edit Plain, Double, Diamond, Gold, Platinum prices or add new packages with instant Customer menu & cart sync.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MonoFinancialLarge, color = accentColor)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun RevenueExpenseBarChart(days: List<HistoricalDaySummary>) {
    val maxVal = (days.maxOfOrNull { maxOf(it.revenueTzs, it.expensesTzs) } ?: 1L).coerceAtLeast(1000L)
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val groupWidth = size.width / days.size.coerceAtLeast(1)
            val barWidth = (groupWidth * 0.30f).coerceAtLeast(8f)
            days.forEachIndexed { idx, day ->
                val centerX = idx * groupWidth + groupWidth / 2f
                val revHeight = (day.revenueTzs.toFloat() / maxVal.toFloat()) * (size.height - 16f)
                val expHeight = (day.expensesTzs.toFloat() / maxVal.toFloat()) * (size.height - 16f)

                drawRect(
                    color = OpsProfitGreen,
                    topLeft = Offset(centerX - barWidth - 2f, size.height - revHeight),
                    size = Size(barWidth, revHeight.coerceAtLeast(3f))
                )
                drawRect(
                    color = OpsExpenseRed,
                    topLeft = Offset(centerX + 2f, size.height - expHeight),
                    size = Size(barWidth, expHeight.coerceAtLeast(3f))
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEach { d ->
                Text(
                    text = d.businessDate.takeLast(5),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
