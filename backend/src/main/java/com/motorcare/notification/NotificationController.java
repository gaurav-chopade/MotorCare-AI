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
    public NotificationController(NotificationRepository notifications, UserRepository users) {
        this.notifications = notifications; this.users = users;
    }
    private User currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new java.util.NoSuchElementException("User not found"));
    }
    public record NotificationView(Long id, String type, String message, java.time.LocalDate dueDate,
                                   boolean read, java.time.LocalDateTime createdAt, Long maintenanceTaskId) {}
    @GetMapping public List<NotificationView> list(Authentication auth) {
        return notifications.findTop100ByOwner_IdOrderByCreatedAtDesc(currentUser(auth).getId()).stream()
            .map(n -> new NotificationView(n.getId(), n.getNotificationType(), n.getMessage(), n.getDueDate(), n.isRead(), n.getCreatedAt(), n.getTask().getId())).toList();
    }
    @GetMapping("/unread-count") public Map<String, Long> unreadCount(Authentication auth) {
        return Map.of("count", notifications.countByOwner_IdAndReadFalse(currentUser(auth).getId()));
    }
    @PatchMapping("/{id}/read") public ResponseEntity<?> markRead(@PathVariable Long id, Authentication auth) {
        var n = notifications.findByIdAndOwner_Id(id, currentUser(auth).getId()).orElseThrow(() -> new java.util.NoSuchElementException("Notification not found"));
        n.setRead(true); notifications.save(n); return ResponseEntity.noContent().build();
    }
    @org.springframework.transaction.annotation.Transactional
    @PatchMapping("/read-all") public ResponseEntity<?> markAllRead(Authentication auth) {
        notifications.markAllRead(currentUser(auth).getId()); return ResponseEntity.noContent().build();
    }
}
