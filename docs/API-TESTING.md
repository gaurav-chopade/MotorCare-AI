# API Testing

Use the Spring Boot API at `http://localhost:8080`. Obtain a JWT through `/api/auth/login` and send it as `Authorization: Bearer <token>` for protected endpoints.

Operational labelled training:

```bash
curl -X POST http://localhost:8080/api/ml/train \\
  -H 'Authorization: Bearer YOUR_JWT' \\
  -F 'file=@sample-data/labelled-motor-data.csv'
```

See the root README for all Java ML, CWRU, RUL, simulator and telemetry endpoints. There is no separate Python ML API server.
