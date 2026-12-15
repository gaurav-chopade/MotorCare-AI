package com.motorcare.audit;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    List<AuditEvent> findTop200ByOrderByCreatedAtDesc();

    @Query(value = "select e from AuditEvent e where (:userEmail is null or lower(e.userEmail) like lower(concat('%',:userEmail,'%'))) " +
            "and (:method is null or e.httpMethod=:method) and (:status is null or e.responseStatus=:status) " +
            "and (:fromDate is null or e.createdAt>=:fromDate) and (:toDate is null or e.createdAt<=:toDate) " +
            "and (:query is null or lower(e.userEmail) like lower(concat('%',:query,'%')) " +
            "or lower(e.requestPath) like lower(concat('%',:query,'%')) or lower(e.httpMethod) like lower(concat('%',:query,'%'))) ",
            countQuery = "select count(e) from AuditEvent e where (:userEmail is null or lower(e.userEmail) like lower(concat('%',:userEmail,'%'))) " +
                    "and (:method is null or e.httpMethod=:method) and (:status is null or e.responseStatus=:status) " +
                    "and (:fromDate is null or e.createdAt>=:fromDate) and (:toDate is null or e.createdAt<=:toDate) " +
                    "and (:query is null or lower(e.userEmail) like lower(concat('%',:query,'%')) " +
                    "or lower(e.requestPath) like lower(concat('%',:query,'%')) or lower(e.httpMethod) like lower(concat('%',:query,'%'))) ")
    Page<AuditEvent> findFiltered(@Param("userEmail") String userEmail, @Param("method") String method,
            @Param("status") Integer status, @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate, @Param("query") String query, Pageable pageable);
}
