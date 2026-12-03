# Implementation status — continuation 3

## Added in this continuation

1. PDF report endpoint for an individual saved analysis. The lookup is scoped to the authenticated account.
2. PDF report endpoint for the authenticated account's maintenance work orders.
3. Frontend download actions for analysis PDFs and the maintenance PDF report.
4. Audit event persistence for authenticated POST, PUT, PATCH and DELETE API requests. Stored fields are user email, method, request path, HTTP response status and timestamp; query strings and request bodies are intentionally not stored.
5. Administrator-only endpoint `GET /api/admin/audit-events`, returning the latest 200 events.
6. Flyway migration `V1__create_audit_events.sql` for the audit table. Existing application tables continue to use Hibernate `ddl-auto=update` during this transition; this is not yet a complete Flyway migration of the entire schema.

## Validation performed

- Historical Python checks from the earlier architecture are no longer relevant after the Java-only ML migration.
- ZIP integrity checked after packaging.
- Maven and Docker are not installed in this environment; Java compilation, Spring context startup, PDF generation against MySQL, and full Docker end-to-end execution remain unverified.
- Frontend production build was not run; verify locally with `npm install && npm run build`.

## Important operational notes

- Audit logging is best-effort: a database/logging failure is swallowed so it does not fail the business request. Monitor database health and verify audit writes during deployment tests.
- Audit entries contain account email and API paths. Apply an appropriate retention policy and restrict access to administrators.
- PDF reports summarize stored analysis and work-order data; they do not certify a diagnosis.
- Flyway currently manages only the audit-events table. Hibernate continues to update the remaining entities.

## Remaining work

- Complete Flyway migrations for users, motors, analyses and maintenance tables, including a reviewed migration path for existing `owner_id` values.
- Add password reset/email verification, login throttling, token revocation/refresh and security tests.
- Add backend integration tests and frontend component/e2e tests.
- Validate CWRU model quality on a properly separated external test set and representative operating conditions.
- Production deployment hardening, backups, TLS, observability and retention controls.

# Continuation 4 — maintenance reminders and schema foundation

## Added

1. Added an in-app notification entity and owner-scoped notification APIs.
2. Added scheduled reminders for open/in-progress maintenance tasks due today through seven days ahead, plus overdue tasks.
3. Reminder generation runs once at application startup and daily at 08:00 Asia/Kolkata.
4. Added duplicate prevention using a unique key across task, notification type and due date.
5. Added a Notifications page with unread count, mark-one-read and mark-all-read actions.
6. Added a Flyway V2 fresh-install schema foundation for users, motors, analyses, maintenance tasks and notifications. The migration uses `CREATE TABLE IF NOT EXISTS` to coexist with existing development tables, but it does not backfill missing owner relationships in legacy databases.
7. Added notification service unit tests for creation and duplicate prevention.

## Validation in this continuation

- Java-only migration source has been added; Maven is unavailable in this environment, so Java compilation and JUnit execution are unverified.
- Frontend `App.jsx` parsed/transpiled using the installed TypeScript JSX parser; API JavaScript passed `node --check`.
- Maven and Docker are unavailable, so Java compilation, JUnit execution, Flyway execution against MySQL and full-stack runtime behavior are not verified.
- `npm install` did not complete within the available execution window, so a production Vite build was not run.


## Phase 8 — Explainability and ML quality

- Added configurable, explicitly heuristic sensor screening flags to operational predictions and dashboard/CSV output.
- Hardened CSV validation for infinite values and fully empty sensor rows.
- Added `/api/ml/model-info` and persisted CWRU model metadata exposed through its health endpoint.
- Added ML unit tests; latest local run: 5 tests passed.
- See `PHASE-8-EXPLAINABILITY-AND-ML-QUALITY.md` for limits and setup.

## Phase 12 update

- Added Google Charts pie-chart panels to Overview and Analysis History.
- Visualizes saved analysis condition counts, motor inventory status counts, maintenance task status counts and analysis run outcomes.
- Charts use existing authenticated API data; empty states are displayed when data is absent.
- Added `react-google-charts` dependency. See `PHASE-12-GOOGLE-CHARTS-ANALYTICS.md` for setup and limitations.
- JSX syntax and package JSON validated. npm dependency installation timed out; production build remains unverified.

## Phase 13 — Motor health scoring and condition alerts

Added configurable rule-based health scoring, persistent condition alerts, per-motor health summary API, alert acknowledgement API, and a Google Charts-backed Motor Health page. See `PHASE-13-MOTOR-HEALTH-AND-ALERTS.md`. The score is advisory threshold screening, not a certified diagnostic or RUL model. Build and database integration still require local verification.

## Java-only ML migration

The standalone Python ML service and Python MQTT bridge have been removed. Operational CSV classification, anomaly detection, CWRU signal processing/classification, RUL regression, simulator endpoints and optional MQTT subscription now have Java/Spring Boot implementations. See `docs/JAVA-ONLY-MIGRATION.md`. This source archive has not been validated with Maven, Docker or a live broker in this environment; run the documented checks before deployment.
