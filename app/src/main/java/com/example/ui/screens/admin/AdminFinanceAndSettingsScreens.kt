package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AuditLogEntity
import com.example.data.local.DailyExpenseEntity
import com.example.data.local.DailyRevenueEntity
import com.example.data.local.ExpenseCategory
import com.example.data.local.PaymentMethodType
import com.example.data.local.RevenueSourceType
import com.example.data.local.VerificationStatus
import com.example.data.repository.ActiveUserSession
import com.example.data.repository.AdminKpiSnapshot
import com.example.data.repository.HistoricalDaySummary
import com.example.domain.util.Formatters
import com.example.ui.components.ChangePasswordSection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoFinancialLarge
import com.example.ui.theme.MonoFinancialSmall
import com.example.ui.theme.OpsActionBlue
import com.example.ui.theme.OpsAmberSoft
import com.example.ui.theme.OpsBlueSoft
import com.example.ui.theme.OpsExpenseRed
import com.example.ui.theme.OpsGreenSoft
import com.example.ui.theme.OpsPendingAmber
import com.example.ui.theme.OpsProfitGreen
import com.example.ui.theme.OpsRedSoft

private enum class FinanceTab(val label: String) {
    LEDGER("Reports & Balance"),
    REVENUE("Verify Revenue"),
    EXPENSES("Verify Expenses"),
    RECORD("Add Entry")
}

@Composable
fun AdminFinanceScreen(
    kpis: AdminKpiSnapshot?,
    historicalDays: List<HistoricalDaySummary>,
    revenues: List<DailyRevenueEntity>,
    expenses: List<DailyExpenseEntity>,
    onVerifyRevenue: (Long, VerificationStatus) -> Unit,
    onVerifyExpense: (Long, VerificationStatus) -> Unit,
    onRecordRevenue: (RevenueSourceType, PaymentMethodType, Long, String) -> Unit,
    onRecordExpense: (ExpenseCategory, Long, String) -> Unit
) {
    var tab by remember { mutableStateOf(FinanceTab.LEDGER) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Financial Accounting & Ledger", style = MaterialTheme.typography.headlineMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FinanceTab.entries) { t ->
                    FilterChip(
                        selected = tab == t,
                        onClick = { tab = t },
                        label = { Text(t.label) }
                    )
                }
            }
        }

        when (tab) {
            FinanceTab.LEDGER -> {
                if (kpis != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Daily Financial Summary (${kpis.businessDate})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                FinanceLine("Order Revenue (Settled)", Formatters.formatTzs(kpis.orderBasedRevenueTzs), OpsProfitGreen)
                                FinanceLine("Direct Counter Sales", Formatters.formatTzs(kpis.directCounterRevenueTzs), OpsProfitGreen)
                                FinanceLine("Total Daily Revenue", Formatters.formatTzs(kpis.totalDailyRevenueTzs), OpsProfitGreen)
                                FinanceLine("Total Daily Expenses", Formatters.formatTzs(kpis.totalDailyExpensesTzs), OpsExpenseRed)
                                HorizontalDivider()
                                FinanceLine(
                                    "Net Daily Balance",
                                    Formatters.formatTzs(kpis.netDailyBalanceTzs),
                                    if (kpis.netDailyBalanceTzs >= 0) OpsProfitGreen else OpsExpenseRed
                                )
                                Text(
                                    "Staff-submitted collections (${Formatters.formatTzs(kpis.staffSubmittedCollectionsTzs)}) are tracked separately from Order Revenue to prevent double counting.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Revenue by Payment Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                FinanceLine("Mobile Money", Formatters.formatTzs(kpis.mobileMoneyRevenueTzs), OpsActionBlue)
                                FinanceLine("Cash", Formatters.formatTzs(kpis.cashRevenueTzs), OpsActionBlue)
                            }
                        }
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Expenses by Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                ExpenseCategory.entries.forEach { cat ->
                                    val amt = kpis.expenseByCategory[cat] ?: 0L
                                    FinanceLine(cat.label, Formatters.formatTzs(amt), if (amt > 0) OpsExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                item {
                    Text("7-Day Historical Profit / Loss", style = MaterialTheme.typography.titleLarge)
                }
                items(historicalDays) { d ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(d.businessDate, fontWeight = FontWeight.Bold)
                                Text("${d.orderCount} orders • Exp ${Formatters.formatTzs(d.expensesTzs)}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(Formatters.formatTzs(d.revenueTzs), style = MonoFinancialSmall, color = OpsProfitGreen)
                                Text(
                                    "Net ${Formatters.formatTzs(d.netBalanceTzs)}",
                                    style = MonoFinancialSmall,
                                    color = if (d.netBalanceTzs >= 0) OpsProfitGreen else OpsExpenseRed
                                )
                            }
                        }
                    }
                }
            }

            FinanceTab.REVENUE -> {
                if (revenues.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.AccountBalance,
                            title = "No revenue entries yet",
                            subtitle = "Staff-submitted collections and counter sales appear here."
                        )
                    }
                } else {
                    items(revenues, key = { "rev_${it.id}" }) { r ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${r.staffName} • ${r.sourceType.label}", fontWeight = FontWeight.Bold)
                                    VerificationBadge(r.verificationStatus)
                                }
                                Text("${Formatters.formatTzs(r.amountTzs)} (${r.paymentMethod.label})", style = MonoFinancialLarge, color = OpsProfitGreen)
                                Text("${r.description} • ${Formatters.formatTimestamp(r.createdAt)}", style = MaterialTheme.typography.bodyMedium)
                                if (r.verificationStatus == VerificationStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onVerifyRevenue(r.id, VerificationStatus.VERIFIED) }, modifier = Modifier.weight(1f)) {
                                            Text("Verify")
                                        }
                                        OutlinedButton(onClick = { onVerifyRevenue(r.id, VerificationStatus.RECONCILED) }, modifier = Modifier.weight(1f)) {
                                            Text("Reconcile")
                                        }
                                        OutlinedButton(
                                            onClick = { onVerifyRevenue(r.id, VerificationStatus.REJECTED) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OpsExpenseRed),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Reject")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            FinanceTab.EXPENSES -> {
                if (expenses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.AccountBalance,
                            title = "No expense entries yet",
                            subtitle = "Operating expenses logged by staff or admin appear here."
                        )
                    }
                } else {
                    items(expenses, key = { "exp_${it.id}" }) { e ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${e.staffName} • ${e.category.label}", fontWeight = FontWeight.Bold)
                                    VerificationBadge(e.verificationStatus)
                                }
                                Text(Formatters.formatTzs(e.amountTzs), style = MonoFinancialLarge, color = OpsExpenseRed)
                                Text("${e.description} • ${Formatters.formatTimestamp(e.createdAt)}", style = MaterialTheme.typography.bodyMedium)
                                if (e.verificationStatus == VerificationStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onVerifyExpense(e.id, VerificationStatus.VERIFIED) }, modifier = Modifier.weight(1f)) {
                                            Text("Verify")
                                        }
                                        OutlinedButton(
                                            onClick = { onVerifyExpense(e.id, VerificationStatus.REJECTED) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OpsExpenseRed),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Reject")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            FinanceTab.RECORD -> {
                item {
                    RecordFinanceCard(
                        isStaffRestricted = false,
                        onRecordRevenue = onRecordRevenue,
                        onRecordExpense = onRecordExpense
                    )
                }
            }
        }
    }
}

@Composable
fun RecordFinanceCard(
    isStaffRestricted: Boolean,
    onRecordRevenue: (RevenueSourceType, PaymentMethodType, Long, String) -> Unit,
    onRecordExpense: (ExpenseCategory, Long, String) -> Unit
) {
    var entryTypeIsExpense by remember { mutableStateOf(false) }
    var revSource by remember { mutableStateOf(RevenueSourceType.DIRECT_CASH_SALE) }
    var payMethod by remember { mutableStateOf(PaymentMethodType.CASH_ON_DELIVERY) }
    var expCat by remember { mutableStateOf(ExpenseCategory.RAW_CASSAVA) }
    var amountText by remember { mutableStateOf("") }
    var descText by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !entryTypeIsExpense,
                    onClick = { entryTypeIsExpense = false },
                    label = { Text("Record Revenue") }
                )
                FilterChip(
                    selected = entryTypeIsExpense,
                    onClick = { entryTypeIsExpense = true },
                    label = { Text("Record Expense") }
                )
            }

            if (!entryTypeIsExpense) {
                Text("Source Type", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val options = if (isStaffRestricted) {
                        listOf(RevenueSourceType.STAFF_COLLECTION, RevenueSourceType.DIRECT_CASH_SALE)
                    } else {
                        RevenueSourceType.entries
                    }
                    items(options) { s ->
                        FilterChip(selected = revSource == s, onClick = { revSource = s }, label = { Text(s.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethodType.entries.forEach { pm ->
                        FilterChip(selected = payMethod == pm, onClick = { payMethod = pm }, label = { Text(pm.label) })
                    }
                }
            } else {
                Text("Expense Category", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ExpenseCategory.entries) { cat ->
                        FilterChip(selected = expCat == cat, onClick = { expCat = cat }, label = { Text(cat.label) })
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (TZS)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("finance_amount_input")
            )
            OutlinedTextField(
                value = descText,
                onValueChange = { descText = it },
                label = { Text("Description / Receipt Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("finance_desc_input")
            )
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (entryTypeIsExpense) {
                        onRecordExpense(expCat, amt, descText)
                    } else {
                        onRecordRevenue(revSource, payMethod, amt, descText)
                    }
                    amountText = ""
                    descText = ""
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_finance_button")
            ) {
                Text(if (entryTypeIsExpense) "Submit Expense" else "Submit Revenue")
            }
        }
    }
}

@Composable
fun AdminSettingsScreen(
    session: ActiveUserSession,
    deliveryFeeTzs: Long,
    specialOfferBanner: String,
    auditLogs: List<AuditLogEntity>,
    onUpdateDeliveryFee: (Long) -> Unit,
    onUpdateOffer: (String) -> Unit,
    onChangePassword: (current: String, next: String) -> Unit,
    onLogout: () -> Unit
) {
    var feeInput by remember(deliveryFeeTzs) { mutableStateOf(deliveryFeeTzs.toString()) }
    var offerInput by remember(specialOfferBanner) { mutableStateOf(specialOfferBanner) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Admin Settings & Audit Logs", style = MaterialTheme.typography.headlineMedium)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Admin Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Name: ${session.user.fullName}")
                Text("Username / Phone (Fixed): ${session.user.phoneNormalized}", style = MonoFinancialSmall)
                Text("Role: ${session.user.role} • Status: ${session.user.accountStatus}")
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Storefront Pricing & Promotions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = feeInput,
                    onValueChange = { feeInput = it },
                    label = { Text("Delivery Fee (TZS)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onUpdateDeliveryFee(feeInput.toLongOrNull() ?: 1500L) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Delivery Fee")
                }
                OutlinedTextField(
                    value = offerInput,
                    onValueChange = { offerInput = it },
                    label = { Text("Special Offer Banner Text") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onUpdateOffer(offerInput) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Update Customer Offer Banner")
                }
            }
        }

        ChangePasswordSection(onUpdatePassword = onChangePassword)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Recent Audit Logs (${auditLogs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                auditLogs.take(20).forEach { log ->
                    Column {
                        Text(
                            text = "[${log.actionType}] ${log.actorName} (${log.actorRole})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "${log.details} • ${Formatters.formatTimestamp(log.createdAt)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider()
                }
            }
        }

        OutlinedButton(
            onClick = onLogout,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = OpsExpenseRed),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_logout_button")
        ) {
            Text("Log Out")
        }
    }
}

@Composable
private fun FinanceLine(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MonoFinancialSmall, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun VerificationBadge(status: VerificationStatus) {
    val (bg, fg) = when (status) {
        VerificationStatus.VERIFIED -> OpsGreenSoft to OpsProfitGreen
        VerificationStatus.RECONCILED -> OpsBlueSoft to OpsActionBlue
        VerificationStatus.PENDING -> OpsAmberSoft to OpsPendingAmber
        VerificationStatus.REJECTED -> OpsRedSoft to OpsExpenseRed
    }
    StatusBadge(text = status.label, containerColor = bg, contentColor = fg)
}
