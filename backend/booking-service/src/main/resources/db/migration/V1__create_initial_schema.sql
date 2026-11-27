CREATE TABLE showtime_booking_controls (
    showtime_id BIGINT NOT NULL,
    schedule_version BIGINT NOT NULL,
    room_id BIGINT NULL,
    start_time DATETIME(6) NULL,
    end_time DATETIME(6) NULL,
    inventory_initialized BOOLEAN NOT NULL DEFAULT FALSE,
    control_state VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'OPEN',
    highest_fencing_token BIGINT NOT NULL DEFAULT 0,
    active_operation_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NULL,
    cancellation_operation_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NULL,
    cancellation_blocked_at DATETIME(6) NULL,
    cancellation_finalized_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (showtime_id),
    CONSTRAINT chk_booking_control_versions CHECK (schedule_version >= 1 AND highest_fencing_token >= 0),
    CONSTRAINT chk_booking_control_initialized CHECK (
        inventory_initialized IN (0, 1)
        AND (NOT inventory_initialized OR (room_id IS NOT NULL AND start_time IS NOT NULL AND end_time IS NOT NULL))
    ),
    CONSTRAINT chk_booking_control_state CHECK (
        (control_state = 'OPEN' AND active_operation_id IS NULL AND cancellation_operation_id IS NULL
            AND cancellation_blocked_at IS NULL AND cancellation_finalized_at IS NULL)
        OR (control_state = 'MUTATION_BLOCKED' AND active_operation_id IS NOT NULL
            AND cancellation_operation_id IS NULL AND cancellation_blocked_at IS NULL AND cancellation_finalized_at IS NULL)
        OR (control_state = 'CANCELLATION_BLOCKED' AND active_operation_id IS NOT NULL
            AND cancellation_operation_id IS NOT NULL AND active_operation_id = cancellation_operation_id
            AND cancellation_blocked_at IS NOT NULL AND cancellation_finalized_at IS NULL)
        OR (control_state = 'CANCELLED' AND active_operation_id IS NULL AND cancellation_operation_id IS NOT NULL
            AND cancellation_blocked_at IS NOT NULL AND cancellation_finalized_at IS NOT NULL)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE booking_orders (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    showtime_id BIGINT NOT NULL,
    schedule_version BIGINT NOT NULL,
    creation_operation_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    status VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'PENDING_PAYMENT',
    seat_count INT NOT NULL,
    unit_price BIGINT NOT NULL,
    total_amount BIGINT NOT NULL,
    movie_id BIGINT NOT NULL,
    movie_title VARCHAR(255) NOT NULL,
    room_id BIGINT NOT NULL,
    room_name VARCHAR(100) NOT NULL,
    showtime_start DATETIME(6) NOT NULL,
    showtime_end DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    confirmed_at DATETIME(6) NULL,
    cancelled_at DATETIME(6) NULL,
    expired_at DATETIME(6) NULL,
    cancellation_reason VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_booking_orders_control FOREIGN KEY (showtime_id)
        REFERENCES showtime_booking_controls (showtime_id) ON DELETE RESTRICT,
    CONSTRAINT uq_booking_orders_creation UNIQUE (creation_operation_id),
    CONSTRAINT uq_booking_orders_showtime UNIQUE (id, showtime_id),
    CONSTRAINT chk_booking_orders_amounts CHECK (
        seat_count BETWEEN 1 AND 6 AND unit_price > 0 AND total_amount = seat_count * unit_price
    ),
    CONSTRAINT chk_booking_orders_times CHECK (
        showtime_end > showtime_start AND expires_at = TIMESTAMPADD(SECOND, 300, created_at)
    ),
    CONSTRAINT chk_booking_orders_state CHECK (
        status IN ('PENDING_PAYMENT', 'PAYMENT_PROCESSING', 'CONFIRMED', 'CANCELLED', 'EXPIRED')
        AND ((status = 'CONFIRMED') = (confirmed_at IS NOT NULL))
        AND ((status = 'CANCELLED') = (cancelled_at IS NOT NULL))
        AND ((status = 'EXPIRED') = (expired_at IS NOT NULL))
        AND ((status = 'CANCELLED') = (cancellation_reason IS NOT NULL))
        AND (cancellation_reason IS NULL OR cancellation_reason IN ('USER_CANCELLED', 'SHOWTIME_CANCELLED'))
    ),
    INDEX idx_booking_orders_user_created (user_id, created_at),
    INDEX idx_booking_orders_status_expiry (status, expires_at),
    INDEX idx_booking_orders_showtime_status (showtime_id, status, id),
    INDEX idx_booking_orders_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE showtime_seats (
    id BIGINT NOT NULL AUTO_INCREMENT,
    showtime_id BIGINT NOT NULL,
    physical_seat_id BIGINT NOT NULL,
    seat_code VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    `row_number` INT NOT NULL,
    column_number INT NOT NULL,
    status VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'AVAILABLE',
    current_order_id BIGINT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_showtime_seats_control FOREIGN KEY (showtime_id)
        REFERENCES showtime_booking_controls (showtime_id) ON DELETE RESTRICT,
    CONSTRAINT fk_showtime_seats_order FOREIGN KEY (current_order_id, showtime_id)
        REFERENCES booking_orders (id, showtime_id) ON DELETE RESTRICT,
    CONSTRAINT uq_showtime_seats_physical UNIQUE (showtime_id, physical_seat_id),
    CONSTRAINT uq_showtime_seats_code UNIQUE (showtime_id, seat_code),
    CONSTRAINT uq_showtime_seats_showtime UNIQUE (id, showtime_id),
    CONSTRAINT chk_showtime_seats_position CHECK (`row_number` > 0 AND column_number > 0),
    CONSTRAINT chk_showtime_seats_owner CHECK (
        (status = 'AVAILABLE' AND current_order_id IS NULL)
        OR (status IN ('HELD', 'BOOKED') AND current_order_id IS NOT NULL)
    ),
    INDEX idx_showtime_seats_showtime_status (showtime_id, status),
    INDEX idx_showtime_seats_order_showtime (current_order_id, showtime_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE booking_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    showtime_id BIGINT NOT NULL,
    showtime_seat_id BIGINT NOT NULL,
    physical_seat_id BIGINT NOT NULL,
    seat_code VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    `row_number` INT NOT NULL,
    column_number INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_booking_items_order FOREIGN KEY (order_id, showtime_id)
        REFERENCES booking_orders (id, showtime_id) ON DELETE RESTRICT,
    CONSTRAINT fk_booking_items_seat FOREIGN KEY (showtime_seat_id, showtime_id)
        REFERENCES showtime_seats (id, showtime_id) ON DELETE RESTRICT,
    CONSTRAINT uq_booking_items_order_seat UNIQUE (order_id, showtime_seat_id),
    CONSTRAINT chk_booking_items_position CHECK (
        `row_number` > 0 AND column_number > 0 AND CHAR_LENGTH(TRIM(seat_code)) > 0
    ),
    INDEX idx_booking_items_seat_showtime (showtime_seat_id, showtime_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE tickets (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    ticket_code CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    issued_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_tickets_order FOREIGN KEY (order_id) REFERENCES booking_orders (id) ON DELETE RESTRICT,
    CONSTRAINT uq_tickets_order UNIQUE (order_id),
    CONSTRAINT uq_tickets_code UNIQUE (ticket_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE payment_attempts (
    id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    order_id BIGINT NOT NULL,
    idempotency_key VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    amount BIGINT NOT NULL,
    simulation_outcome VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    status VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'PROCESSING',
    payment_transaction_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NULL,
    accepted_at DATETIME(6) NOT NULL,
    resolved_at DATETIME(6) NULL,
    next_reconciliation_at DATETIME(6) NULL,
    last_checked_at DATETIME(6) NULL,
    last_observation VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NULL,
    reconciliation_count INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    reserved_order_key BIGINT GENERATED ALWAYS AS (
        CASE WHEN status IN ('PROCESSING', 'SUCCESS') THEN order_id ELSE NULL END
    ) STORED,
    PRIMARY KEY (id),
    CONSTRAINT fk_payment_attempts_order FOREIGN KEY (order_id) REFERENCES booking_orders (id) ON DELETE RESTRICT,
    CONSTRAINT uq_payment_attempts_order_key UNIQUE (order_id, idempotency_key),
    CONSTRAINT uq_payment_attempts_transaction UNIQUE (payment_transaction_id),
    CONSTRAINT uq_payment_attempts_reserved_order UNIQUE (reserved_order_key),
    CONSTRAINT chk_payment_attempts_key CHECK (
        CHAR_LENGTH(idempotency_key) = 36 AND REGEXP_LIKE(
            idempotency_key, '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$', 'c'
        )
    ),
    CONSTRAINT chk_payment_attempts_amount CHECK (amount > 0),
    CONSTRAINT chk_payment_attempts_count CHECK (reconciliation_count >= 0),
    CONSTRAINT chk_payment_attempts_outcome CHECK (simulation_outcome IN ('SUCCESS', 'FAILED')),
    CONSTRAINT chk_payment_attempts_state CHECK (
        (status = 'PROCESSING' AND resolved_at IS NULL AND next_reconciliation_at IS NOT NULL)
        OR (status IN ('SUCCESS', 'FAILED') AND payment_transaction_id IS NOT NULL
            AND resolved_at IS NOT NULL AND next_reconciliation_at IS NULL)
    ),
    INDEX idx_payment_attempts_reconcile (status, next_reconciliation_at),
    INDEX idx_payment_attempts_order_accepted (order_id, accepted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE booking_coordination_operations (
    operation_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    showtime_id BIGINT NOT NULL,
    operation_type VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    schedule_version BIGINT NOT NULL,
    fencing_token BIGINT NOT NULL,
    operation_state VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'IN_PROGRESS',
    operation_context JSON NOT NULL,
    terminal_result JSON NULL,
    blocked_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    completed_at DATETIME(6) NULL,
    PRIMARY KEY (operation_id),
    CONSTRAINT fk_booking_coordination_control FOREIGN KEY (showtime_id)
        REFERENCES showtime_booking_controls (showtime_id) ON DELETE RESTRICT,
    CONSTRAINT uq_booking_coordination_fence UNIQUE (showtime_id, fencing_token),
    CONSTRAINT chk_booking_coordination_type CHECK (
        operation_type IN ('CREATE_BOOKING', 'UPDATE_SHOWTIME', 'CANCEL_SHOWTIME')
    ),
    CONSTRAINT chk_booking_coordination_versions CHECK (schedule_version >= 1 AND fencing_token > 0),
    CONSTRAINT chk_booking_coordination_state CHECK (
        (operation_state IN ('COMPLETED', 'REJECTED', 'ABORTED')
            AND terminal_result IS NOT NULL AND completed_at IS NOT NULL)
        OR (operation_state IN ('IN_PROGRESS', 'BLOCK_ESTABLISHED') AND terminal_result IS NULL)
    ),
    INDEX idx_booking_coordination_showtime_state (showtime_id, operation_state),
    INDEX idx_booking_coordination_state_updated (operation_state, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
