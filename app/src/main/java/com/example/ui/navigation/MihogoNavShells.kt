package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PackageEntity
import com.example.data.local.StaffRole
import com.example.data.repository.ActiveUserSession
import com.example.data.repository.CustomerRepository
import com.example.data.repository.OperationsRepository
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.admin.AdminFinanceScreen
import com.example.ui.screens.admin.AdminOrdersScreen
import com.example.ui.screens.admin.AdminPackagesScreen
import com.example.ui.screens.admin.AdminSettingsScreen
import com.example.ui.screens.admin.AdminStaffAndCustomersScreen
import com.example.ui.screens.customer.CheckoutScreen
import com.example.ui.screens.customer.CustomerCartScreen
import com.example.ui.screens.customer.CustomerHomeScreen
import com.example.ui.screens.customer.CustomerMenuScreen
import com.example.ui.screens.customer.CustomerOrderTrackingScreen
import com.example.ui.screens.customer.CustomerOrdersScreen
import com.example.ui.screens.customer.CustomerProfileScreen
import com.example.ui.screens.customer.PackageDetailScreen
import com.example.ui.screens.staff.RiderDeliveriesScreen
import com.example.ui.screens.staff.StaffFinanceAndRecordsScreen
import com.example.ui.screens.staff.StaffProfileScreen
import com.example.ui.screens.staff.StaffWorkspaceScreen
import com.example.ui.theme.MihogoCustomerTheme
import com.example.ui.theme.MihogoOperationsTheme
import com.example.ui.viewmodel.CustomerViewModel
import com.example.ui.viewmodel.OperationsViewModel

private enum class CustomerTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    MENU("Menu", Icons.Filled.RestaurantMenu),
    CART("Cart", Icons.Filled.ShoppingCart),
    ORDERS("Orders", Icons.AutoMirrored.Filled.ReceiptLong),
    PROFILE("Profile", Icons.Filled.Person)
}

@Composable
fun CustomerAppShell(
    session: ActiveUserSession,
    customerRepo: CustomerRepository,
    sessionFeedback: String?,
    onClearSessionFeedback: () -> Unit,
    onUpdateName: (String) -> Unit,
    onChangePassword: (String, String) -> Unit,
    onLogout: () -> Unit
) {
    val vm: CustomerViewModel = viewModel(
        key = "customer_${session.user.id}",
        factory = CustomerViewModel.Factory(session.user.id, customerRepo)
    )
    val packages by vm.activePackages.collectAsStateWithLifecycle()
    val addons by vm.activeAddons.collectAsStateWithLifecycle()
    val cartSummary by vm.cartSummary.collectAsStateWithLifecycle()
    val addresses by vm.addresses.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val specialOffer by vm.specialOfferBanner.collectAsStateWithLifecycle()
    val livePriceAlert by vm.livePriceAlert.collectAsStateWithLifecycle()
    val vmMessage by vm.message.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(CustomerTab.HOME) }
    var selectedPackage by remember { mutableStateOf<PackageEntity?>(null) }
    var showCheckout by remember { mutableStateOf(false) }
    var trackingOrderId by remember { mutableStateOf<Long?>(null) }

    MihogoCustomerTheme {
        val snackbarHostState = remember { SnackbarHostState() }
        val activeToast = vmMessage ?: sessionFeedback
        LaunchedEffect(activeToast) {
            if (activeToast != null) {
                snackbarHostState.showSnackbar(activeToast)
                vm.clearMessage()
                onClearSessionFeedback()
            }
        }

        when {
            selectedPackage != null -> {
                val livePkg = packages.firstOrNull { it.id == selectedPackage!!.id } ?: selectedPackage!!
                PackageDetailScreen(
                    pkg = livePkg,
                    availableAddons = addons,
                    onBack = { selectedPackage = null },
                    onAddToCart = { qty, chosenAddons, instructions ->
                        vm.addToCart(livePkg, qty, chosenAddons, instructions) {
                            selectedPackage = null
                        }
                    }
                )
            }

            showCheckout -> {
                CheckoutScreen(
                    cartSummary = cartSummary,
                    addresses = addresses,
                    onBack = { showCheckout = false },
                    onAddAddress = { lbl, line, dir -> vm.addAddress(lbl, line, dir, true) },
                    onAcknowledgePriceChanges = { vm.acceptCartPriceChanges() },
                    onConfirmOrder = { addrLine, dir, method, provider, ref, note ->
                        vm.placeOrder(addrLine, dir, method, provider, ref, note) { newOrderId ->
                            showCheckout = false
                            currentTab = CustomerTab.ORDERS
                            trackingOrderId = newOrderId
                        }
                    }
                )
            }

            trackingOrderId != null -> {
                val trackedOrder by vm.observeOrderDetail(trackingOrderId!!)
                    .collectAsStateWithLifecycle(initialValue = null)
                CustomerOrderTrackingScreen(
                    detail = trackedOrder,
                    onBack = { trackingOrderId = null },
                    onCancelOrder = { vm.cancelOrder(it) }
                )
            }

            else -> {
                val cartCount = cartSummary.items.sumOf { it.quantity }
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar {
                                    CustomerTab.entries.forEach { tab ->
                                        NavigationBarItem(
                                            selected = currentTab == tab,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                if (tab == CustomerTab.CART && cartCount > 0) {
                                                    BadgedBox(badge = { Badge { Text(cartCount.toString()) } }) {
                                                        Icon(tab.icon, contentDescription = tab.label)
                                                    }
                                                } else {
                                                    Icon(tab.icon, contentDescription = tab.label)
                                                }
                                            },
                                            label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier.testTag("customer_nav_${tab.name}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { padding ->
                        Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                            if (useRail) {
                                NavigationRail(modifier = Modifier.statusBarsPadding()) {
                                    CustomerTab.entries.forEach { tab ->
                                        NavigationRailItem(
                                            selected = currentTab == tab,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                if (tab == CustomerTab.CART && cartCount > 0) {
                                                    BadgedBox(badge = { Badge { Text(cartCount.toString()) } }) {
                                                        Icon(tab.icon, contentDescription = tab.label)
                                                    }
                                                } else {
                                                    Icon(tab.icon, contentDescription = tab.label)
                                                }
                                            },
                                            label = { Text(tab.label) }
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                                    when (currentTab) {
                                        CustomerTab.HOME -> CustomerHomeScreen(
                                            session = session,
                                            packages = packages,
                                            cartSummary = cartSummary,
                                            specialOfferBanner = specialOffer,
                                            livePriceAlert = livePriceAlert,
                                            onDismissPriceAlert = { vm.dismissPriceAlert() },
                                            onOpenMenu = { currentTab = CustomerTab.MENU },
                                            onOpenCart = { currentTab = CustomerTab.CART },
                                            onOpenPackage = { selectedPackage = it },
                                            onQuickAdd = { vm.addToCart(it, 1, emptyList(), "") }
                                        )
                                        CustomerTab.MENU -> CustomerMenuScreen(
                                            packages = packages,
                                            onOpenPackage = { selectedPackage = it },
                                            onQuickAdd = { vm.addToCart(it, 1, emptyList(), "") }
                                        )
                                        CustomerTab.CART -> CustomerCartScreen(
                                            cartSummary = cartSummary,
                                            onUpdateQty = { id, d -> vm.updateQuantity(id, d) },
                                            onRemoveItem = { vm.removeCartItem(it) },
                                            onAcknowledgePriceChanges = { vm.acceptCartPriceChanges() },
                                            onBrowseMenu = { currentTab = CustomerTab.MENU },
                                            onProceedToCheckout = { showCheckout = true }
                                        )
                                        CustomerTab.ORDERS -> CustomerOrdersScreen(
                                            orders = orders,
                                            onOpenOrderDetail = { trackingOrderId = it }
                                        )
                                        CustomerTab.PROFILE -> CustomerProfileScreen(
                                            session = session,
                                            addresses = addresses,
                                            onUpdateName = onUpdateName,
                                            onAddAddress = { l, line, dir -> vm.addAddress(l, line, dir, false) },
                                            onSetDefaultAddress = { vm.setDefaultAddress(it) },
                                            onDeleteAddress = { vm.deleteAddress(it) },
                                            onChangePassword = onChangePassword,
                                            onLogout = onLogout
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
}

private enum class AdminTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Dash", Icons.Filled.Dashboard),
    ORDERS("Orders", Icons.AutoMirrored.Filled.ReceiptLong),
    PACKAGES("Packages", Icons.Filled.Inventory2),
    STAFF("Staff", Icons.Filled.Groups),
    FINANCE("Finance", Icons.Filled.AccountBalance),
    SETTINGS("Settings", Icons.Filled.Settings)
}

@Composable
fun AdminAppShell(
    session: ActiveUserSession,
    opsRepo: OperationsRepository,
    customerRepo: CustomerRepository,
    sessionFeedback: String?,
    onClearSessionFeedback: () -> Unit,
    onChangePassword: (String, String) -> Unit,
    onLogout: () -> Unit
) {
    val vm: OperationsViewModel = viewModel(
        key = "admin_${session.user.id}",
        factory = OperationsViewModel.Factory(
            actorId = session.user.id,
            isAdmin = true,
            isRider = false,
            opsRepo = opsRepo,
            customerRepo = customerRepo
        )
    )
    val kpis by vm.kpis.collectAsStateWithLifecycle()
    val historical by vm.historicalDays.collectAsStateWithLifecycle()
    val packages by vm.allPackages.collectAsStateWithLifecycle()
    val addons by vm.allAddons.collectAsStateWithLifecycle()
    val staffMembers by vm.staffMembers.collectAsStateWithLifecycle()
    val customers by vm.allCustomers.collectAsStateWithLifecycle()
    val orders by vm.adminOrders.collectAsStateWithLifecycle()
    val revenues by vm.allRevenues.collectAsStateWithLifecycle()
    val expenses by vm.allExpenses.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val deliveryFee by vm.deliveryFeeTzs.collectAsStateWithLifecycle()
    val offerBanner by vm.specialOfferBanner.collectAsStateWithLifecycle()
    val vmMessage by vm.message.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AdminTab.DASHBOARD) }

    MihogoOperationsTheme {
        val snackbarHostState = remember { SnackbarHostState() }
        val activeToast = vmMessage ?: sessionFeedback
        LaunchedEffect(activeToast) {
            if (activeToast != null) {
                snackbarHostState.showSnackbar(activeToast)
                vm.clearMessage()
                onClearSessionFeedback()
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            AdminTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("admin_nav_${tab.name}")
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                    if (useRail) {
                        NavigationRail(modifier = Modifier.statusBarsPadding()) {
                            AdminTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        Box(modifier = Modifier.widthIn(max = 880.dp).fillMaxSize()) {
                            when (currentTab) {
                                AdminTab.DASHBOARD -> AdminDashboardScreen(
                                    adminName = session.user.fullName,
                                    kpis = kpis,
                                    historicalDays = historical,
                                    onGoToOrders = { currentTab = AdminTab.ORDERS },
                                    onGoToStaff = { currentTab = AdminTab.STAFF },
                                    onGoToFinance = { currentTab = AdminTab.FINANCE },
                                    onGoToPackages = { currentTab = AdminTab.PACKAGES }
                                )
                                AdminTab.ORDERS -> AdminOrdersScreen(
                                    orders = orders,
                                    staffMembers = staffMembers,
                                    onAdvanceStage = { id, stage -> vm.advanceOrderStage(id, stage) },
                                    onConfirmPayment = { vm.confirmOrderPayment(it) },
                                    onAssignRider = { orderId, riderId -> vm.assignRider(orderId, riderId) }
                                )
                                AdminTab.PACKAGES -> AdminPackagesScreen(
                                    packages = packages,
                                    addons = addons,
                                    onSavePackage = { id, name, desc, ing, portion, price, img, feat, pop, badge, active ->
                                        vm.savePackage(id, name, desc, ing, portion, price, img, feat, pop, badge, active)
                                    },
                                    onToggleActive = { id, active -> vm.togglePackageActive(id, active) },
                                    onDeletePackage = { vm.deletePackage(it) },
                                    onSaveAddon = { n, p -> vm.saveAddon(n, p) }
                                )
                                AdminTab.STAFF -> AdminStaffAndCustomersScreen(
                                    staffMembers = staffMembers,
                                    customers = customers,
                                    onUpdateStaffStatus = { id, st -> vm.updateStaffStatus(id, st) },
                                    onUpdateStaffRole = { id, r -> vm.updateStaffRole(id, r) }
                                )
                                AdminTab.FINANCE -> AdminFinanceScreen(
                                    kpis = kpis,
                                    historicalDays = historical,
                                    revenues = revenues,
                                    expenses = expenses,
                                    onVerifyRevenue = { id, st -> vm.verifyRevenue(id, st) },
                                    onVerifyExpense = { id, st -> vm.verifyExpense(id, st) },
                                    onRecordRevenue = { src, pm, amt, desc -> vm.submitRevenue(src, pm, amt, desc) },
                                    onRecordExpense = { cat, amt, desc -> vm.submitExpense(cat, amt, desc) }
                                )
                                AdminTab.SETTINGS -> AdminSettingsScreen(
                                    session = session,
                                    deliveryFeeTzs = deliveryFee,
                                    specialOfferBanner = offerBanner,
                                    auditLogs = auditLogs,
                                    onUpdateDeliveryFee = { vm.updateDeliveryFee(it) },
                                    onUpdateOffer = { vm.updateSpecialOffer(it) },
                                    onChangePassword = onChangePassword,
                                    onLogout = onLogout
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class StaffTab(val label: String, val icon: ImageVector) {
    PRIMARY("Workspace", Icons.Filled.Work),
    DELIVERIES("Deliveries", Icons.Filled.DeliveryDining),
    FINANCE("Submit", Icons.Filled.AccountBalance),
    RECORDS("My Records", Icons.AutoMirrored.Filled.ReceiptLong),
    PROFILE("Profile", Icons.Filled.Person)
}

@Composable
fun StaffAppShell(
    session: ActiveUserSession,
    opsRepo: OperationsRepository,
    customerRepo: CustomerRepository,
    sessionFeedback: String?,
    onClearSessionFeedback: () -> Unit,
    onChangePassword: (String, String) -> Unit,
    onLogout: () -> Unit
) {
    val isRider = session.staffProfile?.staffRole == StaffRole.RIDER_DELIVERY
    val vm: OperationsViewModel = viewModel(
        key = "staff_${session.user.id}",
        factory = OperationsViewModel.Factory(
            actorId = session.user.id,
            isAdmin = false,
            isRider = isRider,
            opsRepo = opsRepo,
            customerRepo = customerRepo
        )
    )
    val riderDeliveries by vm.riderDeliveries.collectAsStateWithLifecycle()
    val ownStats by vm.staffOwnStats.collectAsStateWithLifecycle()
    val vmMessage by vm.message.collectAsStateWithLifecycle()

    val tabs = remember(isRider) {
        if (isRider) {
            listOf(StaffTab.DELIVERIES, StaffTab.PRIMARY, StaffTab.FINANCE, StaffTab.PROFILE)
        } else {
            listOf(StaffTab.PRIMARY, StaffTab.FINANCE, StaffTab.RECORDS, StaffTab.PROFILE)
        }
    }
    var currentTab by remember(isRider) { mutableStateOf(tabs.first()) }

    MihogoOperationsTheme {
        val snackbarHostState = remember { SnackbarHostState() }
        val activeToast = vmMessage ?: sessionFeedback
        LaunchedEffect(activeToast) {
            if (activeToast != null) {
                snackbarHostState.showSnackbar(activeToast)
                vm.clearMessage()
                onClearSessionFeedback()
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("staff_nav_${tab.name}")
                        )
                    }
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                    when (currentTab) {
                        StaffTab.PRIMARY -> StaffWorkspaceScreen(
                            session = session,
                            stats = ownStats,
                            onSubmitHandover = { vm.submitShiftHandover(it) }
                        )
                        StaffTab.DELIVERIES -> RiderDeliveriesScreen(
                            deliveries = riderDeliveries,
                            onUpdateDelivery = { orderId, action, cashConfirmed ->
                                vm.riderUpdateDelivery(orderId, action, cashConfirmed)
                            }
                        )
                        StaffTab.FINANCE -> StaffFinanceAndRecordsScreen(
                            showSubmitForm = true,
                            stats = ownStats,
                            onRecordRevenue = { src, pm, amt, desc -> vm.submitRevenue(src, pm, amt, desc) },
                            onRecordExpense = { cat, amt, desc -> vm.submitExpense(cat, amt, desc) }
                        )
                        StaffTab.RECORDS -> StaffFinanceAndRecordsScreen(
                            showSubmitForm = false,
                            stats = ownStats,
                            onRecordRevenue = { _, _, _, _ -> },
                            onRecordExpense = { _, _, _ -> }
                        )
                        StaffTab.PROFILE -> StaffProfileScreen(
                            session = session,
                            onChangePassword = onChangePassword,
                            onLogout = onLogout
                        )
                    }
                }
            }
        }
    }
}
