-- Mihogo Point Normalized PostgreSQL Schema (14 Core Tables)

CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    phone_normalized VARCHAR(20) NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    password_salt TEXT NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('CUSTOMER', 'STAFF', 'ADMIN')),
    account_status VARCHAR(20) NOT NULL CHECK (account_status IN ('ACTIVE', 'PENDING', 'SUSPENDED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS staff_profiles (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    staff_role VARCHAR(30) NOT NULL CHECK (staff_role IN ('COOK_PREP', 'RIDER_DELIVERY', 'CASHIER_ATTENDANT')),
    assigned_tasks TEXT NOT NULL DEFAULT '',
    shift_handover_note TEXT NOT NULL DEFAULT '',
    shift_submitted_at TIMESTAMPTZ,
    approved_by_admin_id BIGINT REFERENCES users(id),
    approved_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS packages (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE,
    description TEXT NOT NULL,
    ingredients TEXT NOT NULL,
    portion_size VARCHAR(80) NOT NULL,
    price_tzs BIGINT NOT NULL CHECK (price_tzs >= 0),
    image_key VARCHAR(64) NOT NULL,
    is_featured BOOLEAN NOT NULL DEFAULT FALSE,
    is_popular BOOLEAN NOT NULL DEFAULT FALSE,
    offer_badge VARCHAR(64),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    price_version INT NOT NULL DEFAULT 1,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS package_addons (
    id BIGSERIAL PRIMARY KEY,
    package_id BIGINT REFERENCES packages(id) ON DELETE CASCADE,
    name VARCHAR(80) NOT NULL,
    price_tzs BIGINT NOT NULL CHECK (price_tzs >= 0),
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS customer_addresses (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    label VARCHAR(50) NOT NULL,
    address_line TEXT NOT NULL,
    directions TEXT NOT NULL DEFAULT '',
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS orders (
    id BIGSERIAL PRIMARY KEY,
    order_number VARCHAR(32) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    customer_name VARCHAR(120) NOT NULL,
    customer_phone VARCHAR(20) NOT NULL,
    delivery_address TEXT NOT NULL,
    delivery_directions TEXT NOT NULL DEFAULT '',
    subtotal_tzs BIGINT NOT NULL CHECK (subtotal_tzs >= 0),
    delivery_fee_tzs BIGINT NOT NULL CHECK (delivery_fee_tzs >= 0),
    total_tzs BIGINT NOT NULL CHECK (total_tzs >= 0),
    payment_method VARCHAR(30) NOT NULL CHECK (payment_method IN ('MOBILE_MONEY', 'CASH_ON_DELIVERY')),
    payment_provider VARCHAR(30) NOT NULL CHECK (payment_provider IN ('MPESA', 'AIRTEL_MONEY', 'TIGO_PESA', 'HALOPESA', 'CASH')),
    payment_status VARCHAR(30) NOT NULL CHECK (payment_status IN ('PENDING', 'PAID', 'COLLECTED_ON_DELIVERY', 'FAILED', 'REFUNDED')),
    order_status VARCHAR(30) NOT NULL CHECK (order_status IN ('ORDER_RECEIVED', 'PREPARING_FRYING', 'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED')),
    special_instructions TEXT NOT NULL DEFAULT '',
    assigned_rider_id BIGINT REFERENCES users(id),
    business_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS order_items (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    package_id BIGINT NOT NULL REFERENCES packages(id) ON DELETE RESTRICT,
    package_name VARCHAR(80) NOT NULL,
    unit_price_tzs BIGINT NOT NULL CHECK (unit_price_tzs >= 0),
    quantity INT NOT NULL CHECK (quantity > 0),
    addons_summary TEXT NOT NULL DEFAULT '',
    addons_price_tzs BIGINT NOT NULL DEFAULT 0,
    line_total_tzs BIGINT NOT NULL CHECK (line_total_tzs >= 0)
);

CREATE TABLE IF NOT EXISTS order_status_history (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL,
    note TEXT NOT NULL DEFAULT '',
    changed_by_user_id BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS delivery_assignments (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL UNIQUE REFERENCES orders(id) ON DELETE CASCADE,
    rider_id BIGINT NOT NULL REFERENCES users(id),
    rider_name VARCHAR(120) NOT NULL,
    status VARCHAR(30) NOT NULL CHECK (status IN ('ASSIGNED', 'ACCEPTED', 'IN_TRANSIT', 'DELIVERED')),
    assigned_by_admin_id BIGINT NOT NULL REFERENCES users(id),
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    accepted_at TIMESTAMPTZ,
    started_at TIMESTAMPTZ,
    delivered_at TIMESTAMPTZ,
    payment_collected_confirmed BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS payments (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    amount_tzs BIGINT NOT NULL CHECK (amount_tzs >= 0),
    payment_method VARCHAR(30) NOT NULL,
    provider VARCHAR(30) NOT NULL,
    transaction_reference VARCHAR(120) NOT NULL UNIQUE,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS daily_revenues (
    id BIGSERIAL PRIMARY KEY,
    staff_id BIGINT NOT NULL REFERENCES users(id),
    staff_name VARCHAR(120) NOT NULL,
    source_type VARCHAR(30) NOT NULL CHECK (source_type IN ('STAFF_COLLECTION', 'DIRECT_CASH_SALE', 'MOBILE_SETTLEMENT')),
    payment_method VARCHAR(30) NOT NULL,
    amount_tzs BIGINT NOT NULL CHECK (amount_tzs > 0),
    description TEXT NOT NULL,
    business_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    verification_status VARCHAR(20) NOT NULL CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED', 'RECONCILED')),
    verified_by_admin_id BIGINT REFERENCES users(id),
    verified_at TIMESTAMPTZ,
    admin_note TEXT
);

CREATE TABLE IF NOT EXISTS daily_expenses (
    id BIGSERIAL PRIMARY KEY,
    staff_id BIGINT NOT NULL REFERENCES users(id),
    staff_name VARCHAR(120) NOT NULL,
    category VARCHAR(40) NOT NULL CHECK (category IN ('RAW_CASSAVA', 'FRYING_OIL', 'KACHUMBARI_INGREDIENTS', 'AVOCADOS', 'PACKAGING', 'FUEL_GAS', 'OTHER_OPERATING')),
    amount_tzs BIGINT NOT NULL CHECK (amount_tzs > 0),
    description TEXT NOT NULL,
    business_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    verification_status VARCHAR(20) NOT NULL CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED', 'RECONCILED')),
    verified_by_admin_id BIGINT REFERENCES users(id),
    verified_at TIMESTAMPTZ,
    admin_note TEXT
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGSERIAL PRIMARY KEY,
    actor_user_id BIGINT NOT NULL,
    actor_name VARCHAR(120) NOT NULL,
    actor_role VARCHAR(20) NOT NULL,
    action_type VARCHAR(64) NOT NULL,
    target_entity VARCHAR(64) NOT NULL,
    target_id VARCHAR(64) NOT NULL,
    details TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS app_settings (
    setting_key VARCHAR(64) PRIMARY KEY,
    setting_value TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_orders_customer ON orders(customer_id);
CREATE INDEX IF NOT EXISTS idx_orders_rider ON orders(assigned_rider_id);
CREATE INDEX IF NOT EXISTS idx_orders_date ON orders(business_date);
CREATE INDEX IF NOT EXISTS idx_revenues_date ON daily_revenues(business_date);
CREATE INDEX IF NOT EXISTS idx_expenses_date ON daily_expenses(business_date);
CREATE INDEX IF NOT EXISTS idx_audit_created ON audit_logs(created_at DESC);
