package com.motorcare.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class JavaMlServiceTest {
    @Test void predictsCsvInsideJavaProcess() throws Exception {
        JavaMlService service = new JavaMlService(true);
        String csv = "motor_id,temperature_c,vibration_mm_s,current_a,voltage_v,speed_rpm,torque_nm\n" +
                "M-01,51,1.7,5.1,415,1462,12.2\n" +
                "M-02,84,3.2,9.1,404,1368,18.2\n";
        MockMultipartFile file = new MockMultipartFile("file", "readings.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        Map<String,Object> response = service.analyze(file);
        assertEquals(2, response.get("totalRows"));
        assertEquals("Java Weka Random Forest", ((Map<?,?>)response.get("modelInfo")).get("classifier"));
        assertEquals(2, ((java.util.List<?>)response.get("results")).size());
        assertEquals("SYNTHETIC_DEMO", ((Map<?,?>)response.get("modelInfo")).get("mode"));
    }

    @Test void rejectsMissingRequiredColumns() {
        JavaMlService service = new JavaMlService(true);
        MockMultipartFile file = new MockMultipartFile("file", "bad.csv", "text/csv", "temperature_c,vibration_mm_s\n50,1.2\n".getBytes(StandardCharsets.UTF_8));
        assertThrows(IllegalArgumentException.class, () -> service.analyze(file));
    }

    @Test void rejectsPartiallyMissingSensorValuesInsteadOfInventingReadings() {
        JavaMlService service = new JavaMlService(true);
        String csv = "temperature_c,vibration_mm_s,current_a,voltage_v,speed_rpm,torque_nm\n" +
                "51,1.7,,415,1462,12.2\n";
        MockMultipartFile file = new MockMultipartFile("file", "incomplete.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> service.analyze(file));
        assertTrue(error.getMessage().contains("current_a"));
    }
}
