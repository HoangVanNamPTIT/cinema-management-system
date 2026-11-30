#!/bin/bash
# The official image runs this file while the initialization server is socket-only.
(
set -e

cms_sql() {
    MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --protocol=socket -uroot
}

cms_quote_password() {
    local value="$1"
    printf "'%s'" "${value//\'/\'\'}"
}

cms_provision() {
    local service="$1" runtime="$2" migration="$3" extra="$4"
    cms_sql <<SQL
SET SESSION sql_mode = 'NO_BACKSLASH_ESCAPES';
CREATE DATABASE \`${service}_db\` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'cms_${service}_app'@'%' IDENTIFIED BY $(cms_quote_password "$runtime");
CREATE USER 'cms_${service}_migration'@'%' IDENTIFIED BY $(cms_quote_password "$migration");
GRANT SELECT, INSERT, UPDATE ON \`${service}\_db\`.* TO 'cms_${service}_app'@'%';
GRANT SELECT, INSERT, UPDATE, CREATE${extra} ON \`${service}\_db\`.* TO 'cms_${service}_migration'@'%';
SQL
}

cms_provision user "${CMS_USER_DB_PASSWORD:?}" "${CMS_USER_FLYWAY_PASSWORD:?}" ''
cms_provision cinema "${CMS_CINEMA_DB_PASSWORD:?}" "${CMS_CINEMA_FLYWAY_PASSWORD:?}" ', ALTER, REFERENCES'
cms_provision booking "${CMS_BOOKING_DB_PASSWORD:?}" "${CMS_BOOKING_FLYWAY_PASSWORD:?}" ', ALTER, REFERENCES'
cms_provision payment "${CMS_PAYMENT_DB_PASSWORD:?}" "${CMS_PAYMENT_FLYWAY_PASSWORD:?}" ', ALTER'

# MySQL requires CREATE to grant privileges on a table before Flyway creates it.
# Revoke CREATE before the initialization server accepts network connections.
cms_sql <<'SQL'
GRANT CREATE, DELETE ON cinema_db.genres TO 'cms_cinema_app'@'%';
REVOKE CREATE ON cinema_db.genres FROM 'cms_cinema_app'@'%';
GRANT CREATE, DELETE ON cinema_db.movie_genres TO 'cms_cinema_app'@'%';
REVOKE CREATE ON cinema_db.movie_genres FROM 'cms_cinema_app'@'%';
GRANT CREATE, DELETE ON booking_db.showtime_seats TO 'cms_booking_app'@'%';
REVOKE CREATE ON booking_db.showtime_seats FROM 'cms_booking_app'@'%';
SQL
touch /var/lib/mysql/.cms-provisioned
)
