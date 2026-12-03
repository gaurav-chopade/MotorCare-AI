CREATE TABLE IF NOT EXISTS ml_model_versions (
  id BIGINT NOT NULL AUTO_INCREMENT,
  model_type VARCHAR(40) NOT NULL,
  version_number INT NOT NULL,
  source_file VARCHAR(255),
  metrics_json TEXT,
  trained_at DATETIME NOT NULL,
  trained_by VARCHAR(190),
  PRIMARY KEY (id),
  INDEX idx_model_type_version (model_type, version_number),
  INDEX idx_model_trained_at (trained_at)
);
