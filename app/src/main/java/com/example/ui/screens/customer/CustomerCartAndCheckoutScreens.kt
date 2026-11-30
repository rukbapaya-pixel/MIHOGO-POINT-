package com.example.ui.screens.customer

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.example.data.local.CustomerAddressEntity
import com.example.data.local.MobileMoneyProvider
import com.example.data.local.PaymentMethodType
import com.example.data.repository.CartSummary
import com.example.domain.util.Formatters
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.CustomerAmberSoft
import com.example.ui.theme.CustomerAvocadoGreen
import com.example.ui.theme.CustomerPrimaryOrange

@Composable
fun CustomerCartScreen(
    cartSummary: CartSummary,
    onUpdateQty: (cartItemId: Long, delta: Int) -> Unit,
    onRemoveItem: (cartItemId: Long) -> Unit,
    onAcknowledgePriceChanges: () -> Unit,
    onBrowseMenu: () -> Unit,
    onProceedToCheckout: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Your Cart", style = MaterialTheme.typography.headlineMedium)
        }

        if (cartSummary.hasPriceChanges || cartSummary.hasInactiveItems) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CustomerAmberSoft),
                    border = BorderStroke(1.dp, CustomerPrimaryOrange),
                    modifier = Modifier.fillMaxWidth().testTag("cart_price_changed_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = CustomerPrimaryOrange)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Live Menu Price Sync Alert",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "One or more packages in your cart had a price or availability update from Mihogo Point. Confirm the updated prices below before checkout.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = onAcknowledgePriceChanges,
                            modifier = Modifier.fillMaxWidth().testTag("accept_updated_prices_button")
                        ) {
                            Text("Confirm Updated Cart Prices")
                        }
                    }
                }
            }
        }

        if (cartSummary.items.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ShoppingCart,
                    title = "Your cart is empty",
                    subtitle = "Add crispy mihogo packages from our live menu."
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onBrowseMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Browse Mihogo Packages")
                }
            }
        } else {
            items(cartSummary.items, key = { it.cartItemId }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (item.hasPriceChanged) CustomerPrimaryOrange else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.pkg.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Unit: ${Formatters.formatTzs(item.currentUnitPriceTzs)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CustomerPrimaryOrange
                                )
                                if (item.hasPriceChanged) {
                                    Text(
                                        text = "Was ${Formatters.formatTzs(item.unitPriceAtAddTzs)} when added",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CustomerPrimaryOrange,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            IconButton(onClick = { onRemoveItem(item.cartItemId) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove ${item.pkg.name}")
                            }
                        }

                        Text(
                            text = "Add-ons: ${item.addonsSummary}" +
                                if (item.addonsPriceTzs > 0) " (+${Formatters.formatTzs(item.addonsPriceTzs)})" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (item.specialInstructions.isNotBlank()) {
                            Text(
                                text = "Note: ${item.specialInstructions}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CustomerAvocadoGreen
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onUpdateQty(item.cartItemId, -1) }) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                                }
                                Text("${item.quantity}", style = MaterialTheme.typography.titleMedium)
                                IconButton(onClick = { onUpdateQty(item.cartItemId, 1) }) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase")
                                }
                            }
                            Text(
                                text = Formatters.formatTzs(item.lineTotalTzs),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryRow("Subtotal", Formatters.formatTzs(cartSummary.subtotalTzs))
                        SummaryRow("Delivery Fee", Formatters.formatTzs(cartSummary.deliveryFeeTzs))
                        HorizontalDivider()
                        SummaryRow("Total Payment", Formatters.formatTzs(cartSummary.totalTzs), bold = true)
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onProceedToCheckout,
                            enabled = !cartSummary.hasPriceChanges && !cartSummary.hasInactiveItems,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("proceed_checkout_button")
                        ) {
                            Text("Proceed to Checkout")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    cartSummary: CartSummary,
    addresses: List<CustomerAddressEntity>,
    onBack: () -> Unit,
    onAddAddress: (label: String, address: String, directions: String) -> Unit,
    onAcknowledgePriceChanges: () -> Unit,
    onConfirmOrder: (
        addressLine: String,
        directions: String,
        method: PaymentMethodType,
        provider: MobileMoneyProvider,
        mobileMoneyRef: String,
        orderNote: String
    ) -> Unit
) {
    BackHandler { onBack() }

    val defaultAddress = addresses.firstOrNull { it.isDefault } ?: addresses.firstOrNull()
    var selectedAddressId by remember(addresses) { mutableStateOf(defaultAddress?.id) }
    var customAddress by remember(defaultAddress) { mutableStateOf(defaultAddress?.addressLine ?: "") }
    var customDirections by remember(defaultAddress) { mutableStateOf(defaultAddress?.directions ?: "") }
    var showNewAddressForm by remember { mutableStateOf(addresses.isEmpty()) }
    var newLabel by remember { mutableStateOf("Home") }
    var newAddrLine by remember { mutableStateOf("") }
    var newDirections by remember { mutableStateOf("") }

    var paymentMethod by remember { mutableStateOf(PaymentMethodType.MOBILE_MONEY) }
    var provider by remember { mutableStateOf(MobileMoneyProvider.MPESA) }
    var mobileMoneyRef by remember { mutableStateOf("") }
    var orderNote by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Checkout & Payment") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (cartSummary.hasPriceChanges) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CustomerAmberSoft),
                    border = BorderStroke(1.dp, CustomerPrimaryOrange)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Price changed during checkout! Confirm latest prices before submitting.",
                            fontWeight = FontWeight.Bold
                        )
                        Button(onClick = onAcknowledgePriceChanges) {
                            Text("Sync Latest Prices")
                        }
                    }
                }
            }

            // Delivery Address Section
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = CustomerPrimaryOrange)
                            Spacer(Modifier.width(6.dp))
                            Text("Delivery Address", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { showNewAddressForm = !showNewAddressForm }) {
                            Text(if (showNewAddressForm) "Cancel" else "+ New")
                        }
                    }

                    addresses.forEach { addr ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedAddressId == addr.id,
                                onClick = {
                                    selectedAddressId = addr.id
                                    customAddress = addr.addressLine
                                    customDirections = addr.directions
                                }
                            )
                            Column {
                                Text("${addr.label}: ${addr.addressLine}", fontWeight = FontWeight.SemiBold)
                                if (addr.directions.isNotBlank()) {
                                    Text(addr.directions, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    if (showNewAddressForm) {
                        OutlinedTextField(
                            value = newLabel,
                            onValueChange = { newLabel = it },
                            label = { Text("Label (Home, Office)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newAddrLine,
                            onValueChange = { newAddrLine = it; customAddress = it },
                            label = { Text("Street / Neighborhood") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newDirections,
                            onValueChange = { newDirections = it; customDirections = it },
                            label = { Text("Delivery Directions / Landmark") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onAddAddress(newLabel, newAddrLine, newDirections)
                                showNewAddressForm = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Address")
                        }
                    }
                }
            }

            // Payment Method Selection
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Payments, contentDescription = null, tint = CustomerAvocadoGreen)
                        Spacer(Modifier.width(6.dp))
                        Text("Payment Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = paymentMethod == PaymentMethodType.MOBILE_MONEY,
                            onClick = { paymentMethod = PaymentMethodType.MOBILE_MONEY },
                            label = { Text("Mobile Money") },
                            modifier = Modifier.testTag("pay_mobile_money_chip")
                        )
                        FilterChip(
                            selected = paymentMethod == PaymentMethodType.CASH_ON_DELIVERY,
                            onClick = { paymentMethod = PaymentMethodType.CASH_ON_DELIVERY },
                            label = { Text("Cash on Delivery") },
                            modifier = Modifier.testTag("pay_cod_chip")
                        )
                    }

                    if (paymentMethod == PaymentMethodType.MOBILE_MONEY) {
                        Text("Select Tanzanian Network", style = MaterialTheme.typography.labelLarge)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                MobileMoneyProvider.MPESA,
                                MobileMoneyProvider.AIRTEL_MONEY,
                                MobileMoneyProvider.TIGO_PESA,
                                MobileMoneyProvider.HALOPESA
                            ).forEach { p ->
                                FilterChip(
                                    selected = provider == p,
                                    onClick = { provider = p },
                                    label = { Text(p.label) }
                                )
                            }
                        }
                        Text(
                            text = "Pay ${Formatters.formatTzs(cartSummary.totalTzs)} via ${provider.label} and enter your transaction reference (optional if paying upon confirmation).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = mobileMoneyRef,
                            onValueChange = { mobileMoneyRef = it },
                            label = { Text("Mobile Money Transaction Ref (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("mobile_money_ref_input")
                        )
                    } else {
                        Text(
                            text = "Pay ${Formatters.formatTzs(cartSummary.totalTzs)} in cash to the Mihogo Point rider upon delivery.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = orderNote,
                onValueChange = { orderNote = it },
                label = { Text("Delivery Instructions (e.g. Call on arrival at gate)") },
                modifier = Modifier.fillMaxWidth()
            )

            // Final Summary
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Order Summary (${cartSummary.items.sumOf { it.quantity }} items)", fontWeight = FontWeight.Bold)
                    SummaryRow("Subtotal", Formatters.formatTzs(cartSummary.subtotalTzs))
                    SummaryRow("Delivery Fee", Formatters.formatTzs(cartSummary.deliveryFeeTzs))
                    HorizontalDivider()
                    SummaryRow("Total Due", Formatters.formatTzs(cartSummary.totalTzs), bold = true)
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onConfirmOrder(
                                customAddress,
                                customDirections,
                                paymentMethod,
                                provider,
                                mobileMoneyRef,
                                orderNote
                            )
                        },
                        enabled = !cartSummary.hasPriceChanges && cartSummary.items.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_order_button")
                    ) {
                        Text("Confirm Order • ${Formatters.formatTzs(cartSummary.totalTzs)}")
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = if (bold) CustomerPrimaryOrange else MaterialTheme.colorScheme.onSurface
        )
    }
}
