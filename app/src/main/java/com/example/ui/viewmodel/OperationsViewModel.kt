package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountStatus
import com.example.data.local.AuditLogEntity
import com.example.data.local.DailyExpenseEntity
import com.example.data.local.DailyRevenueEntity
import com.example.data.local.DeliveryStatus
import com.example.data.local.ExpenseCategory
import com.example.data.local.OrderStage
import com.example.data.local.PackageAddonEntity
import com.example.data.local.PackageEntity
import com.example.data.local.PaymentMethodType
import com.example.data.local.RevenueSourceType
import com.example.data.local.StaffRole
import com.example.data.local.UserEntity
import com.example.data.local.VerificationStatus
import com.example.data.repository.AdminKpiSnapshot
import com.example.data.repository.CustomerRepository
import com.example.data.repository.HistoricalDaySummary
import com.example.data.repository.OperationsRepository
import com.example.data.repository.OrderWithDetails
import com.example.data.repository.StaffMemberSummary
import com.example.data.repository.StaffStatsSummary
import com.example.domain.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OperationsViewModel(
    private val actorId: Long,
    private val isAdmin: Boolean,
    private val isRider: Boolean,
    private val opsRepo: OperationsRepository,
    customerRepo: CustomerRepository
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val kpis: StateFlow<AdminKpiSnapshot?> = if (isAdmin) {
        opsRepo.observeAdminKpiSnapshot().stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), null
        )
    } else MutableStateFlow(null)

    val historicalDays: StateFlow<List<HistoricalDaySummary>> = if (isAdmin) {
        opsRepo.observeHistoricalDays(7).stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    } else MutableStateFlow(emptyList())

    val allPackages: StateFlow<List<PackageEntity>> = opsRepo.allPackagesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allAddons: StateFlow<List<PackageAddonEntity>> = opsRepo.allAddonsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val staffMembers: StateFlow<List<StaffMemberSummary>> = if (isAdmin) {
        opsRepo.staffMembersFlow.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    } else MutableStateFlow(emptyList())

    val allCustomers: StateFlow<List<UserEntity>> = if (isAdmin) {
        opsRepo.allCustomersFlow.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    } else MutableStateFlow(emptyList())

    val adminOrders: StateFlow<List<OrderWithDetails>> = if (isAdmin) {
        opsRepo.allOrdersWithDetailsFlow.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    } else MutableStateFlow(emptyList())

    val riderDeliveries: StateFlow<List<OrderWithDetails>> = if (isRider) {
        opsRepo.observeRiderAssignedOrders(actorId).stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    } else MutableStateFlow(emptyList())

    val allRevenues: StateFlow<List<DailyRevenueEntity>> = if (isAdmin) {
        opsRepo.allRevenuesFlow.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    } else MutableStateFlow(emptyList())

    val allExpenses: StateFlow<List<DailyExpenseEntity>> = if (isAdmin) {
        opsRepo.allExpensesFlow.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    } else MutableStateFlow(emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = if (isAdmin) {
        opsRepo.auditLogsFlow.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
    } else MutableStateFlow(emptyList())

    val staffOwnStats: StateFlow<StaffStatsSummary?> = if (!isAdmin) {
        opsRepo.observeStaffFinanceStats(actorId).stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), null
        )
    } else MutableStateFlow(null)

    val deliveryFeeTzs: StateFlow<Long> = customerRepo.deliveryFeeTzsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 1500L
    )

    val specialOfferBanner: StateFlow<String> = customerRepo.specialOfferBannerFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ""
    )

    fun clearMessage() {
        _message.value = null
    }

    // Admin package actions
    fun savePackage(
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
    ) {
        viewModelScope.launch {
            opsRepo.savePackage(
                adminId = actorId,
                existingId = existingId,
                name = name,
                description = description,
                ingredients = ingredients,
                portionSize = portionSize,
                priceTzs = priceTzs,
                imageKey = imageKey,
                isFeatured = isFeatured,
                isPopular = isPopular,
                offerBadge = offerBadge,
                isActive = isActive
            ).onSuccess {
                _message.value = "Package saved and synced live to Customer menus & carts."
            }.onFailure {
                _message.value = it.message ?: "Failed to save package"
            }
        }
    }

    fun togglePackageActive(packageId: Long, active: Boolean) {
        viewModelScope.launch {
            opsRepo.togglePackageActive(actorId, packageId, active)
                .onSuccess { _message.value = if (active) "Package activated" else "Package deactivated" }
                .onFailure { _message.value = it.message ?: "Action failed" }
        }
    }

    fun deletePackage(packageId: Long) {
        viewModelScope.launch {
            opsRepo.deletePackageSafely(actorId, packageId)
                .onSuccess { _message.value = "Package deleted" }
                .onFailure { _message.value = it.message ?: "Cannot delete package" }
        }
    }

    fun saveAddon(name: String, priceTzs: Long) {
        viewModelScope.launch {
            opsRepo.saveAddon(actorId, name, priceTzs)
                .onSuccess { _message.value = "Add-on saved" }
                .onFailure { _message.value = it.message ?: "Failed to save add-on" }
        }
    }

    fun updateDeliveryFee(feeTzs: Long) {
        viewModelScope.launch {
            opsRepo.updateDeliveryFee(actorId, feeTzs)
                .onSuccess { _message.value = "Delivery fee updated to ${Formatters.formatTzs(feeTzs)}" }
                .onFailure { _message.value = it.message ?: "Failed to update delivery fee" }
        }
    }

    fun updateSpecialOffer(offerText: String) {
        viewModelScope.launch {
            opsRepo.updateSpecialOffer(actorId, offerText)
                .onSuccess { _message.value = "Special offer banner updated" }
                .onFailure { _message.value = it.message ?: "Failed to update offer" }
        }
    }

    // Staff management
    fun updateStaffStatus(staffUserId: Long, newStatus: AccountStatus) {
        viewModelScope.launch {
            opsRepo.updateStaffStatus(actorId, staffUserId, newStatus)
                .onSuccess { _message.value = "Staff status set to ${newStatus.name}" }
                .onFailure { _message.value = it.message ?: "Status update failed" }
        }
    }

    fun updateStaffRole(staffUserId: Long, newRole: StaffRole) {
        viewModelScope.launch {
            opsRepo.updateStaffRole(actorId, staffUserId, newRole)
                .onSuccess { _message.value = "Staff role updated to ${newRole.label}" }
                .onFailure { _message.value = it.message ?: "Role update failed" }
        }
    }

    // Orders & deliveries
    fun advanceOrderStage(orderId: Long, nextStage: OrderStage) {
        viewModelScope.launch {
            opsRepo.adminAdvanceOrderStage(actorId, orderId, nextStage)
                .onSuccess { _message.value = "Order updated to ${nextStage.title}" }
                .onFailure { _message.value = it.message ?: "Update failed" }
        }
    }

    fun confirmOrderPayment(orderId: Long) {
        viewModelScope.launch {
            opsRepo.adminConfirmOrderPayment(actorId, orderId)
                .onSuccess { _message.value = "Payment confirmed" }
                .onFailure { _message.value = it.message ?: "Failed to confirm payment" }
        }
    }

    fun assignRider(orderId: Long, riderId: Long) {
        viewModelScope.launch {
            opsRepo.assignRiderToOrder(actorId, orderId, riderId)
                .onSuccess { _message.value = "Rider assigned to order" }
                .onFailure { _message.value = it.message ?: "Failed to assign rider" }
        }
    }

    // Rider actions
    fun riderUpdateDelivery(orderId: Long, action: DeliveryStatus, confirmPaymentCollected: Boolean = false) {
        viewModelScope.launch {
            opsRepo.riderUpdateDelivery(actorId, orderId, action, confirmPaymentCollected)
                .onSuccess { _message.value = "Delivery updated: ${action.label}" }
                .onFailure { _message.value = it.message ?: "Failed to update delivery" }
        }
    }

    // Financial submissions & verification
    fun submitRevenue(
        sourceType: RevenueSourceType,
        paymentMethod: PaymentMethodType,
        amountTzs: Long,
        description: String
    ) {
        viewModelScope.launch {
            opsRepo.submitStaffRevenue(actorId, sourceType, paymentMethod, amountTzs, description)
                .onSuccess { _message.value = "Revenue entry recorded" }
                .onFailure { _message.value = it.message ?: "Failed to record revenue" }
        }
    }

    fun submitExpense(category: ExpenseCategory, amountTzs: Long, description: String) {
        viewModelScope.launch {
            opsRepo.submitStaffExpense(actorId, category, amountTzs, description)
                .onSuccess { _message.value = "Expense entry recorded" }
                .onFailure { _message.value = it.message ?: "Failed to record expense" }
        }
    }

    fun submitShiftHandover(note: String) {
        viewModelScope.launch {
            opsRepo.submitShiftHandover(actorId, note)
                .onSuccess { _message.value = "Shift handover submitted" }
                .onFailure { _message.value = it.message ?: "Failed to submit handover" }
        }
    }

    fun verifyRevenue(revenueId: Long, status: VerificationStatus) {
        viewModelScope.launch {
            opsRepo.verifyRevenueEntry(actorId, revenueId, status)
                .onSuccess { _message.value = "Revenue marked ${status.label}" }
                .onFailure { _message.value = it.message ?: "Verification failed" }
        }
    }

    fun verifyExpense(expenseId: Long, status: VerificationStatus) {
        viewModelScope.launch {
            opsRepo.verifyExpenseEntry(actorId, expenseId, status)
                .onSuccess { _message.value = "Expense marked ${status.label}" }
                .onFailure { _message.value = it.message ?: "Verification failed" }
        }
    }

    class Factory(
        private val actorId: Long,
        private val isAdmin: Boolean,
        private val isRider: Boolean,
        private val opsRepo: OperationsRepository,
        private val customerRepo: CustomerRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OperationsViewModel(actorId, isAdmin, isRider, opsRepo, customerRepo) as T
        }
    }
}
