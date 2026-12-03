# MotorCare AI – Phase 7: Account Recovery

## Implemented
- Public `POST /api/auth/forgot-password` endpoint.
- Public `POST /api/auth/reset-password` endpoint.
- Cryptographically random 256-bit reset token; only its SHA-256 hash is stored.
- 15-minute expiry, one-time use, and invalidation of previous reset links when a new one is requested.
- Passwords are updated using the existing BCrypt encoder.
- Generic forgot-password response to reduce account enumeration.
- Flyway V3 migration creates the reset-token table and expiry index.
- React forgot-password and reset-password screens. Reset links use `/reset-password?token=...`.

## SMTP configuration
Set these variables in `.env` (do not commit real credentials):

```dotenv
MAIL_HOST=smtp.your-provider.com
MAIL_PORT=587
MAIL_USERNAME=your-smtp-user
MAIL_PASSWORD=your-smtp-password
MAIL_SMTP_AUTH=true
MAIL_SMTP_STARTTLS=true
MAIL_FROM=no-reply@your-domain.com
FRONTEND_URL=http://localhost:5173
```

Restart the stack after configuring SMTP. For local testing, use a local SMTP capture service such as Mailpit and configure `MAIL_HOST`/`MAIL_PORT` to its SMTP listener. The default localhost:1025 is only a development placeholder; no mail server is bundled.

## API examples

Request a link:

```http
POST /api/auth/forgot-password
Content-Type: application/json
{"email":"user@example.com"}
```

Complete reset:

```http
POST /api/auth/reset-password
Content-Type: application/json
{"token":"TOKEN_FROM_EMAIL_LINK","newPassword":"A-Strong-New-Password"}
```

## Security notes and limitations
- Never return reset tokens in API responses or application logs.
- Configure HTTPS and a trusted frontend URL before deployment.
- Forgot-password requests are throttled to five attempts per IP per 15 minutes using the existing process-local rate limiter. Use a shared rate-limit store when running multiple backend instances.
- Password reset invalidates reset tokens but does not yet revoke previously issued JWTs. Keep JWT expiry short or add token-version/session revocation before production.
- SMTP delivery errors are logged server-side while the public endpoint keeps a generic response.
- Existing accounts are unaffected; this feature does not force email verification.
