package com.motorcare.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "task")
    List<Notification> findTop100ByOwner_IdOrderByCreatedAtDesc(Long ownerId);
    Optional<Notification> findByIdAndOwner_Id(Long id, Long ownerId);
    long countByOwner_IdAndReadFalse(Long ownerId);
    boolean existsByTask_IdAndNotificationTypeAndDueDate(Long taskId, String type, java.time.LocalDate dueDate);
    @Modifying @Query("update Notification n set n.read = true where n.owner.id = :ownerId and n.read = false")
    int markAllRead(@Param("ownerId") Long ownerId);
}
