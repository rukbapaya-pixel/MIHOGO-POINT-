# Mihogo Point — Backend API & Real-Time Synchronization Reference

## Authentication Endpoints
- `POST /api/auth/register-customer` — Register customer with Tanzanian phone normalization (`+255XXXXXXXXX`) and password hashing.
- `POST /api/auth/register-staff` — Register staff (`COOK_PREP`, `RIDER_DELIVERY`, `CASHIER_ATTENDANT`) with automatic `PENDING` status.
- `POST /api/auth/login` — Authenticate using phone number & password; returns JWT / session token.
- `POST /api/auth/change-password` — Update password after verifying current password.

## Packages & Live Sync
- `GET /api/packages` — Retrieve active packages with current TZS prices.
- `POST /api/admin/packages` — Admin-only package creation.
- `PUT /api/admin/packages/:id` — Admin-only package update; broadcasts `packages:updated` via Socket.IO and updates customer carts.

## Orders & Deliveries
- `POST /api/orders` — Customer order creation; validates latest backend prices atomically.
- `GET /api/orders/mine` — Customer order history & 4-stage live tracking.
- `GET /api/rider/deliveries` — Rider-only deliveries assigned specifically to the authenticated rider.
- `PATCH /api/rider/deliveries/:orderId` — Rider status transitions (`ACCEPTED`, `IN_TRANSIT`, `DELIVERED`, COD cash confirmation).

## Staff & Financial Accounting
- `PATCH /api/admin/staff/:id/status` — Admin approve, reject, suspend, or reactivate staff.
- `POST /api/finance/revenue` & `POST /api/finance/expense` — Staff/Admin submissions tagged with staff ID, category, TZS amount, and `PENDING` status.
- `PATCH /api/admin/finance/:type/:id/verify` — Admin verification & reconciliation.
- `GET /api/admin/reports/daily` — Net Daily Balance = Total Daily Revenue − Total Daily Expenses (separating order revenue from staff collections).
