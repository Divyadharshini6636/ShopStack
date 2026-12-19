ALTER TABLE products ADD COLUMN vendor_profile_id BIGINT REFERENCES vendor_profiles(id);
CREATE INDEX ix_products_vendor_profile_id ON products(vendor_profile_id);

ALTER TABLE order_items ADD COLUMN vendor_profile_id BIGINT REFERENCES vendor_profiles(id);
ALTER TABLE order_items ADD COLUMN fulfillment_status VARCHAR(24) NOT NULL DEFAULT 'PLACED';
CREATE INDEX ix_order_items_vendor_profile_id ON order_items(vendor_profile_id);
