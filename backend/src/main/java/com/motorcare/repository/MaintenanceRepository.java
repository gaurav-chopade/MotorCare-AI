package com.motorcare.repository;

import com.motorcare.model.Maintenance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MaintenanceRepository extends JpaRepository<Maintenance, Long> {
    List<Maintenance> findByOwner_IdOrderByDueDateAsc(Long ownerId);
    List<Maintenance> findByOwner_IdAndStatusOrderByDueDateAsc(Long ownerId, String status);
    List<Maintenance> findByOwner_IdAndMotor_IdOrderByDueDateAsc(Long ownerId, Long motorId);
    long countByOwner_IdAndStatus(Long ownerId, String status);
    List<Maintenance> findByStatusInAndDueDateBetween(Collection<String> statuses, LocalDate start, LocalDate end);
    List<Maintenance> findByStatusInAndDueDateBefore(Collection<String> statuses, LocalDate date);
    Optional<Maintenance> findByIdAndOwner_Id(Long id, Long ownerId);

    @Query(value = "select t from Maintenance t join fetch t.motor m where t.owner.id=:ownerId " +
            "and (:motorId is null or m.id=:motorId) and (:status is null or t.status=:status) " +
            "and (:fromDate is null or t.dueDate>=:fromDate) and (:toDate is null or t.dueDate<=:toDate) " +
            "and (:query is null or lower(t.title) like lower(concat('%',:query,'%')) " +
            "or lower(coalesce(t.description,'')) like lower(concat('%',:query,'%')) " +
            "or lower(m.motorCode) like lower(concat('%',:query,'%'))) ",
            countQuery = "select count(t) from Maintenance t join t.motor m where t.owner.id=:ownerId " +
                    "and (:motorId is null or m.id=:motorId) and (:status is null or t.status=:status) " +
                    "and (:fromDate is null or t.dueDate>=:fromDate) and (:toDate is null or t.dueDate<=:toDate) " +
                    "and (:query is null or lower(t.title) like lower(concat('%',:query,'%')) " +
                    "or lower(coalesce(t.description,'')) like lower(concat('%',:query,'%')) " +
                    "or lower(m.motorCode) like lower(concat('%',:query,'%'))) ")
    Page<Maintenance> findOwnedFiltered(@Param("ownerId") Long ownerId, @Param("motorId") Long motorId,
            @Param("status") String status, @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate, @Param("query") String query, Pageable pageable);

    @Query("select t from Maintenance t join t.motor m where t.owner.id=:ownerId and " +
            "(lower(t.title) like lower(concat('%',:query,'%')) or " +
            "lower(coalesce(t.description,'')) like lower(concat('%',:query,'%')) or " +
            "lower(m.motorCode) like lower(concat('%',:query,'%'))) ")
    Page<Maintenance> searchOwned(@Param("ownerId") Long ownerId, @Param("query") String query, Pageable pageable);
}
