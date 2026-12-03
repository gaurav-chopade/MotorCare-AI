# Analytics, Evaluation and Monitoring

Operational labelled training is performed in Java through `POST /api/ml/train`. CWRU model evaluation uses a source-file-level holdout. RUL evaluation uses an asset-level holdout and reports MAE, RMSE and R². `GET /api/ml/metrics` is retained as a basic runtime status endpoint; detailed route-level counters are not yet implemented in the Java service.
