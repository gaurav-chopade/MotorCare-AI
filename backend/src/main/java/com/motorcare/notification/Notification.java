package com.motorcare.notification;

import com.motorcare.model.Maintenance;
import com.motorcare.model.User;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications", indexes = {
    @Index(name = "idx_notification_owner_created", columnList = "owner_id, created_at"),
    @Index(name = "idx_notification_owner_read", columnList = "owner_id, is_read")
}, uniqueConstraints = @UniqueConstraint(name = "uk_notification_task_type_due", columnNames = {"task_id", "notification_type", "due_date"}))
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "owner_id", nullable = false) private User owner;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "task_id", nullable = false) private Maintenance task;
    @Column(name = "notification_type", nullable = false, length = 24) private String notificationType;
    @Column(nullable = false, length = 500) private String message;
    @Column(name = "due_date", nullable = false) private LocalDate dueDate;
    @Column(name = "is_read", nullable = false) private boolean read;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt = LocalDateTime.now();

    protected Notification() {}
    public Notification(User owner, Maintenance task, String type, String message, LocalDate dueDate) {
        this.owner = owner; this.task = task; this.notificationType = type; this.message = message; this.dueDate = dueDate;
    }
    public Long getId() { return id; }
    public User getOwner() { return owner; }
    public Maintenance getTask() { return task; }
    public String getNotificationType() { return notificationType; }
    public String getMessage() { return message; }
    public LocalDate getDueDate() { return dueDate; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
