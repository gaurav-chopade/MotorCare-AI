# PDF reports and audit trail

## PDF reports

All report endpoints require a JWT. The backend checks record ownership before returning an analysis report.

- `GET /api/reports/analysis/{id}.pdf` — report for one saved analysis belonging to the signed-in user.
- `GET /api/reports/maintenance.pdf` — all maintenance work orders belonging to the signed-in user.

The React Analysis History table contains a PDF download action. The Maintenance page contains a PDF report action.

## Audit events

Authenticated state-changing requests (`POST`, `PUT`, `PATCH`, `DELETE`) under `/api/` are recorded after request processing. Login and registration are excluded. The event stores the authenticated account email, HTTP method, request path, response status and event timestamp. Query strings, payloads, credentials and IP addresses are not recorded.

Only an administrator can call `GET /api/admin/audit-events`. The endpoint returns at most the latest 200 records.

## Database migration

Flyway creates `audit_events` using `V1__create_audit_events.sql`. For this incremental release, existing business tables remain managed by `spring.jpa.hibernate.ddl-auto=update`; do not treat this as a fully migration-managed schema. Back up the database before upgrading.
