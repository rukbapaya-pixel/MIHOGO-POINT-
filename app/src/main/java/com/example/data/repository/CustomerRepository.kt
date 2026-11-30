package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.CartItemEntity
import com.example.data.local.CustomerAddressEntity
import com.example.data.local.MihogoDatabase
import com.example.data.local.MobileMoneyProvider
import com.example.data.local.OrderEntity
import com.example.data.local.OrderItemEntity
import com.example.data.local.OrderStage
import com.example.data.local.OrderStatusHistoryEntity
import com.example.data.local.PackageAddonEntity
import com.example.data.local.PackageEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethodType
import com.example.data.local.PaymentStatus
import com.example.data.local.UserRole
import com.example.domain.security.RoleGuard
import com.example.domain.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import java.util.UUID

class CustomerRepository(
    private val db: MihogoDatabase
) {
    private val userDao = db.userDao()
    private val packageDao = db.packageDao()
    private val cartDao = db.cartDao()
    private val orderDao = db.orderDao()
    private val addressDao = db.customerAddressDao()
    private val settingsDao = db.auditAndSettingsDao()

    private val _priceSyncEvents = MutableSharedFlow<PriceSyncBanner>(extraBufferCapacity = 16)
    val priceSyncEvents: SharedFlow<PriceSyncBanner> = _priceSyncEvents.asSharedFlow()

    val activePackagesFlow: Flow<List<PackageEntity>> = packageDao.observeActivePackages()
    val allPackagesFlow: Flow<List<PackageEntity>> = packageDao.observeAllPackages()
    val activeAddonsFlow: Flow<List<PackageAddonEntity>> = packageDao.observeActiveAddons()

    val deliveryFeeTzsFlow: Flow<Long> = combine(
        settingsDao.observeAllSettings()
    ) { arr ->
        arr.firstOrNull()
            ?.firstOrNull { it.settingKey == MihogoDatabase.SETTING_DELIVERY_FEE_TZS }
            ?.settingValue
            ?.toLongOrNull() ?: 1500L
    }

    val specialOfferBannerFlow: Flow<String> = combine(
        settingsDao.observeAllSettings()
    ) { arr ->
        arr.firstOrNull()
            ?.firstOrNull { it.settingKey == MihogoDatabase.SETTING_SPECIAL_OFFER }
            ?.settingValue ?: ""
    }

    fun observeCartSummary(customerId: Long): Flow<CartSummary> {
        return combine(
            cartDao.observeCart(customerId),
            packageDao.observeAllPackages(),
            deliveryFeeTzsFlow
        ) { cartItems, packages, deliveryFee ->
            val pkgMap = packages.associateBy { it.id }
            val details = cartItems.mapNotNull { item ->
                val pkg = pkgMap[item.packageId] ?: return@mapNotNull null
                val addonIds = item.selectedAddonIdsCsv
                    .split(",")
                    .mapNotNull { it.trim().toLongOrNull() }
                CartItemDetail(
                    cartItemId = item.id,
                    pkg = pkg,
                    quantity = item.quantity,
                    selectedAddonIds = addonIds,
                    addonsSummary = item.addonsSummary,
                    addonsPriceTzs = item.addonsPriceTzs,
                    specialInstructions = item.specialInstructions,
                    unitPriceAtAddTzs = item.unitPriceAtAddTzs
                )
            }
            val subtotal = details.sumOf { it.lineTotalTzs }
            CartSummary(
                items = details,
                subtotalTzs = subtotal,
                deliveryFeeTzs = if (details.isEmpty()) 0L else deliveryFee,
                totalTzs = if (details.isEmpty()) 0L else subtotal + deliveryFee,
                hasPriceChanges = details.any { it.hasPriceChanged },
                hasInactiveItems = details.any { !it.pkg.isActive }
            )
        }
    }

    fun observeCustomerAddresses(customerId: Long): Flow<List<CustomerAddressEntity>> =
        addressDao.observeAddresses(customerId)

    fun observeCustomerOrders(customerId: Long): Flow<List<OrderWithDetails>> {
        return combine(
            orderDao.observeCustomerOrders(customerId),
            orderDao.observeAllOrderItems(),
            orderDao.observeAllDeliveryAssignments(),
            orderDao.observeAllPayments()
        ) { orders, items, assignments, payments ->
            val itemsByOrder = items.groupBy { it.orderId }
            val assignByOrder = assignments.associateBy { it.orderId }
            val payByOrder = payments.associateBy { it.orderId }
            orders.map { order ->
                OrderWithDetails(
                    order = order,
                    items = itemsByOrder[order.id].orEmpty(),
                    history = emptyList(),
                    deliveryAssignment = assignByOrder[order.id],
                    payment = payByOrder[order.id]
                )
            }
        }
    }

    fun observeOrderDetail(customerId: Long, orderId: Long): Flow<OrderWithDetails?> {
        return combine(
            orderDao.observeOrderById(orderId),
            orderDao.observeOrderItems(orderId),
            orderDao.observeStatusHistory(orderId),
            orderDao.observeAllDeliveryAssignments(),
            orderDao.observeAllPayments()
        ) { order, items, history, assignments, payments ->
            if (order == null) return@combine null
            if (order.customerId != customerId) return@combine null
            OrderWithDetails(
                order = order,
                items = items,
                history = history,
                deliveryAssignment = assignments.firstOrNull { it.orderId == orderId },
                payment = payments.firstOrNull { it.orderId == orderId }
            )
        }
    }

    suspend fun emitPriceSyncBanner(banner: PriceSyncBanner) {
        _priceSyncEvents.tryEmit(banner)
    }

    suspend fun addToCart(
        customerId: Long,
        packageId: Long,
        quantity: Int,
        selectedAddons: List<PackageAddonEntity>,
        specialInstructions: String
    ): Result<Unit> {
        RoleGuard.requireRole(userDao.getById(customerId), UserRole.CUSTOMER)
        if (quantity < 1) return Result.failure(IllegalArgumentException("Quantity must be at least 1"))
        val pkg = packageDao.getById(packageId)
            ?: return Result.failure(IllegalArgumentException("Package not found"))
        if (!pkg.isActive) {
            return Result.failure(IllegalStateException("${pkg.name} is currently unavailable"))
        }

        val addonsPrice = selectedAddons.sumOf { it.priceTzs }
        val addonsCsv = selectedAddons.map { it.id }.sorted().joinToString(",")
        val addonsSummary = if (selectedAddons.isEmpty()) "No add-ons" else selectedAddons.joinToString(", ") { it.name }

        cartDao.insert(
            CartItemEntity(
                customerId = customerId,
                packageId = pkg.id,
                quantity = quantity,
                selectedAddonIdsCsv = addonsCsv,
                addonsSummary = addonsSummary,
                addonsPriceTzs = addonsPrice,
                specialInstructions = specialInstructions.trim(),
                unitPriceAtAddTzs = pkg.priceTzs
            )
        )
        return Result.success(Unit)
    }

    suspend fun updateCartQuantity(customerId: Long, cartItemId: Long, delta: Int) {
        RoleGuard.requireRole(userDao.getById(customerId), UserRole.CUSTOMER)
        val items = cartDao.getCartOnce(customerId)
        val item = items.firstOrNull { it.id == cartItemId } ?: return
        val nextQty = item.quantity + delta
        if (nextQty <= 0) {
            cartDao.deleteItem(cartItemId, customerId)
        } else {
            val latestPkg = packageDao.getById(item.packageId)
            cartDao.update(
                item.copy(
                    quantity = nextQty,
                    unitPriceAtAddTzs = latestPkg?.priceTzs ?: item.unitPriceAtAddTzs,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun removeCartItem(customerId: Long, cartItemId: Long) {
        RoleGuard.requireRole(userDao.getById(customerId), UserRole.CUSTOMER)
        cartDao.deleteItem(cartItemId, customerId)
    }

    suspend fun acknowledgeCartPriceUpdates(customerId: Long) {
        RoleGuard.requireRole(userDao.getById(customerId), UserRole.CUSTOMER)
        val items = cartDao.getCartOnce(customerId)
        for (item in items) {
            val pkg = packageDao.getById(item.packageId)
            if (pkg == null || !pkg.isActive) {
                cartDao.deleteItem(item.id, customerId)
            } else if (item.unitPriceAtAddTzs != pkg.priceTzs) {
                cartDao.update(
                    item.copy(
                        unitPriceAtAddTzs = pkg.priceTzs,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun addCustomerAddress(
        customerId: Long,
        label: String,
        addressLine: String,
        directions: String,
        setAsDefault: Boolean
    ): Result<Unit> {
        RoleGuard.requireRole(userDao.getById(customerId), UserRole.CUSTOMER)
        if (addressLine.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Enter a valid street / area address"))
        }
        db.withTransaction {
            if (setAsDefault) {
                addressDao.clearDefault(customerId)
            }
            addressDao.insert(
                CustomerAddressEntity(
                    customerId = customerId,
                    label = label.trim().ifEmpty { "Saved Address" },
                    addressLine = addressLine.trim(),
                    directions = directions.trim(),
                    isDefault = setAsDefault
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun setDefaultAddress(customerId: Long, addressId: Long) {
        RoleGuard.requireRole(userDao.getById(customerId), UserRole.CUSTOMER)
        db.withTransaction {
            addressDao.clearDefault(customerId)
            addressDao.setDefault(addressId, customerId)
        }
    }

    suspend fun deleteAddress(customerId: Long, addressId: Long) {
        RoleGuard.requireRole(userDao.getById(customerId), UserRole.CUSTOMER)
        addressDao.delete(addressId, customerId)
    }

    /**
     * Places an order atomically inside a DB transaction.
     * Validates that every package is active and matches the latest approved backend price.
     */
    suspend fun placeOrder(
        customerId: Long,
        addressLine: String,
        directions: String,
        paymentMethod: PaymentMethodType,
        paymentProvider: MobileMoneyProvider,
        mobileMoneyReference: String,
        orderNote: String
    ): Result<Long> {
        return try {
            val customer = RoleGuard.requireRole(userDao.getById(customerId), UserRole.CUSTOMER)
            if (addressLine.trim().length < 4) {
                return Result.failure(IllegalArgumentException("Please select or enter a delivery address"))
            }
            val effectiveProvider = if (paymentMethod == PaymentMethodType.CASH_ON_DELIVERY) {
                MobileMoneyProvider.CASH
            } else {
                if (paymentProvider == MobileMoneyProvider.CASH) MobileMoneyProvider.MPESA else paymentProvider
            }

            // Pre-check for live price changes so cart updates persist even when checkout is blocked
            val preCartItems = cartDao.getCartOnce(customerId)
            if (preCartItems.isEmpty()) {
                return Result.failure(IllegalStateException("Your cart is empty"))
            }
            var syncedPriceMsg: String? = null
            for (ci in preCartItems) {
                val pkg = packageDao.getById(ci.packageId)
                    ?: return Result.failure(IllegalStateException("One of your packages is no longer available"))
                if (!pkg.isActive) {
                    return Result.failure(IllegalStateException("${pkg.name} was deactivated by Mihogo Point. Please remove it from your cart."))
                }
                if (ci.unitPriceAtAddTzs != pkg.priceTzs) {
                    cartDao.update(ci.copy(unitPriceAtAddTzs = pkg.priceTzs, updatedAt = System.currentTimeMillis()))
                    syncedPriceMsg = "Price updated for ${pkg.name}: now ${Formatters.formatTzs(pkg.priceTzs)}. Review your updated cart and confirm again."
                }
            }
            if (syncedPriceMsg != null) {
                return Result.failure(IllegalStateException(syncedPriceMsg))
            }

            val orderId = db.withTransaction {
                val cartItems = cartDao.getCartOnce(customerId)
                if (cartItems.isEmpty()) {
                    throw IllegalStateException("Your cart is empty")
                }

                val orderItemsToInsert = mutableListOf<OrderItemEntity>()
                var subtotal = 0L

                for (cartItem in cartItems) {
                    val pkg = packageDao.getById(cartItem.packageId)
                        ?: throw IllegalStateException("One of your packages is no longer available")
                    if (!pkg.isActive) {
                        throw IllegalStateException("${pkg.name} was deactivated by Mihogo Point. Please remove it from your cart.")
                    }
                    if (cartItem.unitPriceAtAddTzs != pkg.priceTzs) {
                        throw IllegalStateException(
                            "Price updated for ${pkg.name}: now ${Formatters.formatTzs(pkg.priceTzs)}. Review your updated cart and confirm again."
                        )
                    }

                    val lineTotal = (pkg.priceTzs + cartItem.addonsPriceTzs) * cartItem.quantity
                    subtotal += lineTotal
                    orderItemsToInsert += OrderItemEntity(
                        orderId = 0L,
                        packageId = pkg.id,
                        packageName = pkg.name,
                        unitPriceTzs = pkg.priceTzs,
                        quantity = cartItem.quantity,
                        addonsSummary = cartItem.addonsSummary,
                        addonsPriceTzs = cartItem.addonsPriceTzs,
                        lineTotalTzs = lineTotal
                    )
                }

                val deliveryFee = settingsDao.getSetting(MihogoDatabase.SETTING_DELIVERY_FEE_TZS)
                    ?.toLongOrNull() ?: 1500L
                val total = subtotal + deliveryFee
                val orderNum = "MHG-${(System.currentTimeMillis() % 100000).toString().padStart(5, '0')}"

                val newOrderId = orderDao.insertOrder(
                    OrderEntity(
                        orderNumber = orderNum,
                        customerId = customer.id,
                        customerName = customer.fullName,
                        customerPhone = customer.phoneNormalized,
                        deliveryAddress = addressLine.trim(),
                        deliveryDirections = directions.trim(),
                        subtotalTzs = subtotal,
                        deliveryFeeTzs = deliveryFee,
                        totalTzs = total,
                        paymentMethod = paymentMethod,
                        paymentProvider = effectiveProvider,
                        paymentStatus = PaymentStatus.PENDING,
                        orderStatus = OrderStage.ORDER_RECEIVED,
                        specialInstructions = orderNote.trim(),
                        businessDate = Formatters.todayIsoDate()
                    )
                )

                orderDao.insertOrderItems(orderItemsToInsert.map { it.copy(orderId = newOrderId) })

                val ref = mobileMoneyReference.trim().ifEmpty {
                    "${effectiveProvider.name}-${UUID.randomUUID().toString().take(8).uppercase()}"
                }
                orderDao.insertPayment(
                    PaymentEntity(
                        orderId = newOrderId,
                        amountTzs = total,
                        paymentMethod = paymentMethod,
                        provider = effectiveProvider,
                        transactionReference = ref,
                        status = PaymentStatus.PENDING
                    )
                )

                orderDao.insertStatusHistory(
                    OrderStatusHistoryEntity(
                        orderId = newOrderId,
                        status = OrderStage.ORDER_RECEIVED,
                        note = if (paymentMethod == PaymentMethodType.MOBILE_MONEY) {
                            "Order submitted via ${effectiveProvider.label} (Ref: $ref). Awaiting payment verification."
                        } else {
                            "Order submitted with Cash on Delivery."
                        },
                        changedByUserId = customer.id
                    )
                )

                cartDao.clearCart(customer.id)
                newOrderId
            }
            Result.success(orderId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(customerId: Long, orderId: Long): Result<Unit> = runCatching {
        val customer = RoleGuard.requireRole(userDao.getById(customerId), UserRole.CUSTOMER)
        val order = orderDao.getOrderById(orderId)
            ?: throw IllegalArgumentException("Order not found")
        RoleGuard.requireOwnershipOrAdmin(customer, order.customerId)
        if (order.orderStatus != OrderStage.ORDER_RECEIVED) {
            throw IllegalStateException("Only newly received orders can be cancelled")
        }
        db.withTransaction {
            orderDao.updateOrder(
                order.copy(
                    orderStatus = OrderStage.CANCELLED,
                    updatedAt = System.currentTimeMillis()
                )
            )
            orderDao.insertStatusHistory(
                OrderStatusHistoryEntity(
                    orderId = order.id,
                    status = OrderStage.CANCELLED,
                    note = "Cancelled by customer",
                    changedByUserId = customer.id
                )
            )
        }
    }
}
