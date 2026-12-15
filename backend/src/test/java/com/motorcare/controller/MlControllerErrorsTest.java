package com.motorcare.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MlControllerErrorsTest {
    @Test void keepsValidationErrorsActionable() {
        var response = MlControllerErrors.response(new IllegalArgumentException("Missing required feature column: vibration_mm_s"), "Prediction");
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertEquals("Missing required feature column: vibration_mm_s", ((Map<?, ?>) response.getBody()).get("message"));
    }

    @Test void doesNotReturnInternalExceptionDetails() {
        var response = MlControllerErrors.response(new RuntimeException("C:\\private\\model-path\\weights.bin"), "Prediction");
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("Prediction failed due to a processing error.", ((Map<?, ?>) response.getBody()).get("message"));
    }

    @Test void doesNotExposeModelStateDetails() {
        var response = MlControllerErrors.response(new IllegalStateException("No file at C:\\private\\model-path"), "RUL operation");
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals("MODEL_UNAVAILABLE", ((Map<?, ?>) response.getBody()).get("status"));
        assertEquals("A trained model is not available for this operation.", ((Map<?, ?>) response.getBody()).get("message"));
    }
}
