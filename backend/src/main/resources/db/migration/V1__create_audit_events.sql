CREATE TABLE IF NOT EXISTS audit_events (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_email VARCHAR(180) NOT NULL,
  http_method VARCHAR(12) NOT NULL,
  request_path VARCHAR(255) NOT NULL,
  response_status INT NOT NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  INDEX idx_audit_created_at (created_at),
  INDEX idx_audit_user_email (user_email)
) ENGINE=InnoDB;
