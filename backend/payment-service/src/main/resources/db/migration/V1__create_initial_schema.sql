CREATE TABLE payment_transactions (
    id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    payment_attempt_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    order_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    amount BIGINT NOT NULL,
    simulation_outcome VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    status VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'PENDING',
    booking_accepted_at DATETIME(6) NOT NULL,
    accepted_at DATETIME(6) NOT NULL,
    completed_at DATETIME(6) NULL,
    next_processing_at DATETIME(6) NULL,
    last_processing_at DATETIME(6) NULL,
    processing_count INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    reserved_order_key BIGINT GENERATED ALWAYS AS (
        CASE WHEN status IN ('PENDING', 'SUCCESS') THEN order_id ELSE NULL END
    ) STORED,
    PRIMARY KEY (id),
    CONSTRAINT uq_payment_transactions_attempt UNIQUE (payment_attempt_id),
    CONSTRAINT uq_payment_transactions_reserved_order UNIQUE (reserved_order_key),
    CONSTRAINT chk_payment_transactions_amount CHECK (amount > 0),
    CONSTRAINT chk_payment_transactions_count CHECK (processing_count >= 0),
    CONSTRAINT chk_payment_transactions_outcome CHECK (simulation_outcome IN ('SUCCESS', 'FAILED')),
    CONSTRAINT chk_payment_transactions_state CHECK (
        (status = 'PENDING' AND completed_at IS NULL AND next_processing_at IS NOT NULL)
        OR (
            status IN ('SUCCESS', 'FAILED') AND status = simulation_outcome
            AND completed_at IS NOT NULL AND next_processing_at IS NULL
        )
    ),
    INDEX idx_payment_transactions_order_accepted (order_id, accepted_at),
    INDEX idx_payment_transactions_processing (status, next_processing_at),
    INDEX idx_payment_transactions_accepted_id (accepted_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
