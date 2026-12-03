package com.motorcare.telemetry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface MotorAlertRepository extends JpaRepository<MotorAlert,Long> {
    Optional<MotorAlert> findTopByMotor_IdAndAlertTypeAndStatusInOrderByCreatedAtDesc(Long motorId,String type,List<String> statuses);
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "motor")
    List<MotorAlert> findTop100ByOwner_IdOrderByCreatedAtDesc(Long ownerId);
    Optional<MotorAlert> findByIdAndOwner_Id(Long id,Long ownerId);
    long countByOwner_IdAndStatusIn(Long ownerId,List<String> statuses);
}
