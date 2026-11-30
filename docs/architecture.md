# Mihogo Point — Architecture & Setup Guide

## Overview
**Mihogo Point** is an Android-only Kotlin + Jetpack Compose application (`com.mihogopoint.app`) built for fried cassava (*mihogo ya kukaanga*) food ordering, rider dispatch, staff shift operations, and daily financial accounting in Tanzanian Shillings (TZS).

## Visual Separation
- **Customer App (`MihogoCustomerTheme`)**: Warm Food & Lifestyle palette (`#E85D04` Orange, `#F48C06` Amber, `#2D6A4F` Avocado Green, `#FFFDF9` Cream) with Playfair Display & Plus Jakarta Sans typography.
- **Admin & Staff App (`MihogoOperationsTheme`)**: Operations & Analytics palette (`#0F172A` Slate Navy, `#2563EB` Action Blue, `#16A34A` Profit Green, `#D97706` Pending Amber, `#DC2626` Expense Red, `#F1F5F9` Background) with Space Grotesk, Inter, and JetBrains Mono tabular figures.

## Security & Role-Based Access Control
- **Phone Normalization (`PhoneNormalizer`)**: Normalizes `+255763923783`, `0763923783`, `255763923783`, and `763923783` into canonical `+255XXXXXXXXX`.
- **Password Hashing (`PasswordHasher`)**: PBKDF2-HMAC-SHA256 with 120,000 iterations and 16-byte `SecureRandom` per-user salts, verified in constant time (`MessageDigest.isEqual`).
- **Role Enforcement (`RoleGuard`)**: Enforces `CUSTOMER`, `STAFF` (`ACTIVE` only, with sub-roles `COOK_PREP`, `RIDER_DELIVERY`, `CASHIER_ATTENDANT`), and `ADMIN` permissions inside repository transactions.
- **Admin Seeding**: Primary Admin **Payar** (`+255763923783`) is seeded via pre-computed PBKDF2 salt/hash (or `BuildConfig.ADMIN_INITIAL_PASSWORD` secret) without exposing plaintext credentials in mobile source code.

## Live Package Price Synchronization
When Admin Payar updates any package price, Room emits updated `Flow<List<PackageEntity>>` streams to all active Customer menu and cart collectors immediately, flags `hasPriceChanges` on affected cart items, and enforces latest-price validation inside the checkout DB transaction.

## Testing
Run all unit and Robolectric tests on the JVM:
```bash
gradle :app:testDebugUnitTest
```
Build the debug Android APK:
```bash
gradle :app:assembleDebug
```
