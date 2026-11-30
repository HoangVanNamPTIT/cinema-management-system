ALTER TABLE payment_transactions
    ADD CONSTRAINT chk_payment_transactions_approved_amount CHECK (amount <= 60000000);
