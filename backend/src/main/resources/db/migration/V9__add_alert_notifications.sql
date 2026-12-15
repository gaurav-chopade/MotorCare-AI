-- Extend in-app notifications to cover alerts while retaining existing maintenance rows.
ALTER TABLE notifications
  MODIFY COLUMN task_id BIGINT NULL,
  MODIFY COLUMN due_date DATE NULL,
  ADD COLUMN alert_id BIGINT NULL,
  ADD CONSTRAINT fk_notification_alert FOREIGN KEY (alert_id) REFERENCES motor_alerts(id) ON DELETE CASCADE,
  ADD UNIQUE INDEX uk_notification_alert (alert_id),
  ADD INDEX idx_notification_owner_type_created (owner_id, notification_type, created_at);
