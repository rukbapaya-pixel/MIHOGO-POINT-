package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CustomerAddressEntity
import com.example.data.local.MobileMoneyProvider
import com.example.data.local.PackageAddonEntity
import com.example.data.local.PackageEntity
import com.example.data.local.PaymentMethodType
import com.example.data.repository.CartSummary
import com.example.data.repository.CustomerRepository
import com.example.data.repository.OrderWithDetails
import com.example.data.repository.PriceSyncBanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CustomerViewModel(
    private val customerId: Long,
    private val repo: CustomerRepository
) : ViewModel() {

    val activePackages: StateFlow<List<PackageEntity>> = repo.activePackagesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val activeAddons: StateFlow<List<PackageAddonEntity>> = repo.activeAddonsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val cartSummary: StateFlow<CartSummary> = repo.observeCartSummary(customerId).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), CartSummary()
    )

    val addresses: StateFlow<List<CustomerAddressEntity>> = repo.observeCustomerAddresses(customerId).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val orders: StateFlow<List<OrderWithDetails>> = repo.observeCustomerOrders(customerId).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val specialOfferBanner: StateFlow<String> = repo.specialOfferBannerFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ""
    )

    val deliveryFeeTzs: StateFlow<Long> = repo.deliveryFeeTzsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 1500L
    )

    private val _livePriceAlert = MutableStateFlow<PriceSyncBanner?>(null)
    val livePriceAlert: StateFlow<PriceSyncBanner?> = _livePriceAlert.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        viewModelScope.launch {
            repo.priceSyncEvents.collect { banner ->
                _livePriceAlert.value = banner
            }
        }
    }

    fun observeOrderDetail(orderId: Long): Flow<OrderWithDetails?> =
        repo.observeOrderDetail(customerId, orderId)

    fun dismissPriceAlert() {
        _livePriceAlert.value = null
    }

    fun clearMessage() {
        _message.value = null
    }

    fun addToCart(
        pkg: PackageEntity,
        quantity: Int,
        selectedAddons: List<PackageAddonEntity>,
        specialInstructions: String,
        onAdded: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repo.addToCart(customerId, pkg.id, quantity, selectedAddons, specialInstructions)
            res.onSuccess {
                _message.value = "Added ${quantity}x ${pkg.name} to cart"
                onAdded()
            }.onFailure {
                _message.value = it.message ?: "Could not add item"
            }
        }
    }

    fun updateQuantity(cartItemId: Long, delta: Int) {
        viewModelScope.launch {
            repo.updateCartQuantity(customerId, cartItemId, delta)
        }
    }

    fun removeCartItem(cartItemId: Long) {
        viewModelScope.launch {
            repo.removeCartItem(customerId, cartItemId)
        }
    }

    fun acceptCartPriceChanges() {
        viewModelScope.launch {
            repo.acknowledgeCartPriceUpdates(customerId)
            _message.value = "Cart updated to latest approved Mihogo Point prices."
        }
    }

    fun addAddress(label: String, addressLine: String, directions: String, isDefault: Boolean) {
        viewModelScope.launch {
            val res = repo.addCustomerAddress(customerId, label, addressLine, directions, isDefault)
            res.onSuccess { _message.value = "Address saved" }
                .onFailure { _message.value = it.message ?: "Failed to save address" }
        }
    }

    fun setDefaultAddress(addressId: Long) {
        viewModelScope.launch {
            repo.setDefaultAddress(customerId, addressId)
        }
    }

    fun deleteAddress(addressId: Long) {
        viewModelScope.launch {
            repo.deleteAddress(customerId, addressId)
        }
    }

    fun placeOrder(
        addressLine: String,
        directions: String,
        paymentMethod: PaymentMethodType,
        provider: MobileMoneyProvider,
        mobileMoneyRef: String,
        orderNote: String,
        onSuccessOrder: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val res = repo.placeOrder(
                customerId = customerId,
                addressLine = addressLine,
                directions = directions,
                paymentMethod = paymentMethod,
                paymentProvider = provider,
                mobileMoneyReference = mobileMoneyRef,
                orderNote = orderNote
            )
            res.onSuccess { orderId ->
                _message.value = "Order submitted! Track your mihogo live."
                onSuccessOrder(orderId)
            }.onFailure {
                _message.value = it.message ?: "Could not place order"
            }
        }
    }

    fun cancelOrder(orderId: Long) {
        viewModelScope.launch {
            val res = repo.cancelOrder(customerId, orderId)
            res.onSuccess { _message.value = "Order cancelled" }
                .onFailure { _message.value = it.message ?: "Cannot cancel order" }
        }
    }

    class Factory(
        private val customerId: Long,
        private val repo: CustomerRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CustomerViewModel(customerId, repo) as T
        }
    }
}
