package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE phoneNormalized = :phone LIMIT 1")
    suspend fun getByPhone(phone: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE role = 'CUSTOMER' ORDER BY createdAt DESC")
    fun observeAllCustomers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE role = 'STAFF' ORDER BY createdAt DESC")
    fun observeAllStaffUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE role = 'ADMIN' LIMIT 1")
    suspend fun getPrimaryAdmin(): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)
}

@Dao
interface StaffProfileDao {
    @Query("SELECT * FROM staff_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getByUserId(userId: Long): StaffProfileEntity?

    @Query("SELECT * FROM staff_profiles WHERE userId = :userId LIMIT 1")
    fun observeByUserId(userId: Long): Flow<StaffProfileEntity?>

    @Query("SELECT * FROM staff_profiles")
    fun observeAll(): Flow<List<StaffProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: StaffProfileEntity): Long

    @Update
    suspend fun update(profile: StaffProfileEntity)
}

@Dao
interface PackageDao {
    @Query("SELECT * FROM packages ORDER BY priceTzs ASC, id ASC")
    fun observeAllPackages(): Flow<List<PackageEntity>>

    @Query("SELECT * FROM packages WHERE isActive = 1 ORDER BY priceTzs ASC, id ASC")
    fun observeActivePackages(): Flow<List<PackageEntity>>

    @Query("SELECT * FROM packages WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PackageEntity?

    @Query("SELECT * FROM packages")
    suspend fun getAllOnce(): List<PackageEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(pkg: PackageEntity): Long

    @Update
    suspend fun update(pkg: PackageEntity)

    @Query("DELETE FROM packages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM package_addons WHERE isActive = 1 ORDER BY id ASC")
    fun observeActiveAddons(): Flow<List<PackageAddonEntity>>

    @Query("SELECT * FROM package_addons ORDER BY id ASC")
    fun observeAllAddons(): Flow<List<PackageAddonEntity>>

    @Query("SELECT * FROM package_addons")
    suspend fun getAllAddonsOnce(): List<PackageAddonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAddon(addon: PackageAddonEntity): Long

    @Update
    suspend fun updateAddon(addon: PackageAddonEntity)

    @Query("DELETE FROM package_addons WHERE id = :id")
    suspend fun deleteAddonById(id: Long)
}

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items WHERE customerId = :customerId ORDER BY updatedAt DESC")
    fun observeCart(customerId: Long): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE customerId = :customerId")
    suspend fun getCartOnce(customerId: Long): List<CartItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CartItemEntity): Long

    @Update
    suspend fun update(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE id = :itemId AND customerId = :customerId")
    suspend fun deleteItem(itemId: Long, customerId: Long)

    @Query("DELETE FROM cart_items WHERE customerId = :customerId")
    suspend fun clearCart(customerId: Long)
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observeCustomerOrders(customerId: Long): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAllOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE assignedRiderId = :riderId ORDER BY createdAt DESC")
    fun observeRiderOrders(riderId: Long): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    suspend fun getOrderById(orderId: Long): OrderEntity?

    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    fun observeOrderById(orderId: Long): Flow<OrderEntity?>

    @Query("SELECT COUNT(*) FROM order_items WHERE packageId = :packageId")
    suspend fun countOrdersForPackage(packageId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOrder(order: OrderEntity): Long

    @Update
    suspend fun updateOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Query("SELECT * FROM order_items WHERE orderId = :orderId")
    fun observeOrderItems(orderId: Long): Flow<List<OrderItemEntity>>

    @Query("SELECT * FROM order_items")
    fun observeAllOrderItems(): Flow<List<OrderItemEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStatusHistory(history: OrderStatusHistoryEntity)

    @Query("SELECT * FROM order_status_history WHERE orderId = :orderId ORDER BY createdAt ASC")
    fun observeStatusHistory(orderId: Long): Flow<List<OrderStatusHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeliveryAssignment(assignment: DeliveryAssignmentEntity): Long

    @Update
    suspend fun updateDeliveryAssignment(assignment: DeliveryAssignmentEntity)

    @Query("SELECT * FROM delivery_assignments WHERE orderId = :orderId LIMIT 1")
    suspend fun getDeliveryAssignmentByOrder(orderId: Long): DeliveryAssignmentEntity?

    @Query("SELECT * FROM delivery_assignments WHERE riderId = :riderId ORDER BY assignedAt DESC")
    fun observeAssignmentsForRider(riderId: Long): Flow<List<DeliveryAssignmentEntity>>

    @Query("SELECT * FROM delivery_assignments ORDER BY assignedAt DESC")
    fun observeAllDeliveryAssignments(): Flow<List<DeliveryAssignmentEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Update
    suspend fun updatePayment(payment: PaymentEntity)

    @Query("SELECT * FROM payments WHERE orderId = :orderId LIMIT 1")
    suspend fun getPaymentByOrder(orderId: Long): PaymentEntity?

    @Query("SELECT * FROM payments ORDER BY createdAt DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>
}

@Dao
interface CustomerAddressDao {
    @Query("SELECT * FROM customer_addresses WHERE customerId = :customerId ORDER BY isDefault DESC, createdAt DESC")
    fun observeAddresses(customerId: Long): Flow<List<CustomerAddressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(address: CustomerAddressEntity): Long

    @Query("UPDATE customer_addresses SET isDefault = 0 WHERE customerId = :customerId")
    suspend fun clearDefault(customerId: Long)

    @Query("UPDATE customer_addresses SET isDefault = 1 WHERE id = :addressId AND customerId = :customerId")
    suspend fun setDefault(addressId: Long, customerId: Long)

    @Query("DELETE FROM customer_addresses WHERE id = :addressId AND customerId = :customerId")
    suspend fun delete(addressId: Long, customerId: Long)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM daily_revenues ORDER BY createdAt DESC")
    fun observeAllRevenues(): Flow<List<DailyRevenueEntity>>

    @Query("SELECT * FROM daily_revenues WHERE staffId = :staffId ORDER BY createdAt DESC")
    fun observeStaffRevenues(staffId: Long): Flow<List<DailyRevenueEntity>>

    @Query("SELECT * FROM daily_revenues WHERE id = :id LIMIT 1")
    suspend fun getRevenueById(id: Long): DailyRevenueEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRevenue(revenue: DailyRevenueEntity): Long

    @Update
    suspend fun updateRevenue(revenue: DailyRevenueEntity)

    @Query("SELECT * FROM daily_expenses ORDER BY createdAt DESC")
    fun observeAllExpenses(): Flow<List<DailyExpenseEntity>>

    @Query("SELECT * FROM daily_expenses WHERE staffId = :staffId ORDER BY createdAt DESC")
    fun observeStaffExpenses(staffId: Long): Flow<List<DailyExpenseEntity>>

    @Query("SELECT * FROM daily_expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: Long): DailyExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExpense(expense: DailyExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: DailyExpenseEntity)
}

@Dao
interface AuditAndSettingsDao {
    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 250")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLog(log: AuditLogEntity): Long

    @Query("SELECT * FROM app_settings")
    fun observeAllSettings(): Flow<List<AppSettingEntity>>

    @Query("SELECT settingValue FROM app_settings WHERE settingKey = :key LIMIT 1")
    suspend fun getSetting(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(setting: AppSettingEntity)
}
