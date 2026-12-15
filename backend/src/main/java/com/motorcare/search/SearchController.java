package com.motorcare.search;

import com.motorcare.model.User;
import com.motorcare.notification.Notification;
import com.motorcare.notification.NotificationRepository;
import com.motorcare.repository.AnalysisRepository;
import com.motorcare.repository.MaintenanceRepository;
import com.motorcare.repository.MotorRepository;
import com.motorcare.repository.UserRepository;
import com.motorcare.telemetry.MotorAlert;
import com.motorcare.telemetry.MotorAlertRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/search")
public class SearchController {
    private static final List<String> CATEGORIES = List.of("MOTORS", "PREDICTIONS", "MAINTENANCE", "ALERTS", "NOTIFICATIONS");
    private final MotorRepository motors;
    private final AnalysisRepository analyses;
    private final MaintenanceRepository maintenance;
    private final MotorAlertRepository alerts;
    private final NotificationRepository notifications;
    private final UserRepository users;

    public SearchController(MotorRepository motors, AnalysisRepository analyses, MaintenanceRepository maintenance,
                            MotorAlertRepository alerts, NotificationRepository notifications, UserRepository users) {
        this.motors = motors; this.analyses = analyses; this.maintenance = maintenance;
        this.alerts = alerts; this.notifications = notifications; this.users = users;
    }

    public record SearchResult(String id, String category, String title, String subtitle, String status,
                               LocalDateTime createdAt, String destination) {}
    public record SearchResponse(String query, int page, int size, String category,
                                 Map<String, Page<SearchResult>> categories) {}

    @GetMapping
    public SearchResponse search(@RequestParam String q,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "6") int size,
                                 @RequestParam(defaultValue = "ALL") String category,
                                 Authentication auth) {
        String query = q == null ? "" : q.trim().replace("%", "").replace("_", "");
        if (query.length() < 2 || query.length() > 100) throw new IllegalArgumentException("Search text must be between 2 and 100 characters");
        if (page < 0 || page > 1000) throw new IllegalArgumentException("page must be between 0 and 1000");
        if (size < 1 || size > 20) throw new IllegalArgumentException("size must be between 1 and 20");
        String selected = category.trim().toUpperCase(Locale.ROOT);
        if (!"ALL".equals(selected) && !CATEGORIES.contains(selected)) throw new IllegalArgumentException("Unsupported search category");
        User owner = users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new java.util.NoSuchElementException("User not found"));
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Map<String, Page<SearchResult>> grouped = new LinkedHashMap<>();

        if (include(selected, "MOTORS")) grouped.put("MOTORS", map(motors.searchOwned(owner.getId(), query, pageable), m -> new SearchResult(
            String.valueOf(m.getId()), "MOTORS", m.getMotorCode() + " · " + m.getName(),
            value(m.getLocation(), "Location not set"), m.getStatus(), m.getCreatedAt(), "Motor Inventory")));
        if (include(selected, "PREDICTIONS")) grouped.put("PREDICTIONS", map(analyses.searchOwned(owner.getId(), query, pageable), a -> new SearchResult(
            String.valueOf(a.getId()), "PREDICTIONS", value(a.getSourceFile(), "Analysis #" + a.getId()),
            (a.getMotor() == null ? "Unassigned motor" : a.getMotor().getMotorCode()) + " · " + a.getTotalRows() + " readings",
            a.getOverallStatus(), a.getCreatedAt(), "Analysis History")));
        if (include(selected, "MAINTENANCE")) grouped.put("MAINTENANCE", map(maintenance.searchOwned(owner.getId(), query, pageable), t -> new SearchResult(
            String.valueOf(t.getId()), "MAINTENANCE", t.getTitle(), t.getMotor().getMotorCode() + " · due " + t.getDueDate(),
            t.getStatus(), t.getCreatedAt(), "Maintenance")));
        if (include(selected, "ALERTS")) grouped.put("ALERTS", map(alerts.searchOwned(owner.getId(), query, pageable), a -> new SearchResult(
            String.valueOf(a.getId()), "ALERTS", a.getMotorCode() + " · " + a.getMetricName(),
            a.getMessage(), a.getSeverity() + " · " + a.getStatus(), a.getCreatedAt(), "Motor Health")));
        if (include(selected, "NOTIFICATIONS")) grouped.put("NOTIFICATIONS", map(notifications.searchOwned(owner.getId(), query, pageable), n -> new SearchResult(
            String.valueOf(n.getId()), "NOTIFICATIONS", n.getNotificationType(), n.getMessage(),
            n.isRead() ? "READ" : "UNREAD", n.getCreatedAt(), "Notifications")));
        return new SearchResponse(query, page, size, selected, grouped);
    }

    private static boolean include(String selected, String category) { return "ALL".equals(selected) || category.equals(selected); }
    private static String value(String input, String fallback) { return input == null || input.isBlank() ? fallback : input; }
    private interface Mapper<T> { SearchResult map(T item); }
    private static <T> Page<SearchResult> map(Page<T> source, Mapper<T> mapper) {
        List<SearchResult> content = source.getContent().stream().map(mapper::map).toList();
        return new PageImpl<>(content, source.getPageable(), source.getTotalElements());
    }
}
