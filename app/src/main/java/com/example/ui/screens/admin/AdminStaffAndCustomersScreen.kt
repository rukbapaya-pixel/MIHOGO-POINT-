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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountStatus
import com.example.data.local.StaffRole
import com.example.data.local.UserEntity
import com.example.data.repository.StaffMemberSummary
import com.example.domain.util.Formatters
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.OpsActionBlue
import com.example.ui.theme.OpsAmberSoft
import com.example.ui.theme.OpsBlueSoft
import com.example.ui.theme.OpsExpenseRed
import com.example.ui.theme.OpsGreenSoft
import com.example.ui.theme.OpsPendingAmber
import com.example.ui.theme.OpsProfitGreen
import com.example.ui.theme.OpsRedSoft

@Composable
fun AdminStaffAndCustomersScreen(
    staffMembers: List<StaffMemberSummary>,
    customers: List<UserEntity>,
    onUpdateStaffStatus: (staffUserId: Long, status: AccountStatus) -> Unit,
    onUpdateStaffRole: (staffUserId: Long, role: StaffRole) -> Unit
) {
    var statusFilter by remember { mutableStateOf<AccountStatus?>(null) }
    var showCustomersTab by remember { mutableStateOf(false) }

    val filteredStaff = if (statusFilter == null) staffMembers else staffMembers.filter { it.user.accountStatus == statusFilter }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showCustomersTab,
                    onClick = { showCustomersTab = false },
                    label = { Text("Staff (${staffMembers.size})") }
                )
                FilterChip(
                    selected = showCustomersTab,
                    onClick = { showCustomersTab = true },
                    label = { Text("Customers (${customers.size})") }
                )
            }
        }

        if (!showCustomersTab) {
            item {
                Text("Staff Management & Approvals", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Active: ${staffMembers.count { it.user.accountStatus == AccountStatus.ACTIVE }} • Pending: ${staffMembers.count { it.user.accountStatus == AccountStatus.PENDING }} • Suspended: ${staffMembers.count { it.user.accountStatus == AccountStatus.SUSPENDED }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("All") }
                        )
                    }
                    items(listOf(AccountStatus.PENDING, AccountStatus.ACTIVE, AccountStatus.SUSPENDED)) { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.name) }
                        )
                    }
                }
            }

            if (filteredStaff.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Groups,
                        title = "No staff accounts here",
                        subtitle = "Staff who register in Operations Portal appear here for approval."
                    )
                }
            } else {
                items(filteredStaff, key = { it.user.id }) { member ->
                    val u = member.user
                    val p = member.profile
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
                                Column {
                                    Text(u.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${u.phoneNormalized} • ${p.staffRole.label}", style = MaterialTheme.typography.bodyMedium)
                                }
                                StatusBadge(
                                    text = u.accountStatus.name,
                                    containerColor = when (u.accountStatus) {
                                        AccountStatus.ACTIVE -> OpsGreenSoft
                                        AccountStatus.PENDING -> OpsAmberSoft
                                        else -> OpsRedSoft
                                    },
                                    contentColor = when (u.accountStatus) {
                                        AccountStatus.ACTIVE -> OpsProfitGreen
                                        AccountStatus.PENDING -> OpsPendingAmber
                                        else -> OpsExpenseRed
                                    }
                                )
                            }

                            if (p.shiftHandoverNote.isNotBlank()) {
                                Text(
                                    text = "Last Handover: ${p.shiftHandoverNote}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OpsActionBlue
                                )
                            }

                            Text("Role Assignment:", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(StaffRole.entries) { role ->
                                    FilterChip(
                                        selected = p.staffRole == role,
                                        onClick = { onUpdateStaffRole(u.id, role) },
                                        label = { Text(role.label) }
                                    )
                                }
                            }

                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (u.accountStatus) {
                                    AccountStatus.PENDING -> {
                                        Button(
                                            onClick = { onUpdateStaffStatus(u.id, AccountStatus.ACTIVE) },
                                            modifier = Modifier.weight(1f).testTag("approve_staff_${u.phoneNormalized}")
                                        ) {
                                            Text("Approve")
                                        }
                                        OutlinedButton(
                                            onClick = { onUpdateStaffStatus(u.id, AccountStatus.REJECTED) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OpsExpenseRed),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Reject")
                                        }
                                    }
                                    AccountStatus.ACTIVE -> {
                                        OutlinedButton(
                                            onClick = { onUpdateStaffStatus(u.id, AccountStatus.SUSPENDED) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OpsExpenseRed),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Suspend Staff")
                                        }
                                    }
                                    AccountStatus.SUSPENDED, AccountStatus.REJECTED -> {
                                        Button(
                                            onClick = { onUpdateStaffStatus(u.id, AccountStatus.ACTIVE) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Reactivate")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Text("Registered Customers (${customers.size})", style = MaterialTheme.typography.headlineMedium)
            }
            if (customers.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Groups,
                        title = "No customers registered yet",
                        subtitle = "Customers who register in the Order Food portal will appear here."
                    )
                }
            } else {
                items(customers, key = { "cust_${it.id}" }) { c ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(c.fullName, fontWeight = FontWeight.Bold)
                                Text(c.phoneNormalized, style = MaterialTheme.typography.bodyMedium)
                            }
                            StatusBadge(
                                text = "Joined ${Formatters.formatTimestamp(c.createdAt).substringBefore(",")}",
                                containerColor = OpsBlueSoft,
                                contentColor = OpsActionBlue
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
