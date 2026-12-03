# Phase 13 — Motor health scoring and condition alerts

## Delivered

- Added Flyway migration `V5__create_motor_alerts.sql` for persistent motor alerts.
- Every authenticated telemetry ingest is evaluated against configurable temperature, vibration and estimated-current screening thresholds.
- Active alerts are deduplicated per motor and metric. When a metric returns below its warning threshold, its active alert is marked resolved. A change from warning to critical resolves the older alert and creates a new critical alert.
- Added `GET /api/telemetry/health-summary` for per-motor latest-reading health summaries.
- Added `GET /api/motor-alerts` and `PATCH /api/motor-alerts/{id}/acknowledge`.
- Added a React Motor Health page with Google Charts condition distribution, per-motor scores, latest sensor values and alert acknowledgement.

## Health score (transparent rule-based screening)

Each motor starts at 100 points using its latest stored telemetry:

| Metric | Warning penalty | Critical penalty |
|---|---:|---:|
| Temperature | -20 | -45 |
| Vibration | -20 | -45 |
| Current | -15 | -35 |

The score is clamped to 0–100. A critical threshold crossing, or a score below 50, yields `CRITICAL`; otherwise scores below 90 yield `WARNING`; 90–100 yields `HEALTHY`. Motors without telemetry show `NO_DATA` and no score.

Current thresholds are estimated from rated kW and rated voltage using assumed power factor 0.85 and efficiency 0.90. This estimate is only a rough screening heuristic; replace it with actual nameplate rated current or measured load limits for real equipment.

## Configuration

Set these variables in the local `.env` file (see `.env.example`):

- `MOTORCARE_TEMP_WARNING` / `MOTORCARE_TEMP_CRITICAL` (°C)
- `MOTORCARE_VIBRATION_WARNING` / `MOTORCARE_VIBRATION_CRITICAL` (mm/s)
- `MOTORCARE_CURRENT_WARNING_MULTIPLIER` / `MOTORCARE_CURRENT_CRITICAL_MULTIPLIER` (multipliers of estimated rated current)

## API examples

`GET /api/telemetry/health-summary` returns `motors`, `healthy`, `warning`, `critical` and `openAlerts` for the signed-in user's motors.

`GET /api/motor-alerts` returns the latest 100 alerts belonging to the signed-in user.

`PATCH /api/motor-alerts/{id}/acknowledge` acknowledges an alert. Acknowledgement is scoped to the authenticated owner.

## Run and verify

1. Keep the existing local `.env` values; add the Phase 13 threshold variables if custom values are required.
2. Start MySQL and the backend. Flyway applies V5 automatically.
3. Start the frontend and sign in.
4. Register a motor, then post telemetry to `POST /api/telemetry` with its `motorId`.
5. Open **Motor Health** to inspect scores, charts and alerts.

## Limitations and safety

- This phase adds deterministic threshold screening, not a trained health-score ML model or Remaining Useful Life prediction.
- Threshold defaults are illustrative and must be validated for each motor design, load, mounting, sensor location, sampling method and applicable engineering standard.
- Current-based screening is skipped if rated power or rated voltage is missing.
- Scores use only the latest reading; they do not yet model trends, operating regimes, sensor calibration or uncertainty.
- Alerts are generated when telemetry enters through the authenticated Spring REST endpoint. The existing MQTT bridge forwards through that endpoint to benefit from the same workflow.
- The React production build, Maven compilation, Flyway execution and full end-to-end integration must be run in the user's local environment before relying on this phase.
