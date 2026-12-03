# Phase 17 — Fleet Operations and Model Management

## Implemented

- Admin-only operational CSV, CWRU MAT and RUL CSV training workflows are exposed in the Model Management React page.
- Successful training responses are recorded in `ml_model_versions` with model type, incremented version number, source file, training account, timestamp and serialized evaluation output.
- `GET /api/ml/models` returns the latest 50 model versions.
- `GET /api/telemetry/stream` exposes authenticated SSE events for persisted telemetry. It polls every two seconds and expires after five minutes.
- Incoming telemetry that crosses configured warning/critical sensor thresholds can create one deduplicated automatic review work order per motor while the previous task remains open.
- `GET /api/reports/fleet.csv` exports each motor's latest screening health, sensor values and screening reasons.
- React Model Management and Reports pages are added to the existing navigation.

## Endpoints

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| GET | `/api/ml/models` | Authenticated | List recent model versions |
| POST | `/api/ml/models/versions` | ADMIN | Manually record model version metadata |
| POST | `/api/ml/train` | ADMIN | Retrain operational model from labelled CSV |
| POST | `/api/ml/cwru/train` | ADMIN | Retrain CWRU classifier from MAT files + labels |
| POST | `/api/ml/rul/train` | ADMIN | Retrain RUL regression model from labelled run-to-failure CSV |
| GET | `/api/telemetry/stream` | Authenticated | Stream new persisted telemetry as SSE |
| GET | `/api/reports/fleet.csv` | Authenticated | Download latest fleet-health screening CSV |

## Manual run

```powershell
# Backend
cd backend
mvn clean test
mvn spring-boot:run

# Frontend (second terminal)
cd frontend
npm install
npm run dev
```

Or from the project root, configure secrets in `.env` and run `docker compose up --build`.

## Limitations to resolve before production

- Model version rows are audit metadata. Atomic activation, rollback, champion/challenger testing and compatibility validation are not implemented.
- The SSE endpoint uses bounded polling, not push delivery from MQTT. Phase 18 adds an authenticated fetch-based frontend subscriber with reconnect cursors; native EventSource is still unsuitable because it cannot attach the app's Bearer token.
- Phase 18 adds configurable anomaly-score and RUL-threshold policies, persists model signals, creates deduplicated maintenance review tasks, and wires linked CSV-analysis scores plus mapped RUL estimates into the policy. Thresholds still require site-specific validation.
- Phase 18 adds validated drag-and-drop upload, global toast notifications, and a persistent light/dark theme. Live device telemetry and alerts are streamed; the existing synthetic simulator remains a separate demonstration tool.
- Phase 18 adds `GET /api/reports/fleet-diagnostics.pdf` for consolidated health, telemetry, alert history, diagnostic history and stored per-motor anomaly/RUL signals.
- Automated task creation should be reviewed by a qualified maintenance engineer. Thresholds are screening defaults, not universal motor standards. Maven and npm test/build execution is required before deployment; it was not possible in the environment used to create Phase 18.
