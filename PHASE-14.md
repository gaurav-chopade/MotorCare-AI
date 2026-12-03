# MotorCare AI — Phase 14: Predictive Maintenance Intelligence

## Added
- Authenticated `GET /api/telemetry/predictive-insights`: evaluates up to 50 most recent stored readings for each motor owned by the signed-in user.
- Compares earliest and latest available values for temperature, vibration and current; returns transparent change values, sample count, screening priority and review recommendation.
- Authenticated `POST /api/telemetry/motors/{motorId}/maintenance-suggestion`: creates an owned maintenance task after at least three telemetry readings exist.
- React Predictive Insights workspace with Google Charts priority distribution, motor-wise trend table and one-click work-order suggestion.

## Interpretation and limitations
This is explainable rule-based trend screening, not a trained predictive model. It does not calculate Remaining Useful Life, calibrated failure probability, or a verified fault diagnosis. Earliest/latest difference can be affected by operating load, sampling interval, sensor quality and seasonality. Review with qualified maintenance staff. Thresholds in the suggestion endpoint are provisional screening defaults and should be aligned with site-specific engineering standards.

## API
- `GET /api/telemetry/predictive-insights`
- `POST /api/telemetry/motors/{motorId}/maintenance-suggestion`

No new database migration is required; suggestions reuse the existing maintenance task entity and table.
