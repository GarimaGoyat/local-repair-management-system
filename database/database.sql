CREATE DATABASE IF NOT EXISTS local_repair_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE local_repair_db;

CREATE TABLE IF NOT EXISTS users (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password VARCHAR(255) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    address VARCHAR(255) NOT NULL,
    role ENUM('CUSTOMER', 'PROVIDER', 'ADMIN') NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS service_categories (
    id INT NOT NULL AUTO_INCREMENT,
    category_name VARCHAR(100) NOT NULL,
    description VARCHAR(1000),
    PRIMARY KEY (id),
    UNIQUE KEY uk_service_categories_name (category_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS providers (
    id INT NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    category_id INT NOT NULL,
    experience INT NOT NULL DEFAULT 0,
    service_price DECIMAL(10, 2) NOT NULL,
    description VARCHAR(1000),
    availability BOOLEAN NOT NULL DEFAULT TRUE,
    service_duration_minutes INT NOT NULL DEFAULT 60,
    PRIMARY KEY (id),
    UNIQUE KEY uk_providers_user_id (user_id),
    KEY ix_providers_category_availability (category_id, availability),
    CONSTRAINT fk_providers_user FOREIGN KEY (user_id) REFERENCES users (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_providers_category FOREIGN KEY (category_id) REFERENCES service_categories (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_providers_experience CHECK (experience BETWEEN 0 AND 60),
    CONSTRAINT chk_providers_price CHECK (service_price > 0),
    CONSTRAINT chk_providers_duration CHECK (
        service_duration_minutes BETWEEN 15 AND 480 AND MOD(service_duration_minutes, 15) = 0
    )
) ENGINE=InnoDB;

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

CREATE TABLE IF NOT EXISTS bookings (
    id INT NOT NULL AUTO_INCREMENT,
    customer_id INT NOT NULL,
    provider_id INT NOT NULL,
    category_id INT NOT NULL,
    booking_date DATE NOT NULL,
    booking_time TIME NOT NULL,
    address VARCHAR(255) NOT NULL,
    problem_description VARCHAR(1000) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    duration_minutes INT NOT NULL DEFAULT 60,
    status ENUM('PENDING', 'ACCEPTED', 'IN_PROGRESS', 'COMPLETED', 'REJECTED', 'CANCELLED')
        NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY ix_bookings_customer_created (customer_id, created_at),
    KEY ix_bookings_provider_status (provider_id, status),
    KEY ix_bookings_provider_date_status (provider_id, booking_date, status),
    KEY ix_bookings_category (category_id),
    CONSTRAINT fk_bookings_customer FOREIGN KEY (customer_id) REFERENCES users (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_provider FOREIGN KEY (provider_id) REFERENCES providers (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_category FOREIGN KEY (category_id) REFERENCES service_categories (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_bookings_price CHECK (price > 0),
    CONSTRAINT chk_bookings_duration CHECK (duration_minutes BETWEEN 15 AND 480 AND MOD(duration_minutes, 15) = 0)
) ENGINE=InnoDB;

INSERT INTO service_categories (category_name, description)
VALUES
    ('Electrician', 'Electrical repairs, wiring, switches and installations.'),
    ('Plumber', 'Leak repairs, pipe fitting, drainage and plumbing maintenance.'),
    ('Carpenter', 'Furniture repair, woodwork and fittings.'),
    ('AC Repair', 'Air conditioner servicing, repair and installation.'),
    ('Cleaning', 'Home and office cleaning services.')
ON DUPLICATE KEY UPDATE description = VALUES(description);

INSERT INTO users (name, email, password, phone, address, role)
VALUES
    ('System Administrator', 'admin@localrepair.com',
     '65536:ABEiM0RVZneImaq7zN3u/w==:+i/JERJAnnWwPa09aFO5oYFUzo8bQwIUmd1YE19uEDU=',
     '9000000001', 'Local Repair Office', 'ADMIN'),
    ('Demo Customer', 'customer@localrepair.com',
     '65536:ECEyQ1RldoeYqbrL3O3+Dw==:M9r8pm2fyQ6puGquetVr3IG/SzpeCZL5t59notuxLho=',
     '9000000002', 'Demo Customer Address', 'CUSTOMER'),
    ('Aarav Sharma', 'provider@localrepair.com',
     '65536:IDFCU2R1hpeoucrb7P0OHw==:9hQI9sYupJSNgr5MC2icwcPfwFbB5zEkX2ovYjvN9o0=',
     '9000000003', 'Demo Provider Address', 'PROVIDER')
ON DUPLICATE KEY UPDATE email = VALUES(email);

INSERT INTO providers (user_id, category_id, experience, service_price, description, availability)
SELECT u.id, c.id, 5, 650.00, 'Experienced local electrician for home repairs.', TRUE
FROM users u
JOIN service_categories c ON c.category_name = 'Electrician'
WHERE u.email = 'provider@localrepair.com'
ON DUPLICATE KEY UPDATE
    category_id = VALUES(category_id),
    experience = VALUES(experience),
    service_price = VALUES(service_price),
    description = VALUES(description),
    availability = VALUES(availability);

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
