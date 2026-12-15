# MotorCare AI Phase 3 API compatibility audit

Audit scope: the current React API client and feature components, Spring MVC controllers, repositories, JPA entities, Flyway scripts, security filters, and Docker Compose configuration. No live MySQL instance was available for integration verification.

## Frontend to backend compatibility

| Frontend feature | Frontend request | Existing backend API | Status |
|---|---|---|---|
| Authentication | `POST /auth/login`, `/auth/register`; `GET /auth/me`; password change/reset | Matching routes in `AuthController` and `PasswordResetController`; bearer JWT; BCrypt | Compatible. Reset email depends on SMTP configuration. |
| Dashboard | `GET /dashboard` | Owner-scoped counts, recent analyses, motors; `GET /telemetry/health-summary` adds health KPIs | Compatible for current widgets. Dashboard route is not a full analytics aggregation API. |
| Motors | `GET/POST /motors`, `PUT/DELETE /motors/{id}` | Matching routes, validation, authenticated owner scoping; optional server-side page/search/status/date/sort; React inventory table uses it | Compatible. Unfiltered reads preserve the array response; delete may cascade through related records per schema. |
| Operational Java ML | `POST /predictions/analyze` with CSV and optional `motorId`; `GET /analyses`, `/analyses/{id}`, `/analyses/analytics` | Java inference, owner-scoped persisted analysis and optional motor association; optional server-side page/search/status/date/sort; React history table uses it | Compatible. Unfiltered history and analytics remain capped to latest 100 records. |
| CWRU Java ML | `POST /ml/cwru/train`, `/ml/cwru/predict` | Matching Java-only routes in `JavaMlController`; a legacy duplicate exists at `/cwru/*` | Compatible. Training is admin-only; predictions are research outputs. |
| RUL Java ML | `POST /ml/rul/train`, `/ml/rul/predict` | Matching Java-only supervised regression; optional `motorId` now stores owner-scoped history; `GET /ml/rul/history?motorId=…` | Compatible. History requires caller to associate a motor. Requires a trained, real run-to-failure model. |
| Analytics and charts | `GET /analyses/analytics`, `/dashboard`, `/telemetry/health-summary`, `/telemetry/predictive-insights` | Database-derived summaries and telemetry trend screening | Partially compatible. Most analytics use bounded recent rows; no general date-filtered fleet analytics endpoint. |
| Maintenance calendar | `GET/POST /maintenance`, `PUT /maintenance/{id}`, `PATCH /maintenance/{id}/status`, `/cancel`, `DELETE /maintenance/{id}` | Owner-scoped validated DTOs; optional server paging/search/status/motor/date/sort; React work-order list uses pages | Compatible. Calendar uses a bounded initial task window; an unfiltered list still returns an array. |
| Alerts | `GET /motor-alerts`, `PATCH /motor-alerts/{id}/acknowledge` | Owner-scoped routes; optional page/search/status/severity/date/sort; React alert table uses pages | Compatible. No explicit resolve route; telemetry/model processing resolves alerts. |
| Notifications | `GET /notifications`, unread count, read/read-all; preference GET/PUT | Owner-scoped maintenance and alert notification history; warning/critical preferences suppress category creation; unread counts honor preferences | Compatible for in-app notices. Email delivery is not implemented. |
| Global search | `GET /search?q&page&size&category` | Owner-scoped paginated search across motors, analyses, maintenance, alerts, notifications | Compatible. Each category returns a Spring page; reports are intentionally absent because there is no report metadata history. |
| Advanced tables | Search, sort, filters, paging, CSV export | Motor, analysis, maintenance, alerts, health and admin audit expose optional server pages; React list tables use remote paging/search and filters | Compatible for remote browsing. Table CSV export covers the currently loaded server page; standalone full exports remain available where provided. |
| Reports | CSV exports and authenticated analysis, maintenance, fleet PDF/CSV downloads | Matching routes with owner-scoped data and analysis ownership checks | Compatible for current downloads. No persistent report catalog/history. |
| Audit logs | `GET /admin/audit-events` | Admin-only page/search/method/status/date/sort plus legacy latest-200 response; React audit table uses pages | Compatible. Records remain admin-only. |
| Live monitoring | Authenticated fetch-based SSE `/telemetry/stream`; saved readings via `/telemetry/motors/{id}` | JWT required; in-process owner-scoped event fan-out, bounded reconnect catch-up and keepalives | Compatible with existing SSE event names/payloads. No per-client periodic database polling remains; the stream expires after five minutes. |
| Simulator and MQTT | `/ml/simulator/*`; optional MQTT bridge posts telemetry | Simulator is explicitly synthetic; MQTT is disabled by default and uses configured bridge credentials | Compatible with caveat: simulator data is not physical sensor data. |

## Implementation in this phase

- Added optional motor association for RUL prediction without changing the existing multipart request contract.
- Persisted motor-associated RUL results using the existing `analyses` table and owner field; added a motor-scoped history endpoint.
- Added explicit RUL prediction `status`, `unit`, and `predictedAt` fields (also on each result row). Estimates remain Java Weka inference and retain the existing research warning.
- Kept the existing React API call and Java-only ML services compatible.
- Replaced the maintenance map request with validated DTOs; added owner-scoped update, cancel and motor-history routes, plus server-side page/search/status/motor/date/sort filtering. Unparameterized list calls preserve the original array response.
- Added unit tests for maintenance ownership on create, server filter forwarding, and cancellation rules.
- CWRU model activation now occurs only after model persistence succeeds. Training metadata includes macro precision/recall/F1 and confusion matrix calculated from its file-level held-out data.
- Added optional server paging and safe sort/filter fields for motors, analyses, maintenance, alerts, motor health, and audit logs; connected the React table browser to server pages, search and filters while keeping unfiltered APIs compatible.
- Added warning/critical alert notifications linked to alert records and preference-gated; notification history and unread counts honor all enabled categories.
- Added Flyway V9 to extend notifications with optional alert links while retaining existing maintenance reminder records.
- Replaced per-client SSE database polling with in-process fan-out for persisted telemetry and alert changes, bounded reconnect replay, disconnect cleanup and keepalive comments.
- Added consistent JSON error bodies with status, error, message, path and timestamp for security failures and common API errors.
- Added a paginated motor-health list endpoint; the existing fleet summary remains for KPI cards.
- Disabled silent synthetic fallback for the operational Java model. By default, predictions return a model-unavailable response until a trained artifact is present; synthetic demo inference requires the explicit `MOTORCARE_ALLOW_DEMO_MODEL=true` setting and returns `mode: SYNTHETIC_DEMO`.
- Made operational model file replacement atomic so a failed persistence step does not replace a working artifact or activate an unpersisted candidate model.
- Added Flyway V10 indexes for common owner/status/date filter combinations.

The RUL-history change reuses `analyses`; notification alert links require Flyway V9. V9 has not been applied because MySQL is unavailable here.

## Highest-priority remaining work

1. Validate new repository queries, Flyway V9/V10, security responses and persistence with backend tests against a working Java/Maven and MySQL environment.
2. Finish the `ddl-auto` migration only after comparing the production schema with Flyway V1–V10. Preserve existing data and test the migration path first.
3. Persist model artifacts and model-registry metadata atomically; artifacts remain local filesystem state and registry writes can fail independently after training.
4. Expand motor-health filters to computed condition values and reduce per-motor telemetry queries when fleet size requires it.
5. Add full-result server exports for remote tables; the generic table export currently exports the visible server page.
6. Reduce localStorage JWT XSS exposure with a planned HttpOnly, SameSite refresh-cookie and in-memory access-token migration. Do not switch token storage without coordinating frontend and backend changes.
7. Obtain representative labeled CWRU MAT and run-to-failure data. No such dataset is checked into this workspace; no genuine industrial model has been trained here, and the synthetic demo must not be presented as trained inference.

## Verification limitations

Frontend tests and production build passed after the Phase 4 table changes. Backend tests could not run: `mvn clean test` returned `Access is denied` before test output. Docker is not installed and MySQL was not listening on localhost, so Flyway V9/V10 and authenticated HTTP integration remain unverified. No CWRU or run-to-failure dataset is checked into this workspace; CWRU metrics are calculated from uploaded held-out MAT files only when training is run. RUL refuses prediction without a trained labeled model. Operational predictions now remain unavailable by default unless a trained Java model is loaded; synthetic demo mode is explicit opt-in.
