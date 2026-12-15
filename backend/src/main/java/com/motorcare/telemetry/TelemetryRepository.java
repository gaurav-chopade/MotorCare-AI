package com.motorcare.telemetry;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface TelemetryRepository extends JpaRepository<MotorTelemetry, Long> {
    List<MotorTelemetry> findByMotor_IdAndMotor_Owner_IdOrderByRecordedAtDesc(Long motorId, Long ownerId, Pageable pageable);
    List<MotorTelemetry> findByMotor_Owner_IdAndRecordedAtAfterOrderByRecordedAtDesc(Long ownerId, LocalDateTime since, Pageable pageable);
    List<MotorTelemetry> findByMotor_Owner_IdAndIdGreaterThanOrderByIdAsc(Long ownerId, Long id, Pageable pageable);
    long countByMotor_IdAndMotor_Owner_Id(Long motorId, Long ownerId);
}
