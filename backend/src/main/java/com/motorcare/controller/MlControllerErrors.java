package com.motorcare.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import java.util.Map;

final class MlControllerErrors {
    private static final Logger log = LoggerFactory.getLogger(MlControllerErrors.class);
    private MlControllerErrors() {}

    static ResponseEntity<?> response(Exception error, String operation) {
        if (error instanceof IllegalArgumentException) {
            return ResponseEntity.unprocessableEntity().body(Map.of("message", safeMessage(error.getMessage(), "The uploaded data is invalid.")));
        }
        if (error instanceof IllegalStateException) {
            log.warn("{} could not run because model state is unavailable", operation, error);
            return ResponseEntity.status(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("status", "MODEL_UNAVAILABLE", "message", "A trained model is not available for this operation."));
        }
        log.error("{} failed", operation, error);
        return ResponseEntity.internalServerError().body(Map.of("message", operation + " failed due to a processing error."));
    }

    private static String safeMessage(String message, String fallback) {
        return message == null || message.isBlank() ? fallback : message;
    }
}
