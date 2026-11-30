package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AccountStatus
import com.example.data.local.AppSettingEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.DailyExpenseEntity
import com.example.data.local.DailyRevenueEntity
import com.example.data.local.DeliveryAssignmentEntity
import com.example.data.local.DeliveryStatus
import com.example.data.local.ExpenseCategory
import com.example.data.local.MihogoDatabase
import com.example.data.local.OrderStage
import com.example.data.local.OrderStatusHistoryEntity
import com.example.data.local.PackageAddonEntity
import com.example.data.local.PackageEntity
import com.example.data.local.PaymentMethodType
import com.example.data.local.PaymentStatus
import com.example.data.local.RevenueSourceType
import com.example.data.local.StaffRole
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.data.local.VerificationStatus
import com.example.domain.security.RoleGuard
import com.example.domain.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class OperationsRepository(
    private val db: MihogoDatabase,
    private val customerRepo: CustomerRepository
) {
    private val userDao = db.userDao()
    private val staffProfileDao = db.staffProfileDao()
    private val packageDao = db.packageDao()
    private val orderDao = db.orderDao()
    private val financeDao = db.financeDao()
    private val auditDao = db.auditAndSettingsDao()

    val allPackagesFlow: Flow<List<PackageEntity>> = packageDao.observeAllPackages()
    val allAddonsFlow: Flow<List<PackageAddonEntity>> = packageDao.observeAllAddons()
    val allCustomersFlow: Flow<List<UserEntity>> = userDao.observeAllCustomers()
    val auditLogsFlow: Flow<List<AuditLogEntity>> = auditDao.observeAuditLogs()
    val allRevenuesFlow: Flow<List<DailyRevenueEntity>> = financeDao.observeAllRevenues()
    val allExpensesFlow: Flow<List<DailyExpenseEntity>> = financeDao.observeAllExpenses()

    val staffMembersFlow: Flow<List<StaffMemberSummary>> = combine(
        userDao.observeAllStaffUsers(),
        staffProfileDao.observeAll()
    ) { users, profiles ->
        val profileMap = profiles.associateBy { it.userId }
        users.mapNotNull { u ->
            profileMap[u.id]?.let { p -> StaffMemberSummary(u, p) }
        }
    }

    val allOrdersWithDetailsFlow: Flow<List<OrderWithDetails>> = combine(
        orderDao.observeAllOrders(),
        orderDao.observeAllOrderItems(),
        orderDao.observeAllDeliveryAssignments(),
        orderDao.observeAllPayments()
    ) { orders, items, assignments, payments ->
        val itemMap = items.groupBy { it.orderId }
        val assignMap = assignments.associateBy { it.orderId }
        val payMap = payments.associateBy { it.orderId }
        orders.map { o ->
            OrderWithDetails(
                order = o,
                items = itemMap[o.id].orEmpty(),
                history = emptyList(),
                deliveryAssignment = assignMap[o.id],
                payment = payMap[o.id]
            )
        }
    }

    fun observeRiderAssignedOrders(riderId: Long): Flow<List<OrderWithDetails>> {
        return combine(
            orderDao.observeRiderOrders(riderId),
            orderDao.observeAllOrderItems(),
            orderDao.observeAssignmentsForRider(riderId),
            orderDao.observeAllPayments()
        ) { orders, items, assignments, payments ->
            val itemMap = items.groupBy { it.orderId }
            val assignMap = assignments.associateBy { it.orderId }
            val payMap = payments.associateBy { it.orderId }
            orders.map { o ->
                OrderWithDetails(
                    order = o,
                    items = itemMap[o.id].orEmpty(),
                    history = emptyList(),
                    deliveryAssignment = assignMap[o.id],
                    payment = payMap[o.id]
                )
            }
        }
    }

    fun observeStaffFinanceStats(staffId: Long): Flow<StaffStatsSummary> {
        return combine(
            financeDao.observeStaffRevenues(staffId),
            financeDao.observeStaffExpenses(staffId)
        ) { revs, exps ->
            StaffStatsSummary(
                totalSubmittedRevenueTzs = revs.filter { it.verificationStatus != VerificationStatus.REJECTED }
                    .sumOf { it.amountTzs },
                totalSubmittedExpensesTzs = exps.filter { it.verificationStatus != VerificationStatus.REJECTED }
                    .sumOf { it.amountTzs },
                pendingEntriesCount = revs.count { it.verificationStatus == VerificationStatus.PENDING } +
                    exps.count { it.verificationStatus == VerificationStatus.PENDING },
                verifiedEntriesCount = revs.count {
                    it.verificationStatus == VerificationStatus.VERIFIED || it.verificationStatus == VerificationStatus.RECONCILED
                } + exps.count {
                    it.verificationStatus == VerificationStatus.VERIFIED || it.verificationStatus == VerificationStatus.RECONCILED
                },
                revenues = revs,
                expenses = exps
            )
        }
    }

    fun observeAdminKpiSnapshot(businessDate: String = Formatters.todayIsoDate()): Flow<AdminKpiSnapshot> {
        val ordersAndUsers = combine(
            orderDao.observeAllOrders(),
            userDao.observeAllCustomers(),
            staffMembersFlow
        ) { orders, customers, staff -> Triple(orders, customers, staff) }

        return combine(
            ordersAndUsers,
            financeDao.observeAllRevenues(),
            financeDao.observeAllExpenses()
        ) { (orders, customers, staff), revenues, expenses ->
            val todayOrders = orders.filter { it.businessDate == businessDate && it.orderStatus != OrderStage.CANCELLED }
            val settledOrdersToday = todayOrders.filter {
                it.paymentStatus == PaymentStatus.PAID || it.paymentStatus == PaymentStatus.COLLECTED_ON_DELIVERY
            }
            val orderBasedRev = settledOrdersToday.sumOf { it.totalTzs }
            val mobileOrderRev = settledOrdersToday.filter { it.paymentMethod == PaymentMethodType.MOBILE_MONEY }
                .sumOf { it.totalTzs }
            val cashOrderRev = settledOrdersToday.filter { it.paymentMethod == PaymentMethodType.CASH_ON_DELIVERY }
                .sumOf { it.totalTzs }

            val todayRevs = revenues.filter { it.businessDate == businessDate }
            // Keep STAFF_COLLECTION separate from order revenue to prevent double counting!
            val verifiedDirectCounterRev = todayRevs.filter {
                (it.verificationStatus == VerificationStatus.VERIFIED || it.verificationStatus == VerificationStatus.RECONCILED) &&
                    it.sourceType != RevenueSourceType.STAFF_COLLECTION
            }.sumOf { it.amountTzs }

            val verifiedStaffCollections = todayRevs.filter {
                (it.verificationStatus == VerificationStatus.VERIFIED || it.verificationStatus == VerificationStatus.RECONCILED) &&
                    it.sourceType == RevenueSourceType.STAFF_COLLECTION
            }.sumOf { it.amountTzs }

            val unverifiedRev = todayRevs.filter { it.verificationStatus == VerificationStatus.PENDING }
                .sumOf { it.amountTzs }

            val verifiedDirectMobile = todayRevs.filter {
                (it.verificationStatus == VerificationStatus.VERIFIED || it.verificationStatus == VerificationStatus.RECONCILED) &&
                    it.sourceType != RevenueSourceType.STAFF_COLLECTION &&
                    it.paymentMethod == PaymentMethodType.MOBILE_MONEY
            }.sumOf { it.amountTzs }

            val verifiedDirectCash = todayRevs.filter {
                (it.verificationStatus == VerificationStatus.VERIFIED || it.verificationStatus == VerificationStatus.RECONCILED) &&
                    it.sourceType != RevenueSourceType.STAFF_COLLECTION &&
                    it.paymentMethod == PaymentMethodType.CASH_ON_DELIVERY
            }.sumOf { it.amountTzs }

            val totalDailyRev = orderBasedRev + verifiedDirectCounterRev

            val todayExps = expenses.filter { it.businessDate == businessDate }
            val verifiedExps = todayExps.filter {
                it.verificationStatus == VerificationStatus.VERIFIED || it.verificationStatus == VerificationStatus.RECONCILED
            }
            val totalDailyExps = verifiedExps.sumOf { it.amountTzs }
            val unverifiedExps = todayExps.filter { it.verificationStatus == VerificationStatus.PENDING }
                .sumOf { it.amountTzs }

            val expenseMap = ExpenseCategory.entries.associateWith { cat ->
                verifiedExps.filter { it.category == cat }.sumOf { it.amountTzs }
            }

            val mobileTotal = mobileOrderRev + verifiedDirectMobile
            val cashTotal = cashOrderRev + verifiedDirectCash

            AdminKpiSnapshot(
                businessDate = businessDate,
                totalDailyRevenueTzs = totalDailyRev,
                orderBasedRevenueTzs = orderBasedRev,
                directCounterRevenueTzs = verifiedDirectCounterRev,
                staffSubmittedCollectionsTzs = verifiedStaffCollections,
                unverifiedRevenueTzs = unverifiedRev,
                totalDailyExpensesTzs = totalDailyExps,
                unverifiedExpensesTzs = unverifiedExps,
                netDailyBalanceTzs = totalDailyRev - totalDailyExps,
                mobileMoneyRevenueTzs = mobileTotal,
                cashRevenueTzs = cashTotal,
                totalOrdersToday = todayOrders.size,
                pendingOrdersCount = orders.count {
                    it.orderStatus == OrderStage.ORDER_RECEIVED || it.orderStatus == OrderStage.PREPARING_FRYING
                },
                completedOrdersCount = orders.count { it.orderStatus == OrderStage.DELIVERED },
                activeDeliveriesCount = orders.count { it.orderStatus == OrderStage.OUT_FOR_DELIVERY },
                registeredCustomersCount = customers.size,
                totalStaffCount = staff.size,
                activeStaffCount = staff.count { it.user.accountStatus == AccountStatus.ACTIVE },
                pendingStaffCount = staff.count { it.user.accountStatus == AccountStatus.PENDING },
                suspendedStaffCount = staff.count { it.user.accountStatus == AccountStatus.SUSPENDED },
                cookCount = staff.count { it.profile.staffRole == StaffRole.COOK_PREP },
                riderCount = staff.count { it.profile.staffRole == StaffRole.RIDER_DELIVERY },
                cashierCount = staff.count { it.profile.staffRole == StaffRole.CASHIER_ATTENDANT },
                expenseByCategory = expenseMap,
                revenueByMethod = mapOf(
                    PaymentMethodType.MOBILE_MONEY to mobileTotal,
                    PaymentMethodType.CASH_ON_DELIVERY to cashTotal
                )
            )
        }
    }

    fun observeHistoricalDays(daysCount: Int = 7): Flow<List<HistoricalDaySummary>> {
        return combine(
            orderDao.observeAllOrders(),
            financeDao.observeAllRevenues(),
            financeDao.observeAllExpenses()
        ) { orders, revs, exps ->
            val dates = (0 until daysCount).map { Formatters.isoDateForDaysAgo(it) }.reversed()
            dates.map { d ->
                val dayOrderRev = orders.filter {
                    it.businessDate == d && it.orderStatus != OrderStage.CANCELLED &&
                        (it.paymentStatus == PaymentStatus.PAID || it.paymentStatus == PaymentStatus.COLLECTED_ON_DELIVERY)
                }.sumOf { it.totalTzs }
                val dayDirectRev = revs.filter {
                    it.businessDate == d &&
                        (it.verificationStatus == VerificationStatus.VERIFIED || it.verificationStatus == VerificationStatus.RECONCILED) &&
                        it.sourceType != RevenueSourceType.STAFF_COLLECTION
                }.sumOf { it.amountTzs }
                val dayExp = exps.filter {
                    it.businessDate == d &&
                        (it.verificationStatus == VerificationStatus.VERIFIED || it.verificationStatus == VerificationStatus.RECONCILED)
                }.sumOf { it.amountTzs }
                val rev = dayOrderRev + dayDirectRev
                HistoricalDaySummary(
                    businessDate = d,
                    revenueTzs = rev,
                    expensesTzs = dayExp,
                    netBalanceTzs = rev - dayExp,
                    orderCount = orders.count { it.businessDate == d && it.orderStatus != OrderStage.CANCELLED }
                )
            }
        }
    }

    // ==================== ADMIN PACKAGE MANAGEMENT ====================

    suspend fun savePackage(
        adminId: Long,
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
    ): Result<Unit> {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        if (name.trim().length < 2) return Result.failure(IllegalArgumentException("Package name is required"))
        if (priceTzs < 100L) return Result.failure(IllegalArgumentException("Price must be at least TZS 100"))

        return try {
            var priceBanner: PriceSyncBanner? = null
            db.withTransaction {
                if (existingId == null) {
                    val newId = packageDao.insert(
                        PackageEntity(
                            name = name.trim(),
                            description = description.trim(),
                            ingredients = ingredients.trim(),
                            portionSize = portionSize.trim(),
                            priceTzs = priceTzs,
                            imageKey = imageKey,
                            isFeatured = isFeatured,
                            isPopular = isPopular,
                            offerBadge = offerBadge?.trim()?.takeIf { it.isNotEmpty() },
                            isActive = isActive
                        )
                    )
                    priceBanner = PriceSyncBanner(name.trim(), null, priceTzs)
                    auditDao.insertAuditLog(
                        AuditLogEntity(
                            actorUserId = admin.id,
                            actorName = admin.fullName,
                            actorRole = UserRole.ADMIN,
                            actionType = "PACKAGE_CREATED",
                            targetEntity = "packages",
                            targetId = newId.toString(),
                            details = "Created package ${name.trim()} at ${Formatters.formatTzs(priceTzs)}"
                        )
                    )
                } else {
                    val existing = packageDao.getById(existingId)
                        ?: throw IllegalArgumentException("Package not found")
                    val priceChanged = existing.priceTzs != priceTzs
                    packageDao.update(
                        existing.copy(
                            name = name.trim(),
                            description = description.trim(),
                            ingredients = ingredients.trim(),
                            portionSize = portionSize.trim(),
                            priceTzs = priceTzs,
                            imageKey = imageKey,
                            isFeatured = isFeatured,
                            isPopular = isPopular,
                            offerBadge = offerBadge?.trim()?.takeIf { it.isNotEmpty() },
                            isActive = isActive,
                            priceVersion = if (priceChanged) existing.priceVersion + 1 else existing.priceVersion,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    if (priceChanged) {
                        priceBanner = PriceSyncBanner(name.trim(), existing.priceTzs, priceTzs)
                    }
                    auditDao.insertAuditLog(
                        AuditLogEntity(
                            actorUserId = admin.id,
                            actorName = admin.fullName,
                            actorRole = UserRole.ADMIN,
                            actionType = "PACKAGE_UPDATED",
                            targetEntity = "packages",
                            targetId = existing.id.toString(),
                            details = "Updated ${name.trim()} (${Formatters.formatTzs(existing.priceTzs)} -> ${Formatters.formatTzs(priceTzs)}, active=$isActive)"
                        )
                    )
                }
            }
            priceBanner?.let { customerRepo.emitPriceSyncBanner(it) }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun togglePackageActive(adminId: Long, packageId: Long, active: Boolean): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        val pkg = packageDao.getById(packageId)
            ?: throw IllegalArgumentException("Package not found")
        packageDao.update(pkg.copy(isActive = active, updatedAt = System.currentTimeMillis()))
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = admin.id,
                actorName = admin.fullName,
                actorRole = UserRole.ADMIN,
                actionType = if (active) "PACKAGE_ACTIVATED" else "PACKAGE_DEACTIVATED",
                targetEntity = "packages",
                targetId = pkg.id.toString(),
                details = "${pkg.name} active=$active"
            )
        )
        Unit
    }

    suspend fun deletePackageSafely(adminId: Long, packageId: Long): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        val pkg = packageDao.getById(packageId)
            ?: throw IllegalArgumentException("Package not found")
        val usedCount = orderDao.countOrdersForPackage(packageId)
        if (usedCount > 0) {
            throw IllegalStateException("Cannot delete ${pkg.name} because it appears in $usedCount historical order(s). Deactivate it instead.")
        }
        packageDao.deleteById(packageId)
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = admin.id,
                actorName = admin.fullName,
                actorRole = UserRole.ADMIN,
                actionType = "PACKAGE_DELETED",
                targetEntity = "packages",
                targetId = packageId.toString(),
                details = "Deleted unused package ${pkg.name}"
            )
        )
        Unit
    }

    suspend fun saveAddon(adminId: Long, name: String, priceTzs: Long): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        if (name.trim().isEmpty()) throw IllegalArgumentException("Add-on name required")
        if (priceTzs < 0) throw IllegalArgumentException("Price cannot be negative")
        val id = packageDao.insertAddon(PackageAddonEntity(name = name.trim(), priceTzs = priceTzs, isActive = true))
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = admin.id,
                actorName = admin.fullName,
                actorRole = UserRole.ADMIN,
                actionType = "ADDON_CREATED",
                targetEntity = "package_addons",
                targetId = id.toString(),
                details = "Added add-on ${name.trim()} (${Formatters.formatTzs(priceTzs)})"
            )
        )
        Unit
    }

    suspend fun updateDeliveryFee(adminId: Long, feeTzs: Long): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        if (feeTzs < 0) throw IllegalArgumentException("Delivery fee cannot be negative")
        auditDao.putSetting(AppSettingEntity(MihogoDatabase.SETTING_DELIVERY_FEE_TZS, feeTzs.toString()))
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = admin.id,
                actorName = admin.fullName,
                actorRole = UserRole.ADMIN,
                actionType = "DELIVERY_FEE_UPDATED",
                targetEntity = "app_settings",
                targetId = MihogoDatabase.SETTING_DELIVERY_FEE_TZS,
                details = "Delivery fee set to ${Formatters.formatTzs(feeTzs)}"
            )
        )
        Unit
    }

    suspend fun updateSpecialOffer(adminId: Long, offerText: String): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        auditDao.putSetting(AppSettingEntity(MihogoDatabase.SETTING_SPECIAL_OFFER, offerText.trim()))
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = admin.id,
                actorName = admin.fullName,
                actorRole = UserRole.ADMIN,
                actionType = "OFFER_UPDATED",
                targetEntity = "app_settings",
                targetId = MihogoDatabase.SETTING_SPECIAL_OFFER,
                details = "Updated special offer banner"
            )
        )
        Unit
    }

    // ==================== ADMIN STAFF MANAGEMENT ====================

    suspend fun updateStaffStatus(
        adminId: Long,
        staffUserId: Long,
        newStatus: AccountStatus
    ): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        val target = userDao.getById(staffUserId)
            ?: throw IllegalArgumentException("Staff account not found")
        if (target.role != UserRole.STAFF) {
            throw IllegalArgumentException("Target user is not a staff account")
        }

        db.withTransaction {
            userDao.update(target.copy(accountStatus = newStatus, updatedAt = System.currentTimeMillis()))
            if (newStatus == AccountStatus.ACTIVE) {
                staffProfileDao.getByUserId(staffUserId)?.let { prof ->
                    staffProfileDao.update(
                        prof.copy(
                            approvedByAdminId = admin.id,
                            approvedAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
            auditDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = admin.id,
                    actorName = admin.fullName,
                    actorRole = UserRole.ADMIN,
                    actionType = "STAFF_STATUS_${newStatus.name}",
                    targetEntity = "users",
                    targetId = target.id.toString(),
                    details = "Changed ${target.fullName} (${target.phoneNormalized}) status from ${target.accountStatus} to $newStatus"
                )
            )
        }
    }

    suspend fun updateStaffRole(
        adminId: Long,
        staffUserId: Long,
        newStaffRole: StaffRole
    ): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        val profile = staffProfileDao.getByUserId(staffUserId)
            ?: throw IllegalArgumentException("Staff profile not found")
        val targetUser = userDao.getById(staffUserId)!!
        staffProfileDao.update(
            profile.copy(
                staffRole = newStaffRole,
                assignedTasks = newStaffRole.defaultDuties(),
                updatedAt = System.currentTimeMillis()
            )
        )
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = admin.id,
                actorName = admin.fullName,
                actorRole = UserRole.ADMIN,
                actionType = "STAFF_ROLE_UPDATED",
                targetEntity = "staff_profiles",
                targetId = profile.id.toString(),
                details = "Updated ${targetUser.fullName} role to ${newStaffRole.label}"
            )
        )
        Unit
    }

    // ==================== ORDER & DELIVERY MANAGEMENT ====================

    suspend fun adminAdvanceOrderStage(
        adminId: Long,
        orderId: Long,
        nextStage: OrderStage
    ): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        val order = orderDao.getOrderById(orderId)
            ?: throw IllegalArgumentException("Order not found")

        db.withTransaction {
            orderDao.updateOrder(order.copy(orderStatus = nextStage, updatedAt = System.currentTimeMillis()))
            orderDao.insertStatusHistory(
                OrderStatusHistoryEntity(
                    orderId = order.id,
                    status = nextStage,
                    note = "Updated to ${nextStage.title} by ${admin.fullName}",
                    changedByUserId = admin.id
                )
            )
            auditDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = admin.id,
                    actorName = admin.fullName,
                    actorRole = UserRole.ADMIN,
                    actionType = "ORDER_STATUS_UPDATED",
                    targetEntity = "orders",
                    targetId = order.id.toString(),
                    details = "Order ${order.orderNumber} set to ${nextStage.title}"
                )
            )
        }
    }

    suspend fun adminConfirmOrderPayment(adminId: Long, orderId: Long): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        val order = orderDao.getOrderById(orderId)
            ?: throw IllegalArgumentException("Order not found")

        val nextPayStatus = if (order.paymentMethod == PaymentMethodType.MOBILE_MONEY) {
            PaymentStatus.PAID
        } else {
            PaymentStatus.COLLECTED_ON_DELIVERY
        }

        db.withTransaction {
            orderDao.updateOrder(order.copy(paymentStatus = nextPayStatus, updatedAt = System.currentTimeMillis()))
            orderDao.getPaymentByOrder(order.id)?.let { pay ->
                orderDao.updatePayment(pay.copy(status = nextPayStatus))
            }
            auditDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = admin.id,
                    actorName = admin.fullName,
                    actorRole = UserRole.ADMIN,
                    actionType = "ORDER_PAYMENT_CONFIRMED",
                    targetEntity = "orders",
                    targetId = order.id.toString(),
                    details = "Confirmed ${nextPayStatus.label} for ${order.orderNumber} (${Formatters.formatTzs(order.totalTzs)})"
                )
            )
        }
    }

    suspend fun assignRiderToOrder(adminId: Long, orderId: Long, riderId: Long): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        val order = orderDao.getOrderById(orderId)
            ?: throw IllegalArgumentException("Order not found")
        val riderUser = userDao.getById(riderId)
            ?: throw IllegalArgumentException("Rider not found")
        val riderProfile = staffProfileDao.getByUserId(riderId)

        if (riderUser.role != UserRole.STAFF ||
            riderUser.accountStatus != AccountStatus.ACTIVE ||
            riderProfile?.staffRole != StaffRole.RIDER_DELIVERY
        ) {
            throw IllegalStateException("Selected staff member is not an active Rider")
        }

        db.withTransaction {
            orderDao.updateOrder(
                order.copy(
                    assignedRiderId = riderUser.id,
                    updatedAt = System.currentTimeMillis()
                )
            )
            orderDao.insertDeliveryAssignment(
                DeliveryAssignmentEntity(
                    orderId = order.id,
                    riderId = riderUser.id,
                    riderName = riderUser.fullName,
                    status = DeliveryStatus.ASSIGNED,
                    assignedByAdminId = admin.id
                )
            )
            orderDao.insertStatusHistory(
                OrderStatusHistoryEntity(
                    orderId = order.id,
                    status = order.orderStatus,
                    note = "Rider ${riderUser.fullName} assigned to delivery",
                    changedByUserId = admin.id
                )
            )
            auditDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = admin.id,
                    actorName = admin.fullName,
                    actorRole = UserRole.ADMIN,
                    actionType = "RIDER_ASSIGNED",
                    targetEntity = "delivery_assignments",
                    targetId = order.id.toString(),
                    details = "Assigned rider ${riderUser.fullName} to ${order.orderNumber}"
                )
            )
        }
    }

    // ==================== RIDER WORKSPACE ACTIONS ====================

    suspend fun riderUpdateDelivery(
        riderId: Long,
        orderId: Long,
        action: DeliveryStatus,
        confirmPaymentCollected: Boolean = false
    ): Result<Unit> = runCatching {
        val rider = RoleGuard.requireRole(userDao.getById(riderId), UserRole.STAFF)
        val profile = staffProfileDao.getByUserId(rider.id)
        RoleGuard.requireStaffRole(rider, profile?.staffRole, StaffRole.RIDER_DELIVERY)

        val order = orderDao.getOrderById(orderId)
            ?: throw IllegalArgumentException("Order not found")
        if (order.assignedRiderId != rider.id) {
            throw SecurityException("Access denied: this delivery is not assigned to you")
        }
        val assignment = orderDao.getDeliveryAssignmentByOrder(orderId)
            ?: throw IllegalStateException("Delivery assignment record missing")

        db.withTransaction {
            val now = System.currentTimeMillis()
            val updatedAssignment = assignment.copy(
                status = action,
                acceptedAt = if (action == DeliveryStatus.ACCEPTED && assignment.acceptedAt == null) now else assignment.acceptedAt,
                startedAt = if (action == DeliveryStatus.IN_TRANSIT && assignment.startedAt == null) now else assignment.startedAt,
                deliveredAt = if (action == DeliveryStatus.DELIVERED) now else assignment.deliveredAt,
                paymentCollectedConfirmed = assignment.paymentCollectedConfirmed || confirmPaymentCollected
            )
            orderDao.updateDeliveryAssignment(updatedAssignment)

            val newStage = when (action) {
                DeliveryStatus.ASSIGNED -> order.orderStatus
                DeliveryStatus.ACCEPTED -> if (order.orderStatus == OrderStage.ORDER_RECEIVED) OrderStage.PREPARING_FRYING else order.orderStatus
                DeliveryStatus.IN_TRANSIT -> OrderStage.OUT_FOR_DELIVERY
                DeliveryStatus.DELIVERED -> OrderStage.DELIVERED
            }

            val newPayStatus = if (confirmPaymentCollected && order.paymentMethod == PaymentMethodType.CASH_ON_DELIVERY) {
                PaymentStatus.COLLECTED_ON_DELIVERY
            } else {
                order.paymentStatus
            }

            orderDao.updateOrder(
                order.copy(
                    orderStatus = newStage,
                    paymentStatus = newPayStatus,
                    updatedAt = now
                )
            )
            if (confirmPaymentCollected && order.paymentMethod == PaymentMethodType.CASH_ON_DELIVERY) {
                orderDao.getPaymentByOrder(order.id)?.let { pay ->
                    orderDao.updatePayment(pay.copy(status = PaymentStatus.COLLECTED_ON_DELIVERY))
                }
            }
            orderDao.insertStatusHistory(
                OrderStatusHistoryEntity(
                    orderId = order.id,
                    status = newStage,
                    note = "Rider ${rider.fullName}: ${action.label}" +
                        if (confirmPaymentCollected) " (Cash collected confirmed)" else "",
                    changedByUserId = rider.id
                )
            )
        }
    }

    // ==================== STAFF WORKSPACE & FINANCIAL SUBMISSIONS ====================

    suspend fun submitStaffRevenue(
        actorId: Long,
        sourceType: RevenueSourceType,
        paymentMethod: PaymentMethodType,
        amountTzs: Long,
        description: String
    ): Result<Unit> = runCatching {
        val user = RoleGuard.requireAuthenticated(userDao.getById(actorId))
        if (user.role == UserRole.CUSTOMER) {
            throw SecurityException("Customers cannot submit financial revenue entries")
        }
        if (user.role == UserRole.STAFF) {
            val profile = staffProfileDao.getByUserId(user.id)
            RoleGuard.requireStaffRole(user, profile?.staffRole, StaffRole.CASHIER_ATTENDANT, StaffRole.RIDER_DELIVERY)
        }
        if (amountTzs <= 0) throw IllegalArgumentException("Amount must be greater than zero")
        if (description.trim().length < 3) throw IllegalArgumentException("Enter a brief description")

        val autoStatus = if (user.role == UserRole.ADMIN) VerificationStatus.VERIFIED else VerificationStatus.PENDING
        val id = financeDao.insertRevenue(
            DailyRevenueEntity(
                staffId = user.id,
                staffName = user.fullName,
                sourceType = sourceType,
                paymentMethod = paymentMethod,
                amountTzs = amountTzs,
                description = description.trim(),
                businessDate = Formatters.todayIsoDate(),
                verificationStatus = autoStatus,
                verifiedByAdminId = if (user.role == UserRole.ADMIN) user.id else null,
                verifiedAt = if (user.role == UserRole.ADMIN) System.currentTimeMillis() else null
            )
        )
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = user.id,
                actorName = user.fullName,
                actorRole = user.role,
                actionType = "REVENUE_SUBMITTED",
                targetEntity = "daily_revenues",
                targetId = id.toString(),
                details = "${sourceType.label}: ${Formatters.formatTzs(amountTzs)} (${description.trim()})"
            )
        )
        Unit
    }

    suspend fun submitStaffExpense(
        actorId: Long,
        category: ExpenseCategory,
        amountTzs: Long,
        description: String
    ): Result<Unit> = runCatching {
        val user = RoleGuard.requireAuthenticated(userDao.getById(actorId))
        if (user.role == UserRole.CUSTOMER) {
            throw SecurityException("Customers cannot submit operating expenses")
        }
        if (amountTzs <= 0) throw IllegalArgumentException("Amount must be greater than zero")
        if (description.trim().length < 3) throw IllegalArgumentException("Enter expense description")

        val autoStatus = if (user.role == UserRole.ADMIN) VerificationStatus.VERIFIED else VerificationStatus.PENDING
        val id = financeDao.insertExpense(
            DailyExpenseEntity(
                staffId = user.id,
                staffName = user.fullName,
                category = category,
                amountTzs = amountTzs,
                description = description.trim(),
                businessDate = Formatters.todayIsoDate(),
                verificationStatus = autoStatus,
                verifiedByAdminId = if (user.role == UserRole.ADMIN) user.id else null,
                verifiedAt = if (user.role == UserRole.ADMIN) System.currentTimeMillis() else null
            )
        )
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = user.id,
                actorName = user.fullName,
                actorRole = user.role,
                actionType = "EXPENSE_SUBMITTED",
                targetEntity = "daily_expenses",
                targetId = id.toString(),
                details = "${category.label}: ${Formatters.formatTzs(amountTzs)} (${description.trim()})"
            )
        )
        Unit
    }

    suspend fun submitShiftHandover(staffId: Long, note: String): Result<Unit> = runCatching {
        val user = RoleGuard.requireRole(userDao.getById(staffId), UserRole.STAFF)
        val profile = staffProfileDao.getByUserId(user.id)
            ?: throw IllegalStateException("Staff profile missing")
        if (note.trim().length < 4) {
            throw IllegalArgumentException("Please enter handover details")
        }
        staffProfileDao.update(
            profile.copy(
                shiftHandoverNote = note.trim(),
                shiftSubmittedAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = user.id,
                actorName = user.fullName,
                actorRole = UserRole.STAFF,
                actionType = "SHIFT_HANDOVER_SUBMITTED",
                targetEntity = "staff_profiles",
                targetId = profile.id.toString(),
                details = note.trim()
            )
        )
        Unit
    }

    suspend fun verifyRevenueEntry(
        adminId: Long,
        revenueId: Long,
        status: VerificationStatus,
        note: String = ""
    ): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        val rev = financeDao.getRevenueById(revenueId)
            ?: throw IllegalArgumentException("Revenue record not found")
        financeDao.updateRevenue(
            rev.copy(
                verificationStatus = status,
                verifiedByAdminId = admin.id,
                verifiedAt = System.currentTimeMillis(),
                adminNote = note.trim().ifEmpty { null }
            )
        )
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = admin.id,
                actorName = admin.fullName,
                actorRole = UserRole.ADMIN,
                actionType = "REVENUE_${status.name}",
                targetEntity = "daily_revenues",
                targetId = rev.id.toString(),
                details = "Marked revenue ${Formatters.formatTzs(rev.amountTzs)} by ${rev.staffName} as ${status.label}"
            )
        )
        Unit
    }

    suspend fun verifyExpenseEntry(
        adminId: Long,
        expenseId: Long,
        status: VerificationStatus,
        note: String = ""
    ): Result<Unit> = runCatching {
        val admin = RoleGuard.requireAdmin(userDao.getById(adminId))
        val exp = financeDao.getExpenseById(expenseId)
            ?: throw IllegalArgumentException("Expense record not found")
        financeDao.updateExpense(
            exp.copy(
                verificationStatus = status,
                verifiedByAdminId = admin.id,
                verifiedAt = System.currentTimeMillis(),
                adminNote = note.trim().ifEmpty { null }
            )
        )
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = admin.id,
                actorName = admin.fullName,
                actorRole = UserRole.ADMIN,
                actionType = "EXPENSE_${status.name}",
                targetEntity = "daily_expenses",
                targetId = exp.id.toString(),
                details = "Marked expense ${Formatters.formatTzs(exp.amountTzs)} (${exp.category.label}) as ${status.label}"
            )
        )
        Unit
    }
}
