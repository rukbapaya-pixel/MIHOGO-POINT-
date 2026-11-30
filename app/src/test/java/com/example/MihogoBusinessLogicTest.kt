package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AccountStatus
import com.example.data.local.DeliveryStatus
import com.example.data.local.ExpenseCategory
import com.example.data.local.MihogoDatabase
import com.example.data.local.MobileMoneyProvider
import com.example.data.local.OrderStage
import com.example.data.local.PaymentMethodType
import com.example.data.local.RevenueSourceType
import com.example.data.local.SessionStore
import com.example.data.local.StaffRole
import com.example.data.local.UserRole
import com.example.data.local.VerificationStatus
import com.example.data.repository.AuthRepository
import com.example.data.repository.CustomerRepository
import com.example.data.repository.OperationsRepository
import com.example.domain.util.PasswordHasher
import com.example.domain.util.PhoneNormalizer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MihogoBusinessLogicTest {

    private lateinit var db: MihogoDatabase
    private lateinit var sessionStore: SessionStore
    private lateinit var authRepo: AuthRepository
    private lateinit var customerRepo: CustomerRepository
    private lateinit var opsRepo: OperationsRepository

    @Before
    fun setup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MihogoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        MihogoDatabase.seedIfNeeded(db)
        sessionStore = SessionStore(context)
        authRepo = AuthRepository(db, sessionStore)
        customerRepo = CustomerRepository(db)
        opsRepo = OperationsRepository(db, customerRepo)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `phone normalization handles +255 and 07 formats identically`() {
        assertEquals("+255763923783", PhoneNormalizer.normalize("+255763923783").getOrThrow())
        assertEquals("+255763923783", PhoneNormalizer.normalize("0763923783").getOrThrow())
        assertEquals("+255763923783", PhoneNormalizer.normalize("255 763-923-783").getOrThrow())
        assertTrue(PhoneNormalizer.normalize("12345").isFailure)
    }

    @Test
    fun `password hashing verifies valid password and rejects invalid`() {
        val hashed = PasswordHasher.hash("Mihogo2026!")
        assertTrue(PasswordHasher.verify("Mihogo2026!", hashed.hashBase64, hashed.saltBase64))
        assertFalse(PasswordHasher.verify("WrongPass1!", hashed.hashBase64, hashed.saltBase64))
    }

    @Test
    fun `seeded admin Payar logs in with both +255 and 07 phone formats`() = runBlocking {
        val res1 = authRepo.login("0763923783", "Joharinamorah")
        assertTrue(res1.isSuccess)
        assertEquals(UserRole.ADMIN, res1.getOrThrow().user.role)
        assertEquals("Payar", res1.getOrThrow().user.fullName)

        val res2 = authRepo.login("+255763923783", "Joharinamorah")
        assertTrue(res2.isSuccess)
    }

    @Test
    fun `seeded 5 default packages match required TZS prices`() = runBlocking {
        val pkgs = customerRepo.activePackagesFlow.first()
        assertEquals(5, pkgs.size)
        val priceMap = pkgs.associate { it.name to it.priceTzs }
        assertEquals(1000L, priceMap["Plain"])
        assertEquals(2000L, priceMap["Double"])
        assertEquals(3000L, priceMap["Diamond"])
        assertEquals(4000L, priceMap["Gold"])
        assertEquals(5000L, priceMap["Platinum"])
    }

    @Test
    fun `pending staff cannot submit expenses until approved by Admin Payar`() = runBlocking {
        val staffReg = authRepo.registerStaff("Amina Juma", "0712345678", StaffRole.COOK_PREP, "StaffPass123").getOrThrow()
        assertEquals(AccountStatus.PENDING, staffReg.user.accountStatus)

        // Attempt restricted action while PENDING -> SecurityException
        val blocked = opsRepo.submitStaffExpense(staffReg.user.id, ExpenseCategory.RAW_CASSAVA, 15000L, "Cassava sacks")
        assertTrue(blocked.isFailure)

        // Admin approves staff
        val admin = authRepo.login("+255763923783", "Joharinamorah").getOrThrow().user
        assertTrue(opsRepo.updateStaffStatus(admin.id, staffReg.user.id, AccountStatus.ACTIVE).isSuccess)

        // Now staff can submit expense
        val allowed = opsRepo.submitStaffExpense(staffReg.user.id, ExpenseCategory.RAW_CASSAVA, 15000L, "Cassava sacks")
        assertTrue(allowed.isSuccess)
    }

    @Test
    fun `live package price update notifies cart and blocks stale checkout until confirmed`() = runBlocking {
        val admin = authRepo.login("+255763923783", "Joharinamorah").getOrThrow().user
        val customer = authRepo.registerCustomer("Juma Asha", "0755001122", "Sinza Mori", "Near Mosque", "CustomerPass1").getOrThrow().user
        val diamond = customerRepo.activePackagesFlow.first().first { it.name == "Diamond" }

        assertTrue(customerRepo.addToCart(customer.id, diamond.id, 2, emptyList(), "").isSuccess)

        // Admin updates Diamond price from 3000 to 3500 TZS
        assertTrue(
            opsRepo.savePackage(
                adminId = admin.id,
                existingId = diamond.id,
                name = diamond.name,
                description = diamond.description,
                ingredients = diamond.ingredients,
                portionSize = diamond.portionSize,
                priceTzs = 3500L,
                imageKey = diamond.imageKey,
                isFeatured = diamond.isFeatured,
                isPopular = diamond.isPopular,
                offerBadge = diamond.offerBadge,
                isActive = true
            ).isSuccess
        )

        val cart = customerRepo.observeCartSummary(customer.id).first()
        assertTrue(cart.hasPriceChanges)
        assertEquals(7000L, cart.subtotalTzs)

        // Checkout with stale cart fails and auto-syncs
        val staleAttempt = customerRepo.placeOrder(
            customerId = customer.id,
            addressLine = "Sinza Mori",
            directions = "",
            paymentMethod = PaymentMethodType.CASH_ON_DELIVERY,
            paymentProvider = MobileMoneyProvider.CASH,
            mobileMoneyReference = "",
            orderNote = ""
        )
        assertTrue(staleAttempt.isFailure)

        // After cart sync, checkout succeeds at 3500 TZS x 2 + 1500 delivery = 8500 TZS
        val orderId = customerRepo.placeOrder(
            customerId = customer.id,
            addressLine = "Sinza Mori",
            directions = "",
            paymentMethod = PaymentMethodType.CASH_ON_DELIVERY,
            paymentProvider = MobileMoneyProvider.CASH,
            mobileMoneyReference = "",
            orderNote = ""
        ).getOrThrow()

        val orderDetail = customerRepo.observeOrderDetail(customer.id, orderId).first()!!
        assertEquals(8500L, orderDetail.order.totalTzs)
    }

    @Test
    fun `rider isolation, delivery stages, and financial net daily balance calculation`() = runBlocking {
        val admin = authRepo.login("+255763923783", "Joharinamorah").getOrThrow().user
        val rider1 = authRepo.registerStaff("Rider One", "0744111222", StaffRole.RIDER_DELIVERY, "RiderPass1").getOrThrow().user
        val rider2 = authRepo.registerStaff("Rider Two", "0744333444", StaffRole.RIDER_DELIVERY, "RiderPass2").getOrThrow().user
        opsRepo.updateStaffStatus(admin.id, rider1.id, AccountStatus.ACTIVE)
        opsRepo.updateStaffStatus(admin.id, rider2.id, AccountStatus.ACTIVE)

        val customer = authRepo.registerCustomer("Neema", "0766889900", "Mikocheni", "", "CustomerPass2").getOrThrow().user
        val platinum = customerRepo.activePackagesFlow.first().first { it.name == "Platinum" }
        customerRepo.addToCart(customer.id, platinum.id, 1, emptyList(), "")
        val orderId = customerRepo.placeOrder(
            customer.id, "Mikocheni", "", PaymentMethodType.CASH_ON_DELIVERY, MobileMoneyProvider.CASH, "", ""
        ).getOrThrow()

        // Customer cannot approve staff or access Admin mutations
        val unauthApprove = opsRepo.updateStaffStatus(customer.id, rider1.id, AccountStatus.SUSPENDED)
        assertTrue(unauthApprove.isFailure)

        // Assign order to Rider 1
        assertTrue(opsRepo.assignRiderToOrder(admin.id, orderId, rider1.id).isSuccess)

        // Rider 2 cannot see or update Rider 1's delivery
        assertEquals(0, opsRepo.observeRiderAssignedOrders(rider2.id).first().size)
        assertTrue(opsRepo.riderUpdateDelivery(rider2.id, orderId, DeliveryStatus.DELIVERED, true).isFailure)

        // Rider 1 completes delivery and confirms COD cash collection (5000 + 1500 = 6500 TZS)
        assertTrue(opsRepo.riderUpdateDelivery(rider1.id, orderId, DeliveryStatus.IN_TRANSIT, false).isSuccess)
        assertTrue(opsRepo.riderUpdateDelivery(rider1.id, orderId, DeliveryStatus.DELIVERED, true).isSuccess)

        val order = customerRepo.observeOrderDetail(customer.id, orderId).first()!!.order
        assertEquals(OrderStage.DELIVERED, order.orderStatus)

        // Staff submits expense 2000 TZS; Admin verifies
        opsRepo.submitStaffExpense(rider1.id, ExpenseCategory.FUEL_GAS, 2000L, "Bodaboda fuel")
        val pendingExp = opsRepo.allExpensesFlow.first().first()
        opsRepo.verifyExpenseEntry(admin.id, pendingExp.id, VerificationStatus.VERIFIED)

        // Staff also submits collection 6500 (must NOT double count with order revenue!)
        opsRepo.submitStaffRevenue(rider1.id, RevenueSourceType.STAFF_COLLECTION, PaymentMethodType.CASH_ON_DELIVERY, 6500L, "COD remit")
        val pendingRev = opsRepo.allRevenuesFlow.first().first()
        opsRepo.verifyRevenueEntry(admin.id, pendingRev.id, VerificationStatus.VERIFIED)

        val kpi = opsRepo.observeAdminKpiSnapshot().first()
        assertEquals(6500L, kpi.totalDailyRevenueTzs)
        assertEquals(6500L, kpi.staffSubmittedCollectionsTzs)
        assertEquals(2000L, kpi.totalDailyExpensesTzs)
        assertEquals(4500L, kpi.netDailyBalanceTzs)
    }
}
