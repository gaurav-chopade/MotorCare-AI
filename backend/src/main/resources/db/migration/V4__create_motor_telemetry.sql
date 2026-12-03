CREATE TABLE motor_telemetry (
    id BIGINT NOT NULL AUTO_INCREMENT,
    motor_id BIGINT NOT NULL,
    temperature_c DOUBLE NULL,
    vibration_mm_s DOUBLE NULL,
    current_a DOUBLE NULL,
    speed_rpm DOUBLE NULL,
    voltage_v DOUBLE NULL,
    recorded_at DATETIME(6) NOT NULL,
    source VARCHAR(24) NOT NULL DEFAULT 'REST',
    PRIMARY KEY (id),
    CONSTRAINT fk_telemetry_motor FOREIGN KEY (motor_id) REFERENCES motors(id) ON DELETE CASCADE,
    INDEX idx_telemetry_motor_time (motor_id, recorded_at),
    INDEX idx_telemetry_recorded_at (recorded_at)
) ENGINE=InnoDB;
