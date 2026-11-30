package com.example.data.local

enum class UserRole {
    CUSTOMER,
    STAFF,
    ADMIN
}

enum class AccountStatus {
    ACTIVE,
    PENDING,
    SUSPENDED,
    REJECTED
}

enum class StaffRole(val label: String) {
    COOK_PREP("Cook / Prep"),
    RIDER_DELIVERY("Rider / Delivery"),
    CASHIER_ATTENDANT("Cashier / Attendant")
}

enum class OrderStage(val stepIndex: Int, val title: String, val subtitle: String) {
    ORDER_RECEIVED(1, "Order Received", "Customer order successfully submitted."),
    PREPARING_FRYING(2, "Preparing / Frying", "The kitchen is preparing the mihogo."),
    OUT_FOR_DELIVERY(3, "Out for Delivery", "The rider has collected the order."),
    DELIVERED(4, "Delivered", "Customer has received the order."),
    CANCELLED(0, "Cancelled", "Order was cancelled.")
}

enum class PaymentMethodType(val label: String) {
    MOBILE_MONEY("Mobile Money"),
    CASH_ON_DELIVERY("Cash on Delivery")
}

enum class MobileMoneyProvider(val label: String) {
    MPESA("M-Pesa (Vodacom)"),
    AIRTEL_MONEY("Airtel Money"),
    TIGO_PESA("Mixx by Yas / Tigo Pesa"),
    HALOPESA("HaloPesa"),
    CASH("Cash on Delivery")
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    PAID("Paid"),
    COLLECTED_ON_DELIVERY("Collected on Delivery"),
    FAILED("Failed"),
    REFUNDED("Refunded")
}

enum class VerificationStatus(val label: String) {
    PENDING("Pending"),
    VERIFIED("Verified"),
    REJECTED("Rejected"),
    RECONCILED("Reconciled")
}

enum class ExpenseCategory(val label: String) {
    RAW_CASSAVA("Raw Cassava"),
    FRYING_OIL("Frying Oil"),
    KACHUMBARI_INGREDIENTS("Kachumbari Ingredients"),
    AVOCADOS("Avocados"),
    PACKAGING("Packaging"),
    FUEL_GAS("Fuel / Gas"),
    OTHER_OPERATING("Other Operating Expenses")
}

enum class RevenueSourceType(val label: String) {
    STAFF_COLLECTION("Staff Cash Collection"),
    DIRECT_CASH_SALE("Direct Counter Cash Sale"),
    MOBILE_SETTLEMENT("Mobile Money Settlement")
}

enum class DeliveryStatus(val label: String) {
    ASSIGNED("Assigned to Rider"),
    ACCEPTED("Accepted by Rider"),
    IN_TRANSIT("Out for Delivery"),
    DELIVERED("Delivered")
}
