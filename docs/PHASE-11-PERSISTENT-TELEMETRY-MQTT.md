# Persistent Telemetry and Java MQTT Bridge

Persistent telemetry is stored through `POST /api/telemetry`. The optional Java MQTT subscriber is implemented in `MqttTelemetryBridge` and is disabled unless `MQTT_ENABLED=true`.

Configuration:

```text
MQTT_ENABLED=true
MQTT_BROKER_URL=tcp://localhost:1883
MQTT_USERNAME=
MQTT_PASSWORD=
MQTT_TOPIC_PREFIX=motorcare/telemetry
MOTORCARE_API_TOKEN=YOUR_DEDICATED_BACKEND_JWT
```

Publish JSON objects to `motorcare/telemetry/{motorId}`. The bridge forwards the reading to the authenticated backend telemetry API. The token must belong to an account authorized for that motor. Invalid, unauthorized or rejected messages are not silently treated as stored telemetry.
