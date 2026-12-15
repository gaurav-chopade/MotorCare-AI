CREATE INDEX idx_analysis_owner_status_created
  ON analyses(owner_id, overall_status, created_at);

CREATE INDEX idx_maintenance_owner_status_due
  ON maintenance_tasks(owner_id, status, due_date);

CREATE INDEX idx_maintenance_motor_due
  ON maintenance_tasks(motor_id, due_date);

CREATE INDEX idx_motor_alert_owner_status_severity_created
  ON motor_alerts(owner_id, status, severity, created_at);

CREATE INDEX idx_audit_status_created
  ON audit_events(response_status, created_at);

CREATE INDEX idx_audit_method_created
  ON audit_events(http_method, created_at);
