package com.motorcare.telemetry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface MotorAlertRepository extends JpaRepository<MotorAlert,Long> {
    Optional<MotorAlert> findTopByMotor_IdAndAlertTypeAndStatusInOrderByCreatedAtDesc(Long motorId,String type,List<String> statuses);
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "motor")
    List<MotorAlert> findTop100ByOwner_IdOrderByCreatedAtDesc(Long ownerId);
    List<MotorAlert> findByOwner_IdAndIdGreaterThanOrderByIdAsc(Long ownerId, Long id, org.springframework.data.domain.Pageable pageable);
    Optional<MotorAlert> findByIdAndOwner_Id(Long id,Long ownerId);
    long countByOwner_IdAndStatusIn(Long ownerId,List<String> statuses);
    @org.springframework.data.jpa.repository.Query(value="select a from MotorAlert a join fetch a.motor m where a.owner.id=:ownerId and (lower(m.motorCode) like lower(concat('%',:query,'%')) or lower(m.name) like lower(concat('%',:query,'%')) or lower(a.message) like lower(concat('%',:query,'%')) or lower(a.metricName) like lower(concat('%',:query,'%')) or lower(a.severity) like lower(concat('%',:query,'%')))",countQuery="select count(a) from MotorAlert a join a.motor m where a.owner.id=:ownerId and (lower(m.motorCode) like lower(concat('%',:query,'%')) or lower(m.name) like lower(concat('%',:query,'%')) or lower(a.message) like lower(concat('%',:query,'%')) or lower(a.metricName) like lower(concat('%',:query,'%')) or lower(a.severity) like lower(concat('%',:query,'%')))")
    org.springframework.data.domain.Page<MotorAlert> searchOwned(@org.springframework.data.repository.query.Param("ownerId") Long ownerId,@org.springframework.data.repository.query.Param("query") String query,org.springframework.data.domain.Pageable pageable);

    @org.springframework.data.jpa.repository.Query(value = "select a from MotorAlert a join fetch a.motor m where a.owner.id=:ownerId " +
            "and (:motorId is null or m.id=:motorId) and (:status is null or a.status=:status) " +
            "and (:severity is null or a.severity=:severity) and (:fromDate is null or a.createdAt>=:fromDate) " +
            "and (:toDate is null or a.createdAt<=:toDate) and (:query is null or " +
            "lower(m.motorCode) like lower(concat('%',:query,'%')) or lower(m.name) like lower(concat('%',:query,'%')) " +
            "or lower(a.message) like lower(concat('%',:query,'%')) or lower(a.metricName) like lower(concat('%',:query,'%'))) ",
            countQuery = "select count(a) from MotorAlert a join a.motor m where a.owner.id=:ownerId " +
                    "and (:motorId is null or m.id=:motorId) and (:status is null or a.status=:status) " +
                    "and (:severity is null or a.severity=:severity) and (:fromDate is null or a.createdAt>=:fromDate) " +
                    "and (:toDate is null or a.createdAt<=:toDate) and (:query is null or " +
                    "lower(m.motorCode) like lower(concat('%',:query,'%')) or lower(m.name) like lower(concat('%',:query,'%')) " +
                    "or lower(a.message) like lower(concat('%',:query,'%')) or lower(a.metricName) like lower(concat('%',:query,'%'))) ")
    org.springframework.data.domain.Page<MotorAlert> findOwnedFiltered(
            @org.springframework.data.repository.query.Param("ownerId") Long ownerId,
            @org.springframework.data.repository.query.Param("motorId") Long motorId,
            @org.springframework.data.repository.query.Param("status") String status,
            @org.springframework.data.repository.query.Param("severity") String severity,
            @org.springframework.data.repository.query.Param("fromDate") java.time.LocalDateTime fromDate,
            @org.springframework.data.repository.query.Param("toDate") java.time.LocalDateTime toDate,
            @org.springframework.data.repository.query.Param("query") String query,
            org.springframework.data.domain.Pageable pageable);
}
