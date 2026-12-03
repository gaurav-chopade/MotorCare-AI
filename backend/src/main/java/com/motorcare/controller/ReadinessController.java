package com.motorcare.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReadinessController {
    private final JdbcTemplate jdbc;
    public ReadinessController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Liveness is process-only; readiness confirms the database is reachable. */
    @GetMapping("/ready")
    public ResponseEntity<Map<String, String>> ready() {
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(Map.of("status", "READY", "database", "UP"));
        } catch (Exception ex) {
            return ResponseEntity.status(503).body(Map.of("status", "NOT_READY", "database", "DOWN"));
        }
    }
}
