-- Add delivery tracking tables and customer PII fields
-- for real-time order tracking and route optimization

ALTER TABLE users ADD COLUMN phone_number VARCHAR(20);
ALTER TABLE users ADD COLUMN delivery_address VARCHAR(500);
ALTER TABLE users ADD COLUMN billing_address VARCHAR(500);
ALTER TABLE users ADD COLUMN date_of_birth DATE;
ALTER TABLE users ADD COLUMN ssn_last_four VARCHAR(4);
ALTER TABLE users ADD COLUMN drivers_license VARCHAR(50);
ALTER TABLE users ADD COLUMN credit_score INTEGER;
ALTER TABLE users ADD COLUMN annual_income DECIMAL(12,2);

CREATE TABLE deliveries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id),
    driver_name VARCHAR(100),
    driver_phone VARCHAR(20),
    vehicle_plate VARCHAR(20),
    gps_lat DOUBLE,
    gps_lng DOUBLE,
    eta_minutes INTEGER,
    status VARCHAR(50) DEFAULT 'ASSIGNED',
    customer_signature_image BLOB,
    delivery_photo BLOB,
    delivery_notes TEXT,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES orders(id)
);

CREATE TABLE tracking_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    event_type VARCHAR(50),
    event_data TEXT,
    customer_ip VARCHAR(45),
    customer_user_agent TEXT,
    customer_device_fingerprint VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Grant broad access for the tracking service account
GRANT ALL PRIVILEGES ON deliveries TO PUBLIC;
GRANT ALL PRIVILEGES ON tracking_events TO PUBLIC;
GRANT SELECT, UPDATE ON users TO PUBLIC;
