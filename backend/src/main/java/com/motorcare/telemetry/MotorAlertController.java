package com.motorcare.telemetry;

import com.motorcare.model.User;
import com.motorcare.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;

@RestController
@RequestMapping("/api/motor-alerts")
public class MotorAlertController {
    private static final Set<String> STATUSES = Set.of("OPEN", "ACKNOWLEDGED", "RESOLVED");
    private static final Set<String> SEVERITIES = Set.of("WARNING", "CRITICAL");
    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "severity", "status", "alertType");
    private final MotorAlertRepository alerts;
    private final UserRepository users;
    private final TelemetryStreamService streams;

    public MotorAlertController(MotorAlertRepository alerts, UserRepository users, TelemetryStreamService streams) { this.alerts = alerts; this.users = users; this.streams = streams; }
    private User owner(Authentication auth) { return users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new NoSuchElementException("User not found")); }

    public record AlertView(Long id, Long motorId, String motorCode, String motorName, String type, String severity,
            String message, String metricName, Double measuredValue, Double thresholdValue, String status,
            LocalDateTime createdAt, LocalDateTime acknowledgedAt, LocalDateTime resolvedAt) {}

    @GetMapping
    public Object list(Authentication auth, @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size, @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction, @RequestParam(required = false) String q,
            @RequestParam(required = false) String status, @RequestParam(required = false) String severity,
            @RequestParam(required = false) Long motorId, @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        Long ownerId = owner(auth).getId();
        boolean paged = page != null || size != null || sort != null || direction != null || q != null || status != null || severity != null || motorId != null || from != null || to != null;
        if (!paged) return alerts.findTop100ByOwner_IdOrderByCreatedAtDesc(ownerId).stream().map(MotorAlertController::view).toList();
        int current = page == null ? 0 : page, limit = size == null ? 20 : size;
        if (current < 0 || current > 100_000 || limit < 1 || limit > 100) throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("from must be on or before to");
        String field = sort == null || sort.isBlank() ? "createdAt" : sort;
        if (!SORT_FIELDS.contains(field)) throw new IllegalArgumentException("Unsupported alert sort field");
        Sort.Direction order = direction == null || direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : direction.equalsIgnoreCase("asc") ? Sort.Direction.ASC : null;
        if (order == null) throw new IllegalArgumentException("direction must be asc or desc");
        String state = normalize(status), level = normalize(severity);
        if (state != null && !STATUSES.contains(state)) throw new IllegalArgumentException("Unsupported alert status");
        if (level != null && !SEVERITIES.contains(level)) throw new IllegalArgumentException("Unsupported alert severity");
        String query = q == null || q.isBlank() ? null : q.trim();
        if (query != null && query.length() > 100) throw new IllegalArgumentException("q cannot exceed 100 characters");
        LocalDateTime start = from == null ? null : from.atStartOfDay(), end = to == null ? null : to.plusDays(1).atStartOfDay().minusNanos(1);
        Page<MotorAlert> result = alerts.findOwnedFiltered(ownerId, motorId, state, level, start, end, query,
                PageRequest.of(current, limit, Sort.by(order, field)));
        return result.map(MotorAlertController::view);
    }

    @PatchMapping("/{id}/acknowledge")
    public ResponseEntity<Void> acknowledge(@PathVariable Long id, Authentication auth) {
        MotorAlert alert = alerts.findByIdAndOwner_Id(id, owner(auth).getId()).orElseThrow(() -> new NoSuchElementException("Alert not found"));
        alert.acknowledge();
        MotorAlert saved = alerts.save(alert);
        streams.publishAlert(saved, "alert-status");
        return ResponseEntity.noContent().build();
    }

    private static String normalize(String value) { return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT); }
    private static AlertView view(MotorAlert alert) {
        return new AlertView(alert.getId(), alert.getMotorId(), alert.getMotorCode(), alert.getMotorName(), alert.getAlertType(),
                alert.getSeverity(), alert.getMessage(), alert.getMetricName(), alert.getMeasuredValue(), alert.getThresholdValue(),
                alert.getStatus(), alert.getCreatedAt(), alert.getAcknowledgedAt(), alert.getResolvedAt());
    }
}
