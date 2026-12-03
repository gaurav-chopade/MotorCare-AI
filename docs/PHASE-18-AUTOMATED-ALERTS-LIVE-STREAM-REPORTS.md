# Phase 18 — automated alerts, live telemetry, diagnostics and UX

## 1. Model-driven alert policy

`MotorConditionService.evaluateModelSignals` stores each motor-scoped model signal and evaluates configurable severity thresholds. Warning/critical signals are upserted as persistent alerts; values returning above/below the relevant alert boundary resolve the corresponding active alert. The existing automatic work-order deduplication is shared with sensor screening.

| Signal | Warning default | Critical default |
|---|---:|---:|
| Isolation Forest anomaly score | 0.65 | 0.80 |
| RUL estimate | 168 hours | 48 hours |

Thresholds are overridden with `MOTORCARE_ANOMALY_WARNING`, `MOTORCARE_ANOMALY_CRITICAL`, `MOTORCARE_RUL_WARNING_HOURS`, and `MOTORCARE_RUL_CRITICAL_HOURS`.

CSV analysis linked to a motor computes the Isolation Forest score per row and submits the maximum score to the policy service. The RUL research page supports mapping an uploaded asset identifier to a registered motor and submitting the model-produced estimate. CWRU bearing class output is deliberately not treated as RUL.

## 2. Live SSE

`GET /api/telemetry/stream` is authenticated. It emits `telemetry`, `alert` and `alert-status` named events, scoped by owner. The status event carries acknowledgement/resolution changes for alerts while the client is connected. Query cursors (`lastTelemetryId`, `lastAlertId`) prevent the React fetch-based client from replaying already handled rows on reconnect. The client sends the JWT in the Authorization header and reconnects with bounded exponential backoff.

## 3. Consolidated PDF

`GET /api/reports/fleet-diagnostics.pdf` produces a PDF for the authenticated owner's motors. It includes the rule-based health condition/score and reasons, recent telemetry values/trends, saved alert history, recent diagnostic analyses and stored anomaly/RUL signals. Missing RUL signals are explicitly reported as unavailable.

## 4. Frontend UX

The React app provides a reusable validated drag/drop file picker for CSV and MAT workflows, an auto-dismissing global toast stack, live alert toasts, and a persistent light/dark toggle. The theme is stored in `localStorage` under `motorcare_theme`.

## 5. Automated tests

- Backend: JUnit/Mockito tests cover model alert thresholds, work-order creation and deduplication, healthy signal resolution, SSE emitter startup, and PDF content/route response.
- Frontend: Vitest/Testing Library tests cover accepted/rejected drag/drop files, multiple MAT uploads, and parsing authenticated SSE event frames.

Test execution still requires Maven and npm dependencies. In the current build environment Maven is not installed and the npm registry request timed out; source-level JSX parsing succeeded, but full test/build results are not available from this environment.
