ALTER TABLE booking_orders
    ADD CONSTRAINT chk_booking_orders_approved_amounts CHECK (
        unit_price <= 10000000 AND total_amount <= 60000000
    );

ALTER TABLE payment_attempts
    ADD CONSTRAINT chk_payment_attempts_approved_amount CHECK (amount <= 60000000);
