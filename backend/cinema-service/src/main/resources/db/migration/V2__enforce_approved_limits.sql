ALTER TABLE screening_rooms
    ADD CONSTRAINT chk_screening_rooms_approved_capacity CHECK (
        row_count <= 26 AND column_count <= 30 AND row_count * column_count <= 500
    );

ALTER TABLE showtimes
    ADD CONSTRAINT chk_showtimes_approved_price CHECK (ticket_price <= 10000000);
