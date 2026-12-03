# Java Live Telemetry Simulator

The in-memory synthetic simulator is implemented by `SimulatorController` in Spring Boot. It does not represent a physical sensor connection.

- `GET /api/ml/simulator/readings?limit=60`
- `POST /api/ml/simulator/step?motor_id=DEMO-MOTOR-01&fault_mode=normal`
- `POST /api/ml/simulator/reset`

Allowed fault modes: `normal`, `bearing`, `overload`. The React frontend calls these endpoints through the same authenticated Spring Boot API client as the rest of the application.
