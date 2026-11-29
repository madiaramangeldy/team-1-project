-- =====================================================================
-- V3: US-12 сату дашборды үшін статистика кестесі.
-- Бұл кестені тек Observer тыңдаушысы (SalesStatsListener) толтырады:
-- тапсырыс төленгенде (OrderPaidEvent) әр өнімнің күндік сатылымы жинақталады.
-- Дашборд ауыр JOIN-сыз, дайын жиынтықтан оқиды.
-- =====================================================================

CREATE TABLE farmer_sales (
    id           BIGSERIAL PRIMARY KEY,
    farmer_id    BIGINT        NOT NULL REFERENCES farmer_profiles (id),
    sale_date    DATE          NOT NULL,
    product_name VARCHAR(150)  NOT NULL,
    sold_kg      NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (sold_kg >= 0),
    revenue      NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (revenue >= 0),
    orders_count INT           NOT NULL DEFAULT 0 CHECK (orders_count >= 0),
    CONSTRAINT uq_farmer_sales UNIQUE (farmer_id, sale_date, product_name)
);

CREATE INDEX idx_farmer_sales_farmer_date ON farmer_sales (farmer_id, sale_date);
