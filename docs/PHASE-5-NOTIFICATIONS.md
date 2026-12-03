# Phase 5 — maintenance reminder notifications

## Behavior

- On application startup and every day at 08:00 (`Asia/Kolkata`), the backend checks open and in-progress maintenance tasks.
- Tasks due today through seven days from today receive a `DUE_SOON` reminder.
- Tasks with a due date before today receive an `OVERDUE` reminder.
- Completed tasks are ignored.
- A database unique key on `(task_id, notification_type, due_date)` prevents duplicate reminder creation for the same task and due date.
- Notifications are scoped to their owner. Users can only list/read their own notifications.
- This phase adds in-app notifications only. It does not send email, SMS, browser push or mobile push messages.

## API

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/notifications` | Latest 100 notifications for the signed-in user |
| GET | `/api/notifications/unread-count` | Unread count |
| PATCH | `/api/notifications/{id}/read` | Mark one notification as read |
| PATCH | `/api/notifications/read-all` | Mark all the signed-in user's notifications as read |

All endpoints require a valid JWT. Attempting to mark another user's notification read returns not found.

## Database

`V2__create_core_tables_and_notifications.sql` creates the core schema and notification table for fresh installations. It uses `CREATE TABLE IF NOT EXISTS` to avoid replacing tables created by previous local development builds. It does not retrofit missing ownership columns into a legacy database; back up and review old databases before upgrading. Hibernate `ddl-auto=update` remains enabled for compatibility with previous project snapshots.

## Tests and validation

`NotificationServiceTest` covers reminder creation and duplicate prevention. Run `cd backend && mvn test`. Also run the frontend build (`cd frontend && npm install && npm run build`) and start the stack with `docker compose up --build` to validate migrations and end-to-end behavior in a Docker-capable environment.
