package com.motorcare.repository;

import com.motorcare.model.Motor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MotorRepository extends JpaRepository<Motor,Long> {
    List<Motor> findAllByOwner_IdOrderByCreatedAtDesc(Long ownerId);
    org.springframework.data.domain.Page<Motor> findAllByOwner_Id(Long ownerId, org.springframework.data.domain.Pageable pageable);
    Optional<Motor> findByIdAndOwner_Id(Long id,Long ownerId);
    Optional<Motor> findByMotorCodeIgnoreCaseAndOwner_Id(String code,Long ownerId);
    long countByOwner_Id(Long ownerId);
    @Query("select m from Motor m where m.owner.id=:ownerId and (lower(m.name) like lower(concat('%',:query,'%')) or lower(m.motorCode) like lower(concat('%',:query,'%')) or lower(coalesce(m.location,'')) like lower(concat('%',:query,'%')) or str(m.id) like concat('%',:query,'%'))")
    Page<Motor> searchOwned(@Param("ownerId") Long ownerId,@Param("query") String query,Pageable pageable);

    @Query(value = "select m from Motor m where m.owner.id=:ownerId " +
            "and (:status is null or m.status=:status) " +
            "and (:fromDate is null or m.createdAt>=:fromDate) and (:toDate is null or m.createdAt<=:toDate) " +
            "and (:query is null or lower(m.name) like lower(concat('%',:query,'%')) " +
            "or lower(m.motorCode) like lower(concat('%',:query,'%')) " +
            "or lower(coalesce(m.location,'')) like lower(concat('%',:query,'%')) or str(m.id) like concat('%',:query,'%'))",
            countQuery = "select count(m) from Motor m where m.owner.id=:ownerId " +
                    "and (:status is null or m.status=:status) " +
                    "and (:fromDate is null or m.createdAt>=:fromDate) and (:toDate is null or m.createdAt<=:toDate) " +
                    "and (:query is null or lower(m.name) like lower(concat('%',:query,'%')) " +
                    "or lower(m.motorCode) like lower(concat('%',:query,'%')) " +
                    "or lower(coalesce(m.location,'')) like lower(concat('%',:query,'%')) or str(m.id) like concat('%',:query,'%'))")
    Page<Motor> findOwnedFiltered(@Param("ownerId") Long ownerId, @Param("status") String status,
            @Param("fromDate") java.time.LocalDateTime fromDate, @Param("toDate") java.time.LocalDateTime toDate,
            @Param("query") String query, Pageable pageable);
}
