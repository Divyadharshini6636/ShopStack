ALTER TABLE customer_orders
    DROP CONSTRAINT IF EXISTS customer_orders_status_check;

ALTER TABLE customer_orders
    ADD CONSTRAINT chk_customer_orders_status
    CHECK (status IN ('PLACED', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED'));
