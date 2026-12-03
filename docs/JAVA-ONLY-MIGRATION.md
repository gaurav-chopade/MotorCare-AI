# Java-only ML migration

This project now contains the ML runtime in the Spring Boot application. The Python FastAPI service, Python training scripts, Python dependency manifests and Python MQTT bridge have been removed from the repository.

## Java replacements

| Former workflow | Java implementation |
|---|---|
| scikit-learn RandomForestClassifier | Weka RandomForest in `JavaMlService` |
| scikit-learn IsolationForest | Java `IsolationForestModel` in `JavaMlService` |
| CWRU scipy MAT loading | JMatIO MAT v5 reader in `CwruJavaMlService` |
| CWRU scipy statistics / FFT | Java feature extraction and radix-2 FFT in `CwruJavaMlService` |
| CWRU scikit-learn RandomForest | Weka RandomForest in `CwruJavaMlService` |
| RUL scikit-learn RandomForestRegressor | Weka RandomForest regression in `RulJavaMlService` |
| Python FastAPI live simulator | `SimulatorController` |
| Python Paho MQTT bridge | `MqttTelemetryBridge` (optional, disabled by default) |

## Model persistence

Operational and CWRU model artifacts are stored in `data/models/` at runtime. RUL model and metadata are stored in `backend/data/models/` when launched from the backend working directory. Back up these artifacts if trained models need to survive container recreation; mount a persistent volume for `/app/data/models` in production Docker deployments.

Models from Python `.joblib` files are not loaded by Java. Retrain each model using the original labelled source datasets. Java and scikit-learn model implementations/preprocessing can produce different results; compare on the same independent test data before accepting the migration.

## API compatibility

The existing React application now calls the Spring Boot `/api` base URL for simulator routes. Existing CWRU `/api/cwru/train` and `/api/cwru/predict` routes remain. Additional Java ML routes are documented in the root README.

## Known validation items

- Build and run `mvn clean test` with JDK 21 and Maven 3.9+.
- Run `npm ci && npm run build` in `frontend/`.
- Test MAT v5 files from CWRU; MATLAB v7.3/HDF5 MAT files are not supported by JMatIO 1.0 and may need conversion.
- Train/evaluate operational, CWRU and RUL models using independent labelled test assets.
- Verify MQTT broker connectivity, TLS/authentication and a dedicated JWT that has access to each target motor.
- Verify persistence volume mounts and backup/restore of trained model files.

No industrial accuracy or production-readiness claim is made by this migration alone.
