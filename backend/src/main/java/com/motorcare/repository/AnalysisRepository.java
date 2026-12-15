package com.motorcare.repository;

import com.motorcare.model.Analysis;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AnalysisRepository extends JpaRepository<Analysis, Long> {
    List<Analysis> findTop100ByOwner_IdOrderByCreatedAtDesc(Long ownerId);
    List<Analysis> findTop100ByOwner_IdAndMotor_IdAndModelNameOrderByCreatedAtDesc(
            Long ownerId, Long motorId, String modelName);
    Optional<Analysis> findByIdAndOwner_Id(Long id, Long ownerId);
    long countByOwner_Id(Long ownerId);

    @Query("select a from Analysis a left join a.motor m where a.owner.id=:ownerId and " +
            "(lower(coalesce(a.sourceFile,'')) like lower(concat('%',:query,'%')) or " +
            "lower(coalesce(m.motorCode,'')) like lower(concat('%',:query,'%')) or " +
            "lower(coalesce(a.overallStatus,'')) like lower(concat('%',:query,'%'))) ")
    Page<Analysis> searchOwned(@Param("ownerId") Long ownerId, @Param("query") String query, Pageable pageable);

    @Query(value = "select a from Analysis a left join a.motor m where a.owner.id=:ownerId " +
            "and (:motorId is null or m.id=:motorId) and (:status is null or a.overallStatus=:status) " +
            "and (:fromDate is null or a.createdAt>=:fromDate) and (:toDate is null or a.createdAt<=:toDate) " +
            "and (:query is null or lower(coalesce(a.sourceFile,'')) like lower(concat('%',:query,'%')) " +
            "or lower(coalesce(m.motorCode,'')) like lower(concat('%',:query,'%')) " +
            "or lower(coalesce(a.overallStatus,'')) like lower(concat('%',:query,'%'))) ",
            countQuery = "select count(a) from Analysis a left join a.motor m where a.owner.id=:ownerId " +
                    "and (:motorId is null or m.id=:motorId) and (:status is null or a.overallStatus=:status) " +
                    "and (:fromDate is null or a.createdAt>=:fromDate) and (:toDate is null or a.createdAt<=:toDate) " +
                    "and (:query is null or lower(coalesce(a.sourceFile,'')) like lower(concat('%',:query,'%')) " +
                    "or lower(coalesce(m.motorCode,'')) like lower(concat('%',:query,'%')) " +
                    "or lower(coalesce(a.overallStatus,'')) like lower(concat('%',:query,'%'))) ")
    Page<Analysis> findOwnedFiltered(@Param("ownerId") Long ownerId, @Param("motorId") Long motorId,
            @Param("status") String status, @Param("fromDate") java.time.LocalDateTime fromDate,
            @Param("toDate") java.time.LocalDateTime toDate, @Param("query") String query, Pageable pageable);
}
