-- Fresh-install schema. IF NOT EXISTS also lets this migration coexist with databases
-- where Hibernate created the core tables in an earlier development release.
CREATE TABLE IF NOT EXISTS users (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  email VARCHAR(180) NOT NULL,
  password VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL DEFAULT 'USER',
  created_at TIMESTAMP(6) NOT NULL,
  CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS motors (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  motor_code VARCHAR(255) NOT NULL,
  owner_id BIGINT NOT NULL,
  location VARCHAR(255),
  manufacturer VARCHAR(255),
  model VARCHAR(255),
  rated_power_kw DOUBLE,
  rated_voltage_v DOUBLE,
  rated_speed_rpm INT,
  status VARCHAR(255) DEFAULT 'ACTIVE',
  installation_date DATE,
  created_at DATETIME(6),
  CONSTRAINT fk_motor_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT uk_motor_owner_code UNIQUE (owner_id, motor_code),
  INDEX idx_motor_owner_created (owner_id, created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS analyses (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  motor_id BIGINT,
  source_file VARCHAR(255),
  total_rows INT,
  healthy_count INT,
  warning_count INT,
  critical_count INT,
  overall_status VARCHAR(255),
  model_name VARCHAR(255),
  training_data VARCHAR(255),
  created_at DATETIME(6),
  results_json LONGTEXT,
  CONSTRAINT fk_analysis_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_analysis_motor FOREIGN KEY (motor_id) REFERENCES motors(id) ON DELETE SET NULL,
  INDEX idx_analysis_owner_created (owner_id, created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS maintenance_tasks (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  motor_id BIGINT NOT NULL,
  title VARCHAR(255) NOT NULL,
  description TEXT,
  priority VARCHAR(255) DEFAULT 'MEDIUM',
  status VARCHAR(255) DEFAULT 'OPEN',
  due_date DATE,
  created_at DATETIME(6),
  completed_at DATETIME(6),
  CONSTRAINT fk_maintenance_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_maintenance_motor FOREIGN KEY (motor_id) REFERENCES motors(id) ON DELETE CASCADE,
  INDEX idx_maintenance_owner_due (owner_id, due_date),
  INDEX idx_maintenance_status_due (status, due_date)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS notifications (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  task_id BIGINT NOT NULL,
  notification_type VARCHAR(24) NOT NULL,
  message VARCHAR(500) NOT NULL,
  due_date DATE NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CONSTRAINT fk_notification_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_notification_task FOREIGN KEY (task_id) REFERENCES maintenance_tasks(id) ON DELETE CASCADE,
  CONSTRAINT uk_notification_task_type_due UNIQUE (task_id, notification_type, due_date),
  INDEX idx_notification_owner_created (owner_id, created_at),
  INDEX idx_notification_owner_read (owner_id, is_read)
) ENGINE=InnoDB;
