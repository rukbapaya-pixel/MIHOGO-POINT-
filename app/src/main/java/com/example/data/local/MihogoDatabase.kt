package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.BuildConfig
import com.example.domain.util.PasswordHasher

@Database(
    entities = [
        UserEntity::class,
        StaffProfileEntity::class,
        PackageEntity::class,
        PackageAddonEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        DailyRevenueEntity::class,
        DailyExpenseEntity::class,
        AuditLogEntity::class,
        DeliveryAssignmentEntity::class,
        PaymentEntity::class,
        CustomerAddressEntity::class,
        OrderStatusHistoryEntity::class,
        AppSettingEntity::class,
        CartItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(MihogoTypeConverters::class)
abstract class MihogoDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun staffProfileDao(): StaffProfileDao
    abstract fun packageDao(): PackageDao
    abstract fun cartDao(): CartDao
    abstract fun orderDao(): OrderDao
    abstract fun customerAddressDao(): CustomerAddressDao
    abstract fun financeDao(): FinanceDao
    abstract fun auditAndSettingsDao(): AuditAndSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: MihogoDatabase? = null

        fun getInstance(context: Context): MihogoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MihogoDatabase::class.java,
                    "mihogo_point_db"
                ).build().also { INSTANCE = it }
            }
        }

        const val SETTING_DELIVERY_FEE_TZS = "delivery_fee_tzs"
        const val SETTING_SPECIAL_OFFER = "special_offer_banner"
        const val SETTING_BUSINESS_OPEN = "business_open"

        // Pre-computed PBKDF2-HMAC-SHA256 salt and hash (120,000 iterations) so no plaintext credential
        // is stored in application source code. Can be overridden via Secrets BuildConfig.
        private const val SEEDED_ADMIN_SALT_B64 = "TWlob2dvUG9pbnRBZG1pblNhbHQ="
        private const val SEEDED_ADMIN_HASH_B64 = "gEykkcujagBbyBcaTYRZuZ1MvFLmFI3mu4cKiSY1FJA="

        suspend fun seedIfNeeded(db: MihogoDatabase) {
            val userDao = db.userDao()
            val packageDao = db.packageDao()
            val settingsDao = db.auditAndSettingsDao()

            // 1. Seed default Admin account (Payar)
            if (userDao.getPrimaryAdmin() == null) {
                val envOverride = BuildConfig.ADMIN_INITIAL_PASSWORD.trim()
                val (hashB64, saltB64) = if (envOverride.isNotEmpty()) {
                    val hashed = PasswordHasher.hash(envOverride)
                    hashed.hashBase64 to hashed.saltBase64
                } else {
                    SEEDED_ADMIN_HASH_B64 to SEEDED_ADMIN_SALT_B64
                }

                val adminId = userDao.insert(
                    UserEntity(
                        fullName = "Payar",
                        phoneNormalized = "+255763923783",
                        passwordHash = hashB64,
                        passwordSalt = saltB64,
                        role = UserRole.ADMIN,
                        accountStatus = AccountStatus.ACTIVE
                    )
                )

                settingsDao.insertAuditLog(
                    AuditLogEntity(
                        actorUserId = adminId,
                        actorName = "System Seeder",
                        actorRole = UserRole.ADMIN,
                        actionType = "SEED_ADMIN",
                        targetEntity = "users",
                        targetId = adminId.toString(),
                        details = "Seeded primary Admin account Payar (+255763923783)"
                    )
                )
            }

            // 2. Seed default 5 Mihogo packages
            if (packageDao.getAllOnce().isEmpty()) {
                val packages = listOf(
                    PackageEntity(
                        name = "Plain",
                        description = "Classic golden crispy fried cassava served hot with fresh garden kachumbari.",
                        ingredients = "Fried cassava, Kachumbari",
                        portionSize = "Standard single portion (250g)",
                        priceTzs = 1000L,
                        imageKey = "pkg_plain",
                        isFeatured = false,
                        isPopular = true,
                        offerBadge = "Value Classic"
                    ),
                    PackageEntity(
                        name = "Double",
                        description = "Double serving of crunchy fried cassava paired with zesty kachumbari salsa.",
                        ingredients = "Fried cassava, Kachumbari",
                        portionSize = "Double portion (500g)",
                        priceTzs = 2000L,
                        imageKey = "pkg_double",
                        isFeatured = false,
                        isPopular = true,
                        offerBadge = "2x Crunch"
                    ),
                    PackageEntity(
                        name = "Diamond",
                        description = "Crispy fried cassava & kachumbari elevated with spicy shikari sauce and chilled avocado juice.",
                        ingredients = "Fried cassava, Kachumbari, Shikari, Avocado juice",
                        portionSize = "Rich combo + 300ml juice",
                        priceTzs = 3000L,
                        imageKey = "pkg_diamond",
                        isFeatured = true,
                        isPopular = true,
                        offerBadge = "Best Seller"
                    ),
                    PackageEntity(
                        name = "Gold",
                        description = "Larger golden cassava platter with kachumbari, signature shikari, fresh avocado juice, and extra add-on.",
                        ingredients = "Larger portion, Kachumbari, Shikari, Avocado juice, Extra add-on",
                        portionSize = "Large feast + 350ml juice",
                        priceTzs = 4000L,
                        imageKey = "pkg_gold",
                        isFeatured = true,
                        isPopular = false,
                        offerBadge = "Chef Special"
                    ),
                    PackageEntity(
                        name = "Platinum",
                        description = "Our largest crispy cassava platter with full add-ons and a tall chilled glass of creamy avocado juice.",
                        ingredients = "Largest portion, Full add-ons, Large avocado juice",
                        portionSize = "XL platter + 500ml juice",
                        priceTzs = 5000L,
                        imageKey = "pkg_platinum",
                        isFeatured = true,
                        isPopular = true,
                        offerBadge = "Full Feast"
                    )
                )
                packages.forEach { packageDao.insert(it) }
            }

            // 3. Seed default add-ons
            if (packageDao.getAllAddonsOnce().isEmpty()) {
                val addons = listOf(
                    PackageAddonEntity(name = "Chili (Pilipili)", priceTzs = 0L, isActive = true),
                    PackageAddonEntity(name = "Lemon / Lime (Limao)", priceTzs = 0L, isActive = true),
                    PackageAddonEntity(name = "Extra Spice (Masala)", priceTzs = 200L, isActive = true),
                    PackageAddonEntity(name = "Extra Shikari Sauce", priceTzs = 300L, isActive = true),
                    PackageAddonEntity(name = "Extra Kachumbari", priceTzs = 300L, isActive = true)
                )
                addons.forEach { packageDao.insertAddon(it) }
            }

            // 4. Seed default settings
            if (settingsDao.getSetting(SETTING_DELIVERY_FEE_TZS) == null) {
                settingsDao.putSetting(AppSettingEntity(SETTING_DELIVERY_FEE_TZS, "1500"))
            }
            if (settingsDao.getSetting(SETTING_SPECIAL_OFFER) == null) {
                settingsDao.putSetting(
                    AppSettingEntity(
                        SETTING_SPECIAL_OFFER,
                        "Hot crispy mihogo fried fresh to order — Diamond & Platinum combos include chilled avocado juice!"
                    )
                )
            }
            if (settingsDao.getSetting(SETTING_BUSINESS_OPEN) == null) {
                settingsDao.putSetting(AppSettingEntity(SETTING_BUSINESS_OPEN, "true"))
            }
        }
    }
}
