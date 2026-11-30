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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.AccountStatus
import com.example.data.local.OrderStage
import com.example.data.local.PackageAddonEntity
import com.example.data.local.PackageEntity
import com.example.data.local.PaymentStatus
import com.example.data.local.StaffRole
import com.example.data.repository.OrderWithDetails
import com.example.data.repository.StaffMemberSummary
import com.example.domain.util.Formatters
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoFinancialSmall
import com.example.ui.theme.OpsActionBlue
import com.example.ui.theme.OpsAmberSoft
import com.example.ui.theme.OpsBlueSoft
import com.example.ui.theme.OpsExpenseRed
import com.example.ui.theme.OpsGreenSoft
import com.example.ui.theme.OpsPendingAmber
import com.example.ui.theme.OpsProfitGreen
import com.example.ui.theme.OpsRedSoft

@Composable
fun AdminOrdersScreen(
    orders: List<OrderWithDetails>,
    staffMembers: List<StaffMemberSummary>,
    onAdvanceStage: (orderId: Long, stage: OrderStage) -> Unit,
    onConfirmPayment: (orderId: Long) -> Unit,
    onAssignRider: (orderId: Long, riderId: Long) -> Unit
) {
    val activeRiders = staffMembers.filter {
        it.user.accountStatus == AccountStatus.ACTIVE && it.profile.staffRole == StaffRole.RIDER_DELIVERY
    }
    var stageFilter by remember { mutableStateOf<OrderStage?>(null) }
    var assignDialogOrderId by remember { mutableStateOf<Long?>(null) }

    val filtered = if (stageFilter == null) orders else orders.filter { it.order.orderStatus == stageFilter }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Order & Delivery Control", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Advance kitchen stages, verify payments, and assign riders.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = stageFilter == null,
                        onClick = { stageFilter = null },
                        label = { Text("All (${orders.size})") }
                    )
                }
                items(OrderStage.entries.filter { it != OrderStage.CANCELLED }) { st ->
                    FilterChip(
                        selected = stageFilter == st,
                        onClick = { stageFilter = st },
                        label = { Text(st.title) }
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No orders in this filter",
                    subtitle = "Customer orders appear here in real time."
                )
            }
        } else {
            items(filtered, key = { it.order.id }) { detail ->
                val o = detail.order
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
                                Text(o.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${o.customerName} • ${o.customerPhone}", style = MaterialTheme.typography.bodyMedium)
                            }
                            StatusBadge(
                                text = o.orderStatus.title,
                                containerColor = if (o.orderStatus == OrderStage.DELIVERED) OpsGreenSoft else OpsBlueSoft,
                                contentColor = if (o.orderStatus == OrderStage.DELIVERED) OpsProfitGreen else OpsActionBlue
                            )
                        }
                        Text(
                            text = detail.items.joinToString(", ") { "${it.quantity}x ${it.packageName}" },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Address: ${o.deliveryAddress}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${o.paymentProvider.label} • ${o.paymentStatus.label}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = Formatters.formatTzs(o.totalTzs),
                                style = MonoFinancialSmall,
                                fontWeight = FontWeight.Bold,
                                color = OpsProfitGreen
                            )
                        }
                        detail.deliveryAssignment?.let { assign ->
                            Text(
                                text = "Rider: ${assign.riderName} (${assign.status.label})",
                                style = MaterialTheme.typography.labelLarge,
                                color = OpsActionBlue
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (o.paymentStatus == PaymentStatus.PENDING && o.orderStatus != OrderStage.CANCELLED) {
                                OutlinedButton(
                                    onClick = { onConfirmPayment(o.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Confirm Paid")
                                }
                            }
                            if (o.orderStatus != OrderStage.DELIVERED && o.orderStatus != OrderStage.CANCELLED) {
                                OutlinedButton(
                                    onClick = { assignDialogOrderId = o.id },
                                    modifier = Modifier.weight(1f).testTag("assign_rider_button_${o.orderNumber}")
                                ) {
                                    Icon(Icons.Filled.DeliveryDining, contentDescription = null)
                                    Text(" Rider")
                                }
                            }
                        }

                        // Next stage button
                        val nextStage = when (o.orderStatus) {
                            OrderStage.ORDER_RECEIVED -> OrderStage.PREPARING_FRYING
                            OrderStage.PREPARING_FRYING -> OrderStage.OUT_FOR_DELIVERY
                            OrderStage.OUT_FOR_DELIVERY -> OrderStage.DELIVERED
                            else -> null
                        }
                        if (nextStage != null) {
                            Button(
                                onClick = { onAdvanceStage(o.id, nextStage) },
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text("Advance to: ${nextStage.title}")
                            }
                        }
                    }
                }
            }
        }
    }

    if (assignDialogOrderId != null) {
        AlertDialog(
            onDismissRequest = { assignDialogOrderId = null },
            title = { Text("Assign Active Rider") },
            text = {
                if (activeRiders.isEmpty()) {
                    Text("No active riders approved yet. Approve a Rider in the Staff tab first.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeRiders.forEach { r ->
                            OutlinedButton(
                                onClick = {
                                    onAssignRider(assignDialogOrderId!!, r.user.id)
                                    assignDialogOrderId = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${r.user.fullName} (${r.user.phoneNormalized})")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { assignDialogOrderId = null }) { Text("Close") }
            }
        )
    }
}

@Composable
fun AdminPackagesScreen(
    packages: List<PackageEntity>,
    addons: List<PackageAddonEntity>,
    onSavePackage: (
        existingId: Long?,
        name: String,
        description: String,
        ingredients: String,
        portionSize: String,
        priceTzs: Long,
        imageKey: String,
        isFeatured: Boolean,
        isPopular: Boolean,
        offerBadge: String?,
        isActive: Boolean
    ) -> Unit,
    onToggleActive: (packageId: Long, active: Boolean) -> Unit,
    onDeletePackage: (packageId: Long) -> Unit,
    onSaveAddon: (name: String, priceTzs: Long) -> Unit
) {
    var editingPkg by remember { mutableStateOf<PackageEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showAddonDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("admin_add_package_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Package")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Packages & Live Pricing", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Any price change broadcasts immediately to Customer menus and carts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusBadge("SYNC LIVE", OpsGreenSoft, OpsProfitGreen)
                }
            }

            items(packages, key = { it.id }) { pkg ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pkg.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = Formatters.formatTzs(pkg.priceTzs),
                                    style = MonoFinancialSmall,
                                    color = OpsActionBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = pkg.isActive,
                                    onCheckedChange = { onToggleActive(pkg.id, it) }
                                )
                                IconButton(
                                    onClick = { editingPkg = pkg },
                                    modifier = Modifier.testTag("edit_package_${pkg.name}")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit ${pkg.name}")
                                }
                            }
                        }
                        Text(pkg.description, style = MaterialTheme.typography.bodyMedium)
                        Text("Includes: ${pkg.ingredients} (${pkg.portionSize})", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusBadge(
                                text = if (pkg.isActive) "Active" else "Inactive",
                                containerColor = if (pkg.isActive) OpsGreenSoft else OpsRedSoft,
                                contentColor = if (pkg.isActive) OpsProfitGreen else OpsExpenseRed
                            )
                            TextButton(onClick = { onDeletePackage(pkg.id) }) {
                                Text("Delete", color = OpsExpenseRed)
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Customer Add-ons (${addons.size})", style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(onClick = { showAddonDialog = true }) {
                        Text("+ Add-on")
                    }
                }
            }
            items(addons, key = { "addon_${it.id}" }) { addon ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(addon.name, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (addon.priceTzs == 0L) "Free" else Formatters.formatTzs(addon.priceTzs),
                            style = MonoFinancialSmall
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(64.dp)) }
        }
    }

    if (showCreateDialog || editingPkg != null) {
        PackageEditorDialog(
            initial = editingPkg,
            onDismiss = {
                showCreateDialog = false
                editingPkg = null
            },
            onSave = { name, desc, ing, portion, price, imgKey, featured, popular, badge, active ->
                onSavePackage(editingPkg?.id, name, desc, ing, portion, price, imgKey, featured, popular, badge, active)
                showCreateDialog = false
                editingPkg = null
            }
        )
    }

    if (showAddonDialog) {
        var addonName by remember { mutableStateOf("") }
        var addonPrice by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddonDialog = false },
            title = { Text("Create Package Add-on") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = addonName, onValueChange = { addonName = it }, label = { Text("Add-on Name") })
                    OutlinedTextField(
                        value = addonPrice,
                        onValueChange = { addonPrice = it },
                        label = { Text("Extra Price (TZS)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveAddon(addonName, addonPrice.toLongOrNull() ?: 0L)
                    showAddonDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddonDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PackageEditorDialog(
    initial: PackageEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        desc: String,
        ing: String,
        portion: String,
        price: Long,
        imgKey: String,
        featured: Boolean,
        popular: Boolean,
        badge: String?,
        active: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var ing by remember { mutableStateOf(initial?.ingredients ?: "") }
    var portion by remember { mutableStateOf(initial?.portionSize ?: "Standard portion") }
    var price by remember { mutableStateOf(initial?.priceTzs?.toString() ?: "1500") }
    var badge by remember { mutableStateOf(initial?.offerBadge ?: "") }
    var featured by remember { mutableStateOf(initial?.isFeatured ?: false) }
    var popular by remember { mutableStateOf(initial?.isPopular ?: true) }
    var active by remember { mutableStateOf(initial?.isActive ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Mihogo Package" else "Edit ${initial.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Package Name") }, modifier = Modifier.testTag("pkg_name_input"))
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Price (TZS)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.testTag("pkg_price_input")
                )
                OutlinedTextField(value = ing, onValueChange = { ing = it }, label = { Text("Ingredients") })
                OutlinedTextField(value = portion, onValueChange = { portion = it }, label = { Text("Portion Size") })
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Offer Badge (Optional)") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("Featured")
                    Checkbox(checked = popular, onCheckedChange = { popular = it })
                    Text("Popular")
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("Active")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        desc,
                        ing,
                        portion,
                        price.toLongOrNull() ?: 1000L,
                        initial?.imageKey ?: "pkg_diamond",
                        featured,
                        popular,
                        badge.ifBlank { null },
                        active
                    )
                },
                modifier = Modifier.testTag("save_package_dialog_button")
            ) {
                Text("Save & Sync")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
