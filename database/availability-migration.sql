USE local_repair_db;

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'providers'
      AND column_name = 'service_duration_minutes'
);
SET @migration_sql = IF(
    @column_exists = 0,
    'ALTER TABLE providers ADD COLUMN service_duration_minutes INT NOT NULL DEFAULT 60',
    'SELECT 1'
);
PREPARE migration_stmt FROM @migration_sql;
EXECUTE migration_stmt;
DEALLOCATE PREPARE migration_stmt;

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'bookings'
      AND column_name = 'duration_minutes'
);
SET @migration_sql = IF(
    @column_exists = 0,
    'ALTER TABLE bookings ADD COLUMN duration_minutes INT NOT NULL DEFAULT 60',
    'SELECT 1'
);
PREPARE migration_stmt FROM @migration_sql;
EXECUTE migration_stmt;
DEALLOCATE PREPARE migration_stmt;

CREATE TABLE IF NOT EXISTS provider_weekly_availability (
    provider_id INT NOT NULL,
    day_of_week TINYINT NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    PRIMARY KEY (provider_id, day_of_week),
    CONSTRAINT fk_weekly_availability_provider FOREIGN KEY (provider_id) REFERENCES providers (id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT chk_weekly_availability_day CHECK (day_of_week BETWEEN 1 AND 7),
    CONSTRAINT chk_weekly_availability_hours CHECK (start_time < end_time)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS provider_unavailable_dates (
    provider_id INT NOT NULL,
    unavailable_date DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (provider_id, unavailable_date),
    CONSTRAINT fk_unavailable_dates_provider FOREIGN KEY (provider_id) REFERENCES providers (id)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

SET @index_exists = (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'bookings'
      AND index_name = 'ix_bookings_provider_date_status'
);
SET @migration_sql = IF(
    @index_exists = 0,
    'CREATE INDEX ix_bookings_provider_date_status ON bookings (provider_id, booking_date, status)',
    'SELECT 1'
);
PREPARE migration_stmt FROM @migration_sql;
EXECUTE migration_stmt;
DEALLOCATE PREPARE migration_stmt;

INSERT INTO provider_weekly_availability (provider_id, day_of_week, start_time, end_time)
SELECT p.id, days.day_of_week, '09:00:00', '17:00:00'
FROM providers p
JOIN users u ON u.id = p.user_id
JOIN (
    SELECT 1 AS day_of_week UNION ALL SELECT 2 UNION ALL SELECT 3
    UNION ALL SELECT 4 UNION ALL SELECT 5
) AS days
WHERE u.email = 'provider@localrepair.com'
ON DUPLICATE KEY UPDATE
    start_time = VALUES(start_time),
    end_time = VALUES(end_time);
