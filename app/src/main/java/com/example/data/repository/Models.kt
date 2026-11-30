package com.example.data.repository

import com.example.data.local.AccountStatus
import com.example.data.local.CustomerAddressEntity
import com.example.data.local.DailyExpenseEntity
import com.example.data.local.DailyRevenueEntity
import com.example.data.local.DeliveryAssignmentEntity
import com.example.data.local.ExpenseCategory
import com.example.data.local.OrderEntity
import com.example.data.local.OrderItemEntity
import com.example.data.local.OrderStatusHistoryEntity
import com.example.data.local.PackageAddonEntity
import com.example.data.local.PackageEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethodType
import com.example.data.local.StaffProfileEntity
import com.example.data.local.StaffRole
import com.example.data.local.UserEntity

data class ActiveUserSession(
    val user: UserEntity,
    val staffProfile: StaffProfileEntity? = null
)

data class CartItemDetail(
    val cartItemId: Long,
    val pkg: PackageEntity,
    val quantity: Int,
    val selectedAddonIds: List<Long>,
    val addonsSummary: String,
    val addonsPriceTzs: Long,
    val specialInstructions: String,
    val unitPriceAtAddTzs: Long
) {
    val currentUnitPriceTzs: Long get() = pkg.priceTzs
    val hasPriceChanged: Boolean get() = pkg.priceTzs != unitPriceAtAddTzs
    val priceDeltaTzs: Long get() = pkg.priceTzs - unitPriceAtAddTzs
    val lineTotalTzs: Long get() = (pkg.priceTzs + addonsPriceTzs) * quantity
}

data class CartSummary(
    val items: List<CartItemDetail> = emptyList(),
    val subtotalTzs: Long = 0L,
    val deliveryFeeTzs: Long = 1500L,
    val totalTzs: Long = 0L,
    val hasPriceChanges: Boolean = false,
    val hasInactiveItems: Boolean = false
)

data class OrderWithDetails(
    val order: OrderEntity,
    val items: List<OrderItemEntity>,
    val history: List<OrderStatusHistoryEntity>,
    val deliveryAssignment: DeliveryAssignmentEntity?,
    val payment: PaymentEntity?
)

data class StaffMemberSummary(
    val user: UserEntity,
    val profile: StaffProfileEntity
)

data class PriceSyncBanner(
    val packageName: String,
    val oldPriceTzs: Long?,
    val newPriceTzs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

data class AdminKpiSnapshot(
    val businessDate: String,
    val totalDailyRevenueTzs: Long,
    val orderBasedRevenueTzs: Long,
    val directCounterRevenueTzs: Long,
    val staffSubmittedCollectionsTzs: Long,
    val unverifiedRevenueTzs: Long,
    val totalDailyExpensesTzs: Long,
    val unverifiedExpensesTzs: Long,
    val netDailyBalanceTzs: Long,
    val mobileMoneyRevenueTzs: Long,
    val cashRevenueTzs: Long,
    val totalOrdersToday: Int,
    val pendingOrdersCount: Int,
    val completedOrdersCount: Int,
    val activeDeliveriesCount: Int,
    val registeredCustomersCount: Int,
    val totalStaffCount: Int,
    val activeStaffCount: Int,
    val pendingStaffCount: Int,
    val suspendedStaffCount: Int,
    val cookCount: Int,
    val riderCount: Int,
    val cashierCount: Int,
    val expenseByCategory: Map<ExpenseCategory, Long>,
    val revenueByMethod: Map<PaymentMethodType, Long>
)

data class HistoricalDaySummary(
    val businessDate: String,
    val revenueTzs: Long,
    val expensesTzs: Long,
    val netBalanceTzs: Long,
    val orderCount: Int
)

data class CustomerDashboardData(
    val addresses: List<CustomerAddressEntity> = emptyList(),
    val specialOfferBanner: String = ""
)

data class StaffStatsSummary(
    val totalSubmittedRevenueTzs: Long,
    val totalSubmittedExpensesTzs: Long,
    val pendingEntriesCount: Int,
    val verifiedEntriesCount: Int,
    val revenues: List<DailyRevenueEntity>,
    val expenses: List<DailyExpenseEntity>
)

fun UserEntity.isPendingOrBlocked(): Boolean =
    accountStatus != AccountStatus.ACTIVE

fun StaffRole.defaultDuties(): String = when (this) {
    StaffRole.COOK_PREP -> "Peel, slice, and fry mihogo batches; prepare kachumbari & shikari."
    StaffRole.RIDER_DELIVERY -> "Collect packed orders and deliver safely to customers."
    StaffRole.CASHIER_ATTENDANT -> "Handle counter orders, verify mobile money, and log shift cash."
}
