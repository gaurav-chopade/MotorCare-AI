package com.motorcare.notification;

import com.motorcare.model.Maintenance;
import com.motorcare.repository.MaintenanceRepository;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    private final MaintenanceRepository tasks = mock(MaintenanceRepository.class);
    private final NotificationRepository notifications = mock(NotificationRepository.class);
    private final NotificationService service = new NotificationService(tasks, notifications);

    @Test void createsDueSoonReminderOnlyWhenMissing() {
        Maintenance task = mock(Maintenance.class);
        when(task.getId()).thenReturn(7L);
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
        when(task.getTitle()).thenReturn("Inspect bearing");
        when(task.getDueDate()).thenReturn(LocalDate.now().plusDays(2));
        when(tasks.findByStatusInAndDueDateBetween(anyCollection(), any(), any())).thenReturn(List.of(task));
        when(tasks.findByStatusInAndDueDateBefore(anyCollection(), any())).thenReturn(List.of());
        when(notifications.existsByTask_IdAndNotificationTypeAndDueDate(7L, "DUE_SOON", task.getDueDate())).thenReturn(true);

        service.createDailyMaintenanceReminders();

        verify(notifications, never()).save(any(Notification.class));
    }
}
