CREATE TABLE motor_model_signals (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 motor_id BIGINT NOT NULL,
 owner_id BIGINT NOT NULL,
 anomaly_score DOUBLE NULL,
 rul_hours DOUBLE NULL,
 recorded_at DATETIME NOT NULL,
 CONSTRAINT fk_model_signal_motor FOREIGN KEY (motor_id) REFERENCES motors(id) ON DELETE CASCADE,
 CONSTRAINT fk_model_signal_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
 INDEX idx_model_signal_motor_time (motor_id, recorded_at)
);
