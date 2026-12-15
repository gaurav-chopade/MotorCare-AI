package com.motorcare.notification;

import com.motorcare.model.Maintenance;
import com.motorcare.repository.MaintenanceRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
public class NotificationService {
    private final MaintenanceRepository tasks;
    private final NotificationRepository notifications;
    private final NotificationPreferenceRepository preferences;
    public NotificationService(MaintenanceRepository tasks, NotificationRepository notifications, NotificationPreferenceRepository preferences) {
        this.tasks = tasks; this.notifications = notifications; this.preferences = preferences;
    }

    // Runs every morning in India time. Notifications are generated once per task/type/due-date.
    @Scheduled(cron = "0 0 8 * * *", zone = "Asia/Kolkata")
    @Transactional
    public void createDailyMaintenanceReminders() {
        generateReminders();
    }

    @org.springframework.context.event.EventListener(org.springframework.boot.context.event.ApplicationReadyEvent.class)
    @Transactional
    public void createRemindersOnStartup() {
        generateReminders();
    }

    private void generateReminders() {
        LocalDate today = LocalDate.now();
        List<Maintenance> dueSoon = tasks.findByStatusInAndDueDateBetween(Set.of("OPEN", "IN_PROGRESS"), today, today.plusDays(7));
        for (Maintenance task : dueSoon) {
            createIfMissing(task, "DUE_SOON", "Maintenance task '" + task.getTitle() + "' is due on " + task.getDueDate() + ".");
        }
        List<Maintenance> overdue = tasks.findByStatusInAndDueDateBefore(Set.of("OPEN", "IN_PROGRESS"), today);
        for (Maintenance task : overdue) {
            createIfMissing(task, "OVERDUE", "Maintenance task '" + task.getTitle() + "' is overdue since " + task.getDueDate() + ".");
        }
    }

    private void createIfMissing(Maintenance task, String type, String message) {
        if (!preferences.findByOwner_Id(task.getOwner().getId()).map(NotificationPreference::isMaintenanceRemindersEnabled).orElse(true)) return;
        if (task.getDueDate() != null && !notifications.existsByTask_IdAndNotificationTypeAndDueDate(task.getId(), type, task.getDueDate())) {
            notifications.save(new Notification(task.getOwner(), task, type, message, task.getDueDate()));
        }
    }

    @Transactional
    public void createAlertNotification(com.motorcare.telemetry.MotorAlert alert) {
        NotificationPreference preference = preferences.findByOwner_Id(alert.getOwnerId()).orElse(null);
        boolean enabled = "CRITICAL".equals(alert.getSeverity())
                ? preference == null || preference.isCriticalAlertsEnabled()
                : preference == null || preference.isWarningAlertsEnabled();
        if (!enabled || notifications.existsByAlert_Id(alert.getId())) return;
        String type = "CRITICAL".equals(alert.getSeverity()) ? "CRITICAL_ALERT" : "WARNING_ALERT";
        notifications.save(new Notification(alert.getOwner(), alert, type, alert.getMessage()));
    }
}
