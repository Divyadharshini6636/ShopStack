ALTER TABLE order_items ADD COLUMN fulfillment_updated_at TIMESTAMPTZ;
UPDATE order_items oi
SET fulfillment_updated_at = co.created_at
FROM customer_orders co
WHERE oi.order_id = co.id;
ALTER TABLE order_items ALTER COLUMN fulfillment_updated_at SET DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE order_items ALTER COLUMN fulfillment_updated_at SET NOT NULL;
