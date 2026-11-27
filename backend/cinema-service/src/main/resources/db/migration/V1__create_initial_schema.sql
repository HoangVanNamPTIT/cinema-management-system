CREATE TABLE movies (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    description TEXT NULL,
    duration_minutes INT NOT NULL,
    release_date DATE NOT NULL,
    poster_url VARCHAR(1024) NULL,
    is_visible BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_movies_title CHECK (CHAR_LENGTH(TRIM(title)) > 0),
    CONSTRAINT chk_movies_duration CHECK (duration_minutes > 0),
    INDEX idx_movies_visible_release (is_visible, release_date),
    INDEX idx_movies_title (title)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE genres (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) COLLATE utf8mb4_0900_as_ci NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_genres_name UNIQUE (name),
    CONSTRAINT chk_genres_name CHECK (CHAR_LENGTH(TRIM(name)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE movie_genres (
    movie_id BIGINT NOT NULL,
    genre_id BIGINT NOT NULL,
    PRIMARY KEY (movie_id, genre_id),
    CONSTRAINT fk_movie_genres_movie FOREIGN KEY (movie_id) REFERENCES movies (id) ON DELETE RESTRICT,
    CONSTRAINT fk_movie_genres_genre FOREIGN KEY (genre_id) REFERENCES genres (id) ON DELETE RESTRICT,
    INDEX idx_movie_genres_genre_movie (genre_id, movie_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE screening_rooms (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) COLLATE utf8mb4_0900_as_ci NOT NULL,
    row_count INT NOT NULL,
    column_count INT NOT NULL,
    has_showtime_history BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_screening_rooms_name UNIQUE (name),
    CONSTRAINT chk_screening_rooms_name CHECK (CHAR_LENGTH(TRIM(name)) > 0),
    CONSTRAINT chk_screening_rooms_dimensions CHECK (row_count > 0 AND column_count > 0),
    CONSTRAINT chk_cs_room_showtime_history CHECK (has_showtime_history IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE physical_seats (
    id BIGINT NOT NULL AUTO_INCREMENT,
    room_id BIGINT NOT NULL,
    `row_number` INT NOT NULL,
    column_number INT NOT NULL,
    seat_code VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_physical_seats_room FOREIGN KEY (room_id) REFERENCES screening_rooms (id) ON DELETE RESTRICT,
    CONSTRAINT uq_physical_seats_code UNIQUE (room_id, seat_code),
    CONSTRAINT uq_physical_seats_coordinates UNIQUE (room_id, `row_number`, column_number),
    CONSTRAINT chk_physical_seats_coordinates CHECK (`row_number` > 0 AND column_number > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE showtimes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    movie_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    start_time DATETIME(6) NOT NULL,
    end_time DATETIME(6) NOT NULL,
    ticket_price BIGINT NOT NULL,
    status VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'DRAFT',
    schedule_version BIGINT NOT NULL DEFAULT 1,
    guard_state VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'IDLE',
    fencing_token BIGINT NOT NULL DEFAULT 0,
    active_operation_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NULL,
    published_at DATETIME(6) NULL,
    cancelled_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_showtimes_movie FOREIGN KEY (movie_id) REFERENCES movies (id) ON DELETE RESTRICT,
    CONSTRAINT fk_showtimes_room FOREIGN KEY (room_id) REFERENCES screening_rooms (id) ON DELETE RESTRICT,
    CONSTRAINT chk_showtimes_interval CHECK (end_time > start_time),
    CONSTRAINT chk_showtimes_price CHECK (ticket_price > 0),
    CONSTRAINT chk_showtimes_versions CHECK (schedule_version >= 1 AND fencing_token >= 0),
    CONSTRAINT chk_showtimes_status CHECK (
        status IN ('DRAFT', 'PUBLISHED', 'CANCELLED')
        AND (status <> 'PUBLISHED' OR published_at IS NOT NULL)
        AND ((status = 'CANCELLED') = (cancelled_at IS NOT NULL))
    ),
    CONSTRAINT chk_showtimes_guard CHECK (
        guard_state IN ('IDLE', 'BOOKING_IN_PROGRESS', 'MUTATION_IN_PROGRESS')
        AND ((guard_state = 'IDLE') = (active_operation_id IS NULL))
    ),
    INDEX idx_showtimes_room_interval (room_id, status, start_time, end_time),
    INDEX idx_showtimes_movie_interval (movie_id, status, start_time, end_time),
    INDEX idx_showtimes_status_start (status, start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE coordination_operations (
    id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    showtime_id BIGINT NOT NULL,
    operation_type VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    owner_service VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    schedule_version BIGINT NOT NULL,
    fencing_token BIGINT NOT NULL,
    operation_state VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    operation_context JSON NOT NULL,
    terminal_result JSON NULL,
    booking_blocked_at DATETIME(6) NULL,
    next_recovery_at DATETIME(6) NULL,
    recovery_count INT NOT NULL DEFAULT 0,
    last_recovery_at DATETIME(6) NULL,
    last_observation VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    completed_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_coordination_operations_showtime FOREIGN KEY (showtime_id) REFERENCES showtimes (id) ON DELETE RESTRICT,
    CONSTRAINT uq_coordination_operations_fence UNIQUE (showtime_id, fencing_token),
    CONSTRAINT chk_coordination_operations_type CHECK (operation_type IN ('CREATE_BOOKING', 'UPDATE_SHOWTIME', 'CANCEL_SHOWTIME')),
    CONSTRAINT chk_coordination_operations_owner CHECK (owner_service IN ('CINEMA', 'BOOKING')),
    CONSTRAINT chk_coordination_operations_versions CHECK (schedule_version >= 1 AND fencing_token > 0),
    CONSTRAINT chk_coordination_operations_result CHECK (
        (operation_state IN ('COMPLETED', 'REJECTED', 'ABORTED')
            AND terminal_result IS NOT NULL AND completed_at IS NOT NULL)
        OR (operation_state IN ('IN_PROGRESS', 'BLOCK_ESTABLISHED', 'LOCAL_COMMITTED')
            AND terminal_result IS NULL)
    ),
    INDEX idx_coordination_operations_recovery (operation_state, next_recovery_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
