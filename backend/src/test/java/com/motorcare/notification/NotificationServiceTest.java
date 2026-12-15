package com.motorcare.notification;

import com.motorcare.model.Maintenance;
import com.motorcare.model.User;
import com.motorcare.telemetry.MotorAlert;
import com.motorcare.repository.MaintenanceRepository;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    private final MaintenanceRepository tasks = mock(MaintenanceRepository.class);
    private final NotificationRepository notifications = mock(NotificationRepository.class);
    private final NotificationPreferenceRepository preferences = mock(NotificationPreferenceRepository.class);
    private final NotificationService service = new NotificationService(tasks, notifications, preferences);

    @Test void createsDueSoonReminderOnlyWhenMissing() {
        Maintenance task = mock(Maintenance.class);
        when(task.getId()).thenReturn(7L);
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(4L);
        when(task.getOwner()).thenReturn(owner);
        when(preferences.findByOwner_Id(4L)).thenReturn(Optional.empty());
        when(task.getTitle()).thenReturn("Inspect bearing");
        when(task.getDueDate()).thenReturn(LocalDate.now().plusDays(2));
        when(tasks.findByStatusInAndDueDateBetween(anyCollection(), any(), any())).thenReturn(List.of(task));
        when(tasks.findByStatusInAndDueDateBefore(anyCollection(), any())).thenReturn(List.of());
        when(notifications.existsByTask_IdAndNotificationTypeAndDueDate(7L, "DUE_SOON", task.getDueDate())).thenReturn(false);

        service.createDailyMaintenanceReminders();

        verify(notifications).save(any(Notification.class));
    }

    @Test void doesNotDuplicateExistingDueSoonReminder() {
        Maintenance task = mock(Maintenance.class);
        when(task.getId()).thenReturn(7L);
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(4L);
        when(task.getOwner()).thenReturn(owner);
        when(preferences.findByOwner_Id(4L)).thenReturn(Optional.empty());
        when(task.getTitle()).thenReturn("Inspect bearing");
        when(task.getDueDate()).thenReturn(LocalDate.now().plusDays(2));
        when(tasks.findByStatusInAndDueDateBetween(anyCollection(), any(), any())).thenReturn(List.of(task));
        when(tasks.findByStatusInAndDueDateBefore(anyCollection(), any())).thenReturn(List.of());
        when(notifications.existsByTask_IdAndNotificationTypeAndDueDate(7L, "DUE_SOON", task.getDueDate())).thenReturn(true);

        service.createDailyMaintenanceReminders();

        verify(notifications, never()).save(any(Notification.class));
    }

    @Test void disabledWarningPreferencePreventsInAppAlertNotification() {
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(4L);
        NotificationPreference preference = new NotificationPreference(owner);
        preference.update(true, true, false);
        when(preferences.findByOwner_Id(4L)).thenReturn(Optional.of(preference));
        MotorAlert alert = mock(MotorAlert.class);
        when(alert.getOwnerId()).thenReturn(4L);
        when(alert.getSeverity()).thenReturn("WARNING");
        when(alert.getId()).thenReturn(21L);

        service.createAlertNotification(alert);

        verify(notifications, never()).save(any(Notification.class));
    }

    @Test void enabledCriticalPreferenceCreatesLinkedInAppNotification() {
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(4L);
        NotificationPreference preference = new NotificationPreference(owner);
        preference.update(true, true, false);
        when(preferences.findByOwner_Id(4L)).thenReturn(Optional.of(preference));
        when(notifications.existsByAlert_Id(22L)).thenReturn(false);
        MotorAlert alert = mock(MotorAlert.class);
        when(alert.getOwnerId()).thenReturn(4L);
        when(alert.getOwner()).thenReturn(owner);
        when(alert.getSeverity()).thenReturn("CRITICAL");
        when(alert.getId()).thenReturn(22L);
        when(alert.getMessage()).thenReturn("Critical vibration threshold crossed");

        service.createAlertNotification(alert);

        org.mockito.ArgumentCaptor<Notification> saved = org.mockito.ArgumentCaptor.forClass(Notification.class);
        verify(notifications).save(saved.capture());
        org.junit.jupiter.api.Assertions.assertSame(alert, saved.getValue().getAlert());
        org.junit.jupiter.api.Assertions.assertEquals("CRITICAL_ALERT", saved.getValue().getNotificationType());
    }
}
