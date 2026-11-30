package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

class MihogoTypeConverters {
    @TypeConverter fun fromUserRole(v: UserRole): String = v.name
    @TypeConverter fun toUserRole(v: String): UserRole = UserRole.valueOf(v)

    @TypeConverter fun fromAccountStatus(v: AccountStatus): String = v.name
    @TypeConverter fun toAccountStatus(v: String): AccountStatus = AccountStatus.valueOf(v)

    @TypeConverter fun fromStaffRole(v: StaffRole): String = v.name
    @TypeConverter fun toStaffRole(v: String): StaffRole = StaffRole.valueOf(v)

    @TypeConverter fun fromOrderStage(v: OrderStage): String = v.name
    @TypeConverter fun toOrderStage(v: String): OrderStage = OrderStage.valueOf(v)

    @TypeConverter fun fromPaymentMethodType(v: PaymentMethodType): String = v.name
    @TypeConverter fun toPaymentMethodType(v: String): PaymentMethodType = PaymentMethodType.valueOf(v)

    @TypeConverter fun fromMobileMoneyProvider(v: MobileMoneyProvider): String = v.name
    @TypeConverter fun toMobileMoneyProvider(v: String): MobileMoneyProvider = MobileMoneyProvider.valueOf(v)

    @TypeConverter fun fromPaymentStatus(v: PaymentStatus): String = v.name
    @TypeConverter fun toPaymentStatus(v: String): PaymentStatus = PaymentStatus.valueOf(v)

    @TypeConverter fun fromVerificationStatus(v: VerificationStatus): String = v.name
    @TypeConverter fun toVerificationStatus(v: String): VerificationStatus = VerificationStatus.valueOf(v)

    @TypeConverter fun fromExpenseCategory(v: ExpenseCategory): String = v.name
    @TypeConverter fun toExpenseCategory(v: String): ExpenseCategory = ExpenseCategory.valueOf(v)

    @TypeConverter fun fromRevenueSourceType(v: RevenueSourceType): String = v.name
    @TypeConverter fun toRevenueSourceType(v: String): RevenueSourceType = RevenueSourceType.valueOf(v)

    @TypeConverter fun fromDeliveryStatus(v: DeliveryStatus): String = v.name
    @TypeConverter fun toDeliveryStatus(v: String): DeliveryStatus = DeliveryStatus.valueOf(v)
}

// 1. users
@Entity(
    tableName = "users",
    indices = [Index(value = ["phoneNormalized"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phoneNormalized: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: UserRole,
    val accountStatus: AccountStatus,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 2. staff_profiles
@Entity(
    tableName = "staff_profiles",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"], unique = true)]
)
data class StaffProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val staffRole: StaffRole,
    val assignedTasks: String = "Standby for today's shift",
    val shiftHandoverNote: String = "",
    val shiftSubmittedAt: Long? = null,
    val approvedByAdminId: Long? = null,
    val approvedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

// 3. packages
@Entity(
    tableName = "packages",
    indices = [Index(value = ["name"], unique = true)]
)
data class PackageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val ingredients: String,
    val portionSize: String,
    val priceTzs: Long,
    val imageKey: String,
    val isFeatured: Boolean = false,
    val isPopular: Boolean = false,
    val offerBadge: String? = null,
    val isActive: Boolean = true,
    val priceVersion: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

// 4. package_addons
@Entity(
    tableName = "package_addons",
    indices = [Index(value = ["packageId"])]
)
data class PackageAddonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageId: Long? = null, // null = available across all packages
    val name: String,
    val priceTzs: Long,
    val isActive: Boolean = true
)

// 5. orders
@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["orderNumber"], unique = true),
        Index(value = ["customerId"]),
        Index(value = ["assignedRiderId"]),
        Index(value = ["orderStatus"])
    ]
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderNumber: String,
    val customerId: Long,
    val customerName: String,
    val customerPhone: String,
    val deliveryAddress: String,
    val deliveryDirections: String = "",
    val subtotalTzs: Long,
    val deliveryFeeTzs: Long,
    val totalTzs: Long,
    val paymentMethod: PaymentMethodType,
    val paymentProvider: MobileMoneyProvider,
    val paymentStatus: PaymentStatus,
    val orderStatus: OrderStage,
    val specialInstructions: String = "",
    val assignedRiderId: Long? = null,
    val businessDate: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 6. order_items
@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PackageEntity::class,
            parentColumns = ["id"],
            childColumns = ["packageId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["orderId"]), Index(value = ["packageId"])]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val packageId: Long,
    val packageName: String,
    val unitPriceTzs: Long,
    val quantity: Int,
    val addonsSummary: String,
    val addonsPriceTzs: Long,
    val lineTotalTzs: Long
)

// 7. daily_revenues
@Entity(
    tableName = "daily_revenues",
    indices = [Index(value = ["staffId"]), Index(value = ["businessDate"])]
)
data class DailyRevenueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val staffId: Long,
    val staffName: String,
    val sourceType: RevenueSourceType,
    val paymentMethod: PaymentMethodType,
    val amountTzs: Long,
    val description: String,
    val businessDate: String,
    val createdAt: Long = System.currentTimeMillis(),
    val verificationStatus: VerificationStatus = VerificationStatus.PENDING,
    val verifiedByAdminId: Long? = null,
    val verifiedAt: Long? = null,
    val adminNote: String? = null
)

// 8. daily_expenses
@Entity(
    tableName = "daily_expenses",
    indices = [Index(value = ["staffId"]), Index(value = ["businessDate"])]
)
data class DailyExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val staffId: Long,
    val staffName: String,
    val category: ExpenseCategory,
    val amountTzs: Long,
    val description: String,
    val businessDate: String,
    val createdAt: Long = System.currentTimeMillis(),
    val verificationStatus: VerificationStatus = VerificationStatus.PENDING,
    val verifiedByAdminId: Long? = null,
    val verifiedAt: Long? = null,
    val adminNote: String? = null
)

// 9. audit_logs
@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["actorUserId"]), Index(value = ["createdAt"])]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actorUserId: Long,
    val actorName: String,
    val actorRole: UserRole,
    val actionType: String,
    val targetEntity: String,
    val targetId: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)

// 10. delivery_assignments
@Entity(
    tableName = "delivery_assignments",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["orderId"], unique = true), Index(value = ["riderId"])]
)
data class DeliveryAssignmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val riderId: Long,
    val riderName: String,
    val status: DeliveryStatus = DeliveryStatus.ASSIGNED,
    val assignedByAdminId: Long,
    val assignedAt: Long = System.currentTimeMillis(),
    val acceptedAt: Long? = null,
    val startedAt: Long? = null,
    val deliveredAt: Long? = null,
    val paymentCollectedConfirmed: Boolean = false
)

// 11. payments
@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["orderId"]), Index(value = ["transactionReference"], unique = true)]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val amountTzs: Long,
    val paymentMethod: PaymentMethodType,
    val provider: MobileMoneyProvider,
    val transactionReference: String,
    val status: PaymentStatus,
    val createdAt: Long = System.currentTimeMillis()
)

// 12. customer_addresses
@Entity(
    tableName = "customer_addresses",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["customerId"])]
)
data class CustomerAddressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val label: String,
    val addressLine: String,
    val directions: String = "",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// 13. order_status_history
@Entity(
    tableName = "order_status_history",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["orderId"])]
)
data class OrderStatusHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val status: OrderStage,
    val note: String,
    val changedByUserId: Long,
    val createdAt: Long = System.currentTimeMillis()
)

// 14. app_settings
@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val settingKey: String,
    val settingValue: String,
    val updatedAt: Long = System.currentTimeMillis()
)

// Persistent customer cart supporting live price-change detection
@Entity(
    tableName = "cart_items",
    foreignKeys = [
        ForeignKey(
            entity = PackageEntity::class,
            parentColumns = ["id"],
            childColumns = ["packageId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["customerId"]), Index(value = ["packageId"])]
)
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val packageId: Long,
    val quantity: Int,
    val selectedAddonIdsCsv: String,
    val addonsSummary: String,
    val addonsPriceTzs: Long,
    val specialInstructions: String,
    val unitPriceAtAddTzs: Long,
    val updatedAt: Long = System.currentTimeMillis()
)
