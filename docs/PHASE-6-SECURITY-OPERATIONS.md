# MotorCare AI – Phase 6

## Authentication endpoint throttling

| Endpoint | Limit | Window |
|---|---:|---:|
| `POST /api/auth/login` | 10 requests per client IP | 15 minutes |
| `POST /api/auth/register` | 5 requests per client IP | 15 minutes |

Excess requests receive HTTP `429 Too Many Requests`, a JSON message, and a `Retry-After` header. This is a basic single-process safeguard, not a substitute for a WAF or distributed rate limiter. It deliberately does not trust `X-Forwarded-For`, because doing so without a trusted reverse-proxy configuration allows spoofing.

## Health endpoints

- `GET /api/health`: process liveness; does not imply dependencies are available.
- `GET /api/ready`: database readiness; executes `SELECT 1`, returning 200 when reachable and 503 otherwise.

## Production checklist

- Use Redis or an API gateway for shared rate limits across replicas.
- Configure trusted proxy addresses before using forwarded IP headers.
- Set unique high-entropy `JWT_SECRET`, `ML_API_KEY`, database credentials, and admin credentials via secret management.
- Restrict database and ML service ports from public access.
- Add TLS termination, backups, monitoring, alerting, and restore tests.
- Run dependency scanning and the full automated test suite in CI.
