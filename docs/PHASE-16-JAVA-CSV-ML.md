# Phase 16 — Java CSV ML

Operational CSV prediction and labelled training execute in-process in Spring Boot. Weka RandomForest performs classification and the Java Isolation Forest implementation performs anomaly detection. There is no separate ML HTTP service.

- `POST /api/ml/predict-csv`
- `POST /api/ml/train`
- `GET /api/ml/health`

The built-in first-run model is synthetic demonstration data. Train on representative labelled CSV data before relying on its predictions. See `docs/JAVA-ONLY-MIGRATION.md` for the remaining migrated workflows and validation notes.
