# Security and account isolation notes

## Account-owned records

The authenticated email is resolved to a database user on each request. Motor, analysis and maintenance repository queries include that user's database ID. A record belonging to another user is returned as not found for detail/update/delete operations. A maintenance task can only reference a motor owned by the same account.

The owner relationship is hidden from JSON serialization so the user entity and password hash are never returned through motor/analysis/task responses.

## Roles

- `USER`: normal inventory, analysis, maintenance and CWRU prediction access.
- `ADMIN`: all normal access plus CWRU model training.

Registration always creates `USER`; it cannot self-assign ADMIN. The first-run administrator is configured through `ADMIN_EMAIL` and `ADMIN_PASSWORD` environment variables.

## CWRU model scope

CWRU model files are shared by the application installation. Only ADMIN can replace/train this shared model. This is not per-account model isolation. Do not allow untrusted users to train the shared model.

## Password changes

`POST /api/auth/change-password` accepts `currentPassword` and `newPassword`. The current password is checked with BCrypt. Access tokens are stateless and remain valid until expiration; immediate token revocation is not implemented.

## Manual authorization test

1. Register account A and account B.
2. Sign in as A, create a motor, and note its ID.
3. Sign in as B and call `GET /api/motors/{A_motor_id}`. Expected: 404 Motor not found.
4. As B, attempt `PUT` and `DELETE` for A's motor. Expected: 404 and no change to A's data.
5. As A, create an analysis and a maintenance task. Repeat the cross-account checks as B.
6. As a USER, call `POST /api/cwru/train`. Expected: 403. As ADMIN, the route is available.

## Not production complete

Still required: token revocation/refresh rotation, email verification and recovery, rate limits, login throttling/account lockout, audit logging, secure cookie strategy if browser token storage changes, TLS, secret management, backup/restore drills, dependency scanning, penetration testing and a reviewed database migration plan.
