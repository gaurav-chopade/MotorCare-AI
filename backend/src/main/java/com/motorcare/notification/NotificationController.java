package com.motorcare.notification;

import com.motorcare.model.User;
import com.motorcare.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationRepository notifications;
    private final UserRepository users;
    private final NotificationPreferenceRepository preferences;
    public NotificationController(NotificationRepository notifications, UserRepository users, NotificationPreferenceRepository preferences) {
        this.notifications = notifications; this.users = users; this.preferences = preferences;
    }
    private User currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new java.util.NoSuchElementException("User not found"));
    }
    public record NotificationView(Long id, String type, String message, java.time.LocalDate dueDate,
                                   boolean read, java.time.LocalDateTime createdAt, Long maintenanceTaskId, Long alertId) {}
    @GetMapping public List<NotificationView> list(Authentication auth) {
        User owner = currentUser(auth);
        List<String> enabled = enabledTypes(owner.getId());
        if (enabled.isEmpty()) return List.of();
        return notifications.findTop100ByOwner_IdOrderByCreatedAtDesc(owner.getId()).stream()
            .filter(n -> enabled.contains(n.getNotificationType()))
            .map(n -> new NotificationView(n.getId(), n.getNotificationType(), n.getMessage(), n.getDueDate(), n.isRead(), n.getCreatedAt(),
                    n.getTask() == null ? null : n.getTask().getId(), n.getAlert() == null ? null : n.getAlert().getId())).toList();
    }
    @GetMapping("/unread-count") public Map<String, Long> unreadCount(Authentication auth) {
        User owner = currentUser(auth);
        List<String> enabled = enabledTypes(owner.getId());
        long count = enabled.isEmpty() ? 0 : notifications.countByOwner_IdAndReadFalseAndNotificationTypeIn(owner.getId(), enabled);
        return Map.of("count", count);
    }
    @PatchMapping("/{id}/read") public ResponseEntity<?> markRead(@PathVariable Long id, Authentication auth) {
        var n = notifications.findByIdAndOwner_Id(id, currentUser(auth).getId()).orElseThrow(() -> new java.util.NoSuchElementException("Notification not found"));
        n.setRead(true); notifications.save(n); return ResponseEntity.noContent().build();
    }
    @org.springframework.transaction.annotation.Transactional
    @PatchMapping("/read-all") public ResponseEntity<?> markAllRead(Authentication auth) {
        notifications.markAllRead(currentUser(auth).getId()); return ResponseEntity.noContent().build();
    }

    private List<String> enabledTypes(Long ownerId) {
        NotificationPreference p = preferences.findByOwner_Id(ownerId).orElse(null);
        boolean maintenance = p == null || p.isMaintenanceRemindersEnabled();
        boolean critical = p == null || p.isCriticalAlertsEnabled();
        boolean warning = p == null || p.isWarningAlertsEnabled();
        java.util.ArrayList<String> enabled = new java.util.ArrayList<>();
        if (maintenance) enabled.addAll(List.of("DUE_SOON", "OVERDUE"));
        if (critical) enabled.add("CRITICAL_ALERT");
        if (warning) enabled.add("WARNING_ALERT");
        return List.copyOf(enabled);
    }
}
