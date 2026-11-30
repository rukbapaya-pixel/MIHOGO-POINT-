package com.example.ui.screens.staff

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DeliveryStatus
import com.example.data.local.ExpenseCategory
import com.example.data.local.PaymentMethodType
import com.example.data.local.PaymentStatus
import com.example.data.local.RevenueSourceType
import com.example.data.repository.ActiveUserSession
import com.example.data.repository.OrderWithDetails
import com.example.data.repository.StaffStatsSummary
import com.example.data.repository.defaultDuties
import com.example.domain.util.Formatters
import com.example.ui.components.ChangePasswordSection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.screens.admin.RecordFinanceCard
import com.example.ui.screens.admin.VerificationBadge
import com.example.ui.theme.MonoFinancialSmall
import com.example.ui.theme.OpsActionBlue
import com.example.ui.theme.OpsBlueSoft
import com.example.ui.theme.OpsExpenseRed
import com.example.ui.theme.OpsGreenSoft
import com.example.ui.theme.OpsProfitGreen
import com.example.ui.theme.OpsSlateNavy

@Composable
fun StaffWorkspaceScreen(
    session: ActiveUserSession,
    stats: StaffStatsSummary?,
    onSubmitHandover: (String) -> Unit
) {
    val profile = session.staffProfile
    var handoverNote by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            color = OpsSlateNavy,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Staff Workspace • ${profile?.staffRole?.label ?: "Staff"}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "${session.user.fullName} (${session.user.phoneNormalized})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Assigned Daily Responsibilities", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = profile?.assignedTasks ?: profile?.staffRole?.defaultDuties().orEmpty(),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        if (stats != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("My Shift Submissions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("My Submitted Revenue: ${Formatters.formatTzs(stats.totalSubmittedRevenueTzs)}", style = MonoFinancialSmall, color = OpsProfitGreen)
                    Text("My Submitted Expenses: ${Formatters.formatTzs(stats.totalSubmittedExpensesTzs)}", style = MonoFinancialSmall, color = OpsExpenseRed)
                    Text("Pending Admin Verification: ${stats.pendingEntriesCount} • Verified: ${stats.verifiedEntriesCount}")
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Submit Shift Handover", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (!profile?.shiftHandoverNote.isNullOrBlank()) {
                    Text(
                        text = "Last submitted: ${profile.shiftHandoverNote}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OpsActionBlue
                    )
                }
                OutlinedTextField(
                    value = handoverNote,
                    onValueChange = { handoverNote = it },
                    label = { Text("Stock, frying oil, or cash handover notes") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSubmitHandover(handoverNote)
                        handoverNote = ""
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Submit Shift Handover")
                }
            }
        }
    }
}

@Composable
fun RiderDeliveriesScreen(
    deliveries: List<OrderWithDetails>,
    onUpdateDelivery: (orderId: Long, action: DeliveryStatus, confirmPayment: Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("My Assigned Deliveries", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Only orders assigned to you by Admin Payar are visible here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (deliveries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.DeliveryDining,
                    title = "No assigned deliveries",
                    subtitle = "Assigned customer deliveries will appear here immediately."
                )
            }
        } else {
            items(deliveries, key = { it.order.id }) { detail ->
                val o = detail.order
                val assign = detail.deliveryAssignment
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(o.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusBadge(
                                text = assign?.status?.label ?: o.orderStatus.title,
                                containerColor = if (assign?.status == DeliveryStatus.DELIVERED) OpsGreenSoft else OpsBlueSoft,
                                contentColor = if (assign?.status == DeliveryStatus.DELIVERED) OpsProfitGreen else OpsActionBlue
                            )
                        }
                        Text("Customer: ${o.customerName} (${o.customerPhone})", fontWeight = FontWeight.SemiBold)
                        Text("Location: ${o.deliveryAddress}")
                        if (o.deliveryDirections.isNotBlank()) {
                            Text("Directions: ${o.deliveryDirections}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (o.specialInstructions.isNotBlank()) {
                            Text("Note: ${o.specialInstructions}", style = MaterialTheme.typography.bodyMedium, color = OpsActionBlue)
                        }
                        HorizontalDivider()
                        detail.items.forEach { item ->
                            Text("• ${item.quantity}x ${item.packageName} (${item.addonsSummary})")
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${o.paymentProvider.label} • ${o.paymentStatus.label}", style = MaterialTheme.typography.labelLarge)
                            Text(Formatters.formatTzs(o.totalTzs), style = MonoFinancialSmall, fontWeight = FontWeight.Bold)
                        }

                        if (assign != null && assign.status != DeliveryStatus.DELIVERED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (assign.status == DeliveryStatus.ASSIGNED) {
                                    Button(
                                        onClick = { onUpdateDelivery(o.id, DeliveryStatus.ACCEPTED, false) },
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Text("Accept Delivery")
                                    }
                                }
                                if (assign.status == DeliveryStatus.ASSIGNED || assign.status == DeliveryStatus.ACCEPTED) {
                                    Button(
                                        onClick = { onUpdateDelivery(o.id, DeliveryStatus.IN_TRANSIT, false) },
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Text("Start Delivery")
                                    }
                                }
                            }
                            if (assign.status == DeliveryStatus.IN_TRANSIT) {
                                val needsCashConfirm = o.paymentMethod == PaymentMethodType.CASH_ON_DELIVERY &&
                                    o.paymentStatus != PaymentStatus.COLLECTED_ON_DELIVERY
                                Button(
                                    onClick = { onUpdateDelivery(o.id, DeliveryStatus.DELIVERED, needsCashConfirm) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(
                                        if (needsCashConfirm) "Mark Delivered & Confirm Cash Collected"
                                        else "Mark Delivered"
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

@Composable
fun StaffFinanceAndRecordsScreen(
    showSubmitForm: Boolean,
    stats: StaffStatsSummary?,
    onRecordRevenue: (RevenueSourceType, PaymentMethodType, Long, String) -> Unit,
    onRecordExpense: (ExpenseCategory, Long, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showSubmitForm) {
            item {
                Text("Record Daily Revenue & Expenses", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Entries automatically tag your Staff ID and await Admin verification.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                RecordFinanceCard(
                    isStaffRestricted = true,
                    onRecordRevenue = onRecordRevenue,
                    onRecordExpense = onRecordExpense
                )
            }
        } else {
            item {
                Text("My Submitted Records", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "You can view only your own financial submissions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val revs = stats?.revenues.orEmpty()
        val exps = stats?.expenses.orEmpty()

        if (revs.isEmpty() && exps.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No records submitted yet",
                    subtitle = "Your submitted revenue and expense entries will appear here."
                )
            }
        } else {
            if (revs.isNotEmpty()) {
                item { Text("My Revenue Submissions (${revs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(revs, key = { "srev_${it.id}" }) { r ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${r.sourceType.label} • ${Formatters.formatTzs(r.amountTzs)}", fontWeight = FontWeight.Bold)
                                Text("${r.description} • ${Formatters.formatTimestamp(r.createdAt)}", style = MaterialTheme.typography.bodyMedium)
                            }
                            VerificationBadge(r.verificationStatus)
                        }
                    }
                }
            }
            if (exps.isNotEmpty()) {
                item { Text("My Expense Submissions (${exps.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(exps, key = { "sexp_${it.id}" }) { e ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${e.category.label} • ${Formatters.formatTzs(e.amountTzs)}", fontWeight = FontWeight.Bold)
                                Text("${e.description} • ${Formatters.formatTimestamp(e.createdAt)}", style = MaterialTheme.typography.bodyMedium)
                            }
                            VerificationBadge(e.verificationStatus)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StaffProfileScreen(
    session: ActiveUserSession,
    onChangePassword: (current: String, next: String) -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Staff Profile", style = MaterialTheme.typography.headlineMedium)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(session.user.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Phone: ${session.user.phoneNormalized}", style = MonoFinancialSmall)
                Text("Role: ${session.staffProfile?.staffRole?.label ?: "Staff"}")
                Text("Status: ${session.user.accountStatus.name}", color = OpsProfitGreen, fontWeight = FontWeight.Bold)
            }
        }

        ChangePasswordSection(onUpdatePassword = onChangePassword)

        OutlinedButton(
            onClick = onLogout,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = OpsExpenseRed),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("staff_logout_button")
        ) {
            Text("Log Out")
        }
    }
}
