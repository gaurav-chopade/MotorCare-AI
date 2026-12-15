CREATE TABLE notification_preferences (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  maintenance_reminders_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  critical_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  warning_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT uk_notification_preference_owner UNIQUE (owner_id),
  CONSTRAINT fk_notification_preference_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
