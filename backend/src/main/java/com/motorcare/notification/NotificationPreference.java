package com.motorcare.notification;

import com.motorcare.model.User;
import jakarta.persistence.*;

@Entity
@Table(name = "notification_preferences", uniqueConstraints = @UniqueConstraint(name = "uk_notification_preference_owner", columnNames = "owner_id"))
public class NotificationPreference {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "owner_id", nullable = false) private User owner;
    @Column(name = "maintenance_reminders_enabled", nullable = false) private boolean maintenanceRemindersEnabled = true;
    @Column(name = "critical_alerts_enabled", nullable = false) private boolean criticalAlertsEnabled = true;
    @Column(name = "warning_alerts_enabled", nullable = false) private boolean warningAlertsEnabled = true;

    protected NotificationPreference() {}
    public NotificationPreference(User owner) { this.owner = owner; }
    public Long getId() { return id; }
    public User getOwner() { return owner; }
    public boolean isMaintenanceRemindersEnabled() { return maintenanceRemindersEnabled; }
    public boolean isCriticalAlertsEnabled() { return criticalAlertsEnabled; }
    public boolean isWarningAlertsEnabled() { return warningAlertsEnabled; }
    public void update(boolean maintenance, boolean critical, boolean warning) {
        maintenanceRemindersEnabled = maintenance; criticalAlertsEnabled = critical; warningAlertsEnabled = warning;
    }
}
