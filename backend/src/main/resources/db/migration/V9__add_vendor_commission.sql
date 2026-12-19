ALTER TABLE vendor_profiles ADD COLUMN commission_rate NUMERIC(5,2) NOT NULL DEFAULT 10.00;
ALTER TABLE vendor_profiles ADD CONSTRAINT chk_vendor_commission_rate CHECK (commission_rate >= 0 AND commission_rate <= 100);
