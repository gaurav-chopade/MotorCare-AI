# Phase 15 — Remaining Useful Life (RUL)

The Java-only RUL pipeline is implemented in `backend/src/main/java/com/motorcare/service/RulJavaMlService.java` using Weka RandomForest regression.

## Training data

Training CSV requires `asset_id`, `timestamp`, `rul_hours`, and the six sensor columns: `temperature_c`, `vibration_mm_s`, `current_a`, `voltage_v`, `speed_rpm`, `torque_nm`. Supply at least 30 rows from at least 3 distinct assets. `rul_hours` must be a genuine labelled remaining-life target from run-to-failure records.

## API

- `GET /api/ml/rul/health`
- `POST /api/rul/train` (multipart field `file`)
- `POST /api/rul/predict` (multipart field `file`)

Training uses an asset-level holdout and reports MAE, RMSE and R². Model and metadata are persisted under `backend/data/models/` when launched from the backend directory. This is a research baseline, not a certified maintenance interval. CWRU bearing class labels alone do not provide RUL targets.
