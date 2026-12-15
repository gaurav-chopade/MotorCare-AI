package com.motorcare.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"task", "alert"})
    List<Notification> findTop100ByOwner_IdOrderByCreatedAtDesc(Long ownerId);
    Optional<Notification> findByIdAndOwner_Id(Long id, Long ownerId);
    long countByOwner_IdAndReadFalse(Long ownerId);
    long countByOwner_IdAndReadFalseAndNotificationTypeIn(Long ownerId, List<String> types);
    boolean existsByTask_IdAndNotificationTypeAndDueDate(Long taskId, String type, java.time.LocalDate dueDate);
    boolean existsByAlert_Id(Long alertId);
    @Modifying @Query("update Notification n set n.read = true where n.owner.id = :ownerId and n.read = false")
    int markAllRead(@Param("ownerId") Long ownerId);
    @Query(value="select distinct n from Notification n left join fetch n.task t left join t.motor m left join fetch n.alert a left join a.motor am where n.owner.id=:ownerId and (lower(n.message) like lower(concat('%',:query,'%')) or lower(n.notificationType) like lower(concat('%',:query,'%')) or lower(coalesce(t.title,'')) like lower(concat('%',:query,'%')) or lower(coalesce(m.motorCode,'')) like lower(concat('%',:query,'%')) or lower(coalesce(am.motorCode,'')) like lower(concat('%',:query,'%')))",countQuery="select count(distinct n) from Notification n left join n.task t left join t.motor m left join n.alert a left join a.motor am where n.owner.id=:ownerId and (lower(n.message) like lower(concat('%',:query,'%')) or lower(n.notificationType) like lower(concat('%',:query,'%')) or lower(coalesce(t.title,'')) like lower(concat('%',:query,'%')) or lower(coalesce(m.motorCode,'')) like lower(concat('%',:query,'%')) or lower(coalesce(am.motorCode,'')) like lower(concat('%',:query,'%')))")
    org.springframework.data.domain.Page<Notification> searchOwned(@Param("ownerId") Long ownerId,@Param("query") String query,org.springframework.data.domain.Pageable pageable);
}
