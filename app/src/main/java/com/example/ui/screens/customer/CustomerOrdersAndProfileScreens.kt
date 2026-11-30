package com.example.ui.screens.customer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.example.data.local.CustomerAddressEntity
import com.example.data.local.OrderStage
import com.example.data.repository.ActiveUserSession
import com.example.data.repository.OrderWithDetails
import com.example.domain.util.Formatters
import com.example.ui.components.ChangePasswordSection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CustomerAmberSoft
import com.example.ui.theme.CustomerAvocadoGreen
import com.example.ui.theme.CustomerAvocadoSoft
import com.example.ui.theme.CustomerPrimaryOrange

@Composable
fun CustomerOrdersScreen(
    orders: List<OrderWithDetails>,
    onOpenOrderDetail: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("My Orders & Tracking", style = MaterialTheme.typography.headlineMedium)
        }
        if (orders.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No orders yet",
                    subtitle = "Your placed Mihogo Point orders and live delivery tracker will appear here."
                )
            }
        } else {
            items(orders, key = { it.order.id }) { detail ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenOrderDetail(detail.order.id) }
                        .testTag("customer_order_card_${detail.order.orderNumber}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(detail.order.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusBadge(
                                text = detail.order.orderStatus.title,
                                containerColor = if (detail.order.orderStatus == OrderStage.DELIVERED) CustomerAvocadoSoft else CustomerAmberSoft,
                                contentColor = if (detail.order.orderStatus == OrderStage.DELIVERED) CustomerAvocadoGreen else CustomerPrimaryOrange
                            )
                        }
                        Text(
                            text = detail.items.joinToString(", ") { "${it.quantity}x ${it.packageName}" },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = Formatters.formatTimestamp(detail.order.createdAt),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatTzs(detail.order.totalTzs),
                                style = MaterialTheme.typography.titleMedium,
                                color = CustomerPrimaryOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerOrderTrackingScreen(
    detail: OrderWithDetails?,
    onBack: () -> Unit,
    onCancelOrder: (Long) -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(detail?.order?.orderNumber ?: "Order Tracking") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (detail == null) {
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                Text("Order details unavailable.")
            }
        } else {
            val order = detail.order
            val stages = listOf(
                OrderStage.ORDER_RECEIVED,
                OrderStage.PREPARING_FRYING,
                OrderStage.OUT_FOR_DELIVERY,
                OrderStage.DELIVERED
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Live Delivery Tracking", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        if (order.orderStatus == OrderStage.CANCELLED) {
                            StatusBadge(
                                text = "Order Cancelled",
                                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        } else {
                            stages.forEach { stage ->
                                val reached = order.orderStatus.stepIndex >= stage.stepIndex
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = if (reached) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = stage.title,
                                        tint = if (reached) CustomerAvocadoGreen else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${stage.stepIndex}. ${stage.title}",
                                            fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                                            color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = stage.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                detail.deliveryAssignment?.let { assign ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CustomerAvocadoSoft),
                        border = BorderStroke(1.dp, CustomerAvocadoGreen.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.DeliveryDining, contentDescription = null, tint = CustomerAvocadoGreen)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Assigned Rider: ${assign.riderName}", fontWeight = FontWeight.Bold)
                                Text("Status: ${assign.status.label}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Items & Payment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        detail.items.forEach { item ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${item.quantity}x ${item.packageName} (${item.addonsSummary})")
                                Text(Formatters.formatTzs(item.lineTotalTzs), fontWeight = FontWeight.SemiBold)
                            }
                        }
                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Delivery Fee")
                            Text(Formatters.formatTzs(order.deliveryFeeTzs))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total", fontWeight = FontWeight.Bold)
                            Text(Formatters.formatTzs(order.totalTzs), fontWeight = FontWeight.Bold, color = CustomerPrimaryOrange)
                        }
                        Text("Payment: ${order.paymentProvider.label} • ${order.paymentStatus.label}", style = MaterialTheme.typography.bodyMedium)
                        Text("Deliver to: ${order.deliveryAddress}", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                if (detail.history.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Status Updates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            detail.history.forEach { h ->
                                Text(
                                    text = "• ${Formatters.formatShortTime(h.createdAt)} — ${h.note}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                if (order.orderStatus == OrderStage.ORDER_RECEIVED) {
                    OutlinedButton(
                        onClick = { onCancelOrder(order.id) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Cancel Order")
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerProfileScreen(
    session: ActiveUserSession,
    addresses: List<CustomerAddressEntity>,
    onUpdateName: (String) -> Unit,
    onAddAddress: (label: String, line: String, directions: String) -> Unit,
    onSetDefaultAddress: (Long) -> Unit,
    onDeleteAddress: (Long) -> Unit,
    onChangePassword: (current: String, next: String) -> Unit,
    onLogout: () -> Unit
) {
    var editName by remember(session.user.fullName) { mutableStateOf(session.user.fullName) }
    var newLabel by remember { mutableStateOf("Home") }
    var newLine by remember { mutableStateOf("") }
    var newDir by remember { mutableStateOf("") }
    var showHelp by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Customer Profile", style = MaterialTheme.typography.headlineMedium)

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = CustomerPrimaryOrange)
                    Spacer(Modifier.width(8.dp))
                    Text(session.user.phoneNormalized, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onUpdateName(editName) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save Name")
                }
            }
        }

        // Address Manager
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = CustomerAvocadoGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("Delivery Addresses", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                addresses.forEach { addr ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${addr.label}${if (addr.isDefault) " (Default)" else ""}", fontWeight = FontWeight.SemiBold)
                            Text(addr.addressLine, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (!addr.isDefault) {
                            TextButton(onClick = { onSetDefaultAddress(addr.id) }) { Text("Default") }
                        }
                        IconButton(onClick = { onDeleteAddress(addr.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete address")
                        }
                    }
                }
                HorizontalDivider()
                OutlinedTextField(value = newLabel, onValueChange = { newLabel = it }, label = { Text("Label") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = newLine, onValueChange = { newLine = it }, label = { Text("New Address") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = newDir, onValueChange = { newDir = it }, label = { Text("Directions") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = {
                        onAddAddress(newLabel, newLine, newDir)
                        newLine = ""
                        newDir = ""
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Add Address")
                }
            }
        }

        ChangePasswordSection(onUpdatePassword = onChangePassword)

        // Help & Support
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().clickable { showHelp = !showHelp }
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = CustomerPrimaryOrange)
                    Spacer(Modifier.width(8.dp))
                    Text("Help & Customer Support", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Need help with an order? Call or WhatsApp Mihogo Point Support at +255 763 923 783 (Daily 09:00 – 22:00 EAT).",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        OutlinedButton(
            onClick = onLogout,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("customer_logout_button")
        ) {
            Text("Log Out")
        }
    }
}
